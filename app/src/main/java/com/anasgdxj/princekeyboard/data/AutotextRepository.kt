package com.anasgdxj.princekeyboard.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import java.io.File

data class KeyboardShortcut(val key: String, val value: String)

/**
 * Keeps the historic database filename, table and columns for compatibility.
 * The repository never reads or writes outside the app-private databases folder.
 */
class AutotextRepository(context: Context) {
    companion object {
        const val DATABASE_NAME = "autotext.db"
        const val TABLE_NAME = "autotext"
        const val MAX_KEY_LENGTH = 128
        const val MAX_VALUE_LENGTH = 4096
    }

    private val appContext = context.applicationContext

    @Synchronized
    fun getAll(): List<KeyboardShortcut> {
        val database = openDatabase()
        return try {
            database.rawQuery(
                "SELECT key, value FROM $TABLE_NAME ORDER BY key COLLATE NOCASE",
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
                "SELECT value FROM $TABLE_NAME WHERE key = ? COLLATE NOCASE ORDER BY _id LIMIT 1",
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
                if (!previousKey.isNullOrBlank() && !previousKey.trim().equals(cleanKey, ignoreCase = true)) {
                    database.delete(TABLE_NAME, "key = ? COLLATE NOCASE", arrayOf(previousKey.trim()))
                }
                val update = ContentValues().apply { put("value", value) }
                val changed = database.update(
                    TABLE_NAME,
                    update,
                    "key = ? COLLATE NOCASE",
                    arrayOf(cleanKey)
                )
                if (changed == 0) {
                    val insert = ContentValues().apply {
                        put("key", cleanKey)
                        put("value", value)
                    }
                    database.insertOrThrow(TABLE_NAME, null, insert)
                }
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

    private fun openDatabase(): SQLiteDatabase {
        val file: File = appContext.getDatabasePath(DATABASE_NAME)
        val parent = file.parentFile
        check(parent == null || parent.isDirectory || parent.mkdirs()) {
            "تعذر إنشاء مجلد قاعدة الاختصارات."
        }
        val database = SQLiteDatabase.openOrCreateDatabase(file.absolutePath, null)
        try {
            database.execSQL(
                "CREATE TABLE IF NOT EXISTS $TABLE_NAME (" +
                    "_id INTEGER PRIMARY KEY AUTOINCREMENT, key TEXT, value TEXT)"
            )
            return database
        } catch (error: Throwable) {
            database.close()
            throw error
        }
    }
}
