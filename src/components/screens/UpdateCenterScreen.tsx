import { useState } from 'react';
import { ArrowRight, ExternalLink, Loader2, RefreshCw } from 'lucide-react';
import { APP_VERSION, OFFICIAL_LINKS } from '../../constants/themes';
import { compareReleaseVersions, fetchLatestRelease } from '../../services/updateCenter';
import type { PublishedRelease } from '../../types';

interface UpdateCenterScreenProps {
  onBack: () => void;
}

export function UpdateCenterScreen({ onBack }: UpdateCenterScreenProps) {
  const [checking, setChecking] = useState(false);
  const [status, setStatus] = useState('لم يتم التحقق من وجود إصدار أحدث في هذه الجلسة.');
  const [latestRelease, setLatestRelease] = useState<PublishedRelease | null>(null);

  const handleCheck = async () => {
    setChecking(true);
    setStatus('جارٍ الاتصال بـ GitHub...');
    try {
      const release = await fetchLatestRelease();
      setLatestRelease(release);
      if (!release) {
        setStatus('لا يوجد إصدار عام منشور حالياً في مستودع GitHub.');
      } else {
        const cmp = compareReleaseVersions(release.tagName, APP_VERSION);
        if (cmp > 0) {
          setStatus(`يتوفر إصدار أحدث: ${release.tagName}`);
        } else if (cmp === 0) {
          setStatus('هذا هو الإصدار المنشور المطابق للإصدار المثبّت.');
        } else {
          setStatus('آخر إصدار منشور أقدم من الإصدار المثبّت؛ لا تُجرِ خفضاً للإصدار.');
        }
      }
    } catch (error) {
      setLatestRelease(null);
      setStatus(error instanceof Error ? error.message : 'تعذر فحص التحديثات.');
    } finally {
      setChecking(false);
    }
  };

  return (
    <div className="flex flex-col gap-4 prince-enter">
      <div className="flex items-center justify-between gap-3 pb-1">
        <button
          type="button"
          onClick={onBack}
          className="inline-flex min-h-[44px] items-center gap-1.5 rounded-xl px-2 text-sm font-semibold text-gold transition-colors hover:bg-panel"
        >
          <ArrowRight className="h-4 w-4" />
          <span>رجوع</span>
        </button>
        <h1 className="text-xl font-bold text-ivory">مركز التحديثات</h1>
        <span className="w-16" aria-hidden="true" />
      </div>

      <div className="rounded-2xl border border-edge bg-panel p-5">
        <p className="text-[11px] font-bold tracking-[0.16em] text-gold">PRINCE ANAS KEYBOARD</p>
        <p className="mt-2.5 text-lg font-bold text-ivory">
          الإصدار المثبّت: <span className="font-mono tabular-nums">{APP_VERSION}</span>
        </p>
        <p className="mt-1.5 text-xs leading-relaxed text-muted">
          يقرأ مركز التحديثات بيانات آخر إصدار عام منشور في GitHub عبر HTTPS.
        </p>
      </div>

      <button
        type="button"
        disabled={checking}
        onClick={handleCheck}
        className="flex min-h-[50px] w-full items-center justify-center gap-2 rounded-2xl bg-gold px-5 text-sm font-bold text-night transition-colors hover:bg-gold-hover disabled:opacity-60"
      >
        {checking ? (
          <Loader2 className="h-4 w-4 animate-spin" />
        ) : (
          <RefreshCw className="h-4 w-4" />
        )}
        <span>{checking ? 'جارٍ التحقق...' : 'التحقق من آخر إصدار'}</span>
      </button>

      <p className="px-1 text-xs leading-relaxed text-muted">{status}</p>

      {latestRelease && (
        <div className="rounded-2xl border border-edge bg-panel p-5">
          <p className="text-xs font-semibold text-gold">آخر إصدار منشور</p>
          <h2 className="mt-1.5 text-lg font-bold text-ivory">{latestRelease.title}</h2>
          <p className="mt-0.5 font-mono text-xs text-muted">{latestRelease.tagName}</p>
          <p className="mt-2 text-xs text-muted">
            {latestRelease.apkAssetName ?? 'لم يُعثر على ملف APK ضمن أصول هذا الإصدار.'}
          </p>
          {latestRelease.apkAssetSize !== null && (
            <p className="mt-0.5 font-mono text-xs text-muted tabular-nums">
              حجم APK: {(latestRelease.apkAssetSize / (1024 * 1024)).toFixed(2)} MB
            </p>
          )}
          {latestRelease.summary && (
            <p className="mt-3 whitespace-pre-wrap text-xs leading-relaxed text-ivory">
              {latestRelease.summary}
            </p>
          )}
          <div className="mt-4 flex flex-col gap-2">
            {latestRelease.apkAssetUrl && (
              <a
                href={latestRelease.apkAssetUrl}
                target="_blank"
                rel="noopener noreferrer"
                className="flex min-h-[46px] w-full items-center justify-center gap-2 rounded-xl bg-gold px-4 text-sm font-bold text-night transition-colors hover:bg-gold-hover"
              >
                <span>تنزيل APK الرسمي</span>
                <ExternalLink className="h-4 w-4" />
              </a>
            )}
            <a
              href={latestRelease.pageUrl}
              target="_blank"
              rel="noopener noreferrer"
              className="flex min-h-[46px] w-full items-center justify-center gap-2 rounded-xl bg-[#30435B] px-4 text-sm font-semibold text-ivory transition-colors hover:bg-edge"
            >
              <span>فتح صفحة الإصدار</span>
              <ExternalLink className="h-4 w-4" />
            </a>
          </div>
        </div>
      )}

      <div className="rounded-2xl border border-edge bg-panel p-5">
        <h2 className="text-sm font-semibold text-ivory">قناة Telegram الرسمية</h2>
        <p className="mt-1 font-mono text-xs text-gold">{OFFICIAL_LINKS.telegramHandle}</p>
        <a
          href={OFFICIAL_LINKS.telegram}
          target="_blank"
          rel="noopener noreferrer"
          className="mt-3 flex min-h-[46px] w-full items-center justify-center gap-2 rounded-xl bg-[#30435B] px-4 text-sm font-semibold text-ivory transition-colors hover:bg-edge"
        >
          <span>فتح قناة التحديثات</span>
          <ExternalLink className="h-4 w-4" />
        </a>
      </div>

      <p className="text-[11px] leading-relaxed text-muted">
        لا يثبت التطبيق ملفات APK تلقائياً. نزّل من صفحة الإصدار الرسمية فقط، ولا تحذف النسخة
        الحالية؛ Android سيتحقق من توافق توقيع APK قبل قبول التحديث.
      </p>
    </div>
  );
}
