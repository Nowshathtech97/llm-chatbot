
package com.nowshath.llm.chatbot.service;

import java.math.BigDecimal;
import java.math.MathContext;
import java.math.RoundingMode;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.UUID;
import java.util.stream.Collectors;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.nowshath.llm.chatbot.dto.LoanInstallmentResponse;
import com.nowshath.llm.chatbot.dto.LoanOverviewResponse;
import com.nowshath.llm.chatbot.dto.LoanPaymentRequest;
import com.nowshath.llm.chatbot.dto.LoanPaymentResponse;
import com.nowshath.llm.chatbot.dto.LoanRequest;
import com.nowshath.llm.chatbot.dto.LoanResponse;
import com.nowshath.llm.chatbot.entity.FinancialProfile;
import com.nowshath.llm.chatbot.entity.InstallmentStatus;
import com.nowshath.llm.chatbot.entity.InterestType;
import com.nowshath.llm.chatbot.entity.Loan;
import com.nowshath.llm.chatbot.entity.LoanInstallment;
import com.nowshath.llm.chatbot.entity.LoanPayment;
import com.nowshath.llm.chatbot.entity.LoanPaymentType;
import com.nowshath.llm.chatbot.entity.LoanStatus;
import com.nowshath.llm.chatbot.entity.Transaction;
import com.nowshath.llm.chatbot.entity.TransactionType;
import com.nowshath.llm.chatbot.repository.FinancialProfileRepository;
import com.nowshath.llm.chatbot.repository.LoanRepository;
import com.nowshath.llm.chatbot.repository.TransactionRepository;

/**
 * Loans and EMI management for the authenticated user.
 *
 * <p>Accounting rules enforced here:
 * <ul>
 *   <li>The principal of a loan is a liability, never income. Disbursement does
 *       not create a ledger row.</li>
 *   <li>An EMI payment is split: its principal component reduces the liability
 *       (no ledger row) and its interest component is an expense (exactly one
 *       ledger row). The whole EMI is therefore never counted as an expense.</li>
 *   <li>A prepayment or foreclosure is applied entirely to principal.</li>
 * </ul>
 * The amortization schedule is generated with {@link BigDecimal}; the final
 * installment absorbs rounding drift so the closing principal is exactly zero.
 */
@Service
public class LoanService {

    private static final String DEFAULT_CURRENCY = "INR";
    private static final String CATEGORY_INTEREST = "Loan interest";

    private static final int MONEY_SCALE = 2;
    private static final int RATE_SCALE = 4;

    private static final BigDecimal HUNDRED = new BigDecimal("100");
    private static final BigDecimal MONTHS_PER_YEAR = new BigDecimal("12");
    private static final BigDecimal RATE_DIVISOR = new BigDecimal("1200");

    private final LoanRepository loanRepository;
    private final TransactionRepository transactionRepository;
    private final FinancialProfileRepository financialProfileRepository;

    public LoanService(
            LoanRepository loanRepository,
            TransactionRepository transactionRepository,
            FinancialProfileRepository financialProfileRepository) {

        this.loanRepository = loanRepository;
        this.transactionRepository = transactionRepository;
        this.financialProfileRepository = financialProfileRepository;
    }

    // ==========================================
    // LOANS
    // ==========================================

    @Transactional
    public LoanResponse createLoan(String userId, LoanRequest request) {

        Loan loan = new Loan();
        loan.setLoanId(UUID.randomUUID().toString());
        loan.setUserId(userId);
        applyLoanRequest(loan, userId, request);

        BigDecimal emi = request.getEmiAmount() != null
                ? scale(request.getEmiAmount())
                : computeEmi(
                        loan.getPrincipalAmount(),
                        loan.getInterestRate(),
                        loan.getInterestType(),
                        loan.getTenureMonths()
                );

        loan.setEmiAmount(emi);
        loan.setStatus(LoanStatus.ACTIVE);
        loan.setOutstandingPrincipal(scale(loan.getPrincipalAmount()));
        loan.setTotalPrincipalPaid(zero());
        loan.setTotalInterestPaid(zero());

        Loan saved = loanRepository.insertLoan(loan);

        List<LoanInstallment> schedule = buildSchedule(
                saved.getLoanId(),
                userId,
                saved.getPrincipalAmount(),
                saved.getInterestRate(),
                saved.getInterestType(),
                saved.getTenureMonths(),
                emi,
                1,
                firstDueDate(saved.getStartDate(), saved.getEmiDueDay())
        );

        loanRepository.insertInstallments(schedule);

        return toLoanResponse(saved, schedule);
    }

