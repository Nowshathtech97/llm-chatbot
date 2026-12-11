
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

import com.nowshath.llm.chatbot.dto.CreditCardOverviewResponse;
import com.nowshath.llm.chatbot.dto.CreditCardPaymentRequest;
import com.nowshath.llm.chatbot.dto.CreditCardPaymentResponse;
import com.nowshath.llm.chatbot.dto.CreditCardRequest;
import com.nowshath.llm.chatbot.dto.CreditCardResponse;
import com.nowshath.llm.chatbot.dto.CreditCardStatementRequest;
import com.nowshath.llm.chatbot.dto.CreditCardStatementResponse;
import com.nowshath.llm.chatbot.dto.CreditCardTransactionRequest;
import com.nowshath.llm.chatbot.dto.CreditCardTransactionResponse;
import com.nowshath.llm.chatbot.service.CreditCardService;

import jakarta.validation.Valid;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;

/**
 * Credit card management for the authenticated user. The owning user always
 * comes from the JWT, never from the request body or path.
 */
@RestController
@RequestMapping("/api/credit-cards")
@Tag(
    name = "Credit Cards",
    description = "Credit card registration, activity, statements and payments"
)
public class CreditCardController {

    private final CreditCardService creditCardService;

    public CreditCardController(CreditCardService creditCardService) {
        this.creditCardService = creditCardService;
    }

    @PostMapping
    @Operation(summary = "Register a credit card")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "201", description = "Card registered."),
        @ApiResponse(responseCode = "400", description = "Invalid card data."),
        @ApiResponse(responseCode = "403", description = "Authentication required.")
    })
    public ResponseEntity<CreditCardResponse> create(
            @Valid @RequestBody CreditCardRequest request,
            Authentication authentication) {

        CreditCardResponse created = creditCardService.createCard(
                authentication.getName(), request);

        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @GetMapping
    @Operation(summary = "List the user's credit cards with derived balances")
    public List<CreditCardResponse> list(Authentication authentication) {
        return creditCardService.listCards(authentication.getName());
    }

    @GetMapping("/overview")
    @Operation(
        summary = "Credit card dashboard",
        description = "Total limit, outstanding, available credit, utilisation, "
                + "minimum due, upcoming and overdue bills for the user."
    )
    public CreditCardOverviewResponse overview(Authentication authentication) {
        return creditCardService.overview(authentication.getName());
    }

    @GetMapping("/{cardId}")
    @Operation(summary = "Get one credit card")
    public CreditCardResponse get(
            @Parameter(description = "Unique id of the card")
            @PathVariable String cardId,
            Authentication authentication) {

        return creditCardService.getCard(authentication.getName(), cardId);
    }

    @PutMapping("/{cardId}")
    @Operation(summary = "Update a credit card")
    public CreditCardResponse update(
            @PathVariable String cardId,
            @Valid @RequestBody CreditCardRequest request,
            Authentication authentication) {

        return creditCardService.updateCard(
                authentication.getName(), cardId, request);
    }

    @DeleteMapping("/{cardId}")
    @Operation(summary = "Delete a credit card")
    public ResponseEntity<Void> delete(
            @PathVariable String cardId,
            Authentication authentication) {

        creditCardService.deleteCard(authentication.getName(), cardId);

        return ResponseEntity.noContent().build();
    }

    // ------------------------------------------------------------------
    // Activity
    // ------------------------------------------------------------------

    @GetMapping("/{cardId}/transactions")
    @Operation(summary = "List a card's activity")
    public List<CreditCardTransactionResponse> listTransactions(
            @PathVariable String cardId,
            Authentication authentication) {

        return creditCardService.listTransactions(
                authentication.getName(), cardId);
    }

    @PostMapping("/{cardId}/transactions")
    @Operation(
        summary = "Record card activity",
        description = "Purchases, fees and interest are expenses; refunds net "
                + "against them. Bill payments use the payment endpoint."
    )
    public ResponseEntity<CreditCardTransactionResponse> addTransaction(
            @PathVariable String cardId,
            @Valid @RequestBody CreditCardTransactionRequest request,
            Authentication authentication) {

        CreditCardTransactionResponse created = creditCardService.addTransaction(
                authentication.getName(), cardId, request);

        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @DeleteMapping("/{cardId}/transactions/{ccTransactionId}")
    @Operation(summary = "Delete a card activity row")
    public ResponseEntity<Void> deleteTransaction(
            @PathVariable String cardId,
            @PathVariable String ccTransactionId,
            Authentication authentication) {

        creditCardService.deleteTransaction(
                authentication.getName(), cardId, ccTransactionId);

        return ResponseEntity.noContent().build();
    }

    // ------------------------------------------------------------------
    // Statements
    // ------------------------------------------------------------------

    @GetMapping("/{cardId}/statements")
    @Operation(summary = "List a card's statements")
    public List<CreditCardStatementResponse> listStatements(
            @PathVariable String cardId,
            Authentication authentication) {

        return creditCardService.listStatements(authentication.getName(), cardId);
    }

    @PostMapping("/{cardId}/statements")
    @Operation(
        summary = "Generate a statement",
        description = "Aggregates the card's activity for the period; figures "
                + "are computed by the server, never supplied by the client."
    )
    public ResponseEntity<CreditCardStatementResponse> generateStatement(
            @PathVariable String cardId,
            @Valid @RequestBody CreditCardStatementRequest request,
            Authentication authentication) {

        CreditCardStatementResponse created = creditCardService.generateStatement(
                authentication.getName(), cardId, request);

        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @DeleteMapping("/{cardId}/statements/{statementId}")
    @Operation(summary = "Delete a statement")
    public ResponseEntity<Void> deleteStatement(
            @PathVariable String cardId,
            @PathVariable String statementId,
            Authentication authentication) {

        creditCardService.deleteStatement(
                authentication.getName(), cardId, statementId);

        return ResponseEntity.noContent().build();
    }

    // ------------------------------------------------------------------
    // Payments
    // ------------------------------------------------------------------

    @GetMapping("/{cardId}/payments")
    @Operation(summary = "List a card's payments")
    public List<CreditCardPaymentResponse> listPayments(
            @PathVariable String cardId,
            Authentication authentication) {

        return creditCardService.listPayments(authentication.getName(), cardId);
    }

    @PostMapping("/{cardId}/payments")
    @Operation(
        summary = "Pay a card bill",
        description = "A bill payment settles the card liability; it never "
                + "creates a new expense."
    )
    public ResponseEntity<CreditCardPaymentResponse> addPayment(
            @PathVariable String cardId,
            @Valid @RequestBody CreditCardPaymentRequest request,
            Authentication authentication) {

        CreditCardPaymentResponse created = creditCardService.addPayment(
                authentication.getName(), cardId, request);

        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @DeleteMapping("/{cardId}/payments/{paymentId}")
    @Operation(summary = "Delete a card payment")
    public ResponseEntity<Void> deletePayment(
            @PathVariable String cardId,
            @PathVariable String paymentId,
            Authentication authentication) {

        creditCardService.deletePayment(
                authentication.getName(), cardId, paymentId);

        return ResponseEntity.noContent().build();
    }
}
