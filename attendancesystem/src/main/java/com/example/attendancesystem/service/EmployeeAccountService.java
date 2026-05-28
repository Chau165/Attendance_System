package com.example.attendancesystem.service;

import com.example.attendancesystem.dto.request.CreateEmployeeAccountRequest;
import com.example.attendancesystem.dto.request.CreateEmployeeShiftRequest;
import com.example.attendancesystem.dto.response.EmployeeAccountResponse;
import com.example.attendancesystem.dto.response.EmployeeAccountResponse.EmployeeShiftResponse;
import com.example.attendancesystem.entity.AccountRoles;
import com.example.attendancesystem.entity.Accounts;
import com.example.attendancesystem.entity.Departments;
import com.example.attendancesystem.entity.EmployeeShifts;
import com.example.attendancesystem.entity.EmployeeTypes;
import com.example.attendancesystem.entity.Employees;
import com.example.attendancesystem.entity.Roles;
import com.example.attendancesystem.entity.WorkShifts;
import com.example.attendancesystem.exception.BadRequestException;
import com.example.attendancesystem.exception.DuplicateResourceException;
import com.example.attendancesystem.exception.ResourceNotFoundException;
import com.example.attendancesystem.repository.AccountRolesRepository;
import com.example.attendancesystem.repository.AccountsRepository;
import com.example.attendancesystem.repository.DepartmentsRepository;
import com.example.attendancesystem.repository.EmployeeShiftsRepository;
import com.example.attendancesystem.repository.EmployeeTypesRepository;
import com.example.attendancesystem.repository.EmployeesRepository;
import com.example.attendancesystem.repository.RolesRepository;
import com.example.attendancesystem.repository.WorkShiftsRepository;
import jakarta.transaction.Transactional;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;

@Service
public class EmployeeAccountService {

    private static final String DEFAULT_EMPLOYEE_STATUS = "ACTIVE";

    private final EmployeesRepository employeesRepository;
    private final AccountsRepository accountsRepository;
    private final AccountRolesRepository accountRolesRepository;
    private final DepartmentsRepository departmentsRepository;
    private final EmployeeTypesRepository employeeTypesRepository;
    private final RolesRepository rolesRepository;
    private final WorkShiftsRepository workShiftsRepository;
    private final EmployeeShiftsRepository employeeShiftsRepository;
    private final PasswordEncoder passwordEncoder;

