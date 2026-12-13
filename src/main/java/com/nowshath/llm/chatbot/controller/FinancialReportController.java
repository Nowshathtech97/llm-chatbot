package com.nowshath.llm.chatbot.controller;

import java.time.LocalDate;

import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ContentDisposition;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import com.nowshath.llm.chatbot.dto.AnalyticsOverviewResponse;
import com.nowshath.llm.chatbot.dto.CategoryBreakdownItem;
import com.nowshath.llm.chatbot.service.AnalyticsService;
import com.nowshath.llm.chatbot.repository.FinancialModuleReportRepository;

/** Authenticated transaction reports and matching CSV export. */
@RestController
@RequestMapping("/api/reports")
public class FinancialReportController {
    private final AnalyticsService analytics;
    private final FinancialModuleReportRepository modules;

    public FinancialReportController(AnalyticsService analytics, FinancialModuleReportRepository modules) { this.analytics = analytics; this.modules = modules; }

    @GetMapping("/overview")
    public AnalyticsOverviewResponse overview(
            @RequestParam(required = false) String currency,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            @RequestParam(required = false) Integer recentLimit,
            Authentication authentication) {
        // Default to 20 (previous behaviour) but honour an explicit client limit.
        var report = analytics.overview(authentication.getName(), currency, startDate, endDate,
                recentLimit == null ? 20 : recentLimit);
        report.setModuleReports(modules.report(authentication.getName(), report.getCurrency(),
                LocalDate.parse(report.getStartDate()), LocalDate.parse(report.getEndDate())));
        return report;
    }

