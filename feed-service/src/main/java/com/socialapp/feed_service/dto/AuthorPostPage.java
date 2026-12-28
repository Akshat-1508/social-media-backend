package com.socialapp.feed_service.dto;

import java.time.LocalDateTime;
import java.util.List;

public class AuthorPostPage {
    private List<AuthorPostItem> content;

    public List<AuthorPostItem> getContent() { return content; }
    public void setContent(List<AuthorPostItem> content) { this.content = content; }

    public static class AuthorPostItem {
        private Long id;
        private Long authorId;
        private String content;
        private LocalDateTime createdAt;

        public Long getId() { return id; }
        public void setId(Long id) { this.id = id; }
        public Long getAuthorId() { return authorId; }
        public void setAuthorId(Long authorId) { this.authorId = authorId; }
        public String getContent() { return content; }
        public void setContent(String content) { this.content = content; }
        public LocalDateTime getCreatedAt() { return createdAt; }
        public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    }
}
