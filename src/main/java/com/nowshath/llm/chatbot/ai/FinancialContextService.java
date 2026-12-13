package com.nowshath.llm.chatbot.ai;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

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
import com.nowshath.llm.chatbot.dto.SavingsPlannerResponse;
import com.nowshath.llm.chatbot.entity.AccountType;
import com.nowshath.llm.chatbot.service.AnalyticsService;
import com.nowshath.llm.chatbot.service.BusinessBillService;
import com.nowshath.llm.chatbot.service.BusinessInvoiceService;
import com.nowshath.llm.chatbot.service.CreditCardService;
import com.nowshath.llm.chatbot.service.FinancialProfileService;
import com.nowshath.llm.chatbot.service.InvestmentService;
import com.nowshath.llm.chatbot.service.LoanService;
import com.nowshath.llm.chatbot.service.ReminderService;
import com.nowshath.llm.chatbot.service.SavingsGoalService;
import com.nowshath.llm.chatbot.repository.TransactionRepository;
import com.nowshath.llm.chatbot.repository.TransactionFilter;
import com.nowshath.llm.chatbot.entity.Transaction;
import com.nowshath.llm.chatbot.entity.TransactionType;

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
    private final SavingsGoalService savingsGoalService;
    private final TransactionRepository transactionRepository;

    public FinancialContextService(
            FinancialProfileService financialProfileService,
            AnalyticsService analyticsService,
            CreditCardService creditCardService,
            LoanService loanService,
            InvestmentService investmentService,
            BusinessInvoiceService businessInvoiceService,
            BusinessBillService businessBillService,
            ReminderService reminderService,
            SavingsGoalService savingsGoalService,
            TransactionRepository transactionRepository) {

        this.financialProfileService = financialProfileService;
        this.analyticsService = analyticsService;
        this.creditCardService = creditCardService;
        this.loanService = loanService;
        this.investmentService = investmentService;
        this.businessInvoiceService = businessInvoiceService;
        this.businessBillService = businessBillService;
        this.reminderService = reminderService;
        this.savingsGoalService = savingsGoalService;
        this.transactionRepository = transactionRepository;
    }

    public String buildContext(String userId) {

        StringBuilder context = new StringBuilder();

        FinancialProfileResponse profile =
                financialProfileService.getProfile(userId);

        AccountType accountType = profile.getAccountType();
        String currency = profile.getDefaultCurrency() == null ? "INR" : profile.getDefaultCurrency();

        context.append("Account type: ")
                .append(accountType != null ? accountType.name() : "UNKNOWN")
                .append('\n');
        context.append("Default currency: ")
                .append(currency != null ? currency : "INR")
                .append('\n');

        appendCashFlow(userId, currency, context);
        appendCreditCards(userId, context);
        appendLoans(userId, context);
        appendInvestments(userId, context);
        appendSavingsEstimate(userId, currency, context);
        appendObservedSpendingPatterns(userId, currency, context);

        if (accountType == AccountType.BUSINESS) {
            appendBusiness(userId, context);
        }

        appendReminders(userId, context);

        return context.toString().trim();
    }

    private void appendCashFlow(String userId, String currency, StringBuilder context) {
        LocalDate today = LocalDate.now();
        YearMonth month = YearMonth.from(today);
        AnalyticsOverviewResponse analytics = analyticsService.overview(
                userId, currency, month.atDay(1), today, 20);
        CurrencyTotal totals = analytics.getTotals();
        context.append("\n[Current month cash flow; recorded; ").append(month).append("; ")
                .append(currency).append("]\n");
        if (totals == null || totals.getTransactionCount() == 0) {
            context.append("No recorded transactions for this month.\n");
            return;
        }
        context.append("Income: ").append(money(totals.getTotalIncome())).append(' ').append(currency).append('\n')
                .append("Expenses: ").append(money(totals.getTotalExpense())).append(' ').append(currency).append('\n')
                .append("Net cash flow: ").append(money(totals.getNetCashFlow())).append(' ').append(currency).append('\n');
        if (analytics.getPreviousMonth() != null) {
            context.append("Previous month income: ").append(money(analytics.getPreviousMonth().getIncome())).append(' ').append(currency).append('\n')
                    .append("Previous month expenses: ").append(money(analytics.getPreviousMonth().getExpense())).append(' ').append(currency).append('\n');
        }
        if (totals.getTotalExpense() != null && totals.getTotalIncome() != null
                && totals.getTotalExpense().compareTo(totals.getTotalIncome()) > 0) {
            context.append("Recorded expenses exceed recorded income for this period.\n");
        }
        if (analytics.getExpenseByCategory() != null && !analytics.getExpenseByCategory().isEmpty()) {
            var top = analytics.getExpenseByCategory().stream()
                    .max(Comparator.comparing(item -> item.getAmount() == null ? BigDecimal.ZERO : item.getAmount()))
                    .orElse(null);
            if (top != null) context.append("Largest expense category: ").append(safeText(top.getCategory()))
                    .append(" = ").append(money(top.getAmount())).append(' ').append(currency).append('\n');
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
            context.append("Card payments settle card liabilities; they are not new expenses.\n");
            if (overview.getUpcomingBills() != null) {
                overview.getUpcomingBills().stream().limit(5).forEach(bill -> context
                        .append("Upcoming statement due ").append(safeText(bill.getDueDate()))
                        .append(": ").append(money(bill.getRemainingDue())).append(' ')
                        .append(safeText(bill.getCurrency())).append('\n'));
            }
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
            context.append("Principal paid: ").append(money(overview.getTotalPrincipalPaid())).append(' ')
                    .append(overview.getCurrency()).append('\n')
                    .append("Interest paid: ").append(money(overview.getTotalInterestPaid())).append(' ')
                    .append(overview.getCurrency()).append('\n');
        } else {
            context.append(NONE).append('\n');
        }
    }

    private void appendInvestments(String userId, StringBuilder context) {

        InvestmentOverviewResponse overview = investmentService.overview(userId);

        context.append("\n[Investments]\n");
        List<com.nowshath.llm.chatbot.dto.InvestmentResponse> scopedHoldings = overview.getInvestments() == null
                ? List.of() : overview.getInvestments().stream()
                        .filter(holding -> overview.getCurrency() != null
                                && overview.getCurrency().equals(holding.getCurrency())).toList();
        if (!scopedHoldings.isEmpty()) {
            context.append("Holdings: ")
                    .append(scopedHoldings.size())
                    .append('\n');
            context.append("Total invested (recorded): ")
                    .append(money(overview.getTotalInvested()))
                    .append(' ')
                    .append(overview.getCurrency())
                    .append('\n');
            context.append("Realised P&L: ")
                    .append(money(overview.getTotalRealizedPnl()))
                    .append(' ')
                    .append(overview.getCurrency())
                    .append('\n');
            context.append("Valuations are manually recorded; no live prices are available.\n");
            BigDecimal manualTotal = BigDecimal.ZERO;
            boolean allManuallyValued = !scopedHoldings.isEmpty();
            scopedHoldings.stream().limit(10).forEach(holding -> {
                context.append(safeText(holding.getName())).append(" valuation: ");
                if (holding.getCurrentValue() == null || !"MANUAL".equals(holding.getValuationSource())) {
                    context.append("unavailable\n");
                } else {
                    context.append(money(holding.getCurrentValue())).append(' ')
                            .append(holding.getCurrency()).append(" (manual)\n");
                }
            });
            for (var holding : scopedHoldings) {
                if (holding.getCurrentValue() == null || !"MANUAL".equals(holding.getValuationSource())) allManuallyValued = false;
                else manualTotal = manualTotal.add(holding.getCurrentValue());
            }
            context.append("Total manually valued portfolio: ")
                    .append(allManuallyValued ? money(manualTotal) + " " + overview.getCurrency() : "unavailable")
                    .append('\n');
            context.append("Unrealised P&L from manual valuations: ")
                    .append(allManuallyValued
                            ? money(manualTotal.subtract(overview.getTotalInvested() == null ? BigDecimal.ZERO : overview.getTotalInvested())) + " " + overview.getCurrency()
                            : "unavailable because one or more holdings lack a manual valuation")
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
            context.append("Recognized invoice revenue: ")
                    .append(money(receivables.getTotalInvoiced())).append(' ')
                    .append(receivables.getCurrency()).append("; collections settle receivables and are not new revenue.\n");
            context.append("Collected: ").append(money(receivables.getTotalCollected())).append(' ')
                    .append(receivables.getCurrency()).append('\n');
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
            if (receivables.getOverdueInvoices() != null) receivables.getOverdueInvoices().stream().limit(10)
                    .forEach(invoice -> context.append("Overdue invoice ").append(safeText(invoice.getInvoiceNumber()))
                            .append(" due ").append(invoice.getDueDate()).append(": ")
                            .append(money(invoice.getBalanceDue())).append(' ').append(invoice.getCurrency()).append('\n'));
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

    private void appendSavingsEstimate(String userId, String currency, StringBuilder context) {
        SavingsPlannerResponse estimate = savingsGoalService.list(userId, currency);
        context.append("\n[Savings capacity; estimate; ").append(currency).append("]\n");
        if (estimate == null || !estimate.historyReliable() || estimate.monthlySavingsCapacity() == null) {
            context.append("Unavailable: insufficient eligible transaction history; do not treat as verified capacity.\n");
            if (estimate != null) context.append("History coverage: ").append(estimate.historyDays()).append(" days.\n");
            return;
        }
        context.append("Estimated monthly savings capacity: ").append(money(estimate.monthlySavingsCapacity()))
                .append(' ').append(currency).append("; based on eligible cash-flow history, not a bank balance.\n");
    }

    private void appendObservedSpendingPatterns(String userId, String currency, StringBuilder context) {
        LocalDate today = LocalDate.now();
        TransactionFilter filter = new TransactionFilter();
        filter.setCurrency(currency);
        filter.setStartDate(today.minusMonths(6).withDayOfMonth(1));
        filter.setEndDate(today);
        List<Transaction> rows = transactionRepository.find(userId, filter,
                "transaction_date DESC, created_at DESC", 2000, 0);
        List<Transaction> expenses = rows == null ? List.of() : rows.stream()
                .filter(t -> t.getTransactionType() == TransactionType.EXPENSE
                        && t.getAmount() != null && t.getAmount().signum() > 0
                        && currency.equals(t.getCurrency()) && t.getTransactionDate() != null)
                .toList();
        context.append("\n[Observed spending patterns; ").append(currency).append("; last 6 months]\n");
        Map<String, java.util.Set<YearMonth>> monthsByPattern = new HashMap<>();
        for (Transaction t : expenses) {
            String key = safeText(t.getCategory()) + "|" + t.getAmount().setScale(2, RoundingMode.HALF_UP).toPlainString();
            monthsByPattern.computeIfAbsent(key, ignored -> new java.util.HashSet<>())
                    .add(YearMonth.from(t.getTransactionDate()));
        }
        List<String> repeated = monthsByPattern.entrySet().stream().filter(e -> e.getValue().size() >= 3)
                .sorted((left, right) -> new BigDecimal(right.getKey().substring(right.getKey().lastIndexOf('|') + 1))
                        .compareTo(new BigDecimal(left.getKey().substring(left.getKey().lastIndexOf('|') + 1))))
                .limit(5).map(e -> e.getKey().replace('|', ' ') + " (recorded in " + e.getValue().size() + " months)").toList();
        context.append("Repeated expense candidates (not confirmed subscriptions): ")
                .append(repeated.isEmpty() ? "none identified" : String.join("; ", repeated)).append(".\n");

        YearMonth currentMonth = YearMonth.from(today);
        Map<String, List<BigDecimal>> baseline = new HashMap<>();
        expenses.stream().filter(t -> YearMonth.from(t.getTransactionDate()).isBefore(currentMonth))
                .forEach(t -> baseline.computeIfAbsent(safeText(t.getCategory()), ignored -> new ArrayList<>()).add(t.getAmount()));
        List<Transaction> outliers = expenses.stream().filter(t -> !YearMonth.from(t.getTransactionDate()).isBefore(currentMonth))
                .filter(t -> {
                    List<BigDecimal> amounts = baseline.get(safeText(t.getCategory()));
                    if (amounts == null || amounts.size() < 5) return false;
                    List<BigDecimal> sorted = amounts.stream().sorted().toList();
                    BigDecimal median = sorted.get(sorted.size() / 2);
                    return median.signum() > 0 && t.getAmount().compareTo(median.multiply(BigDecimal.valueOf(3))) > 0;
                }).limit(5).toList();
        context.append("Unusual spending review candidates (over 3x category median, at least 5 prior records): ");
        if (outliers.isEmpty()) context.append("none identified.\n");
        else {
            context.append('\n');
            outliers.forEach(t -> context.append(safeText(t.getCategory())).append(" on ").append(t.getTransactionDate())
                    .append(": ").append(money(t.getAmount())).append(' ').append(currency).append('\n'));
        }
    }

    private String safeText(String value) {
        if (value == null || value.isBlank()) return "unavailable";
        return value.replace('\r', ' ').replace('\n', ' ')
                .replace("=== USER FINANCIAL DATA ===", "USER FINANCIAL DATA")
                .replace("=== END USER FINANCIAL DATA ===", "END USER FINANCIAL DATA");
    }

    private String money(BigDecimal value) {

        if (value == null) return "unavailable";

        return value.setScale(MONEY_SCALE, RoundingMode.HALF_UP).toPlainString();
    }
}
