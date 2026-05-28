package com.example.attendancesystem.dto.request;

import jakarta.validation.constraints.NotNull;
import java.time.LocalDate;

public class CreateEmployeeShiftRequest {

    @NotNull(message = "ShiftId khong duoc rong")
    private Integer shiftId;

    @NotNull(message = "WorkDate khong duoc rong")
    private LocalDate workDate;

    public Integer getShiftId() {
        return shiftId;
    }

    public void setShiftId(Integer shiftId) {
        this.shiftId = shiftId;
    }

    public LocalDate getWorkDate() {
        return workDate;
    }

    public void setWorkDate(LocalDate workDate) {
        this.workDate = workDate;
    }
}
