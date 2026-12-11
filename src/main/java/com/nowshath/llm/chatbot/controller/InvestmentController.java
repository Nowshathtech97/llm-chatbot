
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

import com.nowshath.llm.chatbot.dto.InvestmentOverviewResponse;
import com.nowshath.llm.chatbot.dto.InvestmentRequest;
import com.nowshath.llm.chatbot.dto.InvestmentResponse;
import com.nowshath.llm.chatbot.dto.InvestmentTransactionRequest;
import com.nowshath.llm.chatbot.dto.InvestmentTransactionResponse;
import com.nowshath.llm.chatbot.dto.InvestmentValuationRequest;
import com.nowshath.llm.chatbot.dto.InvestmentValuationResponse;
import com.nowshath.llm.chatbot.service.InvestmentService;

import jakarta.validation.Valid;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;

/**
 * Investment portfolio management for the authenticated user. The owning user
 * always comes from the JWT, never from the request body or path.
 */
@RestController
@RequestMapping("/api/investments")
@Tag(
    name = "Investments",
    description = "Investment holdings, transactions, manual valuations and "
            + "portfolio dashboard"
)
public class InvestmentController {

    private final InvestmentService investmentService;

    public InvestmentController(InvestmentService investmentService) {
        this.investmentService = investmentService;
    }

    @PostMapping
    @Operation(summary = "Register an investment holding")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "201", description = "Holding registered."),
        @ApiResponse(responseCode = "400", description = "Invalid holding data."),
        @ApiResponse(responseCode = "403", description = "Authentication required.")
    })
    public ResponseEntity<InvestmentResponse> create(
            @Valid @RequestBody InvestmentRequest request,
            Authentication authentication) {

        InvestmentResponse created = investmentService.createInvestment(
                authentication.getName(), request);

        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @GetMapping
    @Operation(summary = "List the user's investment holdings")
    public List<InvestmentResponse> list(Authentication authentication) {
        return investmentService.listInvestments(authentication.getName());
    }

    @GetMapping("/overview")
    @Operation(
        summary = "Portfolio dashboard",
        description = "Cost basis, current value, unrealised and realised P&L, "
                + "and the asset-class allocation for the user."
    )
    public InvestmentOverviewResponse overview(Authentication authentication) {
        return investmentService.overview(authentication.getName());
    }

    @GetMapping("/{investmentId}")
    @Operation(summary = "Get one investment holding")
    public InvestmentResponse get(
            @PathVariable String investmentId,
            Authentication authentication) {

        return investmentService.getInvestment(
                authentication.getName(), investmentId);
    }

    @PutMapping("/{investmentId}")
    @Operation(summary = "Update an investment holding")
    public InvestmentResponse update(
            @PathVariable String investmentId,
            @Valid @RequestBody InvestmentRequest request,
            Authentication authentication) {

        return investmentService.updateInvestment(
                authentication.getName(), investmentId, request);
    }

    @DeleteMapping("/{investmentId}")
    @Operation(summary = "Delete an investment holding and its history")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "204", description = "Holding deleted."),
        @ApiResponse(responseCode = "404", description = "Holding not found.")
    })
    public ResponseEntity<Void> delete(
            @PathVariable String investmentId,
            Authentication authentication) {

        investmentService.deleteInvestment(
                authentication.getName(), investmentId);

        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{investmentId}/transactions")
    @Operation(summary = "List the transactions recorded against a holding")
    public List<InvestmentTransactionResponse> listTransactions(
            @PathVariable String investmentId,
            Authentication authentication) {

        return investmentService.listTransactions(
                authentication.getName(), investmentId);
    }

    @PostMapping("/{investmentId}/transactions")
    @Operation(
        summary = "Record a movement on a holding",
        description = "A BUY or SELL changes the units held and the cost basis; "
                + "a SELL realises profit or loss. Dividends, interest and fees "
                + "adjust realised P&L without touching the income/expense ledger."
    )
    @ApiResponses(value = {
        @ApiResponse(responseCode = "201", description = "Movement recorded."),
        @ApiResponse(responseCode = "400", description = "Invalid movement."),
        @ApiResponse(responseCode = "404", description = "Holding not found.")
    })
    public ResponseEntity<InvestmentTransactionResponse> addTransaction(
            @PathVariable String investmentId,
            @Valid @RequestBody InvestmentTransactionRequest request,
            Authentication authentication) {

        InvestmentTransactionResponse created =
                investmentService.addTransaction(
                        authentication.getName(), investmentId, request);

        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @DeleteMapping("/{investmentId}/transactions/{transactionId}")
    @Operation(summary = "Delete a movement and rebuild the holding's position")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "204", description = "Movement deleted."),
        @ApiResponse(responseCode = "404", description = "Movement not found.")
    })
    public ResponseEntity<Void> deleteTransaction(
            @PathVariable String investmentId,
            @PathVariable String transactionId,
            Authentication authentication) {

        investmentService.deleteTransaction(
                authentication.getName(), investmentId, transactionId);

        return ResponseEntity.noContent().build();
    }

    @GetMapping("/{investmentId}/valuations")
    @Operation(summary = "List the manual valuations of a holding")
    public List<InvestmentValuationResponse> listValuations(
            @PathVariable String investmentId,
            Authentication authentication) {

        return investmentService.listValuations(
                authentication.getName(), investmentId);
    }

    @PostMapping("/{investmentId}/valuations")
    @Operation(
        summary = "Record a manual valuation",
        description = "Provide a unit price, a total value, or both. No market "
                + "data is ever fetched; the latest valuation drives current "
                + "value and unrealised P&L."
    )
    @ApiResponses(value = {
        @ApiResponse(responseCode = "201", description = "Valuation recorded."),
        @ApiResponse(responseCode = "400", description = "Invalid valuation."),
        @ApiResponse(responseCode = "404", description = "Holding not found.")
    })
    public ResponseEntity<InvestmentValuationResponse> addValuation(
            @PathVariable String investmentId,
            @Valid @RequestBody InvestmentValuationRequest request,
            Authentication authentication) {

        InvestmentValuationResponse created =
                investmentService.addValuation(
                        authentication.getName(), investmentId, request);

        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @DeleteMapping("/{investmentId}/valuations/{valuationId}")
    @Operation(summary = "Delete a manual valuation")
    @ApiResponses(value = {
        @ApiResponse(responseCode = "204", description = "Valuation deleted."),
        @ApiResponse(responseCode = "404", description = "Valuation not found.")
    })
    public ResponseEntity<Void> deleteValuation(
            @PathVariable String investmentId,
            @PathVariable String valuationId,
            Authentication authentication) {

        investmentService.deleteValuation(
                authentication.getName(), investmentId, valuationId);

        return ResponseEntity.noContent().build();
    }
}
