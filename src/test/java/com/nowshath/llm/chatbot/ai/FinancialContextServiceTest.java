package com.nowshath.llm.chatbot.ai;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import com.nowshath.llm.chatbot.dto.*;
import com.nowshath.llm.chatbot.entity.AccountType;
import com.nowshath.llm.chatbot.entity.Transaction;
import com.nowshath.llm.chatbot.entity.TransactionType;
import com.nowshath.llm.chatbot.repository.TransactionFilter;
import com.nowshath.llm.chatbot.repository.TransactionRepository;
import com.nowshath.llm.chatbot.service.*;

@ExtendWith(MockitoExtension.class)
class FinancialContextServiceTest {
    @Mock FinancialProfileService profiles;
    @Mock AnalyticsService analytics;
    @Mock CreditCardService cards;
    @Mock LoanService loans;
    @Mock InvestmentService investments;
    @Mock BusinessInvoiceService invoices;
    @Mock BusinessBillService bills;
    @Mock ReminderService reminders;
    @Mock SavingsGoalService savings;
    @Mock TransactionRepository transactions;
    @InjectMocks FinancialContextService contextService;

    private FinancialProfileResponse profile(AccountType type) {
        var p=new FinancialProfileResponse(); p.setAccountType(type); p.setDefaultCurrency("USD"); return p;
    }

    private void base(AccountType type) {
        when(profiles.getProfile("u1")).thenReturn(profile(type));
        var a=new AnalyticsOverviewResponse(); a.setTotals(new CurrencyTotal("USD",BigDecimal.ZERO,BigDecimal.ZERO,BigDecimal.ZERO,0));
        a.setExpenseByCategory(List.of());
        when(analytics.overview(eq("u1"),eq("USD"),any(),any(),eq(20))).thenReturn(a);
        var cc=new CreditCardOverviewResponse(); cc.setCurrency("USD"); when(cards.overview("u1")).thenReturn(cc);
        var loan=new LoanOverviewResponse(); loan.setCurrency("USD"); when(loans.overview("u1")).thenReturn(loan);
        var inv=new InvestmentOverviewResponse(); inv.setCurrency("USD"); when(investments.overview("u1")).thenReturn(inv);
        when(savings.list("u1","USD")).thenReturn(new SavingsPlannerResponse("USD",List.of(),null,0,0,0,false));
        lenient().when(transactions.find(eq("u1"),any(TransactionFilter.class),anyString(),anyInt(),anyInt())).thenReturn(List.of());
        var reminder=new ReminderSummaryResponse(); when(reminders.summary("u1")).thenReturn(reminder);
    }

    @Test
    void scopesContextToUserAndDefaultCurrencyAndLabelsEmptyHistory() {
        base(AccountType.PERSONAL);
        String text=contextService.buildContext("u1");
        assertTrue(text.contains("Current month cash flow"));
        assertTrue(text.contains("No recorded transactions for this month"));
        assertTrue(text.contains("insufficient eligible transaction history"));
        verify(analytics).overview(eq("u1"),eq("USD"),any(),any(),eq(20));
        verify(savings).list("u1","USD");
        var filter=org.mockito.ArgumentCaptor.forClass(TransactionFilter.class);
        verify(transactions).find(eq("u1"),filter.capture(),anyString(),eq(2000),eq(0));
        assertEquals("USD",filter.getValue().getCurrency());
        verifyNoInteractions(invoices,bills);
    }

    @Test
    void includesSavingsEstimateOnlyWhenHistoryIsReliable() {
        base(AccountType.PERSONAL);
        when(savings.list("u1","USD")).thenReturn(new SavingsPlannerResponse("USD",List.of(),new BigDecimal("250.00"),90,15,9,true));
        String text=contextService.buildContext("u1");
        assertTrue(text.contains("Estimated monthly savings capacity: 250.00 USD"));
        assertTrue(text.contains("not a bank balance"));
    }

