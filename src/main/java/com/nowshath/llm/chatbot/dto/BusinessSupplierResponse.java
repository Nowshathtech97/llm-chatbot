
package com.nowshath.llm.chatbot.dto;

import com.nowshath.llm.chatbot.entity.BusinessSupplier;

/** A business supplier as returned to the client. */
public class BusinessSupplierResponse {

    private String supplierId;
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

    public BusinessSupplierResponse() {
    }

    public static BusinessSupplierResponse from(BusinessSupplier supplier) {

        BusinessSupplierResponse response = new BusinessSupplierResponse();

        response.setSupplierId(supplier.getSupplierId());
        response.setUserId(supplier.getUserId());
        response.setName(supplier.getName());
        response.setCompanyName(supplier.getCompanyName());
        response.setEmail(supplier.getEmail());
        response.setPhone(supplier.getPhone());
        response.setBillingAddress(supplier.getBillingAddress());
        response.setTaxIdentifier(supplier.getTaxIdentifier());
        response.setNotes(supplier.getNotes());
        response.setCreatedAt(supplier.getCreatedAt() != null
                ? supplier.getCreatedAt().toString()
                : null);
        response.setUpdatedAt(supplier.getUpdatedAt() != null
                ? supplier.getUpdatedAt().toString()
                : null);

        return response;
    }

    public String getSupplierId() {
        return supplierId;
    }

    public void setSupplierId(String supplierId) {
        this.supplierId = supplierId;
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
