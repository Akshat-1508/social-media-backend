package com.socialapp.notification_service.event;

import java.io.Serializable;

public class CommentAddedEvent implements Serializable {
    private Long postId;
    private Long commentedByUserId;
    private String content;
    private Long authorId;

    public CommentAddedEvent() {}
    public CommentAddedEvent(Long postId, Long commentedByUserId, String content, Long authorId) {
        this.postId = postId;
        this.commentedByUserId = commentedByUserId;
        this.content = content;
        this.authorId = authorId;
    }
    // getter/setter
    public Long getAuthorId() { return authorId; }
    public void setAuthorId(Long authorId) { this.authorId = authorId; }
    public Long getPostId() { return postId; }
    public void setPostId(Long postId) { this.postId = postId; }
    public Long getCommentedByUserId() { return commentedByUserId; }
    public void setCommentedByUserId(Long commentedByUserId) { this.commentedByUserId = commentedByUserId; }
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
}