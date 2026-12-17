import { useEffect, useState } from 'react';
import { AboutView } from './components/AboutView';
import { DictionaryView } from './components/DictionaryView';
import { InteractiveKeyboard } from './components/InteractiveKeyboard';
import { PreferencesPanel } from './components/PreferencesPanel';
import { ThemesView } from './components/ThemesView';
import { TopBar } from './components/TopBar';
import { DEFAULT_USER_SHORTCUTS } from './data/dictionaryData';
import { getThemeById } from './data/themes';
import { AppSection, KeyboardPreferences, UserShortcut } from './types/keyboard';

const PREFS_STORAGE_KEY = 'prince_anas_keyboard_prefs_v1';
const SHORTCUTS_STORAGE_KEY = 'prince_anas_keyboard_shortcuts_v1';

const DEFAULT_PREFS: KeyboardPreferences = {
  language: 'ar',
  uiLanguage: 'ar',
  autoCaps: true,
  doubleSpacePeriod: true,
  showKeyPopup: true,
  soundEnabled: true,
  soundVolume: 0.4,
  showSuggestions: true,
  showDiacriticsRow: true,
  keyboardHeight: 'standard',
  themeId: 'prince-anas-royal',
  textDirection: 'auto',
};

function loadStoredPrefs(): KeyboardPreferences {
  try {
    const raw = localStorage.getItem(PREFS_STORAGE_KEY);
    if (!raw) return DEFAULT_PREFS;
    return { ...DEFAULT_PREFS, ...JSON.parse(raw) };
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
  const [activeSection, setActiveSection] = useState<AppSection>('keyboard');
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

  return (
    <div dir={isAr ? 'rtl' : 'ltr'} className="min-h-screen bg-[#F6F7FB] text-slate-900">
      <TopBar
        activeSection={activeSection}
        onSelectSection={setActiveSection}
        uiLanguage={prefs.uiLanguage}
        onToggleUiLanguage={() =>
          updatePrefs({ uiLanguage: prefs.uiLanguage === 'ar' ? 'en' : 'ar' })
        }
      />

      <main className="mx-auto max-w-6xl px-4 py-6 sm:px-6 sm:py-8">
        {activeSection === 'keyboard' && (
          <div className="space-y-6">
            <div className="flex flex-wrap items-end justify-between gap-4 border-b border-slate-200 pb-4">
              <div>
                <h1 className="font-arabic text-2xl font-bold tracking-tight text-slate-900 sm:text-3xl">
                  {isAr ? 'استوديو كيبورد البرنس أنس' : 'Prince Anas Keyboard Studio'}
                </h1>
                <div className="mt-1 flex flex-wrap items-center gap-2 text-xs text-slate-500">
                  <span>{isAr ? 'ثيم نشط:' : 'Active theme:'} {isAr ? activeTheme.nameAr : activeTheme.nameEn}</span>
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
                />
              </div>
            </div>
          </div>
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
          />
        )}

        {activeSection === 'about' && <AboutView uiLanguage={prefs.uiLanguage} />}
      </main>
    </div>
  );
}

export default App;
