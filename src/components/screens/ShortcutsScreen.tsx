import { useRef, useState } from 'react';
import { ArrowRight, Download, Pencil, Plus, Trash2, Upload, X } from 'lucide-react';
import { autotextRepository } from '../../data/autotextRepository';
import type { KeyboardShortcut } from '../../types';

interface ShortcutsScreenProps {
  onBack: () => void;
  onNotify: (message: string, tone?: 'neutral' | 'error') => void;
}

function downloadBlob(content: string, filename: string, mimeType: string) {
  const blob = new Blob([content], { type: mimeType });
  const url = URL.createObjectURL(blob);
  const anchor = document.createElement('a');
  anchor.href = url;
  anchor.download = filename;
  document.body.appendChild(anchor);
  anchor.click();
  anchor.remove();
  URL.revokeObjectURL(url);
}

export function ShortcutsScreen({ onBack, onNotify }: ShortcutsScreenProps) {
  const [entries, setEntries] = useState<KeyboardShortcut[]>(() => autotextRepository.getAll());
  const [editorOpen, setEditorOpen] = useState(false);
  const [editingKey, setEditingKey] = useState<string | null>(null);
  const [keyInput, setKeyInput] = useState('');
  const [valueInput, setValueInput] = useState('');
  const [formError, setFormError] = useState<string | null>(null);
  const fileInputRef = useRef<HTMLInputElement | null>(null);

  const openEditor = (entry: KeyboardShortcut | null) => {
    setEditingKey(entry?.key ?? null);
    setKeyInput(entry?.key ?? '');
    setValueInput(entry?.value ?? '');
    setFormError(null);
    setEditorOpen(true);
  };

  const handleSave = (event: React.FormEvent) => {
    event.preventDefault();
    try {
      const updated = autotextRepository.save(keyInput, valueInput, editingKey);
      setEntries(updated);
      setEditorOpen(false);
      onNotify('تم حفظ الاختصار.');
    } catch (error) {
      setFormError(error instanceof Error ? error.message : 'تعذر حفظ الاختصار.');
    }
  };

  const handleDelete = (key: string) => {
    const updated = autotextRepository.delete(key);
    setEntries(updated);
    onNotify('تم حذف الاختصار.');
  };

  const handleImportFile = async (event: React.ChangeEvent<HTMLInputElement>) => {
    const file = event.target.files?.[0];
    event.target.value = '';
    if (!file) return;
    try {
      const result = await autotextRepository.importFile(file);
      setEntries(result.entries);
      onNotify(`تم استيراد ${result.count} اختصاراً.`);
    } catch (error) {
      onNotify(error instanceof Error ? error.message : 'تعذر استيراد الملف.', 'error');
    }
  };

  const handleExportJson = () => {
    downloadBlob(
      autotextRepository.exportJson(),
      'prince-anas-shortcuts.json',
      'application/json;charset=utf-8',
    );
    onNotify('تم تصدير ملف JSON.');
  };

  const handleExportCsv = () => {
    downloadBlob(
      autotextRepository.exportCsv(),
      'prince-anas-shortcuts.csv',
      'text/csv;charset=utf-8',
    );
    onNotify('تم تصدير ملف CSV.');
  };

  return (
    <div className="flex flex-col gap-4 prince-enter">
      <div className="flex items-center justify-between gap-3 pb-1">
        <button
          type="button"
          onClick={onBack}
          className="inline-flex min-h-[44px] items-center gap-1.5 rounded-xl px-2 text-sm font-semibold text-gold transition-colors hover:bg-panel"
        >
          <ArrowRight className="h-4 w-4" />
          <span>رجوع</span>
        </button>
        <h1 className="text-xl font-bold text-ivory">اختصارات النصوص</h1>
        <span className="w-16" aria-hidden="true" />
      </div>

      <p className="text-sm leading-relaxed text-muted">
        اكتب اختصاراً قصيراً ونصاً كاملاً؛ عند كتابة الاختصار ثم المسافة يستبدله الكيبورد بالنص
        المحفوظ.
      </p>

      <button
        type="button"
        onClick={() => openEditor(null)}
        className="flex min-h-[48px] w-full items-center justify-center gap-2 rounded-2xl bg-gold px-5 text-sm font-bold text-night transition-colors hover:bg-gold-hover active:scale-[0.99]"
      >
        <Plus className="h-4 w-4" />
        <span>إضافة اختصار</span>
      </button>

      <input
        ref={fileInputRef}
        type="file"
        accept=".json,.csv,.txt,application/json,text/csv,text/plain"
        onChange={handleImportFile}
        className="hidden"
      />

      <div className="grid grid-cols-3 gap-2">
        <button
          type="button"
          onClick={() => fileInputRef.current?.click()}
          className="flex min-h-[44px] items-center justify-center gap-1.5 rounded-xl border border-edge bg-panel px-3 text-xs font-semibold text-gold transition-colors hover:bg-raised"
        >
          <Upload className="h-3.5 w-3.5" />
          <span>استيراد</span>
        </button>
        <button
          type="button"
          onClick={handleExportJson}
          className="flex min-h-[44px] items-center justify-center gap-1.5 rounded-xl border border-edge bg-panel px-3 text-xs font-semibold text-gold transition-colors hover:bg-raised"
        >
          <Download className="h-3.5 w-3.5" />
          <span>JSON</span>
        </button>
        <button
          type="button"
          onClick={handleExportCsv}
          className="flex min-h-[44px] items-center justify-center gap-1.5 rounded-xl border border-edge bg-panel px-3 text-xs font-semibold text-gold transition-colors hover:bg-raised"
        >
          <Download className="h-3.5 w-3.5" />
          <span>CSV</span>
        </button>
      </div>

      {entries.length === 0 ? (
        <div className="mt-4 rounded-2xl border border-dashed border-edge bg-panel/60 px-6 py-10 text-center text-sm text-muted">
          لا توجد اختصارات محفوظة حتى الآن.
        </div>
      ) : (
        <div className="flex flex-col gap-2.5">
          {entries.map((entry) => (
            <div
              key={entry.key}
              className="rounded-2xl border border-edge bg-panel px-4 py-3.5"
            >
              <p className="font-mono text-sm font-bold text-gold">{entry.key}</p>
              <p className="mt-1 whitespace-pre-wrap text-sm leading-relaxed text-ivory">
                {entry.value}
              </p>
              <div className="mt-2.5 flex items-center justify-end gap-2">
                <button
                  type="button"
                  onClick={() => openEditor(entry)}
                  className="inline-flex min-h-[38px] items-center gap-1.5 rounded-lg px-3 text-xs font-semibold text-gold transition-colors hover:bg-raised"
                >
                  <Pencil className="h-3.5 w-3.5" />
                  <span>تعديل</span>
                </button>
                <button
                  type="button"
                  onClick={() => handleDelete(entry.key)}
                  className="inline-flex min-h-[38px] items-center gap-1.5 rounded-lg px-3 text-xs font-semibold text-danger transition-colors hover:bg-raised"
                >
                  <Trash2 className="h-3.5 w-3.5" />
                  <span>حذف</span>
                </button>
              </div>
            </div>
          ))}
        </div>
      )}

      {editorOpen && (
        <div
          className="fixed inset-0 z-50 flex items-center justify-center bg-black/70 p-4 backdrop-blur-sm"
          role="dialog"
          aria-modal="true"
          aria-labelledby="shortcut-dialog-title"
        >
          <form
            onSubmit={handleSave}
            className="w-full max-w-md rounded-2xl border border-edge bg-panel p-5 shadow-2xl prince-enter"
          >
            <div className="flex items-center justify-between gap-3">
              <h2 id="shortcut-dialog-title" className="text-lg font-bold text-ivory">
                {editingKey ? 'تعديل الاختصار' : 'اختصار جديد'}
              </h2>
              <button
                type="button"
                onClick={() => setEditorOpen(false)}
                aria-label="إغلاق"
                className="flex h-9 w-9 items-center justify-center rounded-lg text-muted hover:bg-raised hover:text-ivory"
              >
                <X className="h-4 w-4" />
              </button>
            </div>

            <div className="mt-4 flex flex-col gap-3">
              <div>
                <label htmlFor="shortcut-key" className="mb-1.5 block text-xs font-medium text-muted">
                  الاختصار
                </label>
                <input
                  id="shortcut-key"
                  type="text"
                  value={keyInput}
                  onChange={(e) => {
                    setKeyInput(e.target.value);
                    setFormError(null);
                  }}
                  maxLength={128}
                  placeholder="مثال: س"
                  autoFocus
                  className="w-full rounded-xl border border-edge bg-night px-3.5 py-2.5 text-sm text-ivory placeholder:text-muted/60 focus:border-gold focus:outline-none"
                />
              </div>

              <div>
                <label htmlFor="shortcut-value" className="mb-1.5 block text-xs font-medium text-muted">
                  النص الكامل
                </label>
                <textarea
                  id="shortcut-value"
                  value={valueInput}
                  onChange={(e) => {
                    setValueInput(e.target.value);
                    setFormError(null);
                  }}
                  maxLength={4096}
                  rows={3}
                  placeholder="مثال: السلام عليكم ورحمة الله وبركاته"
                  className="w-full resize-none rounded-xl border border-edge bg-night px-3.5 py-2.5 text-sm text-ivory placeholder:text-muted/60 focus:border-gold focus:outline-none"
                />
              </div>

              {formError && <p className="text-xs text-danger">{formError}</p>}
            </div>

            <div className="mt-5 flex items-center justify-end gap-2">
              <button
                type="button"
                onClick={() => setEditorOpen(false)}
                className="min-h-[42px] rounded-xl px-4 text-sm font-medium text-muted transition-colors hover:bg-raised hover:text-ivory"
              >
                إلغاء
              </button>
              <button
                type="submit"
                className="min-h-[42px] rounded-xl bg-gold px-5 text-sm font-bold text-night transition-colors hover:bg-gold-hover"
              >
                حفظ
              </button>
            </div>
          </form>
        </div>
      )}
    </div>
  );
}
