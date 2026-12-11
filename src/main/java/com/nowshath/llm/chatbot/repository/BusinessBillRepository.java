
package com.nowshath.llm.chatbot.repository;

import java.math.BigDecimal;
import java.sql.Date;
import java.time.LocalDate;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;
import org.springframework.stereotype.Repository;

import com.nowshath.llm.chatbot.entity.BillStatus;
import com.nowshath.llm.chatbot.entity.BusinessBill;
import com.nowshath.llm.chatbot.entity.BusinessBillPayment;
import com.nowshath.llm.chatbot.entity.BusinessSupplier;
import com.nowshath.llm.chatbot.entity.PaymentMethod;

/**
 * Data access for the payables module. Every statement is scoped to the owning
 * user and uses bound parameters, so a user can never read or change another
 * user's records and SQL injection is not possible.
 */
@Repository
public class BusinessBillRepository {

    private final JdbcTemplate jdbcTemplate;

    public BusinessBillRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    private final RowMapper<BusinessSupplier> supplierMapper = (rs, rowNum) -> {
        BusinessSupplier supplier = new BusinessSupplier();
        supplier.setSupplierId(rs.getString("supplier_id"));
        supplier.setUserId(rs.getString("user_id"));
        supplier.setName(rs.getString("name"));
        supplier.setCompanyName(rs.getString("company_name"));
        supplier.setEmail(rs.getString("email"));
        supplier.setPhone(rs.getString("phone"));
        supplier.setBillingAddress(rs.getString("billing_address"));
        supplier.setTaxIdentifier(rs.getString("tax_identifier"));
        supplier.setNotes(rs.getString("notes"));
        supplier.setCreatedAt(rs.getObject("created_at", OffsetDateTime.class));
        supplier.setUpdatedAt(rs.getObject("updated_at", OffsetDateTime.class));
        return supplier;
    };

    private final RowMapper<BusinessBill> billMapper = (rs, rowNum) -> {
        BusinessBill bill = new BusinessBill();
        bill.setBillId(rs.getString("bill_id"));
        bill.setUserId(rs.getString("user_id"));
        bill.setSupplierId(rs.getString("supplier_id"));
        bill.setBillNumber(rs.getString("bill_number"));
        bill.setBillDate(rs.getObject("bill_date", LocalDate.class));
        bill.setDueDate(rs.getObject("due_date", LocalDate.class));
        bill.setAmount(rs.getBigDecimal("amount"));
        bill.setAmountPaid(rs.getBigDecimal("amount_paid"));
        bill.setCurrency(rs.getString("currency"));
        bill.setCategory(rs.getString("category"));
        bill.setStatus(BillStatus.valueOf(rs.getString("status")));
        bill.setNotes(rs.getString("notes"));
        bill.setCreatedAt(rs.getObject("created_at", OffsetDateTime.class));
        bill.setUpdatedAt(rs.getObject("updated_at", OffsetDateTime.class));
        return bill;
    };

    private final RowMapper<BusinessBillPayment> paymentMapper = (rs, rowNum) -> {
        BusinessBillPayment payment = new BusinessBillPayment();
        payment.setPaymentId(rs.getString("payment_id"));
        payment.setBillId(rs.getString("bill_id"));
        payment.setUserId(rs.getString("user_id"));
        payment.setAmount(rs.getBigDecimal("amount"));
        payment.setCurrency(rs.getString("currency"));
        payment.setPaymentDate(rs.getObject("payment_date", LocalDate.class));
        payment.setPaymentMethod(
                PaymentMethod.valueOf(rs.getString("payment_method")));
        payment.setReference(rs.getString("reference"));
        payment.setNotes(rs.getString("notes"));
        payment.setLedgerTransactionId(rs.getString("ledger_transaction_id"));
        payment.setCreatedAt(rs.getObject("created_at", OffsetDateTime.class));
        return payment;
    };

    // ==========================================
    // SUPPLIERS
    // ==========================================

    public BusinessSupplier insertSupplier(BusinessSupplier supplier) {
        String sql = """
                INSERT INTO business_suppliers (
                    supplier_id, user_id, name, company_name, email, phone,
                    billing_address, tax_identifier, notes
                )
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;

        jdbcTemplate.update(
                sql,
                supplier.getSupplierId(),
                supplier.getUserId(),
                supplier.getName(),
                supplier.getCompanyName(),
                supplier.getEmail(),
                supplier.getPhone(),
                supplier.getBillingAddress(),
                supplier.getTaxIdentifier(),
                supplier.getNotes()
        );

        return findSupplierByIdAndUser(
                supplier.getSupplierId(),
                supplier.getUserId()
        ).orElseThrow();
    }

    public int updateSupplier(BusinessSupplier supplier) {
        String sql = """
                UPDATE business_suppliers
                SET name = ?,
                    company_name = ?,
                    email = ?,
                    phone = ?,
                    billing_address = ?,
                    tax_identifier = ?,
                    notes = ?,
                    updated_at = CURRENT_TIMESTAMP
                WHERE supplier_id = ?
                AND user_id = ?
                """;

        return jdbcTemplate.update(
                sql,
                supplier.getName(),
                supplier.getCompanyName(),
                supplier.getEmail(),
                supplier.getPhone(),
                supplier.getBillingAddress(),
                supplier.getTaxIdentifier(),
                supplier.getNotes(),
                supplier.getSupplierId(),
                supplier.getUserId()
        );
    }

    public Optional<BusinessSupplier> findSupplierByIdAndUser(
            String supplierId,
            String userId) {

        return jdbcTemplate.query(
                """
                SELECT * FROM business_suppliers
                WHERE supplier_id = ? AND user_id = ?
                """,
                supplierMapper,
                supplierId,
                userId
        ).stream().findFirst();
    }

    public List<BusinessSupplier> findSuppliersByUser(String userId) {
        return jdbcTemplate.query(
                """
                SELECT * FROM business_suppliers
                WHERE user_id = ?
                ORDER BY LOWER(name) ASC, created_at ASC
                """,
                supplierMapper,
                userId
        );
    }

    public int deleteSupplierByIdAndUser(String supplierId, String userId) {
        return jdbcTemplate.update(
                """
                DELETE FROM business_suppliers
                WHERE supplier_id = ? AND user_id = ?
                """,
                supplierId,
                userId
        );
    }

    // ==========================================
    // BILLS
    // ==========================================

    public BusinessBill insertBill(BusinessBill bill) {
        String sql = """
                INSERT INTO business_bills (
                    bill_id, user_id, supplier_id, bill_number, bill_date,
                    due_date, amount, amount_paid, currency, category, status,
                    notes
                )
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;

        jdbcTemplate.update(
                sql,
                bill.getBillId(),
                bill.getUserId(),
                bill.getSupplierId(),
                bill.getBillNumber(),
                Date.valueOf(bill.getBillDate()),
                Date.valueOf(bill.getDueDate()),
                bill.getAmount(),
                bill.getAmountPaid(),
                bill.getCurrency(),
                bill.getCategory(),
                bill.getStatus().name(),
                bill.getNotes()
        );

        return findBillByIdAndUser(
                bill.getBillId(),
                bill.getUserId()
        ).orElseThrow();
    }

