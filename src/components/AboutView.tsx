import { ExternalLink } from 'lucide-react';
import { LanguageMode } from '../types/keyboard';
import { PrinceAnasIcon } from './PrinceAnasIcon';

interface AboutViewProps {
  uiLanguage: LanguageMode;
}

const SOCIAL_LINKS = [
  {
    id: 'instagram',
    labelEn: 'Instagram',
    labelAr: 'إنستغرام',
    handle: '@anasgdxj',
    href: 'https://www.instagram.com/anasgdxj?evlk=MWoyMjNkZGc2Z201Yg==',
  },
  {
    id: 'youtube',
    labelEn: 'YouTube',
    labelAr: 'يوتيوب',
    handle: '@anasgdxj',
    href: 'https://youtube.com/@anasgdxj?si=BpWQSK-dfOrUpnTQ',
  },
  {
    id: 'telegram',
    labelEn: 'Telegram',
    labelAr: 'تيليجرام',
    handle: '@Lightforever0',
    href: 'https://t.me/Lightforever0',
  },
];

export function AboutView({ uiLanguage }: AboutViewProps) {
  const isAr = uiLanguage === 'ar';

  return (
    <section className="space-y-6">
      {/* Identity Overview */}
      <div className="rounded-2xl border border-slate-200 bg-white p-6 shadow-xs sm:p-8">
        <div className="flex flex-col gap-5 sm:flex-row sm:items-center sm:justify-between">
          <div className="flex items-center gap-4">
            <PrinceAnasIcon size={64} className="shrink-0 shadow-xs" />
            <div>
              <h1 className="font-arabic text-2xl font-bold tracking-tight text-slate-900">
                كيبورد البرنس أنس — Prince Anas Keyboard
              </h1>
              <div className="mt-1 flex flex-wrap items-center gap-2 text-xs text-slate-500">
                <span className="font-mono-tabular">com.anasgdxj.princekeyboard</span>
                <span aria-hidden="true">·</span>
                <span>Version 1.0.0</span>
                <span aria-hidden="true">·</span>
                <span>{isAr ? 'تطبيق مستقل' : 'Standalone Edition'}</span>
              </div>
            </div>
          </div>
        </div>

        <p className="font-arabic mt-6 max-w-3xl text-sm leading-relaxed text-slate-600">
          {isAr
            ? 'إعادة بناء وتحديث لكيبورد البرنس أنس باللغتين العربية والإنجليزية مع شريط التوقعات الذكي، القاموس الشخصي للاختصارات، ومكتبة الثيمات المخصصة.'
            : 'Reconstructed Arabic and English keyboard experience for Prince Anas Keyboard with live predictive candidates, custom user dictionary shortcuts, and selectable visual skins.'}
        </p>

        {/* Exact three social destinations from About screen */}
        <div className="mt-7 border-t border-slate-100 pt-6">
          <h2 className="mb-3 text-sm font-semibold text-slate-900">
            {isAr ? 'القنوات والحسابات الرسمية' : 'Official Social Channels'}
          </h2>
          <div className="grid grid-cols-1 gap-3 sm:grid-cols-3">
            {SOCIAL_LINKS.map((link) => (
              <a
                key={link.id}
                href={link.href}
                target="_blank"
                rel="noopener noreferrer"
                className="flex min-h-[56px] items-center justify-between rounded-xl border border-slate-200 bg-slate-50/60 px-4 py-3 transition-colors hover:border-indigo-900 hover:bg-white"
              >
                <div>
                  <div className="text-sm font-semibold text-slate-900">
                    {isAr ? link.labelAr : link.labelEn}
                  </div>
                  <div className="font-mono-tabular text-xs text-slate-500">{link.handle}</div>
                </div>
                <ExternalLink className="h-4 w-4 shrink-0 text-slate-400" />
              </a>
            ))}
          </div>
        </div>
      </div>

      {/* Web Studio vs Native Android Scope */}
      <div className="grid grid-cols-1 gap-6 md:grid-cols-2">
        <div className="rounded-2xl border border-slate-200 bg-white p-6 shadow-xs">
          <h2 className="text-base font-semibold text-slate-900">
            {isAr ? 'المزايا التفاعلية المتاحة هنا' : 'Interactive Features Included in Web Studio'}
          </h2>
          <ul className="mt-3 space-y-2.5 text-sm text-slate-600">
            <li>
              {isAr
                ? 'كتابة تفاعلية باللغتين العربية والإنجليزية مع طبقات الرموز والتشكيل والإيموجي.'
                : 'Bilingual Arabic & English virtual typing with Shift, Symbols, Diacritics, and Emoji layers.'}
            </li>
            <li>
              {isAr
                ? 'محرك توقع الكلمات وشريط الاقتراحات مع القاموس الشخصي وحفظ الاختصارات.'
                : 'Live word predictions, bigrams, and persistent User Dictionary shortcut expansions.'}
            </li>
            <li>
              {isAr
                ? '5 ثيمات متكاملة قابلة للتبديل الفوري وتفضيلات الصوت والارتفاع ومعاينة المفتاح.'
                : '5 switchable keyboard skins plus persistent preferences for height, popup, auto-caps, and sound.'}
            </li>
          </ul>
        </div>

        <div className="rounded-2xl border border-slate-200 bg-white p-6 shadow-xs">
          <h2 className="text-base font-semibold text-slate-900">
            {isAr ? 'مكونات أندرويد الأصلية المستثناة من الويب' : 'Android-Only Components Outside Browser Runtime'}
          </h2>
          <ul className="mt-3 space-y-2.5 text-sm text-slate-600">
            <li>
              {isAr
                ? 'تسجيل خدمة InputMethodService على نظام أندرويد وتفعيل الكيبورد داخل التطبيقات الأخرى.'
                : 'System-level Android InputMethodService (DictionaryEditor) binding and cross-app IME switching.'}
            </li>
            <li>
              {isAr
                ? 'إعادة تجميع حزمة APKTool وتوقيع حزمة APK عبر apksigner بمفتاح princeanas الخاص.'
                : 'APKTool Smali patching, binary resource compilation, and JKS/v2/v3 APK signing.'}
            </li>
            <li>
              {isAr
                ? 'الإدخال الصوتي الأصلي عبر خدمات أندرويد والتنبيه الاهتزازي على مستوى النظام.'
                : 'Native Android SpeechRecognizer voice input and hardware haptic vibrator APIs.'}
            </li>
          </ul>
        </div>
      </div>
    </section>
  );
}
