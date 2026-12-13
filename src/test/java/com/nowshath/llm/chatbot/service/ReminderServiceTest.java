package com.nowshath.llm.chatbot.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.ArgumentCaptor;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.web.server.ResponseStatusException;

import com.nowshath.llm.chatbot.dto.ReminderPreferences;
import com.nowshath.llm.chatbot.dto.FinancialProfileResponse;
import com.nowshath.llm.chatbot.dto.ReceivablesOverviewResponse;
import com.nowshath.llm.chatbot.dto.PayablesOverviewResponse;
import com.nowshath.llm.chatbot.dto.CreditCardOverviewResponse;
import com.nowshath.llm.chatbot.dto.CreditCardStatementResponse;
import com.nowshath.llm.chatbot.dto.CreditCardResponse;
import com.nowshath.llm.chatbot.dto.LoanOverviewResponse;
import com.nowshath.llm.chatbot.dto.LoanResponse;
import com.nowshath.llm.chatbot.dto.LoanInstallmentResponse;
import com.nowshath.llm.chatbot.dto.ReceivablesOverviewResponse;
import com.nowshath.llm.chatbot.dto.InvoiceResponse;
import com.nowshath.llm.chatbot.dto.BusinessBillResponse;
import com.nowshath.llm.chatbot.dto.SavingsGoalResponse;
import com.nowshath.llm.chatbot.dto.SavingsPlannerResponse;
import com.nowshath.llm.chatbot.entity.AccountType;
import com.nowshath.llm.chatbot.entity.CreditCardStatement;
import com.nowshath.llm.chatbot.entity.StatementStatus;
import com.nowshath.llm.chatbot.entity.LoanInstallment;
import com.nowshath.llm.chatbot.entity.InstallmentStatus;
import com.nowshath.llm.chatbot.entity.BusinessInvoice;
import com.nowshath.llm.chatbot.entity.InvoiceStatus;
import com.nowshath.llm.chatbot.entity.BillStatus;
import com.nowshath.llm.chatbot.entity.FinancialReminder;
import com.nowshath.llm.chatbot.entity.ReminderCategory;
import com.nowshath.llm.chatbot.entity.ReminderStatus;
import com.nowshath.llm.chatbot.repository.FinancialReminderRepository;
import com.nowshath.llm.chatbot.repository.ReminderPreferencesRepository;
import com.nowshath.llm.chatbot.repository.CreditCardRepository;
import com.nowshath.llm.chatbot.repository.LoanRepository;
import com.nowshath.llm.chatbot.repository.BusinessInvoiceRepository;
import com.nowshath.llm.chatbot.repository.BusinessBillRepository;
import com.nowshath.llm.chatbot.repository.SavingsGoalRepository;
import com.nowshath.llm.chatbot.repository.InvestmentRepository;

@ExtendWith(MockitoExtension.class)
class ReminderServiceTest {
    @Mock FinancialReminderRepository reminders;
    @Mock CreditCardService cards;
    @Mock LoanService loans;
    @Mock InvestmentService investments;
    @Mock BusinessInvoiceService invoices;
    @Mock BusinessBillService bills;
    @Mock ReminderPreferencesRepository preferences;
    @Mock FinancialProfileService profiles;
    @Mock SavingsGoalService goals;
    @Mock CreditCardRepository cardRows;
    @Mock LoanRepository loanRows;
    @Mock BusinessInvoiceRepository invoiceRows;
    @Mock BusinessBillRepository billRows;
    @Mock SavingsGoalRepository goalRows;
    @Mock InvestmentRepository investmentRows;
    ReminderService service;

    @BeforeEach void setUp() {
        service = new ReminderService(reminders, cards, loans, investments, invoices, bills,
                preferences, profiles, goals, cardRows, loanRows, invoiceRows, billRows, goalRows, investmentRows);
    }