    public List<LoanResponse> listLoans(String userId) {

        List<LoanResponse> responses = new ArrayList<>();

        for (Loan loan : loanRepository.findLoansByUser(userId)) {
            responses.add(toLoanResponse(loan));
        }

        return responses;
    }

    public LoanResponse getLoan(String userId, String loanId) {
        return toLoanResponse(requireLoan(loanId, userId));
    }

    @Transactional
    public LoanResponse updateLoan(
            String userId,
            String loanId,
            LoanRequest request) {

        Loan loan = requireLoan(loanId, userId);

        boolean termsChanged = termsChanged(loan, request);

        if (termsChanged
                && loanRepository.countPaymentsByLoan(loanId, userId) > 0) {

            throw badRequest(
                    "Loan terms cannot be changed once payments have been recorded");
        }

        applyLoanRequest(loan, userId, request);

        if (termsChanged) {
            // Rebuild the whole schedule against the new terms.
            BigDecimal emi = request.getEmiAmount() != null
                    ? scale(request.getEmiAmount())
                    : computeEmi(
                            loan.getPrincipalAmount(),
                            loan.getInterestRate(),
                            loan.getInterestType(),
                            loan.getTenureMonths()
                    );

            loan.setEmiAmount(emi);
            loan.setStatus(LoanStatus.ACTIVE);
            loan.setOutstandingPrincipal(scale(loan.getPrincipalAmount()));
            loan.setTotalPrincipalPaid(zero());
            loan.setTotalInterestPaid(zero());

            loanRepository.updateLoan(loan);
            loanRepository.deleteAllInstallmentsByLoan(loanId, userId);

            loanRepository.insertInstallments(buildSchedule(
                    loanId,
                    userId,
                    loan.getPrincipalAmount(),
                    loan.getInterestRate(),
                    loan.getInterestType(),
                    loan.getTenureMonths(),
                    emi,
                    1,
                    firstDueDate(loan.getStartDate(), loan.getEmiDueDay())
            ));
        } else {
            loanRepository.updateLoan(loan);
        }

        return toLoanResponse(requireLoan(loanId, userId));
    }

    @Transactional
    public void deleteLoan(String userId, String loanId) {

        Loan loan = requireLoan(loanId, userId);

        // Keep the ledger consistent: remove the interest rows this loan created.
        for (LoanPayment payment
                : loanRepository.findPaymentsByLoan(loanId, userId)) {

            if (payment.getLedgerTransactionId() != null) {
                transactionRepository.deleteByIdAndUser(
                        payment.getLedgerTransactionId(), userId);
            }
        }

        if (loanRepository.deleteLoanByIdAndUser(loan.getLoanId(), userId) == 0) {
            throw notFound("Loan not found");
        }
    }

    // ==========================================
    // OVERVIEW
    // ==========================================

