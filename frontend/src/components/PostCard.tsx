import { useState } from 'react';
import { Link } from 'react-router-dom';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { Heart, MessageSquare } from 'lucide-react';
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
  indexNumber?: number;
}

export function PostCard({
  postId,
  authorId,
  content,
  mediaUrl,
  createdAt,
  score,
  indexNumber,
}: PostCardProps) {
  const queryClient = useQueryClient();
  const [liked, setLiked] = useState(false);
  const [error, setError] = useState<string | null>(null);

  const { data: likeCount = 0 } = useQuery({
    queryKey: ['like-count', postId],
    queryFn: () => engagementApi.getLikeCount(postId),
    staleTime: 60_000,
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
      setTimeout(() => {
        void queryClient.invalidateQueries({ queryKey: ['feed'] });
      }, 600);
    },
  });

  return (
    <article className="border border-[#E2E2DD] bg-white p-5 transition-colors hover:border-[#0F0F0F]">
      <div className="flex items-start justify-between gap-3">
        <AuthorBadge authorId={authorId} subtitle={formatRelativeTime(createdAt)} />
        <div className="flex items-center gap-3 font-mono-num text-[11px] text-[#686864]">
          {typeof score === 'number' && <span>score {score.toFixed(0)}</span>}
          {typeof indexNumber === 'number' && (
            <span>({String(indexNumber).padStart(2, '0')})</span>
          )}
        </div>
      </div>

      <Link to={`/posts/${postId}`} className="mt-4 block">
        <p className="whitespace-pre-wrap text-[15px] leading-relaxed text-[#0F0F0F]">{content}</p>
        {mediaUrl && (
          <img
            src={mediaUrl}
            alt="Post attachment"
            className="mt-4 max-h-96 w-full border border-[#E2E2DD] object-cover"
            loading="lazy"
          />
        )}
      </Link>

      {error && <p className="mt-2 text-xs font-medium text-[#B8431F]">{error}</p>}

      <div className="mt-4 flex items-center justify-between border-t border-[#E2E2DD] pt-3">
        <div className="flex items-center gap-6">
          <button
            type="button"
            onClick={() => likeMutation.mutate(!liked)}
            disabled={likeMutation.isPending}
            className={`inline-flex items-center gap-1.5 text-xs font-medium transition-colors ${
              liked ? 'text-[#B8431F]' : 'text-[#686864] hover:text-[#0F0F0F]'
            }`}
          >
            <Heart className={`h-3.5 w-3.5 ${liked ? 'fill-[#B8431F]' : ''}`} />
            <span className="font-mono-num">{likeCount}</span>
          </button>

          <Link
            to={`/posts/${postId}`}
            className="inline-flex items-center gap-1.5 text-xs font-medium text-[#686864] hover:text-[#0F0F0F] transition-colors"
          >
            <MessageSquare className="h-3.5 w-3.5" />
            <span>Comments</span>
          </Link>
        </div>

        <Link
          to={`/posts/${postId}`}
          className="text-[11px] font-medium uppercase tracking-wider text-[#686864] hover:text-[#0F0F0F]"
        >
          Open →
        </Link>
      </div>
    </article>
  );
}
