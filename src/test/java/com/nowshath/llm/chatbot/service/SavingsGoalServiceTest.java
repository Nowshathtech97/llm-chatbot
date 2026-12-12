package com.nowshath.llm.chatbot.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import com.nowshath.llm.chatbot.entity.FinancialProfile;
import com.nowshath.llm.chatbot.dto.SavingsGoalRequest;
import com.nowshath.llm.chatbot.repository.FinancialProfileRepository;
import com.nowshath.llm.chatbot.repository.SavingsGoalRepository;
import com.nowshath.llm.chatbot.repository.SavingsGoalRepository.Goal;
import com.nowshath.llm.chatbot.repository.SavingsGoalRepository.HistorySnapshot;

@ExtendWith(MockitoExtension.class)
class SavingsGoalServiceTest {
    @Mock SavingsGoalRepository repository;
    @Mock FinancialProfileRepository profiles;
    @InjectMocks SavingsGoalService service;

    @Test
    void dividesEstimatedCapacityAcrossActiveGoalsAndUsesDateTarget() {
        LocalDate due = LocalDate.now().plusDays(120);
        when(repository.list("u1", "INR")).thenReturn(List.of(
                new Goal("g1", "Trip", new BigDecimal("1000"), new BigDecimal("200"), "INR", due),
                new Goal("g2", "Laptop", new BigDecimal("1000"), BigDecimal.ZERO, "INR", due)));
        LocalDate windowStart = LocalDate.now().minusDays(89);
        LocalDate windowEnd = LocalDate.now();
        when(repository.historySnapshot(eq("u1"), eq("INR"), any(LocalDate.class), any(LocalDate.class)))
                .thenReturn(new HistorySnapshot(new BigDecimal("400.00"), 13, 13, 13,
                        windowStart, windowEnd.minusDays(5)));

        var result = service.list("u1", "INR");

        assertEquals(new BigDecimal("800.00"), result.goals().get(0).remainingAmount());
        assertEquals(LocalDate.now().plusMonths(13), result.goals().get(0).estimatedCompletionDate());
        assertEquals(new BigDecimal("250.00"), result.goals().get(1).monthlyTarget().setScale(2));
        assertEquals("OFF_TRACK", result.goals().get(0).status());
        assertEquals(new BigDecimal("133.33"), result.monthlySavingsCapacity());
        assertEquals(84, result.historyDays());
        assertEquals(true, result.historyReliable());
        verify(repository).list("u1", "INR");
    }

    @Test
    void defaultsToUsersCurrencyAndKeepsOtherCurrenciesIsolated() {
        FinancialProfile profile = new FinancialProfile();
        profile.setDefaultCurrency("EUR");
        when(profiles.findByUserId("u1")).thenReturn(Optional.of(profile));
        when(repository.list("u1", "EUR")).thenReturn(List.of());
        when(repository.historySnapshot(eq("u1"), eq("EUR"), any(LocalDate.class), any(LocalDate.class)))
                .thenReturn(new HistorySnapshot(BigDecimal.ZERO, 0, 0, 0, null, null));

        var response = service.list("u1", null);
        assertEquals(List.of(), response.goals());
        assertNull(response.monthlySavingsCapacity());
        assertEquals(false, response.historyReliable());
        verify(repository).list("u1", "EUR");
    }

    @Test
    void keepsHistorySnapshotsSeparateByCurrency() {
        LocalDate start = LocalDate.now().minusDays(89);
        LocalDate end = LocalDate.now();
        when(repository.list("u1", "EUR")).thenReturn(List.of());
        when(repository.list("u1", "USD")).thenReturn(List.of());
        when(repository.historySnapshot("u1", "EUR", start, end))
                .thenReturn(new HistorySnapshot(BigDecimal.ZERO, 0, 0, 0, null, null));
        when(repository.historySnapshot("u1", "USD", start, end))
                .thenReturn(new HistorySnapshot(new BigDecimal("900.00"), 13, 13, 13,
                        start, end.minusDays(5)));

        var eur = service.list("u1", "EUR");
        var usd = service.list("u1", "USD");

        assertEquals("EUR", eur.currency());
        assertNull(eur.monthlySavingsCapacity());
        assertEquals("USD", usd.currency());
        assertEquals(new BigDecimal("300.00"), usd.monthlySavingsCapacity());
        verify(repository).historySnapshot("u1", "EUR", start, end);
        verify(repository).historySnapshot("u1", "USD", start, end);
    }

    @Test
    void rejectsUnsupportedCurrency() {
        assertThrows(ResponseStatusException.class, () -> service.list("u1", "JPY"));
    }

    @Test
    void rejectsSavedAmountThatExceedsTargetAfterCentRounding() {
        SavingsGoalRequest request = new SavingsGoalRequest();
        request.setName("Reserve");
        request.setTargetAmount(new BigDecimal("100.004"));
        request.setSavedAmount(new BigDecimal("100.005"));
        request.setTargetDate(LocalDate.now().plusDays(30));

        assertThrows(ResponseStatusException.class, () -> service.create("u1", request));
        verifyNoInteractions(repository);
    }

    @Test
    void completedGoalDoesNotInventEstimatedCompletionDate() {
        LocalDate targetDate = LocalDate.of(2026, 6, 1);
        when(repository.list("u1", "INR")).thenReturn(List.of(
                new Goal("g1", "Reserve", new BigDecimal("500.00"),
                        new BigDecimal("500.00"), "INR", targetDate)));
        when(repository.historySnapshot(eq("u1"), eq("INR"), any(LocalDate.class), any(LocalDate.class)))
                .thenReturn(new HistorySnapshot(BigDecimal.ZERO, 0, 0, 0, null, null));

        var response = service.list("u1", "INR").goals().get(0);

        assertEquals(new BigDecimal("500.00"), response.savedAmount());
        assertEquals(new BigDecimal("500.00"), response.targetAmount());
        assertEquals(new BigDecimal("0.00"), response.remainingAmount());
        assertEquals(new BigDecimal("100.00"), response.progressPercent());
        assertEquals("COMPLETED", response.status());
        assertNull(response.estimatedCompletionDate());
    }

    @Test
    void marksShortHistoryIncompleteAndDoesNotLabelGoalOffTrack() {
        LocalDate due = LocalDate.now().plusDays(120);
        when(repository.list("u1", "INR")).thenReturn(List.of(
                new Goal("g1", "Reserve", new BigDecimal("1000"), BigDecimal.ZERO, "INR", due)));
        LocalDate windowEnd = LocalDate.now();
        when(repository.historySnapshot(eq("u1"), eq("INR"), any(LocalDate.class), any(LocalDate.class)))
                .thenReturn(new HistorySnapshot(new BigDecimal("300.00"), 4, 4, 3,
                        windowEnd.minusDays(23), windowEnd));

        var response = service.list("u1", "INR");

        assertEquals(23, response.historyDays());
        assertEquals(false, response.historyReliable());
        assertEquals("INSUFFICIENT_HISTORY", response.goals().get(0).status());
        assertNull(response.monthlySavingsCapacity());
        assertNull(response.goals().get(0).estimatedCompletionDate());
    }
}
