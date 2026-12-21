package com.anasgdxj.princekeyboard.data

import android.content.ContentValues
import android.content.Context
import android.database.sqlite.SQLiteDatabase
import java.io.Closeable

/**
 * Backward-compatible access to the original LatinIME Clipboard1.db / notes(note) store.
 * No clipboard text is collected unless the user enables history in keyboard settings.
 */
class ClipboardHistoryRepository(context: Context) : Closeable {
    private val database: SQLiteDatabase =
        context.applicationContext.openOrCreateDatabase(DATABASE_NAME, Context.MODE_PRIVATE, null)

    init {
        database.execSQL("CREATE TABLE IF NOT EXISTS $TABLE_NAME (note TEXT)")
    }

    @Synchronized
    fun add(text: String): Boolean {
        val normalized = text.trim()
        if (normalized.isEmpty() || normalized.length > MAX_TEXT_LENGTH) return false

        return try {
            database.beginTransaction()
            database.delete(TABLE_NAME, "note = ?", arrayOf(normalized))
            val values = ContentValues().apply { put("note", normalized) }
            database.insertOrThrow(TABLE_NAME, null, values)
            database.delete(
                TABLE_NAME,
                "rowid NOT IN (SELECT rowid FROM $TABLE_NAME ORDER BY rowid DESC LIMIT ?)",
                arrayOf(MAX_STORED_ITEMS.toString()),
            )
            database.setTransactionSuccessful()
            true
        } catch (_: Exception) {
            false
        } finally {
            if (database.inTransaction()) database.endTransaction()
        }
    }

    @Synchronized
    fun getRecent(limit: Int = DEFAULT_LIMIT): List<ClipboardHistoryEntry> {
        val safeLimit = limit.coerceIn(1, MAX_LIMIT)
        return try {
            database.rawQuery(
                "SELECT rowid, note FROM $TABLE_NAME ORDER BY rowid DESC LIMIT ?",
                arrayOf(safeLimit.toString()),
            ).use { cursor ->
                buildList {
                    while (cursor.moveToNext()) {
                        val note = cursor.getString(1) ?: continue
                        if (note.isNotBlank()) {
                            add(ClipboardHistoryEntry(id = cursor.getLong(0), text = note))
                        }
                    }
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    @Synchronized
    fun delete(entryId: Long): Boolean =
        try {
            database.delete(TABLE_NAME, "rowid = ?", arrayOf(entryId.toString())) > 0
        } catch (_: Exception) {
            false
        }

    @Synchronized
    fun clear() {
        try {
            database.delete(TABLE_NAME, null, null)
        } catch (_: Exception) {
            // Keep the keyboard available if storage is unavailable.
        }
    }

    override fun close() {
        if (database.isOpen) database.close()
    }

    companion object {
        const val DATABASE_NAME = "Clipboard1.db"
        const val MAX_TEXT_LENGTH = 10_000
        const val DEFAULT_LIMIT = 40
        const val MAX_LIMIT = 100
        const val MAX_STORED_ITEMS = 100
        private const val TABLE_NAME = "notes"
    }
}
