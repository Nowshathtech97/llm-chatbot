
package com.nowshath.llm.chatbot.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.OffsetDateTime;

import org.springframework.stereotype.Service;

import com.nowshath.llm.chatbot.dto.AnalyticsOverviewResponse;
import com.nowshath.llm.chatbot.dto.CreditCardOverviewResponse;
import com.nowshath.llm.chatbot.dto.DashboardOverviewResponse;
import com.nowshath.llm.chatbot.dto.FinancialProfileResponse;
import com.nowshath.llm.chatbot.dto.InvestmentOverviewResponse;
import com.nowshath.llm.chatbot.dto.LoanOverviewResponse;
import com.nowshath.llm.chatbot.dto.MonthSummary;
import com.nowshath.llm.chatbot.dto.PayablesOverviewResponse;
import com.nowshath.llm.chatbot.dto.ReceivablesOverviewResponse;
import com.nowshath.llm.chatbot.dto.ReminderSummaryResponse;
import com.nowshath.llm.chatbot.entity.AccountType;

/**
 * Single consolidated dashboard read for the authenticated user.
 *
 * <p>It composes the existing per-domain overview services (analytics, credit
 * cards, loans, investments, business receivables / payables and reminders)
 * into one payload. The user is always the id passed in by the controller
 * (derived from the JWT subject) and every underlying service is user-scoped,
 * so no user can ever see another user's numbers.
 *
 * <p>No figure is converted or summed across currencies: each amount is surfaced
 * exactly as the owning service reported it, already scoped to the primary
 * currency. Business figures are only read for a BUSINESS account.
 * All arithmetic uses BigDecimal.
 */
@Service
public class DashboardService {

    private static final int MONEY_SCALE = 2;

    private final FinancialProfileService financialProfileService;
    private final AnalyticsService analyticsService;
    private final CreditCardService creditCardService;
    private final LoanService loanService;
    private final InvestmentService investmentService;
    private final BusinessInvoiceService businessInvoiceService;
    private final BusinessBillService businessBillService;
    private final ReminderService reminderService;

    public DashboardService(
            FinancialProfileService financialProfileService,
            AnalyticsService analyticsService,
            CreditCardService creditCardService,
            LoanService loanService,
            InvestmentService investmentService,
            BusinessInvoiceService businessInvoiceService,
            BusinessBillService businessBillService,
            ReminderService reminderService) {

        this.financialProfileService = financialProfileService;
        this.analyticsService = analyticsService;
        this.creditCardService = creditCardService;
        this.loanService = loanService;
        this.investmentService = investmentService;
        this.businessInvoiceService = businessInvoiceService;
        this.businessBillService = businessBillService;
        this.reminderService = reminderService;
    }

    // Assemble the consolidated dashboard payload for the authenticated user.
    public DashboardOverviewResponse overview(String userId) {

        FinancialProfileResponse profile =
                financialProfileService.getProfile(userId);

        AccountType accountType = profile.getAccountType();

        AnalyticsOverviewResponse analytics =
                analyticsService.overview(userId, null, null, null, null);

        DashboardOverviewResponse response = new DashboardOverviewResponse();

        response.setAccountType(
                accountType == null ? null : accountType.name());
        response.setCurrency(analytics.getCurrency());

        // Current-month cash flow, scoped to the primary currency.
        MonthSummary current = analytics.getCurrentMonth();

        response.setIncomeThisMonth(
                current == null ? zero() : scale(current.getIncome()));
        response.setExpenseThisMonth(
                current == null ? zero() : scale(current.getExpense()));
        response.setNetThisMonth(
                current == null ? zero() : scale(current.getSavings()));

        applyCreditCards(userId, response);
        applyLoans(userId, response);
        applyInvestments(userId, response);

        // Business figures are only meaningful for a business account; a
        // personal account keeps them at zero.
        if (accountType == AccountType.BUSINESS) {
            applyBusiness(userId, response);
        }

        applyReminders(userId, response);

        response.setGeneratedAt(OffsetDateTime.now().toString());

        return response;
    }

    private void applyCreditCards(
            String userId,
            DashboardOverviewResponse response) {

        CreditCardOverviewResponse overview = creditCardService.overview(userId);

        response.setCreditCardCount(overview.getCardCount());
        response.setCardOutstanding(scale(overview.getTotalOutstanding()));
        response.setCardLimit(scale(overview.getTotalCreditLimit()));
        response.setCardUtilizationPercent(
                scale(overview.getOverallUtilizationPercent()));
        response.setCardOverdueBills(overview.getOverdueBillCount());
    }

    private void applyLoans(
            String userId,
            DashboardOverviewResponse response) {

        LoanOverviewResponse overview = loanService.overview(userId);

        response.setLoanCount(overview.getLoanCount());
        response.setLoanOutstanding(scale(overview.getTotalOutstanding()));
        response.setMonthlyEmi(scale(overview.getMonthlyEmi()));
        response.setLoanOverdueInstallments(overview.getOverdueInstallmentCount());
    }

    private void applyInvestments(
            String userId,
            DashboardOverviewResponse response) {

        InvestmentOverviewResponse overview = investmentService.overview(userId);

        response.setInvestmentCount(overview.getInvestmentCount());
        response.setTotalInvested(scale(overview.getTotalInvested()));
        response.setTotalCurrentValue(scale(overview.getTotalCurrentValue()));
        response.setTotalUnrealizedPnl(scale(overview.getTotalUnrealizedPnl()));
        response.setTotalRealizedPnl(scale(overview.getTotalRealizedPnl()));
    }

    private void applyBusiness(
            String userId,
            DashboardOverviewResponse response) {

        ReceivablesOverviewResponse receivables =
                businessInvoiceService.receivablesOverview(userId);

        response.setReceivablesOutstanding(
                scale(receivables.getTotalOutstanding()));
        response.setReceivablesOverdue(scale(receivables.getOverdueAmount()));
        response.setInvoiceOverdueCount(receivables.getOverdueCount());

        PayablesOverviewResponse payables =
                businessBillService.payablesOverview(userId);

        response.setPayablesOutstanding(scale(payables.getTotalOutstanding()));
        response.setPayablesOverdue(scale(payables.getOverdueAmount()));
        response.setBillOverdueCount(payables.getOverdueCount());
    }

    private void applyReminders(
            String userId,
            DashboardOverviewResponse response) {

        ReminderSummaryResponse summary = reminderService.summary(userId);

        response.setPendingReminders(summary.getTotalPending());
        response.setOverdueReminders(summary.getOverdueCount());
    }

    private BigDecimal scale(BigDecimal value) {

        return (value == null ? BigDecimal.ZERO : value)
                .setScale(MONEY_SCALE, RoundingMode.HALF_UP);
    }

    private BigDecimal zero() {
        return BigDecimal.ZERO.setScale(MONEY_SCALE);
    }
}
