import { useState } from 'react';
import { Link } from 'react-router-dom';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { Heart, MessageCircle, Sparkles } from 'lucide-react';
import { engagementApi } from '../api/endpoints';
import { getErrorMessage } from '../api/client';
import { AuthorBadge } from './AuthorBadge';
import { formatRelativeTime } from '../utils/date';

interface PostCardProps {
  postId: number;
  authorId: number;
  content: string;
  mediaUrl?: string | null;
  createdAt: string;
  score?: number;
}

export function PostCard({ postId, authorId, content, mediaUrl, createdAt, score }: PostCardProps) {
  const queryClient = useQueryClient();
  const [liked, setLiked] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const { data: likeCount = 0 } = useQuery({
    queryKey: ['like-count', postId],
    queryFn: () => engagementApi.getLikeCount(postId),
    staleTime: 30_000,
  });

  const likeMutation = useMutation({
    mutationFn: async (nextLiked: boolean) => {
      if (nextLiked) {
        await engagementApi.like(postId);
      } else {
        await engagementApi.unlike(postId);
      }
    },
    onMutate: (nextLiked) => {
      setError(null);
      setLiked(nextLiked);
      queryClient.setQueryData<number>(['like-count', postId], (old = 0) =>
        Math.max(0, old + (nextLiked ? 1 : -1))
      );
    },
    onError: (err, nextLiked) => {
      // If user already liked in a previous session (409), sync toggle to liked and offer unlike
      const msg = getErrorMessage(err);
      if (msg.toLowerCase().includes('already liked')) {
        setLiked(true);
        void queryClient.invalidateQueries({ queryKey: ['like-count', postId] });
        return;
      }
      setLiked(!nextLiked);
      void queryClient.invalidateQueries({ queryKey: ['like-count', postId] });
      setError(msg);
    },
    onSuccess: () => {
      void queryClient.invalidateQueries({ queryKey: ['like-count', postId] });
    },
  });

  return (
    <article className="rounded-2xl border border-slate-800/80 bg-slate-900/70 p-5 shadow-sm transition-colors hover:border-slate-700/80">
      <div className="flex items-start justify-between gap-3">
        <AuthorBadge authorId={authorId} subtitle={formatRelativeTime(createdAt)} />
        {typeof score === 'number' && (
          <span
            title="Feed ranking score"
            className="inline-flex items-center gap-1 rounded-full bg-indigo-500/10 px-2.5 py-1 text-xs font-medium text-indigo-300"
          >
            <Sparkles className="h-3 w-3" />
            {score.toFixed(0)}
          </span>
        )}
      </div>

      <Link to={`/posts/${postId}`} className="mt-3 block">
        <p className="whitespace-pre-wrap text-[15px] leading-relaxed text-slate-200">{content}</p>
        {mediaUrl && (
          <img
            src={mediaUrl}
            alt="Post attachment"
            className="mt-3 max-h-96 w-full rounded-xl border border-slate-800 object-cover"
            loading="lazy"
          />
        )}
      </Link>

      {error && <p className="mt-2 text-xs text-rose-400">{error}</p>}

      <div className="mt-4 flex items-center gap-6 border-t border-slate-800/70 pt-3">
        <button
          type="button"
          onClick={() => likeMutation.mutate(!liked)}
          disabled={likeMutation.isPending}
          className={`inline-flex items-center gap-1.5 text-sm font-medium transition-colors ${
            liked ? 'text-rose-400' : 'text-slate-400 hover:text-rose-400'
          }`}
        >
          <Heart className={`h-4 w-4 ${liked ? 'fill-rose-400' : ''}`} />
          <span>{likeCount}</span>
        </button>

        <Link
          to={`/posts/${postId}`}
          className="inline-flex items-center gap-1.5 text-sm font-medium text-slate-400 hover:text-indigo-400 transition-colors"
        >
          <MessageCircle className="h-4 w-4" />
          <span>Discuss</span>
        </Link>
      </div>
    </article>
  );
}