    public LoanOverviewResponse overview(String userId) {

        String currency = resolveCurrency(userId, null);
        List<Loan> loans = loanRepository.findLoansByUser(userId);

        BigDecimal totalBorrowed = BigDecimal.ZERO;
        BigDecimal totalOutstanding = BigDecimal.ZERO;
        BigDecimal totalPrincipalPaid = BigDecimal.ZERO;
        BigDecimal totalInterestPaid = BigDecimal.ZERO;
        BigDecimal monthlyEmi = BigDecimal.ZERO;

        int activeLoans = 0;
        int closedLoans = 0;

        List<LoanResponse> loanResponses = new ArrayList<>();

        for (Loan loan : loans) {

            loanResponses.add(toLoanResponse(loan));

            if (loan.getStatus() == LoanStatus.ACTIVE) {
                activeLoans++;
            } else {
                closedLoans++;
            }

            // Only loans in the primary currency roll up into the totals;
            // other currencies cannot be summed without a real exchange rate.
            if (currency.equals(loan.getCurrency())) {
                totalBorrowed = totalBorrowed.add(loan.getPrincipalAmount());
                totalOutstanding = totalOutstanding.add(loan.getOutstandingPrincipal());
                totalPrincipalPaid = totalPrincipalPaid.add(loan.getTotalPrincipalPaid());
                totalInterestPaid = totalInterestPaid.add(loan.getTotalInterestPaid());

                if (loan.getStatus() == LoanStatus.ACTIVE) {
                    monthlyEmi = monthlyEmi.add(loan.getEmiAmount());
                }
            }
        }

        Map<String, String> loanNames = loans.stream().collect(Collectors.toMap(
                Loan::getLoanId,
                Loan::getLoanName,
                (first, second) -> first
        ));

        List<LoanInstallmentResponse> upcoming = new ArrayList<>();
        List<LoanInstallmentResponse> overdue = new ArrayList<>();

        for (LoanInstallment installment
                : loanRepository.findUnpaidInstallmentsByUser(userId)) {

            LoanInstallmentResponse response =
                    LoanInstallmentResponse.from(installment);
            response.setLoanName(loanNames.get(installment.getLoanId()));

            if (response.isOverdue()) {
                overdue.add(response);
            } else {
                upcoming.add(response);
            }
        }

        LoanOverviewResponse overview = new LoanOverviewResponse();
        overview.setCurrency(currency);
        overview.setLoanCount(loans.size());
        overview.setActiveLoanCount(activeLoans);
        overview.setClosedLoanCount(closedLoans);
        overview.setTotalPrincipalBorrowed(scale(totalBorrowed));
        overview.setTotalOutstanding(scale(totalOutstanding));
        overview.setTotalPrincipalPaid(scale(totalPrincipalPaid));
        overview.setTotalInterestPaid(scale(totalInterestPaid));
        overview.setMonthlyEmi(scale(monthlyEmi));
        overview.setUpcomingInstallmentCount(upcoming.size());
        overview.setOverdueInstallmentCount(overdue.size());
        overview.setLoans(loanResponses);
        overview.setUpcomingInstallments(upcoming);
        overview.setOverdueInstallments(overdue);

        return overview;
    }

    // ==========================================
    // SCHEDULE
    // ==========================================

    public List<LoanInstallmentResponse> schedule(String userId, String loanId) {

        Loan loan = requireLoan(loanId, userId);

        return loanRepository.findInstallmentsByLoan(loanId, userId).stream()
                .map(installment -> {
                    LoanInstallmentResponse response =
                            LoanInstallmentResponse.from(installment);
                    response.setLoanName(loan.getLoanName());
                    return response;
                })
                .toList();
    }

    // ==========================================
    // PAYMENTS
    // ==========================================

