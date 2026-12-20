package com.anasgdxj.princekeyboard.engine

import android.content.Context
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext

/**
 * Compact local Arabic prefix dictionary built from a ranked MSA frequency list.
 * It is a frequency vocabulary, not a morphological analyser or contextual model.
 */
class ArabicFrequencyDictionary {
    @Volatile
    private var prefixIndex: Map<String, List<String>> = emptyMap()

    @Volatile
    private var loadedWordCount: Int = 0

    private val loadMutex = Mutex()

    val isLoaded: Boolean
        get() = prefixIndex.isNotEmpty()

    val wordCount: Int
        get() = loadedWordCount

    suspend fun ensureLoaded(context: Context): Boolean {
        if (isLoaded) return true
        return loadMutex.withLock {
            if (isLoaded) return@withLock true

            val loaded = withContext(Dispatchers.IO) {
                val words = context.applicationContext.assets
                    .open(ASSET_PATH)
                    .bufferedReader(Charsets.UTF_8)
                    .useLines { lines ->
                        lines.map { it.trim() }
                            .filter(::isArabicWord)
                            .distinctBy(::normalize)
                            .toList()
                    }

                val index = HashMap<String, MutableList<String>>(words.size * 3)
                for (word in words) {
                    val key = normalize(word)
                    if (key.isEmpty()) continue
                    for (length in 1..key.length) {
                        val prefix = key.substring(0, length)
                        val bucket = index.getOrPut(prefix) { mutableListOf() }
                        if (bucket.size < MAX_CANDIDATES_PER_PREFIX) bucket.add(word)
                    }
                }
                index.mapValues { (_, candidates) -> candidates.toList() } to words.size
            }

            prefixIndex = loaded.first
            loadedWordCount = loaded.second
            isLoaded
        }
    }

    /** Returns prefix completions in source frequency order. */
    fun getSuggestions(typed: String, limit: Int = 5): List<String> {
        if (limit <= 0) return emptyList()
        val key = normalize(typed)
        if (key.isEmpty()) return emptyList()
        return prefixIndex[key].orEmpty().take(limit)
    }

    fun close() {
        prefixIndex = emptyMap()
        loadedWordCount = 0
    }

    companion object {
        const val ASSET_PATH = "dictionaries/ar_frequency.txt"
        private const val MAX_CANDIDATES_PER_PREFIX = 12

        fun isArabicLetter(char: Char): Boolean =
            Character.isLetter(char) &&
                Character.UnicodeScript.of(char.code) == Character.UnicodeScript.ARABIC

        fun isArabicWord(value: String): Boolean =
            value.isNotEmpty() && value.all(::isArabicLetter)

        fun trailingArabicWord(value: String): String? {
            var start = value.length
            while (start > 0 && isArabicLetter(value[start - 1])) start--
            return if (start < value.length) value.substring(start) else null
        }

        private fun normalize(value: String): String = buildString(value.length) {
            for (char in value) {
                when (char) {
                    '\u0640' -> Unit
                    in '\u064B'..'\u065F', '\u0670' -> Unit
                    '\u0622', '\u0623', '\u0625', '\u0671' -> append('\u0627')
                    '\u0649' -> append('\u064A')
                    else -> append(char)
                }
            }
        }
    }
}
