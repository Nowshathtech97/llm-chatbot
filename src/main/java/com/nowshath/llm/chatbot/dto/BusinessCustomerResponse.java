
package com.nowshath.llm.chatbot.dto;

import com.nowshath.llm.chatbot.entity.BusinessCustomer;

/** A business customer as returned to the client. */
public class BusinessCustomerResponse {

    private String customerId;
    private String userId;
    private String name;
    private String companyName;
    private String email;
    private String phone;
    private String billingAddress;
    private String taxIdentifier;
    private String notes;
    private String createdAt;
    private String updatedAt;

    public BusinessCustomerResponse() {
    }

    public static BusinessCustomerResponse from(BusinessCustomer customer) {

        BusinessCustomerResponse response = new BusinessCustomerResponse();

        response.setCustomerId(customer.getCustomerId());
        response.setUserId(customer.getUserId());
        response.setName(customer.getName());
        response.setCompanyName(customer.getCompanyName());
        response.setEmail(customer.getEmail());
        response.setPhone(customer.getPhone());
        response.setBillingAddress(customer.getBillingAddress());
        response.setTaxIdentifier(customer.getTaxIdentifier());
        response.setNotes(customer.getNotes());
        response.setCreatedAt(customer.getCreatedAt() != null
                ? customer.getCreatedAt().toString()
                : null);
        response.setUpdatedAt(customer.getUpdatedAt() != null
                ? customer.getUpdatedAt().toString()
                : null);

        return response;
    }

    public String getCustomerId() {
        return customerId;
    }

    public void setCustomerId(String customerId) {
        this.customerId = customerId;
    }

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getCompanyName() {
        return companyName;
    }

    public void setCompanyName(String companyName) {
        this.companyName = companyName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getBillingAddress() {
        return billingAddress;
    }

    public void setBillingAddress(String billingAddress) {
        this.billingAddress = billingAddress;
    }

    public String getTaxIdentifier() {
        return taxIdentifier;
    }

    public void setTaxIdentifier(String taxIdentifier) {
        this.taxIdentifier = taxIdentifier;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public String getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(String createdAt) {
        this.createdAt = createdAt;
    }

    public String getUpdatedAt() {
        return updatedAt;
    }

    public void setUpdatedAt(String updatedAt) {
        this.updatedAt = updatedAt;
    }
}
