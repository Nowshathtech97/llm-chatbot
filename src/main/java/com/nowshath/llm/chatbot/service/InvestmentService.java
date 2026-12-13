package com.nowshath.llm.chatbot.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.nowshath.llm.chatbot.dto.AssetAllocationResponse;
import com.nowshath.llm.chatbot.dto.InvestmentOverviewResponse;
import com.nowshath.llm.chatbot.dto.InvestmentRequest;
import com.nowshath.llm.chatbot.dto.InvestmentResponse;
import com.nowshath.llm.chatbot.dto.InvestmentTransactionRequest;
import com.nowshath.llm.chatbot.dto.InvestmentTransactionResponse;
import com.nowshath.llm.chatbot.dto.InvestmentValuationRequest;
import com.nowshath.llm.chatbot.dto.InvestmentValuationResponse;
import com.nowshath.llm.chatbot.entity.AssetType;
import com.nowshath.llm.chatbot.entity.FinancialProfile;
import com.nowshath.llm.chatbot.entity.Investment;
import com.nowshath.llm.chatbot.entity.InvestmentTransaction;
import com.nowshath.llm.chatbot.entity.InvestmentTransactionType;
import com.nowshath.llm.chatbot.entity.InvestmentValuation;
import com.nowshath.llm.chatbot.repository.FinancialProfileRepository;
import com.nowshath.llm.chatbot.repository.InvestmentRepository;

/**
 * Investment portfolio management for the authenticated user.
 *
 * <p>Accounting rules enforced here:
 * <ul>
 *   <li>Cost basis uses the weighted-average method. A BUY increases the units
 *       and the cost basis; a SELL realises profit or loss against the average
 *       cost at the time of the sale and leaves the average cost unchanged.</li>
 *   <li>Dividends and interest are realised income; fees are a realised cost.
 *       None of them touch the income/expense ledger, so an investment movement
 *       can never double-count as an expense.</li>
 *   <li>Valuations are always entered manually — no market price is ever
 *       fetched or fabricated. Unrealised P&amp;L is only the difference between
 *       the latest manual valuation and the cost basis.</li>
 * </ul>
 * The position of a holding is derived by replaying its transactions in
 * chronological order, so adding or deleting a movement always leaves a
 * consistent, auditable position.
 */
@Service
public class InvestmentService {

    private static final String DEFAULT_CURRENCY = "INR";
    private static final String SOURCE_MANUAL = "MANUAL";

    private static final int MONEY_SCALE = 2;
    private static final int UNIT_SCALE = 6;

    private static final BigDecimal HUNDRED = new BigDecimal("100");

    private final InvestmentRepository investmentRepository;
    private final FinancialProfileRepository financialProfileRepository;

    public InvestmentService(
            InvestmentRepository investmentRepository,
            FinancialProfileRepository financialProfileRepository) {

        this.investmentRepository = investmentRepository;
        this.financialProfileRepository = financialProfileRepository;
    }

    // ==========================================
    // INVESTMENTS
    // ==========================================

    @Transactional
    public InvestmentResponse createInvestment(
            String userId,
            InvestmentRequest request) {

        Investment investment = new Investment();
        investment.setInvestmentId(UUID.randomUUID().toString());
        investment.setUserId(userId);
        applyInvestmentRequest(investment, userId, request);

        investment.setQuantity(zeroUnits());
        investment.setAvgCost(zeroUnits());
        investment.setInvestedAmount(zero());
        investment.setRealizedPnl(zero());
        investment.setValuationSource(SOURCE_MANUAL);

        return toInvestmentResponse(
                investmentRepository.insertInvestment(investment));
    }

    public List<InvestmentResponse> listInvestments(String userId) {

        List<InvestmentResponse> responses = new ArrayList<>();

        for (Investment investment
                : investmentRepository.findInvestmentsByUser(userId)) {
            responses.add(toInvestmentResponse(investment));
        }

        return responses;
    }

