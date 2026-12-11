
package com.nowshath.llm.chatbot.dto;

import com.nowshath.llm.chatbot.entity.AssetType;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** Request body for registering or editing an investment holding. */
public class InvestmentRequest {

    @NotBlank(message = "Name is required")
    @Size(max = 120, message = "Name cannot exceed 120 characters")
    private String name;

    @NotNull(message = "Asset type is required")
    private AssetType assetType;

    @Size(max = 120, message = "Platform cannot exceed 120 characters")
    private String platform;

    @Size(max = 40, message = "Symbol cannot exceed 40 characters")
    private String symbol;

    @Size(min = 3, max = 3,
          message = "Currency must be a 3-letter ISO 4217 code")
    private String currency;

    @Size(max = 1000, message = "Notes cannot exceed 1000 characters")
    private String notes;

    public InvestmentRequest() {
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public AssetType getAssetType() {
        return assetType;
    }

    public void setAssetType(AssetType assetType) {
        this.assetType = assetType;
    }

    public String getPlatform() {
        return platform;
    }

    public void setPlatform(String platform) {
        this.platform = platform;
    }

    public String getSymbol() {
        return symbol;
    }

    public void setSymbol(String symbol) {
        this.symbol = symbol;
    }

    public String getCurrency() {
        return currency;
    }

    public void setCurrency(String currency) {
        this.currency = currency;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }
}
