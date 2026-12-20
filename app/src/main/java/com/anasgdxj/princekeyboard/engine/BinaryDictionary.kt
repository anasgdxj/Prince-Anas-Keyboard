package com.anasgdxj.princekeyboard.engine

import android.content.Context
import com.android.inputmethod.latin.BinaryDictionary as NativeBinaryDictionary
import com.android.inputmethod.latin.ProximityInfo as NativeProximityInfo
import com.anasgdxj.princekeyboard.data.LatinImeCandidate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import java.io.File
import kotlin.math.abs

/**
 * Primary engine bridge for Prince Anas Keyboard.
 * On Android devices, loads the authentic C++/JNI LatinIME Format v1 engine
 * (`libjni_latinime_pt2_new.so`) via `com.android.inputmethod.latin.BinaryDictionary`
 * and `ProximityInfo`, backed by the repository's original `raw_en_binary.dict`
 * and `raw-en_en_binary.dict`.
 *
 * When executed inside a non-Android host JVM (such as Robolectric unit tests) where
 * Android `.so` ABIs cannot load, falls back transparently to the pure-Kotlin reader
 * while exposing [isNativeActive] == false so runtime status is never overstated.
 */
private const val MAGIC_NUMBER = 0x78B1
private const val ROOT_OFFSET = 5
private const val MINIMAL_ONE_BYTE_CHAR = 0x20
private const val CHAR_ARRAY_TERMINATOR = 0x1F

private const val MASK_GROUP_ADDRESS_TYPE = 0xC0
private const val FLAG_GROUP_ADDRESS_TYPE_ONEBYTE = 0x40
private const val FLAG_GROUP_ADDRESS_TYPE_TWOBYTES = 0x80
private const val FLAG_GROUP_ADDRESS_TYPE_THREEBYTES = 0xC0
private const val FLAG_HAS_MULTIPLE_CHARS = 0x20
private const val FLAG_IS_TERMINAL = 0x10
private const val FLAG_HAS_BIGRAMS = 0x04

private const val FLAG_ATTRIBUTE_HAS_NEXT = 0x80
private const val FLAG_ATTRIBUTE_OFFSET_NEGATIVE = 0x40
private const val MASK_ATTRIBUTE_FREQUENCY = 0x0F
private const val MASK_ATTRIBUTE_ADDRESS_TYPE = 0x30
private const val FLAG_ATTRIBUTE_ADDRESS_TYPE_ONEBYTE = 0x10
private const val FLAG_ATTRIBUTE_ADDRESS_TYPE_TWOBYTES = 0x20
private const val FLAG_ATTRIBUTE_ADDRESS_TYPE_THREEBYTES = 0x30

private const val MAX_DEPTH = 48

private data class NodeGroup(
    val startPos: Int,
    val flags: Int,
    val chars: IntArray,
    val freq: Int,
    val childrenPos: Int,
    val attributesPos: Int,
    val nextPos: Int,
)

private fun ByteArray.u8(pos: Int): Int = this[pos].toInt() and 0xFF

private fun readCharCode(data: ByteArray, pos: Int): Pair<Int, Int> {
    if (pos < 0 || pos >= data.size) return -1 to data.size
    val byte = data.u8(pos)
    if (byte < MINIMAL_ONE_BYTE_CHAR) {
        if (byte == CHAR_ARRAY_TERMINATOR) return -1 to (pos + 1)
        if (pos + 2 >= data.size) return -1 to data.size
        val code = (byte shl 16) + (data.u8(pos + 1) shl 8) + data.u8(pos + 2)
        return code to (pos + 3)
    }
    return byte to (pos + 1)
}

private fun skipAttributes(data: ByteArray, startPos: Int): Int {
    var cursor = startPos
    var guard = 0
    while (cursor < data.size && guard < 1024) {
        guard += 1
        val flags = data.u8(cursor++)
        val addrSize = (flags and MASK_ATTRIBUTE_ADDRESS_TYPE) shr 4
        cursor += addrSize
        if ((flags and FLAG_ATTRIBUTE_HAS_NEXT) == 0) break
    }
    return cursor
}

