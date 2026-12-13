package com.nowshath.llm.chatbot.controller;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.springframework.security.core.Authentication;

import com.nowshath.llm.chatbot.dto.AnalyticsOverviewResponse;
import com.nowshath.llm.chatbot.dto.CurrencyTotal;
import com.nowshath.llm.chatbot.dto.FinancialModuleReports;
import com.nowshath.llm.chatbot.repository.FinancialModuleReportRepository;
import com.nowshath.llm.chatbot.service.AnalyticsService;

class FinancialReportControllerTest {

    @Test
    void csvQuotesCommasQuotesAndPreservesCrLfAndLf() {
        StringBuilder csv = new StringBuilder();

        FinancialReportController.appendRow(csv,
                "comma,value", "double\"quote", "first\r\nsecond", "first\nsecond");

        assertEquals("\"comma,value\",\"double\"\"quote\",\"first\r\nsecond\",\"first\nsecond\"\r\n",
                csv.toString());
    }

    @Test
    void csvProtectsFormulaFieldsAndPreservesNegativeNumericAmountsAndEmptyCells() {
        StringBuilder csv = new StringBuilder();

        FinancialReportController.appendRow(csv, "=SUM(A1:A2)", "\t@cmd", "+SUM(A1:A2)",
                "-cmd()", "-42.50", null);

        assertEquals("\"'=SUM(A1:A2)\",\"'\t@cmd\",\"'+SUM(A1:A2)\",\"'-cmd()\",\"-42.50\",\"\"\r\n",
                csv.toString());
        assertTrue(csv.toString().endsWith("\r\n"));
    }

    @Test
    void overviewUsesAuthenticatedPrincipalForBothReportServices() {
        AnalyticsService analytics = mock(AnalyticsService.class);
        FinancialModuleReportRepository modules = mock(FinancialModuleReportRepository.class);
        Authentication auth = mock(Authentication.class);
        when(auth.getName()).thenReturn("principal-user");
        AnalyticsOverviewResponse response = new AnalyticsOverviewResponse();
        response.setCurrency("USD"); response.setStartDate("2026-01-01"); response.setEndDate("2026-01-07");
        when(analytics.overview("principal-user", "USD", LocalDate.parse("2026-01-01"), LocalDate.parse("2026-01-07"), 20)).thenReturn(response);
        FinancialModuleReports moduleReport = new FinancialModuleReports(List.of(),List.of(),List.of(),null);
        when(modules.report("principal-user","USD",LocalDate.parse("2026-01-01"),LocalDate.parse("2026-01-07"))).thenReturn(moduleReport);

        var result = new FinancialReportController(analytics, modules).overview("USD",LocalDate.parse("2026-01-01"),LocalDate.parse("2026-01-07"),null,auth);

        assertEquals(moduleReport,result.getModuleReports());
        verify(analytics).overview("principal-user","USD",LocalDate.parse("2026-01-01"),LocalDate.parse("2026-01-07"),20);
        verify(modules).report("principal-user","USD",LocalDate.parse("2026-01-01"),LocalDate.parse("2026-01-07"));
    }

    @Test
    void overviewForwardsExplicitRecentLimitAndKeepsModuleReportsScoped() {
        AnalyticsService analytics = mock(AnalyticsService.class);
        FinancialModuleReportRepository modules = mock(FinancialModuleReportRepository.class);
        Authentication auth = mock(Authentication.class);
        when(auth.getName()).thenReturn("principal-user");
        AnalyticsOverviewResponse response = new AnalyticsOverviewResponse();
        response.setCurrency("USD"); response.setStartDate("2026-01-01"); response.setEndDate("2026-01-07");
        when(analytics.overview("principal-user","USD",LocalDate.parse("2026-01-01"),LocalDate.parse("2026-01-07"),8)).thenReturn(response);
        FinancialModuleReports moduleReport = new FinancialModuleReports(List.of(),List.of(),List.of(),null);
        when(modules.report("principal-user","USD",LocalDate.parse("2026-01-01"),LocalDate.parse("2026-01-07"))).thenReturn(moduleReport);

        var result = new FinancialReportController(analytics, modules).overview("USD",LocalDate.parse("2026-01-01"),LocalDate.parse("2026-01-07"),8,auth);

        assertEquals(moduleReport,result.getModuleReports());
        verify(analytics).overview("principal-user","USD",LocalDate.parse("2026-01-01"),LocalDate.parse("2026-01-07"),8);
    }

    @Test
    void csvSummaryIsBuiltFromTheSameOverviewTotals() {
        AnalyticsService analytics = mock(AnalyticsService.class);
        FinancialModuleReportRepository modules = mock(FinancialModuleReportRepository.class);
        Authentication auth = mock(Authentication.class);
        when(auth.getName()).thenReturn("u1");
        AnalyticsOverviewResponse report = new AnalyticsOverviewResponse();
        report.setCurrency("EUR"); report.setStartDate("2026-01-01"); report.setEndDate("2026-01-31");
        report.setTotals(new CurrencyTotal("EUR",new BigDecimal("125.00"),new BigDecimal("40.00"),new BigDecimal("85.00"),3));
        report.setPreviousPeriodTotals(new CurrencyTotal("EUR",BigDecimal.ZERO,BigDecimal.ZERO,BigDecimal.ZERO,0));
        report.setMonthlySeries(List.of()); report.setExpenseByCategory(List.of()); report.setIncomeByCategory(List.of()); report.setRecentTransactions(List.of());
        FinancialModuleReports modulesData = new FinancialModuleReports(List.of(),List.of(),List.of(),
                new FinancialModuleReports.BusinessReport("EUR",BigDecimal.ZERO,BigDecimal.ZERO,BigDecimal.ZERO,BigDecimal.ZERO,BigDecimal.ZERO,BigDecimal.ZERO,BigDecimal.ZERO,0));
        when(analytics.overview(eq("u1"),eq("EUR"),any(),any(),eq(20))).thenReturn(report);
        when(modules.report(eq("u1"),eq("EUR"),any(),any())).thenReturn(modulesData);

        String csv = new String(new FinancialReportController(analytics,modules).export("EUR",LocalDate.parse("2026-01-01"),LocalDate.parse("2026-01-31"),auth).getBody(),java.nio.charset.StandardCharsets.UTF_8);

        assertTrue(csv.contains("\"Summary\",\"Income\",\"125.00\",\"EUR\""));
        assertTrue(csv.contains("\"Summary\",\"Expenses\",\"40.00\",\"EUR\""));
        assertTrue(csv.contains("\"Summary\",\"Net cash flow\",\"85.00\",\"EUR\""));
    }
}
