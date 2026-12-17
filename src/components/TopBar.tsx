import { AppSection, LanguageMode } from '../types/keyboard';

interface TopBarProps {
  activeSection: AppSection;
  onSelectSection: (section: AppSection) => void;
  uiLanguage: LanguageMode;
  onToggleUiLanguage: () => void;
}

const NAV_ITEMS: { id: AppSection; labelEn: string; labelAr: string }[] = [
  { id: 'keyboard', labelEn: 'Keyboard', labelAr: 'لوحة المفاتيح' },
  { id: 'themes', labelEn: 'Themes', labelAr: 'الثيمات' },
  { id: 'dictionary', labelEn: 'Dictionary', labelAr: 'القاموس' },
  { id: 'about', labelEn: 'About', labelAr: 'حول التطبيق' },
];

export function TopBar({
  activeSection,
  onSelectSection,
  uiLanguage,
  onToggleUiLanguage,
}: TopBarProps) {
  const isAr = uiLanguage === 'ar';

  return (
    <header className="sticky top-0 z-30 border-b border-slate-200 bg-white/95 backdrop-blur-sm">
      <div className="mx-auto flex max-w-6xl items-center justify-between gap-8 px-4 py-3.5 sm:px-6">
        {/* Zone 1: Single text wordmark */}
        <button
          type="button"
          onClick={() => onSelectSection('keyboard')}
          className="text-left text-lg font-bold tracking-tight text-slate-900 whitespace-nowrap shrink-0 focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-indigo-900"
        >
          {isAr ? 'كيبورد البرنس أنس' : 'Prince Anas Keyboard'}
        </button>

        {/* Zone 2: 4 concise single-line nav links */}
        <nav
          aria-label="Primary navigation"
          className="hidden md:flex items-center gap-7 text-sm font-medium"
        >
          {NAV_ITEMS.map((item) => {
            const active = activeSection === item.id;
            return (
              <button
                key={item.id}
                type="button"
                onClick={() => onSelectSection(item.id)}
                className={`relative py-1 whitespace-nowrap shrink-0 transition-colors focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-indigo-900 ${
                  active
                    ? 'text-indigo-950 font-semibold'
                    : 'text-slate-600 hover:text-slate-900'
                }`}
              >
                {isAr ? item.labelAr : item.labelEn}
                {active && (
                  <span
                    aria-hidden="true"
                    className="absolute inset-x-0 -bottom-[15px] h-0.5 bg-indigo-900"
                  />
                )}
              </button>
            );
          })}
        </nav>

        {/* Zone 3: 1 primary action */}
        <div className="flex items-center shrink-0">
          <button
            type="button"
            onClick={onToggleUiLanguage}
            className="min-h-[40px] rounded-lg bg-[#1B204B] px-4 py-2 text-xs font-semibold text-white transition-colors hover:bg-[#272E69] whitespace-nowrap shrink-0 focus-visible:outline-2 focus-visible:outline-offset-2 focus-visible:outline-indigo-900"
          >
            {isAr ? 'English UI' : 'واجهة عربية'}
          </button>
        </div>
      </div>

      {/* Compact mobile navigation row */}
      <nav
        aria-label="Mobile navigation"
        className="flex md:hidden border-t border-slate-100 bg-white px-2"
      >
        {NAV_ITEMS.map((item) => {
          const active = activeSection === item.id;
          return (
            <button
              key={item.id}
              type="button"
              onClick={() => onSelectSection(item.id)}
              className={`flex-1 min-h-[44px] px-2 text-xs font-medium whitespace-nowrap transition-colors ${
                active
                  ? 'border-b-2 border-indigo-900 text-indigo-950 font-semibold'
                  : 'text-slate-600 hover:text-slate-900'
              }`}
            >
              {isAr ? item.labelAr : item.labelEn}
            </button>
          );
        })}
      </nav>
    </header>
  );
}
