package com.anasgdxj.princekeyboard.engine

const val MAX_ALTERNATIVES = 16

data class LatinImeKeyPosition(
    val charCode: Int,
    val centerX: Int,
    val centerY: Int,
    val width: Int,
    val height: Int,
)

class LatinImeProximityLayout(
    val maxProximityCharsSize: Int,
    val displayWidth: Int,
    val displayHeight: Int,
    val gridWidth: Int,
    val gridHeight: Int,
    private val proximityChars: IntArray,
) {
    fun rawProximityChars(): IntArray = proximityChars.copyOf()

    fun proximityCodesAt(x: Int, y: Int, primaryCharCode: Int): List<Int> {
        val result = mutableListOf(primaryCharCode)
        val cw = (displayWidth + gridWidth - 1) / gridWidth
        val ch = (displayHeight + gridHeight - 1) / gridHeight
        if (cw <= 0 || ch <= 0) return result
        val cellX = (x / cw).coerceIn(0, gridWidth - 1)
        val cellY = (y / ch).coerceIn(0, gridHeight - 1)
        val start = (cellY * gridWidth + cellX) * maxProximityCharsSize
        for (i in 0 until maxProximityCharsSize) {
            if (result.size >= MAX_ALTERNATIVES) break
            val candidate = proximityChars[start + i]
            if (candidate <= 0 || result.contains(candidate)) continue
            result.add(candidate)
        }
        return result
    }
}

fun buildLatinImeProximityLayout(
    displayWidth: Int,
    displayHeight: Int,
    keyPositions: List<LatinImeKeyPosition>,
): LatinImeProximityLayout? {
    if (displayWidth <= 0 || displayHeight <= 0) return null

    val seen = mutableSetOf<Int>()
    val keys = mutableListOf<LatinImeKeyPosition>()
    for (pos in keyPositions) {
        if (pos.charCode !in 1..127) continue
        if (pos.width <= 0 || pos.height <= 0) continue
        if (!seen.add(pos.charCode)) continue
        keys.add(pos)
        if (keys.size >= 64) break
    }
    if (keys.isEmpty()) return null

    val maxProximityCharsSize = MAX_ALTERNATIVES
    val gridWidth = displayWidth.coerceIn(1, 12)
    val gridHeight = displayHeight.coerceIn(1, 5)
    val cellWidth = (displayWidth + gridWidth - 1) / gridWidth
    val cellHeight = (displayHeight + gridHeight - 1) / gridHeight
    val proximityChars = IntArray(gridWidth * gridHeight * maxProximityCharsSize)

    for (gridY in 0 until gridHeight) {
        for (gridX in 0 until gridWidth) {
            val sampleX = (gridX * cellWidth + cellWidth / 2).coerceAtMost(displayWidth - 1)
            val sampleY = (gridY * cellHeight + cellHeight / 2).coerceAtMost(displayHeight - 1)
            val nearest = keys.sortedBy { key ->
                val ax = (sampleX - key.centerX).toDouble() / key.width.coerceAtLeast(1)
                val ay = (sampleY - key.centerY).toDouble() / key.height.coerceAtLeast(1)
                ax * ax + ay * ay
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
    )
}
