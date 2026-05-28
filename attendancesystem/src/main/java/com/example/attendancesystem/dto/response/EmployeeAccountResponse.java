package com.example.attendancesystem.dto.response;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Date;
import java.util.List;

public class EmployeeAccountResponse {

    private final Integer employeeId;
    private final Long accountId;
    private final String employeeCode;
    private final String fullName;
    private final String email;
    private final String phone;
    private final Integer departmentId;
    private final String departmentName;
    private final Integer employeeTypeId;
    private final String employeeTypeName;
    private final BigDecimal baseSalary;
    private final String salaryType;
    private final String status;
    private final String username;
    private final Boolean active;
    private final List<String> roleNames;
    private final Date createdAt;
    private final List<EmployeeShiftResponse> shiftAssignments;

    public EmployeeAccountResponse(Integer employeeId, Long accountId, String employeeCode, String fullName,
            String email, String phone, Integer departmentId, String departmentName, Integer employeeTypeId,
            String employeeTypeName, BigDecimal baseSalary, String salaryType, String status, String username,
            Boolean active, List<String> roleNames, Date createdAt, List<EmployeeShiftResponse> shiftAssignments) {
        this.employeeId = employeeId;
        this.accountId = accountId;
        this.employeeCode = employeeCode;
        this.fullName = fullName;
        this.email = email;
        this.phone = phone;
        this.departmentId = departmentId;
        this.departmentName = departmentName;
        this.employeeTypeId = employeeTypeId;
        this.employeeTypeName = employeeTypeName;
        this.baseSalary = baseSalary;
        this.salaryType = salaryType;
        this.status = status;
        this.username = username;
        this.active = active;
        this.roleNames = roleNames;
        this.createdAt = createdAt;
        this.shiftAssignments = shiftAssignments;
    }

    public Integer getEmployeeId() {
        return employeeId;
    }

    public Long getAccountId() {
        return accountId;
    }

    public String getEmployeeCode() {
        return employeeCode;
    }

    public String getFullName() {
        return fullName;
    }

    public String getEmail() {
        return email;
    }

    public String getPhone() {
        return phone;
    }

    public Integer getDepartmentId() {
        return departmentId;
    }

    public String getDepartmentName() {
        return departmentName;
    }

    public Integer getEmployeeTypeId() {
        return employeeTypeId;
    }

    public String getEmployeeTypeName() {
        return employeeTypeName;
    }

    public BigDecimal getBaseSalary() {
        return baseSalary;
    }

    public String getSalaryType() {
        return salaryType;
    }

    public String getStatus() {
        return status;
    }

    public String getUsername() {
        return username;
    }

    public Boolean getActive() {
        return active;
    }

    public List<String> getRoleNames() {
        return roleNames;
    }

    public Date getCreatedAt() {
        return createdAt;
    }

    public List<EmployeeShiftResponse> getShiftAssignments() {
        return shiftAssignments;
    }

    public static class EmployeeShiftResponse {

        private final Integer employeeShiftId;
        private final Integer shiftId;
        private final String shiftName;
        private final LocalDate workDate;

        public EmployeeShiftResponse(Integer employeeShiftId, Integer shiftId, String shiftName, LocalDate workDate) {
            this.employeeShiftId = employeeShiftId;
            this.shiftId = shiftId;
            this.shiftName = shiftName;
            this.workDate = workDate;
        }

        public Integer getEmployeeShiftId() {
            return employeeShiftId;
        }

        public Integer getShiftId() {
            return shiftId;
        }

        public String getShiftName() {
            return shiftName;
        }

        public LocalDate getWorkDate() {
            return workDate;
        }
    }
}
