export type PageId =
  | 'setup'
  | 'home'
  | 'settings'
  | 'themes'
  | 'languages'
  | 'shortcuts'
  | 'updates'
  | 'about';

export type KeyboardThemeId =
  | 'midnight'
  | 'carbon'
  | 'ceramic'
  | 'twilight'
  | 'monochrome'
  | 'pink';

export interface ThemeOption {
  id: KeyboardThemeId;
  legacyIndex: string;
  title: string;
  description: string;
  background: string;
  key: string;
  accent: string;
  text: string;
  candidate: string;
}

export interface KeyboardSettings {
  arabic: boolean;
  suggestions_enabled: boolean;
  vibration_enabled: boolean;
  sound_enabled: boolean;
  number_row_enabled: boolean;
  key_height_dp: number;
  keyboard_theme: KeyboardThemeId;
}

export interface FirstRunPreferences {
  click: string;
  Checkbox1: boolean;
}

export interface KeyboardShortcut {
  key: string;
  value: string;
}

export interface LatinImeCandidate {
  text: string;
  frequency: number;
}

export interface PublishedRelease {
  tagName: string;
  title: string;
  pageUrl: string;
  publishedAt: string;
  summary: string;
  apkAssetName: string | null;
  apkAssetSize: number | null;
  apkAssetUrl: string | null;
}
