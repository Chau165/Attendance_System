package com.example.attendancesystem.dto.response;

import java.util.Date;

public class DepartmentResponse {

    private final Integer departmentId;
    private final String departmentName;
    private final String description;
    private final Integer managerEmployeeId;
    private final Date createdAt;

    public DepartmentResponse(Integer departmentId, String departmentName, String description,
            Integer managerEmployeeId, Date createdAt) {
        this.departmentId = departmentId;
        this.departmentName = departmentName;
        this.description = description;
        this.managerEmployeeId = managerEmployeeId;
        this.createdAt = createdAt;
    }

    public Integer getDepartmentId() {
        return departmentId;
    }

    public String getDepartmentName() {
        return departmentName;
    }

    public String getDescription() {
        return description;
    }

    public Integer getManagerEmployeeId() {
        return managerEmployeeId;
    }

    public Date getCreatedAt() {
        return createdAt;
    }
}
