package com.sayalighate.camera.model

import android.view.Surface
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class SensorsTest {
    @Test
    fun surfaceRotationCoversAllQuadrants() {
        assertEquals(Surface.ROTATION_0, Sensors.surfaceRotation(0))
        assertEquals(Surface.ROTATION_0, Sensors.surfaceRotation(350))
        assertEquals(Surface.ROTATION_270, Sensors.surfaceRotation(90))
        assertEquals(Surface.ROTATION_180, Sensors.surfaceRotation(180))
        assertEquals(Surface.ROTATION_90, Sensors.surfaceRotation(270))
    }

    @Test
    fun surfaceRotationUnknownIsNull() {
        assertNull(Sensors.surfaceRotation(-1))
    }

    @Test
    fun rollIsZeroWhenUprightAndPositiveWhenTiltedRight() {
        assertEquals(0f, Sensors.rollDegrees(0f, 9.8f), 0.001f)
        assertEquals(45f, Sensors.rollDegrees(5f, 5f), 0.001f)
        assertEquals(-45f, Sensors.rollDegrees(-5f, 5f), 0.001f)
    }

    @Test
    fun smoothMovesPartWayToTarget() {
        assertEquals(2.5f, Sensors.smooth(0f, 10f, 0.25f), 0.001f)
    }
}
