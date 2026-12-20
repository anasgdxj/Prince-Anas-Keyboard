import type { KeyboardShortcut } from '../types';
import {
  encodeCsvShortcuts,
  MAX_ENTRIES,
  MAX_IMPORT_BYTES,
  MAX_KEY_LENGTH,
  MAX_VALUE_LENGTH,
  normalizeShortcuts,
  parseCsvShortcuts,
} from './shortcutFileCodec';

const STORAGE_KEY = 'autotext.db::autotext';

function readRows(): KeyboardShortcut[] {
  try {
    const raw = window.localStorage.getItem(STORAGE_KEY);
    if (!raw) return [];
    const parsed = JSON.parse(raw);
    if (!Array.isArray(parsed)) return [];
    return parsed
      .filter(
        (item): item is KeyboardShortcut =>
          typeof item === 'object' &&
          item !== null &&
          typeof item.key === 'string' &&
          typeof item.value === 'string' &&
          item.key.trim().length > 0,
      )
      .sort((a, b) => a.key.localeCompare(b.key, undefined, { sensitivity: 'accent' }));
  } catch {
    return [];
  }
}

function writeRows(rows: KeyboardShortcut[]): void {
  const sorted = [...rows].sort((a, b) =>
    a.key.localeCompare(b.key, undefined, { sensitivity: 'accent' }),
  );
  window.localStorage.setItem(STORAGE_KEY, JSON.stringify(sorted));
}

function upsertInMemory(rows: KeyboardShortcut[], entry: KeyboardShortcut): KeyboardShortcut[] {
  const lower = entry.key.toLowerCase();
  const idx = rows.findIndex((item) => item.key.toLowerCase() === lower);
  if (idx >= 0) {
    const next = [...rows];
    next[idx] = { key: entry.key, value: entry.value };
    return next;
  }
  return [...rows, { key: entry.key, value: entry.value }];
}

function parseImportSource(source: string): KeyboardShortcut[] {
  const cleanSource = source.replace(/^[\uFEFF \t\r\n]+/, '');
  if (!cleanSource) {
    throw new Error('الملف فارغ.');
  }

  if (!cleanSource.startsWith('{') && !cleanSource.startsWith('[')) {
    return parseCsvShortcuts(cleanSource);
  }

  let root: unknown;
  try {
    root = JSON.parse(cleanSource);
  } catch {
    throw new Error('محتوى JSON غير صالح.');
  }

  let rawArray: unknown[];
  if (Array.isArray(root)) {
    rawArray = root;
  } else if (typeof root === 'object' && root !== null) {
    const obj = root as Record<string, unknown>;
    const format = typeof obj.format === 'string' ? obj.format : '';
    if (format && format !== 'prince-anas-shortcuts') {
      throw new Error('صيغة ملف JSON غير معروفة.');
    }
    const version = obj.version === undefined ? 1 : Number(obj.version);
    if (version !== 1) {
      throw new Error('إصدار ملف JSON غير مدعوم.');
    }
    if (!Array.isArray(obj.shortcuts)) {
      throw new Error('ملف JSON لا يحتوي قائمة shortcuts.');
    }
    rawArray = obj.shortcuts;
  } else {
    throw new Error('محتوى JSON غير صالح.');
  }

  if (rawArray.length > MAX_ENTRIES) {
    throw new Error('الملف يحتوي عدداً كبيراً من الاختصارات.');
  }

  const entries: KeyboardShortcut[] = [];
  for (const item of rawArray) {
    if (typeof item !== 'object' || item === null) continue;
    const record = item as Record<string, unknown>;
    const key =
      typeof record.key === 'string'
        ? record.key
        : typeof record.trigger === 'string'
          ? record.trigger
          : '';
    const value =
      typeof record.value === 'string'
        ? record.value
        : typeof record.expansion === 'string'
          ? record.expansion
          : '';
    if (key.trim() && value.trim()) {
      entries.push({ key, value });
    }
  }
  return entries;
}

export const autotextRepository = {
  getAll(): KeyboardShortcut[] {
    return readRows();
  },

  findExpansion(key: string): string | null {
    const cleanKey = key.trim();
    if (!cleanKey || cleanKey.length > MAX_KEY_LENGTH) return null;
    const lower = cleanKey.toLowerCase();
    const match = readRows().find((item) => item.key.toLowerCase() === lower);
    return match && match.value.length > 0 ? match.value : null;
  },

  save(key: string, value: string, previousKey?: string | null): KeyboardShortcut[] {
    const cleanKey = key.trim();
    if (!cleanKey) {
      throw new Error('اكتب اختصاراً قبل الحفظ.');
    }
    if (cleanKey.length > MAX_KEY_LENGTH) {
      throw new Error('الاختصار أطول من الحد المسموح.');
    }
    if (!value.trim()) {
      throw new Error('اكتب النص الكامل قبل الحفظ.');
    }
    if (value.length > MAX_VALUE_LENGTH) {
      throw new Error('النص أطول من الحد المسموح.');
    }

    let rows = readRows();
    if (previousKey && previousKey.trim().toLowerCase() !== cleanKey.toLowerCase()) {
      const prevLower = previousKey.trim().toLowerCase();
      rows = rows.filter((item) => item.key.toLowerCase() !== prevLower);
    }
    rows = upsertInMemory(rows, { key: cleanKey, value });
    writeRows(rows);
    return readRows();
  },

  delete(key: string): KeyboardShortcut[] {
    const cleanKey = key.trim();
    if (!cleanKey) return readRows();
    const lower = cleanKey.toLowerCase();
    const rows = readRows().filter((item) => item.key.toLowerCase() !== lower);
    writeRows(rows);
    return readRows();
  },

  async importFile(file: File): Promise<{ count: number; entries: KeyboardShortcut[] }> {
    if (file.size > MAX_IMPORT_BYTES) {
      throw new Error('حجم الملف يتجاوز 2 ميغابايت.');
    }
    const text = await file.text();
    const parsed = parseImportSource(text);
    const normalized = normalizeShortcuts(parsed);

    let rows = readRows();
    for (const entry of normalized) {
      rows = upsertInMemory(rows, entry);
    }
    writeRows(rows);
    return { count: normalized.length, entries: readRows() };
  },

  exportJson(): string {
    const shortcuts = readRows();
    const payload = {
      format: 'prince-anas-shortcuts',
      version: 1,
      shortcuts: shortcuts.map(({ key, value }) => ({ key, value })),
    };
    return `${JSON.stringify(payload, null, 2)}\n`;
  },

  exportCsv(): string {
    return encodeCsvShortcuts(readRows());
  },
};
