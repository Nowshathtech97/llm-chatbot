
package com.nowshath.llm.chatbot.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.nowshath.llm.chatbot.dto.BillPaymentRequest;
import com.nowshath.llm.chatbot.dto.BillPaymentResponse;
import com.nowshath.llm.chatbot.dto.BusinessBillRequest;
import com.nowshath.llm.chatbot.dto.BusinessBillResponse;
import com.nowshath.llm.chatbot.dto.BusinessSupplierRequest;
import com.nowshath.llm.chatbot.dto.BusinessSupplierResponse;
import com.nowshath.llm.chatbot.dto.PayablesOverviewResponse;
import com.nowshath.llm.chatbot.entity.BillStatus;
import com.nowshath.llm.chatbot.entity.BusinessBill;
import com.nowshath.llm.chatbot.entity.BusinessBillPayment;
import com.nowshath.llm.chatbot.entity.BusinessSupplier;
import com.nowshath.llm.chatbot.entity.FinancialProfile;
import com.nowshath.llm.chatbot.entity.Transaction;
import com.nowshath.llm.chatbot.entity.TransactionType;
import com.nowshath.llm.chatbot.repository.BusinessBillRepository;
import com.nowshath.llm.chatbot.repository.FinancialProfileRepository;
import com.nowshath.llm.chatbot.repository.TransactionRepository;

/**
 * Supplier bills and payables for the authenticated user.
 *
 * <p>Accounting rules enforced here:
 * <ul>
 *   <li>A bill itself creates no ledger row. Each payment against it is the
 *       moment the cost is recognised, so it creates exactly one EXPENSE row
 *       whose id is stored on the payment.</li>
 *   <li>Deleting a payment removes its expense row; deleting a bill removes
 *       every expense row it produced, so the ledger is never left with a
 *       dangling cost.</li>
 * </ul>
 */
@Service
public class BusinessBillService {

    private static final String DEFAULT_CURRENCY = "INR";
    private static final String CATEGORY_EXPENSE = "Business expense";

    private static final int MONEY_SCALE = 2;

    private final BusinessBillRepository businessBillRepository;
    private final TransactionRepository transactionRepository;
    private final FinancialProfileRepository financialProfileRepository;

    public BusinessBillService(
            BusinessBillRepository businessBillRepository,
            TransactionRepository transactionRepository,
            FinancialProfileRepository financialProfileRepository) {

        this.businessBillRepository = businessBillRepository;
        this.transactionRepository = transactionRepository;
        this.financialProfileRepository = financialProfileRepository;
    }

    // ==========================================
    // SUPPLIERS
    // ==========================================

    @Transactional
    public BusinessSupplierResponse createSupplier(
            String userId,
            BusinessSupplierRequest request) {

        BusinessSupplier supplier = new BusinessSupplier();
        supplier.setSupplierId(UUID.randomUUID().toString());
        supplier.setUserId(userId);
        applySupplierRequest(supplier, request);

        return BusinessSupplierResponse.from(
                businessBillRepository.insertSupplier(supplier));
    }

    public List<BusinessSupplierResponse> listSuppliers(String userId) {
        return businessBillRepository.findSuppliersByUser(userId).stream()
                .map(BusinessSupplierResponse::from)
                .toList();
    }

    public BusinessSupplierResponse getSupplier(
            String userId,
            String supplierId) {

        return BusinessSupplierResponse.from(requireSupplier(supplierId, userId));
    }

    @Transactional
    public BusinessSupplierResponse updateSupplier(
            String userId,
            String supplierId,
            BusinessSupplierRequest request) {

        BusinessSupplier supplier = requireSupplier(supplierId, userId);
        applySupplierRequest(supplier, request);
        businessBillRepository.updateSupplier(supplier);

        return BusinessSupplierResponse.from(requireSupplier(supplierId, userId));
    }

    @Transactional
    public void deleteSupplier(String userId, String supplierId) {

        if (businessBillRepository.deleteSupplierByIdAndUser(
                supplierId, userId) == 0) {
            throw notFound("Supplier not found");
        }
    }