    public InvestmentResponse getInvestment(
            String userId,
            String investmentId) {

        return toInvestmentResponse(requireInvestment(investmentId, userId));
    }

    @Transactional
    public InvestmentResponse updateInvestment(
            String userId,
            String investmentId,
            InvestmentRequest request) {

        Investment investment = requireInvestment(investmentId, userId);

        String currency = resolveCurrency(userId, request.getCurrency());

        if (!currency.equals(investment.getCurrency())
                && !investmentRepository
                        .findTransactionsByInvestment(investmentId, userId)
                        .isEmpty()) {

            throw badRequest(
                    "Currency cannot be changed once transactions have been recorded");
        }

        applyInvestmentRequest(investment, userId, request);

        investmentRepository.updateInvestment(investment);

        return toInvestmentResponse(requireInvestment(investmentId, userId));
    }

    @Transactional
    public void deleteInvestment(String userId, String investmentId) {

        if (investmentRepository.deleteInvestmentByIdAndUser(
                investmentId, userId) == 0) {
            throw notFound("Investment not found");
        }
    }

    // ==========================================
    // OVERVIEW
    // ==========================================

    public InvestmentOverviewResponse overview(String userId) {

        String currency = resolveCurrency(userId, null);
        List<Investment> investments =
                investmentRepository.findInvestmentsByUser(userId);

        BigDecimal totalInvested = BigDecimal.ZERO;
        BigDecimal totalCurrentValue = BigDecimal.ZERO;
        BigDecimal totalUnrealized = BigDecimal.ZERO;
        BigDecimal totalRealized = BigDecimal.ZERO;

        List<InvestmentResponse> investmentResponses = new ArrayList<>();
        Map<AssetType, AssetAllocationResponse> allocations =
                new LinkedHashMap<>();

        for (Investment investment : investments) {

            InvestmentResponse response = toInvestmentResponse(investment);
            investmentResponses.add(response);

            // Totals and allocations only combine holdings that share the
            // primary currency; different currencies cannot be summed without a
            // real exchange rate.
            if (!currency.equals(investment.getCurrency())) {
                continue;
            }

            BigDecimal invested = nz(investment.getInvestedAmount());
            BigDecimal currentValue = effectiveCurrentValue(investment);
            BigDecimal unrealized = currentValue.subtract(invested);

            totalInvested = totalInvested.add(invested);
            totalCurrentValue = totalCurrentValue.add(currentValue);
            totalUnrealized = totalUnrealized.add(unrealized);
            totalRealized = totalRealized.add(nz(investment.getRealizedPnl()));

            AssetAllocationResponse allocation = allocations.computeIfAbsent(
                    investment.getAssetType(),
                    type -> {
                        AssetAllocationResponse created =
                                new AssetAllocationResponse();
                        created.setAssetType(type);
                        created.setInvestedAmount(BigDecimal.ZERO);
                        created.setCurrentValue(BigDecimal.ZERO);
                        return created;
                    });

            allocation.setInvestmentCount(allocation.getInvestmentCount() + 1);
            allocation.setInvestedAmount(
                    allocation.getInvestedAmount().add(invested));
            allocation.setCurrentValue(
                    allocation.getCurrentValue().add(currentValue));
        }

        List<AssetAllocationResponse> allocationList =
                new ArrayList<>(allocations.values());

        for (AssetAllocationResponse allocation : allocationList) {
            allocation.setInvestedAmount(scale(allocation.getInvestedAmount()));
            allocation.setCurrentValue(scale(allocation.getCurrentValue()));
            allocation.setUnrealizedPnl(scale(
                    allocation.getCurrentValue()
                            .subtract(allocation.getInvestedAmount())));
            allocation.setValuePercent(percent(
                    allocation.getCurrentValue(), totalCurrentValue));
        }

        allocationList.sort(Comparator.comparing(
                AssetAllocationResponse::getCurrentValue).reversed());

        InvestmentOverviewResponse overview = new InvestmentOverviewResponse();
        overview.setCurrency(currency);
        overview.setInvestmentCount(investments.size());
        overview.setTotalInvested(scale(totalInvested));
        overview.setTotalCurrentValue(scale(totalCurrentValue));
        overview.setTotalUnrealizedPnl(scale(totalUnrealized));
        overview.setTotalUnrealizedPnlPercent(percent(
                totalUnrealized, totalInvested));
        overview.setTotalRealizedPnl(scale(totalRealized));
        overview.setAllocations(allocationList);
        overview.setInvestments(investmentResponses);

        return overview;
    }

