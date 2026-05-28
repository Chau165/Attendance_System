package com.example.attendancesystem.controller;

import com.example.attendancesystem.dto.request.CreateEmployeeAccountRequest;
import com.example.attendancesystem.dto.response.EmployeeAccountResponse;
import com.example.attendancesystem.service.EmployeeAccountService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/admin/employee-accounts")
public class EmployeeAccountController {

    private final EmployeeAccountService employeeAccountService;

    public EmployeeAccountController(EmployeeAccountService employeeAccountService) {
        this.employeeAccountService = employeeAccountService;
    }

    @PreAuthorize("hasRole('ADMIN') or hasAuthority('ADMIN')")
    @PostMapping
    public ResponseEntity<EmployeeAccountResponse> createEmployeeAccount(
            @Valid @RequestBody CreateEmployeeAccountRequest request) {
        EmployeeAccountResponse response = employeeAccountService.createEmployeeAccount(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }
}
