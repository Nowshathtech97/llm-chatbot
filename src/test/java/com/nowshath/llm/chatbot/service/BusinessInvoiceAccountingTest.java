package com.nowshath.llm.chatbot.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.nowshath.llm.chatbot.entity.BusinessInvoice;
import com.nowshath.llm.chatbot.entity.InvoiceStatus;
import com.nowshath.llm.chatbot.entity.Transaction;
import com.nowshath.llm.chatbot.entity.TransactionType;
import com.nowshath.llm.chatbot.repository.BusinessInvoiceRepository;
import com.nowshath.llm.chatbot.repository.FinancialProfileRepository;
import com.nowshath.llm.chatbot.repository.TransactionRepository;

@ExtendWith(MockitoExtension.class)
class BusinessInvoiceAccountingTest {
    @Mock BusinessInvoiceRepository invoices;
    @Mock TransactionRepository ledger;
    @Mock FinancialProfileRepository profiles;

    @Test void issuingInvoiceRecognizesRevenueOnceAndKeepsItsCurrency() {
        BusinessInvoiceService service = new BusinessInvoiceService(invoices, ledger, profiles);
        BusinessInvoice invoice = new BusinessInvoice();
        invoice.setInvoiceId("invoice-1");
        invoice.setUserId("business-user");
        invoice.setInvoiceNumber("INV-1");
        invoice.setStatus(InvoiceStatus.DRAFT);
        invoice.setCurrency("USD");
        invoice.setInvoiceDate(LocalDate.of(2026, 1, 10));
        invoice.setDueDate(LocalDate.now().plusDays(30));
        invoice.setTotalAmount(new BigDecimal("125.00"));
        invoice.setAmountPaid(new BigDecimal("0.00"));
        when(invoices.findInvoiceByIdAndUser("invoice-1", "business-user"))
                .thenReturn(Optional.of(invoice));
        when(invoices.findItemsByInvoice("invoice-1")).thenReturn(List.of());
        when(ledger.insert(any())).thenAnswer(call -> {
            Transaction transaction = call.getArgument(0);
            transaction.setTransactionId("revenue-ledger-1");
            return transaction;
        });

        var response = service.issueInvoice("business-user", "invoice-1");

        assertEquals(InvoiceStatus.ISSUED, response.getStatus());
        assertEquals("revenue-ledger-1", invoice.getLedgerTransactionId());
        ArgumentCaptor<Transaction> transaction = ArgumentCaptor.forClass(Transaction.class);
        verify(ledger, times(1)).insert(transaction.capture());
        assertEquals(TransactionType.INCOME, transaction.getValue().getTransactionType());
        assertEquals(new BigDecimal("125.00"), transaction.getValue().getAmount());
        assertEquals("USD", transaction.getValue().getCurrency());
    }
}
