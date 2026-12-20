package com.anasgdxj.princekeyboard.data

import java.util.Locale

/**
 * Pure Kotlin CSV codec shared by the app and local unit tests.
 * It accepts a header row and RFC-4180-style quoted cells, commas and newlines.
 */
object ShortcutFileCodec {
    const val MAX_ENTRIES = 5000

    fun parseCsv(source: String): List<KeyboardShortcut> {
        val rows = parseRows(source.removePrefix("\uFEFF"))
        val normalized = ArrayList<KeyboardShortcut>()
        rows.forEachIndexed { index, row ->
            if (row.size < 2) return@forEachIndexed
            if (index == 0 && isHeader(row[0], row[1])) return@forEachIndexed
            addValidated(normalized, row[0], row[1])
        }
        require(normalized.isNotEmpty()) { "لم يتم العثور على اختصارات صالحة في ملف CSV." }
        require(normalized.size <= MAX_ENTRIES) { "الملف يحتوي عدداً كبيراً من الاختصارات." }
        return normalized
    }

    fun encodeCsv(shortcuts: List<KeyboardShortcut>): String = buildString {
        append("key,value\r\n")
        shortcuts.forEach { shortcut ->
            append(encodeCell(shortcut.key))
            append(',')
            append(encodeCell(shortcut.value))
            append("\r\n")
        }
    }

    fun normalize(shortcuts: List<KeyboardShortcut>): List<KeyboardShortcut> {
        require(shortcuts.size <= MAX_ENTRIES) { "الملف يحتوي عدداً كبيراً من الاختصارات." }
        val entries = LinkedHashMap<String, KeyboardShortcut>()
        shortcuts.forEach { shortcut ->
            val key = shortcut.key.trim()
            val value = shortcut.value.trim()
            if (key.isEmpty() || value.isEmpty()) return@forEach
            require(key.length <= 128) { "يوجد اختصار يتجاوز 128 حرفاً." }
            require(value.length <= 4096) { "يوجد نص يتجاوز 4096 حرفاً." }
            entries[key.lowercase(Locale.ROOT)] = KeyboardShortcut(key, value)
        }
        require(entries.isNotEmpty()) { "لم يتم العثور على اختصارات صالحة." }
        require(entries.size <= MAX_ENTRIES) { "الملف يحتوي عدداً كبيراً من الاختصارات." }
        return entries.values.toList()
    }

    private fun parseRows(source: String): List<List<String>> {
        val rows = ArrayList<List<String>>()
        var row = ArrayList<String>()
        val cell = StringBuilder()
        var quoted = false
        var afterClosingQuote = false
        var index = 0

        while (index < source.length) {
            val character = source[index]
            if (quoted) {
                if (character == '"') {
                    if (index + 1 < source.length && source[index + 1] == '"') {
                        cell.append('"')
                        index++
                    } else {
                        quoted = false
                        afterClosingQuote = true
                    }
                } else {
                    cell.append(character)
                }
            } else {
                when (character) {
                    '"' -> {
                        require(cell.isEmpty() && !afterClosingQuote) {
                            "تنسيق CSV غير صالح: علامة اقتباس غير متوقعة."
                        }
                        quoted = true
                    }
                    ',' -> {
                        row.add(cell.toString())
                        cell.setLength(0)
                        afterClosingQuote = false
                    }
                    '\n', '\r' -> {
                        if (character == '\r' && index + 1 < source.length && source[index + 1] == '\n') {
                            index++
                        }
                        row.add(cell.toString())
                        cell.setLength(0)
                        if (row.any { it.isNotEmpty() }) rows.add(row)
                        row = ArrayList()
                        afterClosingQuote = false
                    }
                    else -> {
                        require(!afterClosingQuote || character.isWhitespace()) {
                            "تنسيق CSV غير صالح: بيانات بعد علامة الإغلاق."
                        }
                        if (!afterClosingQuote) cell.append(character)
                    }
                }
            }
            index++
        }

        require(!quoted) { "ملف CSV يحتوي اقتباساً غير مكتمل." }
        if (cell.isNotEmpty() || row.isNotEmpty()) {
            row.add(cell.toString())
            if (row.any { it.isNotEmpty() }) rows.add(row)
        }
        return rows
    }

    private fun isHeader(first: String, second: String): Boolean {
        val key = first.trim().lowercase(Locale.ROOT)
        val value = second.trim().lowercase(Locale.ROOT)
        return key in setOf("key", "shortcut", "trigger") &&
            value in setOf("value", "expansion", "text")
    }

    private fun addValidated(
        target: MutableList<KeyboardShortcut>,
        rawKey: String,
        rawValue: String
    ) {
        val key = rawKey.trim()
        val value = rawValue.trim()
        if (key.isEmpty() || value.isEmpty()) return
        require(key.length <= 128) { "يوجد اختصار يتجاوز 128 حرفاً." }
        require(value.length <= 4096) { "يوجد نص يتجاوز 4096 حرفاً." }
        val existing = target.indexOfFirst { it.key.equals(key, ignoreCase = true) }
        val item = KeyboardShortcut(key, value)
        if (existing >= 0) target[existing] = item else target.add(item)
        require(target.size <= MAX_ENTRIES) { "الملف يحتوي عدداً كبيراً من الاختصارات." }
    }

    private fun encodeCell(value: String): String {
        val escaped = value.replace("\"", "\"\"")
        return if (value.any { it == ',' || it == '"' || it == '\r' || it == '\n' }) {
            "\"" + escaped + "\""
        } else {
            escaped
        }
    }
}
