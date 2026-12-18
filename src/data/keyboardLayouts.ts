export interface KeyDef {
  id: string;
  label: string;
  output?: string;
  type?: 'char' | 'shift' | 'backspace' | 'layer' | 'lang' | 'space' | 'enter' | 'emoji_toggle';
  targetLayer?: 'letters' | 'symbols' | 'symbols_alt' | 'emoji';
  widthFlex?: number;
  hint?: string;
  alternates?: string[];
}

export const ARABIC_DIACRITICS: { label: string; output: string; name: string }[] = [
  { label: 'َ', output: '\u064E', name: 'فتحة' },
  { label: 'ً', output: '\u064B', name: 'تنوين فتح' },
  { label: 'ُ', output: '\u064F', name: 'ضمة' },
  { label: 'ٌ', output: '\u064C', name: 'تنوين ضم' },
  { label: 'ِ', output: '\u0650', name: 'كسرة' },
  { label: 'ٍ', output: '\u064D', name: 'تنوين كسر' },
  { label: 'ْ', output: '\u0652', name: 'سكون' },
  { label: 'ّ', output: '\u0651', name: 'شدة' },
  { label: 'ـ', output: '\u0640', name: 'تطويل' },
  { label: 'ﷺ', output: 'ﷺ', name: 'صلى الله عليه وسلم' },
];

export const ARABIC_LETTERS_LOWER: KeyDef[][] = [
  [
    { id: 'ar_dad', label: 'ض', output: 'ض', alternates: ['١', 'ض'] },
    { id: 'ar_sad', label: 'ص', output: 'ص', alternates: ['٢', 'ص'] },
    { id: 'ar_tha', label: 'ث', output: 'ث', alternates: ['٣', 'ث'] },
    { id: 'ar_qaf', label: 'ق', output: 'ق', alternates: ['٤', 'ق'] },
    { id: 'ar_fa', label: 'ف', output: 'ف', alternates: ['٥', 'ف', 'ڤ'] },
    { id: 'ar_ghain', label: 'غ', output: 'غ', alternates: ['٦', 'غ'] },
    { id: 'ar_ain', label: 'ع', output: 'ع', alternates: ['٧', 'ع'] },
    { id: 'ar_ha', label: 'ه', output: 'ه', hint: 'ة', alternates: ['٨', 'ة', 'هـ'] },
    { id: 'ar_kha', label: 'خ', output: 'خ', alternates: ['٩', 'خ'] },
    { id: 'ar_haa', label: 'ح', output: 'ح', alternates: ['٠', 'ح'] },
    { id: 'ar_jim', label: 'ج', output: 'ج', alternates: ['ج', 'چ'] },
    { id: 'ar_dal', label: 'د', output: 'د', hint: 'ذ', alternates: ['ذ', 'د'] },
  ],
  [
    { id: 'ar_shin', label: 'ش', output: 'ش' },
    { id: 'ar_sin', label: 'س', output: 'س' },
    { id: 'ar_ya', label: 'ي', output: 'ي', hint: 'ى', alternates: ['ى', 'ئ', 'ي'] },
    { id: 'ar_ba', label: 'ب', output: 'ب', alternates: ['پ', 'ب'] },
    { id: 'ar_lam', label: 'ل', output: 'ل', alternates: ['لا', 'لأ', 'لإ', 'لآ'] },
    { id: 'ar_alef', label: 'ا', output: 'ا', hint: 'أ', alternates: ['أ', 'إ', 'آ', 'ٱ', 'ء'] },
    { id: 'ar_ta', label: 'ت', output: 'ت', hint: 'ة', alternates: ['ة', 'ت'] },
    { id: 'ar_nun', label: 'ن', output: 'ن' },
    { id: 'ar_mim', label: 'م', output: 'م' },
    { id: 'ar_kaf', label: 'ك', output: 'ك', alternates: ['گ', 'ك'] },
    { id: 'ar_tah', label: 'ط', output: 'ط', hint: 'ظ', alternates: ['ظ', 'ط'] },
  ],
  [
    { id: 'ar_shift', label: '⇧', type: 'shift', widthFlex: 1.45 },
    { id: 'ar_hamza_ya', label: 'ئ', output: 'ئ' },
    { id: 'ar_hamza', label: 'ء', output: 'ء' },
    { id: 'ar_hamza_waw', label: 'ؤ', output: 'ؤ' },
    { id: 'ar_ra', label: 'ر', output: 'ر' },
    { id: 'ar_la', label: 'لا', output: 'لا', alternates: ['لأ', 'لإ', 'لآ'] },
    { id: 'ar_alef_maksura', label: 'ى', output: 'ى' },
    { id: 'ar_ta_marbuta', label: 'ة', output: 'ة' },
    { id: 'ar_waw', label: 'و', output: 'و', hint: 'ؤ', alternates: ['ؤ', 'و'] },
    { id: 'ar_zay', label: 'ز', output: 'ز', alternates: ['ژ', 'ز'] },
    { id: 'ar_zah', label: 'ظ', output: 'ظ' },
    { id: 'ar_bksp', label: '⌫', type: 'backspace', widthFlex: 1.45 },
  ],
  [
    { id: 'ar_sym', label: '?123', type: 'layer', targetLayer: 'symbols', widthFlex: 1.35 },
    { id: 'ar_lang', label: 'EN', type: 'lang', widthFlex: 1.15 },
    { id: 'ar_emoji', label: '☺', type: 'emoji_toggle', widthFlex: 1.05 },
    { id: 'ar_comma', label: '،', output: '،', widthFlex: 0.85, alternates: ['؛', ':', '«', '»'] },
    { id: 'ar_space', label: 'كيبورد البرنس أنس', output: ' ', type: 'space', widthFlex: 4.25 },
    { id: 'ar_dot', label: '.', output: '.', widthFlex: 0.85, alternates: ['؟', '!', '…', ','] },
    { id: 'ar_enter', label: 'إدخال', type: 'enter', widthFlex: 1.6 },
  ],
];

