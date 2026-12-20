import { useEffect } from 'react';
import { X } from 'lucide-react';

interface ToastBannerProps {
  message: string | null;
  tone?: 'neutral' | 'error';
  onDismiss: () => void;
}

export function ToastBanner({ message, tone = 'neutral', onDismiss }: ToastBannerProps) {
  useEffect(() => {
    if (!message) return;
    const timer = window.setTimeout(onDismiss, 3600);
    return () => window.clearTimeout(timer);
  }, [message, onDismiss]);

  if (!message) return null;

  return (
    <div
      role="status"
      aria-live="polite"
      className="fixed bottom-5 left-1/2 z-50 w-[calc(100%-2rem)] max-w-md -translate-x-1/2 prince-enter"
    >
      <div
        className={`flex items-center justify-between gap-3 rounded-xl border px-4 py-3 text-sm shadow-xl ${
          tone === 'error'
            ? 'border-[#ff8d86]/40 bg-[#2a1719] text-[#ffd7d4]'
            : 'border-gold/40 bg-panel text-ivory'
        }`}
      >
        <span className="leading-relaxed">{message}</span>
        <button
          type="button"
          onClick={onDismiss}
          aria-label="إغلاق التنبيه"
          className="flex h-8 w-8 shrink-0 items-center justify-center rounded-lg text-muted transition-colors hover:bg-raised hover:text-ivory"
        >
          <X className="h-4 w-4" />
        </button>
      </div>
    </div>
  );
}
