package com.nowshath.llm.chatbot.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.nowshath.llm.chatbot.dto.BusinessBillResponse;
import com.nowshath.llm.chatbot.dto.CreditCardOverviewResponse;
import com.nowshath.llm.chatbot.dto.CreditCardResponse;
import com.nowshath.llm.chatbot.dto.CreditCardStatementResponse;
import com.nowshath.llm.chatbot.dto.InvestmentOverviewResponse;
import com.nowshath.llm.chatbot.dto.InvestmentResponse;
import com.nowshath.llm.chatbot.dto.InvoiceResponse;
import com.nowshath.llm.chatbot.dto.LoanInstallmentResponse;
import com.nowshath.llm.chatbot.dto.LoanOverviewResponse;
import com.nowshath.llm.chatbot.dto.LoanResponse;
import com.nowshath.llm.chatbot.dto.PayablesOverviewResponse;
import com.nowshath.llm.chatbot.dto.ReceivablesOverviewResponse;
import com.nowshath.llm.chatbot.dto.ReminderResponse;
import com.nowshath.llm.chatbot.dto.ReminderSummaryResponse;
import com.nowshath.llm.chatbot.dto.ReminderPreferences;
import com.nowshath.llm.chatbot.dto.SavingsGoalResponse;
import com.nowshath.llm.chatbot.dto.SavingsPlannerResponse;
import com.nowshath.llm.chatbot.entity.AccountType;
import com.nowshath.llm.chatbot.entity.BillStatus;
import com.nowshath.llm.chatbot.entity.FinancialReminder;
import com.nowshath.llm.chatbot.entity.InvoiceStatus;
import com.nowshath.llm.chatbot.entity.CreditCardStatement;
import com.nowshath.llm.chatbot.entity.BusinessInvoice;
import com.nowshath.llm.chatbot.entity.BusinessBill;
import com.nowshath.llm.chatbot.entity.LoanInstallment;
import com.nowshath.llm.chatbot.entity.LoanStatus;
import com.nowshath.llm.chatbot.entity.Investment;
import com.nowshath.llm.chatbot.entity.ReminderCategory;
import com.nowshath.llm.chatbot.entity.ReminderStatus;
import com.nowshath.llm.chatbot.repository.FinancialReminderRepository;
import com.nowshath.llm.chatbot.repository.ReminderPreferencesRepository;
import com.nowshath.llm.chatbot.repository.CreditCardRepository;
import com.nowshath.llm.chatbot.repository.LoanRepository;
import com.nowshath.llm.chatbot.repository.BusinessInvoiceRepository;
import com.nowshath.llm.chatbot.repository.BusinessBillRepository;
import com.nowshath.llm.chatbot.repository.SavingsGoalRepository;
import com.nowshath.llm.chatbot.repository.InvestmentRepository;

/**
 * In-app financial reminders for the authenticated user.
 *
 * <p>Reminders are derived from the user's own live financial data (credit
 * cards, loans, business invoices, supplier bills and investment holdings).
 * Every reminder carries a stable {@code uniqueKey} of the form
 * "KIND:referenceId[:dueDate]"; the (user_id, unique_key) unique constraint
 * means {@code generate} can be run as often as needed without ever creating a
 * duplicate. No market data or exchange-rate conversion is ever invented and
 * amounts are kept in the currency of the underlying record.
 */
@Service
public class ReminderService {

    private static final int MONEY_SCALE = 2;
    private static final int DUE_SOON_DAYS = 7;

    private final FinancialReminderRepository reminderRepository;
    private final CreditCardService creditCardService;
    private final LoanService loanService;
    private final InvestmentService investmentService;
    private final BusinessInvoiceService businessInvoiceService;
    private final BusinessBillService businessBillService;
    private final ReminderPreferencesRepository preferencesRepository;
    private final FinancialProfileService profileService;
    private final SavingsGoalService savingsGoalService;
    private final CreditCardRepository creditCardRepository;
    private final LoanRepository loanRepository;
    private final BusinessInvoiceRepository businessInvoiceRepository;
    private final BusinessBillRepository businessBillRepository;
    private final SavingsGoalRepository savingsGoalRepository;
    private final InvestmentRepository investmentRepository;

