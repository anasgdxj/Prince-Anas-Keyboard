import { useCallback, useEffect, useRef, useState } from 'react';
import { KeyboardWorkbench } from './components/KeyboardSurface';
import { AboutScreen } from './components/screens/AboutScreen';
import { HomeScreen } from './components/screens/HomeScreen';
import { LanguagesScreen } from './components/screens/LanguagesScreen';
import { SettingsScreen } from './components/screens/SettingsScreen';
import { SetupScreen } from './components/screens/SetupScreen';
import { ShortcutsScreen } from './components/screens/ShortcutsScreen';
import { ThemesScreen } from './components/screens/ThemesScreen';
import { UpdateCenterScreen } from './components/screens/UpdateCenterScreen';
import { ToastBanner } from './components/ToastBanner';
import {
  loadFirstRunPreferences,
  loadKeyboardSettings,
  saveKeyboardSettings,
} from './data/settingsStore';
import { dictionaryEngine } from './engine/binaryDictionary';
import { APP_VERSION, OFFICIAL_LINKS } from './constants/themes';
import type { KeyboardSettings, PageId } from './types';

const TOP_NAV: Array<{ id: PageId; label: string }> = [
  { id: 'home', label: 'الرئيسية' },
  { id: 'settings', label: 'الإعدادات' },
  { id: 'themes', label: 'المظاهر' },
  { id: 'shortcuts', label: 'الاختصارات' },
  { id: 'updates', label: 'التحديثات' },
];

