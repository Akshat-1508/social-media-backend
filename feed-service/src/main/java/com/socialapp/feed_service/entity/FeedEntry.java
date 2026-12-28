package com.socialapp.feed_service.entity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(
        name = "feed_entries",
        indexes = {
                @Index(name = "idx_owner_score", columnList = "ownerUserId, score DESC, id DESC"),
                @Index(name = "idx_feed_post_id", columnList = "postId")
        }
)
public class FeedEntry {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long ownerUserId;   // whose feed this entry belongs to

    @Column(nullable = false)
    private Long postId;

    @Column(nullable = false)
    private Long authorId;      // who wrote the post

    @Column(nullable = false, length = 2000)
    private String content;

    @Column(nullable = false)
    private Double score = 0.0;

    @Column(nullable = false)
    private LocalDateTime postCreatedAt;

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getOwnerUserId() { return ownerUserId; }
    public void setOwnerUserId(Long ownerUserId) { this.ownerUserId = ownerUserId; }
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
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}