    @Test void filtersAreScopedToRequestedUserAndHandleCategoryAndDueState() {
        stubPersonalProfile();
        FinancialReminder overdue = reminder("a", ReminderCategory.LOAN, LocalDate.now().minusDays(1));
        FinancialReminder upcoming = reminder("b", ReminderCategory.CREDIT_CARD, LocalDate.now().plusDays(1));
        when(reminders.findByUser("user-a")).thenReturn(List.of(overdue, upcoming));

        assertEquals(List.of("a"), service.list("user-a", null, null, "overdue")
                .stream().map(r -> r.getReminderId()).toList());
        assertEquals(List.of("b"), service.list("user-a", ReminderStatus.PENDING,
                ReminderCategory.CREDIT_CARD, "upcoming").stream().map(r -> r.getReminderId()).toList());
        verify(reminders, times(2)).findByUser("user-a");
    }

    @Test void rejectsInvalidLeadTimeAndPersistsValidUserPreference() {
        assertThrows(ResponseStatusException.class, () -> service.savePreferences("user-a",
                new ReminderPreferences(true, true, true, true, true, 91)));
        ReminderPreferences value = new ReminderPreferences(false, true, false, true, false, 14);
        stubPersonalProfile();
        assertSame(value, service.savePreferences("user-a", value));
        verify(preferences).save("user-a", value);
    }

    @Test void markReadUsesUserScopedRepositoryAndReturnsUpdatedReminder() {
        stubPersonalProfile();
        FinancialReminder reminder = reminder("r1", ReminderCategory.LOAN, LocalDate.now());
        when(reminders.markRead("r1", "user-a")).thenReturn(1);
        when(reminders.findByIdAndUser("r1", "user-a")).thenReturn(Optional.of(reminder));
        assertEquals("r1", service.markRead("user-a", "r1").getReminderId());
        verify(reminders).markRead("r1", "user-a");
    }

    @Test void markReadCannotReturnAnotherUsersReminder() {
        assertThrows(ResponseStatusException.class, () -> service.markRead("user-a", "r1"));
        verify(reminders).findByIdAndUser("r1", "user-a");
        verify(reminders, never()).markRead("r1", "user-a");
    }

    @Test void businessReceivablesAndPayablesAreGeneratedOnlyForBusinessProfiles() {
        when(preferences.find("user-a")).thenReturn(new ReminderPreferences(false, false, true, false, false, 7));
        FinancialProfileResponse personal = new FinancialProfileResponse();
        personal.setAccountType(AccountType.PERSONAL);
        when(profiles.getProfile("user-a")).thenReturn(personal);
        service.generate("user-a");
        verifyNoInteractions(invoices, bills);

        FinancialProfileResponse business = new FinancialProfileResponse();
        business.setAccountType(AccountType.BUSINESS);
        when(profiles.getProfile("user-a")).thenReturn(business);
        when(invoices.receivablesOverview("user-a")).thenReturn(new ReceivablesOverviewResponse());
        when(bills.payablesOverview("user-a")).thenReturn(new PayablesOverviewResponse());
        service.generate("user-a");
        verify(invoices).receivablesOverview("user-a");
        verify(bills).payablesOverview("user-a");
    }

    @Test void personalProfileCannotSeeBusinessRowsOrCounts() {
        stubPersonalProfile();
        FinancialReminder invoice = reminder("i1", ReminderCategory.INVOICE, LocalDate.now());
        FinancialReminder bill = reminder("b1", ReminderCategory.BILL, LocalDate.now());
        FinancialReminder loan = reminder("l1", ReminderCategory.LOAN, LocalDate.now());
        when(reminders.findByUser("user-a")).thenReturn(List.of(invoice, bill, loan));
        when(reminders.findByUserAndStatus("user-a", ReminderStatus.PENDING)).thenReturn(List.of(invoice, bill, loan));

        assertEquals(List.of("l1"), service.list("user-a").stream().map(r -> r.getReminderId()).toList());
        assertEquals(1, service.summary("user-a").getTotalPending());
    }

