import { useState } from 'react';
import {
  Check,
  Copy,
  Download,
  ExternalLink,
  FileText,
  Share2,
  Star,
  X,
} from 'lucide-react';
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

type ModalKind = 'rate' | 'share' | 'whatsnew' | 'privacy' | 'terms' | null;

export function AboutView({ uiLanguage }: AboutViewProps) {
  const isAr = uiLanguage === 'ar';
  const [modal, setModal] = useState<ModalKind>(null);
  const [rating, setRating] = useState<number>(5);
  const [ratingSubmitted, setRatingSubmitted] = useState(false);
  const [copiedShare, setCopiedShare] = useState(false);

  const shareText = isAr
    ? 'كيبورد البرنس أنس — Prince Anas Keyboard (com.anasgdxj.princekeyboard) — https://t.me/Lightforever0'
    : 'Prince Anas Keyboard — كيبورد البرنس أنس (com.anasgdxj.princekeyboard) — https://t.me/Lightforever0';

  const handleCopyShare = async () => {
    try {
      await navigator.clipboard.writeText(shareText);
      setCopiedShare(true);
      window.setTimeout(() => setCopiedShare(false), 1800);
    } catch {
      setCopiedShare(false);
    }
  };

  return (
    <section className="animate-pa-fade space-y-6">
      {/* Unified Identity Card */}
      <div className="rounded-3xl border border-slate-200 bg-white p-6 sm:p-8">
        <div className="flex flex-col gap-5 sm:flex-row sm:items-center sm:justify-between">
          <div className="flex items-center gap-4">
            <PrinceAnasIcon size={68} className="shrink-0 shadow-sm" />
            <div>
              <h1 className="font-arabic text-2xl font-bold tracking-tight text-[#141A3F]">
                كيبورد البرنس أنس — Prince Anas Keyboard
              </h1>
              <div className="mt-1 flex flex-wrap items-center gap-2 text-xs text-slate-500">
                <span className="font-mono-tabular">com.anasgdxj.princekeyboard</span>
                <span aria-hidden="true">·</span>
                <span className="font-mono-tabular">v1.0.0</span>
                <span aria-hidden="true">·</span>
                <span>{isAr ? 'تطبيق مستقل وموقّع بمفتاح جديد' : 'Standalone signed edition'}</span>
              </div>
            </div>
          </div>

          <div className="flex flex-wrap items-center gap-2">
            <button
              type="button"
              onClick={() => {
                setRatingSubmitted(false);
                setModal('rate');
              }}
              className="inline-flex min-h-[42px] items-center gap-1.5 whitespace-nowrap rounded-xl bg-[#141A3F] px-4 text-xs font-semibold text-[#F3E2B3] transition-colors hover:bg-[#222B63]"
            >
              <Star className="h-3.5 w-3.5 fill-[#D9B566] text-[#D9B566]" />
              {isAr ? 'تقييم التطبيق' : 'Rate App'}
            </button>
            <button
              type="button"
              onClick={() => setModal('share')}
              className="inline-flex min-h-[42px] items-center gap-1.5 whitespace-nowrap rounded-xl border border-slate-200 bg-white px-4 text-xs font-semibold text-[#141A3F] transition-colors hover:border-[#D9B566]"
            >
              <Share2 className="h-3.5 w-3.5" />
              {isAr ? 'مشاركة' : 'Share'}
            </button>
          </div>
        </div>

        <p className="font-arabic mt-6 max-w-3xl text-sm leading-relaxed text-slate-600">
          {isAr
            ? 'كيبورد البرنس أنس بهوية موحدة وتصميم كحلي وذهبي فاخر. يحافظ على وظائف الكتابة العربية والإنجليزية، التوقعات، القاموس الشخصي، الثيمات، الإيماءات، وروابط التواصل الرسمية دون أي بقايا مرئية للهوية القديمة.'
            : 'Prince Anas Keyboard delivers a unified navy and gold design across every screen while preserving bilingual typing, predictions, custom dictionary shortcuts, themes, gestures, and the three official social channels.'}
        </p>

        {/* Exact three official social actions (no duplicate buttons) */}
        <div className="mt-7 border-t border-slate-100 pt-6">
          <h2 className="mb-3 text-sm font-bold text-[#141A3F]">
            {isAr ? 'القنوات والحسابات الرسمية' : 'Official Social Channels'}
          </h2>
          <div className="grid grid-cols-1 gap-3 sm:grid-cols-3">
            {SOCIAL_LINKS.map((link) => (
              <a
                key={link.id}
                href={link.href}
                target="_blank"
                rel="noopener noreferrer"
                className="flex min-h-[60px] items-center justify-between rounded-xl border border-slate-200 bg-slate-50/60 px-4 py-3 transition-colors hover:border-[#141A3F] hover:bg-white"
              >
                <div>
                  <div className="text-sm font-bold text-[#141A3F]">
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

      {/* Auxiliary Info & Legal Actions */}
      <div className="grid grid-cols-1 gap-4 sm:grid-cols-3">
        <button
          type="button"
          onClick={() => setModal('whatsnew')}
          className="flex min-h-[76px] items-center justify-between rounded-2xl border border-slate-200 bg-white p-5 text-start transition-colors hover:border-[#D9B566]"
        >
          <div>
            <div className="text-sm font-bold text-[#141A3F]">
              {isAr ? 'ما الجديد في هذا الإصدار' : "What's New"}
            </div>
            <div className="mt-0.5 text-xs text-slate-500">
              {isAr ? 'ملخص التوحيد والتحديثات' : 'Unified identity & UI overhaul'}
            </div>
          </div>
          <Download className="h-5 w-5 shrink-0 text-[#B58E3C]" />
        </button>

        <button
          type="button"
          onClick={() => setModal('privacy')}
          className="flex min-h-[76px] items-center justify-between rounded-2xl border border-slate-200 bg-white p-5 text-start transition-colors hover:border-[#D9B566]"
        >
          <div>
            <div className="text-sm font-bold text-[#141A3F]">
              {isAr ? 'سياسة الخصوصية' : 'Privacy Policy'}
            </div>
            <div className="mt-0.5 text-xs text-slate-500">
              {isAr ? 'حماية بيانات الكتابة والمحفوظات' : 'Data & attribution notice'}
            </div>
          </div>
          <FileText className="h-5 w-5 shrink-0 text-[#141A3F]" />
        </button>

        <button
          type="button"
          onClick={() => setModal('terms')}
          className="flex min-h-[76px] items-center justify-between rounded-2xl border border-slate-200 bg-white p-5 text-start transition-colors hover:border-[#D9B566]"
        >
          <div>
            <div className="text-sm font-bold text-[#141A3F]">
              {isAr ? 'الشروط والأحكام' : 'Terms of Use'}
            </div>
            <div className="mt-0.5 text-xs text-slate-500">
              {isAr ? 'معلومات الحزمة والحقوق' : 'Package & legal attribution'}
            </div>
          </div>
          <FileText className="h-5 w-5 shrink-0 text-[#141A3F]" />
        </button>
      </div>

      {/* Android Architecture & Build Reference */}
      <div className="grid grid-cols-1 gap-6 md:grid-cols-2">
        <div className="rounded-2xl border border-slate-200 bg-white p-6">
          <h2 className="text-base font-bold text-[#141A3F]">
            {isAr ? 'الهوية التقنية لتطبيق أندرويد' : 'Android Identity & Signing'}
          </h2>
          <dl className="mt-4 divide-y divide-slate-100 text-xs">
            <div className="flex items-center justify-between gap-4 py-2.5">
              <dt className="text-slate-500">{isAr ? 'معرّف التطبيق' : 'Application ID'}</dt>
              <dd className="font-mono-tabular font-semibold text-[#141A3F]">
                com.anasgdxj.princekeyboard
              </dd>
            </div>
            <div className="flex items-center justify-between gap-4 py-2.5">
              <dt className="text-slate-500">{isAr ? 'خدمة الكيبورد (IME)' : 'IME Service Class'}</dt>
              <dd className="font-mono-tabular font-semibold text-slate-700">
                DictionaryEditor
              </dd>
            </div>
            <div className="flex items-center justify-between gap-4 py-2.5">
              <dt className="text-slate-500">{isAr ? 'اسم مفتاح التوقيع' : 'Signing Key Alias'}</dt>
              <dd className="font-mono-tabular font-semibold text-slate-700">princeanas</dd>
            </div>
            <div className="flex items-center justify-between gap-4 py-2.5">
              <dt className="text-slate-500">{isAr ? 'توافق النظام' : 'Target SDK'}</dt>
              <dd className="font-mono-tabular font-semibold text-slate-700">API 28</dd>
            </div>
          </dl>
        </div>

        <div className="rounded-2xl border border-slate-200 bg-white p-6">
          <h2 className="text-base font-bold text-[#141A3F]">
            {isAr ? 'ملاحظات الموارد والروابط' : 'Preservation Notes'}
          </h2>
          <ul className="mt-4 space-y-2.5 text-xs leading-relaxed text-slate-600">
            <li>
              {isAr
                ? 'تم توحيد النصوص المرئية والشعارات ومفتاح المسافة وشاشة الإيماءات وأداة الباتش لتعرض هوية «كيبورد البرنس أنس».'
                : 'Visible brand text, spacebar labels, gesture screen, launcher icon, and APKTool patch scripts are unified under Prince Anas Keyboard.'}
            </li>
            <li>
              {isAr
                ? 'تم الحفاظ على أسماء الحزم والفئات التقنية ومسارات تخزين الثيمات لضمان عدم تعطل المراجع البرمجية.'
                : 'Legacy Java class paths and theme storage paths are preserved so internal IME references and skins remain intact.'}
            </li>
            <li>
              {isAr
                ? 'يُنفذ بناء وتوقيع ملف APK الفعلي عبر GitHub Actions باستخدام مفتاح princeanas المحفوظ في أسرار المستودع.'
                : 'APK compilation and v1/v2/v3 signing run via GitHub Actions using the private princeanas keystore secrets.'}
            </li>
          </ul>
        </div>
      </div>

      {/* Unified Modals */}
      {modal && (
        <div
          className="fixed inset-0 z-50 flex items-center justify-center bg-slate-950/50 p-4 backdrop-blur-xs"
          onClick={() => setModal(null)}
        >
          <div
            role="dialog"
            aria-modal="true"
            onClick={(e) => e.stopPropagation()}
            className="animate-pa-modal w-full max-w-md rounded-2xl border border-slate-200 bg-white p-6 shadow-xl"
          >
            <div className="mb-4 flex items-start justify-between gap-3">
              <div className="flex items-center gap-3">
                <PrinceAnasIcon size={40} className="shrink-0" />
                <div>
                  <h3 className="text-base font-bold text-[#141A3F]">
                    {modal === 'rate' && (isAr ? 'تقييم كيبورد البرنس أنس' : 'Rate Prince Anas Keyboard')}
                    {modal === 'share' && (isAr ? 'مشاركة التطبيق' : 'Share Prince Anas Keyboard')}
                    {modal === 'whatsnew' && (isAr ? 'ما الجديد في الإصدار 1.0.0' : "What's New in 1.0.0")}
                    {modal === 'privacy' && (isAr ? 'سياسة الخصوصية' : 'Privacy Policy')}
                    {modal === 'terms' && (isAr ? 'الشروط والأحكام' : 'Terms of Use')}
                  </h3>
                  <p className="text-xs text-slate-500">كيبورد البرنس أنس</p>
                </div>
              </div>
              <button
                type="button"
                onClick={() => setModal(null)}
                aria-label="Close"
                className="flex h-9 w-9 items-center justify-center rounded-lg text-slate-500 hover:bg-slate-100"
              >
                <X className="h-4 w-4" />
              </button>
            </div>

            {modal === 'rate' && (
              <div className="space-y-4">
                {ratingSubmitted ? (
                  <p className="rounded-xl bg-emerald-50 p-4 text-center text-sm font-semibold text-emerald-800">
                    {isAr
                      ? `شكراً لتقييمك (${rating}/5) لكيبورد البرنس أنس!`
                      : `Thank you for rating Prince Anas Keyboard ${rating}/5!`}
                  </p>
                ) : (
                  <>
                    <p className="text-sm text-slate-600">
                      {isAr
                        ? 'اختر تقييمك لتجربة الاستخدام والتصميم الموحّد.'
                        : 'Select a star rating for your experience with Prince Anas Keyboard.'}
                    </p>
                    <div className="flex items-center justify-center gap-2 py-2">
                      {[1, 2, 3, 4, 5].map((star) => (
                        <button
                          key={star}
                          type="button"
                          onClick={() => setRating(star)}
                          aria-label={`${star} stars`}
                          className="flex h-11 w-11 items-center justify-center rounded-xl border border-slate-200 transition-transform hover:scale-105"
                        >
                          <Star
                            className={`h-6 w-6 ${
                              star <= rating
                                ? 'fill-[#D9B566] text-[#D9B566]'
                                : 'text-slate-300'
                            }`}
                          />
                        </button>
                      ))}
                    </div>
                    <button
                      type="button"
                      onClick={() => setRatingSubmitted(true)}
                      className="min-h-[44px] w-full rounded-xl bg-[#141A3F] text-sm font-semibold text-[#F3E2B3] hover:bg-[#222B63]"
                    >
                      {isAr ? 'إرسال التقييم' : 'Submit Rating'}
                    </button>
                  </>
                )}
              </div>
            )}

            {modal === 'share' && (
              <div className="space-y-4">
                <div className="rounded-xl border border-slate-200 bg-slate-50 p-3 text-xs leading-relaxed text-slate-700">
                  {shareText}
                </div>
                <button
                  type="button"
                  onClick={handleCopyShare}
                  className="flex min-h-[44px] w-full items-center justify-center gap-2 rounded-xl bg-[#141A3F] text-sm font-semibold text-[#F3E2B3] hover:bg-[#222B63]"
                >
                  {copiedShare ? <Check className="h-4 w-4" /> : <Copy className="h-4 w-4" />}
                  {copiedShare
                    ? isAr ? 'تم نسخ رابط المشاركة' : 'Copied Share Text'
                    : isAr ? 'نسخ نص المشاركة' : 'Copy Share Link'}
                </button>
              </div>
            )}

            {modal === 'whatsnew' && (
              <ul className="space-y-2.5 text-sm leading-relaxed text-slate-600">
                <li>
                  {isAr
                    ? 'اعتماد الشعار الذهبي الموحّد (حرف A) على الخلفية الكحلية في جميع الشاشات والأيقونات.'
                    : 'Unified golden A emblem on deep navy across all screens and Android launcher icons.'}
                </li>
                <li>
                  {isAr
                    ? 'تحديث جميع الشاشات: الرئيسية، الكيبورد، الإعدادات، الإيماءات، الثيمات، القاموس، وحول التطبيق.'
                    : 'Redesigned Home, Keyboard, Settings, Gestures, Themes, Dictionary, and About screens.'}
                </li>
                <li>
                  {isAr
                    ? 'إضافة الضغط المطوّل على الحروف، السحب على شريط المسافة لتحريك المؤشر، ولوحة تجربة الإيماءات.'
                    : 'Added long-press key variants, spacebar cursor scrubbing, and interactive gesture pad.'}
                </li>
                <li>
                  {isAr
                    ? 'توسيع أداة تحديث الأندرويد apply_branding_patch.py لتنظيف النصوص والروابط والموارد.'
                    : 'Expanded Android branding patch tool with full XML/Smali string and visual asset auditing.'}
                </li>
              </ul>
            )}

            {modal === 'privacy' && (
              <p className="text-sm leading-relaxed text-slate-600">
                {isAr
                  ? 'لا يتم إرسال أي نص تكتبه داخل محرر التجربة أو قاموسك الشخصي إلى خوادم خارجية؛ جميع التفضيلات والاختصارات محفوظة محلياً على جهازك فقط. يتم الحفاظ على إشعارات الناشر القانونية في المرجع الأصلي حتى يؤكد صاحب الحقوق صياغة البديل.'
                  : 'Typing studio content and custom dictionary entries remain strictly local in your browser storage. Original legal publisher attributions are preserved in reference files until explicitly updated by the rights holder.'}
              </p>
            )}

            {modal === 'terms' && (
              <p className="text-sm leading-relaxed text-slate-600">
                {isAr
                  ? 'كيبورد البرنس أنس (com.anasgdxj.princekeyboard) هو تطبيق مستقل وموقّع بمفتاح خاص جديد، ولا يستبدل أي تثبيت قديم. تخضع النسخة المرجعية القديمة لإشعارات حقوق الناشر الأصلية المحفوظة في ملفات التوثيق.'
                  : 'Prince Anas Keyboard (com.anasgdxj.princekeyboard) is a standalone application signed with a new private keystore and does not replace legacy installations. Historical publisher attributions remain preserved in reference docs.'}
              </p>
            )}
          </div>
        </div>
      )}
    </section>
  );
}