    // ==========================================
    // BILLS
    // ==========================================

    @Transactional
    public BusinessBillResponse createBill(String userId, BusinessBillRequest request) {

        ensureSupplierExists(userId, request.getSupplierId());

        BusinessBill bill = new BusinessBill();
        bill.setBillId(UUID.randomUUID().toString());
        bill.setUserId(userId);
        bill.setSupplierId(trimToNull(request.getSupplierId()));
        bill.setBillNumber(trimToNull(request.getBillNumber()));
        bill.setBillDate(request.getBillDate());
        bill.setDueDate(request.getDueDate());
        bill.setAmount(scale(request.getAmount()));
        bill.setAmountPaid(zero());
        bill.setCurrency(resolveCurrency(userId, request.getCurrency()));
        bill.setCategory(trimToNull(request.getCategory()));
        bill.setStatus(BillStatus.UNPAID);
        bill.setNotes(trimToNull(request.getNotes()));

        return toBillResponse(businessBillRepository.insertBill(bill));
    }

    public List<BusinessBillResponse> listBills(String userId) {
        return businessBillRepository.findBillsByUser(userId).stream()
                .map(this::toBillResponse)
                .toList();
    }

    public BusinessBillResponse getBill(String userId, String billId) {
        return toBillResponse(requireBill(billId, userId));
    }

    @Transactional
    public BusinessBillResponse updateBill(
            String userId,
            String billId,
            BusinessBillRequest request) {

        BusinessBill bill = requireBill(billId, userId);

        ensureSupplierExists(userId, request.getSupplierId());

        BigDecimal amount = scale(request.getAmount());

        if (nz(bill.getAmountPaid()).compareTo(amount) > 0) {
            throw badRequest(
                    "Amount cannot be less than the amount already paid");
        }

        bill.setSupplierId(trimToNull(request.getSupplierId()));
        bill.setBillNumber(trimToNull(request.getBillNumber()));
        bill.setBillDate(request.getBillDate());
        bill.setDueDate(request.getDueDate());
        bill.setAmount(amount);
        bill.setCurrency(resolveCurrency(userId, request.getCurrency()));
        bill.setCategory(trimToNull(request.getCategory()));
        bill.setNotes(trimToNull(request.getNotes()));

        businessBillRepository.updateBill(bill);

        return toBillResponse(requireBill(billId, userId));
    }

    @Transactional
    public void deleteBill(String userId, String billId) {

        requireBill(billId, userId);

        // Keep the ledger consistent: every payment this bill produced owns one
        // expense row, so remove them all before the bill disappears.
        for (BusinessBillPayment payment
                : businessBillRepository.findPaymentsByBill(billId, userId)) {
            deleteLedgerRow(userId, payment.getLedgerTransactionId());
        }

        if (businessBillRepository.deleteBillByIdAndUser(billId, userId) == 0) {
            throw notFound("Bill not found");
        }
    }

    // ==========================================
    // BILL PAYMENTS
    // ==========================================

    @Transactional
    public BillPaymentResponse addPayment(
            String userId,
            String billId,
            BillPaymentRequest request) {

        BusinessBill bill = requireBill(billId, userId);

        BigDecimal amount = requirePaymentAmount(request.getAmount());

        BigDecimal balance =
                nz(bill.getAmount()).subtract(nz(bill.getAmountPaid()));

        if (amount.compareTo(balance) > 0) {
            throw badRequest("Amount exceeds the outstanding balance on this bill");
        }

        String ledgerTransactionId =
                createExpenseLedgerRow(userId, bill, request, amount);

        BusinessBillPayment payment = new BusinessBillPayment();
        payment.setPaymentId(UUID.randomUUID().toString());
        payment.setBillId(billId);
        payment.setUserId(userId);
        payment.setAmount(amount);
        payment.setCurrency(bill.getCurrency());
        payment.setPaymentDate(request.getPaymentDate());
        payment.setPaymentMethod(request.getPaymentMethod());
        payment.setReference(trimToNull(request.getReference()));
        payment.setNotes(trimToNull(request.getNotes()));
        payment.setLedgerTransactionId(ledgerTransactionId);

        BusinessBillPayment saved = businessBillRepository.insertPayment(payment);

        BigDecimal paid = scale(nz(bill.getAmountPaid()).add(amount));
        bill.setAmountPaid(paid);
        bill.setStatus(deriveBillStatus(nz(bill.getAmount()), paid));
        businessBillRepository.updateBill(bill);

        return BillPaymentResponse.from(saved);
    }