    public ReminderService(
            FinancialReminderRepository reminderRepository,
            CreditCardService creditCardService,
            LoanService loanService,
            InvestmentService investmentService,
            BusinessInvoiceService businessInvoiceService,
            BusinessBillService businessBillService,
            ReminderPreferencesRepository preferencesRepository,
            FinancialProfileService profileService,
            SavingsGoalService savingsGoalService,
            CreditCardRepository creditCardRepository,
            LoanRepository loanRepository,
            BusinessInvoiceRepository businessInvoiceRepository,
            BusinessBillRepository businessBillRepository,
            SavingsGoalRepository savingsGoalRepository,
            InvestmentRepository investmentRepository) {

        this.reminderRepository = reminderRepository;
        this.creditCardService = creditCardService;
        this.loanService = loanService;
        this.investmentService = investmentService;
        this.businessInvoiceService = businessInvoiceService;
        this.businessBillService = businessBillService;
        this.preferencesRepository = preferencesRepository;
        this.profileService = profileService;
        this.savingsGoalService = savingsGoalService;
        this.creditCardRepository = creditCardRepository;
        this.loanRepository = loanRepository;
        this.businessInvoiceRepository = businessInvoiceRepository;
        this.businessBillRepository = businessBillRepository;
        this.savingsGoalRepository = savingsGoalRepository;
        this.investmentRepository = investmentRepository;
    }

    // ==========================================
    // GENERATION
    // ==========================================

    /**
     * Scans the user's live financial data and inserts any missing PENDING
     * reminders. Returns the list of reminders created by this run (already
     * present, de-duplicated reminders are not re-returned).
     */
    @Transactional
    public List<ReminderResponse> generate(String userId) {

        List<FinancialReminder> candidates = new ArrayList<>();
        ReminderPreferences preferences = preferences(userId);
        if (preferences.creditCards()) collectCreditCardReminders(userId, candidates);
        if (preferences.loans()) collectLoanReminders(userId, candidates);
        if (preferences.business() && profileService.getProfile(userId).getAccountType() == AccountType.BUSINESS) {
            collectInvoiceReminders(userId, candidates);
            collectBillReminders(userId, candidates);
        }
        if (preferences.investments()) collectInvestmentReminders(userId, candidates);
        if (preferences.savingsGoals()) collectSavingsGoalReminders(userId, candidates);

        List<ReminderResponse> created = new ArrayList<>();

        for (FinancialReminder reminder : candidates) {
            if (!withinLeadTime(reminder, preferences)) {
                reminderRepository.refreshExisting(reminder);
                continue;
            }
            if (reminderRepository.insertOrRefresh(reminder) > 0) {
                created.add(ReminderResponse.from(reminder));
            }
        }

        reconcileSettled(userId, isBusiness(userId));

        return created;
    }

    private void collectSavingsGoalReminders(String userId, List<FinancialReminder> candidates) {
        SavingsPlannerResponse planner = savingsGoalService.list(userId, null);
        for (SavingsGoalResponse goal : safe(planner.goals())) {
            if ("COMPLETED".equals(goal.status())) {
                candidates.add(build(userId, ReminderCategory.SAVINGS_GOAL, "SAVINGS_GOAL_COMPLETED",
                        "Savings goal completed", goal.name() + " has reached its target",
                        "SAVINGS_GOAL", goal.goalId(), null, null, goal.currency(),
                        "SAVINGS_GOAL_COMPLETED:" + goal.goalId()));
            } else {
                if ("OFF_TRACK".equals(goal.status()) && goal.historyReliable()) {
                    candidates.add(build(userId, ReminderCategory.SAVINGS_GOAL, "SAVINGS_GOAL_OFF_TRACK",
                            "Savings goal may be off track", "The Savings Planner estimate suggests reviewing the target date for " + goal.name(),
                            "SAVINGS_GOAL", goal.goalId(), goal.targetDate(), null, goal.currency(),
                            "SAVINGS_GOAL_OFF_TRACK:" + goal.goalId()));
                }
                if (goal.targetDate() != null) {
                    candidates.add(build(userId, ReminderCategory.SAVINGS_GOAL, "SAVINGS_GOAL_TARGET_DATE",
                            "Savings goal target date", "Target date for " + goal.name(),
                            "SAVINGS_GOAL", goal.goalId(), goal.targetDate(), goal.remainingAmount(),
                            goal.currency(), "SAVINGS_GOAL_TARGET_DATE:" + goal.goalId()));
                }
            }
        }
    }

