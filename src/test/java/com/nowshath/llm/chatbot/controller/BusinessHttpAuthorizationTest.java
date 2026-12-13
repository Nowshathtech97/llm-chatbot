package com.nowshath.llm.chatbot.controller;

import static org.mockito.Mockito.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import com.nowshath.llm.chatbot.config.SecurityConfig;
import com.nowshath.llm.chatbot.dto.FinancialProfileResponse;
import com.nowshath.llm.chatbot.dto.ReceivablesOverviewResponse;
import com.nowshath.llm.chatbot.entity.AccountType;
import com.nowshath.llm.chatbot.security.JwtAuthenticationFilter;
import com.nowshath.llm.chatbot.security.JwtService;
import com.nowshath.llm.chatbot.service.BusinessBillService;
import com.nowshath.llm.chatbot.service.BusinessInvoiceService;
import com.nowshath.llm.chatbot.service.FinancialProfileService;

@WebMvcTest(controllers = {BusinessInvoiceController.class, BusinessBillController.class})
@Import({SecurityConfig.class, JwtAuthenticationFilter.class})
class BusinessHttpAuthorizationTest {
    @Autowired MockMvc mvc;
    @MockitoBean JwtService jwt;
    @MockitoBean FinancialProfileService profiles;
    @MockitoBean BusinessInvoiceService invoices;
    @MockitoBean BusinessBillService bills;

    @Test void personalAndUnonboardedUsersReceiveForbiddenFromBusinessRoutes() throws Exception {
        FinancialProfileResponse personal = new FinancialProfileResponse();
        personal.setAccountType(AccountType.PERSONAL);
        when(profiles.getProfile("personal-user")).thenReturn(personal);
        when(jwt.isTokenValid("personal-token")).thenReturn(true);
        when(jwt.extractUserId("personal-token")).thenReturn("personal-user");

        mvc.perform(get("/api/business/receivables")
                .header("Authorization", "Bearer personal-token"))
                .andExpect(status().isForbidden());
        verify(profiles).getProfile("personal-user");
        verifyNoInteractions(invoices, bills);

        reset(profiles, invoices, bills, jwt);
        FinancialProfileResponse unonboarded = FinancialProfileResponse.notOnboarded("new-user");
        when(profiles.getProfile("new-user")).thenReturn(unonboarded);
        when(jwt.isTokenValid("new-token")).thenReturn(true);
        when(jwt.extractUserId("new-token")).thenReturn("new-user");
        mvc.perform(get("/api/business/payables")
                .header("Authorization", "Bearer new-token"))
                .andExpect(status().isForbidden());
        verify(profiles).getProfile("new-user");
        verifyNoInteractions(invoices, bills);
    }

    @Test void businessUserCanReadAndPrincipalOverridesAnySuppliedUserId() throws Exception {
        FinancialProfileResponse business = new FinancialProfileResponse();
        business.setAccountType(AccountType.BUSINESS);
        when(profiles.getProfile("business-user")).thenReturn(business);
        when(jwt.isTokenValid("business-token")).thenReturn(true);
        when(jwt.extractUserId("business-token")).thenReturn("business-user");
        when(invoices.receivablesOverview("business-user"))
                .thenReturn(new ReceivablesOverviewResponse());

        mvc.perform(get("/api/business/receivables")
                .param("userId", "attacker-selected-user")
                .header("Authorization", "Bearer business-token"))
                .andExpect(status().isOk());

        verify(invoices).receivablesOverview("business-user");
        verify(invoices, never()).receivablesOverview("attacker-selected-user");
    }

    @Test void authenticationIsRequiredBeforeBusinessProfileOrDataAccess() throws Exception {
        mvc.perform(get("/api/business/receivables"))
                .andExpect(status().isForbidden());
        verifyNoInteractions(profiles, invoices, bills);
    }
}
