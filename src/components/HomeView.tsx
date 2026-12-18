import { useState } from 'react';
import {
  ArrowLeft,
  ArrowRight,
  BookOpen,
  CheckCircle2,
  Hand,
  Info,
  Keyboard,
  Palette,
  SlidersHorizontal,
  X,
} from 'lucide-react';
import { AppSection, KeyboardPreferences, ThemeSkin } from '../types/keyboard';
import { PrinceAnasIcon } from './PrinceAnasIcon';

interface HomeViewProps {
  prefs: KeyboardPreferences;
  activeTheme: ThemeSkin;
  shortcutCount: number;
  themeCount: number;
  onSelectSection: (section: AppSection) => void;
  onUpdatePrefs: (patch: Partial<KeyboardPreferences>) => void;
}

export function HomeView({
  prefs,
  activeTheme,
  shortcutCount,
  themeCount,
  onSelectSection,
  onUpdatePrefs,
}: HomeViewProps) {
  const isAr = prefs.uiLanguage === 'ar';
  const [setupModal, setSetupModal] = useState<'enable' | 'select' | null>(null);
  const ForwardArrow = isAr ? ArrowLeft : ArrowRight;

  const destinationCards: {
    id: AppSection;
    titleAr: string;
    titleEn: string;
    descAr: string;
    descEn: string;
    meta: string;
    icon: typeof Keyboard;
  }[] = [
    {
      id: 'keyboard',
      titleAr: 'اختيار وتجربة الكيبورد',
      titleEn: 'Try & Test Keyboard',
      descAr: 'اكتب بالعربية والإنجليزية مع التوقعات، الضغط المطوّل، والتشكيل السريع.',
      descEn: 'Type in Arabic and English with predictions, long-press variants, and tashkeel.',
      meta: prefs.language === 'ar' ? 'العربية (AR)' : 'English (EN)',
      icon: Keyboard,
    },
    {
      id: 'settings',
      titleAr: 'إعدادات الكيبورد',
      titleEn: 'Keyboard Settings',
      descAr: 'تحكم في الارتفاع، الصوت، الاهتزاز، التصحيح التلقائي، وزمن الضغط المطوّل.',
      descEn: 'Customize height, sound, haptics, auto-capitalization, and long-press delay.',
      meta:
        prefs.keyboardHeight === 'compact'
          ? isAr ? 'مضغوط' : 'Compact'
          : prefs.keyboardHeight === 'tall'
          ? isAr ? 'مرتفع' : 'Tall'
          : isAr ? 'قياسي' : 'Standard',
      icon: SlidersHorizontal,
    },
    {
      id: 'gestures',
      titleAr: 'الإيماءات والتحكم',
      titleEn: 'Gestures & Control',
      descAr: 'خصّص السحب للأعلى والأسفل وتحريك المؤشر من شريط المسافة وجرّبها مباشرة.',
      descEn: 'Configure swipe actions and spacebar cursor tracking with an interactive pad.',
      meta: isAr ? 'تفاعلي' : 'Interactive',
      icon: Hand,
    },
    {
      id: 'themes',
      titleAr: 'مكتبة الثيمات',
      titleEn: 'Skins & Themes',
      descAr: 'اختر من بين عدة ثيمات فاخرة بلمسات ذهبية وكحلية مطابقة لهوية التطبيق.',
      descEn: 'Switch between refined dark, porcelain, emerald, and royal gold skins.',
      meta: `${themeCount} ${isAr ? 'ثيمات' : 'themes'}`,
      icon: Palette,
    },
    {
      id: 'dictionary',
      titleAr: 'القاموس والاختصارات',
      titleEn: 'Dictionary & Shortcuts',
      descAr: 'أضف عباراتك واختصاراتك الخاصة لتظهر مباشرة في شريط الاقتراحات.',
      descEn: 'Manage custom phrase expansions and domain shortcuts synced live.',
      meta: `${shortcutCount} ${isAr ? 'اختصار' : 'entries'}`,
      icon: BookOpen,
    },
    {
      id: 'about',
      titleAr: 'حول التطبيق والتقييم',
      titleEn: 'About & Channels',
      descAr: 'الهوية الرسمية، روابط التواصل الثلاثة، التقييم، وسياسة الخصوصية.',
      descEn: 'Official identity, three social links, rating, share dialog, and legal info.',
      meta: 'v1.0.0',
      icon: Info,
    },
  ];

  const isSetupDone = prefs.imeEnabledDemo && prefs.imeSelectedDemo;

  return (
    <section className="animate-pa-fade space-y-6">
      {/* Unified Announcement Strip */}
      <div className="flex flex-wrap items-center justify-between gap-3 rounded-xl border border-[#D9B566]/40 bg-[#141A3F] px-4 py-3 text-[#F3E2B3]">
        <div className="flex items-center gap-2.5 text-xs font-medium sm:text-sm">
          <span className="font-bold text-[#F8E9BE]">كيبورد البرنس أنس</span>
          <span className="opacity-50" aria-hidden="true">·</span>
          <span className="text-slate-200">
            {isAr
              ? 'هوية موحدة وتجربة كتابة عربية وإنجليزية متكاملة'
              : 'Unified identity and complete Arabic & English typing experience'}
          </span>
        </div>
        <button
          type="button"
          onClick={() => onSelectSection('about')}
          className="shrink-0 whitespace-nowrap text-xs font-semibold text-[#F3E2B3] underline-offset-4 hover:underline"
        >
          {isAr ? 'استعراض الهوية' : 'Identity Info'}
        </button>
      </div>

      {/* Hero Identity Card */}
      <div className="overflow-hidden rounded-3xl border border-slate-200 bg-white shadow-xs">
        <div className="grid grid-cols-1 items-center gap-8 p-6 sm:p-8 lg:grid-cols-12 lg:p-10">
          <div className="space-y-5 lg:col-span-8">
            <div className="flex items-center gap-4">
              <PrinceAnasIcon size={64} className="shrink-0 shadow-sm" />
              <div className="min-w-0">
                <h1 className="font-arabic text-2xl font-bold tracking-tight text-[#141A3F] sm:text-3xl">
                  {isAr ? 'كيبورد البرنس أنس' : 'Prince Anas Keyboard'}
                </h1>
                <div className="mt-1 flex flex-wrap items-center gap-2 text-xs text-slate-500">
                  <span className="font-latin font-medium">Prince Anas Keyboard</span>
                  <span aria-hidden="true">·</span>
                  <span className="font-mono-tabular">com.anasgdxj.princekeyboard</span>
                </div>
              </div>
            </div>

            <p className="max-w-2xl text-sm leading-relaxed text-slate-600 sm:text-base">
              {isAr
                ? 'تصميم ملكي موحّد يجمع بين السرعة والوضوح باللغتين العربية والإنجليزية، مع دعم التوقعات الذكية، الإيماءات المخصّصة، الضغط المطوّل على الحروف، والقاموس الشخصي.'
                : 'A unified royal navy and gold keyboard experience combining Arabic and English typing, live suggestions, customizable gestures, long-press variants, and a personal shortcut dictionary.'}
            </p>

            <div className="flex flex-wrap items-center gap-3 pt-1">
              <button
                type="button"
                onClick={() => onSelectSection('keyboard')}
                className="inline-flex min-h-[46px] items-center gap-2 whitespace-nowrap rounded-xl bg-[#141A3F] px-6 py-2.5 text-sm font-semibold text-[#F3E2B3] transition-colors hover:bg-[#222B63]"
              >
                <Keyboard className="h-4 w-4" />
                <span>{isAr ? 'جرّب الكيبورد الآن' : 'Open Keyboard Tester'}</span>
              </button>

              <button
                type="button"
                onClick={() => onSelectSection('themes')}
                className="inline-flex min-h-[46px] items-center gap-2 whitespace-nowrap rounded-xl border border-slate-200 bg-white px-5 py-2.5 text-sm font-semibold text-[#141A3F] transition-colors hover:border-[#D9B566] hover:bg-slate-50"
              >
                <Palette className="h-4 w-4" />
                <span>{isAr ? 'تصفح الثيمات' : 'Explore Themes'}</span>
              </button>
            </div>
          </div>

          {/* Active Theme Mini Summary Panel */}
          <div className="rounded-2xl border border-slate-200/80 bg-[#F5F6FA] p-5 lg:col-span-4">
            <div className="mb-3 flex items-center justify-between text-xs text-slate-500">
              <span className="font-semibold text-[#141A3F]">
                {isAr ? 'الثيم النشط' : 'Active Theme'}
              </span>
              <span className="font-mono-tabular">
                {isAr ? activeTheme.nameAr : activeTheme.nameEn}
              </span>
            </div>

            <div
              className="space-y-1.5 rounded-xl border p-3"
              style={{
                backgroundColor: activeTheme.boardBg,
                borderColor: activeTheme.boardBorder,
              }}
            >
              <div className="flex gap-1">
                {['ض', 'ص', 'ث', 'ق', 'ف', 'غ', 'ع'].map((ch) => (
                  <div
                    key={ch}
                    className="flex h-8 flex-1 items-center justify-center rounded-md text-xs font-semibold"
                    style={{
                      backgroundColor: activeTheme.keyBg,
                      color: activeTheme.keyText,
                      boxShadow: activeTheme.keyShadow,
                    }}
                  >
                    {ch}
                  </div>
                ))}
              </div>
              <div className="flex gap-1">
                <div
                  className="flex h-8 flex-[1.2] items-center justify-center rounded-md text-[11px] font-semibold"
                  style={{
                    backgroundColor: activeTheme.actionBg,
                    color: activeTheme.actionText,
                  }}
                >
                  EN
                </div>
                <div
                  className="flex h-8 flex-[4] items-center justify-center rounded-md text-[11px] font-semibold"
                  style={{
                    backgroundColor: activeTheme.keyBg,
                    color: activeTheme.keyText,
                    boxShadow: activeTheme.keyShadow,
                  }}
                >
                  {isAr ? 'كيبورد البرنس أنس' : 'Prince Anas Keyboard'}
                </div>
                <div
                  className="flex h-8 flex-[1.3] items-center justify-center rounded-md text-[11px] font-bold"
                  style={{
                    backgroundColor: activeTheme.accentBg,
                    color: activeTheme.accentText,
                  }}
                >
                  ↵
                </div>
              </div>
            </div>

            <div className="mt-4 flex items-center justify-between text-xs text-slate-600">
              <span>{isAr ? 'حالة الإعداد' : 'Setup status'}</span>
              <span className="font-semibold text-[#141A3F]">
                {isSetupDone
                  ? isAr ? 'جاهز للاستخدام' : 'Ready'
                  : isAr ? 'بانتظار التفعيل' : 'Needs activation'}
              </span>
            </div>
          </div>
        </div>
      </div>

      {/* 3-Step IME Activation Flow */}
      <div className="rounded-2xl border border-slate-200 bg-white p-5 sm:p-6">
        <div className="mb-4 flex flex-wrap items-center justify-between gap-2">
          <div>
            <h2 className="text-base font-bold text-[#141A3F]">
              {isAr ? 'خطوات تفعيل واختيار الكيبورد' : 'Enable & Select Keyboard Flow'}
            </h2>
            <p className="mt-0.5 text-xs text-slate-500">
              {isAr
                ? 'نفس مسار التفعيل داخل تطبيق أندرويد (معاينة تفاعلية داخل المتصفح)'
                : 'Interactive walkthrough mirroring the Android IME enable and select steps'}
            </p>
          </div>
          {isSetupDone && (
            <span className="inline-flex items-center gap-1.5 text-xs font-semibold text-emerald-700">
              <CheckCircle2 className="h-4 w-4" />
              {isAr ? 'اكتملت الخطوات' : 'Setup complete'}
            </span>
          )}
        </div>

        <div className="grid grid-cols-1 gap-3 md:grid-cols-3">
          <button
            type="button"
            onClick={() => setSetupModal('enable')}
            className={`flex min-h-[72px] items-center justify-between gap-3 rounded-xl border p-4 text-start transition-colors ${
              prefs.imeEnabledDemo
                ? 'border-emerald-200 bg-emerald-50/40'
                : 'border-slate-200 bg-slate-50/60 hover:border-[#141A3F]'
            }`}
          >
            <div>
              <div className="text-xs font-medium text-slate-500">
                {isAr ? 'الخطوة 1' : 'Step 1'}
              </div>
              <div className="mt-0.5 text-sm font-bold text-[#141A3F]">
                {isAr ? 'تفعيل في إدارة لوحات المفاتيح' : 'Enable in System Settings'}
              </div>
            </div>
            {prefs.imeEnabledDemo ? (
              <CheckCircle2 className="h-5 w-5 shrink-0 text-emerald-600" />
            ) : (
              <ForwardArrow className="h-4 w-4 shrink-0 text-slate-400" />
            )}
          </button>

          <button
            type="button"
            onClick={() => setSetupModal('select')}
            className={`flex min-h-[72px] items-center justify-between gap-3 rounded-xl border p-4 text-start transition-colors ${
              prefs.imeSelectedDemo
                ? 'border-emerald-200 bg-emerald-50/40'
                : 'border-slate-200 bg-slate-50/60 hover:border-[#141A3F]'
            }`}
          >
            <div>
              <div className="text-xs font-medium text-slate-500">
                {isAr ? 'الخطوة 2' : 'Step 2'}
              </div>
              <div className="mt-0.5 text-sm font-bold text-[#141A3F]">
                {isAr ? 'اختيار كيبورد البرنس أنس' : 'Select as Default Input'}
              </div>
            </div>
            {prefs.imeSelectedDemo ? (
              <CheckCircle2 className="h-5 w-5 shrink-0 text-emerald-600" />
            ) : (
              <ForwardArrow className="h-4 w-4 shrink-0 text-slate-400" />
            )}
          </button>

          <button
            type="button"
            onClick={() => onSelectSection('keyboard')}
            className="flex min-h-[72px] items-center justify-between gap-3 rounded-xl border border-slate-200 bg-slate-50/60 p-4 text-start transition-colors hover:border-[#D9B566]"
          >
            <div>
              <div className="text-xs font-medium text-slate-500">
                {isAr ? 'الخطوة 3' : 'Step 3'}
              </div>
              <div className="mt-0.5 text-sm font-bold text-[#141A3F]">
                {isAr ? 'بدء الكتابة وتجربة الإيماءات' : 'Start Typing & Test'}
              </div>
            </div>
            <ForwardArrow className="h-4 w-4 shrink-0 text-[#B58E3C]" />
          </button>
        </div>
      </div>

      {/* Unified App Screens Grid */}
      <div className="grid grid-cols-1 gap-4 sm:grid-cols-2 lg:grid-cols-3">
        {destinationCards.map((card) => {
          const Icon = card.icon;
          return (
            <button
              key={card.id}
              type="button"
              onClick={() => onSelectSection(card.id)}
              className="group flex flex-col justify-between rounded-2xl border border-slate-200 bg-white p-5 text-start transition-all hover:border-[#141A3F]/40 hover:shadow-xs focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-[#141A3F]"
            >
              <div>
                <div className="mb-3 flex items-center justify-between">
                  <span className="flex h-10 w-10 items-center justify-center rounded-xl bg-[#141A3F] text-[#F3E2B3]">
                    <Icon className="h-5 w-5" />
                  </span>
                  <span className="text-xs font-medium text-slate-500">{card.meta}</span>
                </div>
                <h3 className="text-base font-bold text-[#141A3F]">
                  {isAr ? card.titleAr : card.titleEn}
                </h3>
                <p className="mt-1.5 text-xs leading-relaxed text-slate-600">
                  {isAr ? card.descAr : card.descEn}
                </p>
              </div>
              <div className="mt-4 flex items-center gap-1.5 text-xs font-semibold text-[#141A3F] transition-transform group-hover:translate-x-0.5 rtl:group-hover:-translate-x-0.5">
                <span>{isAr ? 'فتح الشاشة' : 'Open'}</span>
                <ForwardArrow className="h-3.5 w-3.5" />
              </div>
            </button>
          );
        })}
      </div>

      {/* IME Setup Modal */}
      {setupModal && (
        <div
          className="fixed inset-0 z-50 flex items-center justify-center bg-slate-950/50 p-4 backdrop-blur-xs"
          onClick={() => setSetupModal(null)}
        >
          <div
            role="dialog"
            aria-modal="true"
            onClick={(e) => e.stopPropagation()}
            className="animate-pa-modal w-full max-w-md rounded-2xl border border-slate-200 bg-white p-6 shadow-xl"
          >
            <div className="mb-4 flex items-start justify-between gap-4">
              <div className="flex items-center gap-3">
                <PrinceAnasIcon size={44} className="shrink-0" />
                <div>
                  <h3 className="text-base font-bold text-[#141A3F]">
                    {setupModal === 'enable'
                      ? isAr ? 'تفعيل كيبورد البرنس أنس' : 'Enable Prince Anas Keyboard'
                      : isAr ? 'اختيار طريقة الإدخال الافتراضية' : 'Select Default Keyboard'}
                  </h3>
                  <p className="text-xs text-slate-500">
                    com.anasgdxj.princekeyboard
                  </p>
                </div>
              </div>
              <button
                type="button"
                onClick={() => setSetupModal(null)}
                aria-label="Close"
                className="flex h-9 w-9 items-center justify-center rounded-lg text-slate-500 hover:bg-slate-100"
              >
                <X className="h-4 w-4" />
              </button>
            </div>

            <p className="text-sm leading-relaxed text-slate-600">
              {setupModal === 'enable'
                ? isAr
                  ? 'في نظام أندرويد، افتح إعدادات اللغة والإدخال ثم فعّل خيار «كيبورد البرنس أنس» ضمن لوحات المفاتيح المتاحة. اضغط بالأسفل لمحاكاة إتمام هذه الخطوة.'
                  : 'On Android, open Language & Input settings and enable Prince Anas Keyboard. Click below to mark this step complete in the studio preview.'
                : isAr
                ? 'في نافذة تبديل لوحة المفاتيح على أندرويد، اختر «كيبورد البرنس أنس» ليصبح الكيبورد النشط للكتابة في جميع التطبيقات.'
                : 'In Android’s Input Method Picker dialog, choose Prince Anas Keyboard to make it active across apps.'}
            </p>

            <div className="mt-6 flex items-center justify-end gap-2">
              <button
                type="button"
                onClick={() => setSetupModal(null)}
                className="min-h-[42px] rounded-xl border border-slate-200 px-4 text-xs font-semibold text-slate-700 hover:bg-slate-50"
              >
                {isAr ? 'إلغاء' : 'Cancel'}
              </button>
              <button
                type="button"
                onClick={() => {
                  if (setupModal === 'enable') {
                    onUpdatePrefs({ imeEnabledDemo: true });
                  } else {
                    onUpdatePrefs({ imeEnabledDemo: true, imeSelectedDemo: true });
                  }
                  setSetupModal(null);
                }}
                className="min-h-[42px] rounded-xl bg-[#141A3F] px-5 text-xs font-semibold text-[#F3E2B3] hover:bg-[#222B63]"
              >
                {setupModal === 'enable'
                  ? isAr ? 'تأكيد التفعيل' : 'Mark Enabled'
                  : isAr ? 'اعتماد كافتراضي' : 'Set as Active'}
              </button>
            </div>
          </div>
        </div>
      )}
    </section>
  );
}
