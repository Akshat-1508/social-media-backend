import { useState } from 'react';
import { Link } from 'react-router-dom';
import { useQuery } from '@tanstack/react-query';
import { Heart, MessageSquare, UserPlus } from 'lucide-react';
import { notificationApi } from '../api/endpoints';
import { getErrorMessage } from '../api/client';
import { useAuth } from '../context/AuthContext';
import { formatRelativeTime } from '../utils/date';
import type { NotificationItem } from '../types/api';

function NotificationIcon({ type }: { type: NotificationItem['type'] }) {
  if (type === 'POST_LIKED') {
    return (
      <span className="flex h-9 w-9 shrink-0 items-center justify-center border border-[#E2E2DD] bg-[#F6F6F4] text-[#B8431F]">
        <Heart className="h-4 w-4" />
      </span>
    );
  }
  if (type === 'COMMENT_ADDED') {
    return (
      <span className="flex h-9 w-9 shrink-0 items-center justify-center border border-[#E2E2DD] bg-[#F6F6F4] text-[#0F0F0F]">
        <MessageSquare className="h-4 w-4" />
      </span>
    );
  }
  return (
    <span className="flex h-9 w-9 shrink-0 items-center justify-center border border-[#E2E2DD] bg-[#F6F6F4] text-[#0F0F0F]">
      <UserPlus className="h-4 w-4" />
    </span>
  );
}

export function NotificationsPage() {
  const { user } = useAuth();
  const [page, setPage] = useState(0);

  const { data, isLoading, error } = useQuery({
    queryKey: ['notifications', user?.userId, page],
    queryFn: () => notificationApi.getForUser(user!.userId, page, 15),
    enabled: Boolean(user?.userId),
  });

  return (
    <div className="space-y-5">
      <div className="border-b border-[#E2E2DD] pb-4">
        <p className="font-mono-num text-[11px] uppercase tracking-wider text-[#686864]">(02) Activity</p>
        <h1 className="mt-1 text-3xl font-semibold tracking-[-0.03em] text-[#0F0F0F]">
          Notifications
        </h1>
      </div>

      {isLoading && (
        <div className="space-y-3">
          {[1, 2, 3].map((n) => (
            <div key={n} className="h-16 animate-pulse border border-[#E2E2DD] bg-white/70" />
          ))}
        </div>
      )}

      {error && (
        <div className="border border-[#B8431F] bg-[#B8431F]/8 p-4 text-sm text-[#B8431F]">
          {getErrorMessage(error)}
        </div>
      )}

      {!isLoading && !error && data?.content.length === 0 && (
        <div className="border border-[#E2E2DD] bg-white p-8 text-center text-sm text-[#686864]">
          All caught up. No notifications yet.
        </div>
      )}

      <div className="space-y-2.5">
        {data?.content.map((item) => {
          const target = item.referenceId
            ? `/posts/${item.referenceId}`
            : `/profile/id/${item.actorId}`;
          return (
            <Link
              key={item.id}
              to={target}
              className="flex items-center gap-4 border border-[#E2E2DD] bg-white p-4 hover:border-[#0F0F0F] transition-colors"
            >
              <NotificationIcon type={item.type} />
              <div className="min-w-0 flex-1">
                <p className="text-sm font-medium text-[#0F0F0F]">{item.message}</p>
                <p className="mt-0.5 font-mono-num text-[11px] text-[#686864]">
                  User #{item.actorId} • {formatRelativeTime(item.createdAt)}
                </p>
              </div>
              <span className="text-xs text-[#686864]">→</span>
            </Link>
          );
        })}
      </div>

      {data && data.totalPages > 1 && (
        <div className="flex items-center justify-between pt-2">
          <button
            type="button"
            disabled={data.first}
            onClick={() => setPage((p) => Math.max(0, p - 1))}
            className="border border-[#E2E2DD] bg-white px-3 py-1.5 text-xs text-[#0F0F0F] disabled:opacity-40"
          >
            Previous
          </button>
          <span className="font-mono-num text-xs text-[#686864]">
            Page {data.number + 1} / {data.totalPages}
          </span>
          <button
            type="button"
            disabled={data.last}
            onClick={() => setPage((p) => p + 1)}
            className="border border-[#E2E2DD] bg-white px-3 py-1.5 text-xs text-[#0F0F0F] disabled:opacity-40"
          >
            Next
          </button>
        </div>
      )}
    </div>
  );
}
