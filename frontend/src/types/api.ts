export interface AuthResponse {
  accessToken: string;
}

export interface ProfileResponse {
  id: number;
  authUserId: number;
  username: string;
  bio: string | null;
  avatarUrl: string | null;
  followerCount: number;
  followingCount: number;
}

export interface PostResponse {
  id: number;
  authorId: number;
  content: string;
  mediaUrl: string | null;
  createdAt: string;
}

export interface CommentResponse {
  id: number;
  postId: number;
  userId: number;
  content: string;
  createdAt: string;
}

export interface NotificationItem {
  id: number;
  recipientId: number;
  actorId: number;
  type: 'POST_LIKED' | 'COMMENT_ADDED' | 'USER_FOLLOWED' | string;
  referenceId: number | null;
  message: string;
  read?: boolean;
  isRead?: boolean;
  createdAt: string;
}

export interface FeedItemResponse {
  postId: number;
  authorId: number;
  content: string;
  score: number;
  postCreatedAt: string;
}

export interface FeedPageResponse {
  items: FeedItemResponse[];
  nextCursor: string | null;
  hasMore: boolean;
}

export interface PageResponse<T> {
  content: T[];
  totalElements: number;
  totalPages: number;
  number: number;
  size: number;
  last: boolean;
  first: boolean;
}