export const ARABIC_LETTERS_SHIFT: KeyDef[][] = [
  [
    { id: 'ars_fatha', label: 'َ', output: '\u064E' },
    { id: 'ars_fathatan', label: 'ً', output: '\u064B' },
    { id: 'ars_damma', label: 'ُ', output: '\u064F' },
    { id: 'ars_dammatan', label: 'ٌ', output: '\u064C' },
    { id: 'ars_li', label: 'لإ', output: 'لإ' },
    { id: 'ars_alef_hamza_below', label: 'إ', output: 'إ' },
    { id: 'ars_alef_hamza_above', label: 'أ', output: 'أ' },
    { id: 'ars_alef_madda', label: 'آ', output: 'آ' },
    { id: 'ars_div', label: '÷', output: '÷' },
    { id: 'ars_mul', label: '×', output: '×' },
    { id: 'ars_semicolon', label: '؛', output: '؛' },
    { id: 'ars_dhal', label: 'ذ', output: 'ذ' },
  ],
  [
    { id: 'ars_kasra', label: 'ِ', output: '\u0650' },
    { id: 'ars_kasratan', label: 'ٍ', output: '\u064D' },
    { id: 'ars_rbrack', label: ']', output: ']' },
    { id: 'ars_lbrack', label: '[', output: '[' },
    { id: 'ars_la_hamza', label: 'لأ', output: 'لأ' },
    { id: 'ars_tatweel', label: 'ـ', output: '\u0640' },
    { id: 'ars_colon', label: ':', output: ':' },
    { id: 'ars_quote', label: '"', output: '"' },
    { id: 'ars_lpar', label: ')', output: ')' },
    { id: 'ars_rpar', label: '(', output: '(' },
    { id: 'ars_slash', label: '/', output: '/' },
  ],
  [
    { id: 'ar_shift_on', label: '⇧', type: 'shift', widthFlex: 1.45 },
    { id: 'ars_shadda', label: 'ّ', output: '\u0651' },
    { id: 'ars_sukun', label: 'ْ', output: '\u0652' },
    { id: 'ars_rbrace', label: '}', output: '}' },
    { id: 'ars_lbrace', label: '{', output: '{' },
    { id: 'ars_la_madda', label: 'لآ', output: 'لآ' },
    { id: 'ars_apos', label: '’', output: '’' },
    { id: 'ars_guil_l', label: '«', output: '«' },
    { id: 'ars_guil_r', label: '»', output: '»' },
    { id: 'ars_bang', label: '!', output: '!' },
    { id: 'ars_qmark', label: '؟', output: '؟' },
    { id: 'ar_bksp_s', label: '⌫', type: 'backspace', widthFlex: 1.45 },
  ],
  ARABIC_LETTERS_LOWER[3],
];

