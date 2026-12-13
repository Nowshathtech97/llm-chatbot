
package com.nowshath.llm.chatbot.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.nowshath.llm.chatbot.dto.CreditCardOverviewResponse;
import com.nowshath.llm.chatbot.dto.CreditCardPaymentRequest;
import com.nowshath.llm.chatbot.dto.CreditCardPaymentResponse;
import com.nowshath.llm.chatbot.dto.CreditCardRequest;
import com.nowshath.llm.chatbot.dto.CreditCardResponse;
import com.nowshath.llm.chatbot.dto.CreditCardStatementRequest;
import com.nowshath.llm.chatbot.dto.CreditCardStatementResponse;
import com.nowshath.llm.chatbot.dto.CreditCardTransactionRequest;
import com.nowshath.llm.chatbot.dto.CreditCardTransactionResponse;
import com.nowshath.llm.chatbot.entity.CardStatus;
import com.nowshath.llm.chatbot.entity.CreditCard;
import com.nowshath.llm.chatbot.entity.CreditCardPayment;
import com.nowshath.llm.chatbot.entity.CreditCardStatement;
import com.nowshath.llm.chatbot.entity.CreditCardTransaction;
import com.nowshath.llm.chatbot.entity.CreditCardTransactionType;
import com.nowshath.llm.chatbot.entity.FinancialProfile;
import com.nowshath.llm.chatbot.entity.PaymentMethod;
import com.nowshath.llm.chatbot.entity.StatementStatus;
import com.nowshath.llm.chatbot.entity.Transaction;
import com.nowshath.llm.chatbot.entity.TransactionType;
import com.nowshath.llm.chatbot.repository.CreditCardRepository;
import com.nowshath.llm.chatbot.repository.FinancialProfileRepository;
import com.nowshath.llm.chatbot.repository.TransactionRepository;

/**
 * Credit card management for the authenticated user.
 *
 * Accounting rules enforced here:
 *   * A purchase / fee / interest is an expense and creates exactly one ledger
 *     row (so it is counted once).
 *   * A refund reduces the card balance and is stored as a negative expense, so
 *     it nets against the original purchase in reporting.
 *   * An adjustment only moves the card balance and never touches the ledger.
 *   * Paying the bill is a liability settlement — it is recorded in
 *     credit_card_payments and never creates a second expense.
 * All arithmetic uses BigDecimal; utilisation guards against division by zero.
 */
@Service
public class CreditCardService {

    private static final String DEFAULT_CURRENCY = "INR";
    private static final BigDecimal DEFAULT_MIN_DUE_PERCENT = new BigDecimal("5.00");
    private static final BigDecimal HIGH_UTILIZATION_PERCENT = new BigDecimal("30.00");
    private static final BigDecimal HUNDRED = new BigDecimal("100");
    private static final int MONEY_SCALE = 2;

    private static final String CATEGORY_PURCHASE = "Credit card purchase";
    private static final String CATEGORY_FEES = "Credit card fees and interest";
    private static final String CATEGORY_REFUND = "Credit card refund";

    private final CreditCardRepository creditCardRepository;
    private final TransactionRepository transactionRepository;
    private final FinancialProfileRepository financialProfileRepository;

    public CreditCardService(
            CreditCardRepository creditCardRepository,
            TransactionRepository transactionRepository,
            FinancialProfileRepository financialProfileRepository) {

        this.creditCardRepository = creditCardRepository;
        this.transactionRepository = transactionRepository;
        this.financialProfileRepository = financialProfileRepository;
    }

    // ==========================================
    // CARDS
    // ==========================================

    @Transactional
    public CreditCardResponse createCard(String userId, CreditCardRequest request) {

        CreditCard card = new CreditCard();
        card.setCardId(UUID.randomUUID().toString());
        card.setUserId(userId);
        applyCardRequest(card, userId, request);

        CreditCard saved = creditCardRepository.insertCard(card);

        return toCardResponse(saved, BigDecimal.ZERO, BigDecimal.ZERO);
    }

