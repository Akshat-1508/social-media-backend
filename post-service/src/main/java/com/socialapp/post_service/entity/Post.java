package com.socialapp.post_service.entity;   // use YOUR actual generated package name

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(
        name = "posts",
        indexes = @Index(name = "idx_posts_author_created", columnList = "authorId, createdAt DESC")
)
public class Post {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false)
    private Long authorId;   // authUserId from Auth Service - just a plain long, no FK

    @Column(nullable = false, length = 2000)
    private String content;

    private String mediaUrl;  // nullable - not every post has an image/video

    @Column(nullable = false, updatable = false)
    private LocalDateTime createdAt = LocalDateTime.now();

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }
    public Long getAuthorId() { return authorId; }
    public void setAuthorId(Long authorId) { this.authorId = authorId; }
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
    public String getMediaUrl() { return mediaUrl; }
    public void setMediaUrl(String mediaUrl) { this.mediaUrl = mediaUrl; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}