private fun readChildrenPosition(data: ByteArray, flags: Int, pos: Int): Pair<Int, Int> {
    return when (flags and MASK_GROUP_ADDRESS_TYPE) {
        FLAG_GROUP_ADDRESS_TYPE_ONEBYTE -> {
            if (pos >= data.size) return -1 to pos
            (pos + data.u8(pos)) to (pos + 1)
        }
        FLAG_GROUP_ADDRESS_TYPE_TWOBYTES -> {
            if (pos + 1 >= data.size) return -1 to pos
            (pos + ((data.u8(pos) shl 8) + data.u8(pos + 1))) to (pos + 2)
        }
        FLAG_GROUP_ADDRESS_TYPE_THREEBYTES -> {
            if (pos + 2 >= data.size) return -1 to pos
            (pos + ((data.u8(pos) shl 16) + (data.u8(pos + 1) shl 8) + data.u8(pos + 2))) to (pos + 3)
        }
        else -> -1 to pos
    }
}

private fun readGroup(data: ByteArray, startPos: Int): NodeGroup? {
    if (startPos < 0 || startPos >= data.size) return null
    var pos = startPos
    val flags = data.u8(pos++)
    val charsList = mutableListOf<Int>()

    val (firstCode, afterFirst) = readCharCode(data, pos)
    pos = afterFirst
    if (firstCode <= 0) return null
    charsList.add(firstCode)

    if ((flags and FLAG_HAS_MULTIPLE_CHARS) != 0) {
        var guard = 0
        while (pos < data.size && guard < MAX_DEPTH) {
            guard += 1
            val (code, nextPos) = readCharCode(data, pos)
            pos = nextPos
            if (code <= 0) break
            charsList.add(code)
        }
    }

    var freq = -1
    if ((flags and FLAG_IS_TERMINAL) != 0) {
        if (pos >= data.size) return null
        freq = data.u8(pos++)
    }

    val (childPos, afterChild) = readChildrenPosition(data, flags, pos)
    pos = afterChild

    val attributesPos = if ((flags and FLAG_HAS_BIGRAMS) != 0) pos else -1
    if (attributesPos >= 0) {
        pos = skipAttributes(data, pos)
    }

    return NodeGroup(
        startPos = startPos,
        flags = flags,
        chars = charsList.toIntArray(),
        freq = freq,
        childrenPos = childPos,
        attributesPos = attributesPos,
        nextPos = pos,
    )
}

private fun codePointsToString(codes: IntArray): String {
    val sb = StringBuilder(codes.size)
    for (cp in codes) {
        if (Character.isValidCodePoint(cp)) sb.appendCodePoint(cp)
    }
    return sb.toString()
}

private fun codePointLower(cp: Int): String =
    if (Character.isValidCodePoint(cp)) String(Character.toChars(cp)).lowercase() else ""

private class KotlinFallbackReader(private val data: ByteArray) {
    init {
        require(data.size >= 6) { "Dictionary file is too small." }
        val magic = (data.u8(0) shl 8) + data.u8(1)
        require(magic == MAGIC_NUMBER) { "Unsupported binary dictionary magic header." }
    }

    private fun getTerminalGroup(word: String): NodeGroup? {
        val target = word.lowercase()
        if (target.isEmpty()) return null
        var nodePos = ROOT_OFFSET
        var wordPos = 0

        for (depth in 0 until MAX_DEPTH) {
            if (nodePos < 0 || nodePos >= data.size) return null
            val count = data.u8(nodePos++)
            var matchedGroup: NodeGroup? = null
            var cursor = nodePos

            for (i in 0 until count) {
                val group = readGroup(data, cursor) ?: return null
                cursor = group.nextPos
                if (codePointLower(group.chars[0]) == target[wordPos].toString()) {
                    var ok = true
                    for (j in group.chars.indices) {
                        val idx = wordPos + j
                        if (idx >= target.length || codePointLower(group.chars[j]) != target[idx].toString()) {
                            ok = false
                            break
                        }
                    }
                    if (ok) {
                        matchedGroup = group
                        break
                    }
                }
            }

            if (matchedGroup == null) return null
            wordPos += matchedGroup.chars.size
            if (wordPos == target.length) {
                return if ((matchedGroup.flags and FLAG_IS_TERMINAL) != 0) matchedGroup else null
            }
            if (matchedGroup.childrenPos < 0) return null
            nodePos = matchedGroup.childrenPos
        }
        return null
    }

