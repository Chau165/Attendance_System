package com.example.attendancesystem.service;

import com.example.attendancesystem.dto.request.CreateAdminAccountRequest;
import com.example.attendancesystem.dto.response.EmployeeAccountResponse;
import com.example.attendancesystem.entity.AccountRoles;
import com.example.attendancesystem.entity.Accounts;
import com.example.attendancesystem.entity.Departments;
import com.example.attendancesystem.entity.EmployeeTypes;
import com.example.attendancesystem.entity.Employees;
import com.example.attendancesystem.entity.Roles;
import com.example.attendancesystem.exception.BadRequestException;
import com.example.attendancesystem.exception.DuplicateResourceException;
import com.example.attendancesystem.exception.ResourceNotFoundException;
import com.example.attendancesystem.repository.AccountRolesRepository;
import com.example.attendancesystem.repository.AccountsRepository;
import com.example.attendancesystem.repository.DepartmentsRepository;
import com.example.attendancesystem.repository.EmployeeTypesRepository;
import com.example.attendancesystem.repository.EmployeesRepository;
import com.example.attendancesystem.repository.RolesRepository;
import jakarta.transaction.Transactional;
import java.math.BigDecimal;
import java.util.Date;
import java.util.List;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class BootstrapAdminService {

    private static final String ADMIN_ROLE_NAME = "ROLE_ADMIN";
    private static final String LEGACY_ADMIN_ROLE_NAME = "ADMIN";
    private static final String DEFAULT_DEPARTMENT_NAME = "Administration";
    private static final String DEFAULT_EMPLOYEE_TYPE_NAME = "FULL_TIME";
    private static final String DEFAULT_EMPLOYEE_STATUS = "ACTIVE";
    private static final String DEFAULT_SALARY_TYPE = "MONTHLY";

    private final EmployeesRepository employeesRepository;
    private final AccountsRepository accountsRepository;
    private final AccountRolesRepository accountRolesRepository;
    private final DepartmentsRepository departmentsRepository;
    private final EmployeeTypesRepository employeeTypesRepository;
    private final RolesRepository rolesRepository;
    private final PasswordEncoder passwordEncoder;

    public BootstrapAdminService(EmployeesRepository employeesRepository, AccountsRepository accountsRepository,
            AccountRolesRepository accountRolesRepository, DepartmentsRepository departmentsRepository,
            EmployeeTypesRepository employeeTypesRepository, RolesRepository rolesRepository,
            PasswordEncoder passwordEncoder) {
        this.employeesRepository = employeesRepository;
        this.accountsRepository = accountsRepository;
        this.accountRolesRepository = accountRolesRepository;
        this.departmentsRepository = departmentsRepository;
        this.employeeTypesRepository = employeeTypesRepository;
        this.rolesRepository = rolesRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public EmployeeAccountResponse createFirstAdminAccount(CreateAdminAccountRequest request) {
        if (hasAdminAccount()) {
            throw new BadRequestException("Da ton tai account admin, khong the dung API bootstrap nua");
        }

        String employeeCode = requiredTrim(request.getEmployeeCode(), "Ma nhan vien khong duoc rong");
        String username = requiredTrim(request.getUsername(), "Username khong duoc rong");
        if (employeesRepository.existsByEmployeeCode(employeeCode)) {
            throw new DuplicateResourceException("Ma nhan vien da ton tai: " + employeeCode);
        }
        if (accountsRepository.existsByUsername(username)) {
            throw new DuplicateResourceException("Username da ton tai: " + username);
        }

        Date now = new Date();
        Departments department = resolveDepartment(request.getDepartmentId(), now);
        EmployeeTypes employeeType = resolveEmployeeType(request.getEmployeeTypeId());
        Roles adminRole = resolveAdminRole();

        Employees employee = new Employees();
        employee.setEmployeeCode(employeeCode);
        employee.setFullName(requiredTrim(request.getFullName(), "Ho ten khong duoc rong"));
        employee.setEmail(trimToNull(request.getEmail()));
        employee.setPhone(trimToNull(request.getPhone()));
        employee.setDepartments(department);
        employee.setEmployeeTypes(employeeType);
        employee.setBaseSalary(request.getBaseSalary() == null ? BigDecimal.ZERO : request.getBaseSalary());
        employee.setSalaryType(defaultIfBlank(request.getSalaryType(), DEFAULT_SALARY_TYPE));
        employee.setStatus(defaultIfBlank(request.getStatus(), DEFAULT_EMPLOYEE_STATUS));
        employee.setCreatedAt(now);
        employee.setUpdatedAt(now);
        Employees savedEmployee = employeesRepository.save(employee);

        Accounts account = new Accounts();
        account.setEmployees(savedEmployee);
        account.setUsername(username);
        account.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        account.setIsActive(Boolean.TRUE);
        account.setCreatedAt(now);
        account.setUpdatedAt(now);
        Accounts savedAccount = accountsRepository.save(account);

        AccountRoles accountRole = new AccountRoles();
        accountRole.setAccounts(savedAccount);
        accountRole.setRoles(adminRole);
        accountRole.setCreatedAt(now);
        accountRolesRepository.save(accountRole);

        return new EmployeeAccountResponse(
                savedEmployee.getEmployeeId(),
                savedAccount.getAccountId(),
                savedEmployee.getEmployeeCode(),
                savedEmployee.getFullName(),
                savedEmployee.getEmail(),
                savedEmployee.getPhone(),
                department.getDepartmentId(),
                department.getDepartmentName(),
                employeeType.getEmployeeTypeId(),
                employeeType.getTypeName(),
                savedEmployee.getBaseSalary(),
                savedEmployee.getSalaryType(),
                savedEmployee.getStatus(),
                savedAccount.getUsername(),
                savedAccount.getIsActive(),
                List.of(adminRole.getRoleName()),
                savedEmployee.getCreatedAt(),
                List.of()
        );
    }

    private boolean hasAdminAccount() {
        return accountRolesRepository.existsByRolesRoleNameIgnoreCase(ADMIN_ROLE_NAME)
                || accountRolesRepository.existsByRolesRoleNameIgnoreCase(LEGACY_ADMIN_ROLE_NAME);
    }

    private Departments resolveDepartment(Integer departmentId, Date now) {
        if (departmentId != null) {
            return departmentsRepository.findById(departmentId)
                    .orElseThrow(() -> new ResourceNotFoundException("Phong ban khong ton tai id=" + departmentId));
        }

        Departments department = new Departments();
        department.setDepartmentName(DEFAULT_DEPARTMENT_NAME);
        department.setDescription("Default department for bootstrap admin account");
        department.setCreatedAt(now);
        return departmentsRepository.save(department);
    }

    private EmployeeTypes resolveEmployeeType(Integer employeeTypeId) {
        if (employeeTypeId != null) {
            return employeeTypesRepository.findById(employeeTypeId)
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Loai nhan vien khong ton tai id=" + employeeTypeId));
        }

        return employeeTypesRepository.findByTypeNameIgnoreCase(DEFAULT_EMPLOYEE_TYPE_NAME)
                .orElseGet(() -> {
                    EmployeeTypes employeeType = new EmployeeTypes();
                    employeeType.setTypeName(DEFAULT_EMPLOYEE_TYPE_NAME);
                    employeeType.setDescription("Default employee type for bootstrap admin account");
                    return employeeTypesRepository.save(employeeType);
                });
    }

    private Roles resolveAdminRole() {
        return rolesRepository.findByRoleNameIgnoreCase(ADMIN_ROLE_NAME)
                .or(() -> rolesRepository.findByRoleNameIgnoreCase(LEGACY_ADMIN_ROLE_NAME))
                .orElseGet(() -> {
                    Roles role = new Roles();
                    role.setRoleName(ADMIN_ROLE_NAME);
                    return rolesRepository.save(role);
                });
    }

    private String requiredTrim(String value, String message) {
        String trimmed = trimToNull(value);
        if (trimmed == null) {
            throw new BadRequestException(message);
        }
        return trimmed;
    }

    private String defaultIfBlank(String value, String defaultValue) {
        String trimmed = trimToNull(value);
        return trimmed == null ? defaultValue : trimmed;
    }

    private String trimToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
