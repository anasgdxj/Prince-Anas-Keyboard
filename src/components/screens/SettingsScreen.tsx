import { ArrowRight } from 'lucide-react';
import type { KeyboardSettings } from '../../types';

interface SettingsScreenProps {
  settings: KeyboardSettings;
  onUpdate: (patch: Partial<KeyboardSettings>) => void;
  onBack: () => void;
}

interface ToggleRowProps {
  title: string;
  description: string;
  checked: boolean;
  onChange: (checked: boolean) => void;
}

function ToggleRow({ title, description, checked, onChange }: ToggleRowProps) {
  return (
    <div className="flex items-center justify-between gap-4 rounded-2xl border border-edge bg-panel px-4 py-4">
      <div className="min-w-0 flex-1">
        <p className="text-[15px] font-semibold text-ivory">{title}</p>
        <p className="mt-0.5 text-xs leading-relaxed text-muted">{description}</p>
      </div>
      <button
        type="button"
        role="switch"
        aria-checked={checked}
        aria-label={title}
        onClick={() => onChange(!checked)}
        className={`relative inline-flex h-7 w-12 shrink-0 cursor-pointer items-center rounded-full border transition-colors duration-150 ${
          checked ? 'border-gold bg-gold' : 'border-edge bg-raised'
        }`}
      >
        <span
          className={`inline-block h-5 w-5 rounded-full bg-night shadow transition-transform duration-150 ${
            checked ? '-translate-x-1' : '-translate-x-6'
          }`}
        />
      </button>
    </div>
  );
}

export function SettingsScreen({ settings, onUpdate, onBack }: SettingsScreenProps) {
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
        <h1 className="text-xl font-bold text-ivory">إعدادات الكتابة</h1>
        <span className="w-16" aria-hidden="true" />
      </div>

      <ToggleRow
        title="التصحيح والاقتراحات"
        description="اقتراح الكلمات أثناء الكتابة وبعد المسافة"
        checked={settings.suggestions_enabled}
        onChange={(checked) => onUpdate({ suggestions_enabled: checked })}
      />

      <ToggleRow
        title="صف الأرقام"
        description="إظهار الأرقام فوق صف الحروف"
        checked={settings.number_row_enabled}
        onChange={(checked) => onUpdate({ number_row_enabled: checked })}
      />

      <ToggleRow
        title="اهتزاز المفاتيح"
        description="استجابة لمسية عند الضغط (على الأجهزة الداعمة)"
        checked={settings.vibration_enabled}
        onChange={(checked) => onUpdate({ vibration_enabled: checked })}
      />

      <ToggleRow
        title="صوت المفاتيح"
        description="توليد صوت نقر خفيف عند الضغط على المفاتيح"
        checked={settings.sound_enabled}
        onChange={(checked) => onUpdate({ sound_enabled: checked })}
      />

      <div className="mt-1 rounded-2xl border border-edge bg-panel px-4 py-5">
        <div className="mb-3 flex items-baseline justify-between gap-2">
          <label htmlFor="key-height-slider" className="text-[15px] font-semibold text-ivory">
            ارتفاع الأزرار
          </label>
          <span className="font-mono text-sm font-semibold text-gold tabular-nums">
            {settings.key_height_dp} px
          </span>
        </div>
        <input
          id="key-height-slider"
          type="range"
          min={40}
          max={60}
          step={2}
          value={settings.key_height_dp}
          onChange={(e) => onUpdate({ key_height_dp: Number(e.target.value) })}
          className="prince-slider"
        />
        <div className="mt-2 flex justify-between font-mono text-[11px] text-muted tabular-nums">
          <span>40</span>
          <span>50</span>
          <span>60</span>
        </div>
      </div>

      <p className="px-1 text-xs leading-relaxed text-muted">
        تُحفظ الإعدادات تلقائياً في المتصفح وتُطبّق فوراً على لوحة التجربة المباشرة.
      </p>
    </div>
  );
}
