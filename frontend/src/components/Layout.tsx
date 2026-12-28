import { useState } from 'react';
import { Link, NavLink, Outlet, useNavigate } from 'react-router-dom';
import { Search } from 'lucide-react';
import { useAuth } from '../context/AuthContext';

export function Layout() {
  const { profile, logout } = useAuth();
  const [searchQuery, setSearchQuery] = useState('');
  const navigate = useNavigate();

  const handleSearch = (e: React.FormEvent) => {
    e.preventDefault();
    const trimmed = searchQuery.trim().replace(/^@/, '');
    if (!trimmed) return;
    setSearchQuery('');
    navigate(`/profile/${encodeURIComponent(trimmed)}`);
  };

  const navClass = ({ isActive }: { isActive: boolean }) =>
    `text-xs font-medium tracking-wide transition-colors ${
      isActive ? 'text-[#0F0F0F] underline underline-offset-4' : 'text-[#686864] hover:text-[#0F0F0F]'
    }`;

  return (
    <div className="min-h-screen bg-[#F6F6F4] text-[#0F0F0F] flex flex-col">
      <header className="sticky top-0 z-30 border-b border-[#E2E2DD] bg-[#F6F6F4]/95 backdrop-blur-sm">
        <div className="mx-auto flex max-w-5xl items-center justify-between gap-4 px-5 py-3.5">
          <Link to="/" className="text-base font-bold tracking-[-0.03em] text-[#0F0F0F]">
            Pulse®
          </Link>

          <form onSubmit={handleSearch} className="hidden sm:flex flex-1 max-w-xs relative">
            <Search className="pointer-events-none absolute left-3 top-2.5 h-3.5 w-3.5 text-[#686864]" />
            <input
              type="text"
              value={searchQuery}
              onChange={(e) => setSearchQuery(e.target.value)}
              placeholder="Find @username"
              className="w-full border border-[#D4D4CE] bg-white py-1.5 pl-8 pr-3 text-xs text-[#0F0F0F] placeholder-[#9B9B94] focus:border-[#0F0F0F] focus:outline-none"
            />
          </form>

          <nav className="flex items-center gap-2.5">
            <NavLink to="/" end className={navClass}>
              Feed
            </NavLink>
            <span className="text-xs text-[#C6C6C0]">/</span>
            <NavLink to="/notifications" className={navClass}>
              Notifications
            </NavLink>
            {profile && (
              <>
                <span className="text-xs text-[#C6C6C0]">/</span>
                <NavLink to={`/profile/${encodeURIComponent(profile.username)}`} className={navClass}>
                  @{profile.username}
                </NavLink>
              </>
            )}
            <button
              type="button"
              onClick={logout}
              className="ml-2 bg-[#0F0F0F] px-3 py-1.5 text-[11px] font-semibold uppercase tracking-wider text-white hover:bg-[#B8431F] transition-colors"
            >
              Sign Out
            </button>
          </nav>
        </div>
      </header>

      <main className="mx-auto w-full max-w-3xl flex-1 px-5 py-8">
        <Outlet />
      </main>

      <footer className="border-t border-[#E2E2DD] bg-white">
        <div className="mx-auto flex max-w-5xl items-center justify-between px-5 py-4 text-xs text-[#686864]">
          <span>Pulse® — Independent Social</span>
          <span className="font-mono-num">Spring Microservices • 2026</span>
        </div>
      </footer>
    </div>
  );
}
