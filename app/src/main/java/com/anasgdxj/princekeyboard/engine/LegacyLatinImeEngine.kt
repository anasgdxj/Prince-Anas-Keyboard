package com.anasgdxj.princekeyboard.engine

import com.android.inputmethod.latin.BinaryDictionary
import com.android.inputmethod.latin.ProximityInfo
import java.io.File
import kotlin.math.min

data class LatinImeCandidate(
    val text: String,
    val frequency: Int
)

data class LatinImeKeyPosition(
    val charCode: Int,
    val centerX: Int,
    val centerY: Int,
    val width: Int,
    val height: Int
)

data class LatinImeProximityLayout(
    val maxProximityCharsSize: Int,
    val displayWidth: Int,
    val displayHeight: Int,
    val gridWidth: Int,
    val gridHeight: Int,
    val proximityChars: IntArray,
    val keyXCoordinates: IntArray,
    val keyYCoordinates: IntArray,
    val keyWidths: IntArray,
    val keyHeights: IntArray,
    val keyCharCodes: IntArray,
    val sweetSpotCenterX: FloatArray,
    val sweetSpotCenterY: FloatArray,
    val sweetSpotRadii: FloatArray
) {
    fun proximityCodesAt(x: Int, y: Int, primaryCharCode: Int): IntArray {
        val result = IntArray(LegacyLatinImeEngine.MAX_ALTERNATIVES)
        result[0] = primaryCharCode
        if (gridWidth <= 0 || gridHeight <= 0 || maxProximityCharsSize <= 0) return result

        val cellWidth = (displayWidth + gridWidth - 1) / gridWidth
        val cellHeight = (displayHeight + gridHeight - 1) / gridHeight
        if (cellWidth <= 0 || cellHeight <= 0) return result

        val cellX = (x / cellWidth).coerceIn(0, gridWidth - 1)
        val cellY = (y / cellHeight).coerceIn(0, gridHeight - 1)
        val start = (cellY * gridWidth + cellX) * maxProximityCharsSize
        var outputIndex = 1

        for (index in 0 until maxProximityCharsSize) {
            if (outputIndex >= result.size) break
            val candidate = proximityChars.getOrElse(start + index) { 0 }
            if (candidate <= 0 || result.take(outputIndex).contains(candidate)) continue
            result[outputIndex++] = candidate
        }
        return result
    }
}

fun buildLatinImeProximityLayout(
    displayWidth: Int,
    displayHeight: Int,
    keyPositions: List<LatinImeKeyPosition>
): LatinImeProximityLayout? {
    if (displayWidth <= 0 || displayHeight <= 0) return null
    val keys = keyPositions
        .filter { it.charCode in 1..127 && it.width > 0 && it.height > 0 }
        .distinctBy(LatinImeKeyPosition::charCode)
        .take(64)
    if (keys.isEmpty()) return null

    val maxProximityCharsSize = LegacyLatinImeEngine.MAX_ALTERNATIVES
    val gridWidth = min(12, displayWidth).coerceAtLeast(1)
    val gridHeight = min(5, displayHeight).coerceAtLeast(1)
    val cellWidth = (displayWidth + gridWidth - 1) / gridWidth
    val cellHeight = (displayHeight + gridHeight - 1) / gridHeight
    val proximityChars = IntArray(gridWidth * gridHeight * maxProximityCharsSize)

    for (gridY in 0 until gridHeight) {
        for (gridX in 0 until gridWidth) {
            val sampleX = (gridX * cellWidth + cellWidth / 2).coerceAtMost(displayWidth - 1)
            val sampleY = (gridY * cellHeight + cellHeight / 2).coerceAtMost(displayHeight - 1)
            val nearest = keys.sortedBy { key ->
                val normalizedX = (sampleX - key.centerX).toFloat() / key.width.coerceAtLeast(1)
                val normalizedY = (sampleY - key.centerY).toFloat() / key.height.coerceAtLeast(1)
                normalizedX * normalizedX + normalizedY * normalizedY
            }
            val start = (gridY * gridWidth + gridX) * maxProximityCharsSize
            nearest.take(maxProximityCharsSize).forEachIndexed { index, key ->
                proximityChars[start + index] = key.charCode
            }
        }
    }

    return LatinImeProximityLayout(
        maxProximityCharsSize = maxProximityCharsSize,
        displayWidth = displayWidth,
        displayHeight = displayHeight,
        gridWidth = gridWidth,
        gridHeight = gridHeight,
        proximityChars = proximityChars,
        keyXCoordinates = keys.map { it.centerX - it.width / 2 }.toIntArray(),
        keyYCoordinates = keys.map { it.centerY - it.height / 2 }.toIntArray(),
        keyWidths = keys.map(LatinImeKeyPosition::width).toIntArray(),
        keyHeights = keys.map(LatinImeKeyPosition::height).toIntArray(),
        keyCharCodes = keys.map(LatinImeKeyPosition::charCode).toIntArray(),
        sweetSpotCenterX = keys.map { it.centerX.toFloat() }.toFloatArray(),
        sweetSpotCenterY = keys.map { it.centerY.toFloat() }.toFloatArray(),
        sweetSpotRadii = keys.map { min(it.width, it.height).coerceAtLeast(1) * 0.55f }.toFloatArray()
    )
}

