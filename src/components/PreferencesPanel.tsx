import { KeyboardHeightMode, KeyboardPreferences } from '../types/keyboard';

interface PreferencesPanelProps {
  prefs: KeyboardPreferences;
  onUpdatePrefs: (patch: Partial<KeyboardPreferences>) => void;
  onResetPrefs: () => void;
}

interface ToggleRowProps {
  label: string;
  description: string;
  checked: boolean;
  onChange: (checked: boolean) => void;
}

function ToggleRow({ label, description, checked, onChange }: ToggleRowProps) {
  return (
    <div className="flex items-center justify-between gap-4 py-3">
      <div className="min-w-0">
        <div className="text-sm font-medium text-slate-900">{label}</div>
        <div className="text-xs text-slate-500">{description}</div>
      </div>
      <button
        type="button"
        role="switch"
        aria-checked={checked}
        onClick={() => onChange(!checked)}
        className={`relative inline-flex h-6 w-11 shrink-0 cursor-pointer items-center rounded-full transition-colors focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-indigo-900 ${
          checked ? 'bg-[#1B204B]' : 'bg-slate-300'
        }`}
      >
        <span
          className={`inline-block h-4 w-4 transform rounded-full bg-white transition-transform ${
            checked ? 'translate-x-6' : 'translate-x-1'
          }`}
        />
      </button>
    </div>
  );
}

export function PreferencesPanel({ prefs, onUpdatePrefs, onResetPrefs }: PreferencesPanelProps) {
  const isAr = prefs.uiLanguage === 'ar';

  const heightOptions: { id: KeyboardHeightMode; labelEn: string; labelAr: string }[] = [
    { id: 'compact', labelEn: 'Compact', labelAr: 'مضغوط' },
    { id: 'standard', labelEn: 'Standard', labelAr: 'قياسي' },
    { id: 'tall', labelEn: 'Tall', labelAr: 'مرتفع' },
  ];

  return (
    <aside className="rounded-2xl border border-slate-200 bg-white p-5 shadow-xs">
      <div className="mb-4 flex items-center justify-between border-b border-slate-100 pb-3">
        <div>
          <h2 className="text-base font-semibold text-slate-900">
            {isAr ? 'تفضيلات لوحة المفاتيح' : 'Keyboard Preferences'}
          </h2>
          <p className="text-xs text-slate-500">
            {isAr ? 'تُحفظ تلقائياً في المتصفح' : 'Saved automatically in browser storage'}
          </p>
        </div>
        <button
          type="button"
          onClick={onResetPrefs}
          className="text-xs font-medium text-slate-500 hover:text-slate-900 whitespace-nowrap"
        >
          {isAr ? 'استعادة الافتراضي' : 'Reset'}
        </button>
      </div>

      {/* Input Language Switch */}
      <div className="mb-4 space-y-2">
        <div className="text-xs font-medium text-slate-600">
          {isAr ? 'لغة الكتابة النشطة' : 'Input Language'}
        </div>
        <div className="grid grid-cols-2 gap-1.5 rounded-lg bg-slate-100 p-1">
          <button
            type="button"
            onClick={() => onUpdatePrefs({ language: 'ar' })}
            className={`min-h-[36px] rounded-md text-xs font-semibold transition-colors whitespace-nowrap ${
              prefs.language === 'ar'
                ? 'bg-white text-slate-900 shadow-xs'
                : 'text-slate-600 hover:text-slate-900'
            }`}
          >
            العربية (AR)
          </button>
          <button
            type="button"
            onClick={() => onUpdatePrefs({ language: 'en' })}
            className={`min-h-[36px] rounded-md text-xs font-semibold transition-colors whitespace-nowrap ${
              prefs.language === 'en'
                ? 'bg-white text-slate-900 shadow-xs'
                : 'text-slate-600 hover:text-slate-900'
            }`}
          >
            English (EN)
          </button>
        </div>
      </div>

      {/* Keyboard Height */}
      <div className="mb-4 space-y-2">
        <div className="text-xs font-medium text-slate-600">
          {isAr ? 'ارتفاع لوحة المفاتيح' : 'Keyboard Height'}
        </div>
        <div className="grid grid-cols-3 gap-1.5 rounded-lg bg-slate-100 p-1">
          {heightOptions.map((opt) => (
            <button
              key={opt.id}
              type="button"
              onClick={() => onUpdatePrefs({ keyboardHeight: opt.id })}
              className={`min-h-[34px] rounded-md text-xs font-medium transition-colors whitespace-nowrap ${
                prefs.keyboardHeight === opt.id
                  ? 'bg-white text-slate-900 shadow-xs'
                  : 'text-slate-600 hover:text-slate-900'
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
          description={isAr ? 'إظهار الكلمات المقترحة والاختصارات أعلى اللوحة' : 'Show candidate predictions and shortcuts above keys'}
          checked={prefs.showSuggestions}
          onChange={(v) => onUpdatePrefs({ showSuggestions: v })}
        />
        <ToggleRow
          label={isAr ? 'شريط التشكيل السريع' : 'Arabic Diacritics Row'}
          description={isAr ? 'عرض الحركات والتطويل أعلى الحروف العربية' : 'Quick tashkeel strip above Arabic letters'}
          checked={prefs.showDiacriticsRow}
          onChange={(v) => onUpdatePrefs({ showDiacriticsRow: v })}
        />
        <ToggleRow
          label={isAr ? 'منبثق معاينة الحرف' : 'Key Press Popup'}
          description={isAr ? 'تكبير الحرف عند الضغط على المفتاح' : 'Show floating preview bubble on key press'}
          checked={prefs.showKeyPopup}
          onChange={(v) => onUpdatePrefs({ showKeyPopup: v })}
        />
        <ToggleRow
          label={isAr ? 'تكبير الحروف تلقائياً' : 'Auto-Capitalization'}
          description={isAr ? 'الحرف الأول كبير في بداية الجملة الإنجليزية' : 'Capitalize first letter of English sentences'}
          checked={prefs.autoCaps}
          onChange={(v) => onUpdatePrefs({ autoCaps: v })}
        />
        <ToggleRow
          label={isAr ? 'نقطة عند الضغط المزدوج للمسافة' : 'Double-Space Period'}
          description={isAr ? 'تحويل المسافتين السريعتين إلى نقطة' : 'Insert period when tapping spacebar twice'}
          checked={prefs.doubleSpacePeriod}
          onChange={(v) => onUpdatePrefs({ doubleSpacePeriod: v })}
        />
        <ToggleRow
          label={isAr ? 'صوت النقر على المفاتيح' : 'Key Click Sound'}
          description={isAr ? 'تشغيل نقرة صوتية خفيفة عند الكتابة' : 'Synthesized tactile click feedback'}
          checked={prefs.soundEnabled}
          onChange={(v) => onUpdatePrefs({ soundEnabled: v })}
        />
      </div>

      {prefs.soundEnabled && (
        <div className="mt-3 border-t border-slate-100 pt-3">
          <div className="mb-1.5 flex items-center justify-between text-xs">
            <span className="font-medium text-slate-700">
              {isAr ? 'مستوى الصوت' : 'Click Volume'}
            </span>
            <span className="font-mono-tabular text-slate-500">
              {Math.round(prefs.soundVolume * 100)}%
            </span>
          </div>
          <input
            type="range"
            min={0.1}
            max={1}
            step={0.1}
            value={prefs.soundVolume}
            onChange={(e) => onUpdatePrefs({ soundVolume: Number(e.target.value) })}
            className="w-full accent-[#1B204B]"
          />
        </div>
      )}
    </aside>
  );
}