    public List<BillPaymentResponse> listPayments(
            String userId,
            String billId) {

        requireBill(billId, userId);

        return businessBillRepository.findPaymentsByBill(billId, userId).stream()
                .map(BillPaymentResponse::from)
                .toList();
    }

    @Transactional
    public void deletePayment(
            String userId,
            String billId,
            String paymentId) {

        BusinessBill bill = requireBill(billId, userId);

        BusinessBillPayment payment = businessBillRepository
                .findPaymentByIdAndUser(paymentId, userId)
                .filter(found -> found.getBillId().equals(billId))
                .orElseThrow(() -> notFound("Payment not found"));

        if (businessBillRepository.deletePaymentByIdAndUser(
                paymentId, userId) == 0) {
            throw notFound("Payment not found");
        }

        deleteLedgerRow(userId, payment.getLedgerTransactionId());

        // Rebuild the payable from the payments that remain.
        BigDecimal paid = scale(
                businessBillRepository.sumPaidByBill(billId, userId));
        bill.setAmountPaid(paid);
        bill.setStatus(deriveBillStatus(nz(bill.getAmount()), paid));
        businessBillRepository.updateBill(bill);
    }

    // ==========================================
    // OVERVIEW
    // ==========================================

    public PayablesOverviewResponse payablesOverview(String userId) {

        String currency = resolveCurrency(userId, null);

        List<BusinessBill> bills = businessBillRepository.findBillsByUser(userId);

        int unpaid = 0;
        int partiallyPaid = 0;
        int paid = 0;
        int overdue = 0;

        BigDecimal totalBilled = BigDecimal.ZERO;
        BigDecimal totalPaid = BigDecimal.ZERO;
        BigDecimal overdueAmount = BigDecimal.ZERO;

        List<BusinessBillResponse> responses = new ArrayList<>();
        List<BusinessBillResponse> overdueBills = new ArrayList<>();
        List<BusinessBillResponse> upcomingBills = new ArrayList<>();

        for (BusinessBill bill : bills) {

            BusinessBillResponse response = toBillResponse(bill);
            responses.add(response);

            switch (response.getStatus()) {
                case UNPAID -> unpaid++;
                case PARTIALLY_PAID -> partiallyPaid++;
                case PAID -> paid++;
                case OVERDUE -> overdue++;
            }

            if (response.isOverdue()) {
                overdueBills.add(response);
            } else if (response.getBalanceDue() != null
                    && response.getBalanceDue().signum() > 0) {
                upcomingBills.add(response);
            }

            // Totals only combine bills that share the primary currency.
            if (!currency.equals(bill.getCurrency())) {
                continue;
            }

            totalBilled = totalBilled.add(nz(bill.getAmount()));
            totalPaid = totalPaid.add(nz(bill.getAmountPaid()));

            if (response.isOverdue()) {
                overdueAmount = overdueAmount.add(nz(response.getBalanceDue()));
            }
        }

        BigDecimal totalOutstanding =
                totalBilled.subtract(totalPaid).max(BigDecimal.ZERO);

        PayablesOverviewResponse overview = new PayablesOverviewResponse();
        overview.setCurrency(currency);
        overview.setBillCount(bills.size());
        overview.setUnpaidCount(unpaid);
        overview.setPartiallyPaidCount(partiallyPaid);
        overview.setPaidCount(paid);
        overview.setOverdueCount(overdue);
        overview.setTotalBilled(scale(totalBilled));
        overview.setTotalPaid(scale(totalPaid));
        overview.setTotalOutstanding(scale(totalOutstanding));
        overview.setOverdueAmount(scale(overdueAmount));
        overview.setBills(responses);
        overview.setOverdueBills(overdueBills);
        overview.setUpcomingBills(upcomingBills);

        return overview;
    }

