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
import org.springframework.web.server.ResponseStatusException;

import com.nowshath.llm.chatbot.dto.CreditCardPaymentRequest;
import com.nowshath.llm.chatbot.dto.CreditCardTransactionRequest;
import com.nowshath.llm.chatbot.entity.CreditCard;
import com.nowshath.llm.chatbot.entity.CreditCardPayment;
import com.nowshath.llm.chatbot.entity.CreditCardTransaction;
import com.nowshath.llm.chatbot.entity.CreditCardTransactionType;
import com.nowshath.llm.chatbot.entity.PaymentMethod;
import com.nowshath.llm.chatbot.entity.Transaction;
import com.nowshath.llm.chatbot.repository.CreditCardRepository;
import com.nowshath.llm.chatbot.repository.FinancialProfileRepository;
import com.nowshath.llm.chatbot.repository.TransactionRepository;

@ExtendWith(MockitoExtension.class)
class CreditCardCurrencyTest {
    @Mock CreditCardRepository cards;
    @Mock TransactionRepository ledger;
    @Mock FinancialProfileRepository profiles;
    private CreditCardService service;
    private CreditCard card;

    @BeforeEach void setUp() {
        service = new CreditCardService(cards, ledger, profiles);
        card = new CreditCard();
        card.setCardId("card-1");
        card.setUserId("user-1");
        card.setCurrency("USD");
    }

    @Test void purchaseAndRefundUseSelectedCardCurrencyAndRefundRemainsNegativeLedgerExpense() {
        stubOwnedCard();
        when(ledger.insert(any())).thenAnswer(call -> {
            Transaction tx = call.getArgument(0);
            return tx;
        });
        when(cards.insertTransaction(any())).thenAnswer(call -> call.getArgument(0));

        service.addTransaction("user-1", "card-1", request(CreditCardTransactionType.PURCHASE, "USD"));
        service.addTransaction("user-1", "card-1", request(CreditCardTransactionType.REFUND, null));
        service.addTransaction("user-1", "card-1", request(CreditCardTransactionType.FEE, null));
        service.addTransaction("user-1", "card-1", request(CreditCardTransactionType.INTEREST, null));

        ArgumentCaptor<Transaction> entries = ArgumentCaptor.forClass(Transaction.class);
        verify(ledger, times(4)).insert(entries.capture());
        assertEquals("USD", entries.getAllValues().get(0).getCurrency());
        assertEquals(new BigDecimal("10.00"), entries.getAllValues().get(0).getAmount());
        assertEquals("USD", entries.getAllValues().get(1).getCurrency());
        assertEquals(new BigDecimal("-10.00"), entries.getAllValues().get(1).getAmount());
        assertEquals(new BigDecimal("10.00"), entries.getAllValues().get(2).getAmount());
        assertEquals(new BigDecimal("10.00"), entries.getAllValues().get(3).getAmount());
        verify(profiles, never()).findByUserId(any());
    }

    @Test void cardOwnedByAnotherUserCannotBeUsed() {
        when(cards.findCardByIdAndUser("card-1", "user-2"))
                .thenReturn(Optional.empty());
        assertThrows(ResponseStatusException.class, () -> service.addTransaction(
                "user-2", "card-1", request(CreditCardTransactionType.PURCHASE, "USD")));
        verify(cards, never()).insertTransaction(any());
        verify(ledger, never()).insert(any());
    }

    @Test void mismatchedCurrencyIsRejectedAndCardPaymentUsesCardCurrency() {
        stubOwnedCard();
        assertThrows(ResponseStatusException.class, () -> service.addTransaction(
                "user-1", "card-1", request(CreditCardTransactionType.PURCHASE, "EUR")));
        verify(ledger, never()).insert(any());

        when(cards.insertPayment(any())).thenAnswer(call -> call.getArgument(0));
        CreditCardPaymentRequest payment = new CreditCardPaymentRequest();
        payment.setAmount(new BigDecimal("5.00"));
        payment.setPaymentDate(LocalDate.of(2026, 1, 1));
        payment.setPaymentMethod(PaymentMethod.BANK_TRANSFER);
        service.addPayment("user-1", "card-1", payment);

        ArgumentCaptor<CreditCardPayment> saved = ArgumentCaptor.forClass(CreditCardPayment.class);
        verify(cards).insertPayment(saved.capture());
        assertEquals("USD", saved.getValue().getCurrency());
        verify(ledger, never()).insert(any());
    }

    private CreditCardTransactionRequest request(CreditCardTransactionType type, String currency) {
        CreditCardTransactionRequest request = new CreditCardTransactionRequest();
        request.setTransactionType(type);
        request.setDescription("Card activity");
        request.setAmount(new BigDecimal("10.00"));
        request.setCurrency(currency);
        request.setTransactionDate(LocalDate.of(2026, 1, 1));
        return request;
    }

    private void stubOwnedCard() {
        when(cards.findCardByIdAndUser("card-1", "user-1"))
                .thenReturn(Optional.of(card));
    }
}
