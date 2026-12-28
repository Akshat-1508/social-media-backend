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
    staleTime: 0,
    refetchOnMount: 'always',
  });

  const items = data?.pages.flatMap((page) => page.items) ?? [];

  return (
    <div className="space-y-6">
      <div className="border-b border-[#E2E2DD] pb-4">
        <p className="font-mono-num text-[11px] uppercase tracking-wider text-[#686864]">(01) Stream</p>
        <h1 className="mt-1 text-3xl font-semibold tracking-[-0.03em] text-[#0F0F0F]">
          Your Feed
        </h1>
      </div>

      <CreatePostBox />

      <div className="flex items-center justify-between border-b border-[#E2E2DD] pb-2.5">
        <h2 className="text-xs font-semibold uppercase tracking-wider text-[#686864]">
          Dispatches ({items.length})
        </h2>
        <button
          type="button"
          onClick={() => void refetch()}
          disabled={isRefetching}
          className="inline-flex items-center gap-1.5 text-xs font-medium text-[#686864] hover:text-[#0F0F0F] transition-colors"
        >
          <RefreshCw className={`h-3 w-3 ${isRefetching ? 'animate-spin' : ''}`} />
          <span>Refresh</span>
        </button>
      </div>

      {isLoading && (
        <div className="space-y-4">
          {[1, 2, 3].map((n) => (
            <div key={n} className="h-32 animate-pulse border border-[#E2E2DD] bg-white/70" />
          ))}
        </div>
      )}

      {error && (
        <div className="border border-[#B8431F] bg-[#B8431F]/8 p-4 text-sm text-[#B8431F]">
          {getErrorMessage(error)}
        </div>
      )}

      {!isLoading && !error && items.length === 0 && (
        <div className="border border-[#E2E2DD] bg-white p-8 text-center">
          <p className="text-sm font-semibold text-[#0F0F0F]">Nothing in your feed yet.</p>
          <p className="mt-1 text-xs text-[#686864]">
            Search for a @username in the top bar and follow people to populate your stream.
          </p>
        </div>
      )}

      <div className="space-y-4">
        {items.map((item, idx) => (
          <PostCard
            key={item.postId}
            postId={item.postId}
            authorId={item.authorId}
            content={item.content}
            createdAt={item.postCreatedAt}
            score={item.score}
            indexNumber={idx + 1}
          />
        ))}
      </div>

      {hasNextPage && (
        <div className="flex justify-center pt-2">
          <button
            type="button"
            onClick={() => void fetchNextPage()}
            disabled={isFetchingNextPage}
            className="border border-[#0F0F0F] bg-white px-6 py-2.5 text-xs font-semibold uppercase tracking-wider text-[#0F0F0F] hover:bg-[#0F0F0F] hover:text-white disabled:opacity-50 transition-colors"
          >
            {isFetchingNextPage ? 'Loading...' : 'Load More →'}
          </button>
        </div>
      )}
    </div>
  );
}
