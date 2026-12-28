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
      <div className="flex h-9 w-9 shrink-0 items-center justify-center border border-[#0F0F0F] bg-[#0F0F0F] text-xs font-semibold text-white group-hover:bg-[#B8431F] group-hover:border-[#B8431F] transition-colors">
        {initial}
      </div>
      <div className="min-w-0">
        <p className="truncate text-sm font-semibold tracking-tight text-[#0F0F0F] group-hover:text-[#B8431F] transition-colors">
          @{displayName}
        </p>
        {subtitle && <p className="font-mono-num text-[11px] text-[#686864]">{subtitle}</p>}
      </div>
    </Link>
  );
}
