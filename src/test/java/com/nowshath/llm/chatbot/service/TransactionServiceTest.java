
package com.nowshath.llm.chatbot.service;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDate;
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

import com.nowshath.llm.chatbot.dto.CurrencyTotal;
import com.nowshath.llm.chatbot.dto.TransactionPageResponse;
import com.nowshath.llm.chatbot.dto.TransactionRequest;
import com.nowshath.llm.chatbot.dto.TransactionResponse;
import com.nowshath.llm.chatbot.entity.AccountType;
import com.nowshath.llm.chatbot.entity.FinancialProfile;
import com.nowshath.llm.chatbot.entity.PaymentMethod;
import com.nowshath.llm.chatbot.entity.Transaction;
import com.nowshath.llm.chatbot.entity.TransactionCategory;
import com.nowshath.llm.chatbot.entity.TransactionType;
import com.nowshath.llm.chatbot.repository.FinancialProfileRepository;
import com.nowshath.llm.chatbot.repository.TransactionCategoryRepository;
import com.nowshath.llm.chatbot.repository.TransactionFilter;
import com.nowshath.llm.chatbot.repository.TransactionRepository;

@ExtendWith(MockitoExtension.class)
class TransactionServiceTest {

    @Mock
    private TransactionRepository transactionRepository;

    @Mock
    private TransactionCategoryRepository transactionCategoryRepository;

    @Mock
    private FinancialProfileRepository financialProfileRepository;

    @InjectMocks
    private TransactionService transactionService;

    private TransactionRequest request(
            TransactionType type,
            String amount,
            String currency,
            String categoryName) {

        TransactionRequest request = new TransactionRequest();
        request.setTransactionType(type);
        request.setAmount(new BigDecimal(amount));
        request.setCurrency(currency);
        request.setCategory(categoryName);
        request.setDescription("Test transaction");
        request.setPaymentMethod(PaymentMethod.UPI);
        request.setTransactionDate(LocalDate.of(2026, 1, 15));
        return request;
    }

    private Transaction stored(String id, String userId) {

        Transaction transaction = new Transaction();
        transaction.setTransactionId(id);
        transaction.setUserId(userId);
        transaction.setTransactionType(TransactionType.EXPENSE);
        transaction.setAmount(new BigDecimal("120.00"));
        transaction.setCurrency("INR");
        transaction.setCategory("Food");
        transaction.setDescription("Lunch");
        transaction.setPaymentMethod(PaymentMethod.UPI);
        transaction.setTransactionDate(LocalDate.of(2026, 1, 15));
        transaction.setCreatedAt(OffsetDateTime.now());
        transaction.setUpdatedAt(OffsetDateTime.now());
        return transaction;
    }

