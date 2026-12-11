
package com.nowshath.llm.chatbot.service;

import java.util.List;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import com.nowshath.llm.chatbot.dto.TransactionCategoryRequest;
import com.nowshath.llm.chatbot.dto.TransactionCategoryResponse;
import com.nowshath.llm.chatbot.entity.AccountType;
import com.nowshath.llm.chatbot.entity.FinancialProfile;
import com.nowshath.llm.chatbot.entity.TransactionCategory;
import com.nowshath.llm.chatbot.entity.TransactionType;
import com.nowshath.llm.chatbot.repository.FinancialProfileRepository;
import com.nowshath.llm.chatbot.repository.TransactionCategoryRepository;

/**
 * Category catalogue management. Users always see the shared system categories
 * plus their own custom ones; custom categories are always owned by the
 * authenticated user.
 */
@Service
public class TransactionCategoryService {

    private final TransactionCategoryRepository transactionCategoryRepository;
    private final FinancialProfileRepository financialProfileRepository;

    public TransactionCategoryService(
            TransactionCategoryRepository transactionCategoryRepository,
            FinancialProfileRepository financialProfileRepository) {

        this.transactionCategoryRepository = transactionCategoryRepository;
        this.financialProfileRepository = financialProfileRepository;
    }

    // System + custom categories for the account type (defaulting to the user's
    // profile account type), optionally narrowed to one transaction type.
    public List<TransactionCategoryResponse> list(
            String userId,
            AccountType accountType,
            TransactionType transactionType) {

        AccountType scope = accountType != null
                ? accountType
                : resolveAccountType(userId);

        return transactionCategoryRepository
                .findAvailable(userId, scope, transactionType)
                .stream()
                .map(TransactionCategoryResponse::from)
                .toList();
    }

    // Add a custom category for the authenticated user.
    @Transactional
    public TransactionCategoryResponse create(
            String userId,
            TransactionCategoryRequest request) {

        String name = request.getCategoryName().trim();

        boolean exists = transactionCategoryRepository.existsForUserOrSystem(
                userId,
                request.getAccountType(),
                request.getTransactionType(),
                name
        );

        if (exists) {
            throw new ResponseStatusException(
                    HttpStatus.CONFLICT,
                    "Category already exists for this account type"
            );
        }

        TransactionCategory category = new TransactionCategory();
        category.setCategoryId(UUID.randomUUID().toString());
        category.setUserId(userId);
        category.setAccountType(request.getAccountType());
        category.setCategoryName(name);
        category.setTransactionType(request.getTransactionType());

        return TransactionCategoryResponse.from(
                transactionCategoryRepository.insert(category)
        );
    }

    // Default to the user's profile account type, falling back to PERSONAL.
    private AccountType resolveAccountType(String userId) {

        return financialProfileRepository.findByUserId(userId)
                .map(FinancialProfile::getAccountType)
                .orElse(AccountType.PERSONAL);
    }
}
