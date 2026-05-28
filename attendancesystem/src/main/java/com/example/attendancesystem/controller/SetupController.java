package com.example.attendancesystem.controller;

import com.example.attendancesystem.dto.request.CreateAdminAccountRequest;
import com.example.attendancesystem.dto.response.EmployeeAccountResponse;
import com.example.attendancesystem.service.BootstrapAdminService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/setup")
public class SetupController {

    private final BootstrapAdminService bootstrapAdminService;

    public SetupController(BootstrapAdminService bootstrapAdminService) {
        this.bootstrapAdminService = bootstrapAdminService;
    }

    @PostMapping("/admin-account")
    public ResponseEntity<EmployeeAccountResponse> createAdminAccount(
            @Valid @RequestBody CreateAdminAccountRequest request) {
        EmployeeAccountResponse response = bootstrapAdminService.createFirstAdminAccount(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }
}
