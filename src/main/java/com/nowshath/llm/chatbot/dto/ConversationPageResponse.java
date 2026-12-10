
package com.nowshath.llm.chatbot.dto;

import java.util.List;

public class ConversationPageResponse {

    private List<ConversationSummary> conversations;

    private int page;

    private int size;

    private long totalElements;

    private int totalPages;

    public ConversationPageResponse() {
    }

    public ConversationPageResponse(
            List<ConversationSummary> conversations,
            int page,
            int size,
            long totalElements,
            int totalPages) {

        this.conversations = conversations;
        this.page = page;
        this.size = size;
        this.totalElements = totalElements;
        this.totalPages = totalPages;
    }

    public List<ConversationSummary> getConversations() {
        return conversations;
    }

    public void setConversations(
            List<ConversationSummary> conversations) {
        this.conversations = conversations;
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
