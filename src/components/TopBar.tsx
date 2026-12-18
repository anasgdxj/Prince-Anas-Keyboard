import { AppSection, LanguageMode } from '../types/keyboard';
import {
  BookOpen,
  Hand,
  Home,
  Info,
  Keyboard,
  Palette,
  SlidersHorizontal,
} from 'lucide-react';
import { PrinceAnasIcon } from './PrinceAnasIcon';

interface TopBarProps {
  activeSection: AppSection;
  onSelectSection: (section: AppSection) => void;
  uiLanguage: LanguageMode;
  onToggleUiLanguage: () => void;
}

const NAV_ITEMS: {
  id: AppSection;
  labelEn: string;
  labelAr: string;
  mobileOrder?: boolean;
  icon: typeof Home;
}[] = [
  { id: 'home', labelEn: 'Home', labelAr: 'الرئيسية', mobileOrder: true, icon: Home },
  { id: 'keyboard', labelEn: 'Keyboard', labelAr: 'الكيبورد', mobileOrder: true, icon: Keyboard },
  { id: 'gestures', labelEn: 'Gestures', labelAr: 'الإيماءات', mobileOrder: true, icon: Hand },
  { id: 'themes', labelEn: 'Themes', labelAr: 'الثيمات', mobileOrder: true, icon: Palette },
  { id: 'settings', labelEn: 'Settings', labelAr: 'الإعدادات', mobileOrder: true, icon: SlidersHorizontal },
  { id: 'dictionary', labelEn: 'Dictionary', labelAr: 'القاموس', icon: BookOpen },
  { id: 'about', labelEn: 'About', labelAr: 'حول', icon: Info },
];

export function TopBar({
  activeSection,
  onSelectSection,
  uiLanguage,
  onToggleUiLanguage,
}: TopBarProps) {
  const isAr = uiLanguage === 'ar';

  return (
    <>
      <header className="sticky top-0 z-30 border-b border-slate-200/90 bg-white/95 backdrop-blur-md">
        <div className="mx-auto flex h-16 max-w-6xl items-center justify-between gap-6 px-4 sm:px-6 lg:gap-8">
          {/* Zone 1: Single unified brand wordmark */}
          <button
            type="button"
            onClick={() => onSelectSection('home')}
            className="flex shrink-0 items-center gap-2.5 whitespace-nowrap text-start focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-[#141A3F]"
          >
            <PrinceAnasIcon size={32} className="shrink-0" />
            <span className="text-base font-bold tracking-tight text-[#141A3F] sm:text-lg">
              {isAr ? 'كيبورد البرنس أنس' : 'Prince Anas Keyboard'}
            </span>
          </button>

          {/* Zone 2: Clean single-line navigation links */}
          <nav
            aria-label="Primary navigation"
            className="hidden items-center gap-5 text-sm font-medium md:flex lg:gap-6"
          >
            {NAV_ITEMS.map((item) => {
              const active = activeSection === item.id;
              return (
                <button
                  key={item.id}
                  type="button"
                  onClick={() => onSelectSection(item.id)}
                  className={`relative shrink-0 whitespace-nowrap py-2 transition-colors focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-[#141A3F] ${
                    active
                      ? 'font-bold text-[#141A3F]'
                      : 'text-slate-600 hover:text-[#141A3F]'
                  }`}
                >
                  {isAr ? item.labelAr : item.labelEn}
                  {active && (
                    <span
                      aria-hidden="true"
                      className="absolute inset-x-0 -bottom-[17px] h-0.5 bg-[#D9B566]"
                    />
                  )}
                </button>
              );
            })}
          </nav>

          {/* Zone 3: Single primary action */}
          <div className="flex shrink-0 items-center">
            <button
              type="button"
              onClick={onToggleUiLanguage}
              className="min-h-[40px] shrink-0 whitespace-nowrap rounded-lg bg-[#141A3F] px-4 py-2 text-xs font-semibold text-[#F3E2B3] transition-colors hover:bg-[#222B63] focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-[#141A3F]"
            >
              {isAr ? 'English' : 'العربية'}
            </button>
          </div>
        </div>
      </header>

      {/* Mobile Bottom Navigation Bar (5 core touch destinations) */}
      <nav
        aria-label="Mobile navigation"
        className="fixed right-0 bottom-0 left-0 z-40 grid h-16 grid-cols-5 items-center border-t border-slate-200 bg-white/95 backdrop-blur-md md:hidden"
      >
        {NAV_ITEMS.filter((i) => i.mobileOrder).map((item) => {
          const Icon = item.icon;
          const active = activeSection === item.id;
          return (
            <button
              key={item.id}
              type="button"
              onClick={() => onSelectSection(item.id)}
              className={`flex h-full min-w-[44px] flex-col items-center justify-center gap-0.5 transition-colors ${
                active ? 'text-[#141A3F]' : 'text-slate-500 hover:text-[#141A3F]'
              }`}
            >
              <Icon className={`h-5 w-5 ${active ? 'stroke-[2.4]' : 'stroke-[1.75]'}`} />
              <span className={`truncate text-[10px] leading-tight ${active ? 'font-bold' : 'font-medium'}`}>
                {isAr ? item.labelAr : item.labelEn}
              </span>
            </button>
          );
        })}
      </nav>
    </>
  );
}
