import { useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { ArrowLeft } from 'lucide-react';
import { engagementApi, postApi } from '../api/endpoints';
import { getErrorMessage } from '../api/client';
import { AuthorBadge } from '../components/AuthorBadge';
import { PostCard } from '../components/PostCard';
import { formatRelativeTime } from '../utils/date';

export function PostDetailPage() {
  const { id } = useParams();
  const postId = Number(id);
  const queryClient = useQueryClient();
  const [commentText, setCommentText] = useState('');
  const [page, setPage] = useState(0);
  const [commentError, setCommentError] = useState<string | null>(null);

  const {
    data: post,
    isLoading: postLoading,
    error: postError,
  } = useQuery({
    queryKey: ['post', postId],
    queryFn: () => postApi.getById(postId),
    enabled: Number.isFinite(postId) && postId > 0,
  });

  const { data: commentsPage, isLoading: commentsLoading } = useQuery({
    queryKey: ['comments', postId, page],
    queryFn: () => engagementApi.getComments(postId, page, 10),
    enabled: Number.isFinite(postId) && postId > 0,
  });

  const addCommentMutation = useMutation({
    mutationFn: () => engagementApi.addComment(postId, commentText.trim()),
    onSuccess: () => {
      setCommentText('');
      setCommentError(null);
      setPage(0);
      void queryClient.invalidateQueries({ queryKey: ['comments', postId] });
    },
    onError: (err) => setCommentError(getErrorMessage(err)),
  });

  if (postLoading) {
    return <div className="h-44 animate-pulse border border-[#E2E2DD] bg-white/70" />;
  }

  if (postError || !post) {
    return (
      <div className="border border-[#B8431F] bg-[#B8431F]/8 p-6 text-sm text-[#B8431F]">
        {postError ? getErrorMessage(postError) : 'Post not found'}
      </div>
    );
  }

  return (
    <div className="space-y-6">
      <Link
        to="/"
        className="inline-flex items-center gap-1.5 text-xs font-semibold uppercase tracking-wider text-[#686864] hover:text-[#0F0F0F]"
      >
        <ArrowLeft className="h-3.5 w-3.5" />
        <span>Back to feed</span>
      </Link>

      <PostCard
        postId={post.id}
        authorId={post.authorId}
        content={post.content}
        mediaUrl={post.mediaUrl}
        createdAt={post.createdAt}
      />

      <form
        onSubmit={(e) => {
          e.preventDefault();
          if (commentText.trim()) addCommentMutation.mutate();
        }}
        className="border border-[#0F0F0F] bg-white p-4"
      >
        <div className="flex gap-2.5">
          <input
            type="text"
            value={commentText}
            onChange={(e) => setCommentText(e.target.value)}
            maxLength={1000}
            placeholder="Add a comment..."
            className="flex-1 border border-[#E2E2DD] bg-[#F6F6F4] px-3.5 py-2 text-sm text-[#0F0F0F] placeholder-[#9B9B94] focus:border-[#0F0F0F] focus:bg-white focus:outline-none"
          />
          <button
            type="submit"
            disabled={!commentText.trim() || addCommentMutation.isPending}
            className="bg-[#0F0F0F] px-5 py-2 text-xs font-semibold uppercase tracking-wider text-white hover:bg-[#B8431F] disabled:opacity-40 transition-colors"
          >
            Reply →
          </button>
        </div>
        {commentError && <p className="mt-2 text-xs font-medium text-[#B8431F]">{commentError}</p>}
      </form>

      <section className="space-y-3">
        <h3 className="border-b border-[#E2E2DD] pb-2 text-xs font-semibold uppercase tracking-wider text-[#686864]">
          Comments ({commentsPage?.totalElements ?? 0})
        </h3>

        {commentsLoading && (
          <div className="h-24 animate-pulse border border-[#E2E2DD] bg-white/70" />
        )}

        {!commentsLoading && commentsPage?.content.length === 0 && (
          <p className="border border-[#E2E2DD] bg-white p-6 text-center text-xs text-[#686864]">
            No comments yet.
          </p>
        )}

        {commentsPage?.content.map((comment) => (
          <div key={comment.id} className="border border-[#E2E2DD] bg-white p-4">
            <AuthorBadge authorId={comment.userId} subtitle={formatRelativeTime(comment.createdAt)} />
            <p className="mt-3 whitespace-pre-wrap text-sm text-[#0F0F0F]">{comment.content}</p>
          </div>
        ))}

        {commentsPage && commentsPage.totalPages > 1 && (
          <div className="flex items-center justify-between pt-2">
            <button
              type="button"
              disabled={commentsPage.first}
              onClick={() => setPage((p) => Math.max(0, p - 1))}
              className="border border-[#E2E2DD] bg-white px-3 py-1.5 text-xs text-[#0F0F0F] disabled:opacity-40"
            >
              Previous
            </button>
            <span className="font-mono-num text-xs text-[#686864]">
              Page {commentsPage.number + 1} / {commentsPage.totalPages}
            </span>
            <button
              type="button"
              disabled={commentsPage.last}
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
