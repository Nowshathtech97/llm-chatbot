package com.nowshath.llm.chatbot.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.List;
import java.util.Locale;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.nowshath.llm.chatbot.dto.SavingsGoalRequest;
import com.nowshath.llm.chatbot.dto.SavingsGoalResponse;
import com.nowshath.llm.chatbot.dto.SavingsPlannerResponse;
import com.nowshath.llm.chatbot.entity.FinancialProfile;
import com.nowshath.llm.chatbot.repository.FinancialProfileRepository;
import com.nowshath.llm.chatbot.repository.SavingsGoalRepository;
import com.nowshath.llm.chatbot.repository.SavingsGoalRepository.Goal;
import com.nowshath.llm.chatbot.repository.SavingsGoalRepository.HistorySnapshot;

/**
 * Savings capacity is estimated from the user's scoped cash-flow ledger, not a
 * bank balance. Generic manual INCOME/EXPENSE rows have no structured transfer
 * subtype, so manually entered transfers can be indistinguishable from regular
 * cash flow. Negative expenses contribute only when linked to a typed credit
 * card REFUND record; other unverified negative expenses are ignored.
 */
@Service
public class SavingsGoalService {
    private static final BigDecimal ZERO = new BigDecimal("0.00");
    private final SavingsGoalRepository goals;
    private final FinancialProfileRepository profiles;

    public SavingsGoalService(SavingsGoalRepository goals, FinancialProfileRepository profiles) {
        this.goals = goals;
        this.profiles = profiles;
    }

    public SavingsPlannerResponse list(String userId, String requestedCurrency) {
        String currency = currency(userId, requestedCurrency);
        List<Goal> rows = goals.list(userId, currency);
        HistorySnapshot snapshot = goals.historySnapshot(
                userId, currency, LocalDate.now().minusDays(89), LocalDate.now());
        SavingsHistoryQuality.Assessment quality = SavingsHistoryQuality.assess(
                snapshot.transactionCount(), snapshot.distinctDates(), snapshot.distinctWeeks(),
                snapshot.firstDate(), snapshot.lastDate(), LocalDate.now().minusDays(89), LocalDate.now());
        BigDecimal monthlyCapacity = quality.reliable()
                ? snapshot.netCapacity().multiply(BigDecimal.valueOf(30))
                    .divide(BigDecimal.valueOf(SavingsHistoryQuality.WINDOW_DAYS), 2, RoundingMode.HALF_UP)
                : null;
        int activeGoals = (int) rows.stream().filter(g -> g.saved().compareTo(g.target()) < 0).count();
        BigDecimal allocated = activeGoals == 0 || monthlyCapacity == null ? ZERO
                : monthlyCapacity.divide(BigDecimal.valueOf(activeGoals), 2, RoundingMode.DOWN);
        List<SavingsGoalResponse> goalResponses = rows.stream()
                .map(g -> response(g, allocated, quality, monthlyCapacity)).toList();
        return new SavingsPlannerResponse(currency, goalResponses, monthlyCapacity,
                quality.calendarSpanDays(), quality.transactionCount(), quality.distinctDates(), quality.reliable());
    }

    public SavingsGoalResponse create(String userId, SavingsGoalRequest request) {
        validateAmounts(request);
        String currency = currency(userId, request.getCurrency());
        String id = UUID.randomUUID().toString();
        goals.insert(id, userId, request,
                money(request.getTargetAmount()), money(request.getSavedAmount()), currency);
        return list(userId, currency).goals().stream().filter(g -> g.goalId().equals(id)).findFirst().orElseThrow();
    }

    public SavingsGoalResponse update(String userId, String id, SavingsGoalRequest request) {
        validateAmounts(request);
        String currency = currency(userId, request.getCurrency());
        if (goals.update(userId, id, request, money(request.getTargetAmount()),
                money(request.getSavedAmount()), currency) == 0) throw notFound();
        return list(userId, currency).goals().stream().filter(g -> g.goalId().equals(id)).findFirst().orElseThrow();
    }

    public void delete(String userId, String id) {
        if (goals.delete(userId, id) == 0) throw notFound();
    }

    private SavingsGoalResponse response(Goal g, BigDecimal allocated,
            SavingsHistoryQuality.Assessment quality, BigDecimal monthlyCapacity) {
        BigDecimal remaining = g.target().subtract(g.saved()).max(ZERO).setScale(2, RoundingMode.HALF_UP);
        BigDecimal percent = g.saved().multiply(BigDecimal.valueOf(100))
                .divide(g.target(), 2, RoundingMode.HALF_UP).min(BigDecimal.valueOf(100));
        long days = Math.max(1, ChronoUnit.DAYS.between(LocalDate.now(), g.targetDate()));
        long months = Math.max(1, (days + 29) / 30);
        BigDecimal monthlyTarget = remaining.divide(BigDecimal.valueOf(months), 2, RoundingMode.CEILING);
        LocalDate estimate = null;
        if (remaining.signum() > 0 && quality.reliable() && allocated.signum() > 0) {
            long completionMonths = remaining.divide(allocated, 0, RoundingMode.CEILING).longValue();
            estimate = LocalDate.now().plusMonths(completionMonths);
        }
        String status = remaining.signum() == 0 ? "COMPLETED"
                : g.targetDate().isBefore(LocalDate.now()) ? "OVERDUE"
                : !quality.reliable() ? "INSUFFICIENT_HISTORY"
                : allocated.compareTo(monthlyTarget) >= 0 && monthlyCapacity.signum() > 0 ? "ON_TRACK" : "OFF_TRACK";
        return new SavingsGoalResponse(g.id(), g.name(), g.target(), g.saved(), remaining,
                g.currency(), g.targetDate(), monthlyTarget, estimate, status, percent,
                monthlyCapacity, quality.calendarSpanDays(), quality.reliable());
    }

    private String currency(String userId, String requested) {
        String code = requested == null || requested.isBlank()
                ? profiles.findByUserId(userId).map(FinancialProfile::getDefaultCurrency).orElse("INR")
                : requested.trim().toUpperCase(Locale.ROOT);
        if (!FinancialProfileService.SUPPORTED_CURRENCIES.contains(code))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unsupported currency");
        return code;
    }
    private void validateAmounts(SavingsGoalRequest request) {
        if (request.getTargetAmount() == null || request.getSavedAmount() == null
                || request.getTargetAmount().signum() <= 0 || request.getSavedAmount().signum() < 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Target must be positive and saved amount cannot be negative");
        }
        BigDecimal target = money(request.getTargetAmount());
        BigDecimal saved = money(request.getSavedAmount());
        if (target.signum() <= 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Target must be at least one minor currency unit");
        }
        if (saved.compareTo(target) > 0) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST,
                    "Saved amount cannot exceed the goal target");
        }
    }
    private BigDecimal money(BigDecimal n) { return n.setScale(2, RoundingMode.HALF_UP); }
    private ResponseStatusException notFound() {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, "Savings goal not found");
    }
}
