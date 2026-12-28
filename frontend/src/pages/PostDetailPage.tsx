import { useState } from 'react';
import { Link, useParams } from 'react-router-dom';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { ArrowLeft, Send } from 'lucide-react';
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
    return <div className="h-44 animate-pulse rounded-2xl border border-slate-800 bg-slate-900/50" />;
  }

  if (postError || !post) {
    return (
      <div className="rounded-2xl border border-rose-500/30 bg-rose-500/10 p-6 text-sm text-rose-300">
        {postError ? getErrorMessage(postError) : 'Post not found'}
      </div>
    );
  }

  return (
    <div className="space-y-5">
      <Link
        to="/"
        className="inline-flex items-center gap-1.5 text-sm font-medium text-slate-400 hover:text-slate-200"
      >
        <ArrowLeft className="h-4 w-4" />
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
        className="rounded-2xl border border-slate-800 bg-slate-900/70 p-4"
      >
        <div className="flex gap-2.5">
          <input
            type="text"
            value={commentText}
            onChange={(e) => setCommentText(e.target.value)}
            maxLength={1000}
            placeholder="Write a comment..."
            className="flex-1 rounded-xl border border-slate-800 bg-slate-950 px-3.5 py-2 text-sm text-slate-100 placeholder-slate-500 focus:border-indigo-500 focus:outline-none"
          />
          <button
            type="submit"
            disabled={!commentText.trim() || addCommentMutation.isPending}
            className="inline-flex items-center gap-1.5 rounded-xl bg-indigo-600 px-4 py-2 text-sm font-semibold text-white hover:bg-indigo-500 disabled:opacity-50 transition-colors"
          >
            <Send className="h-3.5 w-3.5" />
            <span>Reply</span>
          </button>
        </div>
        {commentError && <p className="mt-2 text-xs text-rose-400">{commentError}</p>}
      </form>

      <section className="space-y-3">
        <h3 className="text-xs font-semibold uppercase tracking-wider text-slate-400">
          Comments ({commentsPage?.totalElements ?? 0})
        </h3>

        {commentsLoading && (
          <div className="h-24 animate-pulse rounded-2xl border border-slate-800 bg-slate-900/40" />
        )}

        {!commentsLoading && commentsPage?.content.length === 0 && (
          <p className="rounded-2xl border border-slate-800 bg-slate-900/40 p-6 text-center text-xs text-slate-400">
            No comments yet. Be the first to reply!
          </p>
        )}

        {commentsPage?.content.map((comment) => (
          <div
            key={comment.id}
            className="rounded-2xl border border-slate-800/80 bg-slate-900/50 p-4"
          >
            <AuthorBadge authorId={comment.userId} subtitle={formatRelativeTime(comment.createdAt)} />
            <p className="mt-2.5 whitespace-pre-wrap text-sm text-slate-200">{comment.content}</p>
          </div>
        ))}

        {commentsPage && commentsPage.totalPages > 1 && (
          <div className="flex items-center justify-between pt-2">
            <button
              type="button"
              disabled={commentsPage.first}
              onClick={() => setPage((p) => Math.max(0, p - 1))}
              className="rounded-lg border border-slate-800 px-3 py-1.5 text-xs text-slate-300 disabled:opacity-40"
            >
              Previous
            </button>
            <span className="text-xs text-slate-400">
              Page {commentsPage.number + 1} of {commentsPage.totalPages}
            </span>
            <button
              type="button"
              disabled={commentsPage.last}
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