    private boolean withinLeadTime(FinancialReminder r, ReminderPreferences p) {
        if (r.getDueDate() == null) return true;
        LocalDate today = LocalDate.now();
        return !r.getDueDate().isAfter(today.plusDays(p.leadTimeDays()));
    }

    public ReminderPreferences preferences(String userId) {
        ReminderPreferences saved = preferencesRepository.find(userId);
        if (isBusiness(userId)) return saved;
        return new ReminderPreferences(saved.creditCards(), saved.loans(), false,
                saved.savingsGoals(), saved.investments(), saved.leadTimeDays());
    }

    public ReminderPreferences savePreferences(String userId, ReminderPreferences p) {
        if (p == null || p.leadTimeDays() < 0 || p.leadTimeDays() > 90)
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Lead time must be between 0 and 90 days");
        if (!isBusiness(userId) && p.business())
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Business reminders require a business profile");
        preferencesRepository.save(userId, p);
        return p;
    }

    public List<ReminderResponse> list(String userId, ReminderStatus status,
            ReminderCategory category, String dueFilter) {
        if (dueFilter != null && !List.of("upcoming", "overdue", "active").contains(dueFilter))
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Unsupported due filter");
        LocalDate today = LocalDate.now();
        return visibleRows(userId, reminderRepository.findByUser(userId)).stream()
                .filter(r -> status == null || r.getStatus() == status)
                .filter(r -> category == null || r.getCategory() == category)
                .filter(r -> dueFilter == null || switch (dueFilter) {
                    case "upcoming" -> r.getStatus() == ReminderStatus.PENDING && r.getDueDate() != null && !r.getDueDate().isBefore(today);
                    case "overdue" -> r.getStatus() == ReminderStatus.PENDING && r.getDueDate() != null && r.getDueDate().isBefore(today);
                    case "active" -> r.getStatus() == ReminderStatus.PENDING;
                    default -> false;
                })
                .map(ReminderResponse::from).toList();
    }

    @Transactional
    public ReminderResponse markRead(String userId, String reminderId) {
        requireVisibleReminder(userId, reminderId);
        if (reminderRepository.markRead(reminderId, userId) == 0) throw notFound("Reminder not found");
        return reminderRepository.findByIdAndUser(reminderId, userId)
                .map(ReminderResponse::from).orElseThrow(() -> notFound("Reminder not found"));
    }

