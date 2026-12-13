package com.nowshath.llm.chatbot.repository;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.time.LocalDate;
import java.math.BigDecimal;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.jdbc.core.JdbcTemplate;

import com.nowshath.llm.chatbot.entity.FinancialReminder;
import com.nowshath.llm.chatbot.entity.ReminderCategory;
import com.nowshath.llm.chatbot.entity.ReminderStatus;

@ExtendWith(MockitoExtension.class)
class FinancialReminderRepositoryTest {
    @Mock JdbcTemplate jdbc;
    @InjectMocks FinancialReminderRepository repository;

    @Test void refreshIsIdempotentUpdatesChangedObligationAndPreservesReadAndTerminalState() {
        when(jdbc.update(anyString(), any(Object[].class))).thenReturn(1);
        FinancialReminder reminder = new FinancialReminder();
        reminder.setReminderId("generated-new-id");
        reminder.setUserId("user-1");
        reminder.setCategory(ReminderCategory.INVOICE);
        reminder.setReminderType("INVOICE_PAYMENT_DUE");
        reminder.setTitle("Invoice payment due");
        reminder.setDescription("Invoice I-1 awaits payment");
        reminder.setReferenceType("INVOICE");
        reminder.setReferenceId("invoice-1");
        reminder.setDueDate(LocalDate.of(2027, 1, 20));
        reminder.setAmount(new BigDecimal("125.00"));
        reminder.setCurrency("USD");
        reminder.setStatus(ReminderStatus.PENDING);
        reminder.setUniqueKey("INVOICE:invoice-1");

        assertEquals(1, repository.insertOrRefresh(reminder));
        ArgumentCaptor<String> sql = ArgumentCaptor.forClass(String.class);
        verify(jdbc).update(sql.capture(), any(Object[].class));
        String statement = sql.getValue();
        assertTrue(statement.contains("ON CONFLICT (user_id, unique_key) DO UPDATE"));
        assertTrue(statement.contains("due_date = EXCLUDED.due_date"));
        assertTrue(statement.contains("amount = EXCLUDED.amount"));
        assertTrue(statement.contains("WHERE financial_reminders.status = 'PENDING'"));
        assertFalse(statement.contains("read_at = EXCLUDED"));
        assertTrue(statement.contains("IS DISTINCT FROM"));
    }

    @Test void settlementUpdateIsUserScopedAndMarksReadWithoutDeleting() {
        when(jdbc.update(anyString(), any(Object[].class))).thenReturn(1);
        assertEquals(1, repository.completeAndMarkRead("r-1", "user-1"));
        ArgumentCaptor<String> sql = ArgumentCaptor.forClass(String.class);
        verify(jdbc).update(sql.capture(), any(Object[].class));
        assertTrue(sql.getValue().contains("SET status = 'COMPLETED'"));
        assertTrue(sql.getValue().contains("read_at = COALESCE(read_at, CURRENT_TIMESTAMP)"));
        assertTrue(sql.getValue().contains("WHERE reminder_id = ? AND user_id = ?"));
        assertFalse(sql.getValue().contains("DELETE"));
    }

    @Test void refreshExistingCannotInsertAndKeepsUserAndStableIdentityScope() {
        when(jdbc.update(anyString(), any(Object[].class))).thenReturn(1);
        FinancialReminder reminder = new FinancialReminder();
        reminder.setUserId("user-1");
        reminder.setUniqueKey("LOAN:installment-1");
        reminder.setCategory(ReminderCategory.LOAN);
        reminder.setReminderType("EMI_DUE");
        reminder.setTitle("Updated due date");
        reminder.setDescription("Updated obligation");
        reminder.setReferenceType("INSTALLMENT");
        reminder.setReferenceId("installment-1");
        reminder.setDueDate(LocalDate.of(2027, 2, 1));
        reminder.setAmount(new BigDecimal("80.00"));
        reminder.setCurrency("INR");

        assertEquals(1, repository.refreshExisting(reminder));
        ArgumentCaptor<String> sql = ArgumentCaptor.forClass(String.class);
        verify(jdbc).update(sql.capture(), any(Object[].class));
        assertTrue(sql.getValue().contains("UPDATE financial_reminders SET"));
        assertTrue(sql.getValue().contains("WHERE user_id = ? AND unique_key = ? AND status = 'PENDING'"));
        assertFalse(sql.getValue().contains("INSERT INTO"));
        assertFalse(sql.getValue().contains("read_at ="));
    }
}
