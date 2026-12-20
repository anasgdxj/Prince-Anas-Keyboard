import type { KeyboardThemeId, ThemeOption } from '../types';

export const APP_VERSION = '1.1.0';
export const APPLICATION_ID = 'com.anasgdxj.princekeyboard';

export const OFFICIAL_LINKS = {
  telegram: 'https://t.me/PrinceAnasApp_Official',
  telegramHandle: 'PrinceAnasApp_Official',
  instagram: 'https://instagram.com/anasgdxj',
  instagramHandle: 'anasgdxj',
  youtube: 'https://youtube.com/@anasgdxj',
  youtubeHandle: '@anasgdxj',
  githubRepo: 'https://github.com/anasgdxj/Prince-Anas-Keyboard',
} as const;

export const THEME_OPTIONS: ThemeOption[] = [
  {
    id: 'midnight',
    legacyIndex: '',
    title: 'الليل الملكي',
    description: 'كحلي عميق ولمسات ذهبية',
    background: '#101827',
    key: '#26364B',
    accent: '#D6B36A',
    text: '#F5F0E6',
    candidate: '#35465E',
  },
  {
    id: 'carbon',
    legacyIndex: '15',
    title: 'أسود كربوني',
    description: 'أسود هادئ وتباين واضح',
    background: '#0D0F14',
    key: '#20242D',
    accent: '#F5B742',
    text: '#FFFFFF',
    candidate: '#343944',
  },
  {
    id: 'ceramic',
    legacyIndex: '16',
    title: 'أبيض خزفي',
    description: 'سطح فاتح وأزرار ناعمة',
    background: '#F0F1F4',
    key: '#FFFFFF',
    accent: '#5B6777',
    text: '#20242B',
    candidate: '#DCE1E8',
  },
  {
    id: 'twilight',
    legacyIndex: '17',
    title: 'ألوان الشفق',
    description: 'أزرق ليلي ولمسة فيروزية',
    background: '#101A26',
    key: '#26364B',
    accent: '#416C72',
    text: '#FFFFFF',
    candidate: '#304D5A',
  },
  {
    id: 'monochrome',
    legacyIndex: '18',
    title: 'أبيض وأسود',
    description: 'تباين بسيط وواضح',
    background: '#000000',
    key: '#FFFFFF',
    accent: '#BFC4CC',
    text: '#000000',
    candidate: '#E5E7EB',
  },
  {
    id: 'pink',
    legacyIndex: '19',
    title: 'وردي هادئ',
    description: 'درجات وردية داكنة وناعمة',
    background: '#21131D',
    key: '#492738',
    accent: '#8B526B',
    text: '#FFF4FA',
    candidate: '#5F3548',
  },
];

export function getThemeOption(themeId: KeyboardThemeId): ThemeOption {
  return THEME_OPTIONS.find((item) => item.id === themeId) ?? THEME_OPTIONS[0];
}

export function legacyIndexToThemeId(legacyIndex: string | null): KeyboardThemeId {
  switch (legacyIndex) {
    case '15':
      return 'carbon';
    case '16':
      return 'ceramic';
    case '17':
      return 'twilight';
    case '18':
      return 'monochrome';
    case '19':
      return 'pink';
    default:
      return 'midnight';
  }
}

export const ENGLISH_ROWS: string[][] = [
  ['q', 'w', 'e', 'r', 't', 'y', 'u', 'i', 'o', 'p'],
  ['a', 's', 'd', 'f', 'g', 'h', 'j', 'k', 'l'],
  ['z', 'x', 'c', 'v', 'b', 'n', 'm'],
];

export const ARABIC_ROWS: string[][] = [
  ['ض', 'ص', 'ث', 'ق', 'ف', 'غ', 'ع', 'ه', 'خ', 'ح', 'ج'],
  ['ش', 'س', 'ي', 'ب', 'ل', 'ا', 'ت', 'ن', 'م', 'ك'],
  ['ئ', 'ء', 'ؤ', 'ر', 'لا', 'ى', 'ة', 'و', 'ز', 'ظ'],
];

export const SYMBOL_ROWS: string[][] = [
  ['1', '2', '3', '4', '5', '6', '7', '8', '9', '0'],
  ['@', '#', '$', '%', '&', '-', '+', '(', ')'],
  ['*', '"', "'", ':', ';', '!', '?'],
];

export const ARABIC_DIGITS = ['١', '٢', '٣', '٤', '٥', '٦', '٧', '٨', '٩', '٠'];
export const LATIN_DIGITS = ['1', '2', '3', '4', '5', '6', '7', '8', '9', '0'];
