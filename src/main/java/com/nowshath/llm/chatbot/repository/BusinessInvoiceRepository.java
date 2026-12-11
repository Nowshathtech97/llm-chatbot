
package com.nowshath.llm.chatbot.repository;

import java.math.BigDecimal;
import java.sql.Date;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import com.nowshath.llm.chatbot.entity.BusinessCustomer;
import com.nowshath.llm.chatbot.entity.BusinessInvoice;
import com.nowshath.llm.chatbot.entity.BusinessInvoiceItem;
import com.nowshath.llm.chatbot.entity.BusinessInvoicePayment;
import com.nowshath.llm.chatbot.entity.InvoiceStatus;
import com.nowshath.llm.chatbot.entity.PaymentMethod;

/**
 * Data access for the sales / receivables module. Every statement is scoped to
 * the owning user and uses bound parameters, so a user can never read or change
 * another user's records and SQL injection is not possible.
 *
 * <p>The invoice items table has no owner column of its own; it is only ever
 * reached through an invoice that has already been proved to belong to the
 * user.
 */
@Repository
public class BusinessInvoiceRepository {

    private final JdbcTemplate jdbcTemplate;

    public BusinessInvoiceRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    private final RowMapper<BusinessCustomer> customerMapper = (rs, rowNum) -> {
        BusinessCustomer customer = new BusinessCustomer();
        customer.setCustomerId(rs.getString("customer_id"));
        customer.setUserId(rs.getString("user_id"));
        customer.setName(rs.getString("name"));
        customer.setCompanyName(rs.getString("company_name"));
        customer.setEmail(rs.getString("email"));
        customer.setPhone(rs.getString("phone"));
        customer.setBillingAddress(rs.getString("billing_address"));
        customer.setTaxIdentifier(rs.getString("tax_identifier"));
        customer.setNotes(rs.getString("notes"));
        customer.setCreatedAt(rs.getObject("created_at", OffsetDateTime.class));
        customer.setUpdatedAt(rs.getObject("updated_at", OffsetDateTime.class));
        return customer;
    };

    private final RowMapper<BusinessInvoice> invoiceMapper = (rs, rowNum) -> {
        BusinessInvoice invoice = new BusinessInvoice();
        invoice.setInvoiceId(rs.getString("invoice_id"));
        invoice.setUserId(rs.getString("user_id"));
        invoice.setCustomerId(rs.getString("customer_id"));
        invoice.setInvoiceNumber(rs.getString("invoice_number"));
        invoice.setInvoiceDate(rs.getObject("invoice_date", LocalDate.class));
        invoice.setDueDate(rs.getObject("due_date", LocalDate.class));
        invoice.setSubtotal(rs.getBigDecimal("subtotal"));
        invoice.setDiscountTotal(rs.getBigDecimal("discount_total"));
        invoice.setTaxTotal(rs.getBigDecimal("tax_total"));
        invoice.setTotalAmount(rs.getBigDecimal("total_amount"));
        invoice.setAmountPaid(rs.getBigDecimal("amount_paid"));
        invoice.setCurrency(rs.getString("currency"));
        invoice.setStatus(InvoiceStatus.valueOf(rs.getString("status")));
        invoice.setPaymentTerms(rs.getString("payment_terms"));
        invoice.setNotes(rs.getString("notes"));
        invoice.setLedgerTransactionId(rs.getString("ledger_transaction_id"));
        invoice.setCreatedAt(rs.getObject("created_at", OffsetDateTime.class));
        invoice.setUpdatedAt(rs.getObject("updated_at", OffsetDateTime.class));
        return invoice;
    };

