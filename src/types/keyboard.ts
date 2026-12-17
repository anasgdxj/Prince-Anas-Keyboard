export type LanguageMode = 'ar' | 'en';

export type KeyboardLayer = 'letters' | 'symbols' | 'symbols_alt' | 'emoji';

export type AppSection = 'keyboard' | 'themes' | 'dictionary' | 'about';

export type KeyboardHeightMode = 'compact' | 'standard' | 'tall';

export interface ThemeSkin {
  id: string;
  nameEn: string;
  nameAr: string;
  subtitle: string;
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
  showSuggestions: boolean;
  showDiacriticsRow: boolean;
  keyboardHeight: KeyboardHeightMode;
  themeId: string;
  textDirection: 'auto' | 'rtl' | 'ltr';
}
