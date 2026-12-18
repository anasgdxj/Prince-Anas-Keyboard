import { useEffect, useState } from 'react';
import { AboutView } from './components/AboutView';
import { DictionaryView } from './components/DictionaryView';
import { GesturesView } from './components/GesturesView';
import { HomeView } from './components/HomeView';
import { InteractiveKeyboard } from './components/InteractiveKeyboard';
import { PreferencesPanel } from './components/PreferencesPanel';
import { SettingsView } from './components/SettingsView';
import { ThemesView } from './components/ThemesView';
import { TopBar } from './components/TopBar';
import { DEFAULT_USER_SHORTCUTS } from './data/dictionaryData';
import { getThemeById, THEME_SKINS } from './data/themes';
import {
  AppSection,
  GestureActionId,
  GestureConfig,
  KeyboardPreferences,
  UserShortcut,
} from './types/keyboard';

const PREFS_STORAGE_KEY = 'prince_anas_keyboard_prefs_v2';
const SHORTCUTS_STORAGE_KEY = 'prince_anas_keyboard_shortcuts_v1';

const DEFAULT_GESTURES: GestureConfig = {
  swipeUp: 'shift_toggle',
  swipeDown: 'open_emoji',
  swipeLeft: 'delete_word',
  swipeRight: 'switch_language',
  spacebarSwipeCursor: true,
  backspaceSwipeDeleteWord: true,
  sensitivity: 'medium',
};

const DEFAULT_PREFS: KeyboardPreferences = {
  language: 'ar',
  uiLanguage: 'ar',
  autoCaps: true,
  doubleSpacePeriod: true,
  showKeyPopup: true,
  soundEnabled: true,
  soundVolume: 0.4,
  vibrationEnabled: true,
  showSuggestions: true,
  showDiacriticsRow: true,
  keyboardHeight: 'standard',
  longPressDelayMs: 420,
  themeId: 'prince-anas-royal',
  textDirection: 'auto',
  imeEnabledDemo: false,
  imeSelectedDemo: false,
  gestures: DEFAULT_GESTURES,
};

function loadStoredPrefs(): KeyboardPreferences {
  try {
    const raw =
      localStorage.getItem(PREFS_STORAGE_KEY) ||
      localStorage.getItem('prince_anas_keyboard_prefs_v1');
    if (!raw) return DEFAULT_PREFS;
    const parsed = JSON.parse(raw) as Partial<KeyboardPreferences>;
    return {
      ...DEFAULT_PREFS,
      ...parsed,
      gestures: {
        ...DEFAULT_GESTURES,
        ...(parsed.gestures ?? {}),
      },
    };
  } catch {
    return DEFAULT_PREFS;
  }
}

function loadStoredShortcuts(): UserShortcut[] {
  try {
    const raw = localStorage.getItem(SHORTCUTS_STORAGE_KEY);
    if (!raw) return DEFAULT_USER_SHORTCUTS;
    const parsed = JSON.parse(raw);
    return Array.isArray(parsed) && parsed.length > 0 ? parsed : DEFAULT_USER_SHORTCUTS;
  } catch {
    return DEFAULT_USER_SHORTCUTS;
  }
}