    public List<CreditCardResponse> listCards(String userId) {

        Map<String, BigDecimal> outstanding =
                creditCardRepository.outstandingByCard(userId);
        Map<String, BigDecimal> statementBalance =
                creditCardRepository.openStatementRemainingByCard(userId);

        List<CreditCardResponse> responses = new ArrayList<>();

        for (CreditCard card : creditCardRepository.findCardsByUser(userId)) {
            responses.add(toCardResponse(
                    card,
                    outstanding.getOrDefault(card.getCardId(), BigDecimal.ZERO),
                    statementBalance.getOrDefault(card.getCardId(), BigDecimal.ZERO)
            ));
        }

        return responses;
    }

    public CreditCardResponse getCard(String userId, String cardId) {

        CreditCard card = requireCard(cardId, userId);

        return toCardResponse(
                card,
                creditCardRepository.outstandingForCard(cardId, userId),
                creditCardRepository.openStatementRemainingByCard(userId)
                        .getOrDefault(cardId, BigDecimal.ZERO)
        );
    }

    @Transactional
    public CreditCardResponse updateCard(
            String userId,
            String cardId,
            CreditCardRequest request) {

        CreditCard card = requireCard(cardId, userId);
        applyCardRequest(card, userId, request);

        int rows = creditCardRepository.updateCard(card);

        if (rows == 0) {
            throw notFound("Credit card not found");
        }

        return getCard(userId, cardId);
    }

    @Transactional
    public void deleteCard(String userId, String cardId) {

        int rows = creditCardRepository.deleteCardByIdAndUser(cardId, userId);

        if (rows == 0) {
            throw notFound("Credit card not found");
        }
    }

    // ==========================================
    // OVERVIEW
    // ==========================================

    public CreditCardOverviewResponse overview(String userId) {

        String currency = resolveCurrency(userId, null);

        Map<String, BigDecimal> outstanding =
                creditCardRepository.outstandingByCard(userId);
        Map<String, BigDecimal> statementBalance =
                creditCardRepository.openStatementRemainingByCard(userId);
        Map<String, BigDecimal> minimumDue =
                creditCardRepository.openStatementMinimumByCard(userId);

        List<CreditCard> cards = creditCardRepository.findCardsByUser(userId);
        List<CreditCardResponse> cardResponses = new ArrayList<>();

        BigDecimal totalLimit = BigDecimal.ZERO;
        BigDecimal totalOutstanding = BigDecimal.ZERO;
        BigDecimal totalMinimumDue = BigDecimal.ZERO;
        BigDecimal totalAmountDue = BigDecimal.ZERO;
        int activeCards = 0;
        int highUtilizationCards = 0;

        for (CreditCard card : cards) {
            BigDecimal cardOutstanding =
                    outstanding.getOrDefault(card.getCardId(), BigDecimal.ZERO);
            BigDecimal cardStatement =
                    statementBalance.getOrDefault(card.getCardId(), BigDecimal.ZERO);

            CreditCardResponse response =
                    toCardResponse(card, cardOutstanding, cardStatement);

            cardResponses.add(response);

            if (card.getStatus() == CardStatus.ACTIVE) {
                activeCards++;
            }

            if (response.isHighUtilization()) {
                highUtilizationCards++;
            }

            // Only cards in the primary currency contribute to the aggregate
            // totals; other-currency cards stay currency-specific.
            if (currency.equals(card.getCurrency())) {
                totalLimit = totalLimit.add(card.getCreditLimit());
                totalOutstanding = totalOutstanding.add(cardOutstanding);
                totalMinimumDue = totalMinimumDue.add(
                        minimumDue.getOrDefault(card.getCardId(), BigDecimal.ZERO));
                totalAmountDue = totalAmountDue.add(cardStatement);
            }
        }

        List<CreditCardStatementResponse> upcoming = new ArrayList<>();
        List<CreditCardStatementResponse> overdue = new ArrayList<>();

        for (CreditCardStatement statement
                : creditCardRepository.findOpenStatementsByUser(userId)) {

            CreditCardStatementResponse response = toStatementResponse(statement);

            if (response.getDaysOverdue() > 0) {
                overdue.add(response);
            } else {
                upcoming.add(response);
            }
        }

        CreditCardOverviewResponse overview = new CreditCardOverviewResponse();
        overview.setCurrency(currency);
        overview.setTotalCreditLimit(scale(totalLimit));
        overview.setTotalOutstanding(scale(totalOutstanding));
        overview.setTotalAvailableCredit(
                scale(totalLimit.subtract(totalOutstanding).max(BigDecimal.ZERO)));
        overview.setOverallUtilizationPercent(percentage(totalOutstanding, totalLimit));
        overview.setTotalMinimumDue(scale(totalMinimumDue));
        overview.setTotalAmountDue(scale(totalAmountDue));
        overview.setCardCount(cards.size());
        overview.setActiveCardCount(activeCards);
        overview.setHighUtilizationCardCount(highUtilizationCards);
        overview.setUpcomingBillCount(upcoming.size());
        overview.setOverdueBillCount(overdue.size());
        overview.setCards(cardResponses);
        overview.setUpcomingBills(upcoming);
        overview.setOverdueBills(overdue);

        return overview;
    }