    @Test void personalProfileCannotReadCompleteDismissOrDeleteBusinessReminder() {
        stubPersonalProfile();
        FinancialReminder invoice = reminder("i1", ReminderCategory.INVOICE, LocalDate.now());
        when(reminders.findByIdAndUser("i1", "user-a")).thenReturn(Optional.of(invoice));
        assertThrows(ResponseStatusException.class, () -> service.markRead("user-a", "i1"));
        assertThrows(ResponseStatusException.class, () -> service.complete("user-a", "i1"));
        assertThrows(ResponseStatusException.class, () -> service.dismiss("user-a", "i1"));
        assertThrows(ResponseStatusException.class, () -> service.delete("user-a", "i1"));
        verify(reminders, never()).markRead(anyString(), anyString());
        verify(reminders, never()).updateStatus(anyString(), anyString(), any());
        verify(reminders, never()).deleteByIdAndUser(anyString(), anyString());
    }

    @Test void businessProfileRetainsVisibilityAndCanDismiss() {
        FinancialProfileResponse business = new FinancialProfileResponse();
        business.setAccountType(AccountType.BUSINESS);
        when(profiles.getProfile("user-a")).thenReturn(business);
        FinancialReminder bill = reminder("b1", ReminderCategory.BILL, LocalDate.now());
        when(reminders.findByUser("user-a")).thenReturn(List.of(bill));
        when(reminders.findByIdAndUser("b1", "user-a")).thenReturn(Optional.of(bill));
        when(reminders.updateStatus("b1", "user-a", ReminderStatus.DISMISSED)).thenReturn(1);

        assertEquals(1, service.list("user-a").size());
        assertEquals(ReminderCategory.BILL, service.dismiss("user-a", "b1").getCategory());
    }

    @Test void movedLaterObligationRefreshesExistingButDoesNotCreateNewReminder() {
        stubPersonalProfile();
        when(preferences.find("user-a"))
                .thenReturn(new ReminderPreferences(false, true, false, false, false, 0));
        com.nowshath.llm.chatbot.dto.LoanOverviewResponse overview =
                new com.nowshath.llm.chatbot.dto.LoanOverviewResponse();
        com.nowshath.llm.chatbot.dto.LoanResponse loan =
                new com.nowshath.llm.chatbot.dto.LoanResponse();
        loan.setLoanId("loan-1");
        loan.setCurrency("INR");
        overview.setLoans(List.of(loan));
        com.nowshath.llm.chatbot.dto.LoanInstallmentResponse installment =
                new com.nowshath.llm.chatbot.dto.LoanInstallmentResponse();
        installment.setInstallmentId("installment-1");
        installment.setLoanId("loan-1");
        installment.setDueDate(LocalDate.now().plusDays(30));
        installment.setRemainingAmount(new java.math.BigDecimal("100.00"));
        overview.setUpcomingInstallments(List.of(installment));
        when(loans.overview("user-a")).thenReturn(overview);
        when(reminders.findByUserAndStatus("user-a", ReminderStatus.PENDING))
                .thenReturn(List.of());

        assertTrue(service.generate("user-a").isEmpty());
        verify(reminders).refreshExisting(argThat(r ->
                r.getUniqueKey().equals("LOAN:installment-1")
                        && r.getDueDate().equals(LocalDate.now().plusDays(30))));
        verify(reminders, never()).insertOrRefresh(any());
    }

    @Test void personalProfileCannotEnableBusinessPreference() {
        stubPersonalProfile();
        when(preferences.find("user-a")).thenReturn(ReminderPreferences.defaults());
        assertThrows(ResponseStatusException.class, () -> service.savePreferences("user-a",
                new ReminderPreferences(true, true, true, true, true, 7)));
        verify(preferences, never()).save(anyString(), any());
        assertFalse(service.preferences("user-a").business());
    }

    @Test void paidCreditCardStatementIsCompletedAndMarkedRead() {
        stubPersonalProfile();
        ReminderPreferences off = new ReminderPreferences(false, false, false, false, false, 7);
        when(preferences.find("user-a")).thenReturn(off);
        FinancialReminder r = reminder("cc1", ReminderCategory.CREDIT_CARD, LocalDate.now());
        r.setReferenceType("CREDIT_CARD_STATEMENT"); r.setReferenceId("s1");
        when(reminders.findByUserAndStatus("user-a", ReminderStatus.PENDING)).thenReturn(List.of(r));
        CreditCardStatement statement = new CreditCardStatement();
        statement.setClosingBalance(new java.math.BigDecimal("100"));
        statement.setAmountPaid(new java.math.BigDecimal("100"));
        statement.setStatus(StatementStatus.FULLY_PAID);
        when(cardRows.findStatementByIdAndUser("s1", "user-a")).thenReturn(Optional.of(statement));

        service.generate("user-a");
        verify(reminders).completeAndMarkRead("cc1", "user-a");
    }

