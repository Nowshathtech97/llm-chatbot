
package com.nowshath.llm.chatbot.service;

import java.math.BigDecimal;
import java.math.RoundingMode;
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

import com.nowshath.llm.chatbot.dto.BusinessCustomerRequest;
import com.nowshath.llm.chatbot.dto.BusinessCustomerResponse;
import com.nowshath.llm.chatbot.dto.InvoiceItemRequest;
import com.nowshath.llm.chatbot.dto.InvoicePaymentRequest;
import com.nowshath.llm.chatbot.dto.InvoicePaymentResponse;
import com.nowshath.llm.chatbot.dto.InvoiceRequest;
import com.nowshath.llm.chatbot.dto.InvoiceResponse;
import com.nowshath.llm.chatbot.dto.ReceivablesOverviewResponse;
import com.nowshath.llm.chatbot.entity.BusinessCustomer;
import com.nowshath.llm.chatbot.entity.BusinessInvoice;
import com.nowshath.llm.chatbot.entity.BusinessInvoiceItem;
import com.nowshath.llm.chatbot.entity.BusinessInvoicePayment;
import com.nowshath.llm.chatbot.entity.FinancialProfile;
import com.nowshath.llm.chatbot.entity.InvoiceStatus;
import com.nowshath.llm.chatbot.entity.PaymentMethod;
import com.nowshath.llm.chatbot.entity.Transaction;
import com.nowshath.llm.chatbot.entity.TransactionType;
import com.nowshath.llm.chatbot.repository.BusinessInvoiceRepository;
import com.nowshath.llm.chatbot.repository.FinancialProfileRepository;
import com.nowshath.llm.chatbot.repository.TransactionRepository;

/**
 * Business sales, invoices and receivables for the authenticated user.
 *
 * <p>Accounting rules enforced here:
 * <ul>
 *   <li>Revenue is recognised once, when an invoice transitions to ISSUED: a
 *       single INCOME ledger row is created for the invoice total and its id is
 *       stored on the invoice. A draft invoice, and cancelling an invoice, create
 *       no revenue.</li>
 *   <li>Customer payments are settlement, not income. Recording a receipt only
 *       increases {@code amount_paid} and changes the status — it never creates a
 *       ledger row, so revenue is never counted twice.</li>
 *   <li>Revenue earned ({@code totalInvoiced}) and cash collected
 *       ({@code totalCollected}) are reported separately from the receivable that
 *       remains.</li>
 * </ul>
 */
@Service
public class BusinessInvoiceService {

    private static final String DEFAULT_CURRENCY = "INR";
    private static final String CATEGORY_REVENUE = "Business revenue";

    private static final int MONEY_SCALE = 2;
    private static final int QUANTITY_SCALE = 3;

    private static final BigDecimal HUNDRED = new BigDecimal("100");

    private final BusinessInvoiceRepository businessInvoiceRepository;
    private final TransactionRepository transactionRepository;
    private final FinancialProfileRepository financialProfileRepository;

    public BusinessInvoiceService(
            BusinessInvoiceRepository businessInvoiceRepository,
            TransactionRepository transactionRepository,
            FinancialProfileRepository financialProfileRepository) {

        this.businessInvoiceRepository = businessInvoiceRepository;
        this.transactionRepository = transactionRepository;
        this.financialProfileRepository = financialProfileRepository;
    }

    // ==========================================
    // CUSTOMERS
    // ==========================================

    @Transactional
    public BusinessCustomerResponse createCustomer(
            String userId,
            BusinessCustomerRequest request) {

        BusinessCustomer customer = new BusinessCustomer();
        customer.setCustomerId(UUID.randomUUID().toString());
        customer.setUserId(userId);
        applyCustomerRequest(customer, request);

        return BusinessCustomerResponse.from(
                businessInvoiceRepository.insertCustomer(customer));
    }

    public List<BusinessCustomerResponse> listCustomers(String userId) {
        return businessInvoiceRepository.findCustomersByUser(userId).stream()
                .map(BusinessCustomerResponse::from)
                .toList();
    }

    public BusinessCustomerResponse getCustomer(
            String userId,
            String customerId) {

        return BusinessCustomerResponse.from(requireCustomer(customerId, userId));
    }

    @Transactional
    public BusinessCustomerResponse updateCustomer(
            String userId,
            String customerId,
            BusinessCustomerRequest request) {

        BusinessCustomer customer = requireCustomer(customerId, userId);
        applyCustomerRequest(customer, request);
        businessInvoiceRepository.updateCustomer(customer);

        return BusinessCustomerResponse.from(requireCustomer(customerId, userId));
    }

