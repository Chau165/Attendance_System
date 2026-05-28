package com.example.attendancesystem.controller;

import com.example.attendancesystem.dto.response.AttendanceScanResponse;
import com.example.attendancesystem.service.AttendanceScanService;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/attendance")
public class AttendanceScanController {

    private final AttendanceScanService attendanceScanService;

    public AttendanceScanController(AttendanceScanService attendanceScanService) {
        this.attendanceScanService = attendanceScanService;
    }

    @PostMapping(value = "/face-scan", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public AttendanceScanResponse scanFace(
            @RequestPart("file") MultipartFile file,
            @RequestParam(value = "deviceId", required = false) String deviceId,
            @RequestParam(value = "action", required = false, defaultValue = "AUTO") String action) {
        return attendanceScanService.scan(file, deviceId, action);
    }
}