    // ==========================================
    // CARD TRANSACTIONS
    // ==========================================

    @Transactional
    public CreditCardTransactionResponse addTransaction(
            String userId,
            String cardId,
            CreditCardTransactionRequest request) {

        CreditCard card = requireCard(cardId, userId);

        CreditCardTransactionType type = request.getTransactionType();

        if (type == CreditCardTransactionType.BILL_PAYMENT) {
            throw badRequest(
                    "Record bill payments through the card payment endpoint");
        }

        BigDecimal amount = normalizeAmount(request.getAmount());
        String currency = card.getCurrency();
        if (request.getCurrency() != null && !request.getCurrency().isBlank()
                && !currency.equals(request.getCurrency().trim().toUpperCase(Locale.ROOT))) {
            throw badRequest("Transaction currency must match the card currency");
        }

        CreditCardTransaction transaction = new CreditCardTransaction();
        transaction.setCcTransactionId(UUID.randomUUID().toString());
        transaction.setCardId(cardId);
        transaction.setUserId(userId);
        transaction.setTransactionType(type);
        transaction.setDescription(request.getDescription().trim());
        transaction.setAmount(amount);
        transaction.setCurrency(currency);
        transaction.setCategory(trimToNull(request.getCategory()));
        transaction.setTransactionDate(request.getTransactionDate());
        transaction.setNotes(trimToNull(request.getNotes()));

        // Purchases, fees, interest and refunds are reflected in the ledger;
        // adjustments only move the card balance.
        if (type != CreditCardTransactionType.ADJUSTMENT) {
            transaction.setLedgerTransactionId(createLedgerRow(
                    userId, type, amount, currency, request, card
            ));
        }

        return CreditCardTransactionResponse.from(
                creditCardRepository.insertTransaction(transaction)
        );
    }

    public List<CreditCardTransactionResponse> listTransactions(
            String userId,
            String cardId) {

        CreditCard card = requireCard(cardId, userId);

        return creditCardRepository
                .findTransactionsByCard(cardId, userId)
                .stream()
                .map(CreditCardTransactionResponse::from)
                .toList();
    }

    @Transactional
    public void deleteTransaction(
            String userId,
            String cardId,
            String ccTransactionId) {

        CreditCardTransaction transaction = creditCardRepository
                .findTransactionByIdAndUser(ccTransactionId, userId)
                .orElseThrow(() -> notFound("Card transaction not found"));

        if (!transaction.getCardId().equals(cardId)) {
            throw notFound("Card transaction not found");
        }

        int rows = creditCardRepository.deleteTransactionByIdAndUser(
                ccTransactionId, userId);

        if (rows == 0) {
            throw notFound("Card transaction not found");
        }

        // Keep the ledger consistent: remove the linked income/expense row too
        // so a deleted purchase no longer appears in expense reporting.
        if (transaction.getLedgerTransactionId() != null) {
            transactionRepository.deleteByIdAndUser(
                    transaction.getLedgerTransactionId(), userId);
        }
    }

