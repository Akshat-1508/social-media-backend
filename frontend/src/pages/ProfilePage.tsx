import { useState } from 'react';
import { useParams } from 'react-router-dom';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { followApi, postApi, profileApi } from '../api/endpoints';
import { getErrorMessage } from '../api/client';
import { PostCard } from '../components/PostCard';
import { useAuth } from '../context/AuthContext';

export function ProfilePage() {
  const { username, authUserId } = useParams();
  const { user } = useAuth();
  const queryClient = useQueryClient();
  const [page, setPage] = useState(0);
  const [actionError, setActionError] = useState<string | null>(null);

  const numericId = authUserId ? Number(authUserId) : null;

  const {
    data: profile,
    isLoading: profileLoading,
    error: profileError,
  } = useQuery({
    queryKey: username ? ['profile', username] : ['profile-by-auth', numericId],
    queryFn: () =>
      username ? profileApi.getByUsername(username) : profileApi.getByAuthUserId(numericId!),
    enabled: Boolean(username || (numericId && Number.isFinite(numericId))),
  });

  const isOwnProfile = Boolean(user && profile && user.userId === profile.authUserId);

  const { data: followers = [] } = useQuery({
    queryKey: ['followers', profile?.authUserId],
    queryFn: () => followApi.getFollowers(profile!.authUserId),
    enabled: Boolean(profile && !isOwnProfile),
  });

  const isFollowing = Boolean(user && followers.includes(user.userId));

  const followMutation = useMutation({
    mutationFn: async (shouldFollow: boolean) => {
      if (!profile) return;
      if (shouldFollow) {
        await followApi.follow(profile.authUserId);
      } else {
        await followApi.unfollow(profile.authUserId);
      }
    },
    onSuccess: () => {
      setActionError(null);
      if (profile) {
        void queryClient.invalidateQueries({ queryKey: ['followers', profile.authUserId] });
        void queryClient.invalidateQueries({ queryKey: ['profile', profile.username] });
        void queryClient.invalidateQueries({ queryKey: ['profile-by-auth', profile.authUserId] });
      }
      if (user) {
        // Give RabbitMQ a brief moment to backfill/clean feed entries, then refresh feed
        setTimeout(() => {
          void queryClient.invalidateQueries({ queryKey: ['feed', user.userId] });
        }, 600);
      }
    },
    onError: (err) => setActionError(getErrorMessage(err)),
  });

  const { data: postsPage, isLoading: postsLoading } = useQuery({
    queryKey: ['author-posts', profile?.authUserId, page],
    queryFn: () => postApi.getByAuthor(profile!.authUserId, page, 10),
    enabled: Boolean(profile?.authUserId),
  });

  if (profileLoading) {
    return <div className="h-44 animate-pulse border border-[#E2E2DD] bg-white/70" />;
  }

  if (profileError || !profile) {
    return (
      <div className="border border-[#B8431F] bg-[#B8431F]/8 p-6 text-sm text-[#B8431F]">
        {profileError ? getErrorMessage(profileError) : 'Profile not found'}
      </div>
    );
  }

  return (
    <div className="space-y-6">
      <section className="border border-[#0F0F0F] bg-white p-6">
        <div className="flex flex-wrap items-start justify-between gap-4">
          <div className="flex items-center gap-4">
            <div className="flex h-16 w-16 items-center justify-center bg-[#0F0F0F] text-2xl font-bold text-white">
              {profile.username.slice(0, 1).toUpperCase()}
            </div>
            <div>
              <p className="font-mono-num text-[11px] uppercase tracking-wider text-[#686864]">
                Profile
              </p>
              <h1 className="text-2xl font-semibold tracking-[-0.02em] text-[#0F0F0F]">
                @{profile.username}
              </h1>
              {profile.bio && <p className="mt-1 text-sm text-[#686864]">{profile.bio}</p>}
            </div>
          </div>

          {!isOwnProfile && (
            <button
              type="button"
              disabled={followMutation.isPending}
              onClick={() => followMutation.mutate(!isFollowing)}
              className={`px-5 py-2.5 text-xs font-semibold uppercase tracking-wider transition-colors ${
                isFollowing
                  ? 'border border-[#0F0F0F] bg-white text-[#0F0F0F] hover:border-[#B8431F] hover:text-[#B8431F]'
                  : 'bg-[#0F0F0F] text-white hover:bg-[#B8431F]'
              }`}
            >
              {isFollowing ? 'Following' : 'Follow +'}
            </button>
          )}
        </div>

        {actionError && <p className="mt-3 text-xs font-medium text-[#B8431F]">{actionError}</p>}

        <div className="mt-6 grid grid-cols-3 border-t border-[#E2E2DD] pt-4 text-sm">
          <div>
            <p className="font-mono-num text-lg font-semibold text-[#0F0F0F]">
              {profile.followerCount}
            </p>
            <p className="text-xs uppercase tracking-wider text-[#686864]">Followers</p>
          </div>
          <div>
            <p className="font-mono-num text-lg font-semibold text-[#0F0F0F]">
              {profile.followingCount}
            </p>
            <p className="text-xs uppercase tracking-wider text-[#686864]">Following</p>
          </div>
          <div>
            <p className="font-mono-num text-lg font-semibold text-[#0F0F0F]">
              {postsPage?.totalElements ?? 0}
            </p>
            <p className="text-xs uppercase tracking-wider text-[#686864]">Posts</p>
          </div>
        </div>
      </section>

      <section className="space-y-4">
        <h2 className="border-b border-[#E2E2DD] pb-2 text-xs font-semibold uppercase tracking-wider text-[#686864]">
          Published Posts
        </h2>

        {postsLoading && (
          <div className="h-32 animate-pulse border border-[#E2E2DD] bg-white/70" />
        )}

        {!postsLoading && postsPage?.content.length === 0 && (
          <p className="border border-[#E2E2DD] bg-white p-8 text-center text-sm text-[#686864]">
            No posts yet.
          </p>
        )}

        {postsPage?.content.map((post, idx) => (
          <PostCard
            key={post.id}
            postId={post.id}
            authorId={post.authorId}
            content={post.content}
            mediaUrl={post.mediaUrl}
            createdAt={post.createdAt}
            indexNumber={idx + 1}
          />
        ))}

        {postsPage && postsPage.totalPages > 1 && (
          <div className="flex items-center justify-between pt-2">
            <button
              type="button"
              disabled={postsPage.first}
              onClick={() => setPage((p) => Math.max(0, p - 1))}
              className="border border-[#E2E2DD] bg-white px-3 py-1.5 text-xs text-[#0F0F0F] disabled:opacity-40"
            >
              Previous
            </button>
            <span className="font-mono-num text-xs text-[#686864]">
              Page {postsPage.number + 1} / {postsPage.totalPages}
            </span>
            <button
              type="button"
              disabled={postsPage.last}
              onClick={() => setPage((p) => p + 1)}
              className="border border-[#E2E2DD] bg-white px-3 py-1.5 text-xs text-[#0F0F0F] disabled:opacity-40"
            >
              Next
            </button>
          </div>
        )}
      </section>
    </div>
  );
}
