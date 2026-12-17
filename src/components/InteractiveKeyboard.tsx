import { useCallback, useEffect, useMemo, useRef, useState } from 'react';
import { Check, Copy, Delete, Globe, RotateCcw, Smile, Trash2 } from 'lucide-react';
import {
  ARABIC_DIACRITICS,
  ARABIC_LETTERS_LOWER,
  ARABIC_LETTERS_SHIFT,
  EMOJI_PALETTE,
  ENGLISH_LETTERS_LOWER,
  ENGLISH_LETTERS_UPPER,
  KeyDef,
  SYMBOLS_ALT_LAYER,
  SYMBOLS_LAYER,
} from '../data/keyboardLayouts';
import { getSuggestions, SuggestionItem } from '../data/dictionaryData';
import { KeyboardLayer, KeyboardPreferences, ThemeSkin, UserShortcut } from '../types/keyboard';
import { playKeyClick } from '../utils/sound';

interface InteractiveKeyboardProps {
  prefs: KeyboardPreferences;
  theme: ThemeSkin;
  shortcuts: UserShortcut[];
  text: string;
  onTextChange: (value: string) => void;
  onToggleLanguage: () => void;
  onCopyOutput: () => void;
  copied: boolean;
}

function getWordContext(text: string, cursorPos: number): { currentWord: string; prevWord: string; wordStart: number } {
  const before = text.slice(0, cursorPos);
  const match = before.match(/([^\s\n]+)$/);
  const currentWord = match ? match[1] : '';
  const wordStart = match ? cursorPos - currentWord.length : cursorPos;

  const beforeWord = before.slice(0, wordStart).trimEnd();
  const prevMatch = beforeWord.match(/([^\s\n]+)$/);
  const prevWord = prevMatch ? prevMatch[1] : '';

  return { currentWord, prevWord, wordStart };
}

function shouldAutoCapitalize(text: string, cursorPos: number): boolean {
  const before = text.slice(0, cursorPos);
  if (before.trim().length === 0) return true;
  return /[.!?؟\n]\s+$/.test(before);
}