    private fun getWordAtAddress(address: Int): String {
        val target = address - ROOT_OFFSET
        if (target < 0) return ""
        var pos = ROOT_OFFSET
        val out = mutableListOf<Int>()

        for (loop in MAX_DEPTH downTo 1) {
            if (pos < 0 || pos >= data.size) return ""
            val count = data.u8(pos++)
            var lastCandidateStart = 0
            var descended = false

            for (i in count downTo 1) {
                val group = readGroup(data, pos) ?: return ""
                val groupStartRel = group.startPos - ROOT_OFFSET
                if (groupStartRel == target) {
                    group.chars.forEach { out.add(it) }
                    return codePointsToString(out.toIntArray())
                }
                val hasChildren = group.childrenPos >= 0
                val childRel = if (hasChildren) group.childrenPos - ROOT_OFFSET else -1
                val found = if (hasChildren) {
                    if (childRel > target) true
                    else if (i <= 1) {
                        lastCandidateStart = group.startPos
                        true
                    } else false
                } else i <= 1

                if (found) {
                    if (lastCandidateStart != 0) {
                        val parentGroup = readGroup(data, lastCandidateStart) ?: return ""
                        if (parentGroup.childrenPos < 0) return ""
                        parentGroup.chars.forEach { out.add(it) }
                        pos = parentGroup.childrenPos
                        descended = true
                        break
                    }
                    pos = group.nextPos
                } else {
                    if (hasChildren) lastCandidateStart = group.startPos
                    pos = group.nextPos
                }
            }
            if (!descended) return ""
        }
        return ""
    }

    fun isValidWord(word: String): Boolean = getTerminalGroup(word) != null

    fun getSuggestions(
        typedLower: String,
        proximityCodesByPosition: List<List<Int>>,
        limit: Int = 12,
    ): List<LatinImeCandidate> {
        if (typedLower.isEmpty()) return emptyList()
        val results = mutableMapOf<String, Int>()
        val maxNodesVisited = 2200
        var visited = 0

        fun addCandidate(word: String, score: Int) {
            if (word.isEmpty()) return
            val key = word.lowercase()
            val prev = results[key]
            if (prev == null || score > prev) results[key] = score
        }

        fun walk(
            nodePos: Int,
            prefix: IntArray,
            typedIndex: Int,
            exactPrefix: Boolean,
            scoreBoost: Int,
        ) {
            if (nodePos < 0 || nodePos >= data.size || visited >= maxNodesVisited) return
            if (prefix.size > typedLower.length + 5) return
            visited += 1

            val count = data.u8(nodePos)
            var cursor = nodePos + 1
            for (i in 0 until count) {
                val group = readGroup(data, cursor) ?: return
                cursor = group.nextPos

                var nextTypedIndex = typedIndex
                var nextExact = exactPrefix
                var nextBoost = scoreBoost
                var viable = true

                for (code in group.chars) {
                    val lowerStr = codePointLower(code)
                    if (nextTypedIndex < typedLower.length) {
                        val expectedChar = typedLower[nextTypedIndex].toString()
                        if (lowerStr == expectedChar) {
                            nextTypedIndex += 1
                            nextBoost += 3
                        } else {
                            val alts = proximityCodesByPosition.getOrNull(nextTypedIndex)
                            val charCode = if (lowerStr.isNotEmpty()) lowerStr[0].code else -1
                            val altIdx = alts?.take(5)?.indexOf(charCode) ?: -1
                            if (altIdx > 0 && exactPrefix) {
                                nextExact = false
                                nextTypedIndex += 1
                                nextBoost -= 25 * altIdx
                            } else {
                                viable = false
                                break
                            }
                        }
                    }
                }

                if (!viable) continue

                val nextPrefix = prefix + group.chars
                if ((group.flags and FLAG_IS_TERMINAL) != 0 && nextTypedIndex >= typedLower.length) {
                    val word = codePointsToString(nextPrefix)
                    val lengthDelta = abs(word.length - typedLower.length)
                    val exactMatchBonus = if (word.lowercase() == typedLower) 240 else 0
                    val exactPrefixBonus = if (nextExact) 90 else 0
                    val score = group.freq * 2 + exactMatchBonus + exactPrefixBonus + nextBoost - lengthDelta * 14
                    addCandidate(word, score)
                }

                if (group.childrenPos >= 0 && nextPrefix.size < typedLower.length + 4) {
                    walk(group.childrenPos, nextPrefix, nextTypedIndex, nextExact, nextBoost)
                }
            }
        }

        walk(ROOT_OFFSET, IntArray(0), 0, true, 0)
        return results.entries
            .map { (text, frequency) -> LatinImeCandidate(text = text, frequency = frequency) }
            .sortedByDescending { it.frequency }
            .take(limit)
    }

