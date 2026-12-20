package com.example.engine

import android.content.Context
import com.example.data.LatinImeCandidate
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlin.math.abs

/**
 * Kotlin reader for AOSP LatinIME Format v1 binary dictionaries (magic 0x78B1).
 * Loads raw_en_binary.dict and raw-en_en_binary.dict from Android assets and supports
 * prefix, proximity-typo, and bigram suggestions.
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
        if (byte == CHAR_ARRAY_TERMINATOR) {
            return -1 to (pos + 1)
        }
        if (pos + 2 >= data.size) {
            return -1 to data.size
        }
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
            val offset = data.u8(pos)
            (pos + offset) to (pos + 1)
        }
        FLAG_GROUP_ADDRESS_TYPE_TWOBYTES -> {
            if (pos + 1 >= data.size) return -1 to pos
            val offset = (data.u8(pos) shl 8) + data.u8(pos + 1)
            (pos + offset) to (pos + 2)
        }
        FLAG_GROUP_ADDRESS_TYPE_THREEBYTES -> {
            if (pos + 2 >= data.size) return -1 to pos
            val offset = (data.u8(pos) shl 16) + (data.u8(pos + 1) shl 8) + data.u8(pos + 2)
            (pos + offset) to (pos + 3)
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
        if (Character.isValidCodePoint(cp)) {
            sb.appendCodePoint(cp)
        }
    }
    return sb.toString()
}

private fun codePointLower(cp: Int): String =
    if (Character.isValidCodePoint(cp)) {
        String(Character.toChars(cp)).lowercase()
    } else {
        ""
    }

private class BinaryDictionaryReader(private val data: ByteArray) {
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
                        if (idx >= target.length) {
                            ok = false
                            break
                        }
                        if (codePointLower(group.chars[j]) != target[idx].toString()) {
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
                    if (childRel > target) {
                        true
                    } else if (i <= 1) {
                        lastCandidateStart = group.startPos
                        true
                    } else {
                        false
                    }
                } else {
                    i <= 1
                }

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

    fun getSuggestions(
        typedLower: String,
        proximityCodesByPosition: List<List<Int>>,
        limit: Int = 12,
    ): List<LatinImeCandidate> {
        if (typedLower.isEmpty()) return emptyList()
        val results = mutableMapOf<String, Int>()

        fun addCandidate(word: String, score: Int) {
            if (word.isEmpty()) return
            val key = word.lowercase()
            val prev = results[key]
            if (prev == null || score > prev) {
                results[key] = score
            }
        }

        val maxNodesVisited = 2200
        var visited = 0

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
            if (word.isNotEmpty()) {
                results.add(LatinImeCandidate(text = word, frequency = freq))
            }
            if ((flags and FLAG_ATTRIBUTE_HAS_NEXT) == 0) break
        }

        return results.sortedByDescending { it.frequency }.take(limit)
    }
}

class BinaryDictionaryEngine {
    private val mutex = Mutex()
    @Volatile
    private var readers: List<BinaryDictionaryReader> = emptyList()
    @Volatile
    private var loaded: Boolean = false

    suspend fun ensureLoaded(context: Context): Boolean {
        if (loaded) return readers.isNotEmpty()
        return mutex.withLock {
            if (loaded) return@withLock readers.isNotEmpty()
            val result = withContext(Dispatchers.IO) {
                val paths = listOf(
                    "dictionaries/raw_en_binary.dict",
                    "dictionaries/raw-en_en_binary.dict",
                )
                paths.mapNotNull { assetPath ->
                    try {
                        context.assets.open(assetPath).use { stream ->
                            BinaryDictionaryReader(stream.readBytes())
                        }
                    } catch (_: Exception) {
                        null
                    }
                }
            }
            readers = result
            loaded = true
            readers.isNotEmpty()
        }
    }

    fun getSuggestions(
        typed: String,
        proximityCodesByPosition: List<List<Int>>,
    ): List<String> {
        val clean = typed.lowercase()
        val currentReaders = readers
        if (clean.isEmpty() || currentReaders.isEmpty()) return emptyList()

        val merged = mutableMapOf<String, LatinImeCandidate>()
        for (reader in currentReaders) {
            for (candidate in reader.getSuggestions(clean, proximityCodesByPosition, 12)) {
                val key = candidate.text.lowercase()
                val prev = merged[key]
                if (prev == null || candidate.frequency > prev.frequency) {
                    merged[key] = candidate
                }
            }
        }
        return merged.values
            .sortedByDescending { it.frequency }
            .take(5)
            .map { it.text }
    }

    fun getBigrams(previousWord: String): List<String> {
        val currentReaders = readers
        if (previousWord.isEmpty() || currentReaders.isEmpty()) return emptyList()

        val merged = mutableMapOf<String, LatinImeCandidate>()
        for (reader in currentReaders) {
            for (candidate in reader.getBigrams(previousWord, 10)) {
                val key = candidate.text.lowercase()
                val prev = merged[key]
                if (prev == null || candidate.frequency > prev.frequency) {
                    merged[key] = candidate
                }
            }
        }
        return merged.values
            .sortedByDescending { it.frequency }
            .take(5)
            .map { it.text }
    }
}
