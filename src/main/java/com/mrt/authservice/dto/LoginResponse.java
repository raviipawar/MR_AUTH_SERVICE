package com.mrt.authservice.dto;

public class LoginResponse {

    private String accessToken;
    private String refreshToken;
    private String username;
    private String status; // "OK" or "RESET_REQUIRED"

    public LoginResponse() {}

    public LoginResponse(String accessToken, String refreshToken, String username, String status) {
        this.accessToken = accessToken;
        this.refreshToken = refreshToken;
        this.username = username;
        this.status = status;
    }

    public String getAccessToken() {
        return accessToken;
    }

    public void setAccessToken(String accessToken) {
        this.accessToken = accessToken;
    }

    public String getRefreshToken() {
        return refreshToken;
    }

    public void setRefreshToken(String refreshToken) {
        this.refreshToken = refreshToken;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }
}