    // ==========================================
    // TRANSACTIONS
    // ==========================================

    @Transactional
    public InvestmentTransactionResponse addTransaction(
            String userId,
            String investmentId,
            InvestmentTransactionRequest request) {

        Investment investment = requireInvestment(investmentId, userId);

        InvestmentTransactionType type = request.getTransactionType();

        if (request.getCurrency() != null
                && !request.getCurrency().isBlank()
                && !investment.getCurrency().equals(
                        request.getCurrency().trim().toUpperCase(Locale.ROOT))) {

            throw badRequest(
                    "Transaction currency must match the investment currency");
        }

        BigDecimal fees = request.getFees() == null
                ? zero()
                : scale(request.getFees());

        if (fees.signum() < 0) {
            throw badRequest("Fees cannot be negative");
        }

        BigDecimal quantity = null;
        BigDecimal price = null;
        BigDecimal amount;

        switch (type) {

            case BUY, SELL -> {
                quantity = request.getQuantity();
                price = request.getPrice();

                if (quantity == null || quantity.signum() <= 0) {
                    throw badRequest("Quantity must be greater than zero");
                }
                if (price == null || price.signum() <= 0) {
                    throw badRequest("Price must be greater than zero");
                }

                quantity = units(quantity);
                price = units(price);
                amount = scale(quantity.multiply(price));

                if (amount.signum() <= 0) {
                    throw badRequest("Amount must be greater than zero");
                }

                if (type == InvestmentTransactionType.SELL
                        && quantity.compareTo(nzUnits(investment.getQuantity())) > 0) {
                    throw badRequest(
                            "Cannot sell more units than are currently held");
                }
            }

            case CONTRIBUTION, WITHDRAWAL -> {
                amount = requirePositiveAmount(request.getAmount());

                if (request.getQuantity() != null) {
                    if (request.getQuantity().signum() <= 0) {
                        throw badRequest("Quantity must be greater than zero");
                    }
                    quantity = units(request.getQuantity());

                    if (type == InvestmentTransactionType.WITHDRAWAL
                            && quantity.compareTo(
                                    nzUnits(investment.getQuantity())) > 0) {
                        throw badRequest(
                                "Cannot withdraw more units than are currently held");
                    }
                }
            }

            default -> amount = requirePositiveAmount(request.getAmount());
        }

        // The authoritative sale result is assigned during the chronological
        // replay below, where the cost basis immediately before the sale is known.
        BigDecimal realizedPnl = null;

        InvestmentTransaction transaction = new InvestmentTransaction();
        transaction.setInvestmentTransactionId(UUID.randomUUID().toString());
        transaction.setInvestmentId(investmentId);
        transaction.setUserId(userId);
        transaction.setTransactionType(type);
        transaction.setQuantity(quantity);
        transaction.setPrice(price);
        transaction.setAmount(amount);
        transaction.setFees(fees);
        transaction.setCurrency(investment.getCurrency());
        transaction.setRealizedPnl(realizedPnl);
        transaction.setTransactionDate(request.getTransactionDate());
        transaction.setNotes(trimToNull(request.getNotes()));

        InvestmentTransaction saved =
                investmentRepository.insertTransaction(transaction);

        recomputePosition(investment, userId);

        InvestmentTransaction recalculated = investmentRepository
                .findTransactionByIdAndUser(saved.getInvestmentTransactionId(), userId)
                .orElse(saved);
        return InvestmentTransactionResponse.from(recalculated);
    }

