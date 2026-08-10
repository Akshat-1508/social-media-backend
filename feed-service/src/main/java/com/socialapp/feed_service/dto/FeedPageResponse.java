package com.socialapp.feed_service.dto;

import java.io.Serializable;
import java.util.List;

public class FeedPageResponse implements Serializable {
    private List<FeedItemResponse> items;
    private String nextCursor;   // null if no more pages
    private boolean hasMore;

    public FeedPageResponse() {}

    public FeedPageResponse(List<FeedItemResponse> items, String nextCursor, boolean hasMore) {
        this.items = items;
        this.nextCursor = nextCursor;
        this.hasMore = hasMore;
    }

    public List<FeedItemResponse> getItems() { return items; }
    public void setItems(List<FeedItemResponse> items) { this.items = items; }
    public String getNextCursor() { return nextCursor; }
    public void setNextCursor(String nextCursor) { this.nextCursor = nextCursor; }
    public boolean isHasMore() { return hasMore; }
    public void setHasMore(boolean hasMore) { this.hasMore = hasMore; }
}