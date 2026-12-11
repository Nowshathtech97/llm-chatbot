
package com.nowshath.llm.chatbot.service;

import java.util.Locale;
import java.util.Set;
import java.util.UUID;

import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.server.ResponseStatusException;

import com.nowshath.llm.chatbot.dto.FinancialProfileRequest;
import com.nowshath.llm.chatbot.dto.FinancialProfileResponse;
import com.nowshath.llm.chatbot.entity.AccountType;
import com.nowshath.llm.chatbot.entity.FinancialProfile;
import com.nowshath.llm.chatbot.repository.FinancialProfileRepository;

@Service
public class FinancialProfileService {

    // ISO 4217 codes supported by the platform. INR is the default.
    // Public so other financial features (e.g. transactions) reuse one source
    // of truth instead of duplicating the list.
    public static final Set<String> SUPPORTED_CURRENCIES =
            Set.of("INR", "USD", "SAR", "AED", "GBP", "EUR");

    private static final String DEFAULT_CURRENCY = "INR";

    private final FinancialProfileRepository financialProfileRepository;

    public FinancialProfileService(
            FinancialProfileRepository financialProfileRepository) {
        this.financialProfileRepository = financialProfileRepository;
    }

    /**
     * Returns the authenticated user's profile, or a "not onboarded" response
     * when the user has not chosen an account type yet.
     */
    public FinancialProfileResponse getProfile(String userId) {

        return financialProfileRepository.findByUserId(userId)
                .map(FinancialProfileResponse::from)
                .orElseGet(() -> FinancialProfileResponse.notOnboarded(userId));
    }

    /**
     * Creates or updates the authenticated user's profile (onboarding and
     * subsequent edits both go through here). Ownership is always derived from
     * the authenticated user id, never from the request body.
     */
    public FinancialProfileResponse saveProfile(
            String userId,
            FinancialProfileRequest request) {

        AccountType accountType = request.getAccountType();

        if (accountType == null) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Account type is required"
            );
        }

        String currency = normalizeCurrency(request.getDefaultCurrency());

        FinancialProfile existing =
                financialProfileRepository.findByUserId(userId).orElse(null);

        if (existing == null) {
            FinancialProfile profile = new FinancialProfile();
            profile.setProfileId(UUID.randomUUID().toString());
            profile.setUserId(userId);
            profile.setAccountType(accountType);
            profile.setDefaultCurrency(currency);
            profile.setMonthlySavingsTarget(
                    request.getMonthlySavingsTarget()
            );
            profile.setMonthlyExpenseBudget(
                    request.getMonthlyExpenseBudget()
            );
            profile.setEmergencyFundTarget(
                    request.getEmergencyFundTarget()
            );

            return FinancialProfileResponse.from(
                    financialProfileRepository.save(profile)
            );
        }

        existing.setAccountType(accountType);
        existing.setDefaultCurrency(currency);
        existing.setMonthlySavingsTarget(request.getMonthlySavingsTarget());
        existing.setMonthlyExpenseBudget(request.getMonthlyExpenseBudget());
        existing.setEmergencyFundTarget(request.getEmergencyFundTarget());

        financialProfileRepository.update(existing);

        return financialProfileRepository.findByUserId(userId)
                .map(FinancialProfileResponse::from)
                .orElseThrow();
    }

    /**
     * Creates an initial profile during registration when the user has already
     * chosen an account type. Does nothing if a profile already exists.
     */
    public void createProfileIfAbsent(
            String userId,
            AccountType accountType,
            String currency) {

        if (accountType == null
                || financialProfileRepository.findByUserId(userId).isPresent()) {
            return;
        }

        FinancialProfile profile = new FinancialProfile();
        profile.setProfileId(UUID.randomUUID().toString());
        profile.setUserId(userId);
        profile.setAccountType(accountType);
        profile.setDefaultCurrency(normalizeCurrency(currency));

        financialProfileRepository.save(profile);
    }

    // Validates and normalises a currency code, defaulting to INR.
    private String normalizeCurrency(String currency) {

        if (currency == null || currency.isBlank()) {
            return DEFAULT_CURRENCY;
        }

        String normalized = currency.trim().toUpperCase(Locale.ROOT);

        if (!SUPPORTED_CURRENCIES.contains(normalized)) {
            throw new ResponseStatusException(
                    HttpStatus.BAD_REQUEST,
                    "Unsupported currency. Supported codes: "
                            + String.join(", ", SUPPORTED_CURRENCIES)
            );
        }

        return normalized;
    }
}
