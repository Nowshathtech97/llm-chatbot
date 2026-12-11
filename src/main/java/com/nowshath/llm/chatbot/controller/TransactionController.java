
package com.nowshath.llm.chatbot.controller;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;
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
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.nowshath.llm.chatbot.dto.TransactionPageResponse;
import com.nowshath.llm.chatbot.dto.TransactionRequest;
import com.nowshath.llm.chatbot.dto.TransactionResponse;
import com.nowshath.llm.chatbot.entity.PaymentMethod;
import com.nowshath.llm.chatbot.entity.TransactionType;
import com.nowshath.llm.chatbot.repository.TransactionFilter;
import com.nowshath.llm.chatbot.service.TransactionService;

import jakarta.validation.Valid;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/api/transactions")
@Tag(
    name = "Transactions",
    description = "Income and expense management for the authenticated user"
)
public class TransactionController {

    private final TransactionService transactionService;

    public TransactionController(TransactionService transactionService) {
        this.transactionService = transactionService;
    }

    @PostMapping
    @Operation(
        summary = "Create a transaction",
        description = "Creates an income or expense record owned by the "
                + "authenticated user."
    )
    @ApiResponses(value = {
        @ApiResponse(responseCode = "201", description = "Transaction created."),
        @ApiResponse(responseCode = "400", description = "Invalid transaction data."),
        @ApiResponse(responseCode = "403", description = "Authentication required.")
    })
    public ResponseEntity<TransactionResponse> create(
            @Valid @RequestBody TransactionRequest request,
            Authentication authentication) {

        String userId = authentication.getName();

        TransactionResponse created =
                transactionService.create(userId, request);

        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    @GetMapping
    @Operation(
        summary = "List transactions",
        description = "Retrieves the authenticated user's transactions with "
                + "filters, pagination, sorting and per-currency totals."
    )
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Transactions retrieved."),
        @ApiResponse(responseCode = "400", description = "Invalid filter or paging parameters."),
        @ApiResponse(responseCode = "403", description = "Authentication required.")
    })
    public TransactionPageResponse list(

            @Parameter(description = "INCOME or EXPENSE")
            @RequestParam(required = false) TransactionType transactionType,

            @Parameter(description = "Filter by category id")
            @RequestParam(required = false) String categoryId,

            @Parameter(description = "Filter by category name")
            @RequestParam(required = false) String category,

            @Parameter(description = "Filter by ISO 4217 currency code")
            @RequestParam(required = false) String currency,

            @Parameter(description = "Filter by payment method")
            @RequestParam(required = false) PaymentMethod paymentMethod,

            @Parameter(description = "Search description text")
            @RequestParam(required = false) String search,

            @Parameter(description = "Inclusive start date (yyyy-MM-dd)")
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,

            @Parameter(description = "Inclusive end date (yyyy-MM-dd)")
            @RequestParam(required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,

            @Parameter(description = "Page number (starts from 0)")
            @RequestParam(defaultValue = "0") int page,

            @Parameter(description = "Page size (1-100)")
            @RequestParam(defaultValue = "20") int size,

            @Parameter(description = "Sort: date_desc, date_asc, amount_desc, amount_asc")
            @RequestParam(defaultValue = "date_desc") String sort,

            Authentication authentication) {

        String userId = authentication.getName();

        TransactionFilter filter = new TransactionFilter();
        filter.setTransactionType(transactionType);
        filter.setCategoryId(categoryId);
        filter.setCategory(category);
        filter.setCurrency(currency);
        filter.setPaymentMethod(paymentMethod);
        filter.setSearch(search);
        filter.setStartDate(startDate);
        filter.setEndDate(endDate);

        return transactionService.list(userId, filter, page, size, sort);
    }

    @GetMapping("/{transactionId}")
    @Operation(
        summary = "Get a transaction",
        description = "Returns the transaction only if it belongs to the "
                + "authenticated user."
    )
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Transaction retrieved."),
        @ApiResponse(responseCode = "403", description = "Authentication required."),
        @ApiResponse(responseCode = "404", description = "Transaction not found or not accessible.")
    })
    public TransactionResponse get(

            @Parameter(description = "Unique id of the transaction")
            @PathVariable String transactionId,

            Authentication authentication) {

        String userId = authentication.getName();

        return transactionService.get(userId, transactionId);
    }

    @PutMapping("/{transactionId}")
    @Operation(
        summary = "Update a transaction",
        description = "Updates the transaction only if it belongs to the "
                + "authenticated user."
    )
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Transaction updated."),
        @ApiResponse(responseCode = "400", description = "Invalid transaction data."),
        @ApiResponse(responseCode = "403", description = "Authentication required."),
        @ApiResponse(responseCode = "404", description = "Transaction not found or not accessible.")
    })
    public TransactionResponse update(

            @Parameter(description = "Unique id of the transaction")
            @PathVariable String transactionId,

            @Valid @RequestBody TransactionRequest request,

            Authentication authentication) {

        String userId = authentication.getName();

        return transactionService.update(userId, transactionId, request);
    }

    @DeleteMapping("/{transactionId}")
    @Operation(
        summary = "Delete a transaction",
        description = "Deletes the transaction only if it belongs to the "
                + "authenticated user."
    )
    @ApiResponses(value = {
        @ApiResponse(responseCode = "204", description = "Transaction deleted."),
        @ApiResponse(responseCode = "403", description = "Authentication required."),
        @ApiResponse(responseCode = "404", description = "Transaction not found or not accessible.")
    })
    public ResponseEntity<Void> delete(

            @Parameter(description = "Unique id of the transaction")
            @PathVariable String transactionId,

            Authentication authentication) {

        String userId = authentication.getName();

        transactionService.delete(userId, transactionId);

        return ResponseEntity.noContent().build();
    }
}
