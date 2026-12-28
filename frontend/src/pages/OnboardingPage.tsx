import { useState } from 'react';
import { getErrorMessage } from '../api/client';
import { profileApi } from '../api/endpoints';
import { useAuth } from '../context/AuthContext';

export function OnboardingPage() {
  const { user, setProfile, logout } = useAuth();
  const [username, setUsername] = useState('');
  const [bio, setBio] = useState('');
  const [error, setError] = useState<string | null>(null);
  const [submitting, setSubmitting] = useState(false);

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    if (!username.trim()) return;
    setError(null);
    setSubmitting(true);
    try {
      const created = await profileApi.create(username.trim(), bio.trim());
      setProfile(created);
    } catch (err) {
      setError(getErrorMessage(err));
    } finally {
      setSubmitting(false);
    }
  };

  return (
    <div className="flex min-h-screen items-center justify-center bg-[#F6F6F4] px-4">
      <div className="w-full max-w-md border border-[#0F0F0F] bg-white p-8">
        <div className="flex items-center justify-between border-b border-[#E2E2DD] pb-4 text-xs text-[#686864]">
          <span>Profile Setup</span>
          <span className="font-mono-num">(01)</span>
        </div>

        <h1 className="mt-6 text-3xl font-semibold tracking-[-0.03em] text-[#0F0F0F]">
          Claim your handle.
        </h1>
        <p className="mt-2 text-sm text-[#686864]">
          Signed in as <span className="font-medium text-[#0F0F0F]">{user?.email}</span>.
        </p>

        <form onSubmit={handleSubmit} className="mt-6 space-y-4">
          <div>
            <label className="mb-1.5 block text-xs font-medium uppercase tracking-wider text-[#686864]">
              Username
            </label>
            <input
              type="text"
              required
              value={username}
              onChange={(e) => setUsername(e.target.value)}
              placeholder="johndoe"
              className="w-full border border-[#D4D4CE] bg-[#F6F6F4] px-3.5 py-2.5 text-sm text-[#0F0F0F] placeholder-[#9B9B94] focus:border-[#0F0F0F] focus:bg-white focus:outline-none"
            />
          </div>

          <div>
            <label className="mb-1.5 block text-xs font-medium uppercase tracking-wider text-[#686864]">
              Bio (optional)
            </label>
            <textarea
              rows={3}
              value={bio}
              onChange={(e) => setBio(e.target.value)}
              placeholder="Short introduction..."
              className="w-full resize-none border border-[#D4D4CE] bg-[#F6F6F4] px-3.5 py-2.5 text-sm text-[#0F0F0F] placeholder-[#9B9B94] focus:border-[#0F0F0F] focus:bg-white focus:outline-none"
            />
          </div>

          {error && (
            <div className="border border-[#B8431F] bg-[#B8431F]/8 px-3.5 py-2.5 text-xs font-medium text-[#B8431F]">
              {error}
            </div>
          )}

          <button
            type="submit"
            disabled={submitting || !username.trim()}
            className="w-full bg-[#0F0F0F] py-3 text-xs font-semibold uppercase tracking-[0.12em] text-white hover:bg-[#B8431F] disabled:opacity-50 transition-colors"
          >
            {submitting ? 'Saving...' : 'Complete Setup →'}
          </button>

          <button
            type="button"
            onClick={logout}
            className="w-full py-2 text-xs font-medium text-[#686864] hover:text-[#0F0F0F]"
          >
            Use a different account
          </button>
        </form>
      </div>
    </div>
  );
}
