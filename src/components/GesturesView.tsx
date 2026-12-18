import React, { useRef, useState } from 'react';
import {
  ArrowDown,
  ArrowLeft,
  ArrowRight,
  ArrowUp,
  Hand,
  RotateCcw,
} from 'lucide-react';
import { GestureActionId, GestureConfig, LanguageMode } from '../types/keyboard';
import { PrinceAnasIcon } from './PrinceAnasIcon';

interface GesturesViewProps {
  gestures: GestureConfig;
  uiLanguage: LanguageMode;
  onUpdateGestures: (patch: Partial<GestureConfig>) => void;
  onResetGestures: () => void;
  onTestAction: (action: GestureActionId) => void;
}

export const GESTURE_ACTION_LABELS: Record<
  GestureActionId,
  { ar: string; en: string }
> = {
  none: { ar: 'بدون إجراء', en: 'None' },
  shift_toggle: { ar: 'تبديل الأحرف الكبيرة / التشكيل (Shift)', en: 'Toggle Shift / Diacritics' },
  switch_language: { ar: 'تبديل اللغة (عربي / English)', en: 'Switch Language (AR / EN)' },
  open_emoji: { ar: 'فتح لوحة الإيموجي', en: 'Open Emoji Panel' },
  delete_word: { ar: 'حذف آخر كلمة', en: 'Delete Previous Word' },
  clear_line: { ar: 'مسح النص الحالي', en: 'Clear Current Text' },
  insert_greeting: { ar: 'إدراج تحية «السلام عليكم»', en: 'Insert Greeting' },
  hide_keyboard_notice: { ar: 'إظهار إشعار إخفاء الكيبورد', en: 'Dismiss Keyboard Notice' },
  cursor_left: { ar: 'تحريك المؤشر يساراً', en: 'Move Cursor Left' },
  cursor_right: { ar: 'تحريك المؤشر يميناً', en: 'Move Cursor Right' },
};

const ACTION_OPTIONS = Object.keys(GESTURE_ACTION_LABELS) as GestureActionId[];

