package com.socialapp.feed_service.service;

import org.springframework.stereotype.Component;

import java.util.Base64;

@Component
public class CursorUtil {

    // Encodes "score:id" as Base64, so it's an opaque token to the client -
    // they just pass it back verbatim, never parse or construct it themselves.
    public String encode(Double score, Long id) {
        String raw = score + ":" + id;
        return Base64.getEncoder().encodeToString(raw.getBytes());
    }

    public double[] decode(String cursor) {
        String raw = new String(Base64.getDecoder().decode(cursor));
        String[] parts = raw.split(":");
        return new double[] { Double.parseDouble(parts[0]), Double.parseDouble(parts[1]) };
    }
}