    public List<InvestmentTransactionResponse> listTransactions(
            String userId,
            String investmentId) {

        requireInvestment(investmentId, userId);

        return investmentRepository
                .findTransactionsByInvestment(investmentId, userId)
                .stream()
                .map(InvestmentTransactionResponse::from)
                .toList();
    }

    @Transactional
    public void deleteTransaction(
            String userId,
            String investmentId,
            String transactionId) {

        Investment investment = requireInvestment(investmentId, userId);

        investmentRepository.findTransactionByIdAndUser(transactionId, userId)
                .filter(found -> found.getInvestmentId().equals(investmentId))
                .orElseThrow(() -> notFound("Transaction not found"));

        investmentRepository.deleteTransactionByIdAndUser(transactionId, userId);

        recomputePosition(investment, userId);
    }

    // ==========================================
    // VALUATIONS
    // ==========================================

    @Transactional
    public InvestmentValuationResponse addValuation(
            String userId,
            String investmentId,
            InvestmentValuationRequest request) {

        Investment investment = requireInvestment(investmentId, userId);

        BigDecimal quantity = nzUnits(investment.getQuantity());
        BigDecimal price = request.getPrice();
        BigDecimal value = request.getValue();

        if (price == null) {
            if (value == null) {
                throw badRequest("Provide a unit price or a total value");
            }
            if (quantity.signum() == 0) {
                throw badRequest(
                        "A unit price is required when no units are held");
            }
            price = value.divide(quantity, UNIT_SCALE, RoundingMode.HALF_UP);
        }

        if (value == null) {
            if (quantity.signum() == 0) {
                throw badRequest(
                        "A total value is required when no units are held");
            }
            value = scale(price.multiply(quantity));
        }

        price = units(price);
        value = scale(value);

        if (price.signum() < 0 || value.signum() < 0) {
            throw badRequest("Price and value cannot be negative");
        }

        OffsetDateTime valuationDate = request.getValuationDate() != null
                ? request.getValuationDate()
                : OffsetDateTime.now();

        InvestmentValuation valuation = new InvestmentValuation();
        valuation.setValuationId(UUID.randomUUID().toString());
        valuation.setInvestmentId(investmentId);
        valuation.setUserId(userId);
        valuation.setPrice(price);
        valuation.setValue(value);
        valuation.setValuationDate(valuationDate);
        valuation.setSource(SOURCE_MANUAL);
        valuation.setNotes(trimToNull(request.getNotes()));

        InvestmentValuation saved =
                investmentRepository.insertValuation(valuation);

        investment.setCurrentPrice(price);
        investment.setCurrentValue(value);
        investment.setValuationDate(valuationDate);
        investment.setValuationSource(SOURCE_MANUAL);
        investmentRepository.updateInvestment(investment);

        return InvestmentValuationResponse.from(saved);
    }

    public List<InvestmentValuationResponse> listValuations(
            String userId,
            String investmentId) {

        requireInvestment(investmentId, userId);

        return investmentRepository
                .findValuationsByInvestment(investmentId, userId)
                .stream()
                .map(InvestmentValuationResponse::from)
                .toList();
    }

    @Transactional
    public void deleteValuation(
            String userId,
            String investmentId,
            String valuationId) {

        Investment investment = requireInvestment(investmentId, userId);

        investmentRepository.findValuationByIdAndUser(valuationId, userId)
                .filter(found -> found.getInvestmentId().equals(investmentId))
                .orElseThrow(() -> notFound("Valuation not found"));

        investmentRepository.deleteValuationByIdAndUser(valuationId, userId);

        // Fall back to the most recent remaining valuation, or clear it.
        List<InvestmentValuation> remaining = investmentRepository
                .findValuationsByInvestment(investmentId, userId);

        if (remaining.isEmpty()) {
            investment.setCurrentPrice(null);
            investment.setCurrentValue(null);
            investment.setValuationDate(null);
        } else {
            InvestmentValuation latest = remaining.get(0);
            investment.setCurrentPrice(latest.getPrice());
            investment.setCurrentValue(latest.getValue());
            investment.setValuationDate(latest.getValuationDate());
        }

        investment.setValuationSource(SOURCE_MANUAL);
        investmentRepository.updateInvestment(investment);
    }

