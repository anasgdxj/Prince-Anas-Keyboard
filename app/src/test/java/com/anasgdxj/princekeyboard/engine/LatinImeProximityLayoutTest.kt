package com.anasgdxj.princekeyboard.engine

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class LatinImeProximityLayoutTest {
    @Test
    fun createsExactGridBufferAndParallelKeyArrays() {
        val layout = buildLatinImeProximityLayout(
            1200,
            400,
            listOf(
                LatinImeKeyPosition('a'.code, 100, 100, 80, 60),
                LatinImeKeyPosition('s'.code, 200, 100, 80, 60),
                LatinImeKeyPosition('d'.code, 300, 100, 80, 60)
            )
        )

        assertNotNull(layout)
        layout!!
        assertEquals(layout.gridWidth * layout.gridHeight * layout.maxProximityCharsSize,
            layout.proximityChars.size)
        assertEquals(3, layout.keyCharCodes.size)
        assertEquals(layout.keyCharCodes.size, layout.keyXCoordinates.size)
        assertEquals(layout.keyCharCodes.size, layout.keyYCoordinates.size)
        assertEquals(layout.keyCharCodes.size, layout.keyWidths.size)
        assertEquals(layout.keyCharCodes.size, layout.keyHeights.size)
    }

    @Test
    fun primaryCharacterAlwaysOccupiesFirstAlternative() {
        val layout = buildLatinImeProximityLayout(
            400,
            200,
            listOf(
                LatinImeKeyPosition('a'.code, 80, 80, 60, 50),
                LatinImeKeyPosition('s'.code, 150, 80, 60, 50)
            )
        )!!

        val alternatives = layout.proximityCodesAt(90, 80, 'z'.code)
        assertEquals('z'.code, alternatives[0])
        assertTrue(alternatives.drop(1).filter { it > 0 }.size <= layout.maxProximityCharsSize - 1)
    }

    @Test
    fun ignoresInvalidAndDuplicateKeyGeometry() {
        val layout = buildLatinImeProximityLayout(
            400,
            200,
            listOf(
                LatinImeKeyPosition('a'.code, 80, 80, 60, 50),
                LatinImeKeyPosition('a'.code, 90, 90, 40, 40),
                LatinImeKeyPosition(0, 150, 80, 60, 50),
                LatinImeKeyPosition(200, 200, 80, 60, 50),
                LatinImeKeyPosition('s'.code, 150, 80, 0, 50)
            )
        )!!

        assertArrayEquals(intArrayOf('a'.code), layout.keyCharCodes)
    }

    @Test
    fun invalidCanvasOrEmptyKeySetReturnsNull() {
        assertNull(buildLatinImeProximityLayout(0, 200, emptyList()))
        assertNull(buildLatinImeProximityLayout(400, 200, emptyList()))
    }
}
