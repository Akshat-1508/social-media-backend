import { useState } from 'react';
import { useParams } from 'react-router-dom';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { UserCheck, UserPlus } from 'lucide-react';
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
    },
    onError: (err) => setActionError(getErrorMessage(err)),
  });

  const { data: postsPage, isLoading: postsLoading } = useQuery({
    queryKey: ['author-posts', profile?.authUserId, page],
    queryFn: () => postApi.getByAuthor(profile!.authUserId, page, 10),
    enabled: Boolean(profile?.authUserId),
  });

  if (profileLoading) {
    return <div className="h-44 animate-pulse rounded-2xl border border-slate-800 bg-slate-900/50" />;
  }

  if (profileError || !profile) {
    return (
      <div className="rounded-2xl border border-rose-500/30 bg-rose-500/10 p-6 text-sm text-rose-300">
        {profileError ? getErrorMessage(profileError) : 'Profile not found'}
      </div>
    );
  }

  return (
    <div className="space-y-6">
      <section className="rounded-2xl border border-slate-800 bg-slate-900/80 p-6">
        <div className="flex flex-wrap items-start justify-between gap-4">
          <div className="flex items-center gap-4">
            <div className="flex h-16 w-16 items-center justify-center rounded-2xl bg-gradient-to-br from-indigo-500 to-violet-600 text-2xl font-bold text-white">
              {profile.username.slice(0, 1).toUpperCase()}
            </div>
            <div>
              <h1 className="text-xl font-bold text-white">@{profile.username}</h1>
              {profile.bio && <p className="mt-1 text-sm text-slate-300">{profile.bio}</p>}
            </div>
          </div>

          {!isOwnProfile && (
            <button
              type="button"
              disabled={followMutation.isPending}
              onClick={() => followMutation.mutate(!isFollowing)}
              className={`inline-flex items-center gap-2 rounded-xl px-4 py-2 text-sm font-semibold transition-colors ${
                isFollowing
                  ? 'border border-slate-700 bg-slate-800 text-slate-200 hover:border-rose-500/50 hover:text-rose-300'
                  : 'bg-indigo-600 text-white hover:bg-indigo-500'
              }`}
            >
              {isFollowing ? <UserCheck className="h-4 w-4" /> : <UserPlus className="h-4 w-4" />}
              <span>{isFollowing ? 'Following' : 'Follow'}</span>
            </button>
          )}
        </div>

        {actionError && <p className="mt-3 text-xs text-rose-400">{actionError}</p>}

        <div className="mt-5 flex gap-6 border-t border-slate-800/80 pt-4 text-sm">
          <div>
            <span className="font-bold text-white">{profile.followerCount}</span>{' '}
            <span className="text-slate-400">Followers</span>
          </div>
          <div>
            <span className="font-bold text-white">{profile.followingCount}</span>{' '}
            <span className="text-slate-400">Following</span>
          </div>
          <div>
            <span className="font-bold text-white">{postsPage?.totalElements ?? 0}</span>{' '}
            <span className="text-slate-400">Posts</span>
          </div>
        </div>
      </section>

      <section className="space-y-4">
        <h2 className="text-xs font-semibold uppercase tracking-wider text-slate-400">Posts</h2>

        {postsLoading && (
          <div className="h-32 animate-pulse rounded-2xl border border-slate-800 bg-slate-900/50" />
        )}

        {!postsLoading && postsPage?.content.length === 0 && (
          <p className="rounded-2xl border border-slate-800 bg-slate-900/40 p-8 text-center text-sm text-slate-400">
            No posts yet.
          </p>
        )}

        {postsPage?.content.map((post) => (
          <PostCard
            key={post.id}
            postId={post.id}
            authorId={post.authorId}
            content={post.content}
            mediaUrl={post.mediaUrl}
            createdAt={post.createdAt}
          />
        ))}

        {postsPage && postsPage.totalPages > 1 && (
          <div className="flex items-center justify-between pt-2">
            <button
              type="button"
              disabled={postsPage.first}
              onClick={() => setPage((p) => Math.max(0, p - 1))}
              className="rounded-lg border border-slate-800 px-3 py-1.5 text-xs text-slate-300 disabled:opacity-40"
            >
              Previous
            </button>
            <span className="text-xs text-slate-400">
              Page {postsPage.number + 1} of {postsPage.totalPages}
            </span>
            <button
              type="button"
              disabled={postsPage.last}
              onClick={() => setPage((p) => p + 1)}
              className="rounded-lg border border-slate-800 px-3 py-1.5 text-xs text-slate-300 disabled:opacity-40"
            >
              Next
            </button>
          </div>
        )}
      </section>
    </div>
  );
}