    private void collectCreditCardReminders(
            String userId,
            List<FinancialReminder> candidates) {

        CreditCardOverviewResponse overview = creditCardService.overview(userId);

        Map<String, CreditCardResponse> cardsById = new HashMap<>();

        for (CreditCardResponse card : safe(overview.getCards())) {
            cardsById.put(card.getCardId(), card);
        }

        List<CreditCardStatementResponse> statements = new ArrayList<>();
        statements.addAll(safe(overview.getOverdueBills()));
        statements.addAll(safe(overview.getUpcomingBills()));

        for (CreditCardStatementResponse statement : statements) {

            BigDecimal remaining = statement.getRemainingDue();

            if (remaining == null || remaining.signum() <= 0) {
                continue;
            }

            String cardId = statement.getCardId();

            if (cardId == null || statement.getStatementId() == null) {
                continue;
            }

            CreditCardResponse card = cardsById.get(cardId);

            String currency = statement.getCurrency() != null
                    ? statement.getCurrency()
                    : (card != null ? card.getCurrency() : null);

            BigDecimal amount =
                    statement.getMinimumDue() != null
                            && statement.getMinimumDue().signum() > 0
                            ? statement.getMinimumDue()
                            : remaining;

            LocalDate dueDate = parseDate(statement.getDueDate());

            String title = "Credit card payment due";
            String description = card != null && card.getLast4() != null
                    ? "Minimum payment due on card ending in " + card.getLast4()
                    : "Minimum credit card payment due";

            candidates.add(build(
                    userId,
                    ReminderCategory.CREDIT_CARD,
                    "CREDIT_CARD_PAYMENT_DUE",
                    title,
                    description,
                    "CREDIT_CARD_STATEMENT",
                    statement.getStatementId(),
                    dueDate,
                    amount,
                    currency,
                    "CREDIT_CARD:" + statement.getStatementId()
            ));
        }
    }

    private void collectLoanReminders(
            String userId,
            List<FinancialReminder> candidates) {

        LoanOverviewResponse overview = loanService.overview(userId);

        Map<String, String> currencyByLoan = new HashMap<>();

        for (LoanResponse loan : safe(overview.getLoans())) {
            currencyByLoan.put(loan.getLoanId(), loan.getCurrency());
        }

        List<LoanInstallmentResponse> installments = new ArrayList<>();
        installments.addAll(safe(overview.getOverdueInstallments()));
        installments.addAll(safe(overview.getUpcomingInstallments()));

        for (LoanInstallmentResponse installment : installments) {

            BigDecimal remaining = installment.getRemainingAmount();

            if (remaining == null || remaining.signum() <= 0) {
                continue;
            }

            String installmentId = installment.getInstallmentId();

            if (installmentId == null) {
                continue;
            }

            String currency = currencyByLoan.get(installment.getLoanId());

            String loanName = installment.getLoanName() != null
                    ? installment.getLoanName()
                    : "loan";

            candidates.add(build(
                    userId,
                    ReminderCategory.LOAN,
                    "LOAN_INSTALLMENT_DUE",
                    "Loan installment due",
                    "EMI payment due for " + loanName,
                    "LOAN",
                    installmentId,
                    installment.getDueDate(),
                    remaining,
                    currency,
                    "LOAN:" + installmentId
            ));
        }
    }

    private void collectInvoiceReminders(
            String userId,
            List<FinancialReminder> candidates) {

        ReceivablesOverviewResponse overview =
                businessInvoiceService.receivablesOverview(userId);

        for (InvoiceResponse invoice : safe(overview.getInvoices())) {

            if (isSettledInvoice(invoice)) {
                continue;
            }

            BigDecimal balanceDue = invoice.getBalanceDue();

            if (balanceDue == null || balanceDue.signum() <= 0) {
                continue;
            }

            String invoiceId = invoice.getInvoiceId();

            if (invoiceId == null) {
                continue;
            }

            String label = invoice.getInvoiceNumber() != null
                    ? invoice.getInvoiceNumber()
                    : invoiceId;

            candidates.add(build(
                    userId,
                    ReminderCategory.INVOICE,
                    "INVOICE_PAYMENT_DUE",
                    "Invoice payment due",
                    "Invoice " + label + " is awaiting payment",
                    "INVOICE",
                    invoiceId,
                    invoice.getDueDate(),
                    balanceDue,
                    invoice.getCurrency(),
                    "INVOICE:" + invoiceId
            ));
        }
    }