export const ENGLISH_LETTERS_LOWER: KeyDef[][] = [
  [
    { id: 'en_q', label: 'q', output: 'q', hint: '1', alternates: ['1'] },
    { id: 'en_w', label: 'w', output: 'w', hint: '2', alternates: ['2'] },
    { id: 'en_e', label: 'e', output: 'e', hint: '3', alternates: ['3', 'é', 'è', 'ê'] },
    { id: 'en_r', label: 'r', output: 'r', hint: '4', alternates: ['4'] },
    { id: 'en_t', label: 't', output: 't', hint: '5', alternates: ['5'] },
    { id: 'en_y', label: 'y', output: 'y', hint: '6', alternates: ['6'] },
    { id: 'en_u', label: 'u', output: 'u', hint: '7', alternates: ['7', 'ú', 'ù'] },
    { id: 'en_i', label: 'i', output: 'i', hint: '8', alternates: ['8', 'í', 'î'] },
    { id: 'en_o', label: 'o', output: 'o', hint: '9', alternates: ['9', 'ó', 'ô'] },
    { id: 'en_p', label: 'p', output: 'p', hint: '0', alternates: ['0'] },
  ],
  [
    { id: 'en_a', label: 'a', output: 'a', alternates: ['á', 'à', 'â', '@'] },
    { id: 'en_s', label: 's', output: 's', alternates: ['$', 'ß'] },
    { id: 'en_d', label: 'd', output: 'd' },
    { id: 'en_f', label: 'f', output: 'f' },
    { id: 'en_g', label: 'g', output: 'g' },
    { id: 'en_h', label: 'h', output: 'h' },
    { id: 'en_j', label: 'j', output: 'j' },
    { id: 'en_k', label: 'k', output: 'k' },
    { id: 'en_l', label: 'l', output: 'l' },
  ],
  [
    { id: 'en_shift', label: '⇧', type: 'shift', widthFlex: 1.45 },
    { id: 'en_z', label: 'z', output: 'z' },
    { id: 'en_x', label: 'x', output: 'x' },
    { id: 'en_c', label: 'c', output: 'c', alternates: ['ç'] },
    { id: 'en_v', label: 'v', output: 'v' },
    { id: 'en_b', label: 'b', output: 'b' },
    { id: 'en_n', label: 'n', output: 'n', alternates: ['ñ'] },
    { id: 'en_m', label: 'm', output: 'm' },
    { id: 'en_bksp', label: '⌫', type: 'backspace', widthFlex: 1.45 },
  ],
  [
    { id: 'en_sym', label: '?123', type: 'layer', targetLayer: 'symbols', widthFlex: 1.35 },
    { id: 'en_lang', label: 'AR', type: 'lang', widthFlex: 1.15 },
    { id: 'en_emoji', label: '☺', type: 'emoji_toggle', widthFlex: 1.05 },
    { id: 'en_comma', label: ',', output: ',', widthFlex: 0.85, alternates: [';', ':', '"', "'"] },
    { id: 'en_space', label: 'Prince Anas Keyboard', output: ' ', type: 'space', widthFlex: 4.25 },
    { id: 'en_dot', label: '.', output: '.', widthFlex: 0.85, alternates: ['?', '!', '…', ','] },
    { id: 'en_enter', label: 'Return', type: 'enter', widthFlex: 1.6 },
  ],
];

export const ENGLISH_LETTERS_UPPER: KeyDef[][] = [
  ENGLISH_LETTERS_LOWER[0].map((k) => ({ ...k, label: k.label.toUpperCase(), output: k.output?.toUpperCase() })),
  ENGLISH_LETTERS_LOWER[1].map((k) => ({ ...k, label: k.label.toUpperCase(), output: k.output?.toUpperCase() })),
  ENGLISH_LETTERS_LOWER[2].map((k) =>
    k.type ? k : { ...k, label: k.label.toUpperCase(), output: k.output?.toUpperCase() }
  ),
  ENGLISH_LETTERS_LOWER[3],
];