    @GetMapping(value = "/export.csv", produces = "text/csv")
    public ResponseEntity<byte[]> export(
            @RequestParam(required = false) String currency,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate startDate,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate endDate,
            Authentication authentication) {
        AnalyticsOverviewResponse report = analytics.overview(
                authentication.getName(), currency, startDate, endDate, 20);
        report.setModuleReports(modules.report(authentication.getName(), report.getCurrency(),
                LocalDate.parse(report.getStartDate()), LocalDate.parse(report.getEndDate())));
        StringBuilder csv = new StringBuilder("Section,Name,Amount,Currency,Count,Share\r\n");
        var totals = report.getTotals();
        appendRow(csv, "Summary", "Income", totals.getTotalIncome().toPlainString(), report.getCurrency(), "", "");
        appendRow(csv, "Summary", "Expenses", totals.getTotalExpense().toPlainString(), report.getCurrency(), "", "");
        appendRow(csv, "Summary", "Net cash flow", totals.getNetCashFlow().toPlainString(), report.getCurrency(),
                Long.toString(totals.getTransactionCount()), "");
        var prior=report.getPreviousPeriodTotals();
        appendRow(csv,"Previous equivalent period","Income",prior.getTotalIncome().toPlainString(),report.getCurrency(),Long.toString(prior.getTransactionCount()),"");
        appendRow(csv,"Previous equivalent period","Expenses",prior.getTotalExpense().toPlainString(),report.getCurrency(),"","");
        appendRow(csv,"Previous equivalent period","Net cash flow",prior.getNetCashFlow().toPlainString(),report.getCurrency(),"","");
        report.getMonthlySeries().forEach(x -> {
            appendRow(csv,"Trend "+x.getLabel(),"Income",x.getIncome().toPlainString(),report.getCurrency(),"","");
            appendRow(csv,"Trend "+x.getLabel(),"Expenses",x.getExpense().toPlainString(),report.getCurrency(),"","");
            appendRow(csv,"Trend "+x.getLabel(),"Net cash flow",x.getNetCashFlow().toPlainString(),report.getCurrency(),"","");
        });
        for (CategoryBreakdownItem item : report.getExpenseByCategory()) {
            appendRow(csv, "Expense category", item.getCategory(), item.getAmount().toPlainString(),
                    report.getCurrency(), Long.toString(item.getTransactionCount()), item.getShare().toPlainString());
        }
        for (CategoryBreakdownItem item : report.getIncomeByCategory()) {
            appendRow(csv, "Income category", item.getCategory(), item.getAmount().toPlainString(),
                    report.getCurrency(), Long.toString(item.getTransactionCount()), item.getShare().toPlainString());
        }
        report.getRecentTransactions().forEach(t -> appendRow(csv,"Recent activity",t.getDescription()==null?t.getCategory():t.getDescription(),t.getAmount().toPlainString(),t.getCurrency(),t.getTransactionType().name(),t.getTransactionDate()));
        var m=report.getModuleReports();
        m.cards().forEach(x -> {
            appendRow(csv,"Card",x.cardName()+" spending",x.periodSpend().toPlainString(),x.currency(),"","");
            appendRow(csv,"Card",x.cardName()+" refunds",x.periodRefunds().negate().toPlainString(),x.currency(),"","");
            appendRow(csv,"Card",x.cardName()+" payments",x.periodPayments().negate().toPlainString(),x.currency(),"","");
            appendRow(csv,"Card",x.cardName()+" fees",x.fees().toPlainString(),x.currency(),"","");
            appendRow(csv,"Card",x.cardName()+" outstanding",x.outstanding().toPlainString(),x.currency(),"","");
            appendRow(csv,"Card",x.cardName()+" utilization",x.utilizationPercent().toPlainString(),"percent","","");
        });
        m.loans().forEach(x -> {
            appendRow(csv,"Loan",x.loanName()+" outstanding principal",x.outstandingPrincipal().toPlainString(),x.currency(),"","");
            appendRow(csv,"Loan",x.loanName()+" EMI payments",x.periodPayments().toPlainString(),x.currency(),"","");
            appendRow(csv,"Loan",x.loanName()+" principal paid",x.periodPrincipal().toPlainString(),x.currency(),"","");
            appendRow(csv,"Loan",x.loanName()+" interest paid",x.periodInterest().toPlainString(),x.currency(),"","");
            appendRow(csv,"Loan",x.loanName()+" remaining installments","",x.currency(),Integer.toString(x.remainingInstallments()),"");
        });
        m.investments().forEach(x -> {
            appendRow(csv,"Investment",x.name()+" contributions",x.contributions().toPlainString(),x.currency(),"","");
            appendRow(csv,"Investment",x.name()+" manual valuation",x.currentManualValuation()==null?"":x.currentManualValuation().toPlainString(),x.currency(),"","");
            appendRow(csv,"Investment",x.name()+" realized P/L",x.realizedProfitLoss().toPlainString(),x.currency(),"","");
            appendRow(csv,"Investment",x.name()+" unrealized P/L",x.unrealizedProfitLoss()==null?"":x.unrealizedProfitLoss().toPlainString(),x.currency(),"","");
        });
        var b=m.business();
        appendRow(csv,"Business","Revenue",b.revenue().toPlainString(),b.currency(),Long.toString(b.invoiceCount()),"");
        appendRow(csv,"Business","Receivables",b.receivables().toPlainString(),b.currency(),"","");
        appendRow(csv,"Business","Payables",b.payables().toPlainString(),b.currency(),"","");
        appendRow(csv,"Business","Paid invoices",b.paidInvoices().toPlainString(),b.currency(),"","");
        appendRow(csv,"Business","Unpaid invoices",b.unpaidInvoices().toPlainString(),b.currency(),"","");
        appendRow(csv,"Business","Overdue invoices",b.overdueInvoices().toPlainString(),b.currency(),"","");
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(new MediaType("text", "csv"));
        headers.setContentDisposition(ContentDisposition.attachment()
                .filename("cashflow-report-" + report.getStartDate() + "-to-" + report.getEndDate() + ".csv")
                .build());
        headers.set(HttpHeaders.CACHE_CONTROL, "no-store");
        return ResponseEntity.ok().headers(headers).body(csv.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8));
    }

    static void appendRow(StringBuilder csv, String... values) {
        for (int i = 0; i < values.length; i++) {
            if (i > 0) csv.append(',');
            String value = values[i] == null ? "" : values[i];
            String withoutLeadingSpace = value.stripLeading();
            boolean negativeNumber = withoutLeadingSpace.matches("-?(?:\\d+(?:\\.\\d*)?|\\.\\d+)");
            if (!negativeNumber && value.matches("(?is)^\\s*[=+@\\-].*")) value = "'" + value;
            // Quote every field and preserve embedded line breaks; double quotes
            // inside a field as required by CSV.
            csv.append('"').append(value.replace("\"", "\"\"")).append('"');
        }
        csv.append("\r\n");
    }
}
