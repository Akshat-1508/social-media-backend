import { useState } from 'react';
import { getErrorMessage } from '../api/client';
import { useAuth } from '../context/AuthContext';

export function AuthPage() {
  const { login, register } = useAuth();
  const [mode, setMode] = useState<'login' | 'register'>('login');
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [error, setError] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false);

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setError(null);
    setSubmitting(true);
    try {
      if (mode === 'login') {
        await login(email.trim(), password);
      } else {
        await register(email.trim(), password);
      }
    } catch (err) {
      setError(getErrorMessage(err));
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="min-h-screen bg-[#F6F6F4] text-[#0F0F0F] grid lg:grid-cols-12">
      {/* Left editorial hero */}
      <div className="relative flex flex-col justify-between bg-[#140B08] text-[#F6F6F4] p-8 sm:p-12 lg:col-span-7 overflow-hidden">
        <div
          className="pointer-events-none absolute inset-0 opacity-85"
          style={{
            background:
              'radial-gradient(circle at 72% 35%, rgba(184, 67, 31, 0.55) 0%, rgba(78, 28, 15, 0.45) 38%, rgba(15, 12, 11, 0.96) 78%)',
          }}
        />
        <div
          className="pointer-events-none absolute inset-0 opacity-20"
          style={{
            backgroundImage:
              'linear-gradient(to right, rgba(255,255,255,0.12) 1px, transparent 1px), linear-gradient(to bottom, rgba(255,255,255,0.12) 1px, transparent 1px)',
            backgroundSize: '88px 88px',
          }}
        />

        <div className="relative z-10 flex items-center justify-between border-b border-white/15 pb-5">
          <span className="text-sm font-semibold tracking-tight">Pulse®</span>
          <span className="font-mono-num text-xs text-white/60">Selected Conversations (01)</span>
        </div>

        <div className="relative z-10 my-14 max-w-xl">
          <p className="mb-6 text-xs uppercase tracking-[0.18em] text-white/60">
            Independent Social Network
          </p>
          <h1 className="text-5xl sm:text-7xl font-semibold tracking-[-0.04em] leading-[0.95] text-white">
            Your Feed
            <br />
            Needs Us.
          </h1>
          <p className="mt-6 max-w-md text-sm leading-relaxed text-white/75">
            Real-time posts, ranked conversations, and direct connections — built without algorithmic noise.
          </p>
        </div>

        <div className="relative z-10 flex items-center justify-between border-t border-white/15 pt-5 text-xs text-white/60">
          <span>Rooted in signal, not clutter.</span>
          <span className="font-mono-num">(01)</span>
        </div>
      </div>

      {/* Right Swiss form panel */}
      <div className="flex flex-col justify-between bg-white p-8 sm:p-12 lg:col-span-5 border-l border-[#E2E2DD]">
        <div className="flex items-center justify-between border-b border-[#E2E2DD] pb-5 text-xs text-[#686864]">
          <span>Access</span>
          <span className="font-mono-num">{mode === 'login' ? '01 / Sign In' : '02 / Register'}</span>
        </div>

        <div className="my-auto py-10 max-w-sm w-full mx-auto">
          <h2 className="text-3xl font-semibold tracking-[-0.03em] text-[#0F0F0F]">
            {mode === 'login' ? 'Sign in to Pulse' : 'Create an account'}
          </h2>
          <p className="mt-2 text-sm text-[#686864]">
            {mode === 'login'
              ? 'Enter your credentials to open your feed.'
              : 'Register with your email to claim a handle.'}
          </p>

          <div className="mt-7 grid grid-cols-2 border border-[#0F0F0F]">
            <button
              type="button"
              onClick={() => {
                setMode('login');
                setError(null);
              }}
              className={`py-2.5 text-xs font-semibold uppercase tracking-wider transition-colors ${
                mode === 'login'
                  ? 'bg-[#0F0F0F] text-white'
                  : 'bg-white text-[#0F0F0F] hover:bg-[#F6F6F4]'
              }`}
            >
              Sign In
            </button>
            <button
              type="button"
              onClick={() => {
                setMode('register');
                setError(null);
              }}
              className={`py-2.5 text-xs font-semibold uppercase tracking-wider transition-colors border-l border-[#0F0F0F] ${
                mode === 'register'
                  ? 'bg-[#0F0F0F] text-white'
                  : 'bg-white text-[#0F0F0F] hover:bg-[#F6F6F4]'
              }`}
            >
              Register
            </button>
          </div>

          <form onSubmit={handleSubmit} className="mt-6 space-y-5">
            <div>
              <label className="mb-1.5 block text-xs font-medium uppercase tracking-wider text-[#686864]">
                Email
              </label>
              <input
                type="email"
                required
                value={email}
                onChange={(e) => setEmail(e.target.value)}
                placeholder="name@domain.com"
                className="w-full border border-[#D4D4CE] bg-[#F6F6F4] px-3.5 py-2.5 text-sm text-[#0F0F0F] placeholder-[#9B9B94] focus:border-[#0F0F0F] focus:bg-white focus:outline-none"
              />
            </div>

            <div>
              <label className="mb-1.5 block text-xs font-medium uppercase tracking-wider text-[#686864]">
                Password {mode === 'register' && <span className="normal-case">(min 8 chars)</span>}
              </label>
              <input
                type="password"
                required
                minLength={mode === 'register' ? 8 : 1}
                value={password}
                onChange={(e) => setPassword(e.target.value)}
                placeholder="••••••••"
                className="w-full border border-[#D4D4CE] bg-[#F6F6F4] px-3.5 py-2.5 text-sm text-[#0F0F0F] placeholder-[#9B9B94] focus:border-[#0F0F0F] focus:bg-white focus:outline-none"
              />
            </div>

            {error && (
              <div className="border border-[#B8431F] bg-[#B8431F]/8 px-3.5 py-2.5 text-xs font-medium text-[#B8431F]">
                {error}
              </div>
            )}

            <button
              type="submit"
              disabled={submitting}
              className="w-full bg-[#0F0F0F] py-3 text-xs font-semibold uppercase tracking-[0.12em] text-white hover:bg-[#B8431F] disabled:opacity-50 transition-colors"
            >
              {submitting
                ? 'Processing...'
                : mode === 'login'
                ? 'Enter Pulse →'
                : 'Create Account →'}
            </button>
          </form>
        </div>

        <div className="flex items-center justify-between border-t border-[#E2E2DD] pt-5 text-xs text-[#686864]">
          <span>Pulse Editorial</span>
          <span>2026</span>
        </div>
      </div>
    </div>
  );
}
