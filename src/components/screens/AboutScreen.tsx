import { ArrowRight, ExternalLink } from 'lucide-react';
import { APP_VERSION, APPLICATION_ID, OFFICIAL_LINKS } from '../../constants/themes';
import { BrandMark } from '../BrandMark';

interface AboutScreenProps {
  onBack: () => void;
}

const SOCIAL_LINKS = [
  {
    title: 'قناة التحديثات الرسمية على Telegram',
    subtitle: OFFICIAL_LINKS.telegramHandle,
    href: OFFICIAL_LINKS.telegram,
  },
  {
    title: 'Instagram',
    subtitle: OFFICIAL_LINKS.instagramHandle,
    href: OFFICIAL_LINKS.instagram,
  },
  {
    title: 'YouTube',
    subtitle: OFFICIAL_LINKS.youtubeHandle,
    href: OFFICIAL_LINKS.youtube,
  },
];

export function AboutScreen({ onBack }: AboutScreenProps) {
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
        <h1 className="text-xl font-bold text-ivory">حول التطبيق</h1>
        <span className="w-16" aria-hidden="true" />
      </div>

      <div className="flex flex-col items-center rounded-3xl border border-edge bg-panel px-6 py-7 text-center">
        <BrandMark size={64} />
        <p className="mt-4 text-xs font-bold tracking-[0.2em] text-gold">PRINCE ANAS</p>
        <h2 className="mt-2 text-2xl font-bold text-ivory">كيبورد البرنس أنس</h2>
        <p className="mt-2 max-w-sm text-sm leading-relaxed text-muted">
          لوحة مفاتيح عربية وإنجليزية بمحرك اقتراحات محلي.
        </p>
        <p className="mt-3 font-mono text-xs text-muted tabular-nums">
          {APPLICATION_ID} · v{APP_VERSION}
        </p>
      </div>

      <div className="flex flex-col gap-2.5">
        {SOCIAL_LINKS.map((item) => (
          <a
            key={item.href}
            href={item.href}
            target="_blank"
            rel="noopener noreferrer"
            className="flex min-h-[64px] w-full items-center justify-between gap-3 rounded-2xl border border-edge bg-panel px-4 py-3.5 transition-colors hover:border-gold/50 hover:bg-raised"
          >
            <div>
              <p className="text-sm font-semibold text-ivory">{item.title}</p>
              <p className="mt-0.5 font-mono text-xs text-gold">{item.subtitle}</p>
            </div>
            <ExternalLink className="h-4 w-4 shrink-0 text-muted" />
          </a>
        ))}
      </div>
    </div>
  );
}
