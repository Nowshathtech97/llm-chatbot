
package com.nowshath.llm.chatbot.controller;

import java.util.List;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.nowshath.llm.chatbot.dto.TransactionCategoryRequest;
import com.nowshath.llm.chatbot.dto.TransactionCategoryResponse;
import com.nowshath.llm.chatbot.entity.AccountType;
import com.nowshath.llm.chatbot.entity.TransactionType;
import com.nowshath.llm.chatbot.service.TransactionCategoryService;

import jakarta.validation.Valid;

import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;

@RestController
@RequestMapping("/api/transaction-categories")
@Tag(
    name = "Transaction Categories",
    description = "Income and expense categories for the authenticated user"
)
public class TransactionCategoryController {

    private final TransactionCategoryService transactionCategoryService;

    public TransactionCategoryController(
            TransactionCategoryService transactionCategoryService) {
        this.transactionCategoryService = transactionCategoryService;
    }

    @GetMapping
    @Operation(
        summary = "List categories",
        description = "Returns the shared system categories plus the "
                + "authenticated user's custom categories for the account type."
    )
    @ApiResponses(value = {
        @ApiResponse(responseCode = "200", description = "Categories retrieved."),
        @ApiResponse(responseCode = "403", description = "Authentication required.")
    })
    public List<TransactionCategoryResponse> list(

            @Parameter(description = "PERSONAL or BUSINESS (defaults to the profile)")
            @RequestParam(required = false) AccountType accountType,

            @Parameter(description = "INCOME or EXPENSE (optional)")
            @RequestParam(required = false) TransactionType transactionType,

            Authentication authentication) {

        String userId = authentication.getName();

        return transactionCategoryService.list(
                userId,
                accountType,
                transactionType
        );
    }

    @PostMapping
    @Operation(
        summary = "Add a custom category",
        description = "Creates a custom category owned by the authenticated user."
    )
    @ApiResponses(value = {
        @ApiResponse(responseCode = "201", description = "Category created."),
        @ApiResponse(responseCode = "400", description = "Invalid category data."),
        @ApiResponse(responseCode = "403", description = "Authentication required."),
        @ApiResponse(responseCode = "409", description = "Category already exists.")
    })
    public ResponseEntity<TransactionCategoryResponse> create(
            @Valid @RequestBody TransactionCategoryRequest request,
            Authentication authentication) {

        String userId = authentication.getName();

        TransactionCategoryResponse created =
                transactionCategoryService.create(userId, request);

        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }
}