    @Transactional
    public LoanPaymentResponse addPayment(
            String userId,
            String loanId,
            LoanPaymentRequest request) {

        Loan loan = requireLoan(loanId, userId);

        if (loan.getStatus() != LoanStatus.ACTIVE) {
            throw badRequest(
                    "Payments can only be recorded against an active loan");
        }

        BigDecimal amount = normalizeAmount(request.getAmount());

        LoanPaymentType type = request.getPaymentType() == null
                ? LoanPaymentType.EMI
                : request.getPaymentType();

        LoanInstallment installment = null;
        BigDecimal principalComponent;
        BigDecimal interestComponent;

        if (type == LoanPaymentType.EMI) {

            installment = resolveInstallment(loan, userId, request.getInstallmentId());

            BigDecimal paidInterest = loanRepository
                    .sumInterestPaidForInstallment(
                            installment.getInstallmentId(), userId);
            BigDecimal paidPrincipal = loanRepository
                    .sumPrincipalPaidForInstallment(
                            installment.getInstallmentId(), userId);

            BigDecimal remainingInterest = installment.getInterestComponent()
                    .subtract(paidInterest)
                    .max(BigDecimal.ZERO);
            BigDecimal remainingPrincipal = installment.getPrincipalComponent()
                    .subtract(paidPrincipal)
                    .max(BigDecimal.ZERO);
            BigDecimal remainingDue = remainingInterest.add(remainingPrincipal);

            if (remainingDue.signum() <= 0) {
                throw badRequest("This installment is already fully paid");
            }

            if (amount.compareTo(remainingDue) > 0) {
                throw badRequest(
                        "Amount exceeds the amount still due on this installment");
            }

            // Interest is settled before principal, as in real loan accounting.
            interestComponent = amount.min(remainingInterest);
            principalComponent = amount.subtract(interestComponent);

        } else {

            // A prepayment / foreclosure is applied entirely to principal.
            if (amount.compareTo(loan.getOutstandingPrincipal()) > 0) {
                throw badRequest("Amount exceeds the outstanding principal");
            }

            principalComponent = amount;
            interestComponent = zero();
        }

        interestComponent = scale(interestComponent);
        principalComponent = scale(principalComponent);

        String ledgerTransactionId = interestComponent.signum() > 0
                ? createInterestLedgerRow(
                        userId, loan, interestComponent, request)
                : null;

        LoanPayment payment = new LoanPayment();
        payment.setPaymentId(UUID.randomUUID().toString());
        payment.setLoanId(loanId);
        payment.setInstallmentId(
                installment != null ? installment.getInstallmentId() : null);
        payment.setUserId(userId);
        payment.setPaymentType(type);
        payment.setAmount(amount);
        payment.setPrincipalComponent(principalComponent);
        payment.setInterestComponent(interestComponent);
        payment.setCurrency(loan.getCurrency());
        payment.setPaymentDate(request.getPaymentDate());
        payment.setPaymentMethod(request.getPaymentMethod());
        payment.setReference(trimToNull(request.getReference()));
        payment.setNotes(trimToNull(request.getNotes()));
        payment.setLedgerTransactionId(ledgerTransactionId);

        LoanPayment saved = loanRepository.insertPayment(payment);

        if (installment != null) {
            applyPaymentToInstallment(
                    installment, amount, request.getPaymentDate());
        }

        loan.setTotalPrincipalPaid(scale(
                loan.getTotalPrincipalPaid().add(principalComponent)));
        loan.setTotalInterestPaid(scale(
                loan.getTotalInterestPaid().add(interestComponent)));
        loan.setOutstandingPrincipal(scale(
                loan.getOutstandingPrincipal()
                        .subtract(principalComponent)
                        .max(BigDecimal.ZERO)));

        if (loan.getOutstandingPrincipal().signum() == 0) {
            loan.setStatus(type == LoanPaymentType.FORECLOSURE
                    ? LoanStatus.FORECLOSED
                    : LoanStatus.CLOSED);
        }

        loanRepository.updateLoan(loan);

        if (type != LoanPaymentType.EMI) {
            regenerateRemainingSchedule(loan, userId);
        }

        return LoanPaymentResponse.from(saved);
    }

    public List<LoanPaymentResponse> listPayments(
            String userId,
            String loanId) {

        requireLoan(loanId, userId);

        return loanRepository.findPaymentsByLoan(loanId, userId).stream()
                .map(LoanPaymentResponse::from)
                .toList();
    }

    @Transactional
    public void deletePayment(
            String userId,
            String loanId,
            String paymentId) {

        LoanPayment payment = loanRepository
                .findPaymentByIdAndUser(paymentId, userId)
                .orElseThrow(() -> notFound("Payment not found"));

        if (!payment.getLoanId().equals(loanId)) {
            throw notFound("Payment not found");
        }

        if (loanRepository.deletePaymentByIdAndUser(paymentId, userId) == 0) {
            throw notFound("Payment not found");
        }

        if (payment.getLedgerTransactionId() != null) {
            transactionRepository.deleteByIdAndUser(
                    payment.getLedgerTransactionId(), userId);
        }

        // Recompute the loan's liability and installment settlement from the
        // payments that remain, so a deletion never leaves stale totals.
        Loan loan = requireLoan(loanId, userId);
        recalculateLoan(loan);
    }