    @Transactional
    public void deleteCustomer(String userId, String customerId) {

        if (businessInvoiceRepository.deleteCustomerByIdAndUser(
                customerId, userId) == 0) {
            throw notFound("Customer not found");
        }
    }

    // ==========================================
    // INVOICES
    // ==========================================

    @Transactional
    public InvoiceResponse createInvoice(String userId, InvoiceRequest request) {

        ensureCustomerExists(userId, request.getCustomerId());

        BusinessInvoice invoice = new BusinessInvoice();
        invoice.setInvoiceId(UUID.randomUUID().toString());
        invoice.setUserId(userId);
        invoice.setCustomerId(trimToNull(request.getCustomerId()));
        invoice.setInvoiceNumber(request.getInvoiceNumber().trim());
        invoice.setInvoiceDate(request.getInvoiceDate());
        invoice.setDueDate(request.getDueDate());
        invoice.setCurrency(resolveCurrency(userId, request.getCurrency()));
        invoice.setStatus(InvoiceStatus.DRAFT);
        invoice.setAmountPaid(zero());
        invoice.setPaymentTerms(trimToNull(request.getPaymentTerms()));
        invoice.setNotes(trimToNull(request.getNotes()));
        invoice.setLedgerTransactionId(null);

        List<BusinessInvoiceItem> items =
                buildItems(invoice.getInvoiceId(), request.getItems());
        applyTotals(invoice, items);

        BusinessInvoice saved = businessInvoiceRepository.insertInvoice(invoice);
        businessInvoiceRepository.insertItems(items);

        return toInvoiceResponse(saved);
    }

    public List<InvoiceResponse> listInvoices(String userId) {
        return businessInvoiceRepository.findInvoicesByUser(userId).stream()
                .map(this::toInvoiceResponse)
                .toList();
    }

    public InvoiceResponse getInvoice(String userId, String invoiceId) {
        return toInvoiceResponse(requireInvoice(invoiceId, userId));
    }

    @Transactional
    public InvoiceResponse updateInvoice(
            String userId,
            String invoiceId,
            InvoiceRequest request) {

        BusinessInvoice invoice = requireInvoice(invoiceId, userId);

        if (invoice.getStatus() != InvoiceStatus.DRAFT) {
            throw badRequest("Only a draft invoice can be edited");
        }

        ensureCustomerExists(userId, request.getCustomerId());

        invoice.setCustomerId(trimToNull(request.getCustomerId()));
        invoice.setInvoiceNumber(request.getInvoiceNumber().trim());
        invoice.setInvoiceDate(request.getInvoiceDate());
        invoice.setDueDate(request.getDueDate());
        invoice.setCurrency(resolveCurrency(userId, request.getCurrency()));
        invoice.setPaymentTerms(trimToNull(request.getPaymentTerms()));
        invoice.setNotes(trimToNull(request.getNotes()));

        List<BusinessInvoiceItem> items = buildItems(invoiceId, request.getItems());
        applyTotals(invoice, items);

        businessInvoiceRepository.updateInvoice(invoice);
        businessInvoiceRepository.deleteItemsByInvoice(invoiceId);
        businessInvoiceRepository.insertItems(items);

        return toInvoiceResponse(requireInvoice(invoiceId, userId));
    }

    @Transactional
    public void deleteInvoice(String userId, String invoiceId) {

        BusinessInvoice invoice = requireInvoice(invoiceId, userId);

        // Keep the ledger consistent: an issued invoice owns a single revenue
        // row, so delete it before the invoice (and its payments) disappear.
        deleteLedgerRow(userId, invoice.getLedgerTransactionId());

        if (businessInvoiceRepository.deleteInvoiceByIdAndUser(
                invoiceId, userId) == 0) {
            throw notFound("Invoice not found");
        }
    }

    @Transactional
    public InvoiceResponse issueInvoice(String userId, String invoiceId) {

        BusinessInvoice invoice = requireInvoice(invoiceId, userId);

        if (invoice.getStatus() != InvoiceStatus.DRAFT) {
            throw badRequest("Only a draft invoice can be issued");
        }

        invoice.setLedgerTransactionId(createRevenueLedgerRow(userId, invoice));
        invoice.setStatus(InvoiceStatus.ISSUED);
        businessInvoiceRepository.updateInvoice(invoice);

        return toInvoiceResponse(requireInvoice(invoiceId, userId));
    }

