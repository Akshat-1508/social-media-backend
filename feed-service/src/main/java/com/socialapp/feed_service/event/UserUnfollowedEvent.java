package com.socialapp.feed_service.event;

import java.io.Serializable;

public class UserUnfollowedEvent implements Serializable {
    private Long followerId;
    private Long followeeId;

    public UserUnfollowedEvent() {}

    public Long getFollowerId() { return followerId; }
    public void setFollowerId(Long followerId) { this.followerId = followerId; }
    public Long getFolloweeId() { return followeeId; }
    public void setFolloweeId(Long followeeId) { this.followeeId = followeeId; }
}
