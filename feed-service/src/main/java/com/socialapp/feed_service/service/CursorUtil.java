package com.socialapp.feed_service.service;

import org.springframework.stereotype.Component;

import java.nio.charset.StandardCharsets;
import java.util.Base64;

@Component
public class CursorUtil {

    public record Cursor(double score, long id) {}

    // Encodes "score:id" as URL-safe Base64 without padding so cursors never break query parameters
    public String encode(Double score, Long id) {
        if (score == null || !Double.isFinite(score) || id == null || id <= 0) {
            throw new IllegalArgumentException("Invalid cursor values");
        }
        String raw = score + ":" + id;
        return Base64.getUrlEncoder().withoutPadding()
                .encodeToString(raw.getBytes(StandardCharsets.UTF_8));
    }

    public Cursor decode(String cursor) {
        if (cursor == null || cursor.isBlank()) {
            throw new IllegalArgumentException("Invalid cursor");
        }
        try {
            String raw = new String(Base64.getUrlDecoder().decode(cursor), StandardCharsets.UTF_8);
            String[] parts = raw.split(":", -1);
            if (parts.length != 2) {
                throw new IllegalArgumentException("Invalid cursor format");
            }
            double score = Double.parseDouble(parts[0]);
            long id = Long.parseLong(parts[1]);
            if (!Double.isFinite(score) || id <= 0) {
                throw new IllegalArgumentException("Invalid cursor values");
            }
            return new Cursor(score, id);
        } catch (IllegalArgumentException e) {
            throw new IllegalArgumentException("Invalid cursor", e);
        }
    }
}
