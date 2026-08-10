package com.socialapp.feed_service.event;

import java.io.Serializable;

public class CommentAddedEvent implements Serializable {
    private Long postId;
    private Long commentedByUserId;
    private String content;
    private Long authorId;

    public CommentAddedEvent() {}

    public Long getPostId() { return postId; }
    public void setPostId(Long postId) { this.postId = postId; }
    public Long getCommentedByUserId() { return commentedByUserId; }
    public void setCommentedByUserId(Long commentedByUserId) { this.commentedByUserId = commentedByUserId; }
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
    public Long getAuthorId() { return authorId; }
    public void setAuthorId(Long authorId) { this.authorId = authorId; }
}