    @Test void paidEmiIsCompletedButMissingSourceIsNotAssumedPaid() {
        stubPersonalProfile();
        ReminderPreferences off = new ReminderPreferences(false, false, false, false, false, 7);
        when(preferences.find("user-a")).thenReturn(off);
        FinancialReminder paid = reminder("loan1", ReminderCategory.LOAN, LocalDate.now());
        paid.setReferenceId("installment-1");
        FinancialReminder missing = reminder("loan-missing", ReminderCategory.LOAN, LocalDate.now());
        missing.setReferenceId("missing");
        when(reminders.findByUserAndStatus("user-a", ReminderStatus.PENDING)).thenReturn(List.of(paid, missing));
        LoanInstallment installment = new LoanInstallment();
        installment.setLoanId("loan-id"); installment.setTotalAmount(new java.math.BigDecimal("100"));
        installment.setAmountPaid(new java.math.BigDecimal("100")); installment.setStatus(InstallmentStatus.PAID);
        when(loanRows.findInstallmentByIdAndUser("installment-1", "user-a")).thenReturn(Optional.of(installment));
        when(loanRows.findLoanByIdAndUser("loan-id", "user-a")).thenReturn(Optional.empty());
        when(loanRows.findInstallmentByIdAndUser("missing", "user-a")).thenReturn(Optional.empty());

        service.generate("user-a");
        verify(reminders).completeAndMarkRead("loan1", "user-a");
        verify(reminders, never()).completeAndMarkRead("loan-missing", "user-a");
    }

    @Test void cancelledInvoiceIsCompletedWithoutDeletingIt() {
        ReminderPreferences off = new ReminderPreferences(false, false, true, false, false, 7);
        when(preferences.find("user-a")).thenReturn(off);
        FinancialProfileResponse business = new FinancialProfileResponse(); business.setAccountType(AccountType.BUSINESS);
        when(profiles.getProfile("user-a")).thenReturn(business);
        FinancialReminder r = reminder("inv1", ReminderCategory.INVOICE, LocalDate.now()); r.setReferenceId("invoice-1");
        when(reminders.findByUserAndStatus("user-a", ReminderStatus.PENDING)).thenReturn(List.of(r));
        BusinessInvoice invoice = new BusinessInvoice(); invoice.setStatus(InvoiceStatus.CANCELLED);
        when(invoiceRows.findInvoiceByIdAndUser("invoice-1", "user-a")).thenReturn(Optional.of(invoice));
        when(invoices.receivablesOverview("user-a")).thenReturn(new ReceivablesOverviewResponse());
        when(bills.payablesOverview("user-a")).thenReturn(new PayablesOverviewResponse());

        service.generate("user-a");
        verify(reminders).completeAndMarkRead("inv1", "user-a");
        verify(reminders, never()).deleteByIdAndUser("inv1", "user-a");
    }

    @Test void creditCardUpcomingOverduePaidAndCurrencyCasesUseStatementIdentity() {
        stubPersonalProfile();
        when(preferences.find("user-a")).thenReturn(new ReminderPreferences(true, false, false, false, false, 90));
        CreditCardOverviewResponse overview = new CreditCardOverviewResponse();
        overview.setUpcomingBills(List.of(statement("s-up", LocalDate.now().plusDays(90), "USD", "12.00"),
                statement("s-paid", LocalDate.now().plusDays(1), "USD", "0.00"),
                statement("s-late-window", LocalDate.now().plusDays(91), "USD", "5.00")));
        overview.setOverdueBills(List.of(statement("s-overdue", LocalDate.now().minusDays(2), "EUR", "8.00")));
        when(cards.overview("user-a")).thenReturn(overview);
        when(reminders.insertOrRefresh(any(FinancialReminder.class))).thenReturn(1);

        List<com.nowshath.llm.chatbot.dto.ReminderResponse> created = service.generate("user-a");

        assertEquals(2, created.size());
        assertTrue(created.stream().anyMatch(r -> "s-up".equals(r.getReferenceId()) && "USD".equals(r.getCurrency())));
        assertTrue(created.stream().anyMatch(r -> "s-overdue".equals(r.getReferenceId()) && "EUR".equals(r.getCurrency())));
        assertTrue(created.stream().noneMatch(r -> "s-paid".equals(r.getReferenceId()) || "s-late-window".equals(r.getReferenceId())));
        assertTrue(created.stream().anyMatch(r -> r.getUniqueKey().equals("CREDIT_CARD:s-up")));
    }

