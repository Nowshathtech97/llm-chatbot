package com.nowshath.llm.chatbot.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.security.core.Authentication;

import com.nowshath.llm.chatbot.controller.FinancialReportController;
import com.nowshath.llm.chatbot.dto.AnalyticsOverviewResponse;
import com.nowshath.llm.chatbot.dto.CreditCardOverviewResponse;
import com.nowshath.llm.chatbot.dto.CurrencyTotal;
import com.nowshath.llm.chatbot.dto.DashboardOverviewResponse;
import com.nowshath.llm.chatbot.dto.FinancialModuleReports;
import com.nowshath.llm.chatbot.dto.FinancialModuleReports.BusinessReport;
import com.nowshath.llm.chatbot.dto.FinancialModuleReports.CardReport;
import com.nowshath.llm.chatbot.dto.FinancialModuleReports.InvestmentReport;
import com.nowshath.llm.chatbot.dto.FinancialModuleReports.LoanReport;
import com.nowshath.llm.chatbot.dto.FinancialProfileResponse;
import com.nowshath.llm.chatbot.dto.InvestmentOverviewResponse;
import com.nowshath.llm.chatbot.dto.LoanOverviewResponse;
import com.nowshath.llm.chatbot.dto.MonthSummary;
import com.nowshath.llm.chatbot.dto.ReminderSummaryResponse;
import com.nowshath.llm.chatbot.entity.AccountType;
import com.nowshath.llm.chatbot.repository.FinancialModuleReportRepository;

class FinancialReportsDashboardAccountingTest {
    @Test void matchingCurrencyAndPeriodKeepLedgerCashFlowSeparateFromModuleMovements() {
        AnalyticsService analytics = mock(AnalyticsService.class);
        FinancialModuleReportRepository modules = mock(FinancialModuleReportRepository.class);
        Authentication authentication = mock(Authentication.class);
        when(authentication.getName()).thenReturn("jwt-owner");

        LocalDate start = YearMonth.now().atDay(1);
        LocalDate end = LocalDate.now();
        AnalyticsOverviewResponse reportBase = new AnalyticsOverviewResponse();
        reportBase.setCurrency("USD");
        reportBase.setStartDate(start.toString());
        reportBase.setEndDate(end.toString());
        reportBase.setTotals(new CurrencyTotal("USD", new BigDecimal("1200.00"),
                new BigDecimal("400.00"), new BigDecimal("800.00"), 12));
        reportBase.setCurrentMonth(new MonthSummary(YearMonth.now().toString(), "current",
                new BigDecimal("1200.00"), new BigDecimal("400.00"),
                new BigDecimal("800.00"), new BigDecimal("800.00"), 12));
        when(analytics.overview("jwt-owner", null, null, null, null)).thenReturn(reportBase);
        when(analytics.overview("jwt-owner", "USD", start, end, 20)).thenReturn(reportBase);

        FinancialModuleReports moduleRows = new FinancialModuleReports(
                List.of(new CardReport("card-usd", "USD card", "USD", new BigDecimal("90.00"),
                        new BigDecimal("10.00"), new BigDecimal("50.00"), new BigDecimal("5.00"),
                        new BigDecimal("35.00"), new BigDecimal("1000.00"), new BigDecimal("3.50"))),
                List.of(new LoanReport("loan-usd", "USD loan", "USD", new BigDecimal("900.00"),
                        new BigDecimal("120.00"), new BigDecimal("100.00"), new BigDecimal("20.00"), 8)),
                List.of(new InvestmentReport("investment-usd", "USD holding", "USD",
                        new BigDecimal("30.00"), new BigDecimal("45.00"), new BigDecimal("4.00"),
                        new BigDecimal("5.00"))),
                new BusinessReport("USD", new BigDecimal("125.00"), new BigDecimal("125.00"),
                        new BigDecimal("25.00"), new BigDecimal("100.00"), new BigDecimal("100.00"),
                        new BigDecimal("40.00"), BigDecimal.ZERO, 1));
        when(modules.report("jwt-owner", "USD", start, end)).thenReturn(moduleRows);

        var report = new FinancialReportController(analytics, modules)
                .overview("USD", start, end, null, authentication);

        FinancialProfileService profiles = mock(FinancialProfileService.class);
        FinancialProfileResponse profile = new FinancialProfileResponse();
        profile.setAccountType(AccountType.PERSONAL);
        when(profiles.getProfile("jwt-owner")).thenReturn(profile);
        CreditCardService cards = mock(CreditCardService.class);
        LoanService loans = mock(LoanService.class);
        InvestmentService investments = mock(InvestmentService.class);
        BusinessInvoiceService invoices = mock(BusinessInvoiceService.class);
        BusinessBillService bills = mock(BusinessBillService.class);
        ReminderService reminders = mock(ReminderService.class);
        when(cards.overview("jwt-owner")).thenReturn(new CreditCardOverviewResponse());
        when(loans.overview("jwt-owner")).thenReturn(new LoanOverviewResponse());
        when(investments.overview("jwt-owner")).thenReturn(new InvestmentOverviewResponse());
        when(reminders.summary("jwt-owner")).thenReturn(new ReminderSummaryResponse());

        DashboardService dashboard = new DashboardService(profiles, analytics, cards, loans,
                investments, invoices, bills, reminders);
        DashboardOverviewResponse dashboardTotals = dashboard.overview("jwt-owner");

        assertEquals(report.getCurrency(), dashboardTotals.getCurrency());
        assertEquals(report.getTotals().getTotalIncome(), dashboardTotals.getIncomeThisMonth());
        assertEquals(report.getTotals().getTotalExpense(), dashboardTotals.getExpenseThisMonth());
        assertEquals(report.getTotals().getNetCashFlow(), dashboardTotals.getNetThisMonth());
        assertEquals(new BigDecimal("800.00"), dashboardTotals.getNetThisMonth());

        // Settlements, loan principal and investment movements remain module
        // details; they are not added to the ledger cash-flow totals again.
        assertEquals(new BigDecimal("50.00"), report.getModuleReports().cards().get(0).periodPayments());
        assertEquals(new BigDecimal("100.00"), report.getModuleReports().loans().get(0).periodPrincipal());
        assertEquals(new BigDecimal("20.00"), report.getModuleReports().loans().get(0).periodInterest());
        assertEquals(new BigDecimal("30.00"), report.getModuleReports().investments().get(0).contributions());
        assertEquals(new BigDecimal("125.00"), report.getModuleReports().business().revenue());
        verify(modules).report("jwt-owner", "USD", start, end);
        verify(analytics).overview("jwt-owner", "USD", start, end, 20);
    }
}