    public EmployeeAccountService(EmployeesRepository employeesRepository, AccountsRepository accountsRepository,
            AccountRolesRepository accountRolesRepository, DepartmentsRepository departmentsRepository,
            EmployeeTypesRepository employeeTypesRepository, RolesRepository rolesRepository,
            WorkShiftsRepository workShiftsRepository, EmployeeShiftsRepository employeeShiftsRepository,
            PasswordEncoder passwordEncoder) {
        this.employeesRepository = employeesRepository;
        this.accountsRepository = accountsRepository;
        this.accountRolesRepository = accountRolesRepository;
        this.departmentsRepository = departmentsRepository;
        this.employeeTypesRepository = employeeTypesRepository;
        this.rolesRepository = rolesRepository;
        this.workShiftsRepository = workShiftsRepository;
        this.employeeShiftsRepository = employeeShiftsRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Transactional
    public EmployeeAccountResponse createEmployeeAccount(CreateEmployeeAccountRequest request) {
        String employeeCode = requiredTrim(request.getEmployeeCode());
        String username = requiredTrim(request.getUsername());

        if (employeesRepository.existsByEmployeeCode(employeeCode)) {
            throw new DuplicateResourceException("Ma nhan vien da ton tai: " + employeeCode);
        }
        if (accountsRepository.existsByUsername(username)) {
            throw new DuplicateResourceException("Username da ton tai: " + username);
        }
        validateUniqueShiftDates(request.getShiftAssignments());

        Departments department = departmentsRepository.findById(request.getDepartmentId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Phong ban khong ton tai id=" + request.getDepartmentId()));
        EmployeeTypes employeeType = employeeTypesRepository.findById(request.getEmployeeTypeId())
                .orElseThrow(() -> new ResourceNotFoundException(
                        "Loai nhan vien khong ton tai id=" + request.getEmployeeTypeId()));
        List<Roles> roles = resolveRoles(request);

        Date now = new Date();
        Employees employee = new Employees();
        employee.setEmployeeCode(employeeCode);
        employee.setFullName(requiredTrim(request.getFullName()));
        employee.setEmail(trimToNull(request.getEmail()));
        employee.setPhone(trimToNull(request.getPhone()));
        employee.setDepartments(department);
        employee.setEmployeeTypes(employeeType);
        employee.setBaseSalary(request.getBaseSalary());
        employee.setSalaryType(requiredTrim(request.getSalaryType()));
        employee.setStatus(resolveStatus(request.getStatus()));
        employee.setCreatedAt(now);
        employee.setUpdatedAt(now);
        Employees savedEmployee = employeesRepository.save(employee);

        Accounts account = new Accounts();
        account.setEmployees(savedEmployee);
        account.setUsername(username);
        account.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        account.setIsActive(request.getActive() == null ? Boolean.TRUE : request.getActive());
        account.setCreatedAt(now);
        account.setUpdatedAt(now);
        Accounts savedAccount = accountsRepository.save(account);

        for (Roles role : roles) {
            AccountRoles accountRole = new AccountRoles();
            accountRole.setAccounts(savedAccount);
            accountRole.setRoles(role);
            accountRole.setCreatedAt(now);
            accountRolesRepository.save(accountRole);
        }

        List<EmployeeShiftResponse> shiftResponses = createShiftAssignments(savedEmployee, request.getShiftAssignments(), now);
        return toResponse(savedEmployee, savedAccount, roles, department, employeeType, shiftResponses);
    }

    private List<EmployeeShiftResponse> createShiftAssignments(Employees employee,
            List<CreateEmployeeShiftRequest> shiftAssignments, Date now) {
        List<EmployeeShiftResponse> responses = new ArrayList<>();
        for (CreateEmployeeShiftRequest assignment : shiftAssignments) {
            WorkShifts shift = workShiftsRepository.findById(assignment.getShiftId())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Ca lam khong ton tai id=" + assignment.getShiftId()));
            Date workDate = java.sql.Date.valueOf(assignment.getWorkDate());
            if (employeeShiftsRepository.existsByEmployeesEmployeeIdAndWorkDate(employee.getEmployeeId(), workDate)) {
                throw new DuplicateResourceException("Nhan vien da duoc gan ca cho ngay " + assignment.getWorkDate());
            }

            EmployeeShifts employeeShift = new EmployeeShifts();
            employeeShift.setEmployees(employee);
            employeeShift.setWorkShifts(shift);
            employeeShift.setWorkDate(workDate);
            employeeShift.setCreatedAt(now);
            EmployeeShifts savedShift = employeeShiftsRepository.save(employeeShift);
            responses.add(new EmployeeShiftResponse(
                    savedShift.getEmployeeShiftId(),
                    shift.getShiftId(),
                    shift.getShiftName(),
                    assignment.getWorkDate()
            ));
        }
        return responses;
    }

    private void validateUniqueShiftDates(List<CreateEmployeeShiftRequest> shiftAssignments) {
        Set<LocalDate> workDates = new HashSet<>();
        for (CreateEmployeeShiftRequest assignment : shiftAssignments) {
            if (assignment.getWorkDate() != null && !workDates.add(assignment.getWorkDate())) {
                throw new BadRequestException("Danh sach ca lam bi trung ngay: " + assignment.getWorkDate());
            }
        }
    }

    private EmployeeAccountResponse toResponse(Employees employee, Accounts account, List<Roles> roles, Departments department,
            EmployeeTypes employeeType, List<EmployeeShiftResponse> shiftResponses) {
        return new EmployeeAccountResponse(
                employee.getEmployeeId(),
                account.getAccountId(),
                employee.getEmployeeCode(),
                employee.getFullName(),
                employee.getEmail(),
                employee.getPhone(),
                department.getDepartmentId(),
                department.getDepartmentName(),
                employeeType.getEmployeeTypeId(),
                employeeType.getTypeName(),
                employee.getBaseSalary(),
                employee.getSalaryType(),
                employee.getStatus(),
                account.getUsername(),
                account.getIsActive(),
                roles.stream().map(Roles::getRoleName).collect(Collectors.toList()),
                employee.getCreatedAt(),
                shiftResponses
        );
    }

    private List<Roles> resolveRoles(CreateEmployeeAccountRequest request) {
        List<Roles> roles = new ArrayList<>();
        Set<Integer> roleIds = new HashSet<>();

        if (request.getRoleIds() != null) {
            for (Integer roleId : request.getRoleIds()) {
                if (roleId == null) {
                    throw new BadRequestException("RoleId khong duoc rong");
                }
                roleIds.add(roleId);
            }
        }

        if (!roleIds.isEmpty()) {
            List<Roles> rolesById = rolesRepository.findAllById(roleIds);
            Set<Integer> foundRoleIds = rolesById.stream()
                    .map(Roles::getRoleId)
                    .collect(Collectors.toSet());
            List<Integer> missingRoleIds = roleIds.stream()
                    .filter(roleId -> !foundRoleIds.contains(roleId))
                    .collect(Collectors.toList());
            if (!missingRoleIds.isEmpty()) {
                throw new ResourceNotFoundException("Role khong ton tai id=" + missingRoleIds);
            }
            roles.addAll(rolesById);
        }

        for (String roleName : resolveRequestedRoleNames(request)) {
            Roles role = findRole(roleName);
            if (roles.stream().noneMatch(existingRole -> existingRole.getRoleId().equals(role.getRoleId()))) {
                roles.add(role);
            }
        }

        if (roles.isEmpty()) {
            throw new BadRequestException("Phai chon it nhat mot role cho account");
        }
        return roles;
    }

    private List<String> resolveRequestedRoleNames(CreateEmployeeAccountRequest request) {
        List<String> roleNames = new ArrayList<>();
        addRoleName(roleNames, request.getRoleName());
        if (request.getRoleNames() != null) {
            for (String roleName : request.getRoleNames()) {
                addRoleName(roleNames, roleName);
            }
        }
        return roleNames;
    }

    private void addRoleName(List<String> roleNames, String roleName) {
        String normalized = trimToNull(roleName);
        if (normalized != null && roleNames.stream().noneMatch(existing -> existing.equalsIgnoreCase(normalized))) {
            roleNames.add(normalized);
        }
    }

    private Roles findRole(String roleName) {
        String roleNameWithPrefix = roleName.startsWith("ROLE_") ? roleName : "ROLE_" + roleName;
        return rolesRepository.findByRoleNameIgnoreCase(roleName)
                .or(() -> rolesRepository.findByRoleNameIgnoreCase(roleNameWithPrefix))
                .orElseThrow(() -> new ResourceNotFoundException("Role khong ton tai: " + roleName));
    }

    private String resolveStatus(String status) {
        String normalized = trimToNull(status);
        return normalized == null ? DEFAULT_EMPLOYEE_STATUS : normalized;
    }

    private String requiredTrim(String value) {
        return value == null ? null : value.trim();
    }

    private String trimToNull(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }
}