    // ==========================================
    // AMORTIZATION ENGINE
    // ==========================================

    // Equated monthly installment. REDUCING uses the standard annuity formula on
    // the outstanding balance; FLAT spreads interest charged on the original
    // principal evenly across the tenure.
    private BigDecimal computeEmi(
            BigDecimal principal,
            BigDecimal annualRate,
            InterestType interestType,
            int tenureMonths) {

        if (interestType == InterestType.FLAT) {
            BigDecimal totalInterest = principal
                    .multiply(annualRate)
                    .multiply(BigDecimal.valueOf(tenureMonths))
                    .divide(RATE_DIVISOR, MONEY_SCALE, RoundingMode.HALF_UP);

            return principal.add(totalInterest)
                    .divide(BigDecimal.valueOf(tenureMonths),
                            MONEY_SCALE, RoundingMode.HALF_UP);
        }

        BigDecimal monthlyRate = monthlyRate(annualRate);

        if (monthlyRate.signum() == 0) {
            return principal.divide(BigDecimal.valueOf(tenureMonths),
                    MONEY_SCALE, RoundingMode.HALF_UP);
        }

        BigDecimal onePlusRate = BigDecimal.ONE.add(monthlyRate);
        BigDecimal factor = onePlusRate.pow(tenureMonths, new MathContext(20));

        return principal.multiply(monthlyRate).multiply(factor)
                .divide(factor.subtract(BigDecimal.ONE),
                        MONEY_SCALE, RoundingMode.HALF_UP);
    }

    /**
     * Build the full amortization schedule. Every installment records its
     * opening and closing principal. The final installment repays whatever
     * principal is left so the schedule always closes at exactly zero, absorbing
     * any rounding difference from the EMI.
     */
    private List<LoanInstallment> buildSchedule(
            String loanId,
            String userId,
            BigDecimal principal,
            BigDecimal annualRate,
            InterestType interestType,
            int tenureMonths,
            BigDecimal emi,
            int startNumber,
            LocalDate firstDueDate) {

        List<LoanInstallment> installments = new ArrayList<>();

        BigDecimal monthlyRate = monthlyRate(annualRate);

        BigDecimal flatInterestPerMonth = null;

        if (interestType == InterestType.FLAT) {
            BigDecimal totalInterest = principal
                    .multiply(annualRate)
                    .multiply(BigDecimal.valueOf(tenureMonths))
                    .divide(RATE_DIVISOR, MONEY_SCALE + 2, RoundingMode.HALF_UP);

            flatInterestPerMonth = totalInterest
                    .divide(BigDecimal.valueOf(tenureMonths),
                            MONEY_SCALE, RoundingMode.HALF_UP);
        }

        BigDecimal opening = scale(principal);

        for (int index = 0; index < tenureMonths; index++) {

            BigDecimal interest = interestType == InterestType.FLAT
                    ? flatInterestPerMonth
                    : opening.multiply(monthlyRate)
                            .setScale(MONEY_SCALE, RoundingMode.HALF_UP);

            BigDecimal principalComponent;
            boolean last = index == tenureMonths - 1;

            if (last) {
                principalComponent = opening;
            } else {
                principalComponent = emi.subtract(interest);

                if (principalComponent.signum() < 0) {
                    principalComponent = BigDecimal.ZERO;
                }
                if (principalComponent.compareTo(opening) > 0) {
                    principalComponent = opening;
                }
            }

            BigDecimal total = principalComponent.add(interest);
            BigDecimal closing = opening
                    .subtract(principalComponent)
                    .max(BigDecimal.ZERO);

            LoanInstallment installment = new LoanInstallment();
            installment.setInstallmentId(UUID.randomUUID().toString());
            installment.setLoanId(loanId);
            installment.setUserId(userId);
            installment.setInstallmentNumber(startNumber + index);
            installment.setDueDate(firstDueDate.plusMonths(index));
            installment.setOpeningPrincipal(scale(opening));
            installment.setPrincipalComponent(scale(principalComponent));
            installment.setInterestComponent(scale(interest));
            installment.setTotalAmount(scale(total));
            installment.setClosingPrincipal(scale(closing));
            installment.setAmountPaid(zero());
            installment.setStatus(InstallmentStatus.PENDING);
            installment.setPaidDate(null);

            installments.add(installment);

            opening = closing;
        }

        return installments;
    }

