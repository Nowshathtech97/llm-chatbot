
package com.nowshath.llm.chatbot.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import com.nowshath.llm.chatbot.dto.TransactionCategoryRequest;
import com.nowshath.llm.chatbot.dto.TransactionCategoryResponse;
import com.nowshath.llm.chatbot.entity.AccountType;
import com.nowshath.llm.chatbot.entity.FinancialProfile;
import com.nowshath.llm.chatbot.entity.TransactionCategory;
import com.nowshath.llm.chatbot.entity.TransactionType;
import com.nowshath.llm.chatbot.repository.FinancialProfileRepository;
import com.nowshath.llm.chatbot.repository.TransactionCategoryRepository;

@ExtendWith(MockitoExtension.class)
class TransactionCategoryServiceTest {

    @Mock
    private TransactionCategoryRepository transactionCategoryRepository;

    @Mock
    private FinancialProfileRepository financialProfileRepository;

    @InjectMocks
    private TransactionCategoryService transactionCategoryService;

    private TransactionCategory systemCategory(String name) {

        TransactionCategory category = new TransactionCategory();
        category.setCategoryId("sys-1");
        category.setUserId(null);
        category.setAccountType(AccountType.BUSINESS);
        category.setTransactionType(TransactionType.INCOME);
        category.setCategoryName(name);
        category.setCreatedAt(OffsetDateTime.now());
        return category;
    }

    private TransactionCategoryRequest categoryRequest(String name) {

        TransactionCategoryRequest request = new TransactionCategoryRequest();
        request.setAccountType(AccountType.PERSONAL);
        request.setTransactionType(TransactionType.EXPENSE);
        request.setCategoryName(name);
        return request;
    }

    @Test
    void listUsesProfileAccountTypeWhenNotProvided() {

        FinancialProfile profile = new FinancialProfile();
        profile.setAccountType(AccountType.BUSINESS);

        when(financialProfileRepository.findByUserId("user-1"))
                .thenReturn(Optional.of(profile));

        when(transactionCategoryRepository.findAvailable(
                "user-1", AccountType.BUSINESS, null))
                .thenReturn(List.of(systemCategory("Sales income")));

        List<TransactionCategoryResponse> result =
                transactionCategoryService.list("user-1", null, null);

        assertEquals(1, result.size());
        assertTrue(result.get(0).isSystem());
        assertEquals("Sales income", result.get(0).getCategoryName());
    }

    @Test
    void listUsesProvidedAccountTypeAndType() {

        when(transactionCategoryRepository.findAvailable(
                "user-1", AccountType.PERSONAL, TransactionType.EXPENSE))
                .thenReturn(List.of());

        List<TransactionCategoryResponse> result = transactionCategoryService.list(
                "user-1", AccountType.PERSONAL, TransactionType.EXPENSE);

        assertTrue(result.isEmpty());
        verify(financialProfileRepository, never()).findByUserId(anyString());
    }

    @Test
    void createInsertsCustomCategory() {

        when(transactionCategoryRepository.existsForUserOrSystem(
                "user-1", AccountType.PERSONAL, TransactionType.EXPENSE, "Coffee"))
                .thenReturn(false);

        when(transactionCategoryRepository.insert(any(TransactionCategory.class)))
                .thenAnswer(invocation -> {
                    TransactionCategory saved = invocation.getArgument(0);
                    saved.setCreatedAt(OffsetDateTime.now());
                    return saved;
                });

        TransactionCategoryResponse response =
                transactionCategoryService.create("user-1", categoryRequest("Coffee"));

        assertEquals("Coffee", response.getCategoryName());
        assertFalse(response.isSystem());
        assertEquals(AccountType.PERSONAL, response.getAccountType());
        verify(transactionCategoryRepository, times(1))
                .insert(any(TransactionCategory.class));
    }

    @Test
    void createTrimsCategoryName() {

        when(transactionCategoryRepository.existsForUserOrSystem(
                "user-1", AccountType.PERSONAL, TransactionType.EXPENSE, "Coffee"))
                .thenReturn(false);

        when(transactionCategoryRepository.insert(any(TransactionCategory.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        TransactionCategoryResponse response = transactionCategoryService.create(
                "user-1", categoryRequest("  Coffee  "));

        assertEquals("Coffee", response.getCategoryName());
    }

    @Test
    void createRejectsDuplicateCategory() {

        when(transactionCategoryRepository.existsForUserOrSystem(
                "user-1", AccountType.PERSONAL, TransactionType.EXPENSE, "Coffee"))
                .thenReturn(true);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> transactionCategoryService.create(
                        "user-1", categoryRequest("Coffee"))
        );

        assertEquals(HttpStatus.CONFLICT, exception.getStatusCode());
        verify(transactionCategoryRepository, never())
                .insert(any(TransactionCategory.class));
    }
}
