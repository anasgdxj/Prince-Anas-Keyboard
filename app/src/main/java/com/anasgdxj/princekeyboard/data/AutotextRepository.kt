package com.anasgdxj.princekeyboard.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import org.json.JSONArray
import org.json.JSONObject
import org.json.JSONTokener
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.IOException
import java.io.InputStream

data class KeyboardShortcut(val key: String, val value: String)

/**
 * Accesses the historic LatinIME database filename and schema.
 * Imports merge by key and never delete shortcuts absent from the imported file.
 */
class AutotextRepository(context: Context) {
    companion object {
        const val DATABASE_NAME = "autotext.db"
        const val TABLE_NAME = "autotext"
        const val MAX_KEY_LENGTH = 128
        const val MAX_VALUE_LENGTH = 4096
        const val MAX_IMPORT_BYTES = 2 * 1024 * 1024
    }

    private val appContext = context.applicationContext

    @Synchronized
    fun getAll(): List<KeyboardShortcut> {
        val database = openDatabase()
        return try {
            database.rawQuery(
                "SELECT key, value FROM " + TABLE_NAME + " ORDER BY key COLLATE NOCASE",
                null
            ).use { cursor ->
                buildList(cursor.count) {
                    while (cursor.moveToNext()) {
                        val key = cursor.getString(0).orEmpty()
                        val value = cursor.getString(1).orEmpty()
                        if (key.isNotBlank()) add(KeyboardShortcut(key, value))
                    }
                }
            }
        } finally {
            database.close()
        }
    }

    @Synchronized
    fun findExpansion(key: String): String? {
        val cleanKey = key.trim()
        if (cleanKey.isEmpty() || cleanKey.length > MAX_KEY_LENGTH) return null
        val database = openDatabase()
        return try {
            database.rawQuery(
                "SELECT value FROM " + TABLE_NAME +
                    " WHERE key = ? COLLATE NOCASE ORDER BY _id LIMIT 1",
                arrayOf(cleanKey)
            ).use { cursor ->
                if (cursor.moveToFirst()) cursor.getString(0)?.takeIf(String::isNotEmpty) else null
            }
        } finally {
            database.close()
        }
    }

    @Synchronized
    fun save(key: String, value: String, previousKey: String? = null) {
        val cleanKey = key.trim()
        require(cleanKey.isNotEmpty()) { "اكتب اختصاراً قبل الحفظ." }
        require(cleanKey.length <= MAX_KEY_LENGTH) { "الاختصار أطول من الحد المسموح." }
        require(value.isNotBlank()) { "اكتب النص الكامل قبل الحفظ." }
        require(value.length <= MAX_VALUE_LENGTH) { "النص أطول من الحد المسموح." }

        val database = openDatabase()
        try {
            database.beginTransaction()
            try {
                if (!previousKey.isNullOrBlank() &&
                    !previousKey.trim().equals(cleanKey, ignoreCase = true)
                ) {
                    database.delete(TABLE_NAME, "key = ? COLLATE NOCASE", arrayOf(previousKey.trim()))
                }
                upsert(database, KeyboardShortcut(cleanKey, value))
                database.setTransactionSuccessful()
            } finally {
                database.endTransaction()
            }
        } finally {
            database.close()
        }
    }

    @Synchronized
    fun delete(key: String): Int {
        if (key.isBlank()) return 0
        val database = openDatabase()
        return try {
            database.delete(TABLE_NAME, "key = ? COLLATE NOCASE", arrayOf(key.trim()))
        } finally {
            database.close()
        }
    }

    @Synchronized
    fun importFrom(input: InputStream): Int {
        val source = readBoundedUtf8(input)
        val entries = parseImport(source)
        val normalized = ShortcutFileCodec.normalize(entries)

        val database = openDatabase()
        try {
            database.beginTransaction()
            try {
                normalized.forEach { upsert(database, it) }
                database.setTransactionSuccessful()
            } finally {
                database.endTransaction()
            }
        } finally {
            database.close()
        }
        return normalized.size
    }