    // After a prepayment the remaining balance is re-amortised over the
    // installments that have not been touched yet, so the schedule always sums
    // to the outstanding principal.
    private void regenerateRemainingSchedule(Loan loan, String userId) {

        List<LoanInstallment> installments =
                loanRepository.findInstallmentsByLoan(loan.getLoanId(), userId);

        List<LoanInstallment> rebuildable = installments.stream()
                .filter(installment -> installment.getAmountPaid().signum() == 0)
                .toList();

        if (rebuildable.isEmpty()) {
            return;
        }

        int remainingCount = rebuildable.size();
        int startNumber = rebuildable.get(0).getInstallmentNumber();
        LocalDate firstDueDate = rebuildable.get(0).getDueDate();

        loanRepository.deleteUnpaidInstallments(loan.getLoanId(), userId);

        if (loan.getOutstandingPrincipal().signum() <= 0) {
            return;
        }

        BigDecimal emi = computeEmi(
                loan.getOutstandingPrincipal(),
                loan.getInterestRate(),
                loan.getInterestType(),
                remainingCount
        );

        loanRepository.insertInstallments(buildSchedule(
                loan.getLoanId(),
                userId,
                loan.getOutstandingPrincipal(),
                loan.getInterestRate(),
                loan.getInterestType(),
                remainingCount,
                emi,
                startNumber,
                firstDueDate
        ));

        loan.setEmiAmount(emi);
        loanRepository.updateLoan(loan);
    }

    // ==========================================
    // HELPERS
    // ==========================================

    private void applyLoanRequest(
            Loan loan,
            String userId,
            LoanRequest request) {

        loan.setLoanName(request.getLoanName().trim());
        loan.setLender(request.getLender().trim());
        loan.setLoanType(request.getLoanType());
        loan.setPrincipalAmount(scale(request.getPrincipalAmount()));
        loan.setInterestRate(
                request.getInterestRate().setScale(RATE_SCALE, RoundingMode.HALF_UP));
        loan.setInterestType(request.getInterestType() == null
                ? InterestType.REDUCING
                : request.getInterestType());
        loan.setStartDate(request.getStartDate());
        loan.setTenureMonths(request.getTenureMonths());
        loan.setEmiDueDay(request.getEmiDueDay());
        loan.setCurrency(resolveCurrency(userId, request.getCurrency()));
        loan.setNotes(trimToNull(request.getNotes()));
    }

    private boolean termsChanged(Loan loan, LoanRequest request) {

        return loan.getPrincipalAmount()
                        .compareTo(scale(request.getPrincipalAmount())) != 0
                || loan.getInterestRate().compareTo(request.getInterestRate()
                        .setScale(RATE_SCALE, RoundingMode.HALF_UP)) != 0
                || (request.getInterestType() != null
                        && request.getInterestType() != loan.getInterestType())
                || !loan.getStartDate().equals(request.getStartDate())
                || !loan.getTenureMonths().equals(request.getTenureMonths())
                || !loan.getEmiDueDay().equals(request.getEmiDueDay())
                || (request.getEmiAmount() != null
                        && loan.getEmiAmount()
                                .compareTo(scale(request.getEmiAmount())) != 0);
    }