    @Transactional
    public InvoiceResponse cancelInvoice(String userId, String invoiceId) {

        BusinessInvoice invoice = requireInvoice(invoiceId, userId);

        if (invoice.getStatus() == InvoiceStatus.PAID) {
            throw badRequest("A paid invoice cannot be cancelled");
        }

        if (invoice.getStatus() == InvoiceStatus.CANCELLED) {
            throw badRequest("Invoice is already cancelled");
        }

        // Removing the revenue row keeps revenue earned equal to the ledger.
        deleteLedgerRow(userId, invoice.getLedgerTransactionId());
        invoice.setLedgerTransactionId(null);
        invoice.setStatus(InvoiceStatus.CANCELLED);
        businessInvoiceRepository.updateInvoice(invoice);

        return toInvoiceResponse(requireInvoice(invoiceId, userId));
    }

    // ==========================================
    // INVOICE PAYMENTS
    // ==========================================

    @Transactional
    public InvoicePaymentResponse addPayment(
            String userId,
            String invoiceId,
            InvoicePaymentRequest request) {

        BusinessInvoice invoice = requireInvoice(invoiceId, userId);

        if (invoice.getStatus() == InvoiceStatus.DRAFT
                || invoice.getStatus() == InvoiceStatus.CANCELLED) {

            throw badRequest(
                    "Payments can only be recorded against an issued invoice");
        }

        BigDecimal amount = requirePaymentAmount(request.getAmount());

        BigDecimal balance = nz(invoice.getTotalAmount())
                .subtract(nz(invoice.getAmountPaid()));

        if (amount.compareTo(balance) > 0) {
            throw badRequest(
                    "Amount exceeds the outstanding balance on this invoice");
        }

        // A customer payment settles a receivable that was already recognised
        // as income on issue, so it deliberately creates no ledger row.
        BusinessInvoicePayment payment = new BusinessInvoicePayment();
        payment.setPaymentId(UUID.randomUUID().toString());
        payment.setInvoiceId(invoiceId);
        payment.setUserId(userId);
        payment.setAmount(amount);
        payment.setCurrency(invoice.getCurrency());
        payment.setPaymentDate(request.getPaymentDate());
        payment.setPaymentMethod(request.getPaymentMethod());
        payment.setReference(trimToNull(request.getReference()));
        payment.setNotes(trimToNull(request.getNotes()));

        BusinessInvoicePayment saved =
                businessInvoiceRepository.insertPayment(payment);

        BigDecimal paid = scale(nz(invoice.getAmountPaid()).add(amount));
        invoice.setAmountPaid(paid);
        invoice.setStatus(deriveInvoiceStatus(nz(invoice.getTotalAmount()), paid));
        businessInvoiceRepository.updateInvoice(invoice);

        return InvoicePaymentResponse.from(saved);
    }

    public List<InvoicePaymentResponse> listPayments(
            String userId,
            String invoiceId) {

        requireInvoice(invoiceId, userId);

        return businessInvoiceRepository.findPaymentsByInvoice(invoiceId, userId)
                .stream()
                .map(InvoicePaymentResponse::from)
                .toList();
    }

    @Transactional
    public void deletePayment(
            String userId,
            String invoiceId,
            String paymentId) {

        BusinessInvoice invoice = requireInvoice(invoiceId, userId);

        businessInvoiceRepository.findPaymentByIdAndUser(paymentId, userId)
                .filter(found -> found.getInvoiceId().equals(invoiceId))
                .orElseThrow(() -> notFound("Payment not found"));

        if (businessInvoiceRepository.deletePaymentByIdAndUser(
                paymentId, userId) == 0) {
            throw notFound("Payment not found");
        }

        // Rebuild the receivable from the payments that remain.
        if (invoice.getStatus() != InvoiceStatus.CANCELLED) {
            BigDecimal paid = scale(
                    businessInvoiceRepository.sumPaidByInvoice(invoiceId, userId));
            invoice.setAmountPaid(paid);
            invoice.setStatus(
                    deriveInvoiceStatus(nz(invoice.getTotalAmount()), paid));
            businessInvoiceRepository.updateInvoice(invoice);
        }
    }

    // ==========================================
    // OVERVIEW
    // ==========================================

