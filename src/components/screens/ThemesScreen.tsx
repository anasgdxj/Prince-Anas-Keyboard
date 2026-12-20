import { ArrowRight, Check } from 'lucide-react';
import { THEME_OPTIONS } from '../../constants/themes';
import type { KeyboardThemeId } from '../../types';

interface ThemesScreenProps {
  selectedThemeId: KeyboardThemeId;
  onSelect: (themeId: KeyboardThemeId) => void;
  onBack: () => void;
}

export function ThemesScreen({ selectedThemeId, onSelect, onBack }: ThemesScreenProps) {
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
        <h1 className="text-xl font-bold text-ivory">معرض المظاهر</h1>
        <span className="w-16" aria-hidden="true" />
      </div>

      <p className="text-sm leading-relaxed text-muted">
        ستة مظاهر مدمجة. تُحفظ الاختيارات في إعدادات التطبيق ومفتاح الثيم القديم للتوافق.
      </p>

      <div className="grid grid-cols-1 gap-3 sm:grid-cols-2">
        {THEME_OPTIONS.map((option) => {
          const active = selectedThemeId === option.id;
          return (
            <button
              key={option.id}
              type="button"
              onClick={() => onSelect(option.id)}
              aria-pressed={active}
              className={`flex flex-col gap-3 rounded-2xl border p-4 text-right transition-colors active:scale-[0.99] ${
                active
                  ? 'border-2 border-gold bg-raised'
                  : 'border border-edge bg-panel hover:border-gold/50'
              }`}
            >
              <div className="flex w-full items-start justify-between gap-2">
                <div>
                  <h2 className="text-[15px] font-bold text-ivory">{option.title}</h2>
                  <p className="mt-0.5 text-xs text-muted">{option.description}</p>
                </div>
                <span
                  className={`inline-flex items-center gap-1 text-xs font-bold whitespace-nowrap ${
                    active ? 'text-gold' : 'text-muted'
                  }`}
                >
                  {active && <Check className="h-3.5 w-3.5" />}
                  {active ? 'مفعّل' : 'اختيار'}
                </span>
              </div>

              <div className="flex items-center gap-1.5">
                {[option.background, option.key, option.accent, option.text].map((swatch, idx) => (
                  <span
                    key={`${option.id}-${idx}`}
                    className="h-3.5 w-10 rounded-md border border-edge/80"
                    style={{ backgroundColor: swatch }}
                  />
                ))}
                {option.legacyIndex && (
                  <span className="mr-auto font-mono text-[11px] text-muted tabular-nums">
                    #{option.legacyIndex}
                  </span>
                )}
              </div>
            </button>
          );
        })}
      </div>
    </div>
  );
}
