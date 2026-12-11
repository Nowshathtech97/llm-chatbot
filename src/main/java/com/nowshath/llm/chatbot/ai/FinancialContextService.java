package com.nowshath.llm.chatbot.ai;

import java.math.BigDecimal;
import java.math.RoundingMode;

import org.springframework.stereotype.Service;

import com.nowshath.llm.chatbot.dto.AnalyticsOverviewResponse;
import com.nowshath.llm.chatbot.dto.CreditCardOverviewResponse;
import com.nowshath.llm.chatbot.dto.CurrencyTotal;
import com.nowshath.llm.chatbot.dto.FinancialProfileResponse;
import com.nowshath.llm.chatbot.dto.InvestmentOverviewResponse;
import com.nowshath.llm.chatbot.dto.LoanOverviewResponse;
import com.nowshath.llm.chatbot.dto.PayablesOverviewResponse;
import com.nowshath.llm.chatbot.dto.ReceivablesOverviewResponse;
import com.nowshath.llm.chatbot.dto.ReminderSummaryResponse;
import com.nowshath.llm.chatbot.entity.AccountType;
import com.nowshath.llm.chatbot.service.AnalyticsService;
import com.nowshath.llm.chatbot.service.BusinessBillService;
import com.nowshath.llm.chatbot.service.BusinessInvoiceService;
import com.nowshath.llm.chatbot.service.CreditCardService;
import com.nowshath.llm.chatbot.service.FinancialProfileService;
import com.nowshath.llm.chatbot.service.InvestmentService;
import com.nowshath.llm.chatbot.service.LoanService;
import com.nowshath.llm.chatbot.service.ReminderService;

/**
 * Builds a compact, plain-text snapshot of the authenticated user's own
 * financial data for the AI system prompt.
 *
 * <p>It only ever reads data for the {@code userId} it is given (every
 * underlying service is user-scoped), never fabricates numbers and never sums
 * across currencies: each figure is taken from the per-currency fields the
 * overview services already produce. Rate/utilisation figures guard against
 * division by zero inside those services.
 */
@Service
public class FinancialContextService {

    private static final int MONEY_SCALE = 2;
    private static final String NONE = "none";

    private final FinancialProfileService financialProfileService;
    private final AnalyticsService analyticsService;
    private final CreditCardService creditCardService;
    private final LoanService loanService;
    private final InvestmentService investmentService;
    private final BusinessInvoiceService businessInvoiceService;
    private final BusinessBillService businessBillService;
    private final ReminderService reminderService;

