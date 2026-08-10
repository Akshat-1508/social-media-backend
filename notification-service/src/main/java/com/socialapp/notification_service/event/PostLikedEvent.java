package com.socialapp.notification_service.event;

import java.io.Serializable;

public class PostLikedEvent implements Serializable {
    private Long postId;
    private Long likedByUserId;
    private Long authorId;

    public PostLikedEvent() {}
    public PostLikedEvent(Long postId, Long likedByUserId, Long authorId) {
        this.postId = postId;
        this.likedByUserId = likedByUserId;
        this.authorId = authorId;
    }

    // getter/setter
    public Long getAuthorId() { return authorId; }
    public void setAuthorId(Long authorId) { this.authorId = authorId; }
    public Long getPostId() { return postId; }
    public void setPostId(Long postId) { this.postId = postId; }
    public Long getLikedByUserId() { return likedByUserId; }
    public void setLikedByUserId(Long likedByUserId) { this.likedByUserId = likedByUserId; }
}