    @Synchronized
    fun exportJson(): String {
        val shortcuts = getAll()
        val root = JSONObject()
            .put("format", "prince-anas-shortcuts")
            .put("version", 1)
            .put("shortcuts", JSONArray().apply {
                shortcuts.forEach { shortcut ->
                    put(JSONObject().put("key", shortcut.key).put("value", shortcut.value))
                }
            })
        return root.toString(2) + "\n"
    }

    @Synchronized
    fun exportCsv(): String = ShortcutFileCodec.encodeCsv(getAll())

    private fun parseImport(source: String): List<KeyboardShortcut> {
        val cleanSource = source.trimStart('\uFEFF', ' ', '\t', '\r', '\n')
        require(cleanSource.isNotEmpty()) { "الملف فارغ." }
        if (!cleanSource.startsWith("{") && !cleanSource.startsWith("[")) {
            return ShortcutFileCodec.parseCsv(cleanSource)
        }

        val root = JSONTokener(cleanSource).nextValue()
        val array = when (root) {
            is JSONArray -> root
            is JSONObject -> {
                val format = root.optString("format", "")
                require(format.isEmpty() || format == "prince-anas-shortcuts") {
                    "صيغة ملف JSON غير معروفة."
                }
                require(root.optInt("version", 1) == 1) { "إصدار ملف JSON غير مدعوم." }
                root.optJSONArray("shortcuts")
                    ?: throw IOException("ملف JSON لا يحتوي قائمة shortcuts.")
            }
            else -> throw IOException("محتوى JSON غير صالح.")
        }

        require(array.length() <= ShortcutFileCodec.MAX_ENTRIES) {
            "الملف يحتوي عدداً كبيراً من الاختصارات."
        }
        val entries = ArrayList<KeyboardShortcut>(array.length())
        for (index in 0 until array.length()) {
            val item = array.optJSONObject(index) ?: continue
            val key = item.optString("key", item.optString("trigger", ""))
            val value = item.optString("value", item.optString("expansion", ""))
            if (key.isNotBlank() && value.isNotBlank()) {
                entries.add(KeyboardShortcut(key, value))
            }
        }
        return entries
    }

    private fun readBoundedUtf8(input: InputStream): String {
        val output = ByteArrayOutputStream()
        val buffer = ByteArray(8192)
        var total = 0
        input.use { stream ->
            while (true) {
                val count = stream.read(buffer)
                if (count < 0) break
                total += count
                if (total > MAX_IMPORT_BYTES) {
                    throw IOException("حجم الملف يتجاوز 2 ميغابايت.")
                }
                output.write(buffer, 0, count)
            }
        }
        return output.toByteArray().toString(Charsets.UTF_8).removePrefix("\uFEFF")
    }

    private fun upsert(database: SQLiteDatabase, shortcut: KeyboardShortcut) {
        val update = ContentValues().apply { put("value", shortcut.value) }
        val changed = database.update(
            TABLE_NAME,
            update,
            "key = ? COLLATE NOCASE",
            arrayOf(shortcut.key)
        )
        if (changed == 0) {
            val insert = ContentValues().apply {
                put("key", shortcut.key)
                put("value", shortcut.value)
            }
            database.insertOrThrow(TABLE_NAME, null, insert)
        }
    }

    private fun openDatabase(): SQLiteDatabase {
        val file: File = appContext.getDatabasePath(DATABASE_NAME)
        val parent = file.parentFile
        check(parent == null || parent.isDirectory || parent.mkdirs()) {
            "تعذر إنشاء مجلد قاعدة الاختصارات."
        }
        val database = SQLiteDatabase.openOrCreateDatabase(file.absolutePath, null)
        try {
            database.execSQL(
                "CREATE TABLE IF NOT EXISTS " + TABLE_NAME + " (" +
                    "_id INTEGER PRIMARY KEY AUTOINCREMENT, key TEXT, value TEXT)"
            )
            return database
        } catch (error: Throwable) {
            database.close()
            throw error
        }
    }
}
