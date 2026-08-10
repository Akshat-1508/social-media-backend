package com.socialapp.feed_service.event;

import java.io.Serializable;

public class PostLikedEvent implements Serializable {
    private Long postId;
    private Long likedByUserId;
    private Long authorId;

    public PostLikedEvent() {}

    public Long getPostId() { return postId; }
    public void setPostId(Long postId) { this.postId = postId; }
    public Long getLikedByUserId() { return likedByUserId; }
    public void setLikedByUserId(Long likedByUserId) { this.likedByUserId = likedByUserId; }
    public Long getAuthorId() { return authorId; }
    public void setAuthorId(Long authorId) { this.authorId = authorId; }
}