    // ==========================================
    // HELPERS
    // ==========================================

    private void applySupplierRequest(
            BusinessSupplier supplier,
            BusinessSupplierRequest request) {

        supplier.setName(request.getName().trim());
        supplier.setCompanyName(trimToNull(request.getCompanyName()));
        supplier.setEmail(trimToNull(request.getEmail()));
        supplier.setPhone(trimToNull(request.getPhone()));
        supplier.setBillingAddress(trimToNull(request.getBillingAddress()));
        supplier.setTaxIdentifier(trimToNull(request.getTaxIdentifier()));
        supplier.setNotes(trimToNull(request.getNotes()));
    }

    private BusinessBillResponse toBillResponse(BusinessBill bill) {

        String supplierName = bill.getSupplierId() == null
                ? null
                : businessBillRepository
                        .findSupplierByIdAndUser(
                                bill.getSupplierId(), bill.getUserId())
                        .map(BusinessSupplier::getName)
                        .orElse(null);

        return BusinessBillResponse.from(bill, supplierName);
    }

    private BusinessBill requireBill(String billId, String userId) {
        return businessBillRepository.findBillByIdAndUser(billId, userId)
                .orElseThrow(() -> notFound("Bill not found"));
    }

    private BusinessSupplier requireSupplier(String supplierId, String userId) {
        return businessBillRepository.findSupplierByIdAndUser(supplierId, userId)
                .orElseThrow(() -> notFound("Supplier not found"));
    }

    private void ensureSupplierExists(String userId, String supplierId) {

        String id = trimToNull(supplierId);

        if (id != null
                && businessBillRepository
                        .findSupplierByIdAndUser(id, userId)
                        .isEmpty()) {

            throw notFound("Supplier not found");
        }
    }

    private BillStatus deriveBillStatus(BigDecimal amount, BigDecimal paid) {

        if (paid.signum() <= 0) {
            return BillStatus.UNPAID;
        }
        if (paid.compareTo(amount) >= 0) {
            return BillStatus.PAID;
        }
        return BillStatus.PARTIALLY_PAID;
    }

    private String createExpenseLedgerRow(
            String userId,
            BusinessBill bill,
            BillPaymentRequest request,
            BigDecimal amount) {

        String label = bill.getBillNumber();

        if (label == null && bill.getSupplierId() != null) {
            label = businessBillRepository
                    .findSupplierByIdAndUser(bill.getSupplierId(), userId)
                    .map(BusinessSupplier::getName)
                    .orElse(null);
        }

        if (label == null) {
            label = bill.getBillId();
        }

        String category = bill.getCategory() != null
                ? bill.getCategory()
                : CATEGORY_EXPENSE;

        Transaction transaction = new Transaction();
        transaction.setTransactionId(UUID.randomUUID().toString());
        transaction.setUserId(userId);
        transaction.setTransactionType(TransactionType.EXPENSE);
        transaction.setAmount(scale(amount));
        transaction.setCurrency(bill.getCurrency());
        transaction.setCategory(category);
        transaction.setDescription("Bill " + label);
        transaction.setPaymentMethod(request.getPaymentMethod());
        transaction.setTransactionDate(request.getPaymentDate());
        transaction.setNotes(trimToNull(request.getNotes()));

        return transactionRepository.insert(transaction).getTransactionId();
    }

    private void deleteLedgerRow(String userId, String ledgerTransactionId) {

        if (ledgerTransactionId != null) {
            transactionRepository.deleteByIdAndUser(ledgerTransactionId, userId);
        }
    }

    private BigDecimal requirePaymentAmount(BigDecimal amount) {

        if (amount == null || amount.signum() <= 0) {
            throw badRequest("Amount must be greater than zero");
        }

        return scale(amount);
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

    private BigDecimal nz(BigDecimal value) {
        return value == null ? BigDecimal.ZERO : value;
    }

    private BigDecimal zero() {
        return BigDecimal.ZERO.setScale(MONEY_SCALE);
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
