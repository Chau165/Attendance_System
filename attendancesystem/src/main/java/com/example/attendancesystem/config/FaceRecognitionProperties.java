package com.example.attendancesystem.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Component
@ConfigurationProperties(prefix = "face-recognition")
public class FaceRecognitionProperties {

    private String embeddingUrl = "http://localhost:8000/faces/embedding";
    private String imageStoragePath = "uploads/faces";
    private String attendanceScanStoragePath = "uploads/attendance-scans";
    private String vectorCollectionName = "employee_faces";
    private String qdrantUrl = "http://localhost:6333";
    private String qdrantApiKey;
    private double qdrantScoreThreshold = 0.70;
    private int connectTimeoutSeconds = 5;
    private int readTimeoutSeconds = 180;
    private int minCheckoutDelayMinutes = 30;

    public String getEmbeddingUrl() {
        return embeddingUrl;
    }

    public void setEmbeddingUrl(String embeddingUrl) {
        this.embeddingUrl = embeddingUrl;
    }

    public String getImageStoragePath() {
        return imageStoragePath;
    }

    public void setImageStoragePath(String imageStoragePath) {
        this.imageStoragePath = imageStoragePath;
    }

    public String getAttendanceScanStoragePath() {
        return attendanceScanStoragePath;
    }

    public void setAttendanceScanStoragePath(String attendanceScanStoragePath) {
        this.attendanceScanStoragePath = attendanceScanStoragePath;
    }

    public String getVectorCollectionName() {
        return vectorCollectionName;
    }

    public void setVectorCollectionName(String vectorCollectionName) {
        this.vectorCollectionName = vectorCollectionName;
    }

    public String getQdrantUrl() {
        return qdrantUrl;
    }

    public void setQdrantUrl(String qdrantUrl) {
        this.qdrantUrl = qdrantUrl;
    }

    public String getQdrantApiKey() {
        return qdrantApiKey;
    }

    public void setQdrantApiKey(String qdrantApiKey) {
        this.qdrantApiKey = qdrantApiKey;
    }

    public double getQdrantScoreThreshold() {
        return qdrantScoreThreshold;
    }

    public void setQdrantScoreThreshold(double qdrantScoreThreshold) {
        this.qdrantScoreThreshold = qdrantScoreThreshold;
    }

    public int getConnectTimeoutSeconds() {
        return connectTimeoutSeconds;
    }

    public void setConnectTimeoutSeconds(int connectTimeoutSeconds) {
        this.connectTimeoutSeconds = connectTimeoutSeconds;
    }

    public int getReadTimeoutSeconds() {
        return readTimeoutSeconds;
    }

    public void setReadTimeoutSeconds(int readTimeoutSeconds) {
        this.readTimeoutSeconds = readTimeoutSeconds;
    }

    public int getMinCheckoutDelayMinutes() {
        return minCheckoutDelayMinutes;
    }

    public void setMinCheckoutDelayMinutes(int minCheckoutDelayMinutes) {
        this.minCheckoutDelayMinutes = minCheckoutDelayMinutes;
    }
}
