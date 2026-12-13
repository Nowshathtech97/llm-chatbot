package com.nowshath.llm.chatbot.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.nowshath.llm.chatbot.dto.InvestmentTransactionRequest;
import com.nowshath.llm.chatbot.dto.InvestmentTransactionResponse;
import com.nowshath.llm.chatbot.dto.InvestmentValuationRequest;
import com.nowshath.llm.chatbot.entity.AssetType;
import com.nowshath.llm.chatbot.entity.Investment;
import com.nowshath.llm.chatbot.entity.InvestmentTransaction;
import com.nowshath.llm.chatbot.entity.InvestmentTransactionType;
import com.nowshath.llm.chatbot.repository.FinancialProfileRepository;
import com.nowshath.llm.chatbot.repository.InvestmentRepository;

@ExtendWith(MockitoExtension.class)
class InvestmentReplayTest {
    @Mock InvestmentRepository repository;
    @Mock FinancialProfileRepository profiles;
    private InvestmentService service;
    private Investment investment;
    private InvestmentTransactionResponse lastResponse;
    private final List<InvestmentTransaction> history = new ArrayList<>();

    @BeforeEach void setUp() {
        service = new InvestmentService(repository, profiles);
        investment = new Investment();
        investment.setInvestmentId("holding-1");
        investment.setUserId("user-1");
        investment.setName("Test holding");
        investment.setAssetType(AssetType.IN_STOCK);
        investment.setCurrency("USD");
        investment.setQuantity(new BigDecimal("0.000000"));
        investment.setAvgCost(new BigDecimal("0.000000"));
        investment.setInvestedAmount(new BigDecimal("0.00"));
        investment.setRealizedPnl(new BigDecimal("0.00"));
        when(repository.findInvestmentByIdAndUser("holding-1", "user-1"))
                .thenReturn(Optional.of(investment));
    }

    @Test void weightedAverageSalePnlIsRewrittenAfterBackdatedBuyAndDelete() {
        when(repository.findTransactionsByInvestment("holding-1", "user-1"))
                .thenAnswer(call -> new ArrayList<>(history));
        when(repository.insertTransaction(any())).thenAnswer(call -> {
            InvestmentTransaction tx = call.getArgument(0);
            history.add(tx);
            return tx;
        });
        when(repository.findTransactionByIdAndUser(anyString(), eq("user-1")))
                .thenAnswer(call -> history.stream()
                        .filter(tx -> call.getArgument(0).equals(tx.getInvestmentTransactionId()))
                        .findFirst());
        buy("buy-1", "10", "10", LocalDate.of(2025, 1, 1));
        buy("buy-2", "10", "20", LocalDate.of(2025, 2, 1));
        InvestmentTransaction sale = sell("sale-1", "5", "30", LocalDate.of(2025, 3, 1));
        InvestmentTransaction secondSale = sell("sale-2", "5", "32", LocalDate.of(2025, 4, 1));
        assertEquals(new BigDecimal("75.00"), sale.getRealizedPnl());
        assertEquals(new BigDecimal("85.00"), secondSale.getRealizedPnl());
        assertEquals(new BigDecimal("85.00"), lastResponse.getRealizedPnl());
        assertEquals(new BigDecimal("160.00"), investment.getRealizedPnl());

        InvestmentTransaction backdated = buy("buy-backdated", "10", "5", LocalDate.of(2025, 1, 15));
        assertEquals(new BigDecimal("91.67"), sale.getRealizedPnl());
        assertEquals(new BigDecimal("101.67"), secondSale.getRealizedPnl());
        assertEquals(new BigDecimal("193.34"), investment.getRealizedPnl());
        verify(repository, atLeast(1)).updateTransactionRealizedPnl(
                eq("sale-1"), eq("holding-1"), eq("user-1"), eq(new BigDecimal("91.67")));

        when(repository.findTransactionByIdAndUser("buy-backdated", "user-1"))
                .thenReturn(Optional.of(backdated));
        when(repository.deleteTransactionByIdAndUser("buy-backdated", "user-1"))
                .thenAnswer(call -> {
                    history.remove(backdated);
                    return 1;
                });
        service.deleteTransaction("user-1", "holding-1", "buy-backdated");
        assertEquals(new BigDecimal("75.00"), sale.getRealizedPnl());
        assertEquals(new BigDecimal("85.00"), secondSale.getRealizedPnl());
        assertEquals(new BigDecimal("160.00"), investment.getRealizedPnl());
        verify(repository, times(2)).updateTransactionRealizedPnl(
                "sale-1", "holding-1", "user-1", new BigDecimal("75.00"));
        assertEquals(new BigDecimal("15.000000"), investment.getAvgCost());
    }

    @Test void currencyMismatchAndCrossUserHoldingAreRejected() {
        when(repository.findInvestmentByIdAndUser("holding-1", "user-2"))
                .thenReturn(Optional.empty());
        InvestmentTransactionRequest request = request(InvestmentTransactionType.BUY,
                "1", "10", LocalDate.of(2025, 1, 1));
        request.setCurrency("EUR");
        assertThrows(org.springframework.web.server.ResponseStatusException.class,
                () -> service.addTransaction("user-1", "holding-1", request));
        assertThrows(org.springframework.web.server.ResponseStatusException.class,
                () -> service.addTransaction("user-2", "holding-1", request));
        verify(repository, never()).insertTransaction(any());
    }

    @Test void valuationIsRecordedAsManualAndDoesNotChangeTradePnl() {
        investment.setQuantity(new BigDecimal("2.000000"));
        investment.setRealizedPnl(new BigDecimal("12.00"));
        when(repository.insertValuation(any())).thenAnswer(call -> call.getArgument(0));
        InvestmentValuationRequest request = new InvestmentValuationRequest();
        request.setValue(new BigDecimal("35.00"));

        var response = service.addValuation("user-1", "holding-1", request);

        assertEquals("MANUAL", response.getSource());
        assertEquals(new BigDecimal("35.00"), response.getValue());
        assertEquals(new BigDecimal("12.00"), investment.getRealizedPnl());
        verify(repository).updateInvestment(investment);
    }

    private InvestmentTransaction buy(String id, String quantity, String price, LocalDate date) {
        return add(id, request(InvestmentTransactionType.BUY, quantity, price, date));
    }

    private InvestmentTransaction sell(String id, String quantity, String price, LocalDate date) {
        return add(id, request(InvestmentTransactionType.SELL, quantity, price, date));
    }

    private InvestmentTransaction add(String id, InvestmentTransactionRequest request) {
        lastResponse = service.addTransaction("user-1", "holding-1", request);
        InvestmentTransaction saved = history.get(history.size() - 1);
        saved.setInvestmentTransactionId(id);
        return saved;
    }

    private InvestmentTransactionRequest request(InvestmentTransactionType type,
            String quantity, String price, LocalDate date) {
        InvestmentTransactionRequest request = new InvestmentTransactionRequest();
        request.setTransactionType(type);
        request.setQuantity(new BigDecimal(quantity));
        request.setPrice(new BigDecimal(price));
        request.setTransactionDate(date);
        request.setCurrency("USD");
        return request;
    }
}