export default function App() {
  const [page, setPage] = useState<PageId>(() =>
    loadFirstRunPreferences().click === '1' ? 'home' : 'setup',
  );
  const [settings, setSettings] = useState<KeyboardSettings>(() => loadKeyboardSettings());
  const [sampleText, setSampleText] = useState('');
  const [dictReady, setDictReady] = useState(false);
  const [toast, setToast] = useState<{ message: string; tone: 'neutral' | 'error' } | null>(null);
  const keyboardInputRef = useRef<HTMLTextAreaElement | null>(null);
  const workbenchContainerRef = useRef<HTMLDivElement | null>(null);

  useEffect(() => {
    let active = true;
    void dictionaryEngine.ensureLoaded().then((loaded) => {
      if (active) setDictReady(loaded);
    });
    return () => {
      active = false;
    };
  }, []);

  const notify = useCallback((message: string, tone: 'neutral' | 'error' = 'neutral') => {
    setToast({ message, tone });
  }, []);

  const updateSettings = useCallback((patch: Partial<KeyboardSettings>) => {
    setSettings((prev) => {
      const next = { ...prev, ...patch };
      saveKeyboardSettings(next);
      return next;
    });
  }, []);

  const handleFocusKeyboard = useCallback(() => {
    workbenchContainerRef.current?.scrollIntoView({ behavior: 'smooth', block: 'center' });
    window.setTimeout(() => {
      keyboardInputRef.current?.focus();
    }, 180);
  }, []);

  const renderScreen = () => {
    switch (page) {
      case 'setup':
        return (
          <SetupScreen
            onContinue={() => setPage('home')}
            onFocusKeyboard={handleFocusKeyboard}
            onNotify={(msg) => notify(msg)}
          />
        );
      case 'settings':
        return (
          <SettingsScreen
            settings={settings}
            onUpdate={updateSettings}
            onBack={() => setPage('home')}
          />
        );
      case 'themes':
        return (
          <ThemesScreen
            selectedThemeId={settings.keyboard_theme}
            onSelect={(themeId) => {
              updateSettings({ keyboard_theme: themeId });
              notify('تم تطبيق المظهر.');
            }}
            onBack={() => setPage('home')}
          />
        );
      case 'languages':
        return (
          <LanguagesScreen
            arabicDefault={settings.arabic}
            onSelect={(arabic) => {
              updateSettings({ arabic });
              notify(arabic ? 'تم تعيين العربية لغة بداية.' : 'تم تعيين English لغة بداية.');
            }}
            onBack={() => setPage('home')}
          />
        );
      case 'shortcuts':
        return <ShortcutsScreen onBack={() => setPage('home')} onNotify={notify} />;
      case 'updates':
        return <UpdateCenterScreen onBack={() => setPage('home')} />;
      case 'about':
        return <AboutScreen onBack={() => setPage('home')} />;
      case 'home':
      default:
        return (
          <HomeScreen
            onNavigate={setPage}
            onFocusKeyboard={handleFocusKeyboard}
            onOpenSetup={() => setPage('setup')}
          />
        );
    }
  };

  return (
    <div className="flex min-h-screen flex-col bg-night text-ivory">
      {/* Three-zone Top Bar */}
      <header className="sticky top-0 z-30 border-b border-edge bg-night/95 backdrop-blur-md">
        <div className="mx-auto flex h-16 max-w-7xl items-center justify-between gap-8 px-4 sm:px-6 lg:px-8">
          <button
            type="button"
            onClick={() => setPage('home')}
            className="text-base font-bold tracking-tight text-ivory whitespace-nowrap shrink-0 transition-colors hover:text-gold sm:text-lg"
          >
            كيبورد البرنس أنس
          </button>

          <nav
            aria-label="التنقل الرئيسي"
            className="hidden items-center gap-6 text-sm font-medium text-muted md:flex"
          >
            {TOP_NAV.map((item) => {
              const active = page === item.id;
              return (
                <button
                  key={item.id}
                  type="button"
                  onClick={() => setPage(item.id)}
                  className={`whitespace-nowrap shrink-0 border-b-2 py-1 transition-colors ${
                    active
                      ? 'border-gold text-ivory'
                      : 'border-transparent hover:border-edge hover:text-ivory'
                  }`}
                >
                  {item.label}
                </button>
              );
            })}
          </nav>

          <button
            type="button"
            onClick={handleFocusKeyboard}
            className="min-h-[40px] shrink-0 whitespace-nowrap rounded-xl bg-gold px-4 text-xs font-bold text-night transition-colors hover:bg-gold-hover sm:text-sm"
          >
            تجربة الكيبورد
          </button>
        </div>
      </header>

      {/* Main Responsive Studio Layout */}
      <main className="mx-auto w-full max-w-7xl flex-1 px-4 py-6 sm:px-6 lg:px-8 lg:py-8">
        <div className="grid grid-cols-1 items-start gap-8 lg:grid-cols-12">
          <section className="lg:col-span-6">{renderScreen()}</section>

          <aside
            ref={workbenchContainerRef}
            aria-label="معاينة لوحة المفاتيح التفاعلية"
            className="lg:sticky lg:top-24 lg:col-span-6"
          >
            <KeyboardWorkbench
              settings={settings}
              text={sampleText}
              onTextChange={setSampleText}
              onLanguageChange={(arabic) => updateSettings({ arabic })}
              onNotify={(msg) => notify(msg)}
              dictReady={dictReady}
              inputRef={keyboardInputRef}
            />
          </aside>
        </div>
      </main>

      {/* Clean Minimal Footer */}
      <footer className="border-t border-edge/80 bg-night">
        <div className="mx-auto flex max-w-7xl flex-col items-center justify-between gap-3 px-4 py-5 text-xs text-muted sm:flex-row sm:px-6 lg:px-8">
          <p>
            Prince Anas Keyboard
            <span aria-hidden="true" className="mx-2">·</span>
            <span className="font-mono tabular-nums">v{APP_VERSION}</span>
          </p>
          <div className="flex items-center gap-5">
            <button
              type="button"
              onClick={() => setPage('about')}
              className="whitespace-nowrap transition-colors hover:text-ivory"
            >
              حول التطبيق
            </button>
            <a
              href={OFFICIAL_LINKS.telegram}
              target="_blank"
              rel="noopener noreferrer"
              className="whitespace-nowrap transition-colors hover:text-gold"
            >
              Telegram
            </a>
            <a
              href={OFFICIAL_LINKS.githubRepo}
              target="_blank"
              rel="noopener noreferrer"
              className="whitespace-nowrap transition-colors hover:text-gold"
            >
              GitHub
            </a>
          </div>
        </div>
      </footer>

      <ToastBanner
        message={toast?.message ?? null}
        tone={toast?.tone}
        onDismiss={() => setToast(null)}
      />
    </div>
  );
}
