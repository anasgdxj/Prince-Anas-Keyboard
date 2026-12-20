import { legacyIndexToThemeId, THEME_OPTIONS } from '../constants/themes';
import type { FirstRunPreferences, KeyboardSettings, KeyboardThemeId } from '../types';

const SETTINGS_KEY = 'keyboard_settings';
const FIRST_RUN_KEY = 'click';
const LEGACY_THEME_KEY = 'pref_keyboard_layout_20100902';
const LEGACY_SKIN_KEY = 'external_skin';

const DEFAULT_SETTINGS: KeyboardSettings = {
  arabic: true,
  suggestions_enabled: true,
  vibration_enabled: false,
  sound_enabled: false,
  number_row_enabled: false,
  key_height_dp: 47,
  keyboard_theme: 'midnight',
};

function isValidThemeId(value: unknown): value is KeyboardThemeId {
  return THEME_OPTIONS.some((item) => item.id === value);
}

export function loadKeyboardSettings(): KeyboardSettings {
  try {
    const raw = window.localStorage.getItem(SETTINGS_KEY);
    const parsed = raw ? (JSON.parse(raw) as Partial<KeyboardSettings>) : {};
    const legacyTheme = window.localStorage.getItem(LEGACY_THEME_KEY);
    const fallbackTheme = legacyIndexToThemeId(legacyTheme);
    const rawHeight =
      typeof parsed.key_height_dp === 'number' && Number.isFinite(parsed.key_height_dp)
        ? parsed.key_height_dp
        : DEFAULT_SETTINGS.key_height_dp;

    return {
      arabic: typeof parsed.arabic === 'boolean' ? parsed.arabic : DEFAULT_SETTINGS.arabic,
      suggestions_enabled:
        typeof parsed.suggestions_enabled === 'boolean'
          ? parsed.suggestions_enabled
          : DEFAULT_SETTINGS.suggestions_enabled,
      vibration_enabled:
        typeof parsed.vibration_enabled === 'boolean'
          ? parsed.vibration_enabled
          : DEFAULT_SETTINGS.vibration_enabled,
      sound_enabled:
        typeof parsed.sound_enabled === 'boolean'
          ? parsed.sound_enabled
          : DEFAULT_SETTINGS.sound_enabled,
      number_row_enabled:
        typeof parsed.number_row_enabled === 'boolean'
          ? parsed.number_row_enabled
          : DEFAULT_SETTINGS.number_row_enabled,
      key_height_dp: Math.min(60, Math.max(40, Math.round(rawHeight))),
      keyboard_theme: isValidThemeId(parsed.keyboard_theme) ? parsed.keyboard_theme : fallbackTheme,
    };
  } catch {
    return { ...DEFAULT_SETTINGS };
  }
}

export function saveKeyboardSettings(next: KeyboardSettings): void {
  try {
    window.localStorage.setItem(SETTINGS_KEY, JSON.stringify(next));
    const themeOption = THEME_OPTIONS.find((item) => item.id === next.keyboard_theme);
    if (themeOption && themeOption.legacyIndex) {
      window.localStorage.setItem(LEGACY_THEME_KEY, themeOption.legacyIndex);
      window.localStorage.setItem(LEGACY_SKIN_KEY, '');
    } else if (themeOption) {
      window.localStorage.removeItem(LEGACY_THEME_KEY);
    }
  } catch {
    // Ignore storage quota errors in restricted browsing contexts.
  }
}

export function loadFirstRunPreferences(): FirstRunPreferences {
  try {
    const raw = window.localStorage.getItem(FIRST_RUN_KEY);
    if (!raw) return { click: '0', Checkbox1: true };
    const parsed = JSON.parse(raw) as Partial<FirstRunPreferences>;
    return {
      click: typeof parsed.click === 'string' ? parsed.click : '0',
      Checkbox1: typeof parsed.Checkbox1 === 'boolean' ? parsed.Checkbox1 : true,
    };
  } catch {
    return { click: '0', Checkbox1: true };
  }
}

export function saveFirstRunPreferences(prefs: FirstRunPreferences): void {
  try {
    window.localStorage.setItem(FIRST_RUN_KEY, JSON.stringify(prefs));
  } catch {
    // Ignore storage quota errors.
  }
}
