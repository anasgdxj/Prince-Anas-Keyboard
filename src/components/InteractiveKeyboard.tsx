import React, { useCallback, useEffect, useMemo, useRef, useState } from 'react';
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
import {
  GestureActionId,
  KeyboardLayer,
  KeyboardPreferences,
  ThemeSkin,
  UserShortcut,
} from '../types/keyboard';
import { playKeyClick } from '../utils/sound';
import { GESTURE_ACTION_LABELS } from './GesturesView';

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

function getWordContext(
  text: string,
  cursorPos: number
): { currentWord: string; prevWord: string; wordStart: number } {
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
  const [shiftActive, setShiftActive] = useState<boolean>(false);
  const [capsLock, setCapsLock] = useState<boolean>(false);
  const [activeKeyId, setActiveKeyId] = useState<string | null>(null);
  const [popupKey, setPopupKey] = useState<{ id: string; label: string } | null>(null);
  const [altMenu, setAltMenu] = useState<{ keyId: string; options: string[] } | null>(null);
  const [gestureNotice, setGestureNotice] = useState<string | null>(null);

  const lastSpaceRef = useRef<number>(0);
  const popupTimerRef = useRef<number | null>(null);
  const longPressTimerRef = useRef<number | null>(null);
  const longPressTriggeredRef = useRef<boolean>(false);
  const spaceDragRef = useRef<{ startX: number; lastStep: number; moved: boolean } | null>(null);
  const bkspDragRef = useRef<{ startX: number; swiped: boolean } | null>(null);
  const noticeTimerRef = useRef<number | null>(null);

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

  const showNotice = useCallback((msg: string) => {
    setGestureNotice(msg);
    if (noticeTimerRef.current) window.clearTimeout(noticeTimerRef.current);
    noticeTimerRef.current = window.setTimeout(() => setGestureNotice(null), 1600);
  }, []);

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

  const moveCursor = useCallback(
    (delta: number) => {
      const el = textareaRef.current;
      const cur = el ? el.selectionStart : cursorPos;
      const next = Math.max(0, Math.min(text.length, cur + delta));
      setCursorPos(next);
      requestAnimationFrame(() => {
        if (el) {
          el.focus();
          el.setSelectionRange(next, next);
        }
      });
    },
    [cursorPos, text.length]
  );

  const triggerFeedback = useCallback(
    (keyId: string, popupLabel?: string) => {
      if (prefs.soundEnabled) {
        playKeyClick(prefs.soundVolume);
      }
      if (prefs.vibrationEnabled && typeof navigator !== 'undefined' && 'vibrate' in navigator) {
        try {
          navigator.vibrate(10);
        } catch {
          // Ignore unsupported environments
        }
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
    [prefs.soundEnabled, prefs.soundVolume, prefs.showKeyPopup, prefs.vibrationEnabled]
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

    const before = Array.from(text.slice(0, start));
    before.pop();
    const joinedBefore = before.join('');
    const nextText = joinedBefore + text.slice(end);
    applyEdit(nextText, joinedBefore.length);
  }, [applyEdit, cursorPos, text]);

  const handleDeleteWord = useCallback(() => {
    const el = textareaRef.current;
    const start = el ? el.selectionStart : cursorPos;
    if (start === 0) return;
    const before = text.slice(0, start).replace(/\s+$/, '');
    const cut = before.search(/[^\s]+$/);
    const nextStart = cut === -1 ? 0 : cut;
    const nextText = text.slice(0, nextStart) + text.slice(start);
    applyEdit(nextText, nextStart);
    showNotice(isUiAr ? 'تم حذف الكلمة السابقة' : 'Deleted previous word');
  }, [applyEdit, cursorPos, isUiAr, showNotice, text]);

  const runGestureAction = useCallback(
    (action: GestureActionId) => {
      if (action === 'none') return;
      showNotice(
        isUiAr ? GESTURE_ACTION_LABELS[action].ar : GESTURE_ACTION_LABELS[action].en
      );
      switch (action) {
        case 'shift_toggle':
          setShiftActive((s) => !s);
          break;
        case 'switch_language':
          onToggleLanguage();
          setLayer('letters');
          break;
        case 'open_emoji':
          setLayer((prev) => (prev === 'emoji' ? 'letters' : 'emoji'));
          break;
        case 'delete_word':
          handleDeleteWord();
          break;
        case 'clear_line':
          applyEdit('', 0);
          break;
        case 'insert_greeting':
          insertTextAtCursor('السلام عليكم ');
          break;
        case 'cursor_left':
          moveCursor(-1);
          break;
        case 'cursor_right':
          moveCursor(1);
          break;
        case 'hide_keyboard_notice':
          textareaRef.current?.blur();
          break;
      }
    },
    [
      applyEdit,
      handleDeleteWord,
      insertTextAtCursor,
      isUiAr,
      moveCursor,
      onToggleLanguage,
      showNotice,
    ]
  );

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

  const clearLongPress = () => {
    if (longPressTimerRef.current) {
      window.clearTimeout(longPressTimerRef.current);
      longPressTimerRef.current = null;
    }
  };

  const handleKeyPointerDown = (key: KeyDef, e: React.PointerEvent<HTMLButtonElement>) => {
    if (key.type === 'space' && prefs.gestures.spacebarSwipeCursor) {
      spaceDragRef.current = { startX: e.clientX, lastStep: 0, moved: false };
      e.currentTarget.setPointerCapture(e.pointerId);
      return;
    }
    if (key.type === 'backspace' && prefs.gestures.backspaceSwipeDeleteWord) {
      bkspDragRef.current = { startX: e.clientX, swiped: false };
      e.currentTarget.setPointerCapture(e.pointerId);
      return;
    }

    longPressTriggeredRef.current = false;
    if (key.alternates && key.alternates.length > 0) {
      clearLongPress();
      longPressTimerRef.current = window.setTimeout(() => {
        longPressTriggeredRef.current = true;
        setAltMenu({ keyId: key.id, options: key.alternates! });
      }, prefs.longPressDelayMs);
    }
  };

  const handleKeyPointerMove = (key: KeyDef, e: React.PointerEvent<HTMLButtonElement>) => {
    if (key.type === 'space' && spaceDragRef.current) {
      const dx = e.clientX - spaceDragRef.current.startX;
      const stepSize = 18;
      const currentStep = Math.trunc(dx / stepSize);
      if (Math.abs(dx) > 10) {
        spaceDragRef.current.moved = true;
      }
      if (currentStep !== spaceDragRef.current.lastStep) {
        const diff = currentStep - spaceDragRef.current.lastStep;
        spaceDragRef.current.lastStep = currentStep;
        moveCursor(diff);
        showNotice(isUiAr ? 'تحريك المؤشر' : 'Cursor moved');
      }
      return;
    }
    if (key.type === 'backspace' && bkspDragRef.current && !bkspDragRef.current.swiped) {
      const dx = e.clientX - bkspDragRef.current.startX;
      if (Math.abs(dx) > 28) {
        bkspDragRef.current.swiped = true;
        handleDeleteWord();
      }
    }
  };

  const handleKeyPointerUp = (key: KeyDef) => {
    clearLongPress();
    if (key.type === 'space' && spaceDragRef.current) {
      const wasMoved = spaceDragRef.current.moved;
      spaceDragRef.current = null;
      if (wasMoved) return;
      handleKeyPress(key);
      return;
    }
    if (key.type === 'backspace' && bkspDragRef.current) {
      const wasSwiped = bkspDragRef.current.swiped;
      bkspDragRef.current = null;
      if (wasSwiped) return;
      handleKeyPress(key);
      return;
    }
    if (longPressTriggeredRef.current) {
      longPressTriggeredRef.current = false;
      return;
    }
    setAltMenu(null);
    handleKeyPress(key);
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
        ? 'السلام عليكم، أهلاً بكم في كيبورد البرنس أنس — Prince Anas Keyboard.'
        : 'Hello from Prince Anas Keyboard — fast bilingual Arabic & English typing.';
    applyEdit(sample, sample.length);
  };

  return (
    <div className="space-y-4">
      {/* Live Input Composer */}
      <div className="rounded-2xl border border-slate-200 bg-white p-4 sm:p-5">
        <div className="mb-3 flex flex-wrap items-center justify-between gap-3 border-b border-slate-100 pb-3">
          <div className="flex flex-wrap items-center gap-2 text-xs text-slate-500">
            <span className="font-bold text-[#141A3F]">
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
              className="min-h-[36px] whitespace-nowrap rounded-lg border border-slate-200 bg-slate-50 px-3 py-1.5 text-xs font-semibold text-slate-700 transition-colors hover:border-[#D9B566] hover:bg-white"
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
              className="min-h-[36px] whitespace-nowrap rounded-lg border border-slate-200 bg-white px-3 py-1.5 text-xs font-semibold text-slate-700 transition-colors hover:bg-slate-50 disabled:opacity-45"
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
              className="min-h-[36px] whitespace-nowrap rounded-lg border border-slate-200 bg-white px-3 py-1.5 text-xs font-semibold text-slate-700 transition-colors hover:bg-rose-50 hover:text-rose-700 disabled:opacity-45"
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
              ? 'اكتب هنا باستخدام كيبورد البرنس أنس — اضغط مطوّلاً على الحروف أو اسحب على المسافة...'
              : 'Type with Prince Anas Keyboard — long-press keys for alternates or swipe spacebar...'
          }
          className="font-arabic w-full resize-none rounded-xl border border-slate-200 bg-slate-50/70 p-3.5 text-base leading-relaxed text-slate-900 placeholder:text-slate-400 focus:border-[#141A3F] focus:bg-white focus:outline-none sm:text-lg"
        />

        {/* Quick gesture / long-press helper hint */}
        <div className="mt-2.5 flex flex-wrap items-center justify-between gap-2 text-[11px] text-slate-500">
          <span>
            {isUiAr
              ? 'تلميح: اضغط مطوّلاً على (ا، ه، ي، د، و، ق) للبدائل — واسحب على المسافة لتحريك المؤشر.'
              : 'Tip: Long-press keys for accents/digits — drag spacebar to move cursor.'}
          </span>
          <div className="flex items-center gap-2">
            {gestureNotice && (
              <span className="font-semibold text-[#141A3F]">{gestureNotice}</span>
            )}
            <button
              type="button"
              onClick={() => runGestureAction(prefs.gestures.swipeUp)}
              className="font-semibold text-[#B58E3C] hover:underline"
            >
              {isUiAr ? 'تنفيذ إيماءة السحب للأعلى' : 'Run Swipe-Up Gesture'}
            </button>
          </div>
        </div>
      </div>

      {/* Dismiss backdrop for open long-press popup */}
      {altMenu && (
        <div
          className="fixed inset-0 z-30"
          onClick={() => setAltMenu(null)}
          aria-hidden="true"
        />
      )}

      {/* Interactive Keyboard Deck */}
      <div
        className="relative overflow-visible rounded-2xl border shadow-sm select-none"
        style={{
          backgroundColor: theme.boardBg,
          borderColor: theme.boardBorder,
        }}
      >
        {/* CandidateView Prediction & Suggestions Strip */}
        {prefs.showSuggestions && (
          <div
            className="flex items-center gap-1.5 overflow-x-auto rounded-t-2xl border-b px-2.5 py-2"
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
                className="font-arabic min-h-[34px] shrink-0 whitespace-nowrap rounded-lg px-3 py-1 text-sm font-medium transition-transform active:scale-95"
                style={{
                  backgroundColor:
                    item.isShortcut || idx === 0 ? theme.suggestionHighlightBg : 'transparent',
                  color:
                    item.isShortcut || idx === 0
                      ? theme.suggestionHighlightText
                      : theme.suggestionText,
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
                className="min-h-[34px] rounded-lg px-3 text-xs font-semibold"
                style={{ backgroundColor: theme.accentBg, color: theme.accentText }}
              >
                {prefs.language === 'ar' ? 'عودة للأحرف' : 'ABC'}
              </button>
            </div>
            {EMOJI_PALETTE.map((group) => (
              <div key={group.groupEn} className="space-y-1.5">
                <div
                  className="text-[11px] font-medium opacity-75"
                  style={{ color: theme.suggestionText }}
                >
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
                  const showPopup = popupKey?.id === key.id && !altMenu;
                  const isAltOpen = altMenu?.keyId === key.id;

                  let bg = theme.keyBg;
                  let fg = theme.keyText;
                  if (isEnter || isShiftOn) {
                    bg = theme.accentBg;
                    fg = theme.accentText;
                  } else if (isAction) {
                    bg = theme.actionBg;
                    fg = theme.actionText;
                  }

                  return (
                    <div
                      key={key.id}
                      style={{ flexGrow: key.widthFlex ?? 1, flexBasis: 0 }}
                      className="relative min-w-0"
                    >
                      {/* Long-Press Alternate Picker */}
                      {isAltOpen && altMenu && (
                        <div
                          className="animate-pa-modal absolute -top-14 left-1/2 z-40 flex -translate-x-1/2 items-center gap-1 rounded-xl border p-1 shadow-xl"
                          style={{
                            backgroundColor: theme.popupBg,
                            borderColor: theme.boardBorder,
                          }}
                        >
                          {altMenu.options.map((alt) => (
                            <button
                              key={alt}
                              type="button"
                              onClick={(e) => {
                                e.stopPropagation();
                                triggerFeedback(`alt_${alt}`);
                                insertTextAtCursor(alt);
                                setAltMenu(null);
                              }}
                              className="font-arabic flex h-10 min-w-[36px] items-center justify-center rounded-lg px-2 text-base font-bold transition-transform hover:scale-105"
                              style={{ color: theme.popupText }}
                            >
                              {alt}
                            </button>
                          ))}
                        </div>
                      )}

                      <button
                        type="button"
                        onPointerDown={(e) => handleKeyPointerDown(key, e)}
                        onPointerMove={(e) => handleKeyPointerMove(key, e)}
                        onPointerUp={() => handleKeyPointerUp(key)}
                        onPointerCancel={() => {
                          clearLongPress();
                          spaceDragRef.current = null;
                          bkspDragRef.current = null;
                        }}
                        style={{
                          backgroundColor: bg,
                          color: fg,
                          borderColor: theme.keyBorder,
                          boxShadow: theme.keyShadow,
                          transform: isPressed
                            ? 'translateY(1px) scale(0.96)'
                            : 'translateY(0) scale(1)',
                        }}
                        className={`font-arabic relative flex w-full ${keyHeightClass} min-w-0 touch-none items-center justify-center rounded-lg border text-sm font-semibold transition-transform duration-100 sm:text-base`}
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

                        {key.hint && (
                          <span
                            className="pointer-events-none absolute top-0.5 right-1 text-[9px] font-medium opacity-55"
                            aria-hidden="true"
                          >
                            {key.hint}
                          </span>
                        )}

                        {key.type === 'backspace' ? (
                          <Delete className="h-4 w-4 sm:h-5 sm:w-5" />
                        ) : key.type === 'lang' ? (
                          <span className="inline-flex items-center gap-1 text-xs font-bold">
                            <Globe className="h-3.5 w-3.5" />
                            <span>
                              {key.label === '🌐'
                                ? prefs.language === 'ar'
                                  ? 'EN'
                                  : 'AR'
                                : key.label}
                            </span>
                          </span>
                        ) : key.type === 'emoji_toggle' ? (
                          <Smile className="h-4 w-4 sm:h-5 sm:w-5" />
                        ) : (
                          <span
                            className={
                              key.type === 'space'
                                ? 'truncate px-2 text-xs font-semibold tracking-wide opacity-90'
                                : ''
                            }
                          >
                            {key.type === 'shift' && capsLock ? '⇪' : key.label}
                          </span>
                        )}
                      </button>
                    </div>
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
