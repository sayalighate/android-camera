package com.sayalighate.camera.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ProMathTest {
    @Test
    fun shutterLabelsUseFractionsBelowOneSecond() {
        assertEquals("1/125", ProMath.shutterLabel(8_000_000L))
        assertEquals("1/60", ProMath.shutterLabel(16_666_667L))
        assertEquals("1/8000", ProMath.shutterLabel(125_000L))
    }

    @Test
    fun shutterLabelsUseSecondsFromOneSecond() {
        assertEquals("1s", ProMath.shutterLabel(1_000_000_000L))
        assertEquals("10s", ProMath.shutterLabel(10_000_000_000L))
        assertEquals("1.5s", ProMath.shutterLabel(1_500_000_000L))
    }

    @Test
    fun shutterStopsStayInsideRangeAndAscend() {
        val stops = ProMath.shutterStops(minNs = 1_000_000L, maxNs = 1_000_000_000L)
        assertTrue(stops.all { it in 1_000_000L..1_000_000_000L })
        assertEquals(stops.sorted(), stops)
        assertEquals(1_000_000L, stops.first())
        assertEquals(1_000_000_000L, stops.last())
    }

    @Test
    fun shutterStopsNeverEmpty() {
        assertEquals(listOf(300_000L), ProMath.shutterStops(300_000L, 310_000L))
    }

    @Test
    fun nearestIndexPicksClosestStop() {
        val stops = listOf(1L, 10L, 100L)
        assertEquals(1, ProMath.nearestIndex(stops, 20L))
        assertEquals(2, ProMath.nearestIndex(stops, 1000L))
    }

    @Test
    fun isoStopsIncludeDeviceLimits() {
        val stops = ProMath.isoStops(min = 64, max = 3000)
        assertEquals(64, stops.first())
        assertEquals(3000, stops.last())
        assertTrue(100 in stops && 1600 in stops)
    }

    @Test
    fun evLabelShowsSignAndZero() {
        assertEquals("0.0", ProMath.evLabel(0, 0.33f))
        assertEquals("+0.7", ProMath.evLabel(2, 0.33f))
        assertEquals("-1.0", ProMath.evLabel(-3, 0.33f))
    }

    @Test
    fun focusLabelShowsInfinityAndCentimeters() {
        assertEquals("\u221E", ProMath.focusLabel(0f))
        assertEquals("10 cm", ProMath.focusLabel(10f))
    }

    @Test
    fun zoomStopsIncludeUltraWideWhenAvailable() {
        assertEquals(listOf(0.6f, 1f, 2f, 3f, 5f), ProMath.zoomStops(0.6f, 5f))
        assertEquals(listOf(1f, 2f), ProMath.zoomStops(1f, 2.5f))
    }

    @Test
    fun zoomLabelDropsTrailingZero() {
        assertEquals("2x", ProMath.zoomLabel(2f))
        assertEquals("0.6x", ProMath.zoomLabel(0.6f))
    }
}
