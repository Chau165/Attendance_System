package com.example.attendancesystem.security;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.annotation.PostConstruct;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.Base64;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.crypto.Mac;
import javax.crypto.spec.SecretKeySpec;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;

@Service
public class JwtService {

    private static final String HMAC_SHA256 = "HmacSHA256";
    private static final Base64.Encoder BASE64_URL_ENCODER = Base64.getUrlEncoder().withoutPadding();
    private static final Base64.Decoder BASE64_URL_DECODER = Base64.getUrlDecoder();
    private static final TypeReference<Map<String, Object>> MAP_TYPE = new TypeReference<>() {
    };

    private final ObjectMapper objectMapper;
    private final String secret;
    private final long expirationMinutes;

    public JwtService(ObjectMapper objectMapper,
            @Value("${auth.jwt.secret}") String secret,
            @Value("${auth.jwt.expiration-minutes:120}") long expirationMinutes) {
        this.objectMapper = objectMapper;
        this.secret = secret;
        this.expirationMinutes = expirationMinutes;
    }

    @PostConstruct
    void validateConfig() {
        if (secret == null || secret.length() < 32) {
            throw new IllegalStateException("auth.jwt.secret phai co it nhat 32 ky tu de dung HS256 an toan");
        }
        if (expirationMinutes <= 0) {
            throw new IllegalStateException("auth.jwt.expiration-minutes phai lon hon 0");
        }
    }

    public String generateToken(Long accountId, Integer employeeId, String username, List<String> roleNames) {
        Instant issuedAt = Instant.now();
        Instant expiresAt = issuedAt.plus(expirationMinutes, ChronoUnit.MINUTES);

        Map<String, Object> header = new HashMap<>();
        header.put("alg", "HS256");
        header.put("typ", "JWT");

        Map<String, Object> payload = new HashMap<>();
        payload.put("sub", username);
        payload.put("accountId", accountId);
        payload.put("employeeId", employeeId);
        payload.put("roles", roleNames);
        payload.put("iat", issuedAt.getEpochSecond());
        payload.put("exp", expiresAt.getEpochSecond());

        String unsignedToken = encodeJson(header) + "." + encodeJson(payload);
        return unsignedToken + "." + sign(unsignedToken);
    }

    public JwtClaims verifyToken(String token) {
        String[] parts = token.split("\\.");
        if (parts.length != 3) {
            throw new IllegalArgumentException("Token khong dung dinh dang JWT");
        }

        Map<String, Object> header = decodeJson(parts[0]);
        if (!"HS256".equals(header.get("alg"))) {
            throw new IllegalArgumentException("Token phai dung thuat toan HS256");
        }

        String unsignedToken = parts[0] + "." + parts[1];
        String expectedSignature = sign(unsignedToken);
        if (!MessageDigest.isEqual(expectedSignature.getBytes(StandardCharsets.UTF_8),
                parts[2].getBytes(StandardCharsets.UTF_8))) {
            throw new IllegalArgumentException("Chu ky token khong hop le");
        }

        Map<String, Object> payload = decodeJson(parts[1]);
        Instant expiresAt = Instant.ofEpochSecond(readLong(payload, "exp"));
        if (!expiresAt.isAfter(Instant.now())) {
            throw new IllegalArgumentException("Token da het han");
        }

        Instant issuedAt = Instant.ofEpochSecond(readLong(payload, "iat"));
        String username = readString(payload, "sub");
        Long accountId = readLong(payload, "accountId");
        Integer employeeId = readLong(payload, "employeeId").intValue();
        List<String> roleNames = readStringList(payload, "roles");

        return new JwtClaims(username, accountId, employeeId, roleNames, issuedAt, expiresAt);
    }

    public Instant getExpiration(String token) {
        return verifyToken(token).getExpiresAt();
    }

    private String encodeJson(Map<String, Object> value) {
        try {
            byte[] json = objectMapper.writeValueAsBytes(value);
            return BASE64_URL_ENCODER.encodeToString(json);
        } catch (Exception exception) {
            throw new IllegalStateException("Khong the tao JWT", exception);
        }
    }

    private Map<String, Object> decodeJson(String value) {
        try {
            byte[] json = BASE64_URL_DECODER.decode(value);
            return objectMapper.readValue(json, MAP_TYPE);
        } catch (Exception exception) {
            throw new IllegalArgumentException("Token khong dung dinh dang JSON", exception);
        }
    }

    private String sign(String value) {
        try {
            Mac mac = Mac.getInstance(HMAC_SHA256);
            mac.init(new SecretKeySpec(secret.getBytes(StandardCharsets.UTF_8), HMAC_SHA256));
            return BASE64_URL_ENCODER.encodeToString(mac.doFinal(value.getBytes(StandardCharsets.UTF_8)));
        } catch (Exception exception) {
            throw new IllegalStateException("Khong the ky JWT HS256", exception);
        }
    }

    private String readString(Map<String, Object> payload, String key) {
        Object value = payload.get(key);
        if (value instanceof String) {
            String stringValue = (String) value;
            if (stringValue.isBlank()) {
                throw new IllegalArgumentException("Token thieu claim: " + key);
            }
            return stringValue;
        }
        throw new IllegalArgumentException("Token thieu claim: " + key);
    }

    private Long readLong(Map<String, Object> payload, String key) {
        Object value = payload.get(key);
        if (value instanceof Number) {
            Number numberValue = (Number) value;
            return numberValue.longValue();
        }
        if (value instanceof String) {
            String stringValue = (String) value;
            return Long.parseLong(stringValue);
        }
        throw new IllegalArgumentException("Token thieu claim: " + key);
    }

    private List<String> readStringList(Map<String, Object> payload, String key) {
        Object value = payload.get(key);
        if (value instanceof List<?>) {
            List<?> listValue = (List<?>) value;
            return listValue.stream()
                    .filter(String.class::isInstance)
                    .map(String.class::cast)
                    .toList();
        }
        throw new IllegalArgumentException("Token thieu claim: " + key);
    }
}
