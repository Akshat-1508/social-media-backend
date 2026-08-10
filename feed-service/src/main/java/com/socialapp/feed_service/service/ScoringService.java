package com.socialapp.feed_service.service;

import org.springframework.stereotype.Service;

import java.time.Duration;
import java.time.LocalDateTime;

@Service
public class ScoringService {

    // Simple, explainable ranking formula:
    // recency counts down as the post ages, likes/comments add weight.
    // Tune these numbers later once you have real load-test data.
    private static final double RECENCY_WEIGHT = 1.0;
    private static final double LIKE_WEIGHT = 5.0;
    private static final double COMMENT_WEIGHT = 8.0;

    public double calculateScore(LocalDateTime postCreatedAt, long likeCount, long commentCount) {
        long hoursOld = Duration.between(postCreatedAt, LocalDateTime.now()).toHours();
        // Recency decays the score the older a post gets - a very simple
        // decay curve, easy to explain and easy to defend in an interview
        // ("I started simple and would tune this with real engagement data").
        double recencyScore = Math.max(0, 100 - (hoursOld * RECENCY_WEIGHT));
        return recencyScore + (likeCount * LIKE_WEIGHT) + (commentCount * COMMENT_WEIGHT);
    }
}