    private void collectBillReminders(
            String userId,
            List<FinancialReminder> candidates) {

        PayablesOverviewResponse overview =
                businessBillService.payablesOverview(userId);

        for (BusinessBillResponse bill : safe(overview.getBills())) {

            if (bill.getStatus() == BillStatus.PAID) {
                continue;
            }

            BigDecimal balanceDue = bill.getBalanceDue();

            if (balanceDue == null || balanceDue.signum() <= 0) {
                continue;
            }

            String billId = bill.getBillId();

            if (billId == null) {
                continue;
            }

            String label = bill.getBillNumber() != null
                    ? bill.getBillNumber()
                    : billId;

            candidates.add(build(
                    userId,
                    ReminderCategory.BILL,
                    "BILL_PAYMENT_DUE",
                    "Bill payment due",
                    "Supplier bill " + label + " is awaiting payment",
                    "BILL",
                    billId,
                    bill.getDueDate(),
                    balanceDue,
                    bill.getCurrency(),
                    "BILL:" + billId
            ));
        }
    }

    private void collectInvestmentReminders(
            String userId,
            List<FinancialReminder> candidates) {

        InvestmentOverviewResponse overview = investmentService.overview(userId);

        for (InvestmentResponse investment : safe(overview.getInvestments())) {

            // Only prompt for a holding that has never been valued; a valued
            // holding needs no nudge and no market data is ever fabricated.
            if (investment.getCurrentValue() != null) {
                continue;
            }

            String investmentId = investment.getInvestmentId();

            if (investmentId == null) {
                continue;
            }

            String name = investment.getName() != null
                    ? investment.getName()
                    : "investment";

            candidates.add(build(
                    userId,
                    ReminderCategory.INVESTMENT,
                    "INVESTMENT_VALUATION_MISSING",
                    "Investment needs a valuation",
                    "No manual valuation recorded for " + name,
                    "INVESTMENT",
                    investmentId,
                    null,
                    null,
                    investment.getCurrency(),
                    "INVESTMENT:" + investmentId
            ));
        }
    }

    // ==========================================
    // QUERIES
    // ==========================================

    public List<ReminderResponse> list(String userId) {
        return visibleRows(userId, reminderRepository.findByUser(userId)).stream()
                .map(ReminderResponse::from)
                .toList();
    }

    public List<ReminderResponse> list(String userId, ReminderStatus status) {
        return visibleRows(userId, reminderRepository.findByUserAndStatus(userId, status)).stream()
                .map(ReminderResponse::from)
                .toList();
    }

    public ReminderSummaryResponse summary(String userId) {

        List<FinancialReminder> pending = visibleRows(userId, reminderRepository
                .findByUserAndStatus(userId, ReminderStatus.PENDING));

        LocalDate today = LocalDate.now();
        LocalDate soonCutoff = today.plusDays(DUE_SOON_DAYS);

        int overdue = 0;
        int dueSoon = 0;

        List<ReminderResponse> reminders = new ArrayList<>();

        for (FinancialReminder reminder : pending) {

            reminders.add(ReminderResponse.from(reminder));

            LocalDate dueDate = reminder.getDueDate();

            if (dueDate == null) {
                continue;
            }

            if (dueDate.isBefore(today)) {
                overdue++;
            } else if (!dueDate.isAfter(soonCutoff)) {
                dueSoon++;
            }
        }

        ReminderSummaryResponse summary = new ReminderSummaryResponse();
        summary.setTotalPending(pending.size());
        summary.setOverdueCount(overdue);
        summary.setDueSoonCount(dueSoon);
        summary.setReminders(reminders);

        return summary;
    }

    // ==========================================
    // MUTATIONS
    // ==========================================

    @Transactional
    public ReminderResponse complete(String userId, String reminderId) {
        return changeStatus(userId, reminderId, ReminderStatus.COMPLETED);
    }

    @Transactional
    public ReminderResponse dismiss(String userId, String reminderId) {
        return changeStatus(userId, reminderId, ReminderStatus.DISMISSED);
    }

    @Transactional
    public void delete(String userId, String reminderId) {

        requireVisibleReminder(userId, reminderId);

        if (reminderRepository.deleteByIdAndUser(reminderId, userId) == 0) {
            throw notFound("Reminder not found");
        }
    }

