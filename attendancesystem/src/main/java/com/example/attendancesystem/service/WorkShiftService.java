package com.example.attendancesystem.service;

import com.example.attendancesystem.dto.response.WorkShiftResponse;
import com.example.attendancesystem.entity.WorkShifts;
import com.example.attendancesystem.repository.WorkShiftsRepository;
import java.util.List;
import org.springframework.stereotype.Service;

@Service
public class WorkShiftService {

    private final WorkShiftsRepository workShiftsRepository;

    public WorkShiftService(WorkShiftsRepository workShiftsRepository) {
        this.workShiftsRepository = workShiftsRepository;
    }

    public List<WorkShiftResponse> getAllWorkShifts() {
        return workShiftsRepository.findAll().stream()
                .map(this::toResponse)
                .toList();
    }

    private WorkShiftResponse toResponse(WorkShifts workShift) {
        return new WorkShiftResponse(
                workShift.getShiftId(),
                workShift.getShiftName(),
                workShift.getStartTime(),
                workShift.getEndTime(),
                workShift.getAllowedLateMinutes(),
                workShift.getCreatedAt()
        );
    }
}
