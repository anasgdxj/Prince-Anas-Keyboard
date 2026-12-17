import { Check } from 'lucide-react';
import { THEME_SKINS } from '../data/themes';
import { LanguageMode, ThemeSkin } from '../types/keyboard';

interface ThemesViewProps {
  activeThemeId: string;
  uiLanguage: LanguageMode;
  onSelectTheme: (themeId: string) => void;
  onOpenKeyboard: () => void;
}

function MiniKeyboardPreview({ skin }: { skin: ThemeSkin }) {
  const sampleRow1 = ['ض', 'ص', 'ث', 'ق', 'ف', 'غ', 'ع', 'ه'];
  const sampleRow2 = ['ش', 'س', 'ي', 'ب', 'ل', 'ا', 'ت'];

  return (
    <div
      className="rounded-xl border p-2.5"
      style={{ backgroundColor: skin.boardBg, borderColor: skin.boardBorder }}
    >
      <div
        className="mb-2 flex items-center gap-2 rounded-md px-2 py-1 text-[11px]"
        style={{ backgroundColor: skin.suggestionBg, color: skin.suggestionText }}
      >
        <span
          className="rounded px-1.5 py-0.5 font-semibold"
          style={{
            backgroundColor: skin.suggestionHighlightBg,
            color: skin.suggestionHighlightText,
          }}
        >
          البرنس أنس
        </span>
        <span className="opacity-80">السلام</span>
        <span className="opacity-80">مرحبا</span>
      </div>
      <div className="space-y-1.5">
        <div className="flex gap-1">
          {sampleRow1.map((ch) => (
            <div
              key={ch}
              className="font-arabic flex h-7 flex-1 items-center justify-center rounded text-xs font-semibold"
              style={{
                backgroundColor: skin.keyBg,
                color: skin.keyText,
                boxShadow: skin.keyShadow,
              }}
            >
              {ch}
            </div>
          ))}
        </div>
        <div className="flex gap-1">
          <div
            className="flex h-7 w-9 items-center justify-center rounded text-[11px] font-semibold"
            style={{ backgroundColor: skin.actionBg, color: skin.actionText }}
          >
            ⇧
          </div>
          {sampleRow2.map((ch) => (
            <div
              key={ch}
              className="font-arabic flex h-7 flex-1 items-center justify-center rounded text-xs font-semibold"
              style={{
                backgroundColor: skin.keyBg,
                color: skin.keyText,
                boxShadow: skin.keyShadow,
              }}
            >
              {ch}
            </div>
          ))}
          <div
            className="flex h-7 w-11 items-center justify-center rounded text-[11px] font-semibold"
            style={{ backgroundColor: skin.accentBg, color: skin.accentText }}
          >
            ↵
          </div>
        </div>
      </div>
    </div>
  );
}

export function ThemesView({
  activeThemeId,
  uiLanguage,
  onSelectTheme,
  onOpenKeyboard,
}: ThemesViewProps) {
  const isAr = uiLanguage === 'ar';

  return (
    <section className="space-y-6">
      <div className="flex flex-wrap items-end justify-between gap-4 border-b border-slate-200 pb-4">
        <div>
          <h1 className="text-2xl font-bold tracking-tight text-slate-900">
            {isAr ? 'مكتبة الثيمات والألوان' : 'Keyboard Skins & Themes'}
          </h1>
          <p className="mt-1 text-sm text-slate-600">
            {isAr
              ? 'اختر مظهر لوحة المفاتيح المفضل لديك ليتم تطبيقه مباشرة وحفظه.'
              : 'Select a visual skin to apply immediately across the interactive keyboard.'}
          </p>
        </div>

        <button
          type="button"
          onClick={onOpenKeyboard}
          className="min-h-[40px] rounded-lg border border-slate-200 bg-white px-4 py-2 text-xs font-semibold text-slate-800 transition-colors hover:bg-slate-50 whitespace-nowrap"
        >
          {isAr ? 'اختبار الثيم في اللوحة' : 'Test in Keyboard'}
        </button>
      </div>

      <div className="grid grid-cols-1 gap-5 md:grid-cols-2 lg:grid-cols-3">
        {THEME_SKINS.map((skin) => {
          const isActive = skin.id === activeThemeId;
          return (
            <button
              key={skin.id}
              type="button"
              onClick={() => onSelectTheme(skin.id)}
              className={`group flex flex-col justify-between rounded-2xl border bg-white p-4 text-left transition-all focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-indigo-900 ${
                isActive
                  ? 'border-indigo-900 ring-2 ring-indigo-900/15'
                  : 'border-slate-200 hover:border-slate-300'
              }`}
            >
              <div className="w-full space-y-3.5">
                <MiniKeyboardPreview skin={skin} />

                <div className="flex items-start justify-between gap-3">
                  <div>
                    <h2 className="text-base font-semibold text-slate-900">
                      {isAr ? skin.nameAr : skin.nameEn}
                    </h2>
                    <div className="mt-0.5 text-xs text-slate-500">
                      {isAr ? skin.nameEn : skin.nameAr}
                    </div>
                  </div>
                  {isActive && (
                    <span className="inline-flex h-6 w-6 shrink-0 items-center justify-center rounded-full bg-[#1B204B] text-white">
                      <Check className="h-3.5 w-3.5" />
                    </span>
                  )}
                </div>

                <p className="text-xs leading-relaxed text-slate-600">{skin.subtitle}</p>
              </div>

              <div className="mt-4 flex items-center justify-between border-t border-slate-100 pt-3 text-xs text-slate-500">
                <div className="flex items-center gap-1.5">
                  <span
                    className="h-3.5 w-3.5 rounded-full border border-black/10"
                    style={{ backgroundColor: skin.swatchPrimary }}
                  />
                  <span
                    className="h-3.5 w-3.5 rounded-full border border-black/10"
                    style={{ backgroundColor: skin.swatchSecondary }}
                  />
                  <span
                    className="h-3.5 w-3.5 rounded-full border border-black/10"
                    style={{ backgroundColor: skin.swatchAccent }}
                  />
                </div>
                <span className="font-medium text-slate-700">
                  {isActive ? (isAr ? 'مفعّل حالياً' : 'Active') : isAr ? 'تفعيل الثيم' : 'Apply skin'}
                </span>
              </div>
            </button>
          );
        })}
      </div>
    </section>
  );
}
