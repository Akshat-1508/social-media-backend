import { useState } from 'react';
import { Link, NavLink, Outlet, useNavigate } from 'react-router-dom';
import { Bell, Home, LogOut, Search, User } from 'lucide-react';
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

  const navLinkClass = ({ isActive }: { isActive: boolean }) =>
    `flex items-center gap-2 rounded-xl px-3.5 py-2 text-sm font-medium transition-colors ${
      isActive
        ? 'bg-indigo-600/20 text-indigo-300'
        : 'text-slate-300 hover:bg-slate-800/70 hover:text-white'
    }`;

  return (
    <div className="min-h-screen bg-slate-950 text-slate-100">
      <header className="sticky top-0 z-30 border-b border-slate-800/80 bg-slate-950/85 backdrop-blur-md">
        <div className="mx-auto flex max-w-5xl items-center justify-between gap-4 px-4 py-3">
          <Link to="/" className="flex items-center gap-2 text-lg font-bold tracking-tight text-white">
            <span className="flex h-8 w-8 items-center justify-center rounded-lg bg-gradient-to-br from-indigo-500 to-violet-600 text-sm font-black">
              P
            </span>
            <span>Pulse</span>
          </Link>

          <form onSubmit={handleSearch} className="hidden sm:flex flex-1 max-w-xs relative">
            <Search className="pointer-events-none absolute left-3 top-2.5 h-4 w-4 text-slate-500" />
            <input
              type="text"
              value={searchQuery}
              onChange={(e) => setSearchQuery(e.target.value)}
              placeholder="Find @username..."
              className="w-full rounded-xl border border-slate-800 bg-slate-900 py-1.5 pl-9 pr-3 text-sm text-slate-100 placeholder-slate-500 focus:border-indigo-500 focus:outline-none"
            />
          </form>

          <nav className="flex items-center gap-1.5">
            <NavLink to="/" end className={navLinkClass}>
              <Home className="h-4 w-4" />
              <span className="hidden sm:inline">Feed</span>
            </NavLink>
            <NavLink to="/notifications" className={navLinkClass}>
              <Bell className="h-4 w-4" />
              <span className="hidden sm:inline">Notifications</span>
            </NavLink>
            {profile && (
              <NavLink to={`/profile/${encodeURIComponent(profile.username)}`} className={navLinkClass}>
                <User className="h-4 w-4" />
                <span className="hidden sm:inline">@{profile.username}</span>
              </NavLink>
            )}
            <button
              type="button"
              onClick={logout}
              title="Sign out"
              className="ml-1 flex items-center gap-1.5 rounded-xl px-3 py-2 text-sm font-medium text-slate-400 hover:bg-slate-800 hover:text-rose-400 transition-colors"
            >
              <LogOut className="h-4 w-4" />
              <span className="hidden md:inline">Logout</span>
            </button>
          </nav>
        </div>
      </header>

      <main className="mx-auto max-w-2xl px-4 py-6">
        <Outlet />
      </main>
    </div>
  );
}
