package com.sayalighate.camera.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ColorMathTest {
    @Test
    fun curveHasInterleavedPairsAndFixedEndpoints() {
        val curve = ColorMath.punchCurve()
        assertEquals(ColorMath.CURVE_POINTS * 2, curve.size)
        assertEquals(0f, curve[0], 0f)
        assertEquals(0f, curve[1], 0f)
        assertEquals(1f, curve[curve.size - 2], 0f)
        assertEquals(1f, curve[curve.size - 1], 0.0001f)
    }

    @Test
    fun curveNeverDecreases() {
        val curve = ColorMath.punchCurve()
        for (i in 1 until ColorMath.CURVE_POINTS) {
            assertTrue(curve[i * 2 + 1] >= curve[(i - 1) * 2 + 1])
            assertTrue(curve[i * 2] > curve[(i - 1) * 2])
        }
    }

    @Test
    fun punchDarkensShadowsAndBrightensHighlightsComparedToPlainSrgb() {
        assertTrue(ColorMath.contrast(0.2f) < 0.2f)
        assertTrue(ColorMath.contrast(0.8f) > 0.8f)
        assertEquals(0.5f, ColorMath.contrast(0.5f), 0.0001f)
    }

    @Test
    fun srgbEncodeMatchesKnownValues() {
        assertEquals(0f, ColorMath.srgbEncode(0f), 0f)
        assertEquals(1f, ColorMath.srgbEncode(1f), 0.0001f)
        assertEquals(0.4614f, ColorMath.srgbEncode(0.18f), 0.001f)
    }
}
