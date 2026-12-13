package com.nowshath.llm.chatbot.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import com.nowshath.llm.chatbot.dto.BillPaymentRequest;
import com.nowshath.llm.chatbot.dto.BusinessBillRequest;
import com.nowshath.llm.chatbot.entity.BillStatus;
import com.nowshath.llm.chatbot.entity.BusinessBill;
import com.nowshath.llm.chatbot.entity.BusinessBillPayment;
import com.nowshath.llm.chatbot.entity.FinancialProfile;
import com.nowshath.llm.chatbot.entity.PaymentMethod;
import com.nowshath.llm.chatbot.entity.Transaction;
import com.nowshath.llm.chatbot.entity.TransactionType;
import com.nowshath.llm.chatbot.repository.BusinessBillRepository;
import com.nowshath.llm.chatbot.repository.FinancialProfileRepository;
import com.nowshath.llm.chatbot.repository.TransactionRepository;

@ExtendWith(MockitoExtension.class)
class BusinessSupplierBillAccountingTest {
    @Mock BusinessBillRepository bills;
    @Mock TransactionRepository ledger;
    @Mock FinancialProfileRepository profiles;
    private BusinessBillService service;
    private BusinessBill createdBill;

    @BeforeEach void setUp() {
        service = new BusinessBillService(bills, ledger, profiles);
    }

    @Test void billIsNotExpensedUntilPaymentsAndReceivableRemainsCurrencyScoped() {
        FinancialProfile profile = new FinancialProfile();
        profile.setDefaultCurrency("USD");
        when(profiles.findByUserId("owner")).thenReturn(Optional.of(profile));
        when(bills.insertBill(any())).thenAnswer(call -> {
            createdBill = call.getArgument(0);
            return createdBill;
        });
        var created = service.createBill("owner", billRequest("100.00", "USD"));

        assertEquals(BillStatus.UNPAID, created.getStatus());
        assertEquals(new BigDecimal("100.00"), created.getBalanceDue());
        verify(ledger, never()).insert(any());
        verify(bills).insertBill(argThat(b -> "owner".equals(b.getUserId())
                && "USD".equals(b.getCurrency()) && b.getAmountPaid().signum() == 0));

        when(bills.findBillByIdAndUser(created.getBillId(), "owner"))
                .thenAnswer(call -> Optional.of(createdBill));
        when(bills.insertPayment(any())).thenAnswer(call -> call.getArgument(0));
        when(ledger.insert(any())).thenAnswer(call -> {
            Transaction transaction = call.getArgument(0);
            transaction.setTransactionId("ledger-" + createdBill.getAmountPaid());
            return transaction;
        });
        BusinessBill foreignCurrency = bill("other-currency", "FOREIGN", "EUR", "500.00", "0.00");
        when(bills.findBillsByUser("owner")).thenReturn(List.of(createdBill, foreignCurrency));

        var partialPayment = service.addPayment("owner", created.getBillId(), payment("30.00"));
        assertEquals("USD", partialPayment.getCurrency());
        assertEquals(BillStatus.PARTIALLY_PAID, createdBill.getStatus());
        assertEquals(new BigDecimal("70.00"), service.getBill("owner", created.getBillId()).getBalanceDue());
        var totals = service.payablesOverview("owner");
        assertEquals("USD", totals.getCurrency());
        assertEquals(2, totals.getBillCount());
        assertEquals(new BigDecimal("100.00"), totals.getTotalBilled());
        assertEquals(new BigDecimal("30.00"), totals.getTotalPaid());
        assertEquals(new BigDecimal("70.00"), totals.getTotalOutstanding());

        service.addPayment("owner", created.getBillId(), payment("70.00"));
        assertEquals(BillStatus.PAID, createdBill.getStatus());
        assertEquals(new BigDecimal("0.00"), service.getBill("owner", created.getBillId()).getBalanceDue());

        ArgumentCaptor<Transaction> expenses = ArgumentCaptor.forClass(Transaction.class);
        verify(ledger, times(2)).insert(expenses.capture());
        assertTrue(expenses.getAllValues().stream().allMatch(t ->
                t.getTransactionType() == TransactionType.EXPENSE
                        && "USD".equals(t.getCurrency())));
        assertEquals(new BigDecimal("100.00"), expenses.getAllValues().stream()
                .map(Transaction::getAmount).reduce(BigDecimal.ZERO, BigDecimal::add));
    }

    @Test void anotherUsersBillCannotCreateAnExpense() {
        when(bills.findBillByIdAndUser("bill-1", "attacker"))
                .thenReturn(Optional.empty());
        assertThrows(ResponseStatusException.class,
                () -> service.addPayment("attacker", "bill-1", payment("10.00")));
        verify(ledger, never()).insert(any());
        verify(bills, never()).insertPayment(any());
    }

    private BusinessBillRequest billRequest(String amount, String currency) {
        BusinessBillRequest request = new BusinessBillRequest();
        request.setBillNumber("SUP-1");
        request.setBillDate(LocalDate.now());
        request.setDueDate(LocalDate.now().plusDays(30));
        request.setAmount(new BigDecimal(amount));
        request.setCurrency(currency);
        return request;
    }

    private BillPaymentRequest payment(String amount) {
        BillPaymentRequest request = new BillPaymentRequest();
        request.setAmount(new BigDecimal(amount));
        request.setPaymentDate(LocalDate.now());
        request.setPaymentMethod(PaymentMethod.BANK_TRANSFER);
        return request;
    }

    private BusinessBill bill(String id, String owner, String currency, String amount, String paid) {
        BusinessBill bill = new BusinessBill();
        bill.setBillId(id);
        bill.setUserId(owner);
        bill.setBillNumber(id);
        bill.setBillDate(LocalDate.now());
        bill.setDueDate(LocalDate.now().plusDays(30));
        bill.setAmount(new BigDecimal(amount));
        bill.setAmountPaid(new BigDecimal(paid));
        bill.setCurrency(currency);
        bill.setStatus(BillStatus.UNPAID);
        return bill;
    }
}