    // ==========================================
    // STATEMENTS
    // ==========================================

    @Transactional
    public CreditCardStatementResponse generateStatement(
            String userId,
            String cardId,
            CreditCardStatementRequest request) {

        CreditCard card = requireCard(cardId, userId);

        if (request.getPeriodStart().isAfter(request.getPeriodEnd())) {
            throw badRequest("Statement period start must be on or before the end");
        }

        if (request.getStatementDate().isAfter(request.getDueDate())) {
            throw badRequest("Statement date must be on or before the due date");
        }

        String currency = card.getCurrency();

        BigDecimal opening = latestClosingBalance(cardId, userId);

        CreditCardRepository.ActivityTotals totals =
                creditCardRepository.activityTotals(
                        cardId,
                        userId,
                        request.getPeriodStart(),
                        request.getPeriodEnd()
                );

        BigDecimal payments = creditCardRepository.sumPaymentsByCardInPeriod(
                cardId, userId, request.getPeriodStart(), request.getPeriodEnd());

        BigDecimal closing = opening
                .add(totals.purchases())
                .add(totals.fees())
                .subtract(totals.refunds())
                .subtract(totals.adjustments())
                .subtract(payments);

        BigDecimal minimumDue = percentageRaw(closing, card.getMinDuePercent());

        CreditCardStatement statement = new CreditCardStatement();
        statement.setStatementId(UUID.randomUUID().toString());
        statement.setCardId(cardId);
        statement.setUserId(userId);
        statement.setPeriodStart(request.getPeriodStart());
        statement.setPeriodEnd(request.getPeriodEnd());
        statement.setStatementDate(request.getStatementDate());
        statement.setDueDate(request.getDueDate());
        statement.setOpeningBalance(scale(opening));
        statement.setTotalPurchases(scale(totals.purchases()));
        statement.setTotalRefunds(scale(totals.refunds()));
        statement.setTotalFees(scale(totals.fees()));
        statement.setTotalPayments(scale(payments));
        statement.setClosingBalance(scale(closing));
        statement.setMinimumDue(minimumDue);
        statement.setAmountPaid(BigDecimal.ZERO.setScale(MONEY_SCALE));
        statement.setStatus(StatementStatus.UNPAID);
        statement.setCurrency(currency);

        return toStatementResponse(
                creditCardRepository.insertStatement(statement));
    }

    public List<CreditCardStatementResponse> listStatements(
            String userId,
            String cardId) {

        requireCard(cardId, userId);

        return creditCardRepository
                .findStatementsByCard(cardId, userId)
                .stream()
                .map(this::toStatementResponse)
                .toList();
    }

    @Transactional
    public void deleteStatement(
            String userId,
            String cardId,
            String statementId) {

        CreditCardStatement statement = creditCardRepository
                .findStatementByIdAndUser(statementId, userId)
                .orElseThrow(() -> notFound("Statement not found"));

        if (!statement.getCardId().equals(cardId)) {
            throw notFound("Statement not found");
        }

        if (creditCardRepository.deleteStatementByIdAndUser(statementId, userId) == 0) {
            throw notFound("Statement not found");
        }
    }

    // ==========================================
    // PAYMENTS
    // ==========================================

