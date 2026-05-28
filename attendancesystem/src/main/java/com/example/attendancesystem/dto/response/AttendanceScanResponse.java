package com.example.attendancesystem.dto.response;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Date;

public class AttendanceScanResponse {

    private final String message;
    private final String action;
    private final Integer employeeId;
    private final String employeeCode;
    private final String fullName;
    private final Long faceProfileId;
    private final Double similarityScore;
    private final Long logId;
    private final Long attendanceId;
    private final LocalDate workDate;
    private final Integer shiftId;
    private final String shiftName;
    private final Date checkInTime;
    private final Date checkOutTime;
    private final Integer lateMinutes;
    private final Integer earlyLeaveMinutes;
    private final Integer workingMinutes;
    private final String attendanceStatus;
    private final Integer salaryMonth;
    private final Integer salaryYear;
    private final BigDecimal totalPenalty;
    private final BigDecimal netSalary;

    public AttendanceScanResponse(String message, String action, Integer employeeId, String employeeCode,
            String fullName, Long faceProfileId, Double similarityScore, Long logId, Long attendanceId,
            LocalDate workDate, Integer shiftId, String shiftName, Date checkInTime, Date checkOutTime,
            Integer lateMinutes, Integer earlyLeaveMinutes, Integer workingMinutes, String attendanceStatus,
            Integer salaryMonth, Integer salaryYear, BigDecimal totalPenalty, BigDecimal netSalary) {
        this.message = message;
        this.action = action;
        this.employeeId = employeeId;
        this.employeeCode = employeeCode;
        this.fullName = fullName;
        this.faceProfileId = faceProfileId;
        this.similarityScore = similarityScore;
        this.logId = logId;
        this.attendanceId = attendanceId;
        this.workDate = workDate;
        this.shiftId = shiftId;
        this.shiftName = shiftName;
        this.checkInTime = checkInTime;
        this.checkOutTime = checkOutTime;
        this.lateMinutes = lateMinutes;
        this.earlyLeaveMinutes = earlyLeaveMinutes;
        this.workingMinutes = workingMinutes;
        this.attendanceStatus = attendanceStatus;
        this.salaryMonth = salaryMonth;
        this.salaryYear = salaryYear;
        this.totalPenalty = totalPenalty;
        this.netSalary = netSalary;
    }

    public String getMessage() {
        return message;
    }

    public String getAction() {
        return action;
    }

    public Integer getEmployeeId() {
        return employeeId;
    }

    public String getEmployeeCode() {
        return employeeCode;
    }

    public String getFullName() {
        return fullName;
    }

    public Long getFaceProfileId() {
        return faceProfileId;
    }

    public Double getSimilarityScore() {
        return similarityScore;
    }

    public Long getLogId() {
        return logId;
    }

    public Long getAttendanceId() {
        return attendanceId;
    }

    public LocalDate getWorkDate() {
        return workDate;
    }

    public Integer getShiftId() {
        return shiftId;
    }

    public String getShiftName() {
        return shiftName;
    }

    public Date getCheckInTime() {
        return checkInTime;
    }

    public Date getCheckOutTime() {
        return checkOutTime;
    }

    public Integer getLateMinutes() {
        return lateMinutes;
    }

    public Integer getEarlyLeaveMinutes() {
        return earlyLeaveMinutes;
    }

    public Integer getWorkingMinutes() {
        return workingMinutes;
    }

    public String getAttendanceStatus() {
        return attendanceStatus;
    }

    public Integer getSalaryMonth() {
        return salaryMonth;
    }

    public Integer getSalaryYear() {
        return salaryYear;
    }

    public BigDecimal getTotalPenalty() {
        return totalPenalty;
    }

    public BigDecimal getNetSalary() {
        return netSalary;
    }
}
