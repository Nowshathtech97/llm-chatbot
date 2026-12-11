
package com.nowshath.llm.chatbot.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import com.nowshath.llm.chatbot.dto.LoanInstallmentResponse;
import com.nowshath.llm.chatbot.dto.LoanOverviewResponse;
import com.nowshath.llm.chatbot.dto.LoanPaymentRequest;
import com.nowshath.llm.chatbot.dto.LoanPaymentResponse;
import com.nowshath.llm.chatbot.dto.LoanRequest;
import com.nowshath.llm.chatbot.dto.LoanResponse;
import com.nowshath.llm.chatbot.service.LoanService;

import jakarta.validation.Valid;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;

/**
 * Loans and EMI management for the authenticated user. The owning user always
 * comes from the JWT, never from the request body or path.
 */
@RestController
@RequestMapping("/api/loans")
@Tag(
    name = "Loans",
    description = "Loan registration, amortization schedule and EMI payments"
)
public class LoanController {

    private final LoanService loanService;

    public LoanController(LoanService loanService) {
        this.loanService = loanService;
    }

    @PostMapping
    @Operation(
        summary = "Register a loan",
        description = "Creates the loan and generates its amortization schedule. "
                + "The EMI is computed from the principal, rate and tenure when "
                + "not supplied."
    )
    @ApiResponses(value = {
        @ApiResponse(responseCode = "201", description = "Loan registered."),
        @ApiResponse(responseCode = "400", description = "Invalid loan data."),
        @ApiResponse(responseCode = "403", description = "Authentication required.")
    })
    public ResponseEntity<LoanResponse> create(
            @Valid @RequestBody LoanRequest request,
            Authentication authentication) {

        LoanResponse created = loanService.createLoan(
                authentication.getName(), request);

        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @GetMapping
    @Operation(summary = "List the user's loans with repayment progress")
    public List<LoanResponse> list(Authentication authentication) {
        return loanService.listLoans(authentication.getName());
    }

    @GetMapping("/overview")
    @Operation(
        summary = "Loan dashboard",
        description = "Total borrowed, outstanding principal, repaid principal and "
                + "interest, monthly EMI and the upcoming / overdue installments."
    )
    public LoanOverviewResponse overview(Authentication authentication) {
        return loanService.overview(authentication.getName());
    }

    @GetMapping("/{loanId}")
    @Operation(summary = "Get one loan")
    public LoanResponse get(
            @Parameter(description = "Unique id of the loan")
            @PathVariable String loanId,
            Authentication authentication) {

        return loanService.getLoan(authentication.getName(), loanId);
    }

    @PutMapping("/{loanId}")
    @Operation(
        summary = "Update a loan",
        description = "Descriptive fields can always be edited. Financial terms "
                + "can only change while no payments have been recorded; the "
                + "schedule is then regenerated."
    )
    public LoanResponse update(
            @PathVariable String loanId,
            @Valid @RequestBody LoanRequest request,
            Authentication authentication) {

        return loanService.updateLoan(
                authentication.getName(), loanId, request);
    }

    @DeleteMapping("/{loanId}")
    @Operation(summary = "Delete a loan")
    public ResponseEntity<Void> delete(
            @PathVariable String loanId,
            Authentication authentication) {

        loanService.deleteLoan(authentication.getName(), loanId);

        return ResponseEntity.noContent().build();
    }

    // ------------------------------------------------------------------
    // Schedule
    // ------------------------------------------------------------------

    @GetMapping("/{loanId}/schedule")
    @Operation(
        summary = "Amortization schedule",
        description = "Every installment with its opening principal, principal and "
                + "interest split, total, closing principal and payment status."
    )
    public List<LoanInstallmentResponse> schedule(
            @PathVariable String loanId,
            Authentication authentication) {

        return loanService.schedule(authentication.getName(), loanId);
    }

    // ------------------------------------------------------------------
    // Payments
    // ------------------------------------------------------------------

    @GetMapping("/{loanId}/payments")
    @Operation(summary = "List a loan's payments")
    public List<LoanPaymentResponse> listPayments(
            @PathVariable String loanId,
            Authentication authentication) {

        return loanService.listPayments(authentication.getName(), loanId);
    }

    @PostMapping("/{loanId}/payments")
    @Operation(
        summary = "Record a loan payment",
        description = "An EMI payment's principal reduces the liability while only "
                + "its interest is an expense. Prepayments apply to principal."
    )
    public ResponseEntity<LoanPaymentResponse> addPayment(
            @PathVariable String loanId,
            @Valid @RequestBody LoanPaymentRequest request,
            Authentication authentication) {

        LoanPaymentResponse created = loanService.addPayment(
                authentication.getName(), loanId, request);

        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @DeleteMapping("/{loanId}/payments/{paymentId}")
    @Operation(summary = "Delete a loan payment")
    public ResponseEntity<Void> deletePayment(
            @PathVariable String loanId,
            @PathVariable String paymentId,
            Authentication authentication) {

        loanService.deletePayment(
                authentication.getName(), loanId, paymentId);

        return ResponseEntity.noContent().build();
    }
}
