import { RotateCcw, Volume2 } from 'lucide-react';
import { AppSection, KeyboardHeightMode, KeyboardPreferences, ThemeSkin } from '../types/keyboard';
import { playKeyClick } from '../utils/sound';

interface SettingsViewProps {
  prefs: KeyboardPreferences;
  activeTheme: ThemeSkin;
  onUpdatePrefs: (patch: Partial<KeyboardPreferences>) => void;
  onResetPrefs: () => void;
  onSelectSection: (section: AppSection) => void;
}

function SettingSwitch({
  label,
  description,
  checked,
  isRtl,
  onChange,
}: {
  label: string;
  description: string;
  checked: boolean;
  isRtl: boolean;
  onChange: (value: boolean) => void;
}) {
  const thumbTranslate = checked
    ? isRtl
      ? '-translate-x-5'
      : 'translate-x-5'
    : isRtl
    ? '-translate-x-1'
    : 'translate-x-1';

  return (
    <div className="flex items-center justify-between gap-4 py-3.5">
      <div className="min-w-0">
        <div className="text-sm font-semibold text-slate-900">{label}</div>
        <div className="mt-0.5 text-xs text-slate-500">{description}</div>
      </div>
      <button
        type="button"
        role="switch"
        aria-checked={checked}
        onClick={() => onChange(!checked)}
        className={`relative inline-flex h-7 w-11 shrink-0 cursor-pointer items-center rounded-full transition-colors focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-[#141A3F] ${
          checked ? 'bg-[#141A3F]' : 'bg-slate-300'
        }`}
      >
        <span
          className={`inline-block h-5 w-5 transform rounded-full bg-white shadow-xs transition-transform ${thumbTranslate}`}
        />
      </button>
    </div>
  );
}