    private LoanInstallment resolveInstallment(
            Loan loan,
            String userId,
            String installmentId) {

        if (installmentId != null && !installmentId.isBlank()) {

            LoanInstallment installment = loanRepository
                    .findInstallmentByIdAndUser(installmentId, userId)
                    .orElseThrow(() -> notFound("Installment not found"));

            if (!installment.getLoanId().equals(loan.getLoanId())) {
                throw badRequest("Installment does not belong to this loan");
            }

            return installment;
        }

        return loanRepository.findInstallmentsByLoan(loan.getLoanId(), userId)
                .stream()
                .filter(installment -> installment.getTotalAmount()
                        .subtract(installment.getAmountPaid())
                        .signum() > 0)
                .findFirst()
                .orElseThrow(() -> badRequest(
                        "There is no outstanding installment on this loan"));
    }

    private void applyPaymentToInstallment(
            LoanInstallment installment,
            BigDecimal amount,
            LocalDate paymentDate) {

        BigDecimal paid = installment.getAmountPaid().add(amount);
        installment.setAmountPaid(scale(paid));

        boolean settled = paid.compareTo(installment.getTotalAmount()) >= 0;
        installment.setStatus(settled
                ? InstallmentStatus.PAID
                : InstallmentStatus.PARTIALLY_PAID);
        installment.setPaidDate(settled ? paymentDate : null);

        loanRepository.updateInstallment(installment);
    }

    private String createInterestLedgerRow(
            String userId,
            Loan loan,
            BigDecimal interest,
            LoanPaymentRequest request) {

        Transaction transaction = new Transaction();
        transaction.setTransactionId(UUID.randomUUID().toString());
        transaction.setUserId(userId);
        transaction.setTransactionType(TransactionType.EXPENSE);
        transaction.setAmount(scale(interest));
        transaction.setCurrency(loan.getCurrency());
        transaction.setCategory(CATEGORY_INTEREST);
        transaction.setDescription(loan.getLoanName() + " interest");
        transaction.setPaymentMethod(request.getPaymentMethod());
        transaction.setTransactionDate(request.getPaymentDate());
        transaction.setNotes(trimToNull(request.getNotes()));

        return transactionRepository.insert(transaction).getTransactionId();
    }

    // Rebuild the loan's totals and installment settlement from its payments.
    private void recalculateLoan(Loan loan) {

        LoanRepository.PaymentTotals totals = loanRepository
                .paymentTotalsByLoan(loan.getLoanId(), loan.getUserId());

        loan.setTotalPrincipalPaid(scale(totals.principal()));
        loan.setTotalInterestPaid(scale(totals.interest()));

        BigDecimal outstanding = loan.getPrincipalAmount()
                .subtract(totals.principal())
                .max(BigDecimal.ZERO);
        loan.setOutstandingPrincipal(scale(outstanding));

        if (outstanding.signum() == 0 && totals.payments() > 0) {
            if (loan.getStatus() == LoanStatus.ACTIVE) {
                loan.setStatus(LoanStatus.CLOSED);
            }
        } else if (loan.getStatus() != LoanStatus.ACTIVE) {
            loan.setStatus(LoanStatus.ACTIVE);
        }

        loanRepository.updateLoan(loan);

        Map<String, BigDecimal> paidByInstallment = loanRepository
                .paidAmountByInstallment(loan.getLoanId(), loan.getUserId());

        for (LoanInstallment installment
                : loanRepository.findInstallmentsByLoan(loan.getLoanId(), loan.getUserId())) {

            BigDecimal amountPaid = scale(paidByInstallment.getOrDefault(
                    installment.getInstallmentId(), BigDecimal.ZERO));

            installment.setAmountPaid(amountPaid);

            if (amountPaid.signum() == 0) {
                installment.setStatus(InstallmentStatus.PENDING);
                installment.setPaidDate(null);
            } else if (amountPaid.compareTo(installment.getTotalAmount()) >= 0) {
                installment.setStatus(InstallmentStatus.PAID);
            } else {
                installment.setStatus(InstallmentStatus.PARTIALLY_PAID);
            }

            loanRepository.updateInstallment(installment);
        }
    }

