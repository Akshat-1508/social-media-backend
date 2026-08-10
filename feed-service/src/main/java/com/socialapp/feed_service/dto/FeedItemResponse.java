package com.socialapp.feed_service.dto;

import java.io.Serializable;
import java.time.LocalDateTime;

public class FeedItemResponse implements Serializable {
    private Long postId;
    private Long authorId;
    private String content;
    private Double score;
    private LocalDateTime postCreatedAt;

    public FeedItemResponse() {}

    public FeedItemResponse(Long postId, Long authorId, String content, Double score, LocalDateTime postCreatedAt) {
        this.postId = postId;
        this.authorId = authorId;
        this.content = content;
        this.score = score;
        this.postCreatedAt = postCreatedAt;
    }

    public Long getPostId() { return postId; }
    public void setPostId(Long postId) { this.postId = postId; }
    public Long getAuthorId() { return authorId; }
    public void setAuthorId(Long authorId) { this.authorId = authorId; }
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
    public Double getScore() { return score; }
    public void setScore(Double score) { this.score = score; }
    public LocalDateTime getPostCreatedAt() { return postCreatedAt; }
    public void setPostCreatedAt(LocalDateTime postCreatedAt) { this.postCreatedAt = postCreatedAt; }
}