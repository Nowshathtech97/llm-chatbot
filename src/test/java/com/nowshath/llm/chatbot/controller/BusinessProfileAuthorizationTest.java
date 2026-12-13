package com.nowshath.llm.chatbot.controller;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import org.junit.jupiter.api.Test;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.server.ResponseStatusException;

import com.nowshath.llm.chatbot.dto.FinancialProfileResponse;
import com.nowshath.llm.chatbot.entity.AccountType;
import com.nowshath.llm.chatbot.service.BusinessBillService;
import com.nowshath.llm.chatbot.service.BusinessInvoiceService;
import com.nowshath.llm.chatbot.service.FinancialProfileService;

class BusinessProfileAuthorizationTest {

    private final Authentication auth =
            new UsernamePasswordAuthenticationToken("user-a", "ignored");

    @Test void personalProfileIsDeniedByBothBusinessControllerGuards() {
        FinancialProfileService profiles = mock(FinancialProfileService.class);
        FinancialProfileResponse personal = new FinancialProfileResponse();
        personal.setAccountType(AccountType.PERSONAL);
        when(profiles.getProfile("user-a")).thenReturn(personal);

        BusinessInvoiceController invoices = new BusinessInvoiceController(
                mock(BusinessInvoiceService.class), profiles);
        BusinessBillController bills = new BusinessBillController(
                mock(BusinessBillService.class), profiles);

        assertEquals(403, assertThrows(ResponseStatusException.class,
                () -> invoices.requireBusinessProfile(auth)).getStatusCode().value());
        assertEquals(403, assertThrows(ResponseStatusException.class,
                () -> bills.requireBusinessProfile(auth)).getStatusCode().value());
        verify(profiles, times(2)).getProfile("user-a");
    }

    @Test void businessProfileIsAllowedAndGuardRunsAsControllerModelAttribute() throws Exception {
        FinancialProfileService profiles = mock(FinancialProfileService.class);
        FinancialProfileResponse business = new FinancialProfileResponse();
        business.setAccountType(AccountType.BUSINESS);
        when(profiles.getProfile("user-a")).thenReturn(business);

        BusinessInvoiceController invoices = new BusinessInvoiceController(
                mock(BusinessInvoiceService.class), profiles);
        BusinessBillController bills = new BusinessBillController(
                mock(BusinessBillService.class), profiles);

        assertDoesNotThrow(() -> invoices.requireBusinessProfile(auth));
        assertDoesNotThrow(() -> bills.requireBusinessProfile(auth));
        assertNotNull(BusinessInvoiceController.class
                .getMethod("requireBusinessProfile", org.springframework.security.core.Authentication.class)
                .getAnnotation(ModelAttribute.class));
        assertNotNull(BusinessBillController.class
                .getMethod("requireBusinessProfile", org.springframework.security.core.Authentication.class)
                .getAnnotation(ModelAttribute.class));
    }
}
