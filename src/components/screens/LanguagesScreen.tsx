import { ArrowRight } from 'lucide-react';

interface LanguagesScreenProps {
  arabicDefault: boolean;
  onSelect: (arabic: boolean) => void;
  onBack: () => void;
}

const LANGUAGE_OPTIONS = [
  { arabic: true, label: 'العربية', detail: 'تخطيط عربي قياسي مع صف الأرقام الاختياري' },
  { arabic: false, label: 'English', detail: 'QWERTY مع اقتراحات القاموس الثنائي وتصحيح القرب' },
];

export function LanguagesScreen({ arabicDefault, onSelect, onBack }: LanguagesScreenProps) {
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
        <h1 className="text-xl font-bold text-ivory">اللغات والزخرفة</h1>
        <span className="w-16" aria-hidden="true" />
      </div>

      <p className="text-sm leading-relaxed text-muted">
        اختر لغة البداية. يمكن التبديل بين العربية والإنجليزية من زر الكرة الأرضية داخل لوحة
        المفاتيح.
      </p>

      <div className="flex flex-col gap-2.5">
        {LANGUAGE_OPTIONS.map((option) => {
          const selected = arabicDefault === option.arabic;
          return (
            <button
              key={option.label}
              type="button"
              onClick={() => onSelect(option.arabic)}
              aria-pressed={selected}
              className={`flex min-h-[68px] w-full items-center gap-3.5 rounded-2xl border px-4 py-3.5 text-right transition-colors ${
                selected
                  ? 'border-2 border-gold bg-raised'
                  : 'border border-edge bg-panel hover:border-gold/50'
              }`}
            >
              <span
                className={`flex h-5 w-5 shrink-0 items-center justify-center rounded-full border-2 ${
                  selected ? 'border-gold' : 'border-muted'
                }`}
              >
                {selected && <span className="h-2.5 w-2.5 rounded-full bg-gold" />}
              </span>
              <span className="min-w-0 flex-1">
                <span className="block text-base font-semibold text-ivory">{option.label}</span>
                <span className="mt-0.5 block text-xs text-muted">{option.detail}</span>
              </span>
              {selected && <span className="text-xs font-semibold text-gold">لغة البداية</span>}
            </button>
          );
        })}
      </div>

      <p className="mt-1 text-xs leading-relaxed text-muted">
        المحرك الأصلي المتاح حالياً يتضمن تخطيط العربية والإنجليزية فقط. لا تتوفر بعد حزم لغات
        إضافية أو خطوط زخرفية مستقلة.
      </p>
    </div>
  );
}
