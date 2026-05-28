package com.example.attendancesystem.security;

import java.util.List;

public class AuthenticatedAccount {

    private final Long accountId;
    private final Integer employeeId;
    private final String username;
    private final List<String> roleNames;

    public AuthenticatedAccount(Long accountId, Integer employeeId, String username, List<String> roleNames) {
        this.accountId = accountId;
        this.employeeId = employeeId;
        this.username = username;
        this.roleNames = roleNames;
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
