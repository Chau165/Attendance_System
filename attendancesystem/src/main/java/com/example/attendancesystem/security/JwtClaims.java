package com.example.attendancesystem.security;

import java.time.Instant;
import java.util.List;

public class JwtClaims {

    private final String username;
    private final Long accountId;
    private final Integer employeeId;
    private final List<String> roleNames;
    private final Instant issuedAt;
    private final Instant expiresAt;

    public JwtClaims(String username, Long accountId, Integer employeeId, List<String> roleNames, Instant issuedAt,
            Instant expiresAt) {
        this.username = username;
        this.accountId = accountId;
        this.employeeId = employeeId;
        this.roleNames = roleNames;
        this.issuedAt = issuedAt;
        this.expiresAt = expiresAt;
    }

    public String getUsername() {
        return username;
    }

    public Long getAccountId() {
        return accountId;
    }

    public Integer getEmployeeId() {
        return employeeId;
    }

    public List<String> getRoleNames() {
        return roleNames;
    }

    public Instant getIssuedAt() {
        return issuedAt;
    }

    public Instant getExpiresAt() {
        return expiresAt;
    }
}