/**
 * Lifecycle-safe Kotlin facade over the original LatinIME JNI dictionary engine.
 * Dictionary files are opened from disk because the native engine uses mmap().
 */
class LegacyLatinImeEngine : AutoCloseable {
    companion object {
        const val MAX_WORD_LENGTH = 48
        const val MAX_SUGGESTIONS = 16
        const val MAX_ALTERNATIVES = 16
        private const val TYPED_LETTER_MULTIPLIER = 2
        private const val FULL_WORD_MULTIPLIER = 2
    }

    private val dictionaryApi = BinaryDictionary()
    private val proximityApi = ProximityInfo()
    private var dictionaryHandle = 0
    private var proximityHandle = 0

    val hasDictionary: Boolean
        @Synchronized get() = dictionaryHandle > 0

    val hasProximityLayout: Boolean
        @Synchronized get() = proximityHandle > 0

    @Synchronized
    fun openDictionary(file: File, offset: Long = 0L): Boolean {
        closeDictionaryInternal()
        if (!file.isFile || !file.canRead() || offset < 0L) return false

        val fileSize = file.length()
        if (fileSize < 5L || offset >= fileSize) return false
        val dictionarySize = fileSize - offset
        val handle = runCatching {
            dictionaryApi.openNative(
                file.absolutePath,
                offset,
                dictionarySize,
                TYPED_LETTER_MULTIPLIER,
                FULL_WORD_MULTIPLIER,
                MAX_WORD_LENGTH,
                MAX_SUGGESTIONS,
                MAX_ALTERNATIVES
            )
        }.getOrDefault(0)

        if (handle <= 0) return false
        dictionaryHandle = handle
        return true
    }

    @Synchronized
    fun configureProximity(layout: LatinImeProximityLayout): Boolean {
        val keyCount = layout.keyCharCodes.size
        if (keyCount == 0 || keyCount > 64 || layout.maxProximityCharsSize <= 0) return false
        if (layout.displayWidth <= 0 || layout.displayHeight <= 0) return false
        if (layout.gridWidth <= 0 || layout.gridHeight <= 0) return false

        val expectedProximitySize = layout.gridWidth.toLong() *
            layout.gridHeight.toLong() * layout.maxProximityCharsSize.toLong()
        if (expectedProximitySize > Int.MAX_VALUE ||
            layout.proximityChars.size != expectedProximitySize.toInt()
        ) return false

        val keyArraysMatch = listOf(
            layout.keyXCoordinates.size,
            layout.keyYCoordinates.size,
            layout.keyWidths.size,
            layout.keyHeights.size,
            layout.sweetSpotCenterX.size,
            layout.sweetSpotCenterY.size,
            layout.sweetSpotRadii.size
        ).all { it == keyCount }
        if (!keyArraysMatch) return false
        if (layout.keyWidths.any { it <= 0 } || layout.keyHeights.any { it <= 0 }) return false
        if (layout.sweetSpotRadii.any { it < 0f || !it.isFinite() }) return false
        if (layout.sweetSpotCenterX.any { !it.isFinite() } ||
            layout.sweetSpotCenterY.any { !it.isFinite() }
        ) return false

        closeProximityInternal()
        val handle = runCatching {
            proximityApi.setProximityInfoNative(
                layout.maxProximityCharsSize,
                layout.displayWidth,
                layout.displayHeight,
                layout.gridWidth,
                layout.gridHeight,
                layout.proximityChars,
                keyCount,
                layout.keyXCoordinates,
                layout.keyYCoordinates,
                layout.keyWidths,
                layout.keyHeights,
                layout.keyCharCodes,
                layout.sweetSpotCenterX,
                layout.sweetSpotCenterY,
                layout.sweetSpotRadii
            )
        }.getOrDefault(0)

        if (handle <= 0) return false
        proximityHandle = handle
        return true
    }