    fun getBigrams(previousWord: String, limit: Int = 10): List<LatinImeCandidate> {
        val group = getTerminalGroup(previousWord) ?: return emptyList()
        if (group.attributesPos < 0) return emptyList()

        val results = mutableListOf<LatinImeCandidate>()
        var pos = group.attributesPos
        var guard = 0

        while (pos < data.size && guard < 64) {
            guard += 1
            val flags = data.u8(pos++)
            val freq = flags and MASK_ATTRIBUTE_FREQUENCY
            val origin = pos
            val offset = when (flags and MASK_ATTRIBUTE_ADDRESS_TYPE) {
                FLAG_ATTRIBUTE_ADDRESS_TYPE_ONEBYTE -> {
                    if (pos >= data.size) return results
                    val v = data.u8(pos)
                    pos += 1
                    v
                }
                FLAG_ATTRIBUTE_ADDRESS_TYPE_TWOBYTES -> {
                    if (pos + 1 >= data.size) return results
                    val v = (data.u8(pos) shl 8) + data.u8(pos + 1)
                    pos += 2
                    v
                }
                FLAG_ATTRIBUTE_ADDRESS_TYPE_THREEBYTES -> {
                    if (pos + 2 >= data.size) return results
                    val v = (data.u8(pos) shl 16) + (data.u8(pos + 1) shl 8) + data.u8(pos + 2)
                    pos += 3
                    v
                }
                else -> return results
            }

            val targetAddr = if ((flags and FLAG_ATTRIBUTE_OFFSET_NEGATIVE) != 0) {
                origin - offset
            } else {
                origin + offset
            }
            val word = getWordAtAddress(targetAddr)
            if (word.isNotEmpty()) results.add(LatinImeCandidate(text = word, frequency = freq))
            if ((flags and FLAG_ATTRIBUTE_HAS_NEXT) == 0) break
        }
        return results.sortedByDescending { it.frequency }.take(limit)
    }
}

class BinaryDictionaryEngine {
    private val mutex = Mutex()

    @Volatile
    private var nativeDicts: List<NativeBinaryDictionary> = emptyList()

    @Volatile
    private var nativeProximity: NativeProximityInfo? = null

    @Volatile
    private var fallbackReaders: List<KotlinFallbackReader> = emptyList()

    @Volatile
    private var loaded: Boolean = false

    val isNativeActive: Boolean
        get() = NativeBinaryDictionary.isNativeLibraryLoaded() && nativeDicts.isNotEmpty()

    val engineModeLabel: String
        get() = if (isNativeActive) {
            "LatinIME JNI (libjni_latinime_pt2_new.so)"
        } else {
            "Kotlin BinaryDictionary Fallback"
        }

    suspend fun ensureLoaded(context: Context): Boolean {
        if (loaded) return nativeDicts.isNotEmpty() || fallbackReaders.isNotEmpty()
        return mutex.withLock {
            if (loaded) return@withLock nativeDicts.isNotEmpty() || fallbackReaders.isNotEmpty()
            val assetPaths = listOf(
                "dictionaries/raw_en_binary.dict",
                "dictionaries/raw-en_en_binary.dict",
            )
            withContext(Dispatchers.IO) {
                if (NativeBinaryDictionary.isNativeLibraryLoaded()) {
                    val outDir = File(context.filesDir, "dictionaries").apply { mkdirs() }
                    val opened = assetPaths.mapNotNull { assetPath ->
                        try {
                            val fileName = assetPath.substringAfterLast('/')
                            val targetFile = File(outDir, fileName)
                            val bytes = context.assets.open(assetPath).use { it.readBytes() }
                            if (!targetFile.exists() || targetFile.length() != bytes.size.toLong()) {
                                targetFile.writeBytes(bytes)
                            }
                            val dict = NativeBinaryDictionary(targetFile.absolutePath, 0L, targetFile.length())
                            if (dict.isOpen) dict else {
                                dict.close()
                                null
                            }
                        } catch (_: Exception) {
                            null
                        }
                    }
                    nativeDicts = opened
                    if (opened.isNotEmpty()) {
                        ensureDefaultNativeProximity()
                    }
                }

                // Always keep fallback reader ready only when native dicts are unavailable (e.g. host JVM Robolectric)
                if (nativeDicts.isEmpty()) {
                    fallbackReaders = assetPaths.mapNotNull { assetPath ->
                        try {
                            context.assets.open(assetPath).use { stream ->
                                KotlinFallbackReader(stream.readBytes())
                            }
                        } catch (_: Exception) {
                            null
                        }
                    }
                }
            }
            loaded = true
            nativeDicts.isNotEmpty() || fallbackReaders.isNotEmpty()
        }
    }

