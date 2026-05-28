package com.example.attendancesystem.service;

import com.example.attendancesystem.config.FaceRecognitionProperties;
import com.example.attendancesystem.entity.EmployeeFaceProfiles;
import com.example.attendancesystem.exception.FaceRecognitionException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Duration;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;

@Service
public class QdrantFaceVectorService {

    private static final String DISTANCE = "Cosine";

    private final FaceRecognitionProperties properties;
    private final ObjectMapper objectMapper;
    private final RestTemplate restTemplate;
    private final Set<String> ensuredCollections = ConcurrentHashMap.newKeySet();

    public QdrantFaceVectorService(FaceRecognitionProperties properties, ObjectMapper objectMapper,
            RestTemplateBuilder restTemplateBuilder) {
        this.properties = properties;
        this.objectMapper = objectMapper;
        this.restTemplate = restTemplateBuilder
                .connectTimeout(Duration.ofSeconds(properties.getConnectTimeoutSeconds()))
                .readTimeout(Duration.ofSeconds(properties.getReadTimeoutSeconds()))
                .build();
    }

    public void upsertFaceProfile(EmployeeFaceProfiles profile, List<Double> embedding) {
        if (profile.getVectorId() == null || profile.getVectorId().isBlank()) {
            throw new FaceRecognitionException("VectorId cua face profile khong hop le");
        }
        if (embedding == null || embedding.isEmpty()) {
            throw new FaceRecognitionException("Embedding khuon mat khong hop le");
        }

        String collectionName = resolveCollectionName(profile);
        ensureCollection(collectionName, embedding.size());

        Map<String, Object> payload = Map.of(
                "employeeId", profile.getEmployees().getEmployeeId(),
                "faceProfileId", profile.getFaceProfileId(),
                "employeeCode", profile.getEmployees().getEmployeeCode(),
                "fullName", profile.getEmployees().getFullName(),
                "active", Boolean.TRUE.equals(profile.getIsActive()),
                "model", profile.getFaceModel() == null ? "" : profile.getFaceModel()
        );
        Map<String, Object> point = Map.of(
                "id", profile.getVectorId(),
                "vector", embedding,
                "payload", payload
        );
        Map<String, Object> body = Map.of("points", List.of(point));

        exchange(
                HttpMethod.PUT,
                "/collections/" + collectionName + "/points?wait=true",
                body,
                JsonNode.class
        );
    }

    public SearchResult searchBestMatch(List<Double> embedding) {
        if (embedding == null || embedding.isEmpty()) {
            throw new FaceRecognitionException("Embedding khuon mat khong hop le");
        }

        String collectionName = properties.getVectorCollectionName();
        ensureCollection(collectionName, embedding.size());

        JsonNode root = queryPoints(collectionName, embedding);
        JsonNode points = root.path("result").path("points");
        if (!points.isArray()) {
            points = root.path("result");
        }
        if (!points.isArray() || points.isEmpty()) {
            return null;
        }

        JsonNode point = points.get(0);
        double score = point.path("score").asDouble(0.0);
        JsonNode payload = point.path("payload");
        Integer employeeId = payload.path("employeeId").isNumber() ? payload.path("employeeId").asInt() : null;
        Long faceProfileId = payload.path("faceProfileId").isNumber() ? payload.path("faceProfileId").asLong() : null;
        String vectorId = point.path("id").asText(null);

        if (employeeId == null || faceProfileId == null) {
            throw new FaceRecognitionException("Qdrant tra ve payload nhan vien khong hop le");
        }

        return new SearchResult(vectorId, employeeId, faceProfileId, score);
    }

    private JsonNode queryPoints(String collectionName, List<Double> embedding) {
        Map<String, Object> filter = Map.of(
                "must", List.of(Map.of(
                        "key", "active",
                        "match", Map.of("value", true)
                ))
        );
        Map<String, Object> queryBody = Map.of(
                "query", embedding,
                "limit", 1,
                "with_payload", true,
                "score_threshold", properties.getQdrantScoreThreshold(),
                "filter", filter
        );

        try {
            return exchange(
                    HttpMethod.POST,
                    "/collections/" + collectionName + "/points/query",
                    queryBody,
                    JsonNode.class
            );
        } catch (FaceRecognitionException exception) {
            Map<String, Object> searchBody = Map.of(
                    "vector", embedding,
                    "limit", 1,
                    "with_payload", true,
                    "score_threshold", properties.getQdrantScoreThreshold(),
                    "filter", filter
            );
            return exchange(
                    HttpMethod.POST,
                    "/collections/" + collectionName + "/points/search",
                    searchBody,
                    JsonNode.class
            );
        }
    }