    @Test
    void createUsesProfileDefaultCurrencyWhenOmitted() {

        FinancialProfile profile = new FinancialProfile();
        profile.setDefaultCurrency("USD");

        when(financialProfileRepository.findByUserId("user-1"))
                .thenReturn(Optional.of(profile));

        when(transactionRepository.insert(any(Transaction.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        TransactionResponse response = transactionService.create(
                "user-1",
                request(TransactionType.INCOME, "5000", null, "Salary")
        );

        assertEquals("USD", response.getCurrency());
        assertEquals(TransactionType.INCOME, response.getTransactionType());
        assertEquals("Salary", response.getCategory());
        verify(transactionRepository, times(1)).insert(any(Transaction.class));
    }

    @Test
    void createRejectsUnsupportedCurrency() {

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> transactionService.create(
                        "user-1",
                        request(TransactionType.EXPENSE, "10", "ABC", "Food")
                )
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
    }

    @Test
    void createRejectsNonPositiveAmount() {

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> transactionService.create(
                        "user-1",
                        request(TransactionType.EXPENSE, "0.00", "INR", "Food")
                )
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
        verify(transactionRepository, never()).insert(any(Transaction.class));
    }

    @Test
    void createRejectsWhenNoCategoryProvided() {

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> transactionService.create(
                        "user-1",
                        request(TransactionType.EXPENSE, "100", "INR", null)
                )
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
    }

    @Test
    void createUsesCatalogueNameWhenCategoryIdProvided() {

        TransactionRequest request =
                request(TransactionType.EXPENSE, "250", "INR", null);
        request.setCategoryId("cat-1");

        TransactionCategory category = new TransactionCategory();
        category.setCategoryId("cat-1");
        category.setAccountType(AccountType.PERSONAL);
        category.setTransactionType(TransactionType.EXPENSE);
        category.setCategoryName("Food");

        when(transactionCategoryRepository.findAccessible("cat-1", "user-1"))
                .thenReturn(Optional.of(category));

        when(transactionRepository.insert(any(Transaction.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        TransactionResponse response =
                transactionService.create("user-1", request);

        assertEquals("Food", response.getCategory());
        assertEquals("cat-1", response.getCategoryId());
        verify(financialProfileRepository, never()).findByUserId(anyString());
    }

    @Test
    void createRejectsUnknownCategoryId() {

        TransactionRequest request =
                request(TransactionType.EXPENSE, "250", "INR", null);
        request.setCategoryId("missing");

        when(transactionCategoryRepository.findAccessible("missing", "user-1"))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> transactionService.create("user-1", request)
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
    }

    @Test
    void listRejectsInvalidPaging() {

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> transactionService.list(
                        "user-1",
                        new TransactionFilter(),
                        -1,
                        10,
                        "date_desc"
                )
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
    }

    @Test
    void listRejectsInvalidSort() {

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> transactionService.list(
                        "user-1",
                        new TransactionFilter(),
                        0,
                        10,
                        "bogus"
                )
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
    }

    @Test
    void listReturnsPageAndPerCurrencyTotals() {

        TransactionFilter filter = new TransactionFilter();

        when(transactionRepository.count("user-1", filter)).thenReturn(2L);

        when(transactionRepository.find(
                eq("user-1"), eq(filter), anyString(), eq(10), eq(0)))
                .thenReturn(List.of(stored("tx-1", "user-1"),
                                    stored("tx-2", "user-1")));

        when(transactionRepository.summarize("user-1", filter))
                .thenReturn(List.of(new CurrencyTotal(
                        "INR",
                        new BigDecimal("100.00"),
                        new BigDecimal("40.00"),
                        new BigDecimal("60.00"),
                        2L)));

        TransactionPageResponse page = transactionService.list(
                "user-1", filter, 0, 10, "date_desc");

        assertEquals(2, page.getTransactions().size());
        assertEquals(1, page.getSummaries().size());
        assertEquals(2L, page.getTotalElements());
        assertEquals(1, page.getTotalPages());
        assertEquals(new BigDecimal("60.00"),
                page.getSummaries().get(0).getNetCashFlow());
    }

    @Test
    void getReturnsOwnedTransaction() {

        when(transactionRepository.findByIdAndUser("tx-1", "user-1"))
                .thenReturn(Optional.of(stored("tx-1", "user-1")));

        TransactionResponse response = transactionService.get("user-1", "tx-1");

        assertEquals("tx-1", response.getTransactionId());
    }

    @Test
    void getReturnsNotFoundForAnotherUser() {

        when(transactionRepository.findByIdAndUser("tx-1", "user-2"))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> transactionService.get("user-2", "tx-1")
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
    }

    @Test
    void updateReturnsNotFoundWhenNotOwned() {

        when(transactionRepository.findByIdAndUser("tx-1", "user-2"))
                .thenReturn(Optional.empty());

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> transactionService.update(
                        "user-2",
                        "tx-1",
                        request(TransactionType.EXPENSE, "50", "INR", "Food")
                )
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
        verify(transactionRepository, never()).update(any(Transaction.class));
    }

    @Test
    void updatePersistsOwnedTransaction() {

        when(transactionRepository.findByIdAndUser("tx-1", "user-1"))
                .thenReturn(Optional.of(stored("tx-1", "user-1")))
                .thenReturn(Optional.of(stored("tx-1", "user-1")));

        when(transactionRepository.update(any(Transaction.class)))
                .thenReturn(1);

        TransactionResponse response = transactionService.update(
                "user-1",
                "tx-1",
                request(TransactionType.EXPENSE, "75", "INR", "Food")
        );

        assertEquals("tx-1", response.getTransactionId());
        verify(transactionRepository, times(1)).update(any(Transaction.class));
    }

    @Test
    void deleteReturnsNotFoundWhenNotOwned() {

        when(transactionRepository.deleteByIdAndUser("tx-1", "user-2"))
                .thenReturn(0);

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> transactionService.delete("user-2", "tx-1")
        );

        assertEquals(HttpStatus.NOT_FOUND, exception.getStatusCode());
    }

    @Test
    void deleteSucceedsForOwner() {

        when(transactionRepository.deleteByIdAndUser("tx-1", "user-1"))
                .thenReturn(1);

        assertDoesNotThrow(() -> transactionService.delete("user-1", "tx-1"));

        verify(transactionRepository, times(1))
                .deleteByIdAndUser("tx-1", "user-1");
    }
}