    private fun ensureDefaultNativeProximity() {
        if (nativeProximity != null || !NativeBinaryDictionary.isNativeLibraryLoaded()) return
        val gridWidth = 10
        val gridHeight = 3
        val maxSize = NativeBinaryDictionary.MAX_ALTERNATIVES
        val proxArray = IntArray(gridWidth * gridHeight * maxSize)
        val rows = listOf("qwertyuiop", "asdfghjkl", "zxcvbnm")
        for (gy in 0 until gridHeight) {
            val row = rows[gy]
            for (gx in 0 until gridWidth) {
                val base = (gy * gridWidth + gx) * maxSize
                val center = gx.coerceIn(0, row.lastIndex)
                val chars = mutableListOf(row[center].code)
                if (center > 0) chars.add(row[center - 1].code)
                if (center < row.lastIndex) chars.add(row[center + 1].code)
                chars.take(maxSize).forEachIndexed { idx, code -> proxArray[base + idx] = code }
            }
        }
        nativeProximity = NativeProximityInfo(
            maxSize,
            1000,
            300,
            gridWidth,
            gridHeight,
            proxArray,
            0,
            null,
            null,
            null,
            null,
            null,
            null,
            null,
            null,
        )
    }

    fun updateProximityLayout(layout: LatinImeProximityLayout?) {
        if (layout == null || !NativeBinaryDictionary.isNativeLibraryLoaded()) return
        if (layout.gridWidth <= 0 || layout.gridHeight <= 0 || layout.maxProximityCharsSize <= 0) return
        val rawChars = layout.rawProximityChars()
        val expectedLength = layout.gridWidth * layout.gridHeight * layout.maxProximityCharsSize
        if (rawChars.size < expectedLength) return
        val next = NativeProximityInfo(
            layout.maxProximityCharsSize,
            layout.displayWidth,
            layout.displayHeight,
            layout.gridWidth,
            layout.gridHeight,
            rawChars,
            0,
            null,
            null,
            null,
            null,
            null,
            null,
            null,
            null,
        )
        val old = nativeProximity
        nativeProximity = next
        old?.close()
    }

    fun isValidWord(word: String): Boolean {
        val clean = word.trim()
        if (clean.isEmpty()) return false
        val chars = clean.toCharArray()
        if (isNativeActive) {
            return nativeDicts.any { it.isValidWord(chars, chars.size) }
        }
        return fallbackReaders.any { it.isValidWord(clean) }
    }

