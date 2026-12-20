import { useEffect, useMemo, useRef, useState } from 'react';
import { CornerDownLeft, Delete, Globe, RotateCcw, Copy, Check } from 'lucide-react';
import {
  ARABIC_DIGITS,
  ARABIC_ROWS,
  ENGLISH_ROWS,
  getThemeOption,
  LATIN_DIGITS,
  SYMBOL_ROWS,
} from '../constants/themes';
import { autotextRepository } from '../data/autotextRepository';
import { dictionaryEngine } from '../engine/binaryDictionary';
import { triggerKeyFeedback } from '../engine/feedback';
import {
  buildLatinImeProximityLayout,
  type LatinImeKeyPosition,
  type LatinImeProximityLayout,
} from '../engine/proximityLayout';
import type { KeyboardSettings } from '../types';

interface KeyboardWorkbenchProps {
  settings: KeyboardSettings;
  text: string;
  onTextChange: (next: string) => void;
  onLanguageChange: (arabic: boolean) => void;
  onNotify: (message: string) => void;
  dictReady: boolean;
  inputRef?: React.RefObject<HTMLTextAreaElement | null>;
}

export function KeyboardWorkbench({
  settings,
  text,
  onTextChange,
  onLanguageChange,
  onNotify,
  dictReady,
  inputRef,
}: KeyboardWorkbenchProps) {
  const [arabic, setArabic] = useState(settings.arabic);
  const [shifted, setShifted] = useState(false);
  const [symbols, setSymbols] = useState(false);
  const [candidates, setCandidates] = useState<string[]>([]);
  const [typedCodes, setTypedCodes] = useState<number[][]>([]);
  const [typedWord, setTypedWord] = useState('');
  const [copied, setCopied] = useState(false);
  const [lastExpansion, setLastExpansion] = useState<string | null>(null);
  const [boardSize, setBoardSize] = useState({ width: 0, height: 0 });
  const surfaceRef = useRef<HTMLDivElement | null>(null);
  const localInputRef = useRef<HTMLTextAreaElement | null>(null);
  const resolvedInputRef = inputRef ?? localInputRef;

  useEffect(() => {
    setArabic(settings.arabic);
    setTypedCodes([]);
    setTypedWord('');
    setCandidates([]);
  }, [settings.arabic]);

  useEffect(() => {
    const el = surfaceRef.current;
    if (!el) return;
    const observer = new ResizeObserver((entries) => {
      const rect = entries[0]?.contentRect;
      if (rect) {
        setBoardSize({ width: Math.round(rect.width), height: Math.round(rect.height) });
      }
    });
    observer.observe(el);
    return () => observer.disconnect();
  }, []);

  const theme = getThemeOption(settings.keyboard_theme);
  const safeKeyHeight = Math.min(60, Math.max(40, settings.key_height_dp));

  const proximityLayout: LatinImeProximityLayout | null = useMemo(() => {
    if (boardSize.width <= 0 || boardSize.height <= 0 || arabic || symbols) return null;
    const hPad = 4;
    const vPad = 8;
    const hGap = 3;
    const vGap = 5;
    const candidateHeight = 36;
    const rowOffset = settings.number_row_enabled ? 1 : 0;
    const positions: LatinImeKeyPosition[] = [];

    ENGLISH_ROWS.forEach((row, rowIndex) => {
      const usableWidth = Math.max(row.length, boardSize.width - 2 * hPad - (row.length - 1) * hGap);
      const keyWidth = Math.max(1, Math.floor(usableWidth / row.length));
      row.forEach((letter, keyIndex) => {
        positions.push({
          charCode: letter.charCodeAt(0),
          centerX: hPad + keyIndex * (keyWidth + hGap) + Math.floor(keyWidth / 2),
          centerY:
            vPad +
            candidateHeight +
            vGap +
            (rowIndex + rowOffset) * (safeKeyHeight + vGap) +
            Math.floor(safeKeyHeight / 2),
          width: keyWidth,
          height: safeKeyHeight,
        });
      });
    });

    return buildLatinImeProximityLayout(boardSize.width, boardSize.height, positions);
  }, [boardSize.width, boardSize.height, arabic, symbols, safeKeyHeight, settings.number_row_enabled]);

  const rows = symbols ? SYMBOL_ROWS : arabic ? ARABIC_ROWS : ENGLISH_ROWS;
  const digits = arabic ? ARABIC_DIGITS : LATIN_DIGITS;

  const clearComposing = () => {
    setTypedCodes([]);
    setTypedWord('');
  };

  const refreshSuggestions = (word: string, codes: number[][]) => {
    if (!settings.suggestions_enabled || !word || !dictReady) {
      setCandidates([]);
      return;
    }
    setCandidates(dictionaryEngine.getSuggestions(word, codes));
  };

  const handleCharacterKey = (output: string, event: React.MouseEvent<HTMLButtonElement>) => {
    triggerKeyFeedback(settings.sound_enabled, settings.vibration_enabled);
    setLastExpansion(null);
    const nextText = text + output;
    onTextChange(nextText);

    const isLatinLetter = output.length === 1 && /^[a-zA-Z]$/.test(output);
    if (isLatinLetter && settings.suggestions_enabled && !arabic && !symbols) {
      const lowerCode = output.toLowerCase().charCodeAt(0);
      let alternatives = [lowerCode];
      if (proximityLayout && surfaceRef.current) {
        const boardRect = surfaceRef.current.getBoundingClientRect();
        const x = Math.round(event.clientX - boardRect.left);
        const y = Math.round(event.clientY - boardRect.top);
        alternatives = proximityLayout.proximityCodesAt(x, y, lowerCode);
      }
      const nextWord = typedWord + output;
      const nextCodes = [...typedCodes, alternatives];
      setTypedWord(nextWord);
      setTypedCodes(nextCodes);
      refreshSuggestions(nextWord, nextCodes);
    } else {
      clearComposing();
      setCandidates([]);
    }
  };

  const handleSpace = () => {
    triggerKeyFeedback(settings.sound_enabled, settings.vibration_enabled);
    const beforeCursor = text.slice(-256);
    const shortcutMatch = beforeCursor.match(/\S+$/);
    const shortcut = shortcutMatch ? shortcutMatch[0] : '';
    const expansion = shortcut ? autotextRepository.findExpansion(shortcut) : null;

    let updatedBeforeSpace = text;
    if (expansion) {
      updatedBeforeSpace = text.slice(0, text.length - shortcut.length) + expansion;
      setLastExpansion(`${shortcut} → ${expansion.slice(0, 36)}${expansion.length > 36 ? '…' : ''}`);
    } else {
      setLastExpansion(null);
    }

    onTextChange(`${updatedBeforeSpace} `);

    const prevWordMatch = updatedBeforeSpace.trimEnd().match(/[A-Za-z]+$/);
    const previousWord = prevWordMatch ? prevWordMatch[0] : '';
    clearComposing();

    if (settings.suggestions_enabled && previousWord && dictReady) {
      setCandidates(dictionaryEngine.getBigrams(previousWord));
    } else {
      setCandidates([]);
    }
  };

  const handleCandidateCommit = (candidate: string) => {
    triggerKeyFeedback(settings.sound_enabled, settings.vibration_enabled);
    if (typedWord.length > 0 && text.endsWith(typedWord)) {
      onTextChange(text.slice(0, text.length - typedWord.length) + candidate);
    } else {
      onTextChange(`${text}${candidate} `);
    }
    clearComposing();
    if (settings.suggestions_enabled && dictReady) {
      setCandidates(dictionaryEngine.getBigrams(candidate));
    } else {
      setCandidates([]);
    }
  };

  const handleDelete = () => {
    triggerKeyFeedback(settings.sound_enabled, settings.vibration_enabled);
    setLastExpansion(null);
    if (text.length === 0) return;

    const codePoints = Array.from(text);
    codePoints.pop();
    onTextChange(codePoints.join(''));

    if (typedWord.length > 0) {
      const nextWord = typedWord.slice(0, -1);
      const nextCodes = typedCodes.slice(0, -1);
      setTypedWord(nextWord);
      setTypedCodes(nextCodes);
      refreshSuggestions(nextWord, nextCodes);
    } else {
      setCandidates([]);
    }
  };

  const handleEnter = () => {
    triggerKeyFeedback(settings.sound_enabled, settings.vibration_enabled);
    setLastExpansion(null);
    onTextChange(`${text}\n`);
    clearComposing();
    setCandidates([]);
  };

  const handleToggleLanguage = () => {
    triggerKeyFeedback(settings.sound_enabled, settings.vibration_enabled);
    const nextArabic = !arabic;
    setArabic(nextArabic);
    setSymbols(false);
    setShifted(false);
    clearComposing();
    setCandidates([]);
    onLanguageChange(nextArabic);
  };

  const handleCopy = async () => {
    if (!text) return;
    try {
      await navigator.clipboard.writeText(text);
      setCopied(true);
      onNotify('تم نسخ النص.');
      window.setTimeout(() => setCopied(false), 1800);
    } catch {
      onNotify('تعذر النسخ التلقائي.');
    }
  };

  return (
    <div className="flex flex-col gap-3 rounded-2xl border border-edge bg-panel p-4">
      <div className="flex items-center justify-between gap-2">
        <div>
          <h2 className="text-sm font-semibold text-ivory">تجربة كتابة مباشرة</h2>
          <p className="mt-0.5 text-xs text-muted">
            {theme.title}
            <span aria-hidden="true" className="mx-1.5">·</span>
            {arabic ? 'العربية' : 'English'}
            <span aria-hidden="true" className="mx-1.5">·</span>
            <span className="font-mono tabular-nums">{safeKeyHeight}px</span>
          </p>
        </div>
        <div className="flex items-center gap-1.5">
          <button
            type="button"
            onClick={handleCopy}
            disabled={!text}
            aria-label="نسخ النص"
            className="flex min-h-[38px] items-center gap-1.5 rounded-lg border border-edge bg-raised px-3 text-xs font-medium text-ivory transition-colors hover:border-gold/50 disabled:cursor-not-allowed disabled:opacity-40"
          >
            {copied ? <Check className="h-3.5 w-3.5 text-gold" /> : <Copy className="h-3.5 w-3.5 text-muted" />}
            <span>{copied ? 'تم' : 'نسخ'}</span>
          </button>
          <button
            type="button"
            onClick={() => {
              onTextChange('');
              clearComposing();
              setCandidates([]);
              setLastExpansion(null);
            }}
            disabled={!text}
            aria-label="مسح النص"
            className="flex min-h-[38px] min-w-[38px] items-center justify-center rounded-lg border border-edge bg-raised text-muted transition-colors hover:border-gold/50 hover:text-ivory disabled:cursor-not-allowed disabled:opacity-40"
          >
            <RotateCcw className="h-3.5 w-3.5" />
          </button>
        </div>
      </div>

      <textarea
        ref={resolvedInputRef}
        value={text}
        onChange={(e) => {
          const val = e.target.value;
          onTextChange(val);
          const match = val.match(/[A-Za-z]+$/);
          if (match && settings.suggestions_enabled && !arabic && dictReady) {
            const word = match[0];
            setTypedWord(word);
            const fallbackCodes = Array.from(word.toLowerCase()).map((c) => [c.charCodeAt(0)]);
            setTypedCodes(fallbackCodes);
            refreshSuggestions(word, fallbackCodes);
          } else {
            clearComposing();
            setCandidates([]);
          }
        }}
        dir={arabic ? 'rtl' : 'ltr'}
        rows={3}
        placeholder={
          arabic
            ? 'اكتب هنا أو استخدم أزرار الكيبورد بالأسفل (جرّب كتابة اختصار ثم مسافة)...'
            : 'Type here or tap keys below to test live binary dictionary suggestions...'
        }
        className="w-full resize-none rounded-xl border border-edge bg-night px-3.5 py-3 text-sm leading-relaxed text-ivory placeholder:text-muted/60 focus:border-gold focus:outline-none"
      />

      {lastExpansion && (
        <div className="text-xs text-gold">
          تم التوسيع تلقائياً: <span className="font-mono">{lastExpansion}</span>
        </div>
      )}

      {/* Interactive Keyboard Surface — faithful port of KeyboardSurface.kt */}
      <div
        ref={surfaceRef}
        dir="ltr"
        className="flex w-full select-none flex-col gap-[5px] rounded-xl p-[6px] pt-2 transition-colors duration-150"
        style={{
          backgroundColor: theme.background,
          border: `1px solid ${settings.keyboard_theme === 'ceramic' ? '#d1d5db' : '#263447'}`,
        }}
      >
        {/* Candidate Strip */}
        <div className="flex h-9 w-full items-center gap-1">
          {!arabic && !symbols && settings.suggestions_enabled && candidates.length > 0 ? (
            candidates.slice(0, 5).map((candidate) => (
              <button
                key={candidate}
                type="button"
                onClick={() => handleCandidateCommit(candidate)}
                className="flex h-9 min-w-0 flex-1 items-center justify-center rounded-lg px-1.5 text-[13px] font-medium transition-transform active:scale-95"
                style={{
                  backgroundColor: theme.candidate,
                  color: theme.accent,
                }}
              >
                <span className="truncate">{candidate}</span>
              </button>
            ))
          ) : (
            <div
              className="flex h-9 w-full items-center justify-center text-[11px] font-medium"
              style={{ color: theme.text, opacity: 0.6 }}
            >
              {arabic
                ? 'لوحة البرنس أنس'
                : symbols
                  ? 'الأرقام والرموز'
                  : settings.suggestions_enabled
                    ? dictReady
                      ? 'اكتب لتظهر الاقتراحات من القاموس'
                      : 'جارٍ تحميل القاموس...'
                    : 'الاقتراحات متوقفة'}
            </div>
          )}
        </div>

        {/* Optional Number Row */}
        {settings.number_row_enabled && !symbols && (
          <div className="flex w-full gap-[3px]">
            {digits.map((digit) => (
              <button
                key={digit}
                type="button"
                onClick={(e) => handleCharacterKey(digit, e)}
                className="flex flex-1 items-center justify-center rounded-[9px] text-[15px] font-semibold transition-transform active:scale-[0.94]"
                style={{
                  height: `${safeKeyHeight}px`,
                  backgroundColor: theme.key,
                  color: theme.text,
                }}
              >
                {digit}
              </button>
            ))}
          </div>
        )}

        {/* Letter / Symbol Rows */}
        {rows.map((row, rowIndex) => (
          <div key={rowIndex} className="flex w-full gap-[3px]">
            {row.map((key) => {
              const output = !arabic && !symbols && shifted ? key.toUpperCase() : key;
              return (
                <button
                  key={`${rowIndex}-${key}`}
                  type="button"
                  onClick={(e) => handleCharacterKey(output, e)}
                  className="flex flex-1 items-center justify-center rounded-[9px] text-[16px] font-semibold transition-transform active:scale-[0.94]"
                  style={{
                    height: `${safeKeyHeight}px`,
                    backgroundColor: theme.key,
                    color: theme.text,
                  }}
                >
                  {output}
                </button>
              );
            })}
          </div>
        ))}

        {/* Bottom Control Row */}
        <div className="flex w-full gap-1">
          <button
            type="button"
            onClick={() => {
              triggerKeyFeedback(settings.sound_enabled, settings.vibration_enabled);
              setShifted((prev) => !prev);
            }}
            aria-label="تبديل حالة الأحرف"
            aria-pressed={shifted}
            className="flex items-center justify-center rounded-[9px] text-[16px] font-semibold transition-transform active:scale-[0.94]"
            style={{
              flex: 1,
              height: `${safeKeyHeight}px`,
              backgroundColor: shifted ? theme.accent : theme.candidate,
              color: shifted ? theme.background : theme.accent,
            }}
          >
            ⇧
          </button>

          <button
            type="button"
            onClick={() => {
              triggerKeyFeedback(settings.sound_enabled, settings.vibration_enabled);
              setSymbols((prev) => !prev);
              setShifted(false);
              clearComposing();
              setCandidates([]);
            }}
            className="flex items-center justify-center rounded-[9px] text-[13px] font-semibold whitespace-nowrap transition-transform active:scale-[0.94]"
            style={{
              flex: 1.3,
              height: `${safeKeyHeight}px`,
              backgroundColor: theme.key,
              color: theme.text,
            }}
          >
            {symbols ? 'ABC' : '؟123'}
          </button>

          <button
            type="button"
            onClick={handleToggleLanguage}
            aria-label="تبديل اللغة"
            className="flex items-center justify-center rounded-[9px] transition-transform active:scale-[0.94]"
            style={{
              flex: 1,
              height: `${safeKeyHeight}px`,
              backgroundColor: theme.candidate,
              color: theme.accent,
            }}
          >
            <Globe className="h-[18px] w-[18px]" />
          </button>

          <button
            type="button"
            onClick={handleSpace}
            className="flex items-center justify-center rounded-[9px] px-2 text-[13px] font-semibold whitespace-nowrap transition-transform active:scale-[0.97]"
            style={{
              flex: 3.8,
              height: `${safeKeyHeight}px`,
              backgroundColor: theme.key,
              color: theme.text,
            }}
          >
            مسافة
          </button>

          <button
            type="button"
            onClick={handleDelete}
            aria-label="حذف"
            className="flex items-center justify-center rounded-[9px] transition-transform active:scale-[0.94]"
            style={{
              flex: 1.2,
              height: `${safeKeyHeight}px`,
              backgroundColor: theme.candidate,
              color: theme.accent,
            }}
          >
            <Delete className="h-[18px] w-[18px]" />
          </button>

          <button
            type="button"
            onClick={handleEnter}
            aria-label="سطر جديد"
            className="flex items-center justify-center rounded-[9px] transition-transform active:scale-[0.94]"
            style={{
              flex: 1.2,
              height: `${safeKeyHeight}px`,
              backgroundColor: theme.candidate,
              color: theme.accent,
            }}
          >
            <CornerDownLeft className="h-[18px] w-[18px]" />
          </button>
        </div>
      </div>

      <p className="text-[11px] leading-relaxed text-muted">
        القاموس الثنائي الإنجليزي (<span className="font-mono">raw_en_binary.dict</span> +{' '}
        <span className="font-mono">raw-en_en_binary.dict</span>) مدمج محلياً داخل المتصفح، مع
        دعم توسيع اختصارات النصوص عند الضغط على مسافة.
      </p>
    </div>
  );
}