export const SYMBOLS_LAYER: KeyDef[][] = [
  [
    { id: 'sym_1', label: '1', output: '1' },
    { id: 'sym_2', label: '2', output: '2' },
    { id: 'sym_3', label: '3', output: '3' },
    { id: 'sym_4', label: '4', output: '4' },
    { id: 'sym_5', label: '5', output: '5' },
    { id: 'sym_6', label: '6', output: '6' },
    { id: 'sym_7', label: '7', output: '7' },
    { id: 'sym_8', label: '8', output: '8' },
    { id: 'sym_9', label: '9', output: '9' },
    { id: 'sym_0', label: '0', output: '0' },
  ],
  [
    { id: 'sym_at', label: '@', output: '@' },
    { id: 'sym_hash', label: '#', output: '#' },
    { id: 'sym_dollar', label: '$', output: '$' },
    { id: 'sym_pct', label: '%', output: '%' },
    { id: 'sym_amp', label: '&', output: '&' },
    { id: 'sym_minus', label: '-', output: '-' },
    { id: 'sym_plus', label: '+', output: '+' },
    { id: 'sym_lparen', label: '(', output: '(' },
    { id: 'sym_rparen', label: ')', output: ')' },
    { id: 'sym_slash', label: '/', output: '/' },
  ],
  [
    { id: 'sym_alt', label: '=\\<', type: 'layer', targetLayer: 'symbols_alt', widthFlex: 1.45 },
    { id: 'sym_star', label: '*', output: '*' },
    { id: 'sym_dquote', label: '"', output: '"' },
    { id: 'sym_squote', label: "'", output: "'" },
    { id: 'sym_colon', label: ':', output: ':' },
    { id: 'sym_semi', label: ';', output: ';' },
    { id: 'sym_bang', label: '!', output: '!' },
    { id: 'sym_q', label: '?', output: '?' },
    { id: 'sym_bksp', label: '⌫', type: 'backspace', widthFlex: 1.45 },
  ],
  [
    { id: 'sym_abc', label: 'ABC', type: 'layer', targetLayer: 'letters', widthFlex: 1.35 },
    { id: 'sym_lang', label: '🌐', type: 'lang', widthFlex: 1.1 },
    { id: 'sym_com', label: '.com', output: '.com', widthFlex: 1.25 },
    { id: 'sym_space', label: 'Prince Anas Keyboard', output: ' ', type: 'space', widthFlex: 3.6 },
    { id: 'sym_under', label: '_', output: '_', widthFlex: 0.9 },
    { id: 'sym_enter', label: '↵', type: 'enter', widthFlex: 1.6 },
  ],
];

export const SYMBOLS_ALT_LAYER: KeyDef[][] = [
  [
    { id: 'syma_tilde', label: '~', output: '~' },
    { id: 'syma_grave', label: '`', output: '`' },
    { id: 'syma_pipe', label: '|', output: '|' },
    { id: 'syma_bullet', label: '•', output: '•' },
    { id: 'syma_sqrt', label: '√', output: '√' },
    { id: 'syma_pi', label: 'π', output: 'π' },
    { id: 'syma_div', label: '÷', output: '÷' },
    { id: 'syma_mul', label: '×', output: '×' },
    { id: 'syma_para', label: '¶', output: '¶' },
    { id: 'syma_delta', label: '∆', output: '∆' },
  ],
  [
    { id: 'syma_pound', label: '£', output: '£' },
    { id: 'syma_euro', label: '€', output: '€' },
    { id: 'syma_yen', label: '¥', output: '¥' },
    { id: 'syma_caret', label: '^', output: '^' },
    { id: 'syma_deg', label: '°', output: '°' },
    { id: 'syma_eq', label: '=', output: '=' },
    { id: 'syma_lbrace', label: '{', output: '{' },
    { id: 'syma_rbrace', label: '}', output: '}' },
    { id: 'syma_bslash', label: '\\', output: '\\' },
    { id: 'syma_sar', label: '﷼', output: '﷼' },
  ],
  [
    { id: 'syma_back', label: '?123', type: 'layer', targetLayer: 'symbols', widthFlex: 1.45 },
    { id: 'syma_lbrack', label: '[', output: '[' },
    { id: 'syma_rbrack', label: ']', output: ']' },
    { id: 'syma_lt', label: '<', output: '<' },
    { id: 'syma_gt', label: '>', output: '>' },
    { id: 'syma_brand', label: 'البرنس أنس', output: 'كيبورد البرنس أنس ', widthFlex: 2.3 },
    { id: 'syma_bksp', label: '⌫', type: 'backspace', widthFlex: 1.45 },
  ],
  SYMBOLS_LAYER[3],
];

export const EMOJI_PALETTE: { groupEn: string; groupAr: string; items: string[] }[] = [
  {
    groupEn: 'Expressions',
    groupAr: 'تعابير',
    items: ['😊', '😂', '🥰', '😍', '😎', '🤔', '😅', '🙏', '👏', '🔥', '✨', '👑'],
  },
  {
    groupEn: 'Hearts & Gestures',
    groupAr: 'قلوب وإيماءات',
    items: ['❤️', '🤍', '💙', '💛', '👍', '🤝', '✌️', '👌', '🌹', '🌙', '⭐', '🎉'],
  },
];