    private final RowMapper<BusinessInvoiceItem> itemMapper = (rs, rowNum) -> {
        BusinessInvoiceItem item = new BusinessInvoiceItem();
        item.setItemId(rs.getString("item_id"));
        item.setInvoiceId(rs.getString("invoice_id"));
        item.setPosition(rs.getInt("position"));
        item.setDescription(rs.getString("description"));
        item.setQuantity(rs.getBigDecimal("quantity"));
        item.setUnitPrice(rs.getBigDecimal("unit_price"));
        item.setDiscount(rs.getBigDecimal("discount"));
        item.setTaxPercent(rs.getBigDecimal("tax_percent"));
        item.setLineTotal(rs.getBigDecimal("line_total"));
        return item;
    };

    private final RowMapper<BusinessInvoicePayment> paymentMapper = (rs, rowNum) -> {
        BusinessInvoicePayment payment = new BusinessInvoicePayment();
        payment.setPaymentId(rs.getString("payment_id"));
        payment.setInvoiceId(rs.getString("invoice_id"));
        payment.setUserId(rs.getString("user_id"));
        payment.setAmount(rs.getBigDecimal("amount"));
        payment.setCurrency(rs.getString("currency"));
        payment.setPaymentDate(rs.getObject("payment_date", LocalDate.class));
        payment.setPaymentMethod(
                PaymentMethod.valueOf(rs.getString("payment_method")));
        payment.setReference(rs.getString("reference"));
        payment.setNotes(rs.getString("notes"));
        payment.setCreatedAt(rs.getObject("created_at", OffsetDateTime.class));
        return payment;
    };

    // ==========================================
    // CUSTOMERS
    // ==========================================

    public BusinessCustomer insertCustomer(BusinessCustomer customer) {
        String sql = """
                INSERT INTO business_customers (
                    customer_id, user_id, name, company_name, email, phone,
                    billing_address, tax_identifier, notes
                )
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;

        jdbcTemplate.update(
                sql,
                customer.getCustomerId(),
                customer.getUserId(),
                customer.getName(),
                customer.getCompanyName(),
                customer.getEmail(),
                customer.getPhone(),
                customer.getBillingAddress(),
                customer.getTaxIdentifier(),
                customer.getNotes()
        );

        return findCustomerByIdAndUser(
                customer.getCustomerId(),
                customer.getUserId()
        ).orElseThrow();
    }

    public int updateCustomer(BusinessCustomer customer) {
        String sql = """
                UPDATE business_customers
                SET name = ?,
                    company_name = ?,
                    email = ?,
                    phone = ?,
                    billing_address = ?,
                    tax_identifier = ?,
                    notes = ?,
                    updated_at = CURRENT_TIMESTAMP
                WHERE customer_id = ?
                AND user_id = ?
                """;

        return jdbcTemplate.update(
                sql,
                customer.getName(),
                customer.getCompanyName(),
                customer.getEmail(),
                customer.getPhone(),
                customer.getBillingAddress(),
                customer.getTaxIdentifier(),
                customer.getNotes(),
                customer.getCustomerId(),
                customer.getUserId()
        );
    }

    public Optional<BusinessCustomer> findCustomerByIdAndUser(
            String customerId,
            String userId) {

        return jdbcTemplate.query(
                """
                SELECT * FROM business_customers
                WHERE customer_id = ? AND user_id = ?
                """,
                customerMapper,
                customerId,
                userId
        ).stream().findFirst();
    }

    public List<BusinessCustomer> findCustomersByUser(String userId) {
        return jdbcTemplate.query(
                """
                SELECT * FROM business_customers
                WHERE user_id = ?
                ORDER BY LOWER(name) ASC, created_at ASC
                """,
                customerMapper,
                userId
        );
    }

    public int deleteCustomerByIdAndUser(String customerId, String userId) {
        return jdbcTemplate.update(
                """
                DELETE FROM business_customers
                WHERE customer_id = ? AND user_id = ?
                """,
                customerId,
                userId
        );
    }

    // ==========================================
    // INVOICES
    // ==========================================

    public BusinessInvoice insertInvoice(BusinessInvoice invoice) {
        String sql = """
                INSERT INTO business_invoices (
                    invoice_id, user_id, customer_id, invoice_number,
                    invoice_date, due_date, subtotal, discount_total, tax_total,
                    total_amount, amount_paid, currency, status, payment_terms,
                    notes, ledger_transaction_id
                )
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;

        jdbcTemplate.update(
                sql,
                invoice.getInvoiceId(),
                invoice.getUserId(),
                invoice.getCustomerId(),
                invoice.getInvoiceNumber(),
                Date.valueOf(invoice.getInvoiceDate()),
                Date.valueOf(invoice.getDueDate()),
                invoice.getSubtotal(),
                invoice.getDiscountTotal(),
                invoice.getTaxTotal(),
                invoice.getTotalAmount(),
                invoice.getAmountPaid(),
                invoice.getCurrency(),
                invoice.getStatus().name(),
                invoice.getPaymentTerms(),
                invoice.getNotes(),
                invoice.getLedgerTransactionId()
        );

        return findInvoiceByIdAndUser(
                invoice.getInvoiceId(),
                invoice.getUserId()
        ).orElseThrow();
    }

