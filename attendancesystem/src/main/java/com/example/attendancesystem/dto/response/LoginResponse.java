package com.example.attendancesystem.dto.response;

import java.util.Date;
import java.util.List;

public class LoginResponse {

    private final String accessToken;
    private final String tokenType;
    private final Date expiresAt;
    private final Long accountId;
    private final Integer employeeId;
    private final String username;
    private final List<String> roleNames;

    public LoginResponse(String accessToken, String tokenType, Date expiresAt, Long accountId, Integer employeeId,
            String username, List<String> roleNames) {
        this.accessToken = accessToken;
        this.tokenType = tokenType;
        this.expiresAt = expiresAt;
        this.accountId = accountId;
        this.employeeId = employeeId;
        this.username = username;
        this.roleNames = roleNames;
    }

    public String getAccessToken() {
        return accessToken;
    }

    public String getTokenType() {
        return tokenType;
    }

    public Date getExpiresAt() {
        return expiresAt;
    }

    public Long getAccountId() {
        return accountId;
    }

    public Integer getEmployeeId() {
        return employeeId;
    }

    public String getUsername() {
        return username;
    }

    public List<String> getRoleNames() {
        return roleNames;
    }
}
