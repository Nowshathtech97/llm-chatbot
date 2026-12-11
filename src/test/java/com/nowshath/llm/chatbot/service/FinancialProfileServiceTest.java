
package com.nowshath.llm.chatbot.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.time.OffsetDateTime;
import java.util.Optional;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

import com.nowshath.llm.chatbot.dto.FinancialProfileRequest;
import com.nowshath.llm.chatbot.dto.FinancialProfileResponse;
import com.nowshath.llm.chatbot.entity.AccountType;
import com.nowshath.llm.chatbot.entity.FinancialProfile;
import com.nowshath.llm.chatbot.repository.FinancialProfileRepository;

@ExtendWith(MockitoExtension.class)
class FinancialProfileServiceTest {

    @Mock
    private FinancialProfileRepository financialProfileRepository;

    @InjectMocks
    private FinancialProfileService financialProfileService;

    private FinancialProfile profile(AccountType type, String currency) {
        FinancialProfile profile = new FinancialProfile();
        profile.setProfileId("profile-1");
        profile.setUserId("user-1");
        profile.setAccountType(type);
        profile.setDefaultCurrency(currency);
        profile.setCreatedAt(OffsetDateTime.now());
        profile.setUpdatedAt(OffsetDateTime.now());
        return profile;
    }

    @Test
    void getProfileReturnsNotOnboardedWhenAbsent() {

        when(financialProfileRepository.findByUserId("user-1"))
                .thenReturn(Optional.empty());

        FinancialProfileResponse response =
                financialProfileService.getProfile("user-1");

        assertNotNull(response);
        assertFalse(response.isOnboarded());
        assertEquals("user-1", response.getUserId());
    }

    @Test
    void getProfileReturnsOnboardedProfileWhenPresent() {

        when(financialProfileRepository.findByUserId("user-1"))
                .thenReturn(Optional.of(profile(AccountType.PERSONAL, "INR")));

        FinancialProfileResponse response =
                financialProfileService.getProfile("user-1");

        assertTrue(response.isOnboarded());
        assertEquals(AccountType.PERSONAL, response.getAccountType());
        assertEquals("INR", response.getDefaultCurrency());
    }

    @Test
    void saveProfileCreatesWhenAbsent() {

        when(financialProfileRepository.findByUserId("user-1"))
                .thenReturn(Optional.empty());

        FinancialProfileRequest request = new FinancialProfileRequest();
        request.setAccountType(AccountType.BUSINESS);

        when(financialProfileRepository.save(any(FinancialProfile.class)))
                .thenAnswer(invocation -> {
                    FinancialProfile saved = invocation.getArgument(0);
                    saved.setCreatedAt(OffsetDateTime.now());
                    saved.setUpdatedAt(OffsetDateTime.now());
                    return saved;
                });

        FinancialProfileResponse response =
                financialProfileService.saveProfile("user-1", request);

        assertTrue(response.isOnboarded());
        assertEquals(AccountType.BUSINESS, response.getAccountType());
        // Default currency applied when the request omits it.
        assertEquals("INR", response.getDefaultCurrency());
        verify(financialProfileRepository, times(1)).save(any(FinancialProfile.class));
        verify(financialProfileRepository, never()).update(any(FinancialProfile.class));
    }

    @Test
    void saveProfileUpdatesWhenPresent() {

        when(financialProfileRepository.findByUserId("user-1"))
                .thenReturn(Optional.of(profile(AccountType.PERSONAL, "INR")))
                .thenReturn(Optional.of(profile(AccountType.BUSINESS, "USD")));

        FinancialProfileRequest request = new FinancialProfileRequest();
        request.setAccountType(AccountType.BUSINESS);
        request.setDefaultCurrency("USD");

        FinancialProfileResponse response =
                financialProfileService.saveProfile("user-1", request);

        assertEquals(AccountType.BUSINESS, response.getAccountType());
        assertEquals("USD", response.getDefaultCurrency());
        verify(financialProfileRepository, times(1)).update(any(FinancialProfile.class));
        verify(financialProfileRepository, never()).save(any(FinancialProfile.class));
    }

    @Test
    void saveProfileRejectsUnsupportedCurrency() {

        FinancialProfileRequest request = new FinancialProfileRequest();
        request.setAccountType(AccountType.PERSONAL);
        request.setDefaultCurrency("XYZ");

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> financialProfileService.saveProfile("user-1", request)
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
    }

    @Test
    void saveProfileRejectsMissingAccountType() {

        FinancialProfileRequest request = new FinancialProfileRequest();

        ResponseStatusException exception = assertThrows(
                ResponseStatusException.class,
                () -> financialProfileService.saveProfile("user-1", request)
        );

        assertEquals(HttpStatus.BAD_REQUEST, exception.getStatusCode());
    }

    @Test
    void createProfileIfAbsentCreatesOnlyWhenMissing() {

        when(financialProfileRepository.findByUserId("user-1"))
                .thenReturn(Optional.empty());

        when(financialProfileRepository.save(any(FinancialProfile.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        financialProfileService.createProfileIfAbsent(
                "user-1",
                AccountType.PERSONAL,
                null
        );

        verify(financialProfileRepository, times(1)).save(any(FinancialProfile.class));
    }

    @Test
    void createProfileIfAbsentSkipsWhenAccountTypeNull() {

        financialProfileService.createProfileIfAbsent("user-1", null, null);

        verify(financialProfileRepository, never()).save(any(FinancialProfile.class));
    }
}
