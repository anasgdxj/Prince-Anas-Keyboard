package com.anasgdxj.princekeyboard.data

import android.content.Context
import android.content.SharedPreferences
import android.database.sqlite.SQLiteDatabase
import java.io.File
import org.json.JSONArray
import org.json.JSONObject
import java.text.Collator
import java.util.Locale

class AutotextRepository(context: Context) {
    private val appContext = context.applicationContext
    private val prefs: SharedPreferences =
        appContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val collator: Collator = Collator.getInstance(Locale.getDefault()).apply {
        strength = Collator.SECONDARY
    }

    init {
        migrateLegacyAutotextDatabase()
    }

    /** Imports the original LatinIME autotext.db once, without modifying or deleting it. */
    private fun migrateLegacyAutotextDatabase() {
        if (prefs.contains(STORAGE_KEY)) return
        val databaseFile: File = prefsDatabaseContext().getDatabasePath(LEGACY_DATABASE_NAME)
        if (!databaseFile.isFile || databaseFile.length() <= 0L) return

        val imported = mutableListOf<KeyboardShortcut>()
        try {
            SQLiteDatabase.openDatabase(
                databaseFile.absolutePath,
                null,
                SQLiteDatabase.OPEN_READONLY,
            ).use { database ->
                val tableExists = database.rawQuery(
                    "SELECT 1 FROM sqlite_master WHERE type = 'table' AND name = ? LIMIT 1",
                    arrayOf(LEGACY_TABLE_NAME),
                ).use { it.moveToFirst() }
                if (!tableExists) return

                database.rawQuery(
                    "SELECT key, value FROM $LEGACY_TABLE_NAME ORDER BY key COLLATE NOCASE LIMIT ?",
                    arrayOf(ShortcutFileCodec.MAX_ENTRIES.toString()),
                ).use { cursor ->
                    while (cursor.moveToNext()) {
                        val key = cursor.getString(0)?.trim().orEmpty()
                        val value = cursor.getString(1).orEmpty()
                        if (key.isNotEmpty() && value.isNotBlank() &&
                            key.length <= ShortcutFileCodec.MAX_KEY_LENGTH &&
                            value.length <= ShortcutFileCodec.MAX_VALUE_LENGTH
                        ) {
                            imported.add(KeyboardShortcut(key, value))
                        }
                    }
                }
            }
        } catch (_: Exception) {
            // Keep the legacy database untouched; a later app start can retry migration.
            return
        }

        if (imported.isNotEmpty()) {
            try {
                writeRows(ShortcutFileCodec.normalizeShortcuts(imported))
            } catch (_: Exception) {
                // Invalid legacy rows must never prevent the keyboard from starting.
            }
        }
    }

    private fun prefsDatabaseContext(): Context = appContext

    private fun readRows(): List<KeyboardShortcut> {
        return try {
            val raw = prefs.getString(STORAGE_KEY, null) ?: return emptyList()
            val array = JSONArray(raw)
            val result = mutableListOf<KeyboardShortcut>()
            for (i in 0 until array.length()) {
                val obj = array.optJSONObject(i) ?: continue
                val key = obj.optString("key", "")
                val value = obj.optString("value", "")
                if (key.isNotBlank()) {
                    result.add(KeyboardShortcut(key = key, value = value))
                }
            }
            result.sortedWith { a, b -> collator.compare(a.key, b.key) }
        } catch (_: Exception) {
            emptyList()
        }
    }

    private fun writeRows(rows: List<KeyboardShortcut>) {
        if (rows.size > ShortcutFileCodec.MAX_ENTRIES) {
            throw IllegalArgumentException("لا يمكن حفظ أكثر من ${ShortcutFileCodec.MAX_ENTRIES} اختصار.")
        }
        val sorted = rows.sortedWith { a, b -> collator.compare(a.key, b.key) }
        val array = JSONArray()
        for (row in sorted) {
            val obj = JSONObject().apply {
                put("key", row.key)
                put("value", row.value)
            }
            array.put(obj)
        }
        prefs.edit().putString(STORAGE_KEY, array.toString()).apply()
    }

    private fun upsertInMemory(
        rows: List<KeyboardShortcut>,
        entry: KeyboardShortcut,
    ): List<KeyboardShortcut> {
        val lower = entry.key.lowercase()
        val idx = rows.indexOfFirst { it.key.lowercase() == lower }
        return if (idx >= 0) {
            rows.toMutableList().apply { this[idx] = entry }
        } else {
            rows + entry
        }
    }

    private fun parseImportSource(source: String): List<KeyboardShortcut> {
        val cleanSource = source.trimStart('\uFEFF', ' ', '\t', '\r', '\n')
        if (cleanSource.isEmpty()) {
            throw IllegalArgumentException("الملف فارغ.")
        }
        if (!cleanSource.startsWith('{') && !cleanSource.startsWith('[')) {
            return ShortcutFileCodec.parseCsvShortcuts(cleanSource)
        }

        val rawArray: JSONArray = try {
            if (cleanSource.startsWith('[')) {
                JSONArray(cleanSource)
            } else {
                val root = JSONObject(cleanSource)
                val format = root.optString("format", "")
                if (format.isNotEmpty() && format != FORMAT_NAME) {
                    throw IllegalArgumentException("صيغة ملف JSON غير معروفة.")
                }
                val version = if (root.has("version")) root.optInt("version", 1) else 1
                if (version != 1) {
                    throw IllegalArgumentException("إصدار ملف JSON غير مدعوم.")
                }
                root.optJSONArray("shortcuts")
                    ?: throw IllegalArgumentException("ملف JSON لا يحتوي قائمة shortcuts.")
            }
        } catch (e: IllegalArgumentException) {
            throw e
        } catch (_: Exception) {
            throw IllegalArgumentException("محتوى JSON غير صالح.")
        }

        if (rawArray.length() > ShortcutFileCodec.MAX_ENTRIES) {
            throw IllegalArgumentException("الملف يحتوي عدداً كبيراً من الاختصارات.")
        }

        val entries = mutableListOf<KeyboardShortcut>()
        for (i in 0 until rawArray.length()) {
            val record = rawArray.optJSONObject(i) ?: continue
            val key = when {
                record.has("key") -> record.optString("key", "")
                record.has("trigger") -> record.optString("trigger", "")
                else -> ""
            }
            val value = when {
                record.has("value") -> record.optString("value", "")
                record.has("expansion") -> record.optString("expansion", "")
                else -> ""
            }
            if (key.isNotBlank() && value.isNotBlank()) {
                entries.add(KeyboardShortcut(key = key, value = value))
            }
        }
        return entries
    }

