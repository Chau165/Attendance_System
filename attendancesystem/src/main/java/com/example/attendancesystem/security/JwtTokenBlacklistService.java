package com.example.attendancesystem.security;

import java.time.Instant;
import java.util.Iterator;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import org.springframework.stereotype.Service;

@Service
public class JwtTokenBlacklistService {

    private final Map<String, Instant> revokedTokens = new ConcurrentHashMap<>();

    public void blacklist(String token, Instant expiresAt) {
        removeExpiredTokens();
        revokedTokens.put(token, expiresAt);
    }

    public boolean isBlacklisted(String token) {
        removeExpiredTokens();
        return revokedTokens.containsKey(token);
    }

    private void removeExpiredTokens() {
        Instant now = Instant.now();
        Iterator<Map.Entry<String, Instant>> iterator = revokedTokens.entrySet().iterator();
        while (iterator.hasNext()) {
            Map.Entry<String, Instant> entry = iterator.next();
            if (!entry.getValue().isAfter(now)) {
                iterator.remove();
            }
        }
    }
}
