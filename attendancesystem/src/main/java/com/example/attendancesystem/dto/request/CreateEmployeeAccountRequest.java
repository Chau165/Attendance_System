package com.example.attendancesystem.dto.request;

import jakarta.validation.Valid;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;
import java.util.List;

public class CreateEmployeeAccountRequest {

    @NotBlank(message = "Ma nhan vien khong duoc rong")
    private String employeeCode;

    @NotBlank(message = "Ho ten khong duoc rong")
    private String fullName;

    @Email(message = "Email khong dung dinh dang")
    private String email;

    private String phone;

    @NotNull(message = "DepartmentId khong duoc rong")
    private Integer departmentId;

    @NotNull(message = "EmployeeTypeId khong duoc rong")
    private Integer employeeTypeId;

    @NotNull(message = "Luong co ban khong duoc rong")
    @DecimalMin(value = "0.0", inclusive = false, message = "Luong co ban phai lon hon 0")
    private BigDecimal baseSalary;

    @NotBlank(message = "Loai luong khong duoc rong")
    private String salaryType;

    private String status;

    @NotBlank(message = "Username khong duoc rong")
    private String username;

    @NotBlank(message = "Password khong duoc rong")
    @Size(min = 6, message = "Password phai co it nhat 6 ky tu")
    private String password;

    private String roleName;

    private List<String> roleNames;

    private List<Integer> roleIds;

    private Boolean active;

    @Valid
    @NotEmpty(message = "Danh sach ca lam khong duoc rong")
    private List<CreateEmployeeShiftRequest> shiftAssignments;

    public String getEmployeeCode() {
        return employeeCode;
    }

    public void setEmployeeCode(String employeeCode) {
        this.employeeCode = employeeCode;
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

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public Integer getDepartmentId() {
        return departmentId;
    }

    public void setDepartmentId(Integer departmentId) {
        this.departmentId = departmentId;
    }

    public Integer getEmployeeTypeId() {
        return employeeTypeId;
    }

    public void setEmployeeTypeId(Integer employeeTypeId) {
        this.employeeTypeId = employeeTypeId;
    }

    public BigDecimal getBaseSalary() {
        return baseSalary;
    }

    public void setBaseSalary(BigDecimal baseSalary) {
        this.baseSalary = baseSalary;
    }

    public String getSalaryType() {
        return salaryType;
    }

    public void setSalaryType(String salaryType) {
        this.salaryType = salaryType;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getUsername() {
        return username;
    }

    public void setUsername(String username) {
        this.username = username;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public String getRoleName() {
        return roleName;
    }

    public void setRoleName(String roleName) {
        this.roleName = roleName;
    }

    public List<String> getRoleNames() {
        return roleNames;
    }

    public void setRoleNames(List<String> roleNames) {
        this.roleNames = roleNames;
    }

    public List<Integer> getRoleIds() {
        return roleIds;
    }

    public void setRoleIds(List<Integer> roleIds) {
        this.roleIds = roleIds;
    }

    public Boolean getActive() {
        return active;
    }

    public void setActive(Boolean active) {
        this.active = active;
    }

    public List<CreateEmployeeShiftRequest> getShiftAssignments() {
        return shiftAssignments;
    }

    public void setShiftAssignments(List<CreateEmployeeShiftRequest> shiftAssignments) {
        this.shiftAssignments = shiftAssignments;
    }
}
