
package com.nowshath.llm.chatbot.dto;

public class LoginResponse {

    private String accessToken;
    private String tokenType;
    private String userId;
    private String fullName;
    private String email;

    public LoginResponse() {
    }

    public LoginResponse(
            String accessToken,
            String tokenType,
            String userId,
            String fullName,
            String email) {

        this.accessToken = accessToken;
        this.tokenType = tokenType;
        this.userId = userId;
        this.fullName = fullName;
        this.email = email;
    }

    public String getAccessToken() {
        return accessToken;
    }

    public void setAccessToken(String accessToken) {
        this.accessToken = accessToken;
    }

    public String getTokenType() {
        return tokenType;
    }

    public void setTokenType(String tokenType) {
        this.tokenType = tokenType;
    }

    public String getUserId() {
        return userId;
    }

    public void setUserId(String userId) {
        this.userId = userId;
    }

    public String getFullName() {
        return fullName;
    }

    public void setFullName(String fullName) {
        this.fullName = fullName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }
}