export function GesturesView({
  gestures,
  uiLanguage,
  onUpdateGestures,
  onResetGestures,
  onTestAction,
}: GesturesViewProps) {
  const isAr = uiLanguage === 'ar';
  const startPointRef = useRef<{ x: number; y: number } | null>(null);
  const [lastDetected, setLastDetected] = useState<{
    direction: string;
    actionLabel: string;
  } | null>(null);

  const threshold =
    gestures.sensitivity === 'high' ? 28 : gestures.sensitivity === 'low' ? 62 : 44;

  const triggerDirection = (dir: 'up' | 'down' | 'left' | 'right') => {
    const actionId =
      dir === 'up'
        ? gestures.swipeUp
        : dir === 'down'
        ? gestures.swipeDown
        : dir === 'left'
        ? gestures.swipeLeft
        : gestures.swipeRight;
    const dirLabel =
      dir === 'up'
        ? isAr ? 'سحب للأعلى' : 'Swipe Up'
        : dir === 'down'
        ? isAr ? 'سحب للأسفل' : 'Swipe Down'
        : dir === 'left'
        ? isAr ? 'سحب لليسار' : 'Swipe Left'
        : isAr ? 'سحب لليمين' : 'Swipe Right';
    setLastDetected({
      direction: dirLabel,
      actionLabel: isAr
        ? GESTURE_ACTION_LABELS[actionId].ar
        : GESTURE_ACTION_LABELS[actionId].en,
    });
    onTestAction(actionId);
  };

  const handlePointerDown = (e: React.PointerEvent<HTMLDivElement>) => {
    startPointRef.current = { x: e.clientX, y: e.clientY };
    e.currentTarget.setPointerCapture(e.pointerId);
  };

  const handlePointerUp = (e: React.PointerEvent<HTMLDivElement>) => {
    const start = startPointRef.current;
    startPointRef.current = null;
    if (!start) return;
    const dx = e.clientX - start.x;
    const dy = e.clientY - start.y;
    if (Math.abs(dx) < threshold && Math.abs(dy) < threshold) return;
    if (Math.abs(dx) > Math.abs(dy)) {
      triggerDirection(dx < 0 ? 'left' : 'right');
    } else {
      triggerDirection(dy < 0 ? 'up' : 'down');
    }
  };

  const mappingRows: {
    key: 'swipeUp' | 'swipeDown' | 'swipeLeft' | 'swipeRight';
    titleAr: string;
    titleEn: string;
    icon: typeof ArrowUp;
  }[] = [
    { key: 'swipeUp', titleAr: 'السحب للأعلى', titleEn: 'Swipe Up', icon: ArrowUp },
    { key: 'swipeDown', titleAr: 'السحب للأسفل', titleEn: 'Swipe Down', icon: ArrowDown },
    { key: 'swipeLeft', titleAr: 'السحب لليسار', titleEn: 'Swipe Left', icon: ArrowLeft },
    { key: 'swipeRight', titleAr: 'السحب لليمين', titleEn: 'Swipe Right', icon: ArrowRight },
  ];

  return (
    <section className="animate-pa-fade space-y-6">
      {/* Unified Header — single golden 'A' logo, zero duplicate or inverted marks */}
      <div className="flex flex-wrap items-center justify-between gap-4 border-b border-slate-200 pb-5">
        <div className="flex items-center gap-3.5">
          <PrinceAnasIcon size={48} className="shrink-0" />
          <div>
            <h1 className="font-arabic text-2xl font-bold tracking-tight text-[#141A3F]">
              {isAr ? 'شاشة الإيماءات والتحكم' : 'Gestures & Swipe Control'}
            </h1>
            <p className="mt-0.5 text-sm text-slate-600">
              {isAr
                ? 'اضبط إيماءات كيبورد البرنس أنس وجرّبها مباشرة على لوحة الاختبار.'
                : 'Customize Prince Anas Keyboard swipe actions and test them on the live pad.'}
            </p>
          </div>
        </div>

        <button
          type="button"
          onClick={onResetGestures}
          className="inline-flex min-h-[42px] items-center gap-1.5 whitespace-nowrap rounded-xl border border-slate-200 bg-white px-4 text-xs font-semibold text-slate-700 transition-colors hover:border-[#141A3F] hover:text-[#141A3F]"
        >
          <RotateCcw className="h-3.5 w-3.5" />
          {isAr ? 'استعادة الإيماءات الافتراضية' : 'Reset Gestures'}
        </button>
      </div>

      <div className="grid grid-cols-1 gap-6 lg:grid-cols-12">
        {/* Interactive Practice Pad */}
        <div className="rounded-2xl border border-slate-200 bg-white p-5 lg:col-span-5">
          <div className="mb-3 flex items-center justify-between">
            <h2 className="text-base font-bold text-[#141A3F]">
              {isAr ? 'منطقة اختبار الإيماءات' : 'Interactive Gesture Pad'}
            </h2>
            <span className="text-xs font-medium text-slate-500">
              {isAr ? 'اسحب في أي اتجاه' : 'Swipe any direction'}
            </span>
          </div>

          <div
            onPointerDown={handlePointerDown}
            onPointerUp={handlePointerUp}
            className="flex h-64 touch-none select-none flex-col items-center justify-center rounded-2xl border-2 border-dashed border-[#D9B566]/60 bg-[#141A3F] p-6 text-center text-[#F3E2B3] transition-colors active:bg-[#1B224F]"
          >
            <Hand className="mb-3 h-8 w-8 text-[#D9B566]" />
            {lastDetected ? (
              <>
                <div className="text-base font-bold text-[#F8E9BE]">
                  {lastDetected.direction}
                </div>
                <div className="mt-1 text-xs text-slate-200">
                  {lastDetected.actionLabel}
                </div>
              </>
            ) : (
              <>
                <div className="text-sm font-semibold text-[#F8E9BE]">
                  {isAr ? 'اسحب هنا للأعلى أو الأسفل أو الجانبين' : 'Swipe up, down, left, or right here'}
                </div>
                <div className="mt-1.5 text-xs text-slate-300">
                  {isAr
                    ? 'تعمل الإيماءات أيضاً مباشرة فوق لوحة المفاتيح.'
                    : 'Gestures also work directly on the live keyboard deck.'}
                </div>
              </>
            )}
          </div>

          {/* Direct Test Triggers for Mouse / Accessibility */}
          <div className="mt-4 grid grid-cols-4 gap-2">
            {mappingRows.map((row) => {
              const Icon = row.icon;
              const dir =
                row.key === 'swipeUp'
                  ? 'up'
                  : row.key === 'swipeDown'
                  ? 'down'
                  : row.key === 'swipeLeft'
                  ? 'left'
                  : 'right';
              return (
                <button
                  key={row.key}
                  type="button"
                  onClick={() => triggerDirection(dir)}
                  className="flex min-h-[44px] flex-col items-center justify-center rounded-xl border border-slate-200 bg-slate-50 p-2 text-[11px] font-semibold text-[#141A3F] transition-colors hover:border-[#D9B566] hover:bg-white"
                >
                  <Icon className="mb-0.5 h-4 w-4" />
                  <span>{isAr ? row.titleAr.replace('السحب ', '') : row.titleEn.replace('Swipe ', '')}</span>
                </button>
              );
            })}
          </div>
        </div>

        {/* Gesture Action Configuration */}
        <div className="space-y-4 rounded-2xl border border-slate-200 bg-white p-5 lg:col-span-7">
          <h2 className="text-base font-bold text-[#141A3F]">
            {isAr ? 'تخصيص أوامر الإيماءات' : 'Gesture Action Mapping'}
          </h2>

          <div className="divide-y divide-slate-100">
            {mappingRows.map((row) => {
              const Icon = row.icon;
              return (
                <div
                  key={row.key}
                  className="flex flex-col gap-2 py-3.5 sm:flex-row sm:items-center sm:justify-between"
                >
                  <div className="flex items-center gap-3">
                    <span className="flex h-9 w-9 shrink-0 items-center justify-center rounded-lg bg-[#141A3F]/8 text-[#141A3F]">
                      <Icon className="h-4 w-4" />
                    </span>
                    <span className="text-sm font-semibold text-slate-900">
                      {isAr ? row.titleAr : row.titleEn}
                    </span>
                  </div>
                  <select
                    value={gestures[row.key]}
                    onChange={(e) =>
                      onUpdateGestures({ [row.key]: e.target.value as GestureActionId })
                    }
                    className="min-h-[40px] rounded-xl border border-slate-200 bg-slate-50 px-3 text-xs font-medium text-slate-900 focus:border-[#141A3F] focus:bg-white focus:outline-none sm:w-64"
                  >
                    {ACTION_OPTIONS.map((id) => (
                      <option key={id} value={id}>
                        {isAr ? GESTURE_ACTION_LABELS[id].ar : GESTURE_ACTION_LABELS[id].en}
                      </option>
                    ))}
                  </select>
                </div>
              );
            })}
          </div>

          {/* Dedicated Spacebar & Backspace Gestures */}
          <div className="space-y-3 border-t border-slate-100 pt-4">
            <label className="flex cursor-pointer items-center justify-between gap-4">
              <div>
                <div className="text-sm font-semibold text-slate-900">
                  {isAr ? 'تحريك المؤشر بالسحب على المسافة' : 'Spacebar Cursor Swipe'}
                </div>
                <div className="text-xs text-slate-500">
                  {isAr
                    ? 'اسحب يميناً أو يساراً فوق مفتاح المسافة لتنقل المؤشر بدقة.'
                    : 'Drag horizontally along the spacebar to scrub text cursor.'}
                </div>
              </div>
              <input
                type="checkbox"
                checked={gestures.spacebarSwipeCursor}
                onChange={(e) =>
                  onUpdateGestures({ spacebarSwipeCursor: e.target.checked })
                }
                className="h-5 w-5 accent-[#141A3F]"
              />
            </label>

            <label className="flex cursor-pointer items-center justify-between gap-4">
              <div>
                <div className="text-sm font-semibold text-slate-900">
                  {isAr ? 'حذف كلمة كاملة بالسحب على مفتاح الحذف' : 'Backspace Swipe Delete Word'}
                </div>
                <div className="text-xs text-slate-500">
                  {isAr
                    ? 'اسحب على زر الحذف لمسح الكلمة السابقة دفعة واحدة.'
                    : 'Swipe across backspace to remove the previous word.'}
                </div>
              </div>
              <input
                type="checkbox"
                checked={gestures.backspaceSwipeDeleteWord}
                onChange={(e) =>
                  onUpdateGestures({ backspaceSwipeDeleteWord: e.target.checked })
                }
                className="h-5 w-5 accent-[#141A3F]"
              />
            </label>
          </div>

          {/* Sensitivity */}
          <div className="border-t border-slate-100 pt-4">
            <div className="mb-2 text-xs font-semibold text-slate-700">
              {isAr ? 'حساسية السحب' : 'Swipe Sensitivity'}
            </div>
            <div className="grid grid-cols-3 gap-1.5 rounded-xl bg-slate-100 p-1">
              {(
                [
                  { id: 'low', ar: 'منخفضة', en: 'Low' },
                  { id: 'medium', ar: 'متوسطة', en: 'Medium' },
                  { id: 'high', ar: 'عالية', en: 'High' },
                ] as const
              ).map((opt) => (
                <button
                  key={opt.id}
                  type="button"
                  onClick={() => onUpdateGestures({ sensitivity: opt.id })}
                  className={`min-h-[38px] rounded-lg text-xs font-semibold transition-colors ${
                    gestures.sensitivity === opt.id
                      ? 'bg-white text-[#141A3F] shadow-xs'
                      : 'text-slate-600 hover:text-[#141A3F]'
                  }`}
                >
                  {isAr ? opt.ar : opt.en}
                </button>
              ))}
            </div>
          </div>
        </div>
      </div>
    </section>
  );
}
