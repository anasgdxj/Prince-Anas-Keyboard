import { Check } from 'lucide-react';
import { THEME_SKINS } from '../data/themes';
import { LanguageMode, ThemeSkin } from '../types/keyboard';

interface ThemesViewProps {
  activeThemeId: string;
  uiLanguage: LanguageMode;
  onSelectTheme: (themeId: string) => void;
  onOpenKeyboard: () => void;
}

function MiniKeyboardPreview({ skin, isAr }: { skin: ThemeSkin; isAr: boolean }) {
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
            className="flex h-7 w-8 items-center justify-center rounded text-[11px] font-semibold"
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
            className="flex h-7 w-10 items-center justify-center rounded text-[11px] font-semibold"
            style={{ backgroundColor: skin.accentBg, color: skin.accentText }}
          >
            ↵
          </div>
        </div>
        <div className="flex gap-1">
          <div
            className="flex h-6 flex-[1.2] items-center justify-center rounded text-[10px] font-semibold"
            style={{ backgroundColor: skin.actionBg, color: skin.actionText }}
          >
            EN
          </div>
          <div
            className="font-arabic flex h-6 flex-[4.2] items-center justify-center rounded text-[10px] font-medium"
            style={{
              backgroundColor: skin.keyBg,
              color: skin.keyText,
              boxShadow: skin.keyShadow,
            }}
          >
            {isAr ? 'كيبورد البرنس أنس' : 'Prince Anas Keyboard'}
          </div>
          <div
            className="flex h-6 flex-[1.1] items-center justify-center rounded text-[10px] font-semibold"
            style={{ backgroundColor: skin.accentBg, color: skin.accentText }}
          >
            .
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
    <section className="animate-pa-fade space-y-6">
      <div className="flex flex-wrap items-end justify-between gap-4 border-b border-slate-200 pb-4">
        <div>
          <h1 className="font-arabic text-2xl font-bold tracking-tight text-[#141A3F]">
            {isAr ? 'مكتبة الثيمات والألوان' : 'Keyboard Skins & Themes'}
          </h1>
          <p className="mt-1 text-sm text-slate-600">
            {isAr
              ? 'اختر مظهر كيبورد البرنس أنس ليُطبّق فوراً ويُحفظ تلقائياً.'
              : 'Select a visual skin to apply immediately across Prince Anas Keyboard.'}
          </p>
        </div>

        <button
          type="button"
          onClick={onOpenKeyboard}
          className="min-h-[42px] whitespace-nowrap rounded-xl bg-[#141A3F] px-5 text-xs font-semibold text-[#F3E2B3] transition-colors hover:bg-[#222B63]"
        >
          {isAr ? 'اختبار الثيم في الكيبورد' : 'Test in Keyboard'}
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
              className={`group flex flex-col justify-between rounded-2xl border bg-white p-4 text-start transition-all focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-[#141A3F] ${
                isActive
                  ? 'border-[#141A3F] ring-2 ring-[#D9B566]/45'
                  : 'border-slate-200 hover:border-slate-300'
              }`}
            >
              <div className="w-full space-y-3.5">
                <MiniKeyboardPreview skin={skin} isAr={isAr} />

                <div className="flex items-start justify-between gap-3">
                  <div>
                    <h2 className="text-base font-bold text-[#141A3F]">
                      {isAr ? skin.nameAr : skin.nameEn}
                    </h2>
                    <div className="mt-0.5 text-xs text-slate-500">
                      {isAr ? skin.nameEn : skin.nameAr}
                    </div>
                  </div>
                  {isActive && (
                    <span className="inline-flex h-6 w-6 shrink-0 items-center justify-center rounded-full bg-[#141A3F] text-[#F3E2B3]">
                      <Check className="h-3.5 w-3.5" />
                    </span>
                  )}
                </div>

                <p className="text-xs leading-relaxed text-slate-600">
                  {isAr ? skin.subtitleAr : skin.subtitleEn}
                </p>
              </div>

              <div className="mt-4 flex w-full items-center justify-between border-t border-slate-100 pt-3 text-xs text-slate-500">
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
                <span className="font-semibold text-[#141A3F]">
                  {isActive
                    ? isAr ? 'مفعّل حالياً' : 'Active'
                    : isAr ? 'تطبيق الثيم' : 'Apply skin'}
                </span>
              </div>
            </button>
          );
        })}
      </div>
    </section>
  );
}
