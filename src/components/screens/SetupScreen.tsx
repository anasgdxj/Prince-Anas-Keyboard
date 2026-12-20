import { useState } from 'react';
import { Keyboard, MousePointerClick } from 'lucide-react';
import { loadFirstRunPreferences, saveFirstRunPreferences } from '../../data/settingsStore';
import { BrandMark } from '../BrandMark';

interface SetupScreenProps {
  onContinue: () => void;
  onFocusKeyboard: () => void;
  onNotify: (message: string) => void;
}

export function SetupScreen({ onContinue, onFocusKeyboard, onNotify }: SetupScreenProps) {
  const [skipNextTime, setSkipNextTime] = useState(() => loadFirstRunPreferences().Checkbox1);

  const handleContinue = () => {
    saveFirstRunPreferences({
      click: skipNextTime ? '1' : '0',
      Checkbox1: skipNextTime,
    });
    onContinue();
  };

  return (
    <div className="flex flex-col gap-4 prince-enter">
      <div
        className="rounded-3xl border border-edge p-6"
        style={{
          background: 'linear-gradient(135deg, #263A52 0%, #0D1421 100%)',
        }}
      >
        <div className="flex items-center gap-3.5">
          <BrandMark size={48} className="shrink-0" />
          <div>
            <p className="text-xs font-bold tracking-[0.2em] text-gold">PRINCE ANAS</p>
            <h1 className="mt-1 text-2xl font-bold text-ivory [text-wrap:balance]">
              مرحباً بك في كيبورد البرنس أنس
            </h1>
          </div>
        </div>
        <p className="mt-4 text-sm leading-relaxed text-muted">
          فعّل لوحة المفاتيح من إعدادات النظام على Android أو اختبر تخطيطها ومظهرها ومحرك
          الاقتراحات مباشرة هنا في المتصفح.
        </p>
      </div>

      <button
        type="button"
        onClick={() => {
          onFocusKeyboard();
          onNotify('تم تفعيل لوحة التجربة المباشرة بالجانب.');
        }}
        className="flex min-h-[52px] w-full items-center justify-center gap-2 rounded-2xl bg-gold px-5 text-sm font-bold text-night transition-colors hover:bg-gold-hover active:scale-[0.99]"
      >
        <Keyboard className="h-4 w-4" />
        <span>تفعيل وتجربة لوحة المفاتيح</span>
      </button>

      <button
        type="button"
        onClick={() => {
          onFocusKeyboard();
          onNotify('لوحة البرنس أنس جاهزة للكتابة في حقل الاختبار.');
        }}
        className="flex min-h-[50px] w-full items-center justify-center gap-2 rounded-2xl border border-edge bg-transparent px-5 text-sm font-semibold text-ivory transition-colors hover:bg-raised active:scale-[0.99]"
      >
        <MousePointerClick className="h-4 w-4 text-gold" />
        <span>اختيار كيبورد البرنس أنس</span>
      </button>

      <label className="mt-2 flex min-h-[44px] cursor-pointer items-center gap-3 px-1 text-sm text-muted">
        <input
          type="checkbox"
          checked={skipNextTime}
          onChange={(e) => setSkipNextTime(e.target.checked)}
          className="h-5 w-5 rounded border-edge bg-panel accent-[#D6B36A]"
        />
        <span>لا تعرض هذه الصفحة عند فتح التطبيق لاحقاً</span>
      </label>

      <button
        type="button"
        onClick={handleContinue}
        className="flex min-h-[50px] w-full items-center justify-center rounded-2xl bg-raised px-5 text-sm font-semibold text-ivory transition-colors hover:bg-edge active:scale-[0.99]"
      >
        متابعة إلى لوحة التحكم
      </button>
    </div>
  );
}