    @Transactional
    public CreditCardPaymentResponse addPayment(
            String userId,
            String cardId,
            CreditCardPaymentRequest request) {

        CreditCard card = requireCard(cardId, userId);

        BigDecimal amount = normalizeAmount(request.getAmount());

        CreditCardStatement statement = null;

        if (request.getStatementId() != null
                && !request.getStatementId().isBlank()) {

            statement = creditCardRepository
                    .findStatementByIdAndUser(request.getStatementId(), userId)
                    .orElseThrow(() -> notFound("Statement not found"));

            if (!statement.getCardId().equals(cardId)) {
                throw badRequest("Statement does not belong to this card");
            }
            if (!card.getCurrency().equals(statement.getCurrency())) {
                throw badRequest("Statement currency does not match the card currency");
            }

            BigDecimal remaining = statement.getClosingBalance()
                    .subtract(statement.getAmountPaid());

            if (amount.compareTo(remaining) > 0) {
                throw badRequest(
                        "Payment exceeds the statement balance still due");
            }
        }

        CreditCardPayment payment = new CreditCardPayment();
        payment.setPaymentId(UUID.randomUUID().toString());
        payment.setCardId(cardId);
        payment.setStatementId(
                statement != null ? statement.getStatementId() : null);
        payment.setUserId(userId);
        payment.setAmount(amount);
        payment.setCurrency(card.getCurrency());
        payment.setPaymentDate(request.getPaymentDate());
        payment.setPaymentMethod(request.getPaymentMethod());
        payment.setReference(trimToNull(request.getReference()));
        payment.setNotes(trimToNull(request.getNotes()));

        CreditCardPayment saved = creditCardRepository.insertPayment(payment);

        if (statement != null) {
            applyPaymentToStatement(statement, amount);
        }

        return CreditCardPaymentResponse.from(saved);
    }

    public List<CreditCardPaymentResponse> listPayments(
            String userId,
            String cardId) {

        requireCard(cardId, userId);

        return creditCardRepository
                .findPaymentsByCard(cardId, userId)
                .stream()
                .map(CreditCardPaymentResponse::from)
                .toList();
    }

    @Transactional
    public void deletePayment(String userId, String cardId, String paymentId) {

        CreditCardPayment payment = creditCardRepository
                .findPaymentByIdAndUser(paymentId, userId)
                .orElseThrow(() -> notFound("Payment not found"));

        if (!payment.getCardId().equals(cardId)) {
            throw notFound("Payment not found");
        }

        if (creditCardRepository.deletePaymentByIdAndUser(paymentId, userId) == 0) {
            throw notFound("Payment not found");
        }

        // Recompute the statement's paid amount from its remaining payments.
        if (payment.getStatementId() != null) {
            creditCardRepository
                    .findStatementByIdAndUser(payment.getStatementId(), userId)
                    .ifPresent(statement -> {
                        BigDecimal total = creditCardRepository
                                .sumPaymentsByStatement(
                                        statement.getStatementId(), userId);
                        statement.setAmountPaid(total);
                        statement.setStatus(resolveStatus(statement, total));
                        creditCardRepository.updateStatement(statement);
                    });
        }
    }

    // ==========================================
    // HELPERS
    // ==========================================

    private void applyCardRequest(
            CreditCard card,
            String userId,
            CreditCardRequest request) {

        card.setCardName(request.getCardName().trim());
        card.setBankName(request.getBankName().trim());
        card.setNickname(trimToNull(request.getNickname()));
        card.setLast4(request.getLast4().trim());
        card.setNetwork(request.getNetwork());
        card.setCreditLimit(scale(request.getCreditLimit()));
        card.setBillingDay(request.getBillingDay());
        card.setPaymentDueDay(request.getPaymentDueDay());
        card.setMinDuePercent(
                request.getMinDuePercent() == null
                        ? DEFAULT_MIN_DUE_PERCENT
                        : request.getMinDuePercent().setScale(MONEY_SCALE, RoundingMode.HALF_UP)
        );
        card.setCurrency(resolveCurrency(userId, request.getCurrency()));
        card.setStatus(
                request.getStatus() == null ? CardStatus.ACTIVE : request.getStatus());
        card.setNotes(trimToNull(request.getNotes()));
    }

