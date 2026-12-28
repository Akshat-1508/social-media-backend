package com.socialapp.feed_service.controller;

import com.socialapp.feed_service.dto.FeedPageResponse;
import com.socialapp.feed_service.service.FeedService;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/feed")
public class FeedController {

    private final FeedService feedService;

    public FeedController(FeedService feedService) {
        this.feedService = feedService;
    }

    @GetMapping("/{userId}")
    public ResponseEntity<FeedPageResponse> getFeed(
            @RequestHeader("X-User-Id") Long authenticatedUserId,
            @PathVariable Long userId,
            @RequestParam(required = false) String cursor) {
        if (!userId.equals(authenticatedUserId)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "Cannot read another user's feed");
        }
        return ResponseEntity.ok(feedService.getFeed(userId, cursor));
    }
}