export function InteractiveKeyboard({
  prefs,
  theme,
  shortcuts,
  text,
  onTextChange,
  onToggleLanguage,
  onCopyOutput,
  copied,
}: InteractiveKeyboardProps) {
  const textareaRef = useRef<HTMLTextAreaElement | null>(null);
  const [cursorPos, setCursorPos] = useState<number>(text.length);
  const [layer, setLayer] = useState<KeyboardLayer>('letters');
  const [shiftActive, setShiftActive] = useState<boolean>(true);
  const [capsLock, setCapsLock] = useState<boolean>(false);
  const [activeKeyId, setActiveKeyId] = useState<string | null>(null);
  const [popupKey, setPopupKey] = useState<{ id: string; label: string } | null>(null);
  const lastSpaceRef = useRef<number>(0);
  const popupTimerRef = useRef<number | null>(null);

  const isUiAr = prefs.uiLanguage === 'ar';

  useEffect(() => {
    if (prefs.language === 'en' && prefs.autoCaps && layer === 'letters') {
      if (!capsLock) {
        setShiftActive(shouldAutoCapitalize(text, cursorPos));
      }
    } else if (prefs.language === 'ar' && !capsLock) {
      setShiftActive(false);
    }
  }, [prefs.language, prefs.autoCaps, text, cursorPos, capsLock, layer]);

  const syncSelection = useCallback(() => {
    const el = textareaRef.current;
    if (el) {
      setCursorPos(el.selectionStart ?? text.length);
    }
  }, [text.length]);

  const applyEdit = useCallback(
    (newText: string, nextCursor: number) => {
      onTextChange(newText);
      setCursorPos(nextCursor);
      requestAnimationFrame(() => {
        const el = textareaRef.current;
        if (el) {
          el.focus();
          el.setSelectionRange(nextCursor, nextCursor);
        }
      });
    },
    [onTextChange]
  );

  const triggerFeedback = useCallback(
    (keyId: string, popupLabel?: string) => {
      if (prefs.soundEnabled) {
        playKeyClick(prefs.soundVolume);
      }
      setActiveKeyId(keyId);
      window.setTimeout(() => {
        setActiveKeyId((prev) => (prev === keyId ? null : prev));
      }, 110);

      if (prefs.showKeyPopup && popupLabel) {
        setPopupKey({ id: keyId, label: popupLabel });
        if (popupTimerRef.current) {
          window.clearTimeout(popupTimerRef.current);
        }
        popupTimerRef.current = window.setTimeout(() => {
          setPopupKey(null);
        }, 220);
      }
    },
    [prefs.soundEnabled, prefs.soundVolume, prefs.showKeyPopup]
  );

  const insertTextAtCursor = useCallback(
    (str: string) => {
      const el = textareaRef.current;
      const start = el ? el.selectionStart : cursorPos;
      const end = el ? el.selectionEnd : cursorPos;

      // Double-space period conversion
      if (
        str === ' ' &&
        prefs.doubleSpacePeriod &&
        start === end &&
        start >= 2 &&
        text[start - 1] === ' ' &&
        !/[\s.!?؟]/.test(text[start - 2])
      ) {
        const now = Date.now();
        if (now - lastSpaceRef.current < 450) {
          const updated = text.slice(0, start - 1) + '. ' + text.slice(end);
          lastSpaceRef.current = 0;
          applyEdit(updated, start + 1);
          return;
        }
      }
      if (str === ' ') {
        lastSpaceRef.current = Date.now();
      } else {
        lastSpaceRef.current = 0;
      }

      const nextText = text.slice(0, start) + str + text.slice(end);
      const nextCursor = start + str.length;
      applyEdit(nextText, nextCursor);

      if (prefs.language === 'en' && shiftActive && !capsLock && str.trim().length > 0) {
        setShiftActive(false);
      }
    },
    [applyEdit, capsLock, cursorPos, prefs.doubleSpacePeriod, prefs.language, shiftActive, text]
  );

  const handleBackspace = useCallback(() => {
    const el = textareaRef.current;
    const start = el ? el.selectionStart : cursorPos;
    const end = el ? el.selectionEnd : cursorPos;

    if (start !== end) {
      const nextText = text.slice(0, start) + text.slice(end);
      applyEdit(nextText, start);
      return;
    }
    if (start === 0) return;

    // Handle multi-codepoint emoji or surrogate pairs safely
    const before = Array.from(text.slice(0, start));
    before.pop();
    const joinedBefore = before.join('');
    const nextText = joinedBefore + text.slice(end);
    applyEdit(nextText, joinedBefore.length);
  }, [applyEdit, cursorPos, text]);

  const handleKeyPress = (key: KeyDef) => {
    const isChar = !key.type || key.type === 'char';
    triggerFeedback(key.id, isChar ? key.label : undefined);

    if (key.type === 'backspace') {
      handleBackspace();
      return;
    }
    if (key.type === 'shift') {
      if (capsLock) {
        setCapsLock(false);
        setShiftActive(false);
      } else if (shiftActive) {
        setCapsLock(true);
      } else {
        setShiftActive(true);
      }
      return;
    }
    if (key.type === 'layer' && key.targetLayer) {
      setLayer(key.targetLayer);
      return;
    }
    if (key.type === 'emoji_toggle') {
      setLayer((prev) => (prev === 'emoji' ? 'letters' : 'emoji'));
      return;
    }
    if (key.type === 'lang') {
      onToggleLanguage();
      setLayer('letters');
      return;
    }
    if (key.type === 'enter') {
      insertTextAtCursor('\n');
      return;
    }
    if (key.type === 'space') {
      insertTextAtCursor(' ');
      return;
    }
    if (key.output) {
      insertTextAtCursor(key.output);
    }
  };

  const { currentWord, prevWord, wordStart } = useMemo(
    () => getWordContext(text, cursorPos),
    [text, cursorPos]
  );

  const suggestions: SuggestionItem[] = useMemo(() => {
    if (!prefs.showSuggestions) return [];
    return getSuggestions(currentWord, prevWord, prefs.language, shortcuts);
  }, [prefs.showSuggestions, currentWord, prevWord, prefs.language, shortcuts]);

  const handleSuggestionPick = (item: SuggestionItem) => {
    triggerFeedback(`sug_${item.display}`);
    const before = text.slice(0, wordStart);
    const after = text.slice(cursorPos);
    const inserted = item.insertText + (after.startsWith(' ') ? '' : ' ');
    const nextText = before + inserted + after;
    const nextCursor = before.length + inserted.length;
    applyEdit(nextText, nextCursor);
  };

  const rows: KeyDef[][] = useMemo(() => {
    if (layer === 'symbols') return SYMBOLS_LAYER;
    if (layer === 'symbols_alt') return SYMBOLS_ALT_LAYER;
    if (prefs.language === 'ar') {
      return shiftActive || capsLock ? ARABIC_LETTERS_SHIFT : ARABIC_LETTERS_LOWER;
    }
    return shiftActive || capsLock ? ENGLISH_LETTERS_UPPER : ENGLISH_LETTERS_LOWER;
  }, [layer, prefs.language, shiftActive, capsLock]);

  const keyHeightClass =
    prefs.keyboardHeight === 'compact'
      ? 'h-[42px]'
      : prefs.keyboardHeight === 'tall'
      ? 'h-[54px]'
      : 'h-[48px]';

  const resolvedDirection =
    prefs.textDirection === 'auto'
      ? prefs.language === 'ar' || /[\u0600-\u06FF]/.test(text)
        ? 'rtl'
        : 'ltr'
      : prefs.textDirection;

  const wordCount = text.trim() ? text.trim().split(/\s+/).length : 0;
  const charCount = Array.from(text).length;

  const insertSampleText = () => {
    const sample =
      prefs.language === 'ar'
        ? 'السلام عليكم، أهلاً بكم في كيبورد البرنس أنس الجديد 👑✨'
        : 'Hello from Prince Anas Keyboard — fast bilingual Arabic & English typing.';
    applyEdit(sample, sample.length);
  };

  return (
    <div className="space-y-4">
      {/* Live Input Composer */}
      <div className="rounded-2xl border border-slate-200 bg-white p-4 shadow-xs sm:p-5">
        <div className="mb-3 flex flex-wrap items-center justify-between gap-3 border-b border-slate-100 pb-3">
          <div className="flex items-center gap-2 text-xs text-slate-500">
            <span className="font-semibold text-slate-800">
              {isUiAr ? 'محرر التجربة المباشر' : 'Live Typing Composer'}
            </span>
            <span aria-hidden="true">·</span>
            <span className="tabular-nums">
              {charCount} {isUiAr ? 'حرف' : 'chars'}
            </span>
            <span aria-hidden="true">·</span>
            <span className="tabular-nums">
              {wordCount} {isUiAr ? 'كلمة' : 'words'}
            </span>
          </div>

          <div className="flex items-center gap-2">
            <button
              type="button"
              onClick={insertSampleText}
              className="min-h-[36px] rounded-lg border border-slate-200 bg-slate-50 px-3 py-1.5 text-xs font-medium text-slate-700 transition-colors hover:bg-slate-100 whitespace-nowrap"
            >
              <span className="inline-flex items-center gap-1.5">
                <RotateCcw className="h-3.5 w-3.5" />
                {isUiAr ? 'نص تجريبي' : 'Sample'}
              </span>
            </button>
            <button
              type="button"
              onClick={onCopyOutput}
              disabled={!text}
              className="min-h-[36px] rounded-lg border border-slate-200 bg-white px-3 py-1.5 text-xs font-medium text-slate-700 transition-colors hover:bg-slate-50 disabled:opacity-45 whitespace-nowrap"
            >
              <span className="inline-flex items-center gap-1.5">
                {copied ? <Check className="h-3.5 w-3.5 text-emerald-600" /> : <Copy className="h-3.5 w-3.5" />}
                {copied ? (isUiAr ? 'تم النسخ' : 'Copied') : isUiAr ? 'نسخ' : 'Copy'}
              </span>
            </button>
            <button
              type="button"
              onClick={() => applyEdit('', 0)}
              disabled={!text}
              className="min-h-[36px] rounded-lg border border-slate-200 bg-white px-3 py-1.5 text-xs font-medium text-slate-700 transition-colors hover:bg-rose-50 hover:text-rose-700 disabled:opacity-45 whitespace-nowrap"
            >
              <span className="inline-flex items-center gap-1.5">
                <Trash2 className="h-3.5 w-3.5" />
                {isUiAr ? 'مسح' : 'Clear'}
              </span>
            </button>
          </div>
        </div>

        <textarea
          ref={textareaRef}
          value={text}
          dir={resolvedDirection}
          onChange={(e) => {
            onTextChange(e.target.value);
            setCursorPos(e.target.selectionStart ?? e.target.value.length);
          }}
          onClick={syncSelection}
          onKeyUp={syncSelection}
          rows={4}
          placeholder={
            prefs.language === 'ar'
              ? 'اكتب هنا باستخدام كيبورد البرنس أنس أو جرّب الاختصارات مثل: سل ، برنس...'
              : 'Type using the Prince Anas keyboard below, or try shortcuts like ig, yt, tg, gm...'
          }
          className="font-arabic w-full resize-none rounded-xl border border-slate-200 bg-slate-50/70 p-3.5 text-base leading-relaxed text-slate-900 placeholder:text-slate-400 focus:border-indigo-700 focus:bg-white focus:outline-none sm:text-lg"
        />
      </div>

      {/* Interactive Keyboard Deck */}
      <div
        className="overflow-hidden rounded-2xl border shadow-sm select-none"
        style={{
          backgroundColor: theme.boardBg,
          borderColor: theme.boardBorder,
        }}
      >
        {/* CandidateView Prediction & Suggestions Strip */}
        {prefs.showSuggestions && (
          <div
            className="flex items-center gap-1.5 overflow-x-auto border-b px-2.5 py-2"
            style={{
              backgroundColor: theme.suggestionBg,
              borderColor: theme.boardBorder,
            }}
          >
            {suggestions.map((item, idx) => (
              <button
                key={`${item.display}-${idx}`}
                type="button"
                onClick={() => handleSuggestionPick(item)}
                className="font-arabic min-h-[34px] shrink-0 rounded-lg px-3 py-1 text-sm font-medium transition-transform active:scale-95 whitespace-nowrap"
                style={{
                  backgroundColor: item.isShortcut || idx === 0 ? theme.suggestionHighlightBg : 'transparent',
                  color: item.isShortcut || idx === 0 ? theme.suggestionHighlightText : theme.suggestionText,
                }}
              >
                {item.display}
              </button>
            ))}
          </div>
        )}

        {/* Optional Arabic Tashkeel / Diacritics Quick Row */}
        {prefs.language === 'ar' && prefs.showDiacriticsRow && layer === 'letters' && (
          <div
            className="flex items-center justify-between gap-1 border-b px-2 py-1.5"
            style={{
              backgroundColor: theme.suggestionBg,
              borderColor: theme.boardBorder,
            }}
          >
            {ARABIC_DIACRITICS.map((dia) => (
              <button
                key={dia.name}
                type="button"
                title={dia.name}
                onClick={() => {
                  triggerFeedback(`dia_${dia.name}`, dia.label);
                  insertTextAtCursor(dia.output);
                }}
                className="font-arabic flex h-8 flex-1 items-center justify-center rounded-md text-base font-semibold transition-transform active:scale-95"
                style={{
                  backgroundColor: theme.actionBg,
                  color: theme.actionText,
                }}
              >
                {dia.label}
              </button>
            ))}
          </div>
        )}

        {/* Emoji Layer OR Key Rows */}
        {layer === 'emoji' ? (
          <div className="space-y-3 p-3">
            <div className="flex items-center justify-between">
              <span className="text-xs font-medium" style={{ color: theme.suggestionText }}>
                {isUiAr ? 'الرموز التعبيرية' : 'Smileys & Expressions'}
              </span>
              <button
                type="button"
                onClick={() => setLayer('letters')}
                className="min-h-[32px] rounded-lg px-3 text-xs font-semibold"
                style={{ backgroundColor: theme.accentBg, color: theme.accentText }}
              >
                {prefs.language === 'ar' ? 'عودة للأحرف' : 'ABC'}
              </button>
            </div>
            {EMOJI_PALETTE.map((group) => (
              <div key={group.groupEn} className="space-y-1.5">
                <div className="text-[11px] font-medium opacity-75" style={{ color: theme.suggestionText }}>
                  {isUiAr ? group.groupAr : group.groupEn}
                </div>
                <div className="grid grid-cols-6 gap-1.5 sm:grid-cols-12">
                  {group.items.map((emoji) => (
                    <button
                      key={emoji}
                      type="button"
                      onClick={() => {
                        triggerFeedback(`em_${emoji}`);
                        insertTextAtCursor(emoji);
                      }}
                      className="flex h-11 items-center justify-center rounded-lg text-xl transition-transform active:scale-90"
                      style={{ backgroundColor: theme.keyBg }}
                    >
                      {emoji}
                    </button>
                  ))}
                </div>
              </div>
            ))}
          </div>
        ) : (
          <div className="space-y-1.5 p-2 sm:p-3">
            {rows.map((row, rowIndex) => (
              <div key={rowIndex} className="flex items-center justify-center gap-1 sm:gap-1.5">
                {row.map((key) => {
                  const isAction = key.type && key.type !== 'char' && key.type !== 'space';
                  const isEnter = key.type === 'enter';
                  const isShiftOn = key.type === 'shift' && (shiftActive || capsLock);
                  const isPressed = activeKeyId === key.id;
                  const showPopup = popupKey?.id === key.id;

                  let bg = theme.keyBg;
                  let fg = theme.keyText;
                  if (isEnter) {
                    bg = theme.accentBg;
                    fg = theme.accentText;
                  } else if (isShiftOn) {
                    bg = theme.accentBg;
                    fg = theme.accentText;
                  } else if (isAction) {
                    bg = theme.actionBg;
                    fg = theme.actionText;
                  }

                  return (
                    <button
                      key={key.id}
                      type="button"
                      onClick={() => handleKeyPress(key)}
                      style={{
                        flexGrow: key.widthFlex ?? 1,
                        flexBasis: 0,
                        backgroundColor: bg,
                        color: fg,
                        borderColor: theme.keyBorder,
                        boxShadow: theme.keyShadow,
                        transform: isPressed ? 'translateY(1px) scale(0.96)' : 'translateY(0) scale(1)',
                      }}
                      className={`font-arabic relative flex ${keyHeightClass} min-w-0 items-center justify-center rounded-lg border text-sm font-semibold transition-transform duration-100 sm:text-base`}
                      aria-label={key.label}
                    >
                      {showPopup && (
                        <span
                          className="pointer-events-none absolute -top-12 left-1/2 z-20 flex h-10 min-w-[40px] -translate-x-1/2 items-center justify-center rounded-lg px-2 text-lg font-bold shadow-md"
                          style={{
                            backgroundColor: theme.popupBg,
                            color: theme.popupText,
                          }}
                        >
                          {popupKey.label}
                        </span>
                      )}

                      {key.type === 'backspace' ? (
                        <Delete className="h-4 w-4 sm:h-5 sm:w-5" />
                      ) : key.type === 'lang' ? (
                        <span className="inline-flex items-center gap-1 text-xs font-bold">
                          <Globe className="h-3.5 w-3.5" />
                          <span>{key.label === '🌐' ? (prefs.language === 'ar' ? 'EN' : 'AR') : key.label}</span>
                        </span>
                      ) : key.type === 'emoji_toggle' ? (
                        <Smile className="h-4 w-4 sm:h-5 sm:w-5" />
                      ) : (
                        <span className={key.type === 'space' ? 'truncate px-2 text-xs font-medium opacity-90' : ''}>
                          {key.type === 'shift' && capsLock ? '⇪' : key.label}
                        </span>
                      )}
                    </button>
                  );
                })}
              </div>
            ))}
          </div>
        )}
      </div>
    </div>
  );
}
