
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

import com.nowshath.llm.chatbot.entity.InstallmentStatus;
import com.nowshath.llm.chatbot.entity.InterestType;
import com.nowshath.llm.chatbot.entity.Loan;
import com.nowshath.llm.chatbot.entity.LoanInstallment;
import com.nowshath.llm.chatbot.entity.LoanPayment;
import com.nowshath.llm.chatbot.entity.LoanPaymentType;
import com.nowshath.llm.chatbot.entity.LoanStatus;
import com.nowshath.llm.chatbot.entity.LoanType;
import com.nowshath.llm.chatbot.entity.PaymentMethod;

/**
 * Data access for the loans module. Every statement is scoped to the owning user
 * and uses bound parameters, so a user can never read or change another user's
 * loans and SQL injection is not possible.
 *
 * <p>Outstanding principal is the remaining liability and is only ever reduced
 * by the principal component of payments (never treated as income).
 */
@Repository
public class LoanRepository {

    private final JdbcTemplate jdbcTemplate;

    public LoanRepository(JdbcTemplate jdbcTemplate) {
        this.jdbcTemplate = jdbcTemplate;
    }

    /** Principal / interest paid and payment count for one loan. */
    public record PaymentTotals(
            BigDecimal principal,
            BigDecimal interest,
            int payments) {
    }

    private final RowMapper<Loan> loanMapper = (rs, rowNum) -> {
        Loan loan = new Loan();
        loan.setLoanId(rs.getString("loan_id"));
        loan.setUserId(rs.getString("user_id"));
        loan.setLoanName(rs.getString("loan_name"));
        loan.setLender(rs.getString("lender"));
        loan.setLoanType(LoanType.valueOf(rs.getString("loan_type")));
        loan.setPrincipalAmount(rs.getBigDecimal("principal_amount"));
        loan.setInterestRate(rs.getBigDecimal("interest_rate"));
        loan.setInterestType(InterestType.valueOf(rs.getString("interest_type")));
        loan.setStartDate(rs.getObject("start_date", LocalDate.class));
        loan.setTenureMonths(rs.getInt("tenure_months"));
        loan.setEmiAmount(rs.getBigDecimal("emi_amount"));
        loan.setEmiDueDay(rs.getInt("emi_due_day"));
        loan.setCurrency(rs.getString("currency"));
        loan.setStatus(LoanStatus.valueOf(rs.getString("status")));
        loan.setOutstandingPrincipal(rs.getBigDecimal("outstanding_principal"));
        loan.setTotalPrincipalPaid(rs.getBigDecimal("total_principal_paid"));
        loan.setTotalInterestPaid(rs.getBigDecimal("total_interest_paid"));
        loan.setNotes(rs.getString("notes"));
        loan.setCreatedAt(rs.getObject("created_at", OffsetDateTime.class));
        loan.setUpdatedAt(rs.getObject("updated_at", OffsetDateTime.class));
        return loan;
    };

    private final RowMapper<LoanInstallment> installmentMapper = (rs, rowNum) -> {
        LoanInstallment installment = new LoanInstallment();
        installment.setInstallmentId(rs.getString("installment_id"));
        installment.setLoanId(rs.getString("loan_id"));
        installment.setUserId(rs.getString("user_id"));
        installment.setInstallmentNumber(rs.getInt("installment_number"));
        installment.setDueDate(rs.getObject("due_date", LocalDate.class));
        installment.setOpeningPrincipal(rs.getBigDecimal("opening_principal"));
        installment.setPrincipalComponent(rs.getBigDecimal("principal_component"));
        installment.setInterestComponent(rs.getBigDecimal("interest_component"));
        installment.setTotalAmount(rs.getBigDecimal("total_amount"));
        installment.setClosingPrincipal(rs.getBigDecimal("closing_principal"));
        installment.setAmountPaid(rs.getBigDecimal("amount_paid"));
        installment.setStatus(InstallmentStatus.valueOf(rs.getString("status")));
        installment.setPaidDate(rs.getObject("paid_date", LocalDate.class));
        installment.setCreatedAt(rs.getObject("created_at", OffsetDateTime.class));
        installment.setUpdatedAt(rs.getObject("updated_at", OffsetDateTime.class));
        return installment;
    };