    // ==========================================
    // POSITION DERIVATION
    // ==========================================

    /**
     * Rebuilds a holding's quantity, cost basis and realised P&amp;L by
     * replaying its transactions in chronological order. Called after any change
     * to the transaction list so the position is always consistent.
     */
    private void recomputePosition(Investment investment, String userId) {

        List<InvestmentTransaction> transactions = new ArrayList<>(
                investmentRepository.findTransactionsByInvestment(
                        investment.getInvestmentId(), userId));

        transactions.sort(Comparator
                .comparing(InvestmentTransaction::getTransactionDate,
                        Comparator.nullsFirst(Comparator.naturalOrder()))
                .thenComparing(
                        transaction -> transaction.getCreatedAt() == null
                                ? OffsetDateTime.MIN
                                : transaction.getCreatedAt())
                .thenComparing(InvestmentTransaction::getInvestmentTransactionId,
                        Comparator.nullsFirst(Comparator.naturalOrder())));

        BigDecimal quantity = BigDecimal.ZERO;
        BigDecimal invested = BigDecimal.ZERO;
        BigDecimal realized = BigDecimal.ZERO;
        BigDecimal avgCost = BigDecimal.ZERO;

        for (InvestmentTransaction transaction : transactions) {

            BigDecimal txQuantity = nzUnits(transaction.getQuantity());
            BigDecimal amount = nz(transaction.getAmount());
            BigDecimal fees = nz(transaction.getFees());

            switch (transaction.getTransactionType()) {

                case BUY -> {
                    invested = invested.add(amount).add(fees);
                    quantity = quantity.add(txQuantity);
                    avgCost = averageCost(invested, quantity);
                }

                case SELL -> {
                    BigDecimal txPrice = nzUnits(transaction.getPrice());
                    BigDecimal salePnl = scale(txPrice.subtract(avgCost)
                            .multiply(txQuantity).subtract(fees));
                    transaction.setRealizedPnl(salePnl);
                    investmentRepository.updateTransactionRealizedPnl(
                            transaction.getInvestmentTransactionId(),
                            investment.getInvestmentId(), userId, salePnl);
                    realized = realized.add(salePnl);
                    quantity = quantity.subtract(txQuantity)
                            .max(BigDecimal.ZERO);
                    invested = quantity.signum() > 0
                            ? avgCost.multiply(quantity)
                            : BigDecimal.ZERO;
                }

                case CONTRIBUTION -> {
                    invested = invested.add(amount);
                    if (txQuantity.signum() > 0) {
                        quantity = quantity.add(txQuantity);
                    }
                    avgCost = averageCost(invested, quantity);
                }

                case WITHDRAWAL -> {
                    invested = invested.subtract(amount).max(BigDecimal.ZERO);
                    if (txQuantity.signum() > 0) {
                        quantity = quantity.subtract(txQuantity)
                                .max(BigDecimal.ZERO);
                    }
                    avgCost = averageCost(invested, quantity);
                }

                case DIVIDEND, INTEREST -> realized = realized.add(amount);

                case FEE -> realized = realized.subtract(amount);
            }
        }

        investment.setQuantity(units(quantity));
        investment.setInvestedAmount(scale(invested));
        investment.setRealizedPnl(scale(realized));
        investment.setAvgCost(units(avgCost));

        investmentRepository.updateInvestment(investment);
    }

    // ==========================================
    // HELPERS
    // ==========================================

