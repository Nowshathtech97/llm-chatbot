
package com.nowshath.llm.chatbot.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.nowshath.llm.chatbot.dto.CurrencyTotal;
import com.nowshath.llm.chatbot.dto.TransactionPageResponse;
import com.nowshath.llm.chatbot.dto.TransactionRequest;
import com.nowshath.llm.chatbot.dto.TransactionResponse;
import com.nowshath.llm.chatbot.entity.FinancialProfile;
import com.nowshath.llm.chatbot.entity.Transaction;
import com.nowshath.llm.chatbot.entity.TransactionCategory;
import com.nowshath.llm.chatbot.repository.FinancialProfileRepository;
import com.nowshath.llm.chatbot.repository.TransactionCategoryRepository;
import com.nowshath.llm.chatbot.repository.TransactionFilter;
import com.nowshath.llm.chatbot.repository.TransactionRepository;

/**
 * Income / expense management. Every operation is scoped to the authenticated
 * user id passed in by the controller (which reads it from the JWT); a user can
 * never read, edit or delete another user's transactions.
 */
@Service
public class TransactionService {

    private static final String DEFAULT_CURRENCY = "INR";
    private static final int MAX_PAGE_SIZE = 100;

    private final TransactionRepository transactionRepository;
    private final TransactionCategoryRepository transactionCategoryRepository;
    private final FinancialProfileRepository financialProfileRepository;

    public TransactionService(
            TransactionRepository transactionRepository,
            TransactionCategoryRepository transactionCategoryRepository,
            FinancialProfileRepository financialProfileRepository) {

        this.transactionRepository = transactionRepository;
        this.transactionCategoryRepository = transactionCategoryRepository;
        this.financialProfileRepository = financialProfileRepository;
    }

    // Create a transaction for the authenticated user.
    @Transactional
    public TransactionResponse create(
            String userId,
            TransactionRequest request) {

        Transaction transaction = buildTransaction(userId, request, null);
        transaction.setTransactionId(UUID.randomUUID().toString());

        return TransactionResponse.from(
                transactionRepository.insert(transaction)
        );
    }

    // List the user's transactions with filters, pagination and sorting. The
    // response also carries per-currency totals for the filtered period.
    public TransactionPageResponse list(
            String userId,
            TransactionFilter filter,
            int page,
            int size,
            String sort) {

        validatePaging(page, size);

        String orderBy = resolveOrderBy(sort);

        long totalElements = transactionRepository.count(userId, filter);

        long offsetValue = (long) page * size;

        if (offsetValue > Integer.MAX_VALUE) {
            throw badRequest("Page value is too large");
        }

        int offset = (int) offsetValue;

        List<TransactionResponse> transactions =
                transactionRepository
                        .find(userId, filter, orderBy, size, offset)
                        .stream()
                        .map(TransactionResponse::from)
                        .toList();

        List<CurrencyTotal> summaries =
                transactionRepository.summarize(userId, filter);

        int totalPages = (int) Math.ceil((double) totalElements / size);

        return new TransactionPageResponse(
                transactions,
                summaries,
                page,
                size,
                totalElements,
                totalPages
        );
    }

    // Fetch one of the user's transactions.
    public TransactionResponse get(String userId, String transactionId) {

        return transactionRepository
                .findByIdAndUser(transactionId, userId)
                .map(TransactionResponse::from)
                .orElseThrow(() -> notFound());
    }

    // Update one of the user's transactions.
    @Transactional
    public TransactionResponse update(
            String userId,
            String transactionId,
            TransactionRequest request) {

        Transaction existing = transactionRepository
                .findByIdAndUser(transactionId, userId)
                .orElseThrow(() -> notFound());

        Transaction updated = buildTransaction(userId, request, existing);

        int rows = transactionRepository.update(updated);

        if (rows == 0) {
            throw notFound();
        }

        return transactionRepository
                .findByIdAndUser(transactionId, userId)
                .map(TransactionResponse::from)
                .orElseThrow(() -> notFound());
    }

    // Delete one of the user's transactions.
    @Transactional
    public void delete(String userId, String transactionId) {

        int rows = transactionRepository.deleteByIdAndUser(
                transactionId,
                userId
        );

        if (rows == 0) {
            throw notFound();
        }
    }

    // Map the request onto a (new or existing) entity, resolving and validating
    // the category and currency. The owning user always comes from the caller.
    private Transaction buildTransaction(
            String userId,
            TransactionRequest request,
            Transaction existing) {

        String categoryId = trimToNull(request.getCategoryId());
        String categoryName;

        if (categoryId != null) {
            TransactionCategory category = transactionCategoryRepository
                    .findAccessible(categoryId, userId)
                    .orElseThrow(() -> badRequest("Unknown category"));
            categoryName = category.getCategoryName();
        } else {
            categoryName = trimToNull(request.getCategory());

            if (categoryName == null) {
                throw badRequest("A category is required");
            }

            categoryId = null;
        }

        Transaction transaction = existing != null
                ? existing
                : new Transaction();

        transaction.setUserId(userId);
        transaction.setTransactionType(request.getTransactionType());
        transaction.setAmount(normalizeAmount(request.getAmount()));
        transaction.setCurrency(
                resolveCurrency(userId, request.getCurrency())
        );
        transaction.setCategoryId(categoryId);
        transaction.setCategory(categoryName);
        transaction.setDescription(request.getDescription().trim());
        transaction.setPaymentMethod(request.getPaymentMethod());
        transaction.setTransactionDate(request.getTransactionDate());
        transaction.setNotes(trimToNull(request.getNotes()));

        return transaction;
    }

    // Amounts must be strictly positive; stored with two decimal places.
    private BigDecimal normalizeAmount(BigDecimal amount) {

        if (amount == null || amount.signum() <= 0) {
            throw badRequest("Amount must be greater than zero");
        }

        return amount.setScale(2, RoundingMode.HALF_UP);
    }

    // Falls back to the user's profile default currency (INR) when omitted.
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

    private void validatePaging(int page, int size) {

        if (page < 0 || size < 1 || size > MAX_PAGE_SIZE) {
            throw badRequest(
                    "Page must be 0 or greater and size must be between 1 and 100"
            );
        }
    }

    // Only whitelisted sort columns are ever concatenated into SQL.
    private String resolveOrderBy(String sort) {

        String value = sort == null ? "date_desc" : sort.trim().toLowerCase();

        return switch (value) {
            case "date_asc", "oldest" ->
                    "transaction_date ASC, created_at ASC, transaction_id ASC";
            case "amount_desc", "amount_high" ->
                    "amount DESC, transaction_date DESC, transaction_id DESC";
            case "amount_asc", "amount_low" ->
                    "amount ASC, transaction_date DESC, transaction_id DESC";
            case "date_desc", "newest" ->
                    "transaction_date DESC, created_at DESC, transaction_id DESC";
            default -> throw badRequest(
                    "Invalid sort value. "
                            + "Use date_desc, date_asc, amount_desc or amount_asc"
            );
        };
    }

    private String trimToNull(String value) {

        if (value == null) {
            return null;
        }

        String trimmed = value.trim();

        return trimmed.isEmpty() ? null : trimmed;
    }

    private ResponseStatusException notFound() {
        return new ResponseStatusException(
                HttpStatus.NOT_FOUND,
                "Transaction not found"
        );
    }

    private ResponseStatusException badRequest(String message) {
        return new ResponseStatusException(
                HttpStatus.BAD_REQUEST,
                message
        );
    }
}