    @Test void leadTimeZeroIncludesTodayAndLeadTimeNinetyIncludesBoundaryOnly() {
        stubPersonalProfile();
        when(preferences.find("user-a")).thenReturn(new ReminderPreferences(true, false, false, false, false, 0));
        CreditCardOverviewResponse overview = new CreditCardOverviewResponse();
        overview.setUpcomingBills(List.of(statement("today", LocalDate.now(), "INR", "1"),
                statement("tomorrow", LocalDate.now().plusDays(1), "INR", "2")));
        when(cards.overview("user-a")).thenReturn(overview);
        when(reminders.insertOrRefresh(any(FinancialReminder.class))).thenReturn(1);
        assertEquals(List.of("today"), service.generate("user-a").stream().map(r -> r.getReferenceId()).toList());
    }

    @Test void changedStatementAmountAndDueDateRefreshSameObligationKey() {
        stubPersonalProfile();
        when(preferences.find("user-a")).thenReturn(new ReminderPreferences(true, false, false, false, false, 90));
        CreditCardOverviewResponse first = new CreditCardOverviewResponse();
        first.setUpcomingBills(List.of(statement("statement-1", LocalDate.now().plusDays(3), "INR", "100")));
        CreditCardOverviewResponse changed = new CreditCardOverviewResponse();
        changed.setUpcomingBills(List.of(statement("statement-1", LocalDate.now().plusDays(5), "INR", "75")));
        when(cards.overview("user-a")).thenReturn(first, changed);
        when(reminders.insertOrRefresh(any(FinancialReminder.class))).thenReturn(1, 1);

        service.generate("user-a");
        service.generate("user-a");

        ArgumentCaptor<FinancialReminder> captor = ArgumentCaptor.forClass(FinancialReminder.class);
        verify(reminders, times(2)).insertOrRefresh(captor.capture());
        FinancialReminder initial = captor.getAllValues().get(0);
        FinancialReminder refreshed = captor.getAllValues().get(1);
        assertEquals(initial.getUniqueKey(), refreshed.getUniqueKey());
        assertEquals("statement-1", refreshed.getReferenceId());
        assertEquals(LocalDate.now().plusDays(5), refreshed.getDueDate());
        assertEquals(new java.math.BigDecimal("75.00"), refreshed.getAmount());
    }

    @Test void loanGeneratorUsesUnpaidUpcomingAndOverdueInstallments() {
        stubPersonalProfile();
        when(preferences.find("user-a")).thenReturn(new ReminderPreferences(false, true, false, false, false, 7));
        LoanOverviewResponse overview = new LoanOverviewResponse();
        LoanResponse loan = new LoanResponse(); loan.setLoanId("loan-1"); loan.setCurrency("INR");
        overview.setLoans(List.of(loan));
        overview.setUpcomingInstallments(List.of(installment("emi-up", LocalDate.now().plusDays(3), "50"),
                installment("emi-paid", LocalDate.now().plusDays(2), "0")));
        overview.setOverdueInstallments(List.of(installment("emi-over", LocalDate.now().minusDays(1), "30")));
        when(loans.overview("user-a")).thenReturn(overview);
        when(reminders.insertOrRefresh(any(FinancialReminder.class))).thenReturn(1);

        var result = service.generate("user-a");
        assertEquals(2, result.size());
        assertTrue(result.stream().anyMatch(r -> "emi-up".equals(r.getReferenceId())));
        assertTrue(result.stream().anyMatch(r -> "emi-over".equals(r.getReferenceId())));
        assertTrue(result.stream().noneMatch(r -> "emi-paid".equals(r.getReferenceId())));
    }