    public ReceivablesOverviewResponse receivablesOverview(String userId) {

        String currency = resolveCurrency(userId, null);

        List<BusinessInvoice> invoices =
                businessInvoiceRepository.findInvoicesByUser(userId);
        Map<String, BigDecimal> paidByInvoice =
                businessInvoiceRepository.paidByInvoiceForUser(userId);

        int draft = 0;
        int unpaid = 0;
        int partiallyPaid = 0;
        int paid = 0;
        int overdue = 0;

        BigDecimal totalInvoiced = BigDecimal.ZERO;
        BigDecimal totalCollected = BigDecimal.ZERO;
        BigDecimal overdueAmount = BigDecimal.ZERO;

        List<InvoiceResponse> responses = new ArrayList<>();
        List<InvoiceResponse> overdueInvoices = new ArrayList<>();
        List<InvoiceResponse> upcomingInvoices = new ArrayList<>();

        for (BusinessInvoice invoice : invoices) {

            InvoiceResponse response = toInvoiceResponse(invoice);
            responses.add(response);

            switch (response.getStatus()) {
                case DRAFT -> draft++;
                case ISSUED -> unpaid++;
                case PARTIALLY_PAID -> partiallyPaid++;
                case PAID -> paid++;
                case OVERDUE -> overdue++;
                case CANCELLED -> { }
            }

            if (response.isOverdue()) {
                overdueInvoices.add(response);
            } else if (response.getBalanceDue() != null
                    && response.getBalanceDue().signum() > 0
                    && response.getStatus() != InvoiceStatus.DRAFT
                    && response.getStatus() != InvoiceStatus.CANCELLED) {
                upcomingInvoices.add(response);
            }

            // Totals only combine invoices that share the primary currency; a
            // different currency cannot be summed without a real exchange rate.
            if (!currency.equals(invoice.getCurrency())) {
                continue;
            }

            InvoiceStatus status = invoice.getStatus();
            boolean earned = status != InvoiceStatus.DRAFT
                    && status != InvoiceStatus.CANCELLED;

            if (earned) {
                totalInvoiced = totalInvoiced.add(nz(invoice.getTotalAmount()));
                totalCollected = totalCollected.add(paidByInvoice.getOrDefault(
                        invoice.getInvoiceId(), nz(invoice.getAmountPaid())));
            }

            if (response.isOverdue()) {
                overdueAmount = overdueAmount.add(nz(response.getBalanceDue()));
            }
        }

        BigDecimal totalOutstanding = totalInvoiced
                .subtract(totalCollected)
                .max(BigDecimal.ZERO);

        ReceivablesOverviewResponse overview = new ReceivablesOverviewResponse();
        overview.setCurrency(currency);
        overview.setInvoiceCount(invoices.size());
        overview.setDraftCount(draft);
        overview.setUnpaidCount(unpaid);
        overview.setPartiallyPaidCount(partiallyPaid);
        overview.setPaidCount(paid);
        overview.setOverdueCount(overdue);
        overview.setTotalInvoiced(scale(totalInvoiced));
        overview.setTotalCollected(scale(totalCollected));
        overview.setTotalOutstanding(scale(totalOutstanding));
        overview.setOverdueAmount(scale(overdueAmount));
        overview.setInvoices(responses);
        overview.setOverdueInvoices(overdueInvoices);
        overview.setUpcomingInvoices(upcomingInvoices);

        return overview;
    }

    // ==========================================
    // HELPERS
    // ==========================================

    private void applyCustomerRequest(
            BusinessCustomer customer,
            BusinessCustomerRequest request) {

        customer.setName(request.getName().trim());
        customer.setCompanyName(trimToNull(request.getCompanyName()));
        customer.setEmail(trimToNull(request.getEmail()));
        customer.setPhone(trimToNull(request.getPhone()));
        customer.setBillingAddress(trimToNull(request.getBillingAddress()));
        customer.setTaxIdentifier(trimToNull(request.getTaxIdentifier()));
        customer.setNotes(trimToNull(request.getNotes()));
    }

