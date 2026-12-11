
package com.nowshath.llm.chatbot.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/** Request body for creating or editing a business customer. */
public class BusinessCustomerRequest {

    @NotBlank(message = "Customer name is required")
    @Size(max = 120, message = "Customer name cannot exceed 120 characters")
    private String name;

    @Size(max = 160, message = "Company name cannot exceed 160 characters")
    private String companyName;

    @Size(max = 255, message = "Email cannot exceed 255 characters")
    private String email;

    @Size(max = 40, message = "Phone cannot exceed 40 characters")
    private String phone;

    @Size(max = 2000, message = "Billing address cannot exceed 2000 characters")
    private String billingAddress;

    @Size(max = 60, message = "Tax identifier cannot exceed 60 characters")
    private String taxIdentifier;

    @Size(max = 1000, message = "Notes cannot exceed 1000 characters")
    private String notes;

    public BusinessCustomerRequest() {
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
}