    @Test void businessGeneratorFiltersDraftCancelledAndPaidButKeepsReceivablesAndPayables() {
        FinancialProfileResponse business = new FinancialProfileResponse(); business.setAccountType(AccountType.BUSINESS);
        when(profiles.getProfile("user-a")).thenReturn(business);
        when(preferences.find("user-a")).thenReturn(new ReminderPreferences(false, false, true, false, false, 90));
        InvoiceResponse upcoming = invoice("invoice-up", InvoiceStatus.ISSUED, LocalDate.now().plusDays(2), "25");
        InvoiceResponse overdue = invoice("invoice-over", InvoiceStatus.OVERDUE, LocalDate.now().minusDays(2), "30");
        when(invoices.receivablesOverview("user-a")).thenReturn(receivables(List.of(upcoming, overdue,
                invoice("paid", InvoiceStatus.PAID, LocalDate.now(), "0"),
                invoice("draft", InvoiceStatus.DRAFT, LocalDate.now(), "10"),
                invoice("cancel", InvoiceStatus.CANCELLED, LocalDate.now(), "10"))));
        BusinessBillResponse due = bill("bill-up", BillStatus.UNPAID, LocalDate.now().plusDays(2), "9");
        BusinessBillResponse paid = bill("bill-paid", BillStatus.PAID, LocalDate.now(), "0");
        PayablesOverviewResponse payables = new PayablesOverviewResponse(); payables.setBills(List.of(due, paid));
        when(bills.payablesOverview("user-a")).thenReturn(payables);
        when(reminders.insertOrRefresh(any(FinancialReminder.class))).thenReturn(1);

        var result = service.generate("user-a");
        assertEquals(3, result.size());
        assertTrue(result.stream().anyMatch(r -> "invoice-up".equals(r.getReferenceId())));
        assertTrue(result.stream().anyMatch(r -> "invoice-over".equals(r.getReferenceId())));
        assertTrue(result.stream().anyMatch(r -> "bill-up".equals(r.getReferenceId())));
        assertTrue(result.stream().noneMatch(r -> List.of("paid", "draft", "cancel", "bill-paid").contains(r.getReferenceId())));
    }

    @Test void savingsRemindersRequireReliableOffTrackHistoryAndValidTargetDate() {
        stubPersonalProfile();
        when(preferences.find("user-a")).thenReturn(new ReminderPreferences(false, false, false, true, false, 90));
        LocalDate due = LocalDate.now().plusDays(3);
        SavingsGoalResponse offTrack = goal("off", due, "OFF_TRACK", true);
        SavingsGoalResponse insufficient = goal("thin", due, "INSUFFICIENT_HISTORY", false);
        SavingsGoalResponse completed = goal("done", null, "COMPLETED", false);
        SavingsGoalResponse missingTarget = goal("no-date", null, "ON_TRACK", true);
        when(goals.list("user-a", null)).thenReturn(new SavingsPlannerResponse("INR",
                List.of(offTrack, insufficient, completed, missingTarget), null, 0, 0, 0, false));
        when(reminders.insertOrRefresh(any(FinancialReminder.class))).thenReturn(1);

        var result = service.generate("user-a");
        assertTrue(result.stream().anyMatch(r -> "SAVINGS_GOAL_OFF_TRACK".equals(r.getReminderType()) && "off".equals(r.getReferenceId())));
        assertTrue(result.stream().anyMatch(r -> "SAVINGS_GOAL_COMPLETED".equals(r.getReminderType()) && "done".equals(r.getReferenceId())));
        assertTrue(result.stream().anyMatch(r -> "SAVINGS_GOAL_TARGET_DATE".equals(r.getReminderType()) && "thin".equals(r.getReferenceId())));
        assertTrue(result.stream().noneMatch(r -> "no-date".equals(r.getReferenceId())));
        assertTrue(result.stream().noneMatch(r -> "SAVINGS_GOAL_OFF_TRACK".equals(r.getReminderType()) && "thin".equals(r.getReferenceId())));
    }