    private ReminderResponse changeStatus(
            String userId,
            String reminderId,
            ReminderStatus status) {

        requireVisibleReminder(userId, reminderId);
        if (reminderRepository.updateStatus(reminderId, userId, status) == 0) {
            throw notFound("Reminder not found");
        }

        return reminderRepository.findByIdAndUser(reminderId, userId)
                .map(ReminderResponse::from)
                .orElseThrow(() -> notFound("Reminder not found"));
    }

    // ==========================================
    // HELPERS
    // ==========================================

    private boolean isBusiness(String userId) {
        return profileService.getProfile(userId).getAccountType() == AccountType.BUSINESS;
    }

    private List<FinancialReminder> visibleRows(String userId, List<FinancialReminder> rows) {
        boolean business = isBusiness(userId);
        return rows.stream().filter(row -> business || !isBusinessCategory(row.getCategory())).toList();
    }

    private FinancialReminder requireVisibleReminder(String userId, String reminderId) {
        FinancialReminder reminder = reminderRepository.findByIdAndUser(reminderId, userId)
                .orElseThrow(() -> notFound("Reminder not found"));
        if (!isBusiness(userId) && isBusinessCategory(reminder.getCategory()))
            throw notFound("Reminder not found");
        return reminder;
    }

    private boolean isBusinessCategory(ReminderCategory category) {
        return category == ReminderCategory.INVOICE || category == ReminderCategory.BILL;
    }

    /** Retire only when the owning source row still exists and is confirmed settled. */
    private void reconcileSettled(String userId, boolean business) {
        for (FinancialReminder reminder : reminderRepository.findByUserAndStatus(userId, ReminderStatus.PENDING)) {
            if (isBusinessCategory(reminder.getCategory()) && !business) continue;
            if (confirmedSettled(reminder, userId))
                reminderRepository.completeAndMarkRead(reminder.getReminderId(), userId);
        }
    }

