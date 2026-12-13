package com.nowshath.llm.chatbot.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import com.nowshath.llm.chatbot.dto.InvoicePaymentRequest;
import com.nowshath.llm.chatbot.entity.BusinessInvoice;
import com.nowshath.llm.chatbot.entity.FinancialProfile;
import com.nowshath.llm.chatbot.entity.InvoiceStatus;
import com.nowshath.llm.chatbot.entity.PaymentMethod;
import com.nowshath.llm.chatbot.repository.BusinessInvoiceRepository;
import com.nowshath.llm.chatbot.repository.FinancialProfileRepository;
import com.nowshath.llm.chatbot.repository.TransactionRepository;

@ExtendWith(MockitoExtension.class)
class BusinessCustomerPaymentAccountingTest {
    @Mock BusinessInvoiceRepository invoices;
    @Mock TransactionRepository ledger;
    @Mock FinancialProfileRepository profiles;

    @Test void partialAndCompleteReceiptsReduceReceivableWithoutRecognizingRevenueAgain() {
        BusinessInvoiceService service = new BusinessInvoiceService(invoices, ledger, profiles);
        BusinessInvoice issued = invoice("invoice-1", "USD", "100.00", "0.00", InvoiceStatus.ISSUED);
        BusinessInvoice foreign = invoice("invoice-eur", "EUR", "500.00", "0.00", InvoiceStatus.ISSUED);
        BusinessInvoice draft = invoice("invoice-draft", "USD", "300.00", "0.00", InvoiceStatus.DRAFT);
        BusinessInvoice cancelled = invoice("invoice-cancelled", "USD", "200.00", "0.00", InvoiceStatus.CANCELLED);
        when(invoices.findInvoiceByIdAndUser("invoice-1", "owner"))
                .thenReturn(Optional.of(issued));
        when(invoices.insertPayment(any())).thenAnswer(call -> call.getArgument(0));
        when(invoices.findInvoicesByUser("owner"))
                .thenReturn(List.of(issued, foreign, draft, cancelled));
        when(invoices.paidByInvoiceForUser("owner")).thenAnswer(call ->
                Map.of("invoice-1", issued.getAmountPaid(), "invoice-eur", BigDecimal.ZERO,
                        "invoice-draft", BigDecimal.ZERO, "invoice-cancelled", BigDecimal.ZERO));
        when(invoices.findItemsByInvoice(anyString())).thenReturn(List.of());
        FinancialProfile profile = new FinancialProfile();
        profile.setDefaultCurrency("USD");
        when(profiles.findByUserId("owner")).thenReturn(Optional.of(profile));

        var partial = service.addPayment("owner", "invoice-1", payment("40.00"));
        assertEquals("USD", partial.getCurrency());
        assertEquals(InvoiceStatus.PARTIALLY_PAID, issued.getStatus());
        assertEquals(new BigDecimal("60.00"), service.receivablesOverview("owner").getTotalOutstanding());

        service.addPayment("owner", "invoice-1", payment("60.00"));
        assertEquals(InvoiceStatus.PAID, issued.getStatus());
        var totals = service.receivablesOverview("owner");
        assertEquals("USD", totals.getCurrency());
        assertEquals(4, totals.getInvoiceCount());
        assertEquals(new BigDecimal("100.00"), totals.getTotalInvoiced());
        assertEquals(new BigDecimal("100.00"), totals.getTotalCollected());
        assertEquals(new BigDecimal("0.00"), totals.getTotalOutstanding());
        verify(invoices, times(2)).insertPayment(any());
        verify(invoices, times(2)).updateInvoice(issued);
        verify(ledger, never()).insert(any());
        verify(invoices, times(2)).findInvoiceByIdAndUser("invoice-1", "owner");
    }

    @Test void anotherUsersInvoiceCannotReceivePayment() {
        when(invoices.findInvoiceByIdAndUser("invoice-1", "attacker"))
                .thenReturn(Optional.empty());
        BusinessInvoiceService service = new BusinessInvoiceService(invoices, ledger, profiles);
        assertThrows(ResponseStatusException.class,
                () -> service.addPayment("attacker", "invoice-1", payment("10.00")));
        verify(invoices, never()).insertPayment(any());
        verify(ledger, never()).insert(any());
    }

    private InvoicePaymentRequest payment(String amount) {
        InvoicePaymentRequest request = new InvoicePaymentRequest();
        request.setAmount(new BigDecimal(amount));
        request.setPaymentDate(LocalDate.now());
        request.setPaymentMethod(PaymentMethod.BANK_TRANSFER);
        return request;
    }

    private BusinessInvoice invoice(String id, String currency, String total, String paid,
            InvoiceStatus status) {
        BusinessInvoice invoice = new BusinessInvoice();
        invoice.setInvoiceId(id);
        invoice.setUserId("owner");
        invoice.setInvoiceNumber(id);
        invoice.setInvoiceDate(LocalDate.now());
        invoice.setDueDate(LocalDate.now().plusDays(30));
        invoice.setSubtotal(new BigDecimal(total));
        invoice.setDiscountTotal(BigDecimal.ZERO);
        invoice.setTaxTotal(BigDecimal.ZERO);
        invoice.setTotalAmount(new BigDecimal(total));
        invoice.setAmountPaid(new BigDecimal(paid));
        invoice.setCurrency(currency);
        invoice.setStatus(status);
        return invoice;
    }
}