    @Test void disabledCategoriesAreNotQueriedAndRepeatedGenerationUsesStableKeys() {
        stubPersonalProfile();
        when(preferences.find("user-a")).thenReturn(new ReminderPreferences(false, false, false, false, false, 7));
        service.generate("user-a");
        verifyNoInteractions(cards, loans, invoices, bills, investments, goals);

        when(preferences.find("user-a")).thenReturn(new ReminderPreferences(true, false, false, false, false, 7));
        CreditCardOverviewResponse overview = new CreditCardOverviewResponse();
        overview.setUpcomingBills(List.of(statement("stable-statement", LocalDate.now().plusDays(1), "INR", "12")));
        when(cards.overview("user-a")).thenReturn(overview);
        when(reminders.insertOrRefresh(any(FinancialReminder.class))).thenReturn(1, 0);
        service.generate("user-a");
        service.generate("user-a");
        ArgumentCaptor<FinancialReminder> captor = ArgumentCaptor.forClass(FinancialReminder.class);
        verify(reminders, times(2)).insertOrRefresh(captor.capture());
        assertEquals("CREDIT_CARD:stable-statement", captor.getAllValues().get(0).getUniqueKey());
        assertEquals(captor.getAllValues().get(0).getUniqueKey(), captor.getAllValues().get(1).getUniqueKey());
    }

    private CreditCardStatementResponse statement(String id, LocalDate due, String currency, String remaining) {
        CreditCardStatementResponse r = new CreditCardStatementResponse();
        r.setStatementId(id); r.setCardId("card-1"); r.setDueDate(due.toString());
        r.setCurrency(currency); r.setRemainingDue(new java.math.BigDecimal(remaining));
        r.setMinimumDue(new java.math.BigDecimal(remaining));
        return r;
    }

    private LoanInstallmentResponse installment(String id, LocalDate due, String remaining) {
        LoanInstallmentResponse r = new LoanInstallmentResponse();
        r.setInstallmentId(id); r.setLoanId("loan-1"); r.setDueDate(due);
        r.setRemainingAmount(new java.math.BigDecimal(remaining));
        r.setLoanName("Home loan");
        return r;
    }

    private InvoiceResponse invoice(String id, InvoiceStatus status, LocalDate due, String balance) {
        InvoiceResponse r = new InvoiceResponse(); r.setInvoiceId(id); r.setInvoiceNumber(id);
        r.setStatus(status); r.setDueDate(due); r.setBalanceDue(new java.math.BigDecimal(balance)); r.setCurrency("USD");
        return r;
    }

    private ReceivablesOverviewResponse receivables(List<InvoiceResponse> invoices) {
        ReceivablesOverviewResponse r = new ReceivablesOverviewResponse(); r.setInvoices(invoices); return r;
    }

    private BusinessBillResponse bill(String id, BillStatus status, LocalDate due, String balance) {
        BusinessBillResponse r = new BusinessBillResponse(); r.setBillId(id); r.setBillNumber(id);
        r.setStatus(status); r.setDueDate(due); r.setBalanceDue(new java.math.BigDecimal(balance)); r.setCurrency("USD");
        return r;
    }

    private SavingsGoalResponse goal(String id, LocalDate targetDate, String status, boolean reliable) {
        return new SavingsGoalResponse(id, id, new java.math.BigDecimal("100"), new java.math.BigDecimal("20"),
                new java.math.BigDecimal("80"), "INR", targetDate, new java.math.BigDecimal("20"),
                null, status, new java.math.BigDecimal("20"), new java.math.BigDecimal("10"), 90, reliable);
    }

    private FinancialReminder reminder(String id, ReminderCategory category, LocalDate due) {
        FinancialReminder r = new FinancialReminder();
        r.setReminderId(id); r.setUserId("user-a"); r.setCategory(category);
        r.setStatus(ReminderStatus.PENDING); r.setDueDate(due); r.setUniqueKey(id);
        return r;
    }

    private void stubPersonalProfile() {
        FinancialProfileResponse personal = new FinancialProfileResponse();
        personal.setAccountType(AccountType.PERSONAL);
        when(profiles.getProfile("user-a")).thenReturn(personal);
    }
}