    private List<BusinessInvoiceItem> buildItems(
            String invoiceId,
            List<InvoiceItemRequest> requests) {

        List<BusinessInvoiceItem> items = new ArrayList<>();

        int position = 0;

        for (InvoiceItemRequest request : requests) {

            BigDecimal quantity = quantity(request.getQuantity());
            BigDecimal unitPrice = scale(request.getUnitPrice());
            BigDecimal discount = request.getDiscount() == null
                    ? zero()
                    : scale(request.getDiscount());
            BigDecimal taxPercent = request.getTaxPercent() == null
                    ? zero()
                    : scale(request.getTaxPercent());

            BusinessInvoiceItem item = new BusinessInvoiceItem();
            item.setItemId(UUID.randomUUID().toString());
            item.setInvoiceId(invoiceId);
            item.setPosition(++position);
            item.setDescription(request.getDescription().trim());
            item.setQuantity(quantity);
            item.setUnitPrice(unitPrice);
            item.setDiscount(discount);
            item.setTaxPercent(taxPercent);
            item.setLineTotal(scale(
                    quantity.multiply(unitPrice).subtract(discount)));

            items.add(item);
        }

        return items;
    }

    // subtotal = sum of line totals, discountTotal = sum of discounts,
    // taxTotal = sum of line taxes, totalAmount = subtotal + taxTotal.
    private void applyTotals(
            BusinessInvoice invoice,
            List<BusinessInvoiceItem> items) {

        BigDecimal subtotal = BigDecimal.ZERO;
        BigDecimal discountTotal = BigDecimal.ZERO;
        BigDecimal taxTotal = BigDecimal.ZERO;

        for (BusinessInvoiceItem item : items) {
            subtotal = subtotal.add(nz(item.getLineTotal()));
            discountTotal = discountTotal.add(nz(item.getDiscount()));
            taxTotal = taxTotal.add(lineTax(item));
        }

        invoice.setSubtotal(scale(subtotal));
        invoice.setDiscountTotal(scale(discountTotal));
        invoice.setTaxTotal(scale(taxTotal));
        invoice.setTotalAmount(scale(subtotal.add(taxTotal)));
    }

    private BigDecimal lineTax(BusinessInvoiceItem item) {
        return nz(item.getLineTotal())
                .multiply(nz(item.getTaxPercent()))
                .divide(HUNDRED, MONEY_SCALE, RoundingMode.HALF_UP);
    }

    private InvoiceResponse toInvoiceResponse(BusinessInvoice invoice) {

        String customerName = invoice.getCustomerId() == null
                ? null
                : businessInvoiceRepository
                        .findCustomerByIdAndUser(
                                invoice.getCustomerId(), invoice.getUserId())
                        .map(BusinessCustomer::getName)
                        .orElse(null);

        List<BusinessInvoiceItem> items =
                businessInvoiceRepository.findItemsByInvoice(invoice.getInvoiceId());

        return InvoiceResponse.from(invoice, customerName, items);
    }

    private BusinessInvoice requireInvoice(String invoiceId, String userId) {
        return businessInvoiceRepository.findInvoiceByIdAndUser(invoiceId, userId)
                .orElseThrow(() -> notFound("Invoice not found"));
    }

    private BusinessCustomer requireCustomer(String customerId, String userId) {
        return businessInvoiceRepository.findCustomerByIdAndUser(customerId, userId)
                .orElseThrow(() -> notFound("Customer not found"));
    }

    private void ensureCustomerExists(String userId, String customerId) {

        String id = trimToNull(customerId);

        if (id != null
                && businessInvoiceRepository
                        .findCustomerByIdAndUser(id, userId)
                        .isEmpty()) {

            throw notFound("Customer not found");
        }
    }

    private InvoiceStatus deriveInvoiceStatus(
            BigDecimal total,
            BigDecimal paid) {

        if (paid.signum() <= 0) {
            return InvoiceStatus.ISSUED;
        }
        if (paid.compareTo(total) >= 0) {
            return InvoiceStatus.PAID;
        }
        return InvoiceStatus.PARTIALLY_PAID;
    }

    private String createRevenueLedgerRow(
            String userId,
            BusinessInvoice invoice) {

        Transaction transaction = new Transaction();
        transaction.setTransactionId(UUID.randomUUID().toString());
        transaction.setUserId(userId);
        transaction.setTransactionType(TransactionType.INCOME);
        transaction.setAmount(scale(invoice.getTotalAmount()));
        transaction.setCurrency(invoice.getCurrency());
        transaction.setCategory(CATEGORY_REVENUE);
        transaction.setDescription("Invoice " + invoice.getInvoiceNumber());
        transaction.setPaymentMethod(PaymentMethod.OTHER);
        transaction.setTransactionDate(invoice.getInvoiceDate());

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

    private BigDecimal quantity(BigDecimal value) {
        return nz(value).setScale(QUANTITY_SCALE, RoundingMode.HALF_UP);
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