    private void applyInvestmentRequest(
            Investment investment,
            String userId,
            InvestmentRequest request) {

        investment.setName(request.getName().trim());
        investment.setAssetType(request.getAssetType());
        investment.setPlatform(trimToNull(request.getPlatform()));
        investment.setSymbol(trimToNull(request.getSymbol()));
        investment.setCurrency(resolveCurrency(userId, request.getCurrency()));
        investment.setNotes(trimToNull(request.getNotes()));
    }

    private InvestmentResponse toInvestmentResponse(Investment investment) {

        InvestmentResponse response = new InvestmentResponse();

        response.setInvestmentId(investment.getInvestmentId());
        response.setName(investment.getName());
        response.setAssetType(investment.getAssetType());
        response.setPlatform(investment.getPlatform());
        response.setSymbol(investment.getSymbol());
        response.setCurrency(investment.getCurrency());
        response.setQuantity(investment.getQuantity());
        response.setAvgCost(investment.getAvgCost());
        response.setInvestedAmount(scale(investment.getInvestedAmount()));
        response.setRealizedPnl(scale(investment.getRealizedPnl()));
        response.setCurrentPrice(investment.getCurrentPrice());
        response.setCurrentValue(
                investment.getCurrentValue() == null
                        ? null
                        : scale(investment.getCurrentValue()));
        response.setValuationDate(investment.getValuationDate());
        response.setValuationSource(investment.getValuationSource());
        response.setNotes(investment.getNotes());
        response.setCreatedAt(investment.getCreatedAt() != null
                ? investment.getCreatedAt().toString()
                : null);
        response.setUpdatedAt(investment.getUpdatedAt() != null
                ? investment.getUpdatedAt().toString()
                : null);

        BigDecimal invested = nz(investment.getInvestedAmount());
        BigDecimal unrealized = effectiveCurrentValue(investment)
                .subtract(invested);

        response.setUnrealizedPnl(scale(unrealized));
        response.setUnrealizedPnlPercent(percent(unrealized, invested));

        return response;
    }

    private Investment requireInvestment(String investmentId, String userId) {
        return investmentRepository
                .findInvestmentByIdAndUser(investmentId, userId)
                .orElseThrow(() -> notFound("Investment not found"));
    }

    // A holding with no manual valuation is treated as being at cost, so its
    // unrealised P&L is zero rather than invented.
    private BigDecimal effectiveCurrentValue(Investment investment) {
        return investment.getCurrentValue() != null
                ? investment.getCurrentValue()
                : nz(investment.getInvestedAmount());
    }

    private BigDecimal averageCost(BigDecimal invested, BigDecimal quantity) {
        if (quantity.signum() == 0) {
            return BigDecimal.ZERO;
        }
        return invested.divide(quantity, UNIT_SCALE, RoundingMode.HALF_UP);
    }

    private BigDecimal requirePositiveAmount(BigDecimal amount) {

        if (amount == null || amount.signum() <= 0) {
            throw badRequest("Amount must be greater than zero");
        }

        return scale(amount);
    }

    private BigDecimal percent(BigDecimal numerator, BigDecimal denominator) {

        if (denominator == null || denominator.signum() == 0) {
            return zero();
        }

        return numerator.multiply(HUNDRED)
                .divide(denominator, MONEY_SCALE, RoundingMode.HALF_UP);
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
                                    FinancialProfileService.SUPPORTED_CURRENCIES));
        }

        return normalized;
    }

    private BigDecimal scale(BigDecimal value) {
        return nz(value).setScale(MONEY_SCALE, RoundingMode.HALF_UP);
    }

    private BigDecimal units(BigDecimal value) {
        return nz(value).setScale(UNIT_SCALE, RoundingMode.HALF_UP);
    }

    private BigDecimal nz(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    private BigDecimal nzUnits(BigDecimal value) {
        return value == null ? zeroUnits() : value;
    }

    private BigDecimal zero() {
        return BigDecimal.ZERO.setScale(MONEY_SCALE);
    }

    private BigDecimal zeroUnits() {
        return BigDecimal.ZERO.setScale(UNIT_SCALE);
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
