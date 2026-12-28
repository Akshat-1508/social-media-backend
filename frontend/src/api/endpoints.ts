import { apiClient } from './client';
import type {
  AuthResponse,
  CommentResponse,
  FeedPageResponse,
  NotificationItem,
  PageResponse,
  PostResponse,
  ProfileResponse,
} from '../types/api';

export const authApi = {
  register: async (email: string, password: string) => {
    const { data } = await apiClient.post<AuthResponse>('/auth-service/api/auth/register', {
      email,
      password,
    });
    return data;
  },
  login: async (email: string, password: string) => {
    const { data } = await apiClient.post<AuthResponse>('/auth-service/api/auth/login', {
      email,
      password,
    });
    return data;
  },
};

export const profileApi = {
  create: async (username: string, bio?: string) => {
    const { data } = await apiClient.post<ProfileResponse>('/user-service/api/profiles', {
      username,
      bio: bio || undefined,
    });
    return data;
  },
  getMe: async () => {
    const { data } = await apiClient.get<ProfileResponse>('/user-service/api/profiles/me');
    return data;
  },
  getByAuthUserId: async (authUserId: number) => {
    const { data } = await apiClient.get<ProfileResponse>(
      `/user-service/api/profiles/by-auth-user/${authUserId}`
    );
    return data;
  },
  getByUsername: async (username: string) => {
    const { data } = await apiClient.get<ProfileResponse>(
      `/user-service/api/profiles/${encodeURIComponent(username)}`
    );
    return data;
  },
};

export const followApi = {
  follow: async (followeeId: number) => {
    await apiClient.post(`/user-service/api/follows`, null, {
      params: { followeeId },
    });
  },
  unfollow: async (followeeId: number) => {
    await apiClient.delete(`/user-service/api/follows`, {
      params: { followeeId },
    });
  },
  getFollowers: async (userId: number) => {
    const { data } = await apiClient.get<number[]>(
      `/user-service/api/follows/followers/${userId}`
    );
    return data;
  },
};

export const postApi = {
  create: async (content: string, mediaUrl?: string) => {
    const { data } = await apiClient.post<PostResponse>('/post-service/api/posts', {
      content,
      mediaUrl: mediaUrl?.trim() ? mediaUrl.trim() : undefined,
    });
    return data;
  },
  getById: async (id: number) => {
    const { data } = await apiClient.get<PostResponse>(`/post-service/api/posts/${id}`);
    return data;
  },
  getByAuthor: async (authorId: number, page = 0, size = 10) => {
    const { data } = await apiClient.get<PageResponse<PostResponse>>(
      `/post-service/api/posts/by-author/${authorId}`,
      { params: { page, size } }
    );
    return data;
  },
};

export const engagementApi = {
  like: async (postId: number) => {
    await apiClient.post('/engagement-service/api/likes', null, {
      params: { postId },
    });
  },
  unlike: async (postId: number) => {
    await apiClient.delete('/engagement-service/api/likes', {
      params: { postId },
    });
  },
  getLikeCount: async (postId: number) => {
    const { data } = await apiClient.get<number>(`/engagement-service/api/likes/count/${postId}`);
    return data;
  },
  addComment: async (postId: number, content: string) => {
    const { data } = await apiClient.post<CommentResponse>('/engagement-service/api/comments', {
      postId,
      content,
    });
    return data;
  },
  getComments: async (postId: number, page = 0, size = 10) => {
    const { data } = await apiClient.get<PageResponse<CommentResponse>>(
      `/engagement-service/api/comments/by-post/${postId}`,
      { params: { page, size } }
    );
    return data;
  },
};

export const notificationApi = {
  getForUser: async (recipientId: number, page = 0, size = 15) => {
    const { data } = await apiClient.get<PageResponse<NotificationItem>>(
      `/notification-service/api/notifications/${recipientId}`,
      { params: { page, size } }
    );
    return data;
  },
};

export const feedApi = {
  getFeed: async (userId: number, cursor?: string | null) => {
    const { data } = await apiClient.get<FeedPageResponse>(`/feed-service/api/feed/${userId}`, {
      params: cursor ? { cursor } : undefined,
    });
    return data;
  },
};
