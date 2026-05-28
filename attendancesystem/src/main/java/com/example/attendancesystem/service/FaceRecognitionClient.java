package com.example.attendancesystem.service;

import com.example.attendancesystem.config.FaceRecognitionProperties;
import com.example.attendancesystem.dto.response.FaceEmbeddingResponse;
import com.example.attendancesystem.exception.BadRequestException;
import com.example.attendancesystem.exception.FaceRecognitionException;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import java.time.Duration;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.core.io.ByteArrayResource;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.stereotype.Service;
import org.springframework.util.LinkedMultiValueMap;
import org.springframework.web.client.HttpStatusCodeException;
import org.springframework.web.client.RestClientException;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.multipart.MultipartFile;

@Service
public class FaceRecognitionClient {

    private final FaceRecognitionProperties properties;
    private final ObjectMapper objectMapper;
    private final RestTemplate restTemplate;

    public FaceRecognitionClient(FaceRecognitionProperties properties, ObjectMapper objectMapper,
            RestTemplateBuilder restTemplateBuilder) {
        this.properties = properties;
        this.objectMapper = objectMapper;
        this.restTemplate = restTemplateBuilder
                .connectTimeout(Duration.ofSeconds(properties.getConnectTimeoutSeconds()))
                .readTimeout(Duration.ofSeconds(properties.getReadTimeoutSeconds()))
                .build();
    }

    public FaceEmbeddingResponse createEmbedding(MultipartFile file) {
        validateImage(file);

        try {
            ByteArrayResource fileResource = new ByteArrayResource(file.getBytes()) {
                @Override
                public String getFilename() {
                    return file.getOriginalFilename();
                }
            };

            LinkedMultiValueMap<String, Object> body = new LinkedMultiValueMap<>();
            body.add("file", fileResource);

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.MULTIPART_FORM_DATA);

            HttpEntity<LinkedMultiValueMap<String, Object>> request = new HttpEntity<>(body, headers);
            ResponseEntity<FaceEmbeddingResponse> response = restTemplate.postForEntity(
                    properties.getEmbeddingUrl(),
                    request,
                    FaceEmbeddingResponse.class
            );

            FaceEmbeddingResponse embeddingResponse = response.getBody();
            if (embeddingResponse == null || embeddingResponse.getEmbedding() == null
                    || embeddingResponse.getEmbedding().isEmpty()) {
                throw new FaceRecognitionException("Face service khong tra ve vector hop le");
            }

            return embeddingResponse;
        } catch (HttpStatusCodeException exception) {
            throw new FaceRecognitionException(readFaceServiceError(exception), exception);
        } catch (RestClientException exception) {
            throw new FaceRecognitionException("Khong ket noi duoc Python Face Service", exception);
        } catch (FaceRecognitionException exception) {
            throw exception;
        } catch (Exception exception) {
            throw new FaceRecognitionException("Khong tao duoc vector khuon mat", exception);
        }
    }

    public String embeddingToJson(FaceEmbeddingResponse face) {
        try {
            return objectMapper.writeValueAsString(face.getEmbedding());
        } catch (Exception exception) {
            throw new FaceRecognitionException("Khong convert embedding sang JSON", exception);
        }
    }

    private void validateImage(MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new BadRequestException("File anh khong duoc rong");
        }

        String contentType = file.getContentType();
        if (contentType == null || !contentType.startsWith("image/")) {
            throw new BadRequestException("File upload phai la anh");
        }
    }

    private String readFaceServiceError(HttpStatusCodeException exception) {
        try {
            JsonNode root = objectMapper.readTree(exception.getResponseBodyAsString());
            JsonNode detail = root.get("detail");
            if (detail != null && detail.isTextual()) {
                return detail.asText();
            }
        } catch (Exception ignored) {
        }

        return "Python Face Service tra ve loi: " + exception.getStatusCode().value();
    }
}