    // Create the income/expense row for a card event and return its id.
    private String createLedgerRow(
            String userId,
            CreditCardTransactionType type,
            BigDecimal amount,
            String currency,
            CreditCardTransactionRequest request,
            CreditCard card) {

        boolean isRefund = type == CreditCardTransactionType.REFUND;

        Transaction transaction = new Transaction();
        transaction.setTransactionId(UUID.randomUUID().toString());
        transaction.setUserId(userId);
        transaction.setTransactionType(TransactionType.EXPENSE);
        // A refund is a negative expense so it nets against the purchase.
        transaction.setAmount(
                isRefund ? scale(amount.negate()) : scale(amount));
        transaction.setCurrency(currency);
        transaction.setCategory(resolveCategory(type, request.getCategory()));
        transaction.setDescription(request.getDescription().trim());
        transaction.setPaymentMethod(PaymentMethod.CREDIT_CARD);
        transaction.setTransactionDate(request.getTransactionDate());
        transaction.setNotes(trimToNull(request.getNotes()));

        return transactionRepository.insert(transaction).getTransactionId();
    }

    private String resolveCategory(
            CreditCardTransactionType type,
            String requested) {

        String custom = trimToNull(requested);

        if (custom != null) {
            return custom;
        }

        return switch (type) {
            case PURCHASE -> CATEGORY_PURCHASE;
            case REFUND -> CATEGORY_REFUND;
            case FEE, INTEREST -> CATEGORY_FEES;
            default -> CATEGORY_PURCHASE;
        };
    }

    private void applyPaymentToStatement(
            CreditCardStatement statement,
            BigDecimal amount) {

        BigDecimal paid = statement.getAmountPaid().add(amount);
        statement.setAmountPaid(paid);
        statement.setStatus(resolveStatus(statement, paid));
        creditCardRepository.updateStatement(statement);
    }

    private StatementStatus resolveStatus(
            CreditCardStatement statement,
            BigDecimal amountPaid) {

        if (statement.getClosingBalance().signum() <= 0
                || amountPaid.compareTo(statement.getClosingBalance()) >= 0) {
            return StatementStatus.FULLY_PAID;
        }

        if (statement.getDueDate() != null
                && statement.getDueDate().isBefore(LocalDate.now())) {
            return StatementStatus.OVERDUE;
        }

        return amountPaid.signum() > 0
                ? StatementStatus.PARTIALLY_PAID
                : StatementStatus.UNPAID;
    }

    private BigDecimal latestClosingBalance(String cardId, String userId) {

        List<CreditCardStatement> statements =
                creditCardRepository.findStatementsByCard(cardId, userId);

        return statements.isEmpty()
                ? BigDecimal.ZERO.setScale(MONEY_SCALE)
                : statements.get(0).getClosingBalance();
    }

    private CreditCard requireCard(String cardId, String userId) {

        return creditCardRepository
                .findCardByIdAndUser(cardId, userId)
                .orElseThrow(() -> notFound("Credit card not found"));
    }

    private CreditCardResponse toCardResponse(
            CreditCard card,
            BigDecimal outstanding,
            BigDecimal statementBalance) {

        CreditCardResponse response = new CreditCardResponse();

        response.setCardId(card.getCardId());
        response.setCardName(card.getCardName());
        response.setBankName(card.getBankName());
        response.setNickname(card.getNickname());
        response.setLast4(card.getLast4());
        response.setNetwork(card.getNetwork());
        response.setCreditLimit(scale(card.getCreditLimit()));
        response.setBillingDay(card.getBillingDay());
        response.setPaymentDueDay(card.getPaymentDueDay());
        response.setMinDuePercent(card.getMinDuePercent());
        response.setCurrency(card.getCurrency());
        response.setStatus(card.getStatus());
        response.setNotes(card.getNotes());
        response.setCreatedAt(
                card.getCreatedAt() != null ? card.getCreatedAt().toString() : null);
        response.setUpdatedAt(
                card.getUpdatedAt() != null ? card.getUpdatedAt().toString() : null);

        BigDecimal outstandingValue = scale(outstanding.max(BigDecimal.ZERO));

        response.setOutstanding(outstandingValue);
        response.setAvailableCredit(
                scale(card.getCreditLimit().subtract(outstandingValue)
                        .max(BigDecimal.ZERO)));
        response.setUtilizationPercent(
                percentage(outstandingValue, card.getCreditLimit()));
        response.setStatementBalance(scale(statementBalance.max(BigDecimal.ZERO)));

        BigDecimal minimumDue = percentageRaw(
                response.getStatementBalance(), card.getMinDuePercent());
        response.setMinimumDue(minimumDue);

        response.setHighUtilization(
                response.getUtilizationPercent().compareTo(HIGH_UTILIZATION_PERCENT) >= 0);

        return response;
    }

