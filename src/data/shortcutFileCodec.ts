import type { KeyboardShortcut } from '../types';

export const MAX_ENTRIES = 5000;
export const MAX_KEY_LENGTH = 128;
export const MAX_VALUE_LENGTH = 4096;
export const MAX_IMPORT_BYTES = 2 * 1024 * 1024;

function stripBom(source: string): string {
  return source.startsWith('\uFEFF') ? source.slice(1) : source;
}

function isHeader(first: string, second: string): boolean {
  const key = first.trim().toLowerCase();
  const value = second.trim().toLowerCase();
  return (
    (key === 'key' || key === 'shortcut' || key === 'trigger') &&
    (value === 'value' || value === 'expansion' || value === 'text')
  );
}

function parseRows(source: string): string[][] {
  const rows: string[][] = [];
  let row: string[] = [];
  let cell = '';
  let quoted = false;
  let afterClosingQuote = false;
  let index = 0;

  while (index < source.length) {
    const character = source[index];
    if (quoted) {
      if (character === '"') {
        if (index + 1 < source.length && source[index + 1] === '"') {
          cell += '"';
          index += 1;
        } else {
          quoted = false;
          afterClosingQuote = true;
        }
      } else {
        cell += character;
      }
    } else if (character === '"') {
      if (cell.length > 0 || afterClosingQuote) {
        throw new Error('تنسيق CSV غير صالح: علامة اقتباس غير متوقعة.');
      }
      quoted = true;
    } else if (character === ',') {
      row.push(cell);
      cell = '';
      afterClosingQuote = false;
    } else if (character === '\n' || character === '\r') {
      if (character === '\r' && index + 1 < source.length && source[index + 1] === '\n') {
        index += 1;
      }
      row.push(cell);
      cell = '';
      if (row.some((entry) => entry.length > 0)) {
        rows.push(row);
      }
      row = [];
      afterClosingQuote = false;
    } else {
      if (afterClosingQuote && !/\s/.test(character)) {
        throw new Error('تنسيق CSV غير صالح: بيانات بعد علامة الإغلاق.');
      }
      if (!afterClosingQuote) {
        cell += character;
      }
    }
    index += 1;
  }

  if (quoted) {
    throw new Error('ملف CSV يحتوي اقتباساً غير مكتمل.');
  }

  if (cell.length > 0 || row.length > 0) {
    row.push(cell);
    if (row.some((entry) => entry.length > 0)) {
      rows.push(row);
    }
  }

  return rows;
}

function encodeCell(value: string): string {
  const escaped = value.replaceAll('"', '""');
  if (/[",\r\n]/.test(value)) {
    return `"${escaped}"`;
  }
  return escaped;
}

export function normalizeShortcuts(shortcuts: KeyboardShortcut[]): KeyboardShortcut[] {
  if (shortcuts.length > MAX_ENTRIES) {
    throw new Error('الملف يحتوي عدداً كبيراً من الاختصارات.');
  }

  const entries = new Map<string, KeyboardShortcut>();
  for (const shortcut of shortcuts) {
    const key = shortcut.key.trim();
    const value = shortcut.value.trim();
    if (!key || !value) continue;
    if (key.length > MAX_KEY_LENGTH) {
      throw new Error('يوجد اختصار يتجاوز 128 حرفاً.');
    }
    if (value.length > MAX_VALUE_LENGTH) {
      throw new Error('يوجد نص يتجاوز 4096 حرفاً.');
    }
    entries.set(key.toLowerCase(), { key, value });
  }

  if (entries.size === 0) {
    throw new Error('لم يتم العثور على اختصارات صالحة.');
  }
  if (entries.size > MAX_ENTRIES) {
    throw new Error('الملف يحتوي عدداً كبيراً من الاختصارات.');
  }

  return Array.from(entries.values());
}

export function parseCsvShortcuts(source: string): KeyboardShortcut[] {
  const rows = parseRows(stripBom(source));
  const collected: KeyboardShortcut[] = [];

  rows.forEach((row, index) => {
    if (row.length < 2) return;
    if (index === 0 && isHeader(row[0], row[1])) return;
    const key = row[0].trim();
    const value = row[1].trim();
    if (!key || !value) return;
    if (key.length > MAX_KEY_LENGTH) {
      throw new Error('يوجد اختصار يتجاوز 128 حرفاً.');
    }
    if (value.length > MAX_VALUE_LENGTH) {
      throw new Error('يوجد نص يتجاوز 4096 حرفاً.');
    }
    const existingIndex = collected.findIndex(
      (item) => item.key.toLowerCase() === key.toLowerCase(),
    );
    if (existingIndex >= 0) {
      collected[existingIndex] = { key, value };
    } else {
      collected.push({ key, value });
    }
    if (collected.length > MAX_ENTRIES) {
      throw new Error('الملف يحتوي عدداً كبيراً من الاختصارات.');
    }
  });

  if (collected.length === 0) {
    throw new Error('لم يتم العثور على اختصارات صالحة في ملف CSV.');
  }

  return collected;
}

export function encodeCsvShortcuts(shortcuts: KeyboardShortcut[]): string {
  const lines = ['key,value'];
  for (const shortcut of shortcuts) {
    lines.push(`${encodeCell(shortcut.key)},${encodeCell(shortcut.value)}`);
  }
  return `${lines.join('\r\n')}\r\n`;
}
