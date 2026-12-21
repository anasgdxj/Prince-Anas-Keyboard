package com.anasgdxj.princekeyboard.data

import java.io.ByteArrayOutputStream
import java.io.InputStream

object ShortcutFileCodec {
    const val MAX_ENTRIES = 5000
    const val MAX_KEY_LENGTH = 128
    const val MAX_VALUE_LENGTH = 4096
    const val MAX_IMPORT_BYTES = 2 * 1024 * 1024

    /** Reads a user-selected shortcut file without allocating beyond the import limit. */
    fun readImportBytes(input: InputStream): ByteArray {
        val output = ByteArrayOutputStream()
        val buffer = ByteArray(8 * 1024)
        var totalBytes = 0
        while (true) {
            val count = input.read(buffer)
            if (count < 0) break
            totalBytes += count
            if (totalBytes > MAX_IMPORT_BYTES) {
                throw IllegalArgumentException("حجم ملف الاختصارات يتجاوز 2 ميغابايت.")
            }
            output.write(buffer, 0, count)
        }
        return output.toByteArray()
    }

    private fun stripBom(source: String): String =
        if (source.startsWith('\uFEFF')) source.substring(1) else source

    private fun isHeader(first: String, second: String): Boolean {
        val key = first.trim().lowercase()
        val value = second.trim().lowercase()
        return (key == "key" || key == "shortcut" || key == "trigger") &&
            (value == "value" || value == "expansion" || value == "text")
    }

    private fun parseRows(source: String): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        var row = mutableListOf<String>()
        val cell = StringBuilder()
        var quoted = false
        var afterClosingQuote = false
        var index = 0

        while (index < source.length) {
            val ch = source[index]
            if (quoted) {
                if (ch == '"') {
                    if (index + 1 < source.length && source[index + 1] == '"') {
                        cell.append('"')
                        index += 1
                    } else {
                        quoted = false
                        afterClosingQuote = true
                    }
                } else {
                    cell.append(ch)
                }
            } else if (ch == '"') {
                if (cell.isNotEmpty() || afterClosingQuote) {
                    throw IllegalArgumentException("تنسيق CSV غير صالح: علامة اقتباس غير متوقعة.")
                }
                quoted = true
            } else if (ch == ',') {
                row.add(cell.toString())
                cell.clear()
                afterClosingQuote = false
            } else if (ch == '\n' || ch == '\r') {
                if (ch == '\r' && index + 1 < source.length && source[index + 1] == '\n') {
                    index += 1
                }
                row.add(cell.toString())
                cell.clear()
                if (row.any { it.isNotEmpty() }) {
                    rows.add(row)
                }
                row = mutableListOf()
                afterClosingQuote = false
            } else {
                if (afterClosingQuote && !ch.isWhitespace()) {
                    throw IllegalArgumentException("تنسيق CSV غير صالح: بيانات بعد علامة الإغلاق.")
                }
                if (!afterClosingQuote) {
                    cell.append(ch)
                }
            }
            index += 1
        }

        if (quoted) {
            throw IllegalArgumentException("ملف CSV يحتوي اقتباساً غير مكتمل.")
        }

        if (cell.isNotEmpty() || row.isNotEmpty()) {
            row.add(cell.toString())
            if (row.any { it.isNotEmpty() }) {
                rows.add(row)
            }
        }

        return rows
    }

    private fun encodeCell(value: String): String {
        val escaped = value.replace("\"", "\"\"")
        return if (value.any { it == '"' || it == ',' || it == '\r' || it == '\n' }) {
            "\"$escaped\""
        } else {
            escaped
        }
    }

    fun normalizeShortcuts(shortcuts: List<KeyboardShortcut>): List<KeyboardShortcut> {
        if (shortcuts.size > MAX_ENTRIES) {
            throw IllegalArgumentException("الملف يحتوي عدداً كبيراً من الاختصارات.")
        }

        val entries = LinkedHashMap<String, KeyboardShortcut>()
        for (shortcut in shortcuts) {
            val key = shortcut.key.trim()
            val value = shortcut.value.trim()
            if (key.isEmpty() || value.isEmpty()) continue
            if (key.length > MAX_KEY_LENGTH) {
                throw IllegalArgumentException("يوجد اختصار يتجاوز 128 حرفاً.")
            }
            if (value.length > MAX_VALUE_LENGTH) {
                throw IllegalArgumentException("يوجد نص يتجاوز 4096 حرفاً.")
            }
            entries[key.lowercase()] = KeyboardShortcut(key = key, value = value)
        }

        if (entries.isEmpty()) {
            throw IllegalArgumentException("لم يتم العثور على اختصارات صالحة.")
        }
        if (entries.size > MAX_ENTRIES) {
            throw IllegalArgumentException("الملف يحتوي عدداً كبيراً من الاختصارات.")
        }

        return entries.values.toList()
    }

    fun parseCsvShortcuts(source: String): List<KeyboardShortcut> {
        val rows = parseRows(stripBom(source))
        val collected = mutableListOf<KeyboardShortcut>()

        rows.forEachIndexed { index, row ->
            if (row.size < 2) return@forEachIndexed
            if (index == 0 && isHeader(row[0], row[1])) return@forEachIndexed
            val key = row[0].trim()
            val value = row[1].trim()
            if (key.isEmpty() || value.isEmpty()) return@forEachIndexed
            if (key.length > MAX_KEY_LENGTH) {
                throw IllegalArgumentException("يوجد اختصار يتجاوز 128 حرفاً.")
            }
            if (value.length > MAX_VALUE_LENGTH) {
                throw IllegalArgumentException("يوجد نص يتجاوز 4096 حرفاً.")
            }
            val existingIndex = collected.indexOfFirst { it.key.equals(key, ignoreCase = true) }
            if (existingIndex >= 0) {
                collected[existingIndex] = KeyboardShortcut(key = key, value = value)
            } else {
                collected.add(KeyboardShortcut(key = key, value = value))
            }
            if (collected.size > MAX_ENTRIES) {
                throw IllegalArgumentException("الملف يحتوي عدداً كبيراً من الاختصارات.")
            }
        }

        if (collected.isEmpty()) {
            throw IllegalArgumentException("لم يتم العثور على اختصارات صالحة في ملف CSV.")
        }

        return collected
    }

    fun encodeCsvShortcuts(shortcuts: List<KeyboardShortcut>): String {
        val builder = StringBuilder("key,value\r\n")
        for (shortcut in shortcuts) {
            builder.append(encodeCell(shortcut.key))
            builder.append(',')
            builder.append(encodeCell(shortcut.value))
            builder.append("\r\n")
        }
        return builder.toString()
    }
}