    private void ensureCollection(String collectionName, int dimension) {
        String key = collectionName + ":" + dimension;
        if (ensuredCollections.contains(key)) {
            return;
        }

        Map<String, Object> body = Map.of(
                "vectors", Map.of(
                        "size", dimension,
                        "distance", DISTANCE
                )
        );

        try {
            exchange(HttpMethod.PUT, "/collections/" + collectionName, body, JsonNode.class);
        } catch (FaceRecognitionException exception) {
            if (!isAlreadyExistsError(exception)) {
                throw exception;
            }
        }
        ensuredCollections.add(key);
    }

    private boolean isAlreadyExistsError(FaceRecognitionException exception) {
        Throwable cause = exception.getCause();
        if (cause instanceof HttpStatusCodeException) {
            HttpStatusCodeException statusException = (HttpStatusCodeException) cause;
            int statusCode = statusException.getStatusCode().value();
            if (statusCode == 409) {
                return true;
            }
            String responseBody = statusException.getResponseBodyAsString();
            return statusCode == 400 && responseBody != null
                    && responseBody.toLowerCase().contains("already exists");
        }
        return false;
    }

    private <T> T exchange(HttpMethod method, String path, Object body, Class<T> responseType) {
        try {
            ResponseEntity<T> response = restTemplate.exchange(
                    baseUrl() + path,
                    method,
                    new HttpEntity<>(body, headers()),
                    responseType
            );
            return response.getBody();
        } catch (HttpStatusCodeException exception) {
            throw new FaceRecognitionException(readQdrantError(exception), exception);
        } catch (RestClientException exception) {
            throw new FaceRecognitionException("Khong ket noi duoc Qdrant Vector Database", exception);
        }
    }

    private HttpHeaders headers() {
        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.APPLICATION_JSON);
        String apiKey = properties.getQdrantApiKey();
        if (apiKey != null && !apiKey.isBlank()) {
            headers.set("api-key", apiKey.trim());
        }
        return headers;
    }

    private String baseUrl() {
        String qdrantUrl = properties.getQdrantUrl();
        if (qdrantUrl == null || qdrantUrl.isBlank()) {
            throw new FaceRecognitionException("Chua cau hinh face-recognition.qdrant-url");
        }
        return qdrantUrl.endsWith("/") ? qdrantUrl.substring(0, qdrantUrl.length() - 1) : qdrantUrl;
    }

    private String resolveCollectionName(EmployeeFaceProfiles profile) {
        if (profile.getVectorCollectionName() != null && !profile.getVectorCollectionName().isBlank()) {
            return profile.getVectorCollectionName();
        }
        return properties.getVectorCollectionName();
    }

    private String readQdrantError(HttpStatusCodeException exception) {
        try {
            JsonNode root = objectMapper.readTree(exception.getResponseBodyAsString());
            JsonNode status = root.get("status");
            if (status != null && status.isTextual()) {
                return "Qdrant tra ve loi: " + status.asText();
            }
        } catch (Exception ignored) {
        }
        return "Qdrant tra ve loi HTTP " + exception.getStatusCode().value();
    }

    public static class SearchResult {

        private final String vectorId;
        private final Integer employeeId;
        private final Long faceProfileId;
        private final double score;

        public SearchResult(String vectorId, Integer employeeId, Long faceProfileId, double score) {
            this.vectorId = vectorId;
            this.employeeId = employeeId;
            this.faceProfileId = faceProfileId;
            this.score = score;
        }

        public String getVectorId() {
            return vectorId;
        }

        public Integer getEmployeeId() {
            return employeeId;
        }

        public Long getFaceProfileId() {
            return faceProfileId;
        }

        public double getScore() {
            return score;
        }
    }
}