    private LoanResponse toLoanResponse(Loan loan) {
        return toLoanResponse(
                loan,
                loanRepository.findInstallmentsByLoan(loan.getLoanId(), loan.getUserId()));
    }

    private LoanResponse toLoanResponse(
            Loan loan,
            List<LoanInstallment> installments) {

        LoanResponse response = new LoanResponse();

        response.setLoanId(loan.getLoanId());
        response.setLoanName(loan.getLoanName());
        response.setLender(loan.getLender());
        response.setLoanType(loan.getLoanType());
        response.setPrincipalAmount(scale(loan.getPrincipalAmount()));
        response.setInterestRate(loan.getInterestRate());
        response.setInterestType(loan.getInterestType());
        response.setStartDate(loan.getStartDate());
        response.setTenureMonths(loan.getTenureMonths());
        response.setEmiAmount(scale(loan.getEmiAmount()));
        response.setEmiDueDay(loan.getEmiDueDay());
        response.setCurrency(loan.getCurrency());
        response.setStatus(loan.getStatus());
        response.setOutstandingPrincipal(scale(loan.getOutstandingPrincipal()));
        response.setTotalPrincipalPaid(scale(loan.getTotalPrincipalPaid()));
        response.setTotalInterestPaid(scale(loan.getTotalInterestPaid()));
        response.setNotes(loan.getNotes());
        response.setCreatedAt(loan.getCreatedAt() != null
                ? loan.getCreatedAt().toString()
                : null);
        response.setUpdatedAt(loan.getUpdatedAt() != null
                ? loan.getUpdatedAt().toString()
                : null);

        BigDecimal totalInterest = BigDecimal.ZERO;
        int paidInstallments = 0;
        LoanInstallment next = null;

        for (LoanInstallment installment : installments) {

            totalInterest = totalInterest.add(
                    installment.getInterestComponent() == null
                            ? BigDecimal.ZERO
                            : installment.getInterestComponent());

            BigDecimal remaining = installment.getTotalAmount()
                    .subtract(installment.getAmountPaid());

            if (remaining.signum() <= 0) {
                paidInstallments++;
            } else if (next == null) {
                next = installment;
            }
        }

        response.setTotalInterestPayable(scale(totalInterest));
        response.setTotalPayable(scale(
                loan.getPrincipalAmount().add(totalInterest)));
        response.setTotalPaid(scale(
                loan.getTotalPrincipalPaid().add(loan.getTotalInterestPaid())));
        response.setProgressPercent(percentage(
                loan.getTotalPrincipalPaid(), loan.getPrincipalAmount()));
        response.setInstallmentsPaid(paidInstallments);
        response.setInstallmentsRemaining(installments.size() - paidInstallments);

        if (next != null) {
            response.setNextDueDate(next.getDueDate());
            response.setNextInstallmentAmount(scale(
                    next.getTotalAmount().subtract(next.getAmountPaid())));
        }

        return response;
    }

    private Loan requireLoan(String loanId, String userId) {
        return loanRepository.findLoanByIdAndUser(loanId, userId)
                .orElseThrow(() -> notFound("Loan not found"));
    }

    private LocalDate firstDueDate(LocalDate startDate, int dueDay) {
        return startDate.plusMonths(1).withDayOfMonth(dueDay);
    }

    private BigDecimal monthlyRate(BigDecimal annualRate) {
        return annualRate.divide(BigDecimal.valueOf(1200), 12, RoundingMode.HALF_UP);
    }

    private BigDecimal percentage(BigDecimal numerator, BigDecimal denominator) {

        if (denominator == null || denominator.signum() == 0) {
            return BigDecimal.ZERO.setScale(MONEY_SCALE);
        }

        return numerator.multiply(HUNDRED)
                .divide(denominator, MONEY_SCALE, RoundingMode.HALF_UP)
                .min(HUNDRED);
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

    private BigDecimal zero() {
        return BigDecimal.ZERO.setScale(MONEY_SCALE);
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