    private boolean confirmedSettled(FinancialReminder r, String userId) {
        return switch (r.getCategory()) {
            case CREDIT_CARD -> {
                // Legacy V5 reminders store only card id + due date; without a statement id
                // settlement cannot be safely attributed, so leave them unchanged.
                if (!"CREDIT_CARD_STATEMENT".equals(r.getReferenceType())) yield false;
                CreditCardStatement statement = creditCardRepository
                        .findStatementByIdAndUser(r.getReferenceId(), userId).orElse(null);
                if (statement == null) yield false;
                BigDecimal paid = statement.getAmountPaid() == null ? BigDecimal.ZERO : statement.getAmountPaid();
                BigDecimal balance = statement.getClosingBalance() == null ? BigDecimal.ZERO : statement.getClosingBalance();
                yield statement.getStatus() == com.nowshath.llm.chatbot.entity.StatementStatus.FULLY_PAID
                        || balance.subtract(paid).signum() <= 0;
            }
            case LOAN -> {
                LoanInstallment installment = loanRepository
                        .findInstallmentByIdAndUser(r.getReferenceId(), userId).orElse(null);
                if (installment == null) yield false;
                var loan = loanRepository.findLoanByIdAndUser(installment.getLoanId(), userId).orElse(null);
                BigDecimal paid = installment.getAmountPaid() == null ? BigDecimal.ZERO : installment.getAmountPaid();
                BigDecimal due = installment.getTotalAmount() == null ? BigDecimal.ZERO : installment.getTotalAmount();
                yield due.subtract(paid).signum() <= 0
                        || installment.getStatus() == com.nowshath.llm.chatbot.entity.InstallmentStatus.PAID
                        || (loan != null && loan.getStatus() != LoanStatus.ACTIVE);
            }
            case INVOICE -> {
                BusinessInvoice invoice = businessInvoiceRepository
                        .findInvoiceByIdAndUser(r.getReferenceId(), userId).orElse(null);
                if (invoice == null) yield false;
                BigDecimal paid = invoice.getAmountPaid() == null ? BigDecimal.ZERO : invoice.getAmountPaid();
                BigDecimal total = invoice.getTotalAmount() == null ? BigDecimal.ZERO : invoice.getTotalAmount();
                yield invoice.getStatus() == InvoiceStatus.PAID || invoice.getStatus() == InvoiceStatus.CANCELLED
                        || invoice.getStatus() == InvoiceStatus.DRAFT || total.subtract(paid).signum() <= 0;
            }
            case BILL -> {
                BusinessBill bill = businessBillRepository
                        .findBillByIdAndUser(r.getReferenceId(), userId).orElse(null);
                if (bill == null) yield false;
                BigDecimal paid = bill.getAmountPaid() == null ? BigDecimal.ZERO : bill.getAmountPaid();
                BigDecimal total = bill.getAmount() == null ? BigDecimal.ZERO : bill.getAmount();
                yield bill.getStatus() == BillStatus.PAID || total.subtract(paid).signum() <= 0;
            }
            case SAVINGS_GOAL -> {
                var goal = savingsGoalRepository.find(userId, r.getReferenceId()).orElse(null);
                if (goal == null) yield false;
                if (goal.saved().compareTo(goal.target()) >= 0) yield true;
                if ("SAVINGS_GOAL_TARGET_DATE".equals(r.getReminderType())
                        && !java.util.Objects.equals(goal.targetDate(), r.getDueDate())) yield true;
                if ("SAVINGS_GOAL_OFF_TRACK".equals(r.getReminderType())) {
                    SavingsGoalResponse response = savingsGoalService.list(userId, goal.currency()).goals().stream()
                            .filter(g -> g.goalId().equals(goal.id())).findFirst().orElse(null);
                    yield response != null && (!response.historyReliable() || !"OFF_TRACK".equals(response.status()));
                }
                yield false;
            }
            case INVESTMENT -> {
                Investment investment = investmentRepository.findInvestmentByIdAndUser(r.getReferenceId(), userId).orElse(null);
                yield investment != null && investment.getCurrentValue() != null;
            }
        };
    }

    private FinancialReminder build(
            String userId,
            ReminderCategory category,
            String reminderType,
            String title,
            String description,
            String referenceType,
            String referenceId,
            LocalDate dueDate,
            BigDecimal amount,
            String currency,
            String uniqueKey) {

        FinancialReminder reminder = new FinancialReminder();
        reminder.setReminderId(UUID.randomUUID().toString());
        reminder.setUserId(userId);
        reminder.setCategory(category);
        reminder.setReminderType(reminderType);
        reminder.setTitle(title);
        reminder.setDescription(description);
        reminder.setReferenceType(referenceType);
        reminder.setReferenceId(referenceId);
        reminder.setDueDate(dueDate);
        reminder.setAmount(amount == null ? null : scale(amount));
        reminder.setCurrency(currency);
        reminder.setStatus(ReminderStatus.PENDING);
        reminder.setUniqueKey(uniqueKey);
        return reminder;
    }

    private boolean isSettledInvoice(InvoiceResponse invoice) {

        InvoiceStatus status = invoice.getStatus();

        return status == InvoiceStatus.PAID
                || status == InvoiceStatus.CANCELLED
                || status == InvoiceStatus.DRAFT;
    }

    private LocalDate parseDate(String value) {

        if (value == null || value.isBlank()) {
            return null;
        }

        try {
            return LocalDate.parse(value.trim());
        } catch (RuntimeException exception) {
            return null;
        }
    }

    private <T> List<T> safe(List<T> values) {
        return values == null ? List.of() : values;
    }

    private BigDecimal scale(BigDecimal value) {
        return (value == null ? BigDecimal.ZERO : value)
                .setScale(MONEY_SCALE, RoundingMode.HALF_UP);
    }

    private ResponseStatusException notFound(String message) {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, message);
    }
}