    private CreditCardStatementResponse toStatementResponse(
            CreditCardStatement statement) {

        BigDecimal remaining = statement.getClosingBalance()
                .subtract(statement.getAmountPaid())
                .max(BigDecimal.ZERO);

        long daysOverdue = 0;

        if (remaining.signum() > 0
                && statement.getDueDate() != null
                && statement.getDueDate().isBefore(LocalDate.now())) {

            daysOverdue = ChronoUnit.DAYS.between(
                    statement.getDueDate(), LocalDate.now());
        }

        CreditCardStatementResponse response = CreditCardStatementResponse.from(
                statement,
                scale(remaining),
                daysOverdue
        );

        // Present OVERDUE for display when it is past due with a balance.
        if (daysOverdue > 0 && statement.getStatus() != StatementStatus.FULLY_PAID) {
            response.setStatus(StatementStatus.OVERDUE);
        }

        return response;
    }

    // Utilisation = outstanding / limit * 100, or 0 when the limit is zero.
    private BigDecimal percentage(BigDecimal numerator, BigDecimal denominator) {

        if (denominator == null || denominator.signum() == 0) {
            return BigDecimal.ZERO.setScale(MONEY_SCALE);
        }

        return numerator.multiply(HUNDRED)
                .divide(denominator, MONEY_SCALE, RoundingMode.HALF_UP);
    }

    private BigDecimal percentageRaw(BigDecimal amount, BigDecimal percent) {

        BigDecimal safeAmount = amount == null ? BigDecimal.ZERO : amount;
        BigDecimal safePercent = percent == null ? BigDecimal.ZERO : percent;

        return scale(safeAmount.multiply(safePercent)
                .divide(HUNDRED, MONEY_SCALE + 2, RoundingMode.HALF_UP));
    }

    private BigDecimal normalizeAmount(BigDecimal amount) {

        if (amount == null || amount.signum() <= 0) {
            throw badRequest("Amount must be greater than zero");
        }

        return scale(amount);
    }

    private BigDecimal scale(BigDecimal value) {

        return (value == null ? BigDecimal.ZERO : value)
                .setScale(MONEY_SCALE, RoundingMode.HALF_UP);
    }

    private String resolveCurrency(String userId, String requested) {

        String value = trimToNull(requested);

        if (value == null) {
            return financialProfileRepository.findByUserId(userId)
                    .map(FinancialProfile::getDefaultCurrency)
                    .filter(Objects::nonNull)
                    .map(currency -> currency.trim().toUpperCase(Locale.ROOT))
                    .filter(FinancialProfileService.SUPPORTED_CURRENCIES::contains)
                    .orElse(DEFAULT_CURRENCY);
        }

        String normalized = value.toUpperCase(Locale.ROOT);

        if (!FinancialProfileService.SUPPORTED_CURRENCIES.contains(normalized)) {
            throw badRequest(
                    "Unsupported currency. Supported codes: "
                            + String.join(", ",
                                    FinancialProfileService.SUPPORTED_CURRENCIES)
            );
        }

        return normalized;
    }

    private String trimToNull(String value) {

        if (value == null) {
            return null;
        }

        String trimmed = value.trim();

        return trimmed.isEmpty() ? null : trimmed;
    }

    private ResponseStatusException notFound(String message) {
        return new ResponseStatusException(HttpStatus.NOT_FOUND, message);
    }

    private ResponseStatusException badRequest(String message) {
        return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
    }
}
