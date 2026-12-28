package com.socialapp.feed_service.service;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CursorUtilTest {

    private final CursorUtil cursorUtil = new CursorUtil();

    @Test
    void encodeDecode_preservesScoreAndLargeLongId() {
        long largeId = 9_007_199_254_740_993L; // exceeds double precision (2^53)
        String encoded = cursorUtil.encode(105.5, largeId);

        assertFalse(encoded.contains("+"));
        assertFalse(encoded.contains("/"));
        assertFalse(encoded.contains("="));

        CursorUtil.Cursor decoded = cursorUtil.decode(encoded);
        assertEquals(105.5, decoded.score());
        assertEquals(largeId, decoded.id());
    }

    @Test
    void decode_invalidInputs_throwIllegalArgumentException() {
        assertThrows(IllegalArgumentException.class, () -> cursorUtil.decode(null));
        assertThrows(IllegalArgumentException.class, () -> cursorUtil.decode("   "));
        assertThrows(IllegalArgumentException.class, () -> cursorUtil.decode("!!!not-base64!!!"));
        assertThrows(IllegalArgumentException.class, () -> cursorUtil.decode(java.util.Base64.getUrlEncoder().encodeToString("onlyone".getBytes())));
        assertThrows(IllegalArgumentException.class, () -> cursorUtil.decode(java.util.Base64.getUrlEncoder().encodeToString("NaN:10".getBytes())));
        assertThrows(IllegalArgumentException.class, () -> cursorUtil.decode(java.util.Base64.getUrlEncoder().encodeToString("10.0:0".getBytes())));
    }
}
