package com.example.attendancesystem.dto.response;

import com.fasterxml.jackson.annotation.JsonFormat;
import java.util.Date;

public class WorkShiftResponse {

    private final Integer shiftId;
    private final String shiftName;

    @JsonFormat(pattern = "HH:mm:ss", timezone = "Asia/Ho_Chi_Minh")
    private final Date startTime;

    @JsonFormat(pattern = "HH:mm:ss", timezone = "Asia/Ho_Chi_Minh")
    private final Date endTime;

    private final Integer allowedLateMinutes;
    private final Date createdAt;

    public WorkShiftResponse(Integer shiftId, String shiftName, Date startTime, Date endTime,
            Integer allowedLateMinutes, Date createdAt) {
        this.shiftId = shiftId;
        this.shiftName = shiftName;
        this.startTime = startTime;
        this.endTime = endTime;
        this.allowedLateMinutes = allowedLateMinutes;
        this.createdAt = createdAt;
    }

    public Integer getShiftId() {
        return shiftId;
    }

    public String getShiftName() {
        return shiftName;
    }

    public Date getStartTime() {
        return startTime;
    }

    public Date getEndTime() {
        return endTime;
    }

    public Integer getAllowedLateMinutes() {
        return allowedLateMinutes;
    }

    public Date getCreatedAt() {
        return createdAt;
    }
}
