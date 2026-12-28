import { useState } from 'react';
import { Link } from 'react-router-dom';
import { useQuery } from '@tanstack/react-query';
import { Heart, MessageCircle, UserPlus } from 'lucide-react';
import { notificationApi } from '../api/endpoints';
import { getErrorMessage } from '../api/client';
import { useAuth } from '../context/AuthContext';
import { formatRelativeTime } from '../utils/date';
import type { NotificationItem } from '../types/api';

function NotificationIcon({ type }: { type: NotificationItem['type'] }) {
  if (type === 'POST_LIKED') {
    return (
      <span className="flex h-9 w-9 shrink-0 items-center justify-center rounded-full bg-rose-500/15 text-rose-400">
        <Heart className="h-4 w-4" />
      </span>
    );
  }
  if (type === 'COMMENT_ADDED') {
    return (
      <span className="flex h-9 w-9 shrink-0 items-center justify-center rounded-full bg-indigo-500/15 text-indigo-400">
        <MessageCircle className="h-4 w-4" />
      </span>
    );
  }
  return (
    <span className="flex h-9 w-9 shrink-0 items-center justify-center rounded-full bg-emerald-500/15 text-emerald-400">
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
    <div className="space-y-4">
      <h1 className="text-lg font-bold text-white">Notifications</h1>

      {isLoading && (
        <div className="space-y-3">
          {[1, 2, 3].map((n) => (
            <div key={n} className="h-16 animate-pulse rounded-2xl border border-slate-800 bg-slate-900/50" />
          ))}
        </div>
      )}

      {error && (
        <div className="rounded-2xl border border-rose-500/30 bg-rose-500/10 p-4 text-sm text-rose-300">
          {getErrorMessage(error)}
        </div>
      )}

      {!isLoading && !error && data?.content.length === 0 && (
        <div className="rounded-2xl border border-slate-800 bg-slate-900/40 p-8 text-center text-sm text-slate-400">
          You&apos;re all caught up! No notifications yet.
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
              className="flex items-center gap-3.5 rounded-2xl border border-slate-800/80 bg-slate-900/70 p-4 hover:border-slate-700 transition-colors"
            >
              <NotificationIcon type={item.type} />
              <div className="min-w-0 flex-1">
                <p className="text-sm text-slate-100">{item.message}</p>
                <p className="mt-0.5 text-xs text-slate-400">
                  User #{item.actorId} • {formatRelativeTime(item.createdAt)}
                </p>
              </div>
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
            className="rounded-lg border border-slate-800 px-3 py-1.5 text-xs text-slate-300 disabled:opacity-40"
          >
            Previous
          </button>
          <span className="text-xs text-slate-400">
            Page {data.number + 1} of {data.totalPages}
          </span>
          <button
            type="button"
            disabled={data.last}
            onClick={() => setPage((p) => p + 1)}
            className="rounded-lg border border-slate-800 px-3 py-1.5 text-xs text-slate-300 disabled:opacity-40"
          >
            Next
          </button>
        </div>
      )}
    </div>
  );
}
