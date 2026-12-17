import { LanguageMode, UserShortcut } from '../types/keyboard';

export const DEFAULT_USER_SHORTCUTS: UserShortcut[] = [
  {
    id: 'sc-salam',
    trigger: 'سل',
    expansion: 'السلام عليكم ورحمة الله وبركاته',
    lang: 'ar',
    category: 'phrase',
    createdAt: '2026-12-17',
  },
  {
    id: 'sc-brand',
    trigger: 'برنس',
    expansion: 'كيبورد البرنس أنس',
    lang: 'ar',
    category: 'brand',
    createdAt: '2026-12-17',
  },
  {
    id: 'sc-ig',
    trigger: 'ig',
    expansion: 'https://www.instagram.com/anasgdxj?evlk=MWoyMjNkZGc2Z201Yg==',
    lang: 'both',
    category: 'brand',
    createdAt: '2026-12-17',
  },
  {
    id: 'sc-yt',
    trigger: 'yt',
    expansion: 'https://youtube.com/@anasgdxj?si=BpWQSK-dfOrUpnTQ',
    lang: 'both',
    category: 'brand',
    createdAt: '2026-12-17',
  },
  {
    id: 'sc-tg',
    trigger: 'tg',
    expansion: 'https://t.me/Lightforever0',
    lang: 'both',
    category: 'brand',
    createdAt: '2026-12-17',
  },
  {
    id: 'sc-gm',
    trigger: 'gm',
    expansion: '@gmail.com',
    lang: 'en',
    category: 'domain',
    createdAt: '2026-12-17',
  },
  {
    id: 'sc-thx',
    trigger: 'شكر',
    expansion: 'شكراً جزيلاً لك',
    lang: 'ar',
    category: 'phrase',
    createdAt: '2026-12-17',
  },
];

const ARABIC_WORDS: string[] = [
  'السلام',
  'عليكم',
  'ورحمة',
  'الله',
  'وبركاته',
  'مرحبا',
  'أهلاً',
  'وسهلاً',
  'كيف',
  'حالك',
  'الحمد',
  'لله',
  'شكراً',
  'جزيلاً',
  'كيبورد',
  'البرنس',
  'أنس',
  'إن',
  'شاء',
  'الله',
  'ما',
  'شاء',
  'جميل',
  'جداً',
  'ممتاز',
  'صباح',
  'الخير',
  'مساء',
  'النور',
  'تطبيق',
  'سريع',
  'رائع',
  'اليوم',
  'غداً',
  'الآن',
  'تمام',
  'حسناً',
  'نعم',
  'لا',
  'ممكن',
  'يرجى',
  'المساعدة',
  'التحميل',
  'الإعدادات',
  'الخط',
  'العربي',
  'لوحة',
  'المفاتيح',
  'الرموز',
  'الاختصارات',
];

const ENGLISH_WORDS: string[] = [
  'hello',
  'thanks',
  'thank',
  'you',
  'please',
  'welcome',
  'Prince',
  'Anas',
  'Keyboard',
  'Arabic',
  'English',
  'settings',
  'theme',
  'dictionary',
  'shortcut',
  'layout',
  'android',
  'message',
  'good',
  'morning',
  'evening',
  'today',
  'tomorrow',
  'update',
  'install',
  'custom',
  'typing',
  'suggestions',
  'great',
  'awesome',
  'perfect',
  'quick',
  'support',
  'channel',
  'subscribe',
  'instagram',
  'telegram',
  'youtube',
];

const ARABIC_BIGRAMS: Record<string, string[]> = {
  السلام: ['عليكم', 'يا', 'لك'],
  عليكم: ['ورحمة', 'السلام', 'جميعاً'],
  ورحمة: ['الله'],
  الله: ['وبركاته', 'يعطيك', 'يحفظك', 'اكبر'],
  كيف: ['حالك', 'الحال', 'الأخبار'],
  صباح: ['الخير', 'النور', 'السعادة'],
  مساء: ['الخير', 'النور', 'الورد'],
  كيبورد: ['البرنس', 'أنس', 'عربي'],
  البرنس: ['أنس', 'الذهبي'],
  إن: ['شاء'],
  شاء: ['الله'],
  شكراً: ['جزيلاً', 'لك', 'على'],
};

const ENGLISH_BIGRAMS: Record<string, string[]> = {
  prince: ['Anas', 'Keyboard'],
  anas: ['Keyboard', 'Channel'],
  good: ['morning', 'evening', 'luck'],
  thank: ['you', 'you!'],
  hello: ['world', 'everyone', 'friend'],
  arabic: ['keyboard', 'layout', 'font'],
};

export interface SuggestionItem {
  display: string;
  insertText: string;
  isShortcut?: boolean;
}

export function getSuggestions(
  currentWord: string,
  prevWord: string,
  lang: LanguageMode,
  customShortcuts: UserShortcut[]
): SuggestionItem[] {
  const trimmed = currentWord.trim();
  const normalizedPrev = prevWord.trim().toLowerCase();
  const results: SuggestionItem[] = [];
  const seen = new Set<string>();

  const pushUnique = (display: string, insertText: string, isShortcut = false) => {
    const key = `${display}::${insertText}`;
    if (seen.has(key) || results.length >= 6) return;
    seen.add(key);
    results.push({ display, insertText, isShortcut });
  };

  // 1. Check user shortcuts matching the current token
  if (trimmed.length > 0) {
    const lower = trimmed.toLowerCase();
    for (const sc of customShortcuts) {
      if (sc.lang !== 'both' && sc.lang !== lang) continue;
      if (sc.trigger.toLowerCase().startsWith(lower)) {
        const preview =
          sc.expansion.length > 26 ? `${sc.expansion.slice(0, 24)}…` : sc.expansion;
        pushUnique(preview, sc.expansion, true);
      }
    }
  }

  // 2. Prefix match from built-in bilingual vocabulary
  if (trimmed.length > 0) {
    const vocab = lang === 'ar' ? ARABIC_WORDS : ENGLISH_WORDS;
    const lower = trimmed.toLowerCase();
    for (const word of vocab) {
      if (word.toLowerCase().startsWith(lower) && word !== trimmed) {
        pushUnique(word, word);
      }
    }
  } else {
    // 3. Bigram predictions after space
    if (lang === 'ar' && prevWord.trim() && ARABIC_BIGRAMS[prevWord.trim()]) {
      for (const next of ARABIC_BIGRAMS[prevWord.trim()]) {
        pushUnique(next, next);
      }
    } else if (lang === 'en' && normalizedPrev && ENGLISH_BIGRAMS[normalizedPrev]) {
      for (const next of ENGLISH_BIGRAMS[normalizedPrev]) {
        pushUnique(next, next);
      }
    }

    // 4. Fallback starter words
    const starters =
      lang === 'ar'
        ? ['السلام', 'مرحبا', 'كيبورد', 'شكراً', 'إن']
        : ['Hello', 'Prince', 'Thanks', 'Keyboard', 'Please'];
    for (const word of starters) {
      pushUnique(word, word);
    }
  }

  return results;
}