    public int updateInvoice(BusinessInvoice invoice) {
        String sql = """
                UPDATE business_invoices
                SET customer_id = ?,
                    invoice_number = ?,
                    invoice_date = ?,
                    due_date = ?,
                    subtotal = ?,
                    discount_total = ?,
                    tax_total = ?,
                    total_amount = ?,
                    amount_paid = ?,
                    currency = ?,
                    status = ?,
                    payment_terms = ?,
                    notes = ?,
                    ledger_transaction_id = ?,
                    updated_at = CURRENT_TIMESTAMP
                WHERE invoice_id = ?
                AND user_id = ?
                """;

        return jdbcTemplate.update(
                sql,
                invoice.getCustomerId(),
                invoice.getInvoiceNumber(),
                Date.valueOf(invoice.getInvoiceDate()),
                Date.valueOf(invoice.getDueDate()),
                invoice.getSubtotal(),
                invoice.getDiscountTotal(),
                invoice.getTaxTotal(),
                invoice.getTotalAmount(),
                invoice.getAmountPaid(),
                invoice.getCurrency(),
                invoice.getStatus().name(),
                invoice.getPaymentTerms(),
                invoice.getNotes(),
                invoice.getLedgerTransactionId(),
                invoice.getInvoiceId(),
                invoice.getUserId()
        );
    }

    public Optional<BusinessInvoice> findInvoiceByIdAndUser(
            String invoiceId,
            String userId) {

        return jdbcTemplate.query(
                """
                SELECT * FROM business_invoices
                WHERE invoice_id = ? AND user_id = ?
                """,
                invoiceMapper,
                invoiceId,
                userId
        ).stream().findFirst();
    }

    public List<BusinessInvoice> findInvoicesByUser(String userId) {
        return jdbcTemplate.query(
                """
                SELECT * FROM business_invoices
                WHERE user_id = ?
                ORDER BY invoice_date DESC, created_at DESC
                """,
                invoiceMapper,
                userId
        );
    }

    public int deleteInvoiceByIdAndUser(String invoiceId, String userId) {
        return jdbcTemplate.update(
                """
                DELETE FROM business_invoices
                WHERE invoice_id = ? AND user_id = ?
                """,
                invoiceId,
                userId
        );
    }

    // ==========================================
    // INVOICE ITEMS
    // ==========================================