export function SettingsView({
  prefs,
  activeTheme,
  onUpdatePrefs,
  onResetPrefs,
  onSelectSection,
}: SettingsViewProps) {
  const isAr = prefs.uiLanguage === 'ar';

  const heightOptions: { id: KeyboardHeightMode; ar: string; en: string }[] = [
    { id: 'compact', ar: 'مضغوط', en: 'Compact' },
    { id: 'standard', ar: 'قياسي', en: 'Standard' },
    { id: 'tall', ar: 'مرتفع', en: 'Tall' },
  ];

  return (
    <section className="animate-pa-fade space-y-6">
      <div className="flex flex-wrap items-end justify-between gap-4 border-b border-slate-200 pb-4">
        <div>
          <h1 className="font-arabic text-2xl font-bold tracking-tight text-[#141A3F]">
            {isAr ? 'إعدادات كيبورد البرنس أنس' : 'Keyboard Settings'}
          </h1>
          <p className="mt-1 text-sm text-slate-600">
            {isAr
              ? 'جميع التغييرات تُحفظ تلقائياً وتُطبّق فوراً على لوحة المفاتيح.'
              : 'All changes save automatically and apply immediately to the live keyboard.'}
          </p>
        </div>

        <button
          type="button"
          onClick={onResetPrefs}
          className="inline-flex min-h-[40px] items-center gap-1.5 whitespace-nowrap rounded-xl border border-slate-200 bg-white px-4 text-xs font-semibold text-slate-700 transition-colors hover:border-[#141A3F] hover:text-[#141A3F]"
        >
          <RotateCcw className="h-3.5 w-3.5" />
          {isAr ? 'استعادة الافتراضي' : 'Reset Defaults'}
        </button>
      </div>

      <div className="grid grid-cols-1 gap-6 lg:grid-cols-2">
        {/* Typing & Input */}
        <div className="rounded-2xl border border-slate-200 bg-white p-5 sm:p-6">
          <h2 className="mb-2 text-base font-bold text-[#141A3F]">
            {isAr ? 'الكتابة وإدخال النصوص' : 'Typing & Input'}
          </h2>
          <div className="divide-y divide-slate-100">
            <SettingSwitch
              label={isAr ? 'شريط الاقتراحات والتوقع' : 'Word Suggestions'}
              description={
                isAr
                  ? 'عرض التوقعات الذكية واختصارات القاموس أعلى اللوحة'
                  : 'Show smart predictions and shortcuts above the keys'
              }
              checked={prefs.showSuggestions}
              isRtl={isAr}
              onChange={(v) => onUpdatePrefs({ showSuggestions: v })}
            />
            <SettingSwitch
              label={isAr ? 'شريط التشكيل السريع' : 'Arabic Diacritics Strip'}
              description={
                isAr
                  ? 'إظهار الحركات والتطويل أعلى الحروف العربية'
                  : 'Display quick tashkeel row in Arabic layout'
              }
              checked={prefs.showDiacriticsRow}
              isRtl={isAr}
              onChange={(v) => onUpdatePrefs({ showDiacriticsRow: v })}
            />
            <SettingSwitch
              label={isAr ? 'معاينة الحرف المنبثقة' : 'Key Press Popup'}
              description={
                isAr
                  ? 'تكبير الحرف عند لمس المفتاح لتأكيد الكتابة'
                  : 'Show floating preview bubble while pressing a key'
              }
              checked={prefs.showKeyPopup}
              isRtl={isAr}
              onChange={(v) => onUpdatePrefs({ showKeyPopup: v })}
            />
            <SettingSwitch
              label={isAr ? 'تكبير أول حرف تلقائياً' : 'Auto-Capitalization'}
              description={
                isAr
                  ? 'تكبير الحرف الأول تلقائياً في بداية الجمل الإنجليزية'
                  : 'Capitalize the first character of English sentences'
              }
              checked={prefs.autoCaps}
              isRtl={isAr}
              onChange={(v) => onUpdatePrefs({ autoCaps: v })}
            />
            <SettingSwitch
              label={isAr ? 'نقطة عند الضغط المزدوج للمسافة' : 'Double-Space Period'}
              description={
                isAr
                  ? 'تحويل المسافتين المتتاليتين إلى نقطة متبوعة بمسافة'
                  : 'Turn two quick spacebar taps into a period'
              }
              checked={prefs.doubleSpacePeriod}
              isRtl={isAr}
              onChange={(v) => onUpdatePrefs({ doubleSpacePeriod: v })}
            />
          </div>
        </div>

        {/* Language, Appearance & Feedback */}
        <div className="space-y-6">
          <div className="rounded-2xl border border-slate-200 bg-white p-5 sm:p-6">
            <h2 className="mb-4 text-base font-bold text-[#141A3F]">
              {isAr ? 'اللغة والمظهر' : 'Language & Layout'}
            </h2>

            <div className="space-y-4">
              <div>
                <div className="mb-2 text-xs font-semibold text-slate-600">
                  {isAr ? 'لغة الكتابة الافتراضية' : 'Default Input Language'}
                </div>
                <div className="grid grid-cols-2 gap-1.5 rounded-xl bg-slate-100 p-1">
                  <button
                    type="button"
                    onClick={() => onUpdatePrefs({ language: 'ar' })}
                    className={`min-h-[38px] rounded-lg text-xs font-semibold transition-colors ${
                      prefs.language === 'ar'
                        ? 'bg-white text-[#141A3F] shadow-xs'
                        : 'text-slate-600 hover:text-[#141A3F]'
                    }`}
                  >
                    العربية (AR)
                  </button>
                  <button
                    type="button"
                    onClick={() => onUpdatePrefs({ language: 'en' })}
                    className={`min-h-[38px] rounded-lg text-xs font-semibold transition-colors ${
                      prefs.language === 'en'
                        ? 'bg-white text-[#141A3F] shadow-xs'
                        : 'text-slate-600 hover:text-[#141A3F]'
                    }`}
                  >
                    English (EN)
                  </button>
                </div>
              </div>

              <div>
                <div className="mb-2 text-xs font-semibold text-slate-600">
                  {isAr ? 'ارتفاع لوحة المفاتيح' : 'Keyboard Height'}
                </div>
                <div className="grid grid-cols-3 gap-1.5 rounded-xl bg-slate-100 p-1">
                  {heightOptions.map((opt) => (
                    <button
                      key={opt.id}
                      type="button"
                      onClick={() => onUpdatePrefs({ keyboardHeight: opt.id })}
                      className={`min-h-[38px] rounded-lg text-xs font-semibold transition-colors ${
                        prefs.keyboardHeight === opt.id
                          ? 'bg-white text-[#141A3F] shadow-xs'
                          : 'text-slate-600 hover:text-[#141A3F]'
                      }`}
                    >
                      {isAr ? opt.ar : opt.en}
                    </button>
                  ))}
                </div>
              </div>

              <div>
                <div className="mb-1.5 flex items-center justify-between text-xs">
                  <span className="font-semibold text-slate-600">
                    {isAr ? 'زمن الضغط المطوّل' : 'Long-Press Delay'}
                  </span>
                  <span className="font-mono-tabular text-slate-500">
                    {prefs.longPressDelayMs} ms
                  </span>
                </div>
                <input
                  type="range"
                  min={250}
                  max={700}
                  step={50}
                  value={prefs.longPressDelayMs}
                  onChange={(e) =>
                    onUpdatePrefs({ longPressDelayMs: Number(e.target.value) })
                  }
                  className="w-full accent-[#141A3F]"
                />
              </div>

              <div className="flex items-center justify-between border-t border-slate-100 pt-3">
                <div>
                  <div className="text-xs font-semibold text-slate-600">
                    {isAr ? 'الثيم النشط حالياً' : 'Active Skin'}
                  </div>
                  <div className="text-sm font-bold text-[#141A3F]">
                    {isAr ? activeTheme.nameAr : activeTheme.nameEn}
                  </div>
                </div>
                <button
                  type="button"
                  onClick={() => onSelectSection('themes')}
                  className="min-h-[38px] rounded-xl border border-slate-200 px-4 text-xs font-semibold text-[#141A3F] hover:border-[#D9B566]"
                >
                  {isAr ? 'تغيير الثيم' : 'Change Theme'}
                </button>
              </div>
            </div>
          </div>

          <div className="rounded-2xl border border-slate-200 bg-white p-5 sm:p-6">
            <h2 className="mb-2 text-base font-bold text-[#141A3F]">
              {isAr ? 'الصوت والاستجابة' : 'Sound & Feedback'}
            </h2>
            <div className="divide-y divide-slate-100">
              <SettingSwitch
                label={isAr ? 'صوت النقر على المفاتيح' : 'Key Click Sound'}
                description={
                  isAr ? 'تشغيل نقرة صوتية ناعمة عند الكتابة' : 'Play tactile key click sound'
                }
                checked={prefs.soundEnabled}
                isRtl={isAr}
                onChange={(v) => onUpdatePrefs({ soundEnabled: v })}
              />
              <SettingSwitch
                label={isAr ? 'الاهتزاز عند الضغط' : 'Haptic Vibration'}
                description={
                  isAr
                    ? 'اهتزاز خفيف على الأجهزة الداعمة وتطبيق أندرويد'
                    : 'Light vibration feedback on supported devices'
                }
                checked={prefs.vibrationEnabled}
                isRtl={isAr}
                onChange={(v) => onUpdatePrefs({ vibrationEnabled: v })}
              />
            </div>

            {prefs.soundEnabled && (
              <div className="mt-4 border-t border-slate-100 pt-4">
                <div className="mb-2 flex items-center justify-between text-xs">
                  <span className="font-semibold text-slate-700">
                    {isAr ? 'مستوى الصوت' : 'Click Volume'}
                  </span>
                  <div className="flex items-center gap-3">
                    <span className="font-mono-tabular text-slate-500">
                      {Math.round(prefs.soundVolume * 100)}%
                    </span>
                    <button
                      type="button"
                      onClick={() => playKeyClick(prefs.soundVolume)}
                      className="inline-flex min-h-[30px] items-center gap-1 rounded-lg bg-slate-100 px-2.5 text-xs font-semibold text-[#141A3F] hover:bg-slate-200"
                    >
                      <Volume2 className="h-3.5 w-3.5" />
                      {isAr ? 'تجربة' : 'Test'}
                    </button>
                  </div>
                </div>
                <input
                  type="range"
                  min={0.1}
                  max={1}
                  step={0.1}
                  value={prefs.soundVolume}
                  onChange={(e) =>
                    onUpdatePrefs({ soundVolume: Number(e.target.value) })
                  }
                  className="w-full accent-[#141A3F]"
                />
              </div>
            )}
          </div>
        </div>
      </div>
    </section>
  );
}
