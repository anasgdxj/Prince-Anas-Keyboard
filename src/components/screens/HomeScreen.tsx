import {
  ChevronLeft,
  Command,
  ExternalLink,
  Info,
  Languages,
  Palette,
  RefreshCw,
  Settings,
} from 'lucide-react';
import { OFFICIAL_LINKS } from '../../constants/themes';
import type { PageId } from '../../types';
import { BrandMark } from '../BrandMark';

interface HomeScreenProps {
  onNavigate: (page: PageId) => void;
  onFocusKeyboard: () => void;
  onOpenSetup: () => void;
}

interface ActionItem {
  page: PageId;
  title: string;
  description: string;
  Icon: typeof Settings;
}

const DASHBOARD_ACTIONS: ActionItem[] = [
  {
    page: 'settings',
    title: 'إعدادات الكتابة',
    description: 'الاقتراحات، الاهتزاز، الصوت وارتفاع الأزرار',
    Icon: Settings,
  },
  {
    page: 'themes',
    title: 'معرض المظاهر',
    description: 'ستة مظاهر مدمجة مع توافق الثيمات القديمة',
    Icon: Palette,
  },
  {
    page: 'languages',
    title: 'اللغات والزخرفة',
    description: 'اختيار لغة بداية لوحة المفاتيح',
    Icon: Languages,
  },
  {
    page: 'shortcuts',
    title: 'اختصارات النصوص',
    description: 'إضافة وتعديل وحذف اختصارات الكتابة',
    Icon: Command,
  },
  {
    page: 'updates',
    title: 'مركز التحديثات',
    description: 'إصدار التطبيق والقنوات الرسمية وسجل الإصدارات',
    Icon: RefreshCw,
  },
  {
    page: 'about',
    title: 'حول التطبيق',
    description: 'قنوات البرنس أنس والتحديثات الرسمية',
    Icon: Info,
  },
];

export function HomeScreen({ onNavigate, onFocusKeyboard, onOpenSetup }: HomeScreenProps) {
  return (
    <div className="flex flex-col gap-5 prince-enter">
      <div
        className="rounded-3xl border border-edge p-6"
        style={{
          background: 'linear-gradient(135deg, #263A52 0%, #0D1421 100%)',
        }}
      >
        <div className="flex items-start justify-between gap-4">
          <div>
            <p className="text-xs font-bold tracking-[0.22em] text-gold">PRINCE ANAS</p>
            <h1 className="mt-2.5 text-2xl font-bold text-ivory sm:text-[28px] [text-wrap:balance]">
              كيبورد البرنس أنس
            </h1>
            <p className="mt-1.5 text-sm text-muted">لوحة مفاتيح عربية وإنجليزية</p>
          </div>
          <BrandMark size={52} className="shrink-0" />
        </div>

        <div className="mt-5 flex flex-col gap-2.5 sm:flex-row">
          <button
            type="button"
            onClick={onFocusKeyboard}
            className="flex min-h-[50px] flex-1 items-center justify-center rounded-2xl bg-gold px-5 text-sm font-bold text-night transition-colors hover:bg-gold-hover active:scale-[0.99]"
          >
            تجربة الكيبورد الآن
          </button>
          <button
            type="button"
            onClick={onOpenSetup}
            className="flex min-h-[50px] flex-1 items-center justify-center rounded-2xl border border-edge bg-transparent px-5 text-sm font-semibold text-ivory transition-colors hover:bg-raised active:scale-[0.99]"
          >
            خطوات الإعداد
          </button>
        </div>
      </div>

      <div>
        <h2 className="mb-3 text-base font-bold text-ivory">إدارة لوحة المفاتيح</h2>
        <div className="grid grid-cols-1 gap-2.5 sm:grid-cols-2">
          {DASHBOARD_ACTIONS.map(({ page, title, description, Icon }) => (
            <button
              key={page}
              type="button"
              onClick={() => onNavigate(page)}
              className="group flex min-h-[76px] w-full items-center gap-3.5 rounded-2xl border border-edge bg-panel px-4 py-3.5 text-right transition-colors hover:border-gold/50 hover:bg-raised active:scale-[0.99]"
            >
              <span className="flex h-11 w-11 shrink-0 items-center justify-center rounded-full bg-raised text-gold transition-colors group-hover:bg-panel">
                <Icon className="h-5 w-5" />
              </span>
              <span className="min-w-0 flex-1">
                <span className="block text-[15px] font-semibold text-ivory">{title}</span>
                <span className="mt-0.5 block text-xs leading-snug text-muted">{description}</span>
              </span>
              <ChevronLeft className="h-5 w-5 shrink-0 text-gold transition-transform group-hover:-translate-x-0.5" />
            </button>
          ))}
        </div>
      </div>

      <a
        href={OFFICIAL_LINKS.telegram}
        target="_blank"
        rel="noopener noreferrer"
        className="inline-flex min-h-[44px] items-center gap-2 self-start text-sm font-semibold text-gold transition-opacity hover:opacity-85"
      >
        <span>قناة التحديثات الرسمية على Telegram</span>
        <ExternalLink className="h-4 w-4" />
      </a>
    </div>
  );
}
