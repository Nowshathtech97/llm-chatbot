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
import com.nowshath.llm.chatbot.entity.BillStatus;
import com.nowshath.llm.chatbot.entity.FinancialReminder;
import com.nowshath.llm.chatbot.entity.InvoiceStatus;
import com.nowshath.llm.chatbot.entity.ReminderCategory;
import com.nowshath.llm.chatbot.entity.ReminderStatus;
import com.nowshath.llm.chatbot.repository.FinancialReminderRepository;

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

    public ReminderService(
            FinancialReminderRepository reminderRepository,
            CreditCardService creditCardService,
            LoanService loanService,
            InvestmentService investmentService,
            BusinessInvoiceService businessInvoiceService,
            BusinessBillService businessBillService) {

        this.reminderRepository = reminderRepository;
        this.creditCardService = creditCardService;
        this.loanService = loanService;
        this.investmentService = investmentService;
        this.businessInvoiceService = businessInvoiceService;
        this.businessBillService = businessBillService;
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

        collectCreditCardReminders(userId, candidates);
        collectLoanReminders(userId, candidates);
        collectInvoiceReminders(userId, candidates);
        collectBillReminders(userId, candidates);
        collectInvestmentReminders(userId, candidates);

        List<ReminderResponse> created = new ArrayList<>();

        for (FinancialReminder reminder : candidates) {
            if (reminderRepository.insertIfAbsent(reminder) > 0) {
                created.add(ReminderResponse.from(reminder));
            }
        }

        return created;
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

            if (cardId == null) {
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
            String description = "Minimum payment due on "
                    + (card != null ? card.getCardName() : "credit card");

            candidates.add(build(
                    userId,
                    ReminderCategory.CREDIT_CARD,
                    "CREDIT_CARD_PAYMENT_DUE",
                    title,
                    description,
                    "CREDIT_CARD",
                    cardId,
                    dueDate,
                    amount,
                    currency,
                    "CREDIT_CARD:" + cardId + ":" + dueDate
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
        return reminderRepository.findByUser(userId).stream()
                .map(ReminderResponse::from)
                .toList();
    }

    public List<ReminderResponse> list(String userId, ReminderStatus status) {
        return reminderRepository.findByUserAndStatus(userId, status).stream()
                .map(ReminderResponse::from)
                .toList();
    }

    public ReminderSummaryResponse summary(String userId) {

        List<FinancialReminder> pending = reminderRepository
                .findByUserAndStatus(userId, ReminderStatus.PENDING);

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

        if (reminderRepository.deleteByIdAndUser(reminderId, userId) == 0) {
            throw notFound("Reminder not found");
        }
    }

    private ReminderResponse changeStatus(
            String userId,
            String reminderId,
            ReminderStatus status) {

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
