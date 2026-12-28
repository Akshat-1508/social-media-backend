import { useInfiniteQuery } from '@tanstack/react-query';
import { RefreshCw } from 'lucide-react';
import { feedApi } from '../api/endpoints';
import { getErrorMessage } from '../api/client';
import { CreatePostBox } from '../components/CreatePostBox';
import { PostCard } from '../components/PostCard';
import { useAuth } from '../context/AuthContext';

export function FeedPage() {
  const { user } = useAuth();

  const {
    data,
    error,
    fetchNextPage,
    hasNextPage,
    isFetchingNextPage,
    isLoading,
    isRefetching,
    refetch,
  } = useInfiniteQuery({
    queryKey: ['feed', user?.userId],
    queryFn: ({ pageParam }) => feedApi.getFeed(user!.userId, pageParam),
    initialPageParam: null as string | null,
    getNextPageParam: (lastPage) => (lastPage.hasMore ? lastPage.nextCursor : undefined),
    enabled: Boolean(user?.userId),
  });

  const items = data?.pages.flatMap((page) => page.items) ?? [];

  return (
    <div className="space-y-5">
      <CreatePostBox />

      <div className="flex items-center justify-between">
        <h2 className="text-sm font-semibold uppercase tracking-wider text-slate-400">Your Feed</h2>
        <button
          type="button"
          onClick={() => void refetch()}
          disabled={isRefetching}
          className="inline-flex items-center gap-1.5 rounded-lg px-2.5 py-1 text-xs font-medium text-slate-400 hover:bg-slate-900 hover:text-slate-200 transition-colors"
        >
          <RefreshCw className={`h-3.5 w-3.5 ${isRefetching ? 'animate-spin' : ''}`} />
          <span>Refresh</span>
        </button>
      </div>

      {isLoading && (
        <div className="space-y-4">
          {[1, 2, 3].map((n) => (
            <div key={n} className="h-32 animate-pulse rounded-2xl border border-slate-800 bg-slate-900/50" />
          ))}
        </div>
      )}

      {error && (
        <div className="rounded-2xl border border-rose-500/30 bg-rose-500/10 p-4 text-sm text-rose-300">
          {getErrorMessage(error)}
        </div>
      )}

      {!isLoading && !error && items.length === 0 && (
        <div className="rounded-2xl border border-slate-800 bg-slate-900/40 p-8 text-center">
          <p className="text-sm font-medium text-slate-200">Your feed is empty</p>
          <p className="mt-1 text-xs text-slate-400">
            Search for a @username in the top bar and follow people to see their posts here!
          </p>
        </div>
      )}

      <div className="space-y-4">
        {items.map((item) => (
          <PostCard
            key={item.postId}
            postId={item.postId}
            authorId={item.authorId}
            content={item.content}
            createdAt={item.postCreatedAt}
            score={item.score}
          />
        ))}
      </div>

      {hasNextPage && (
        <div className="flex justify-center pt-2">
          <button
            type="button"
            onClick={() => void fetchNextPage()}
            disabled={isFetchingNextPage}
            className="rounded-xl border border-slate-800 bg-slate-900 px-5 py-2.5 text-sm font-medium text-slate-200 hover:bg-slate-800 disabled:opacity-50 transition-colors"
          >
            {isFetchingNextPage ? 'Loading more...' : 'Load more'}
          </button>
        </div>
      )}
    </div>
  );
}