    private final RowMapper<LoanPayment> paymentMapper = (rs, rowNum) -> {
        LoanPayment payment = new LoanPayment();
        payment.setPaymentId(rs.getString("payment_id"));
        payment.setLoanId(rs.getString("loan_id"));
        payment.setInstallmentId(rs.getString("installment_id"));
        payment.setUserId(rs.getString("user_id"));
        payment.setPaymentType(
                LoanPaymentType.valueOf(rs.getString("payment_type")));
        payment.setAmount(rs.getBigDecimal("amount"));
        payment.setPrincipalComponent(rs.getBigDecimal("principal_component"));
        payment.setInterestComponent(rs.getBigDecimal("interest_component"));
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
    // LOANS
    // ==========================================

    public Loan insertLoan(Loan loan) {
        String sql = """
                INSERT INTO loans (
                    loan_id, user_id, loan_name, lender, loan_type,
                    principal_amount, interest_rate, interest_type, start_date,
                    tenure_months, emi_amount, emi_due_day, currency, status,
                    outstanding_principal, total_principal_paid,
                    total_interest_paid, notes
                )
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;

        jdbcTemplate.update(
                sql,
                loan.getLoanId(),
                loan.getUserId(),
                loan.getLoanName(),
                loan.getLender(),
                loan.getLoanType().name(),
                loan.getPrincipalAmount(),
                loan.getInterestRate(),
                loan.getInterestType().name(),
                Date.valueOf(loan.getStartDate()),
                loan.getTenureMonths(),
                loan.getEmiAmount(),
                loan.getEmiDueDay(),
                loan.getCurrency(),
                loan.getStatus().name(),
                loan.getOutstandingPrincipal(),
                loan.getTotalPrincipalPaid(),
                loan.getTotalInterestPaid(),
                loan.getNotes()
        );

        return findLoanByIdAndUser(loan.getLoanId(), loan.getUserId())
                .orElseThrow();
    }

    public int updateLoan(Loan loan) {
        String sql = """
                UPDATE loans
                SET loan_name = ?,
                    lender = ?,
                    loan_type = ?,
                    principal_amount = ?,
                    interest_rate = ?,
                    interest_type = ?,
                    start_date = ?,
                    tenure_months = ?,
                    emi_amount = ?,
                    emi_due_day = ?,
                    currency = ?,
                    status = ?,
                    outstanding_principal = ?,
                    total_principal_paid = ?,
                    total_interest_paid = ?,
                    notes = ?,
                    updated_at = CURRENT_TIMESTAMP
                WHERE loan_id = ?
                AND user_id = ?
                """;

        return jdbcTemplate.update(
                sql,
                loan.getLoanName(),
                loan.getLender(),
                loan.getLoanType().name(),
                loan.getPrincipalAmount(),
                loan.getInterestRate(),
                loan.getInterestType().name(),
                Date.valueOf(loan.getStartDate()),
                loan.getTenureMonths(),
                loan.getEmiAmount(),
                loan.getEmiDueDay(),
                loan.getCurrency(),
                loan.getStatus().name(),
                loan.getOutstandingPrincipal(),
                loan.getTotalPrincipalPaid(),
                loan.getTotalInterestPaid(),
                loan.getNotes(),
                loan.getLoanId(),
                loan.getUserId()
        );
    }

    public Optional<Loan> findLoanByIdAndUser(String loanId, String userId) {
        return jdbcTemplate.query(
                "SELECT * FROM loans WHERE loan_id = ? AND user_id = ?",
                loanMapper,
                loanId,
                userId
        ).stream().findFirst();
    }

    public List<Loan> findLoansByUser(String userId) {
        return jdbcTemplate.query(
                """
                SELECT * FROM loans
                WHERE user_id = ?
                ORDER BY status ASC, LOWER(loan_name) ASC, created_at ASC
                """,
                loanMapper,
                userId
        );
    }

    public int deleteLoanByIdAndUser(String loanId, String userId) {
        return jdbcTemplate.update(
                "DELETE FROM loans WHERE loan_id = ? AND user_id = ?",
                loanId,
                userId
        );
    }

    // ==========================================
    // INSTALLMENTS
    // ==========================================

    public void insertInstallments(List<LoanInstallment> installments) {

        String sql = """
                INSERT INTO loan_installments (
                    installment_id, loan_id, user_id, installment_number,
                    due_date, opening_principal, principal_component,
                    interest_component, total_amount, closing_principal,
                    amount_paid, status, paid_date
                )
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;

        jdbcTemplate.batchUpdate(sql, installments, installments.size(),
                (ps, installment) -> {
                    ps.setString(1, installment.getInstallmentId());
                    ps.setString(2, installment.getLoanId());
                    ps.setString(3, installment.getUserId());
                    ps.setInt(4, installment.getInstallmentNumber());
                    ps.setDate(5, Date.valueOf(installment.getDueDate()));
                    ps.setBigDecimal(6, installment.getOpeningPrincipal());
                    ps.setBigDecimal(7, installment.getPrincipalComponent());
                    ps.setBigDecimal(8, installment.getInterestComponent());
                    ps.setBigDecimal(9, installment.getTotalAmount());
                    ps.setBigDecimal(10, installment.getClosingPrincipal());
                    ps.setBigDecimal(11, installment.getAmountPaid());
                    ps.setString(12, installment.getStatus().name());
                    if (installment.getPaidDate() == null) {
                        ps.setNull(13, java.sql.Types.DATE);
                    } else {
                        ps.setDate(13, Date.valueOf(installment.getPaidDate()));
                    }
                });
    }

    public int updateInstallment(LoanInstallment installment) {
        String sql = """
                UPDATE loan_installments
                SET amount_paid = ?,
                    status = ?,
                    paid_date = ?,
                    updated_at = CURRENT_TIMESTAMP
                WHERE installment_id = ?
                AND user_id = ?
                """;

        return jdbcTemplate.update(
                sql,
                installment.getAmountPaid(),
                installment.getStatus().name(),
                installment.getPaidDate() == null
                        ? null
                        : Date.valueOf(installment.getPaidDate()),
                installment.getInstallmentId(),
                installment.getUserId()
        );
    }

    public Optional<LoanInstallment> findInstallmentByIdAndUser(
            String installmentId,
            String userId) {

        return jdbcTemplate.query(
                """
                SELECT * FROM loan_installments
                WHERE installment_id = ? AND user_id = ?
                """,
                installmentMapper,
                installmentId,
                userId
        ).stream().findFirst();
    }

    public List<LoanInstallment> findInstallmentsByLoan(
            String loanId,
            String userId) {

        return jdbcTemplate.query(
                """
                SELECT * FROM loan_installments
                WHERE loan_id = ? AND user_id = ?
                ORDER BY installment_number ASC
                """,
                installmentMapper,
                loanId,
                userId
        );
    }

    // Installments of every loan that still have something outstanding, oldest
    // due date first — used by the dashboard and the reminder generator.
    public List<LoanInstallment> findUnpaidInstallmentsByUser(String userId) {
        return jdbcTemplate.query(
                """
                SELECT i.* FROM loan_installments i
                JOIN loans l ON l.loan_id = i.loan_id
                WHERE i.user_id = ?
                AND l.status = 'ACTIVE'
                AND i.total_amount - i.amount_paid > 0
                ORDER BY i.due_date ASC
                """,
                installmentMapper,
                userId
        );
    }

    public int deleteUnpaidInstallments(String loanId, String userId) {
        return jdbcTemplate.update(
                """
                DELETE FROM loan_installments
                WHERE loan_id = ? AND user_id = ? AND amount_paid = 0
                """,
                loanId,
                userId
        );
    }

    public int deleteAllInstallmentsByLoan(String loanId, String userId) {
        return jdbcTemplate.update(
                """
                DELETE FROM loan_installments
                WHERE loan_id = ? AND user_id = ?
                """,
                loanId,
                userId
        );
    }

    public int countInstallmentsByLoan(String loanId, String userId) {
        Integer count = jdbcTemplate.queryForObject(
                """
                SELECT COUNT(*) FROM loan_installments
                WHERE loan_id = ? AND user_id = ?
                """,
                Integer.class,
                loanId,
                userId
        );
        return count == null ? 0 : count;
    }

    // ==========================================
    // PAYMENTS
    // ==========================================

    public LoanPayment insertPayment(LoanPayment payment) {
        String sql = """
                INSERT INTO loan_payments (
                    payment_id, loan_id, installment_id, user_id, payment_type,
                    amount, principal_component, interest_component, currency,
                    payment_date, payment_method, reference, notes,
                    ledger_transaction_id
                )
                VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)
                """;

        jdbcTemplate.update(
                sql,
                payment.getPaymentId(),
                payment.getLoanId(),
                payment.getInstallmentId(),
                payment.getUserId(),
                payment.getPaymentType().name(),
                payment.getAmount(),
                payment.getPrincipalComponent(),
                payment.getInterestComponent(),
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

    public Optional<LoanPayment> findPaymentByIdAndUser(
            String paymentId,
            String userId) {

        return jdbcTemplate.query(
                "SELECT * FROM loan_payments WHERE payment_id = ? AND user_id = ?",
                paymentMapper,
                paymentId,
                userId
        ).stream().findFirst();
    }

    public List<LoanPayment> findPaymentsByLoan(String loanId, String userId) {
        return jdbcTemplate.query(
                """
                SELECT * FROM loan_payments
                WHERE loan_id = ? AND user_id = ?
                ORDER BY payment_date DESC, created_at DESC
                """,
                paymentMapper,
                loanId,
                userId
        );
    }

    public int countPaymentsByLoan(String loanId, String userId) {
        Integer count = jdbcTemplate.queryForObject(
                "SELECT COUNT(*) FROM loan_payments WHERE loan_id = ? AND user_id = ?",
                Integer.class,
                loanId,
                userId
        );
        return count == null ? 0 : count;
    }

    public int deletePaymentByIdAndUser(String paymentId, String userId) {
        return jdbcTemplate.update(
                "DELETE FROM loan_payments WHERE payment_id = ? AND user_id = ?",
                paymentId,
                userId
        );
    }

    // Principal / interest totals and payment count for a loan, used to rebuild
    // the loan's liability from its payments.
    public PaymentTotals paymentTotalsByLoan(String loanId, String userId) {
        return jdbcTemplate.queryForObject(
                """
                SELECT COALESCE(SUM(principal_component), 0) AS principal,
                       COALESCE(SUM(interest_component), 0) AS interest,
                       COUNT(*) AS payments
                FROM loan_payments
                WHERE loan_id = ? AND user_id = ?
                """,
                (rs, rowNum) -> new PaymentTotals(
                        rs.getBigDecimal("principal"),
                        rs.getBigDecimal("interest"),
                        rs.getInt("payments")
                ),
                loanId,
                userId
        );
    }

    // Amount paid against each installment, keyed by installment id. Used to
    // rebuild installment settlement after a payment is deleted.
    public Map<String, BigDecimal> paidAmountByInstallment(
            String loanId,
            String userId) {

        Map<String, BigDecimal> paid = new LinkedHashMap<>();

        jdbcTemplate.query(
                """
                SELECT installment_id, COALESCE(SUM(amount), 0) AS paid
                FROM loan_payments
                WHERE loan_id = ? AND user_id = ?
                AND installment_id IS NOT NULL
                GROUP BY installment_id
                """,
                rs -> {
                    paid.put(
                            rs.getString("installment_id"),
                            rs.getBigDecimal("paid")
                    );
                },
                loanId,
                userId
        );

        return paid;
    }

    // Interest already paid against one installment, used to keep the EMI split
    // correct across partial payments.
    public BigDecimal sumInterestPaidForInstallment(
            String installmentId,
            String userId) {

        BigDecimal total = jdbcTemplate.queryForObject(
                """
                SELECT COALESCE(SUM(interest_component), 0)
                FROM loan_payments
                WHERE installment_id = ? AND user_id = ?
                """,
                BigDecimal.class,
                installmentId,
                userId
        );
        return total == null ? BigDecimal.ZERO : total;
    }

    public BigDecimal sumPrincipalPaidForInstallment(
            String installmentId,
            String userId) {

        BigDecimal total = jdbcTemplate.queryForObject(
                """
                SELECT COALESCE(SUM(principal_component), 0)
                FROM loan_payments
                WHERE installment_id = ? AND user_id = ?
                """,
                BigDecimal.class,
                installmentId,
                userId
        );
        return total == null ? BigDecimal.ZERO : total;
    }
}