    public FinancialContextService(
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

    public String buildContext(String userId) {

        StringBuilder context = new StringBuilder();

        FinancialProfileResponse profile =
                financialProfileService.getProfile(userId);

        AccountType accountType = profile.getAccountType();
        String currency = profile.getDefaultCurrency();

        context.append("Account type: ")
                .append(accountType != null ? accountType.name() : "UNKNOWN")
                .append('\n');
        context.append("Default currency: ")
                .append(currency != null ? currency : "INR")
                .append('\n');

        appendCashFlow(userId, context);
        appendCreditCards(userId, context);
        appendLoans(userId, context);
        appendInvestments(userId, context);

        if (accountType == AccountType.BUSINESS) {
            appendBusiness(userId, context);
        }

        appendReminders(userId, context);

        return context.toString().trim();
    }

    private void appendCashFlow(String userId, StringBuilder context) {

        AnalyticsOverviewResponse analytics =
                analyticsService.overview(userId, null, null, null, null);

        CurrencyTotal totals = analytics.getTotals();

        context.append("\n[Income and expenses]\n");

        if (totals != null && totals.getTransactionCount() > 0) {
            context.append("Income: ")
                    .append(money(totals.getTotalIncome()))
                    .append(' ')
                    .append(totals.getCurrency())
                    .append('\n');
            context.append("Expenses: ")
                    .append(money(totals.getTotalExpense()))
                    .append(' ')
                    .append(totals.getCurrency())
                    .append('\n');
            context.append("Net cash flow: ")
                    .append(money(totals.getNetCashFlow()))
                    .append(' ')
                    .append(totals.getCurrency())
                    .append('\n');
        } else {
            context.append(NONE).append('\n');
        }
    }

    private void appendCreditCards(String userId, StringBuilder context) {

        CreditCardOverviewResponse overview = creditCardService.overview(userId);

        context.append("\n[Credit cards]\n");

        if (overview.getCardCount() > 0) {
            context.append("Cards: ")
                    .append(overview.getCardCount())
                    .append(" (")
                    .append(overview.getActiveCardCount())
                    .append(" active)\n");
            context.append("Total outstanding: ")
                    .append(money(overview.getTotalOutstanding()))
                    .append(' ')
                    .append(overview.getCurrency())
                    .append('\n');
            context.append("Overall utilisation: ")
                    .append(money(overview.getOverallUtilizationPercent()))
                    .append("%\n");
            context.append("Total minimum due: ")
                    .append(money(overview.getTotalMinimumDue()))
                    .append(' ')
                    .append(overview.getCurrency())
                    .append('\n');
            context.append("Overdue bills: ")
                    .append(overview.getOverdueBillCount())
                    .append('\n');
        } else {
            context.append(NONE).append('\n');
        }
    }

    private void appendLoans(String userId, StringBuilder context) {

        LoanOverviewResponse overview = loanService.overview(userId);

        context.append("\n[Loans]\n");

        if (overview.getLoanCount() > 0) {
            context.append("Loans: ")
                    .append(overview.getLoanCount())
                    .append(" (")
                    .append(overview.getActiveLoanCount())
                    .append(" active)\n");
            context.append("Total outstanding: ")
                    .append(money(overview.getTotalOutstanding()))
                    .append(' ')
                    .append(overview.getCurrency())
                    .append('\n');
            context.append("Monthly EMI: ")
                    .append(money(overview.getMonthlyEmi()))
                    .append(' ')
                    .append(overview.getCurrency())
                    .append('\n');
            context.append("Overdue installments: ")
                    .append(overview.getOverdueInstallmentCount())
                    .append('\n');
        } else {
            context.append(NONE).append('\n');
        }
    }

    private void appendInvestments(String userId, StringBuilder context) {

        InvestmentOverviewResponse overview = investmentService.overview(userId);

        context.append("\n[Investments]\n");

        if (overview.getInvestmentCount() > 0) {
            context.append("Holdings: ")
                    .append(overview.getInvestmentCount())
                    .append('\n');
            context.append("Total invested: ")
                    .append(money(overview.getTotalInvested()))
                    .append(' ')
                    .append(overview.getCurrency())
                    .append('\n');
            context.append("Current value: ")
                    .append(money(overview.getTotalCurrentValue()))
                    .append(' ')
                    .append(overview.getCurrency())
                    .append('\n');
            context.append("Unrealised P&L: ")
                    .append(money(overview.getTotalUnrealizedPnl()))
                    .append(' ')
                    .append(overview.getCurrency())
                    .append('\n');
            context.append("Realised P&L: ")
                    .append(money(overview.getTotalRealizedPnl()))
                    .append(' ')
                    .append(overview.getCurrency())
                    .append('\n');
        } else {
            context.append(NONE).append('\n');
        }
    }

    private void appendBusiness(String userId, StringBuilder context) {

        ReceivablesOverviewResponse receivables =
                businessInvoiceService.receivablesOverview(userId);

        context.append("\n[Receivables]\n");

        if (receivables.getInvoiceCount() > 0) {
            context.append("Outstanding: ")
                    .append(money(receivables.getTotalOutstanding()))
                    .append(' ')
                    .append(receivables.getCurrency())
                    .append('\n');
            context.append("Overdue: ")
                    .append(money(receivables.getOverdueAmount()))
                    .append(' ')
                    .append(receivables.getCurrency())
                    .append(" (")
                    .append(receivables.getOverdueCount())
                    .append(" invoices)\n");
        } else {
            context.append(NONE).append('\n');
        }

        PayablesOverviewResponse payables =
                businessBillService.payablesOverview(userId);

        context.append("\n[Payables]\n");

        if (payables.getBillCount() > 0) {
            context.append("Outstanding: ")
                    .append(money(payables.getTotalOutstanding()))
                    .append(' ')
                    .append(payables.getCurrency())
                    .append('\n');
            context.append("Overdue: ")
                    .append(money(payables.getOverdueAmount()))
                    .append(' ')
                    .append(payables.getCurrency())
                    .append(" (")
                    .append(payables.getOverdueCount())
                    .append(" bills)\n");
        } else {
            context.append(NONE).append('\n');
        }
    }

    private void appendReminders(String userId, StringBuilder context) {

        ReminderSummaryResponse reminders = reminderService.summary(userId);

        context.append("\n[Reminders]\n");
        context.append("Pending reminders: ")
                .append(reminders.getTotalPending())
                .append(" (")
                .append(reminders.getOverdueCount())
                .append(" overdue)\n");
    }

    private String money(BigDecimal value) {

        if (value == null) {
            return BigDecimal.ZERO.setScale(MONEY_SCALE).toPlainString();
        }

        return value.setScale(MONEY_SCALE, RoundingMode.HALF_UP).toPlainString();
    }
}
