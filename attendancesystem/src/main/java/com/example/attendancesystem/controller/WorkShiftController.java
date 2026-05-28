package com.example.attendancesystem.controller;

import com.example.attendancesystem.dto.response.WorkShiftResponse;
import com.example.attendancesystem.service.WorkShiftService;

import jakarta.annotation.security.PermitAll;

import java.util.List;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/work-shifts")
public class WorkShiftController {

    private final WorkShiftService workShiftService;

    public WorkShiftController(WorkShiftService workShiftService) {
        this.workShiftService = workShiftService;
    }

    @PermitAll
    @GetMapping
    public List<WorkShiftResponse> getAllWorkShifts() {
        return workShiftService.getAllWorkShifts();
    }
}