    fun getSuggestions(
        typed: String,
        proximityCodesByPosition: List<List<Int>>,
        xCoords: List<Int> = emptyList(),
        yCoords: List<Int> = emptyList(),
    ): List<String> {
        val clean = typed.lowercase()
        if (clean.isEmpty()) return emptyList()

        if (isNativeActive) {
            val proximity = nativeProximity ?: return emptyList()
            val maxWord = NativeBinaryDictionary.MAX_WORD_LENGTH
            val maxAlt = NativeBinaryDictionary.MAX_ALTERNATIVES
            val maxWords = NativeBinaryDictionary.MAX_WORDS
            val length = clean.length.coerceAtMost(maxWord)

            val inputCodes = IntArray(maxWord * maxAlt)
            val xs = IntArray(maxWord)
            val ys = IntArray(maxWord)

            for (i in 0 until length) {
                val alts = proximityCodesByPosition.getOrNull(i) ?: listOf(clean[i].code)
                for (j in 0 until alts.size.coerceAtMost(maxAlt)) {
                    inputCodes[i * maxAlt + j] = alts[j]
                }
                xs[i] = xCoords.getOrElse(i) { 0 }.coerceAtLeast(0)
                ys[i] = yCoords.getOrElse(i) { 0 }.coerceAtLeast(0)
            }

            val merged = mutableMapOf<String, Int>()
            val outChars = CharArray(maxWords * maxWord)
            val freqs = IntArray(maxWords)

            for (dict in nativeDicts) {
                outChars.fill('\u0000')
                freqs.fill(0)
                val count = dict.getSuggestions(
                    proximity,
                    xs,
                    ys,
                    inputCodes,
                    length,
                    0,
                    outChars,
                    freqs,
                )
                for (i in 0 until count.coerceAtMost(maxWords)) {
                    val word = extractWord(outChars, i * maxWord, maxWord)
                    if (word.isNotEmpty()) {
                        val key = word.lowercase()
                        val score = freqs[i]
                        val prev = merged[key]
                        if (prev == null || score > prev) merged[key] = score
                    }
                }
            }
            val nativeResults = merged.entries
                .sortedByDescending { it.value }
                .map { it.key }
            // Per AOSP LatinIME contract, the native engine omits the exact typed word itself.
            val results = mutableListOf<String>()
            if (isValidWord(clean) && !nativeResults.contains(clean)) {
                results.add(clean)
            }
            for (word in nativeResults) {
                if (results.size >= 5) break
                if (!results.contains(word)) results.add(word)
            }
            return results
        }

        val currentFallback = fallbackReaders
        if (currentFallback.isEmpty()) return emptyList()
        val merged = mutableMapOf<String, LatinImeCandidate>()
        for (reader in currentFallback) {
            for (candidate in reader.getSuggestions(clean, proximityCodesByPosition, 12)) {
                val key = candidate.text.lowercase()
                val prev = merged[key]
                if (prev == null || candidate.frequency > prev.frequency) merged[key] = candidate
            }
        }
        return merged.values
            .sortedByDescending { it.frequency }
            .take(5)
            .map { it.text }
    }

    fun getBigrams(previousWord: String): List<String> {
        val clean = previousWord.trim()
        if (clean.isEmpty()) return emptyList()

        if (isNativeActive) {
            val maxWord = NativeBinaryDictionary.MAX_WORD_LENGTH
            val maxWords = NativeBinaryDictionary.MAX_WORDS
            val maxAlt = NativeBinaryDictionary.MAX_ALTERNATIVES
            val prevChars = clean.toCharArray()
            val nextLetters = IntArray(maxAlt)
            val outChars = CharArray(maxWords * maxWord)
            val freqs = IntArray(maxWords)
            val merged = mutableMapOf<String, Int>()

            for (dict in nativeDicts) {
                outChars.fill('\u0000')
                freqs.fill(0)
                val count = dict.getBigrams(
                    prevChars,
                    prevChars.size,
                    nextLetters,
                    0,
                    outChars,
                    freqs,
                )
                for (i in 0 until count.coerceAtMost(maxWords)) {
                    val word = extractWord(outChars, i * maxWord, maxWord)
                    if (word.isNotEmpty()) {
                        val key = word.lowercase()
                        val prev = merged[key]
                        if (prev == null || freqs[i] > prev) merged[key] = freqs[i]
                    }
                }
            }
            return merged.entries
                .sortedByDescending { it.value }
                .take(5)
                .map { it.key }
        }

        val currentFallback = fallbackReaders
        if (currentFallback.isEmpty()) return emptyList()
        val merged = mutableMapOf<String, LatinImeCandidate>()
        for (reader in currentFallback) {
            for (candidate in reader.getBigrams(clean, 10)) {
                val key = candidate.text.lowercase()
                val prev = merged[key]
                if (prev == null || candidate.frequency > prev.frequency) merged[key] = candidate
            }
        }
        return merged.values
            .sortedByDescending { it.frequency }
            .take(5)
            .map { it.text }
    }

    fun close() {
        nativeProximity?.close()
        nativeProximity = null
        nativeDicts.forEach { it.close() }
        nativeDicts = emptyList()
        loaded = false
    }

    private fun extractWord(buffer: CharArray, start: Int, maxLen: Int): String {
        val sb = StringBuilder()
        for (j in 0 until maxLen) {
            val ch = buffer[start + j]
            if (ch == '\u0000') break
            sb.append(ch)
        }
        return sb.toString()
    }
}