export function App() {
  const [activeSection, setActiveSection] = useState<AppSection>('home');
  const [prefs, setPrefs] = useState<KeyboardPreferences>(loadStoredPrefs);
  const [shortcuts, setShortcuts] = useState<UserShortcut[]>(loadStoredShortcuts);
  const [composerText, setComposerText] = useState<string>('السلام عليكم ');
  const [copied, setCopied] = useState(false);

  useEffect(() => {
    try {
      localStorage.setItem(PREFS_STORAGE_KEY, JSON.stringify(prefs));
    } catch {
      // Ignore storage quota errors
    }
  }, [prefs]);

  useEffect(() => {
    try {
      localStorage.setItem(SHORTCUTS_STORAGE_KEY, JSON.stringify(shortcuts));
    } catch {
      // Ignore storage quota errors
    }
  }, [shortcuts]);

  const activeTheme = getThemeById(prefs.themeId);
  const isAr = prefs.uiLanguage === 'ar';

  const updatePrefs = (patch: Partial<KeyboardPreferences>) => {
    setPrefs((prev) => ({ ...prev, ...patch }));
  };

  const updateGestures = (patch: Partial<GestureConfig>) => {
    setPrefs((prev) => ({
      ...prev,
      gestures: { ...prev.gestures, ...patch },
    }));
  };

  const handleCopyOutput = async () => {
    if (!composerText) return;
    try {
      await navigator.clipboard.writeText(composerText);
      setCopied(true);
      window.setTimeout(() => setCopied(false), 1800);
    } catch {
      setCopied(false);
    }
  };

  const handleAddShortcut = (entry: Omit<UserShortcut, 'id' | 'createdAt'>) => {
    const newItem: UserShortcut = {
      ...entry,
      id: `sc-${Date.now()}`,
      createdAt: new Date().toISOString().slice(0, 10),
    };
    setShortcuts((prev) => [newItem, ...prev]);
  };

  const handleDeleteShortcut = (id: string) => {
    setShortcuts((prev) => prev.filter((item) => item.id !== id));
  };

  const handleGestureTestAction = (action: GestureActionId) => {
    if (action === 'switch_language') {
      updatePrefs({ language: prefs.language === 'ar' ? 'en' : 'ar' });
    } else if (action === 'insert_greeting') {
      setComposerText((prev) => `${prev}${prev && !prev.endsWith(' ') ? ' ' : ''}السلام عليكم `);
    } else if (action === 'clear_line') {
      setComposerText('');
    }
  };

  return (
    <div dir={isAr ? 'rtl' : 'ltr'} className="min-h-screen bg-[#F5F6FA] pb-20 text-slate-900 md:pb-10">
      <TopBar
        activeSection={activeSection}
        onSelectSection={setActiveSection}
        uiLanguage={prefs.uiLanguage}
        onToggleUiLanguage={() =>
          updatePrefs({ uiLanguage: prefs.uiLanguage === 'ar' ? 'en' : 'ar' })
        }
      />

      <main className="mx-auto max-w-6xl px-4 py-6 sm:px-6 sm:py-8">
        {activeSection === 'home' && (
          <HomeView
            prefs={prefs}
            activeTheme={activeTheme}
            shortcutCount={shortcuts.length}
            themeCount={THEME_SKINS.length}
            onSelectSection={setActiveSection}
            onUpdatePrefs={updatePrefs}
          />
        )}

        {activeSection === 'keyboard' && (
          <div className="animate-pa-fade space-y-6">
            <div className="flex flex-wrap items-end justify-between gap-4 border-b border-slate-200 pb-4">
              <div>
                <h1 className="font-arabic text-2xl font-bold tracking-tight text-[#141A3F] sm:text-3xl">
                  {isAr ? 'اختيار وتجربة كيبورد البرنس أنس' : 'Prince Anas Keyboard Tester'}
                </h1>
                <div className="mt-1 flex flex-wrap items-center gap-2 text-xs text-slate-500">
                  <span>
                    {isAr ? 'ثيم نشط:' : 'Active theme:'}{' '}
                    {isAr ? activeTheme.nameAr : activeTheme.nameEn}
                  </span>
                  <span aria-hidden="true">·</span>
                  <span>{prefs.language === 'ar' ? 'العربية (AR)' : 'English (EN)'}</span>
                  <span aria-hidden="true">·</span>
                  <span className="tabular-nums">
                    {shortcuts.length} {isAr ? 'اختصار محفوظ' : 'saved shortcuts'}
                  </span>
                </div>
              </div>
            </div>

            <div className="grid grid-cols-1 items-start gap-6 lg:grid-cols-12">
              <div className="lg:col-span-8">
                <InteractiveKeyboard
                  prefs={prefs}
                  theme={activeTheme}
                  shortcuts={shortcuts}
                  text={composerText}
                  onTextChange={setComposerText}
                  onToggleLanguage={() =>
                    updatePrefs({ language: prefs.language === 'ar' ? 'en' : 'ar' })
                  }
                  onCopyOutput={handleCopyOutput}
                  copied={copied}
                />
              </div>

              <div className="lg:col-span-4">
                <PreferencesPanel
                  prefs={prefs}
                  onUpdatePrefs={updatePrefs}
                  onResetPrefs={() => setPrefs(DEFAULT_PREFS)}
                  onOpenFullSettings={() => setActiveSection('settings')}
                />
              </div>
            </div>
          </div>
        )}

        {activeSection === 'settings' && (
          <SettingsView
            prefs={prefs}
            activeTheme={activeTheme}
            onUpdatePrefs={updatePrefs}
            onResetPrefs={() => setPrefs(DEFAULT_PREFS)}
            onSelectSection={setActiveSection}
          />
        )}

        {activeSection === 'gestures' && (
          <GesturesView
            gestures={prefs.gestures}
            uiLanguage={prefs.uiLanguage}
            onUpdateGestures={updateGestures}
            onResetGestures={() => updateGestures(DEFAULT_GESTURES)}
            onTestAction={handleGestureTestAction}
          />
        )}

        {activeSection === 'themes' && (
          <ThemesView
            activeThemeId={prefs.themeId}
            uiLanguage={prefs.uiLanguage}
            onSelectTheme={(themeId) => updatePrefs({ themeId })}
            onOpenKeyboard={() => setActiveSection('keyboard')}
          />
        )}

        {activeSection === 'dictionary' && (
          <DictionaryView
            shortcuts={shortcuts}
            uiLanguage={prefs.uiLanguage}
            onAddShortcut={handleAddShortcut}
            onDeleteShortcut={handleDeleteShortcut}
            onResetShortcuts={() => setShortcuts(DEFAULT_USER_SHORTCUTS)}
            onInsertShortcut={(expansion) => {
              setComposerText((prev) => `${prev}${prev && !prev.endsWith(' ') ? ' ' : ''}${expansion} `);
              setActiveSection('keyboard');
            }}
          />
        )}

        {activeSection === 'about' && <AboutView uiLanguage={prefs.uiLanguage} />}
      </main>
    </div>
  );
}

export default App;
