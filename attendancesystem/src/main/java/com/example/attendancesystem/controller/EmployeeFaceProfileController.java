package com.example.attendancesystem.controller;

import com.example.attendancesystem.dto.response.EmployeeFaceProfileResponse;
import com.example.attendancesystem.service.EmployeeFaceProfileService;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/employees")
public class EmployeeFaceProfileController {

    private final EmployeeFaceProfileService employeeFaceProfileService;

    public EmployeeFaceProfileController(EmployeeFaceProfileService employeeFaceProfileService) {
        this.employeeFaceProfileService = employeeFaceProfileService;
    }

    @PreAuthorize("hasRole('ADMIN') or hasAuthority('ADMIN')")
    @PostMapping(value = "/{employeeId}/face-profiles", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public ResponseEntity<EmployeeFaceProfileResponse> createFaceProfile(
            @PathVariable Integer employeeId,
            @RequestPart("file") MultipartFile file) {
        EmployeeFaceProfileResponse response = employeeFaceProfileService.createFaceProfile(employeeId, file);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }
}
