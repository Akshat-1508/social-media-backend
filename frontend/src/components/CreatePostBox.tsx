import { useState } from 'react';
import { useMutation, useQueryClient } from '@tanstack/react-query';
import { Image as ImageIcon, Send } from 'lucide-react';
import { postApi } from '../api/endpoints';
import { getErrorMessage } from '../api/client';
import { useAuth } from '../context/AuthContext';

export function CreatePostBox() {
  const { user } = useAuth();
  const queryClient = useQueryClient();
  const [content, setContent] = useState('');
  const [mediaUrl, setMediaUrl] = useState('');
  const [showMediaInput, setShowMediaInput] = useState(false);
  const [error, setError] = useState<string | null>(null);
  const [postedNotice, setPostedNotice] = useState(false);

  const mutation = useMutation({
    mutationFn: () => postApi.create(content.trim(), mediaUrl),
    onSuccess: () => {
      setContent('');
      setMediaUrl('');
      setShowMediaInput(false);
      setError(null);
      setPostedNotice(true);
      setTimeout(() => setPostedNotice(false), 3000);
      if (user) {
        void queryClient.invalidateQueries({ queryKey: ['author-posts', user.userId] });
        void queryClient.invalidateQueries({ queryKey: ['feed', user.userId] });
      }
    },
    onError: (err) => setError(getErrorMessage(err)),
  });

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    if (!content.trim()) return;
    mutation.mutate();
  };

  return (
    <form
      onSubmit={handleSubmit}
      className="rounded-2xl border border-slate-800 bg-slate-900/80 p-4 shadow-sm"
    >
      <textarea
        value={content}
        onChange={(e) => setContent(e.target.value)}
        placeholder="Share something with your followers..."
        maxLength={2000}
        rows={3}
        className="w-full resize-none rounded-xl border border-slate-800 bg-slate-950/70 p-3 text-sm text-slate-100 placeholder-slate-500 focus:border-indigo-500 focus:outline-none"
      />

      {showMediaInput && (
        <input
          type="url"
          value={mediaUrl}
          onChange={(e) => setMediaUrl(e.target.value)}
          placeholder="Optional image URL (https://...)"
          className="mt-2.5 w-full rounded-xl border border-slate-800 bg-slate-950/70 px-3 py-2 text-sm text-slate-100 placeholder-slate-500 focus:border-indigo-500 focus:outline-none"
        />
      )}

      {error && <p className="mt-2 text-xs text-rose-400">{error}</p>}
      {postedNotice && (
        <p className="mt-2 text-xs text-emerald-400">
          Post published! Followers will see it in their feed.
        </p>
      )}

      <div className="mt-3 flex items-center justify-between">
        <button
          type="button"
          onClick={() => setShowMediaInput((v) => !v)}
          className="inline-flex items-center gap-1.5 rounded-lg px-2.5 py-1.5 text-xs font-medium text-slate-400 hover:bg-slate-800 hover:text-slate-200 transition-colors"
        >
          <ImageIcon className="h-4 w-4" />
          <span>{showMediaInput ? 'Hide image URL' : 'Add image URL'}</span>
        </button>

        <div className="flex items-center gap-3">
          <span className="text-xs text-slate-500">{content.length}/2000</span>
          <button
            type="submit"
            disabled={!content.trim() || mutation.isPending}
            className="inline-flex items-center gap-1.5 rounded-xl bg-indigo-600 px-4 py-2 text-sm font-semibold text-white hover:bg-indigo-500 disabled:cursor-not-allowed disabled:opacity-50 transition-colors"
          >
            <Send className="h-3.5 w-3.5" />
            <span>{mutation.isPending ? 'Posting...' : 'Post'}</span>
          </button>
        </div>
      </div>
    </form>
  );
}
