package com.socialapp.feed_service.service;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.junit.jupiter.api.Assertions.*;

class ScoringServiceTest {

    private final ScoringService scoringService = new ScoringService();

    @Test
    void calculateScore_freshPostWithEngagement() {
        double score = scoringService.calculateScore(LocalDateTime.now(), 2, 3);
        // 100 recency + 2*5 likes + 3*8 comments = 134
        assertEquals(134.0, score, 0.001);
    }

    @Test
    void calculateScore_oldPostClampsRecencyAtZero() {
        double score = scoringService.calculateScore(LocalDateTime.now().minusDays(30), 1, 1);
        assertEquals(13.0, score, 0.001);
    }
}
