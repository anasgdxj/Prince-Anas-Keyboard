export type LanguageMode = 'ar' | 'en';

export type KeyboardLayer = 'letters' | 'symbols' | 'symbols_alt' | 'emoji';

export type AppSection =
  | 'home'
  | 'keyboard'
  | 'settings'
  | 'gestures'
  | 'themes'
  | 'dictionary'
  | 'about';

export type KeyboardHeightMode = 'compact' | 'standard' | 'tall';

export type GestureActionId =
  | 'none'
  | 'shift_toggle'
  | 'switch_language'
  | 'open_emoji'
  | 'delete_word'
  | 'clear_line'
  | 'insert_greeting'
  | 'hide_keyboard_notice'
  | 'cursor_left'
  | 'cursor_right';

export interface GestureConfig {
  swipeUp: GestureActionId;
  swipeDown: GestureActionId;
  swipeLeft: GestureActionId;
  swipeRight: GestureActionId;
  spacebarSwipeCursor: boolean;
  backspaceSwipeDeleteWord: boolean;
  sensitivity: 'low' | 'medium' | 'high';
}

export interface ThemeSkin {
  id: string;
  nameEn: string;
  nameAr: string;
  subtitleAr: string;
  subtitleEn: string;
  boardBg: string;
  boardBorder: string;
  keyBg: string;
  keyText: string;
  keyBorder: string;
  keyShadow: string;
  actionBg: string;
  actionText: string;
  accentBg: string;
  accentText: string;
  suggestionBg: string;
  suggestionText: string;
  suggestionHighlightBg: string;
  suggestionHighlightText: string;
  popupBg: string;
  popupText: string;
  swatchPrimary: string;
  swatchSecondary: string;
  swatchAccent: string;
}

export interface UserShortcut {
  id: string;
  trigger: string;
  expansion: string;
  lang: LanguageMode | 'both';
  category: 'phrase' | 'domain' | 'brand';
  createdAt: string;
}

export interface KeyboardPreferences {
  language: LanguageMode;
  uiLanguage: LanguageMode;
  autoCaps: boolean;
  doubleSpacePeriod: boolean;
  showKeyPopup: boolean;
  soundEnabled: boolean;
  soundVolume: number;
  vibrationEnabled: boolean;
  showSuggestions: boolean;
  showDiacriticsRow: boolean;
  keyboardHeight: KeyboardHeightMode;
  longPressDelayMs: number;
  themeId: string;
  textDirection: 'auto' | 'rtl' | 'ltr';
  imeEnabledDemo: boolean;
  imeSelectedDemo: boolean;
  gestures: GestureConfig;
}