    @Test
    void separatesLoanPrincipalAndInterestAndCardSettlementMeaning() {
        base(AccountType.PERSONAL);
        var cc=new CreditCardOverviewResponse(); cc.setCurrency("USD"); cc.setCardCount(1); when(cards.overview("u1")).thenReturn(cc);
        var loan=new LoanOverviewResponse(); loan.setCurrency("USD"); loan.setLoanCount(1);
        loan.setTotalPrincipalPaid(new BigDecimal("800.00")); loan.setTotalInterestPaid(new BigDecimal("120.00"));
        when(loans.overview("u1")).thenReturn(loan);
        String text=contextService.buildContext("u1");
        assertTrue(text.contains("Card payments settle card liabilities; they are not new expenses"));
        assertTrue(text.contains("Principal paid: 800.00 USD"));
        assertTrue(text.contains("Interest paid: 120.00 USD"));
    }

    @Test
    void missingManualInvestmentValuationIsUnavailable() {
        base(AccountType.PERSONAL);
        var holding=new InvestmentResponse(); holding.setName("Fund"); holding.setCurrency("USD");
        holding.setCurrentValue(null); holding.setValuationSource(null);
        var overview=new InvestmentOverviewResponse(); overview.setCurrency("USD"); overview.setInvestmentCount(1);
        overview.setTotalInvested(BigDecimal.TEN); overview.setTotalRealizedPnl(BigDecimal.ZERO); overview.setInvestments(List.of(holding));
        when(investments.overview("u1")).thenReturn(overview);
        String text=contextService.buildContext("u1");
        assertTrue(text.contains("Fund valuation: unavailable"));
        assertTrue(text.contains("Total manually valued portfolio: unavailable"));
        assertTrue(text.contains("Unrealised P&L from manual valuations: unavailable"));
    }

    @Test
    void businessInvoicesAreIncludedOnlyForBusinessProfiles() {
        base(AccountType.PERSONAL);
        contextService.buildContext("u1");
        verifyNoInteractions(invoices,bills);

        base(AccountType.BUSINESS);
        when(invoices.receivablesOverview("u1")).thenReturn(new ReceivablesOverviewResponse());
        when(bills.payablesOverview("u1")).thenReturn(new PayablesOverviewResponse());
        String text=contextService.buildContext("u1");
        assertTrue(text.contains("[Receivables]"));
        assertTrue(text.contains("[Payables]"));
        verify(invoices).receivablesOverview("u1");
        verify(bills).payablesOverview("u1");
    }

    @Test
    void recurringAndUnusualSpendingAreClearlyLabeledDeterministicCandidates() {
        base(AccountType.PERSONAL);
        var rows=new java.util.ArrayList<Transaction>();
        var current=java.time.YearMonth.now();
        rows.add(expense("Streaming", "35", current.minusMonths(5).atDay(5)));
        rows.add(expense("Streaming", "35", current.minusMonths(3).atDay(5)));
        rows.add(expense("Streaming", "35", current.minusMonths(1).atDay(5)));
        for(int i=1;i<=5;i++) rows.add(expense("Utilities","10",current.minusMonths(i).atDay(10)));
        rows.add(expense("Utilities","100",current.atDay(2)));
        when(transactions.find(eq("u1"),any(TransactionFilter.class),anyString(),anyInt(),anyInt())).thenReturn(rows);

        String text=contextService.buildContext("u1");
        assertTrue(text.contains("Streaming 35.00 (recorded in 3 months)"));
        assertTrue(text.contains("not confirmed subscriptions"));
        assertTrue(text.contains("Utilities on " + current.atDay(2)));
        assertTrue(text.contains("over 3x category median"));
    }

    private Transaction expense(String category,String amount,java.time.LocalDate date) {
        var t=new Transaction(); t.setTransactionType(TransactionType.EXPENSE);
        t.setAmount(new BigDecimal(amount)); t.setCurrency("USD"); t.setCategory(category); t.setTransactionDate(date);
        return t;
    }
}