    public int updateBill(BusinessBill bill) {
        String sql = """
                UPDATE business_bills
                SET supplier_id = ?,
                    bill_number = ?,
                    bill_date = ?,
                    due_date = ?,
                    amount = ?,
                    amount_paid = ?,
                    currency = ?,
                    category = ?,
                    status = ?,
                    notes = ?,
                    updated_at = CURRENT_TIMESTAMP
                WHERE bill_id = ?
                AND user_id = ?
                """;

        return jdbcTemplate.update(
                sql,
                bill.getSupplierId(),
                bill.getBillNumber(),
                Date.valueOf(bill.getBillDate()),
                Date.valueOf(bill.getDueDate()),
                bill.getAmount(),
                bill.getAmountPaid(),
                bill.getCurrency(),
                bill.getCategory(),
                bill.getStatus().name(),
                bill.getNotes(),
                bill.getBillId(),
                bill.getUserId()
        );
    }

    public Optional<BusinessBill> findBillByIdAndUser(
            String billId,
            String userId) {

        return jdbcTemplate.query(
                """
                SELECT * FROM business_bills
                WHERE bill_id = ? AND user_id = ?
                """,
                billMapper,
                billId,
                userId
        ).stream().findFirst();
    }

    public List<BusinessBill> findBillsByUser(String userId) {
        return jdbcTemplate.query(
                """
                SELECT * FROM business_bills
                WHERE user_id = ?
                ORDER BY bill_date DESC, created_at DESC
                """,
                billMapper,
                userId
        );
    }

    public int deleteBillByIdAndUser(String billId, String userId) {
        return jdbcTemplate.update(
                "DELETE FROM business_bills WHERE bill_id = ? AND user_id = ?",
                billId,
                userId
        );
    }

    // ==========================================
    // BILL PAYMENTS
    // ==========================================

    public BusinessBillPayment insertPayment(BusinessBillPayment payment) {
        String sql = """
                INSERT INTO business_bill_payments (
                    payment_id, bill_id, user_id, amount, currency, payment_date,
                    payment_method, reference, notes, ledger_transaction_id
                )
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;

        jdbcTemplate.update(
                sql,
                payment.getPaymentId(),
                payment.getBillId(),
                payment.getUserId(),
                payment.getAmount(),
                payment.getCurrency(),
                Date.valueOf(payment.getPaymentDate()),
                payment.getPaymentMethod().name(),
                payment.getReference(),
                payment.getNotes(),
                payment.getLedgerTransactionId()
        );

        return findPaymentByIdAndUser(
                payment.getPaymentId(),
                payment.getUserId()
        ).orElseThrow();
    }

    public Optional<BusinessBillPayment> findPaymentByIdAndUser(
            String paymentId,
            String userId) {

        return jdbcTemplate.query(
                """
                SELECT * FROM business_bill_payments
                WHERE payment_id = ? AND user_id = ?
                """,
                paymentMapper,
                paymentId,
                userId
        ).stream().findFirst();
    }

    public List<BusinessBillPayment> findPaymentsByBill(
            String billId,
            String userId) {

        return jdbcTemplate.query(
                """
                SELECT * FROM business_bill_payments
                WHERE bill_id = ? AND user_id = ?
                ORDER BY payment_date DESC, created_at DESC
                """,
                paymentMapper,
                billId,
                userId
        );
    }

    public int deletePaymentByIdAndUser(String paymentId, String userId) {
        return jdbcTemplate.update(
                """
                DELETE FROM business_bill_payments
                WHERE payment_id = ? AND user_id = ?
                """,
                paymentId,
                userId
        );
    }

    public BigDecimal sumPaidByBill(String billId, String userId) {
        BigDecimal total = jdbcTemplate.queryForObject(
                """
                SELECT COALESCE(SUM(amount), 0)
                FROM business_bill_payments
                WHERE bill_id = ? AND user_id = ?
                """,
                BigDecimal.class,
                billId,
                userId
        );
        return total == null ? BigDecimal.ZERO : total;
    }
}