    @Synchronized
    fun getSuggestions(
        keyCodesByPosition: List<IntArray>,
        xCoordinates: IntArray,
        yCoordinates: IntArray
    ): List<LatinImeCandidate> {
        if (dictionaryHandle <= 0 || proximityHandle <= 0) return emptyList()
        val typedLength = keyCodesByPosition.size
        if (typedLength == 0 || typedLength > MAX_WORD_LENGTH) return emptyList()
        if (xCoordinates.size < typedLength || yCoordinates.size < typedLength) return emptyList()

        val inputCodes = IntArray(MAX_WORD_LENGTH * MAX_ALTERNATIVES)
        keyCodesByPosition.forEachIndexed { index, alternatives ->
            alternatives.take(MAX_ALTERNATIVES).forEachIndexed { alternativeIndex, code ->
                inputCodes[index * MAX_ALTERNATIVES + alternativeIndex] = code
            }
        }

        val x = IntArray(MAX_WORD_LENGTH)
        val y = IntArray(MAX_WORD_LENGTH)
        xCoordinates.copyInto(x, endIndex = minOf(xCoordinates.size, MAX_WORD_LENGTH))
        yCoordinates.copyInto(y, endIndex = minOf(yCoordinates.size, MAX_WORD_LENGTH))

        val output = CharArray(MAX_SUGGESTIONS * MAX_WORD_LENGTH)
        val frequencies = IntArray(MAX_SUGGESTIONS)
        val count = runCatching {
            dictionaryApi.getSuggestionsNative(
                dictionaryHandle,
                proximityHandle,
                x,
                y,
                inputCodes,
                typedLength,
                0,
                output,
                frequencies
            )
        }.getOrDefault(0).coerceIn(0, MAX_SUGGESTIONS)

        return decodeCandidates(output, frequencies, count)
    }

    @Synchronized
    fun getBigrams(previousWord: String): List<LatinImeCandidate> {
        if (dictionaryHandle <= 0 || previousWord.isEmpty()) return emptyList()
        val output = CharArray(MAX_SUGGESTIONS * MAX_WORD_LENGTH)
        val frequencies = IntArray(MAX_SUGGESTIONS)
        val previousChars = previousWord.take(MAX_WORD_LENGTH).toCharArray()
        val count = runCatching {
            dictionaryApi.getBigramsNative(
                dictionaryHandle,
                previousChars,
                previousChars.size,
                IntArray(MAX_ALTERNATIVES),
                0,
                output,
                frequencies,
                MAX_WORD_LENGTH,
                MAX_SUGGESTIONS,
                MAX_ALTERNATIVES
            )
        }.getOrDefault(0).coerceIn(0, MAX_SUGGESTIONS)
        return decodeCandidates(output, frequencies, count)
    }

    @Synchronized
    fun isValidWord(word: String): Boolean {
        if (dictionaryHandle <= 0 || word.isEmpty() || word.length > MAX_WORD_LENGTH) return false
        return runCatching {
            dictionaryApi.isValidWordNative(dictionaryHandle, word.toCharArray(), word.length)
        }.getOrDefault(false)
    }

    @Synchronized
    override fun close() {
        closeDictionaryInternal()
        closeProximityInternal()
    }

    private fun closeDictionaryInternal() {
        val handle = dictionaryHandle
        dictionaryHandle = 0
        if (handle > 0) runCatching { dictionaryApi.closeNative(handle) }
    }

    private fun closeProximityInternal() {
        val handle = proximityHandle
        proximityHandle = 0
        if (handle > 0) runCatching { proximityApi.releaseProximityInfoNative(handle) }
    }

    private fun decodeCandidates(
        output: CharArray,
        frequencies: IntArray,
        count: Int
    ): List<LatinImeCandidate> = buildList(count) {
        for (index in 0 until count) {
            val start = index * MAX_WORD_LENGTH
            val end = (start until start + MAX_WORD_LENGTH)
                .firstOrNull { output[it] == '\u0000' }
                ?: (start + MAX_WORD_LENGTH)
            val word = String(output, start, end - start)
            if (word.isNotEmpty()) add(LatinImeCandidate(word, frequencies[index]))
        }
    }
}