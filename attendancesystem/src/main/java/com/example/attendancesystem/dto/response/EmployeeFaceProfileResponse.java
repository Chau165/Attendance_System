package com.example.attendancesystem.dto.response;

import java.util.Date;

public class EmployeeFaceProfileResponse {

    private Long faceProfileId;
    private Integer employeeId;
    private String vectorId;
    private String vectorCollectionName;
    private String faceImagePath;
    private String faceModel;
    private Integer embeddingDimension;
    private Boolean isActive;
    private Date createdAt;

    public EmployeeFaceProfileResponse(Long faceProfileId, Integer employeeId, String vectorId,
            String vectorCollectionName, String faceImagePath, String faceModel,
            Integer embeddingDimension, Boolean isActive, Date createdAt) {
        this.faceProfileId = faceProfileId;
        this.employeeId = employeeId;
        this.vectorId = vectorId;
        this.vectorCollectionName = vectorCollectionName;
        this.faceImagePath = faceImagePath;
        this.faceModel = faceModel;
        this.embeddingDimension = embeddingDimension;
        this.isActive = isActive;
        this.createdAt = createdAt;
    }

    public Long getFaceProfileId() {
        return faceProfileId;
    }

    public Integer getEmployeeId() {
        return employeeId;
    }

    public String getVectorId() {
        return vectorId;
    }

    public String getVectorCollectionName() {
        return vectorCollectionName;
    }

    public String getFaceImagePath() {
        return faceImagePath;
    }

    public String getFaceModel() {
        return faceModel;
    }

    public Integer getEmbeddingDimension() {
        return embeddingDimension;
    }

    public Boolean getIsActive() {
        return isActive;
    }

    public Date getCreatedAt() {
        return createdAt;
    }
}
