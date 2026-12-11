
package com.nowshath.llm.chatbot.dto;

import java.util.List;

/**
 * A page of transactions together with per-currency totals computed over the
 * full filtered result set (not just the current page).
 *
 * Totals are kept separate per currency: currencies are never summed together
 * without real exchange-rate data.
 */
public class TransactionPageResponse {

    private List<TransactionResponse> transactions;
    private List<CurrencyTotal> summaries;
    private int page;
    private int size;
    private long totalElements;
    private int totalPages;

    public TransactionPageResponse() {
    }

    public TransactionPageResponse(
            List<TransactionResponse> transactions,
            List<CurrencyTotal> summaries,
            int page,
            int size,
            long totalElements,
            int totalPages) {

        this.transactions = transactions;
        this.summaries = summaries;
        this.page = page;
        this.size = size;
        this.totalElements = totalElements;
        this.totalPages = totalPages;
    }

    public List<TransactionResponse> getTransactions() {
        return transactions;
    }

    public void setTransactions(List<TransactionResponse> transactions) {
        this.transactions = transactions;
    }

    public List<CurrencyTotal> getSummaries() {
        return summaries;
    }

    public void setSummaries(List<CurrencyTotal> summaries) {
        this.summaries = summaries;
    }

    public int getPage() {
        return page;
    }

    public void setPage(int page) {
        this.page = page;
    }

    public int getSize() {
        return size;
    }

    public void setSize(int size) {
        this.size = size;
    }

    public long getTotalElements() {
        return totalElements;
    }

    public void setTotalElements(long totalElements) {
        this.totalElements = totalElements;
    }

    public int getTotalPages() {
        return totalPages;
    }

    public void setTotalPages(int totalPages) {
        this.totalPages = totalPages;
    }
}
