import React, { useMemo, useState } from 'react';
import { CornerDownLeft, Plus, RotateCcw, Search, Trash2 } from 'lucide-react';
import { LanguageMode, UserShortcut } from '../types/keyboard';

interface DictionaryViewProps {
  shortcuts: UserShortcut[];
  uiLanguage: LanguageMode;
  onAddShortcut: (shortcut: Omit<UserShortcut, 'id' | 'createdAt'>) => void;
  onDeleteShortcut: (id: string) => void;
  onResetShortcuts: () => void;
  onInsertShortcut: (text: string) => void;
}

export function DictionaryView({
  shortcuts,
  uiLanguage,
  onAddShortcut,
  onDeleteShortcut,
  onResetShortcuts,
  onInsertShortcut,
}: DictionaryViewProps) {
  const isAr = uiLanguage === 'ar';
  const [search, setSearch] = useState('');
  const [filterLang, setFilterLang] = useState<'all' | 'ar' | 'en'>('all');

  const [trigger, setTrigger] = useState('');
  const [expansion, setExpansion] = useState('');
  const [lang, setLang] = useState<LanguageMode | 'both'>('ar');
  const [category, setCategory] = useState<'phrase' | 'domain' | 'brand'>('phrase');
  const [errorMsg, setErrorMsg] = useState('');

  const filtered = useMemo(() => {
    const q = search.trim().toLowerCase();
    return shortcuts.filter((item) => {
      if (filterLang !== 'all' && item.lang !== 'both' && item.lang !== filterLang) {
        return false;
      }
      if (!q) return true;
      return (
        item.trigger.toLowerCase().includes(q) ||
        item.expansion.toLowerCase().includes(q)
      );
    });
  }, [shortcuts, search, filterLang]);

  const handleSubmit = (e: React.FormEvent) => {
    e.preventDefault();
    const cleanTrigger = trigger.trim();
    const cleanExpansion = expansion.trim();
    if (!cleanTrigger || !cleanExpansion) {
      setErrorMsg(
        isAr
          ? 'يرجى إدخال الاختصار والنص البديل معاً.'
          : 'Please enter both a shortcut trigger and an expansion.'
      );
      return;
    }
    setErrorMsg('');
    onAddShortcut({
      trigger: cleanTrigger,
      expansion: cleanExpansion,
      lang,
      category,
    });
    setTrigger('');
    setExpansion('');
  };

  return (
    <section className="animate-pa-fade space-y-6">
      <div className="flex flex-wrap items-end justify-between gap-4 border-b border-slate-200 pb-4">
        <div>
          <h1 className="font-arabic text-2xl font-bold tracking-tight text-[#141A3F]">
            {isAr ? 'القاموس الشخصي والاختصارات' : 'User Dictionary & Shortcuts'}
          </h1>
          <p className="mt-1 text-sm text-slate-600">
            {isAr
              ? 'أضف اختصاراتك الخاصة لتظهر مباشرة في شريط الاقتراحات أثناء الكتابة.'
              : 'Manage custom text expansions and domain shortcuts that appear live in keyboard suggestions.'}
          </p>
        </div>

        <button
          type="button"
          onClick={onResetShortcuts}
          className="inline-flex min-h-[40px] items-center gap-1.5 whitespace-nowrap rounded-xl border border-slate-200 bg-white px-4 text-xs font-semibold text-slate-700 transition-colors hover:border-[#141A3F] hover:text-[#141A3F]"
        >
          <RotateCcw className="h-3.5 w-3.5" />
          {isAr ? 'استعادة الافتراضي' : 'Reset Defaults'}
        </button>
      </div>

      <div className="grid grid-cols-1 gap-6 lg:grid-cols-12">
        {/* Add New Shortcut Form */}
        <form
          onSubmit={handleSubmit}
          className="h-fit rounded-2xl border border-slate-200 bg-white p-5 lg:col-span-4"
        >
          <h2 className="mb-4 text-base font-bold text-[#141A3F]">
            {isAr ? 'إضافة اختصار جديد' : 'Add Shortcut'}
          </h2>

          <div className="space-y-4">
            <div>
              <label className="mb-1.5 block text-xs font-semibold text-slate-700">
                {isAr ? 'كلمة الاختصار (Trigger)' : 'Shortcut Trigger'}
              </label>
              <input
                type="text"
                value={trigger}
                onChange={(e) => setTrigger(e.target.value)}
                placeholder={isAr ? 'مثال: سل' : 'e.g. gm or سل'}
                className="font-arabic w-full rounded-xl border border-slate-200 bg-slate-50 px-3 py-2.5 text-sm text-slate-900 focus:border-[#141A3F] focus:bg-white focus:outline-none"
              />
            </div>

            <div>
              <label className="mb-1.5 block text-xs font-semibold text-slate-700">
                {isAr ? 'النص الكامل (Expansion)' : 'Expanded Text'}
              </label>
              <textarea
                rows={3}
                value={expansion}
                onChange={(e) => setExpansion(e.target.value)}
                placeholder={
                  isAr
                    ? 'مثال: السلام عليكم ورحمة الله وبركاته'
                    : 'Full phrase, email suffix, or link'
                }
                className="font-arabic w-full resize-none rounded-xl border border-slate-200 bg-slate-50 px-3 py-2.5 text-sm text-slate-900 focus:border-[#141A3F] focus:bg-white focus:outline-none"
              />
            </div>

            <div className="grid grid-cols-2 gap-3">
              <div>
                <label className="mb-1.5 block text-xs font-semibold text-slate-700">
                  {isAr ? 'اللغة' : 'Language'}
                </label>
                <select
                  value={lang}
                  onChange={(e) => setLang(e.target.value as LanguageMode | 'both')}
                  className="w-full rounded-xl border border-slate-200 bg-slate-50 px-2.5 py-2.5 text-xs font-medium text-slate-900 focus:border-[#141A3F] focus:bg-white focus:outline-none"
                >
                  <option value="ar">العربية (AR)</option>
                  <option value="en">English (EN)</option>
                  <option value="both">{isAr ? 'الكل' : 'Both'}</option>
                </select>
              </div>

              <div>
                <label className="mb-1.5 block text-xs font-semibold text-slate-700">
                  {isAr ? 'الفئة' : 'Category'}
                </label>
                <select
                  value={category}
                  onChange={(e) =>
                    setCategory(e.target.value as 'phrase' | 'domain' | 'brand')
                  }
                  className="w-full rounded-xl border border-slate-200 bg-slate-50 px-2.5 py-2.5 text-xs font-medium text-slate-900 focus:border-[#141A3F] focus:bg-white focus:outline-none"
                >
                  <option value="phrase">{isAr ? 'عبارة' : 'Phrase'}</option>
                  <option value="domain">{isAr ? 'نطاق / بريد' : 'Domain'}</option>
                  <option value="brand">{isAr ? 'روابط' : 'Brand / Link'}</option>
                </select>
              </div>
            </div>

            {errorMsg && (
              <p className="text-xs font-semibold text-rose-700" role="alert">
                {errorMsg}
              </p>
            )}

            <button
              type="submit"
              className="flex min-h-[44px] w-full items-center justify-center gap-2 rounded-xl bg-[#141A3F] px-4 py-2 text-xs font-semibold text-[#F3E2B3] transition-colors hover:bg-[#222B63]"
            >
              <Plus className="h-4 w-4" />
              {isAr ? 'حفظ في القاموس' : 'Save Shortcut'}
            </button>
          </div>
        </form>

        {/* Shortcuts List */}
        <div className="rounded-2xl border border-slate-200 bg-white p-5 lg:col-span-8">
          <div className="mb-4 flex flex-wrap items-center justify-between gap-3">
            <div className="relative min-w-[200px] flex-1">
              <Search
                className={`pointer-events-none absolute top-1/2 h-4 w-4 -translate-y-1/2 text-slate-400 ${
                  isAr ? 'right-3' : 'left-3'
                }`}
              />
              <input
                type="search"
                value={search}
                onChange={(e) => setSearch(e.target.value)}
                placeholder={
                  isAr ? 'ابحث في الاختصارات...' : 'Search triggers or expansions...'
                }
                className={`w-full rounded-xl border border-slate-200 bg-slate-50 py-2.5 text-sm text-slate-900 focus:border-[#141A3F] focus:bg-white focus:outline-none ${
                  isAr ? 'pr-9 pl-3' : 'pr-3 pl-9'
                }`}
              />
            </div>

            <div className="flex items-center gap-1 rounded-xl bg-slate-100 p-1">
              {(['all', 'ar', 'en'] as const).map((tab) => (
                <button
                  key={tab}
                  type="button"
                  onClick={() => setFilterLang(tab)}
                  className={`min-h-[36px] whitespace-nowrap rounded-lg px-3 text-xs font-semibold transition-colors ${
                    filterLang === tab
                      ? 'bg-white text-[#141A3F] shadow-xs'
                      : 'text-slate-600 hover:text-[#141A3F]'
                  }`}
                >
                  {tab === 'all' ? (isAr ? 'الكل' : 'All') : tab.toUpperCase()}
                </button>
              ))}
            </div>
          </div>

          {filtered.length === 0 ? (
            <div className="rounded-xl border border-dashed border-slate-200 py-12 text-center">
              <p className="text-sm font-semibold text-slate-700">
                {isAr ? 'لا توجد اختصارات مطابقة للبحث.' : 'No shortcuts match your filter.'}
              </p>
              <p className="mt-1 text-xs text-slate-500">
                {isAr
                  ? 'أضف اختصاراً جديداً من النموذج المجاور أو امسح البحث.'
                  : 'Add a new entry or clear your search query.'}
              </p>
            </div>
          ) : (
            <div className="divide-y divide-slate-100">
              {filtered.map((item) => (
                <div
                  key={item.id}
                  className="flex items-center justify-between gap-3 py-3.5"
                >
                  <div className="min-w-0 flex-1">
                    <div className="flex flex-wrap items-center gap-2 text-xs text-slate-500">
                      <span className="font-mono-tabular font-bold text-[#141A3F]">
                        {item.trigger}
                      </span>
                      <span aria-hidden="true">·</span>
                      <span>{item.lang === 'both' ? 'AR / EN' : item.lang.toUpperCase()}</span>
                      <span aria-hidden="true">·</span>
                      <span className="capitalize">
                        {isAr
                          ? item.category === 'phrase'
                            ? 'عبارة'
                            : item.category === 'domain'
                            ? 'نطاق'
                            : 'روابط'
                          : item.category}
                      </span>
                    </div>
                    <div className="font-arabic mt-1 truncate text-sm font-medium text-slate-900">
                      {item.expansion}
                    </div>
                  </div>

                  <div className="flex shrink-0 items-center gap-1">
                    <button
                      type="button"
                      onClick={() => onInsertShortcut(item.expansion)}
                      title={isAr ? 'تجربة في الكيبورد' : 'Insert in tester'}
                      className="flex h-10 items-center gap-1 rounded-lg px-2.5 text-xs font-semibold text-[#141A3F] transition-colors hover:bg-slate-100"
                    >
                      <CornerDownLeft className="h-3.5 w-3.5" />
                      <span className="hidden sm:inline">
                        {isAr ? 'إدراج' : 'Use'}
                      </span>
                    </button>
                    <button
                      type="button"
                      onClick={() => onDeleteShortcut(item.id)}
                      aria-label={`Delete ${item.trigger}`}
                      className="flex h-10 w-10 items-center justify-center rounded-lg text-slate-400 transition-colors hover:bg-rose-50 hover:text-rose-700"
                    >
                      <Trash2 className="h-4 w-4" />
                    </button>
                  </div>
                </div>
              ))}
            </div>
          )}
        </div>
      </div>
    </section>
  );
}
