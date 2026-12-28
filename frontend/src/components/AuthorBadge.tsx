import { Link } from 'react-router-dom';
import { useQuery } from '@tanstack/react-query';
import { profileApi } from '../api/endpoints';

interface AuthorBadgeProps {
  authorId: number;
  subtitle?: string;
}

export function AuthorBadge({ authorId, subtitle }: AuthorBadgeProps) {
  const { data: profile } = useQuery({
    queryKey: ['profile-by-auth', authorId],
    queryFn: () => profileApi.getByAuthUserId(authorId),
    staleTime: 5 * 60 * 1000,
    retry: false,
  });

  const displayName = profile?.username ?? `user_${authorId}`;
  const initial = displayName.slice(0, 1).toUpperCase();
  const profileLink = profile ? `/profile/${encodeURIComponent(profile.username)}` : `/profile/id/${authorId}`;

  return (
    <Link to={profileLink} className="group flex items-center gap-3">
      <div className="flex h-10 w-10 shrink-0 items-center justify-center rounded-full bg-gradient-to-br from-indigo-500 to-violet-600 text-sm font-semibold text-white shadow-sm">
        {initial}
      </div>
      <div className="min-w-0">
        <p className="truncate text-sm font-semibold text-slate-100 group-hover:text-indigo-400 transition-colors">
          @{displayName}
        </p>
        {subtitle && <p className="text-xs text-slate-400">{subtitle}</p>}
      </div>
    </Link>
  );
}
