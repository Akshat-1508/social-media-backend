import { useState } from 'react';
import { useMutation, useQueryClient } from '@tanstack/react-query';
import { Image as ImageIcon } from 'lucide-react';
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
    <form onSubmit={handleSubmit} className="border border-[#0F0F0F] bg-white p-5">
      <div className="mb-3 flex items-center justify-between text-[11px] uppercase tracking-wider text-[#686864]">
        <span>New Dispatch</span>
        <span className="font-mono-num">(01)</span>
      </div>

      <textarea
        value={content}
        onChange={(e) => setContent(e.target.value)}
        placeholder="Write something worth reading..."
        maxLength={2000}
        rows={3}
        className="w-full resize-none border border-[#E2E2DD] bg-[#F6F6F4] p-3 text-sm text-[#0F0F0F] placeholder-[#9B9B94] focus:border-[#0F0F0F] focus:bg-white focus:outline-none"
      />

      {showMediaInput && (
        <input
          type="url"
          value={mediaUrl}
          onChange={(e) => setMediaUrl(e.target.value)}
          placeholder="Optional image URL (https://...)"
          className="mt-2.5 w-full border border-[#E2E2DD] bg-[#F6F6F4] px-3 py-2 text-sm text-[#0F0F0F] placeholder-[#9B9B94] focus:border-[#0F0F0F] focus:bg-white focus:outline-none"
        />
      )}

      {error && <p className="mt-2 text-xs font-medium text-[#B8431F]">{error}</p>}
      {postedNotice && (
        <p className="mt-2 text-xs font-medium text-[#0F0F0F]">
          Published. Followers will receive it in their feed.
        </p>
      )}

      <div className="mt-3 flex items-center justify-between pt-1">
        <button
          type="button"
          onClick={() => setShowMediaInput((v) => !v)}
          className="inline-flex items-center gap-1.5 text-xs font-medium text-[#686864] hover:text-[#0F0F0F] transition-colors"
        >
          <ImageIcon className="h-3.5 w-3.5" />
          <span>{showMediaInput ? 'Hide image URL' : 'Attach image URL'}</span>
        </button>

        <div className="flex items-center gap-4">
          <span className="font-mono-num text-[11px] text-[#686864]">{content.length}/2000</span>
          <button
            type="submit"
            disabled={!content.trim() || mutation.isPending}
            className="bg-[#0F0F0F] px-4 py-2 text-xs font-semibold uppercase tracking-wider text-white hover:bg-[#B8431F] disabled:opacity-40 transition-colors"
          >
            {mutation.isPending ? 'Publishing...' : 'Publish →'}
          </button>
        </div>
      </div>
    </form>
  );
}