    fun getAll(): List<KeyboardShortcut> = readRows()

    fun findExpansion(key: String): String? {
        val cleanKey = key.trim()
        if (cleanKey.isEmpty() || cleanKey.length > ShortcutFileCodec.MAX_KEY_LENGTH) return null
        val lower = cleanKey.lowercase()
        val match = readRows().firstOrNull { it.key.lowercase() == lower }
        return match?.value?.takeIf { it.isNotEmpty() }
    }

    fun save(
        key: String,
        value: String,
        previousKey: String? = null,
    ): List<KeyboardShortcut> {
        val cleanKey = key.trim()
        if (cleanKey.isEmpty()) {
            throw IllegalArgumentException("اكتب اختصاراً قبل الحفظ.")
        }
        if (cleanKey.length > ShortcutFileCodec.MAX_KEY_LENGTH) {
            throw IllegalArgumentException("الاختصار أطول من الحد المسموح.")
        }
        if (value.isBlank()) {
            throw IllegalArgumentException("اكتب النص الكامل قبل الحفظ.")
        }
        if (value.length > ShortcutFileCodec.MAX_VALUE_LENGTH) {
            throw IllegalArgumentException("النص أطول من الحد المسموح.")
        }

        var rows = readRows()
        if (!previousKey.isNullOrBlank() &&
            !previousKey.trim().equals(cleanKey, ignoreCase = true)
        ) {
            val prevLower = previousKey.trim().lowercase()
            rows = rows.filterNot { it.key.lowercase() == prevLower }
        }
        rows = upsertInMemory(rows, KeyboardShortcut(key = cleanKey, value = value))
        writeRows(rows)
        return readRows()
    }

    fun delete(key: String): List<KeyboardShortcut> {
        val cleanKey = key.trim()
        if (cleanKey.isEmpty()) return readRows()
        val lower = cleanKey.lowercase()
        val rows = readRows().filterNot { it.key.lowercase() == lower }
        writeRows(rows)
        return readRows()
    }

    fun replaceAll(shortcuts: List<KeyboardShortcut>): List<KeyboardShortcut> {
        if (shortcuts.size > ShortcutFileCodec.MAX_ENTRIES) {
            throw IllegalArgumentException("النسخة الاحتياطية تحتوي عدداً كبيراً من الاختصارات.")
        }

        val normalized = LinkedHashMap<String, KeyboardShortcut>()
        for (shortcut in shortcuts) {
            val key = shortcut.key.trim()
            val value = shortcut.value
            if (key.isEmpty() || value.isBlank()) {
                throw IllegalArgumentException("تحتوي النسخة الاحتياطية اختصاراً أو نصاً فارغاً.")
            }
            if (key.length > ShortcutFileCodec.MAX_KEY_LENGTH) {
                throw IllegalArgumentException("يوجد اختصار يتجاوز 128 حرفاً.")
            }
            if (value.length > ShortcutFileCodec.MAX_VALUE_LENGTH) {
                throw IllegalArgumentException("يوجد نص يتجاوز 4096 حرفاً.")
            }
            normalized[key.lowercase()] = KeyboardShortcut(key, value)
        }

        writeRows(normalized.values.toList())
        return readRows()
    }

    fun importText(text: String, byteSize: Long): Pair<Int, List<KeyboardShortcut>> {
        if (byteSize > ShortcutFileCodec.MAX_IMPORT_BYTES) {
            throw IllegalArgumentException("حجم الملف يتجاوز 2 ميغابايت.")
        }
        val parsed = parseImportSource(text)
        val normalized = ShortcutFileCodec.normalizeShortcuts(parsed)
        var rows = readRows()
        for (entry in normalized) {
            rows = upsertInMemory(rows, entry)
        }
        writeRows(rows)
        return normalized.size to readRows()
    }

    fun exportJson(): String {
        val shortcuts = readRows()
        val array = JSONArray()
        for (shortcut in shortcuts) {
            array.put(
                JSONObject().apply {
                    put("key", shortcut.key)
                    put("value", shortcut.value)
                },
            )
        }
        val payload = JSONObject().apply {
            put("format", FORMAT_NAME)
            put("version", 1)
            put("shortcuts", array)
        }
        return payload.toString(2) + "\n"
    }

    fun exportCsv(): String = ShortcutFileCodec.encodeCsvShortcuts(readRows())

    companion object {
        private const val PREFS_NAME = "prince_anas_autotext_prefs"
        private const val STORAGE_KEY = "autotext.db::autotext"
        private const val LEGACY_DATABASE_NAME = "autotext.db"
        private const val LEGACY_TABLE_NAME = "autotext"
        private const val FORMAT_NAME = "prince-anas-shortcuts"
    }
}
