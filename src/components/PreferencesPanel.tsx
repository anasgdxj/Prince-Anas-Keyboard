import { KeyboardHeightMode, KeyboardPreferences } from '../types/keyboard';

interface PreferencesPanelProps {
  prefs: KeyboardPreferences;
  onUpdatePrefs: (patch: Partial<KeyboardPreferences>) => void;
  onResetPrefs: () => void;
  onOpenFullSettings: () => void;
}

interface ToggleRowProps {
  label: string;
  description: string;
  checked: boolean;
  isRtl: boolean;
  onChange: (checked: boolean) => void;
}

function ToggleRow({ label, description, checked, isRtl, onChange }: ToggleRowProps) {
  const thumbTranslate = checked
    ? isRtl
      ? '-translate-x-5'
      : 'translate-x-5'
    : isRtl
    ? '-translate-x-1'
    : 'translate-x-1';

  return (
    <div className="flex items-center justify-between gap-4 py-3">
      <div className="min-w-0">
        <div className="text-sm font-semibold text-slate-900">{label}</div>
        <div className="text-xs text-slate-500">{description}</div>
      </div>
      <button
        type="button"
        role="switch"
        aria-checked={checked}
        onClick={() => onChange(!checked)}
        className={`relative inline-flex h-6 w-11 shrink-0 cursor-pointer items-center rounded-full transition-colors focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-[#141A3F] ${
          checked ? 'bg-[#141A3F]' : 'bg-slate-300'
        }`}
      >
        <span
          className={`inline-block h-4 w-4 transform rounded-full bg-white shadow-xs transition-transform ${thumbTranslate}`}
        />
      </button>
    </div>
  );
}

export function PreferencesPanel({
  prefs,
  onUpdatePrefs,
  onResetPrefs,
  onOpenFullSettings,
}: PreferencesPanelProps) {
  const isAr = prefs.uiLanguage === 'ar';

  const heightOptions: { id: KeyboardHeightMode; labelEn: string; labelAr: string }[] = [
    { id: 'compact', labelEn: 'Compact', labelAr: 'مضغوط' },
    { id: 'standard', labelEn: 'Standard', labelAr: 'قياسي' },
    { id: 'tall', labelEn: 'Tall', labelAr: 'مرتفع' },
  ];

  return (
    <aside className="rounded-2xl border border-slate-200 bg-white p-5">
      <div className="mb-4 flex items-center justify-between border-b border-slate-100 pb-3">
        <div>
          <h2 className="text-base font-bold text-[#141A3F]">
            {isAr ? 'ضبط سريع' : 'Quick Preferences'}
          </h2>
          <p className="text-xs text-slate-500">
            {isAr ? 'تُحفظ تلقائياً في المتصفح' : 'Saved automatically'}
          </p>
        </div>
        <button
          type="button"
          onClick={onResetPrefs}
          className="whitespace-nowrap text-xs font-semibold text-slate-500 hover:text-[#141A3F]"
        >
          {isAr ? 'استعادة' : 'Reset'}
        </button>
      </div>

      {/* Input Language Switch */}
      <div className="mb-4 space-y-2">
        <div className="text-xs font-semibold text-slate-600">
          {isAr ? 'لغة الكتابة النشطة' : 'Input Language'}
        </div>
        <div className="grid grid-cols-2 gap-1.5 rounded-xl bg-slate-100 p-1">
          <button
            type="button"
            onClick={() => onUpdatePrefs({ language: 'ar' })}
            className={`min-h-[36px] whitespace-nowrap rounded-lg text-xs font-semibold transition-colors ${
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
            className={`min-h-[36px] whitespace-nowrap rounded-lg text-xs font-semibold transition-colors ${
              prefs.language === 'en'
                ? 'bg-white text-[#141A3F] shadow-xs'
                : 'text-slate-600 hover:text-[#141A3F]'
            }`}
          >
            English (EN)
          </button>
        </div>
      </div>

      {/* Keyboard Height */}
      <div className="mb-4 space-y-2">
        <div className="text-xs font-semibold text-slate-600">
          {isAr ? 'ارتفاع لوحة المفاتيح' : 'Keyboard Height'}
        </div>
        <div className="grid grid-cols-3 gap-1.5 rounded-xl bg-slate-100 p-1">
          {heightOptions.map((opt) => (
            <button
              key={opt.id}
              type="button"
              onClick={() => onUpdatePrefs({ keyboardHeight: opt.id })}
              className={`min-h-[34px] whitespace-nowrap rounded-lg text-xs font-semibold transition-colors ${
                prefs.keyboardHeight === opt.id
                  ? 'bg-white text-[#141A3F] shadow-xs'
                  : 'text-slate-600 hover:text-[#141A3F]'
              }`}
            >
              {isAr ? opt.labelAr : opt.labelEn}
            </button>
          ))}
        </div>
      </div>

      {/* Behavior Toggles */}
      <div className="divide-y divide-slate-100 border-t border-slate-100">
        <ToggleRow
          label={isAr ? 'شريط الاقتراحات والتوقع' : 'Word Suggestions'}
          description={isAr ? 'الكلمات المقترحة والاختصارات' : 'Predictions & shortcuts'}
          checked={prefs.showSuggestions}
          isRtl={isAr}
          onChange={(v) => onUpdatePrefs({ showSuggestions: v })}
        />
        <ToggleRow
          label={isAr ? 'شريط التشكيل السريع' : 'Arabic Diacritics'}
          description={isAr ? 'الحركات والتطويل أعلى الحروف' : 'Quick tashkeel strip'}
          checked={prefs.showDiacriticsRow}
          isRtl={isAr}
          onChange={(v) => onUpdatePrefs({ showDiacriticsRow: v })}
        />
        <ToggleRow
          label={isAr ? 'معاينة الحرف المنبثقة' : 'Key Press Popup'}
          description={isAr ? 'تكبير الحرف عند الضغط' : 'Floating key preview'}
          checked={prefs.showKeyPopup}
          isRtl={isAr}
          onChange={(v) => onUpdatePrefs({ showKeyPopup: v })}
        />
        <ToggleRow
          label={isAr ? 'صوت النقر' : 'Key Click Sound'}
          description={isAr ? 'نقرة صوتية عند الكتابة' : 'Tactile audio click'}
          checked={prefs.soundEnabled}
          isRtl={isAr}
          onChange={(v) => onUpdatePrefs({ soundEnabled: v })}
        />
      </div>

      <button
        type="button"
        onClick={onOpenFullSettings}
        className="mt-4 min-h-[40px] w-full rounded-xl border border-slate-200 bg-slate-50 text-xs font-semibold text-[#141A3F] transition-colors hover:border-[#D9B566] hover:bg-white"
      >
        {isAr ? 'فتح جميع الإعدادات' : 'Open Full Settings'}
      </button>
    </aside>
  );
}
