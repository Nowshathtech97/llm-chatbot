package com.nowshath.llm.chatbot.repository;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.mockito.invocation.Invocation;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.RowMapper;

import com.nowshath.llm.chatbot.dto.FinancialModuleReports.BusinessReport;

class FinancialModuleReportRepositoryTest {
    @Test
    @SuppressWarnings({"rawtypes", "unchecked"})
    void moduleQueriesKeepAccountingTypesCurrencyOwnershipAndInclusiveDatesStructured() {
        JdbcTemplate jdbc = mock(JdbcTemplate.class);
        doAnswer(inv -> List.of()).when(jdbc).query(anyString(), any(RowMapper.class), any(Object[].class));
        doAnswer(inv -> new BusinessReport("USD",BigDecimal.ZERO,BigDecimal.ZERO,BigDecimal.ZERO,
                BigDecimal.ZERO,BigDecimal.ZERO,BigDecimal.ZERO,BigDecimal.ZERO,0L))
                .when(jdbc).queryForObject(anyString(),any(RowMapper.class),any(Object[].class));

        LocalDate start=LocalDate.of(2026,2,2), end=LocalDate.of(2026,2,8);
        new FinancialModuleReportRepository(jdbc).report("authenticated-user","USD",start,end);

        List<Invocation> sqlCalls=org.mockito.Mockito.mockingDetails(jdbc).getInvocations().stream()
                .filter(i -> i.getMethod().getName().equals("query") || i.getMethod().getName().equals("queryForObject"))
                .toList();
        assertEquals(4,sqlCalls.size());
        List<String> sql=sqlCalls.stream().map(i -> (String)i.getArgument(0)).toList();
        for(String statement:sql){
            assertTrue(statement.contains("user_id=?"));
            assertTrue(statement.contains("currency=?"));
        }
        assertTrue(sql.get(0).contains("'PURCHASE','FEE','INTEREST'")
                && sql.get(0).contains("'REFUND','ADJUSTMENT') THEN -t.amount")
                && sql.get(0).contains("credit_card_payments"));
        assertTrue(sql.get(1).contains("principal_component") && sql.get(1).contains("interest_component"));
        assertTrue(sql.get(2).contains("'BUY','CONTRIBUTION'") && sql.get(2).contains("'SELL'")
                && sql.get(2).contains("current_value IS NOT NULL"));
        assertTrue(sql.get(3).contains("status NOT IN ('DRAFT','CANCELLED')")
                && !sql.get(3).contains("business_invoice_payments"));
        Object[] cardArgs=sqlCalls.get(0).getArguments();
        assertEquals(start,((java.sql.Date)cardArgs[2]).toLocalDate());
        assertEquals(end,((java.sql.Date)cardArgs[3]).toLocalDate());
        assertEquals("authenticated-user",cardArgs[10]);
        assertEquals("USD",cardArgs[11]);
    }
}