    public void insertItems(List<BusinessInvoiceItem> items) {

        if (items == null || items.isEmpty()) {
            return;
        }

        String sql = """
                INSERT INTO business_invoice_items (
                    item_id, invoice_id, position, description, quantity,
                    unit_price, discount, tax_percent, line_total
                )
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;

        jdbcTemplate.batchUpdate(sql, items, items.size(), (ps, item) -> {
            ps.setString(1, item.getItemId());
            ps.setString(2, item.getInvoiceId());
            ps.setInt(3, item.getPosition());
            ps.setString(4, item.getDescription());
            ps.setBigDecimal(5, item.getQuantity());
            ps.setBigDecimal(6, item.getUnitPrice());
            ps.setBigDecimal(7, item.getDiscount());
            ps.setBigDecimal(8, item.getTaxPercent());
            ps.setBigDecimal(9, item.getLineTotal());
        });
    }

    public List<BusinessInvoiceItem> findItemsByInvoice(String invoiceId) {
        return jdbcTemplate.query(
                """
                SELECT * FROM business_invoice_items
                WHERE invoice_id = ?
                ORDER BY position ASC
                """,
                itemMapper,
                invoiceId
        );
    }

    public int deleteItemsByInvoice(String invoiceId) {
        return jdbcTemplate.update(
                "DELETE FROM business_invoice_items WHERE invoice_id = ?",
                invoiceId
        );
    }

    // ==========================================
    // INVOICE PAYMENTS
    // ==========================================

    public BusinessInvoicePayment insertPayment(BusinessInvoicePayment payment) {
        String sql = """
                INSERT INTO business_invoice_payments (
                    payment_id, invoice_id, user_id, amount, currency,
                    payment_date, payment_method, reference, notes
                )
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;

        jdbcTemplate.update(
                sql,
                payment.getPaymentId(),
                payment.getInvoiceId(),
                payment.getUserId(),
                payment.getAmount(),
                payment.getCurrency(),
                Date.valueOf(payment.getPaymentDate()),
                payment.getPaymentMethod().name(),
                payment.getReference(),
                payment.getNotes()
        );

        return findPaymentByIdAndUser(
                payment.getPaymentId(),
                payment.getUserId()
        ).orElseThrow();
    }

    public Optional<BusinessInvoicePayment> findPaymentByIdAndUser(
            String paymentId,
            String userId) {

        return jdbcTemplate.query(
                """
                SELECT * FROM business_invoice_payments
                WHERE payment_id = ? AND user_id = ?
                """,
                paymentMapper,
                paymentId,
                userId
        ).stream().findFirst();
    }

    public List<BusinessInvoicePayment> findPaymentsByInvoice(
            String invoiceId,
            String userId) {

        return jdbcTemplate.query(
                """
                SELECT * FROM business_invoice_payments
                WHERE invoice_id = ? AND user_id = ?
                ORDER BY payment_date DESC, created_at DESC
                """,
                paymentMapper,
                invoiceId,
                userId
        );
    }

    public int deletePaymentByIdAndUser(String paymentId, String userId) {
        return jdbcTemplate.update(
                """
                DELETE FROM business_invoice_payments
                WHERE payment_id = ? AND user_id = ?
                """,
                paymentId,
                userId
        );
    }

    public BigDecimal sumPaidByInvoice(String invoiceId, String userId) {
        BigDecimal total = jdbcTemplate.queryForObject(
                """
                SELECT COALESCE(SUM(amount), 0)
                FROM business_invoice_payments
                WHERE invoice_id = ? AND user_id = ?
                """,
                BigDecimal.class,
                invoiceId,
                userId
        );
        return total == null ? BigDecimal.ZERO : total;
    }

    // Total received against every invoice, keyed by invoice id.
    public Map<String, BigDecimal> paidByInvoiceForUser(String userId) {

        Map<String, BigDecimal> paid = new LinkedHashMap<>();

        jdbcTemplate.query(
                """
                SELECT invoice_id, COALESCE(SUM(amount), 0) AS paid
                FROM business_invoice_payments
                WHERE user_id = ?
                GROUP BY invoice_id
                """,
                rs -> {
                    paid.put(
                            rs.getString("invoice_id"),
                            rs.getBigDecimal("paid")
                    );
                },
                userId
        );

        return paid;
    }
}
