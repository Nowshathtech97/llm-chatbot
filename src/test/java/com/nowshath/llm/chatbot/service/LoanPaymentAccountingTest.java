package com.nowshath.llm.chatbot.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.nowshath.llm.chatbot.dto.LoanPaymentRequest;
import com.nowshath.llm.chatbot.entity.InstallmentStatus;
import com.nowshath.llm.chatbot.entity.Loan;
import com.nowshath.llm.chatbot.entity.LoanInstallment;
import com.nowshath.llm.chatbot.entity.LoanPayment;
import com.nowshath.llm.chatbot.entity.LoanPaymentType;
import com.nowshath.llm.chatbot.entity.LoanStatus;
import com.nowshath.llm.chatbot.entity.PaymentMethod;
import com.nowshath.llm.chatbot.entity.Transaction;
import com.nowshath.llm.chatbot.repository.FinancialProfileRepository;
import com.nowshath.llm.chatbot.repository.LoanRepository;
import com.nowshath.llm.chatbot.repository.TransactionRepository;

@ExtendWith(MockitoExtension.class)
class LoanPaymentAccountingTest {
    @Mock LoanRepository loans;
    @Mock TransactionRepository ledger;
    @Mock FinancialProfileRepository profiles;
    private LoanService service;
    private Loan loan;
    private LoanInstallment installment;

    @BeforeEach void setUp() {
        service = new LoanService(loans, ledger, profiles);
        loan = new Loan();
        loan.setLoanId("loan-1");
        loan.setUserId("user-1");
        loan.setLoanName("Home loan");
        loan.setStatus(LoanStatus.ACTIVE);
        loan.setCurrency("USD");
        loan.setPrincipalAmount(new BigDecimal("1000.00"));
        loan.setOutstandingPrincipal(new BigDecimal("1000.00"));
        loan.setTotalPrincipalPaid(new BigDecimal("0.00"));
        loan.setTotalInterestPaid(new BigDecimal("0.00"));
        installment = new LoanInstallment();
        installment.setInstallmentId("installment-1");
        installment.setLoanId("loan-1");
        installment.setTotalAmount(new BigDecimal("120.00"));
        installment.setAmountPaid(new BigDecimal("0.00"));
        installment.setInterestComponent(new BigDecimal("20.00"));
        installment.setPrincipalComponent(new BigDecimal("100.00"));
        installment.setStatus(InstallmentStatus.PENDING);
        when(loans.findLoanByIdAndUser("loan-1", "user-1"))
                .thenReturn(Optional.of(loan));
        when(loans.findInstallmentByIdAndUser("installment-1", "user-1"))
                .thenReturn(Optional.of(installment));
        when(loans.sumInterestPaidForInstallment("installment-1", "user-1"))
                .thenReturn(BigDecimal.ZERO);
        when(loans.sumPrincipalPaidForInstallment("installment-1", "user-1"))
                .thenReturn(BigDecimal.ZERO);
        when(ledger.insert(any())).thenAnswer(call -> call.getArgument(0));
        when(loans.insertPayment(any())).thenAnswer(call -> call.getArgument(0));
    }

    @Test void emiSplitsPrincipalLiabilityFromInterestExpense() {
        LoanPaymentRequest request = new LoanPaymentRequest();
        request.setPaymentType(LoanPaymentType.EMI);
        request.setInstallmentId("installment-1");
        request.setAmount(new BigDecimal("30.00"));
        request.setPaymentDate(LocalDate.of(2026, 6, 1));
        request.setPaymentMethod(PaymentMethod.BANK_TRANSFER);

        service.addPayment("user-1", "loan-1", request);

        ArgumentCaptor<LoanPayment> paymentCaptor = ArgumentCaptor.forClass(LoanPayment.class);
        verify(loans).insertPayment(paymentCaptor.capture());
        assertEquals(new BigDecimal("10.00"), paymentCaptor.getValue().getPrincipalComponent());
        assertEquals(new BigDecimal("20.00"), paymentCaptor.getValue().getInterestComponent());
        assertEquals("USD", paymentCaptor.getValue().getCurrency());
        assertEquals(new BigDecimal("990.00"), loan.getOutstandingPrincipal());
        assertEquals(new BigDecimal("10.00"), loan.getTotalPrincipalPaid());
        assertEquals(new BigDecimal("20.00"), loan.getTotalInterestPaid());

        ArgumentCaptor<Transaction> ledgerCaptor = ArgumentCaptor.forClass(Transaction.class);
        verify(ledger).insert(ledgerCaptor.capture());
        assertEquals(new BigDecimal("20.00"), ledgerCaptor.getValue().getAmount());
        assertEquals("USD", ledgerCaptor.getValue().getCurrency());
        verify(loans).updateInstallment(installment);
    }
}
