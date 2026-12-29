package com.sayalighate.camera.model

import org.junit.Assert.assertEquals
import org.junit.Test

class SavePathTest {
    @Test
    fun keepsSimpleNames() {
        assertEquals("My Trip_2026-01", SavePath.sanitize("My Trip_2026-01"))
    }

    @Test
    fun stripsPathSeparatorsAndDots() {
        assertEquals("etcpasswd", SavePath.sanitize("../etc/passwd"))
        assertEquals("a b", SavePath.sanitize("a\\b".replace('\\', ' ')))
    }

    @Test
    fun blankFallsBackToDefault() {
        assertEquals(SavePath.DEFAULT_FOLDER, SavePath.sanitize("   "))
        assertEquals(SavePath.DEFAULT_FOLDER, SavePath.sanitize("///"))
    }

    @Test
    fun longNamesAreTrimmedToLimit() {
        assertEquals(SavePath.MAX_LENGTH, SavePath.sanitize("x".repeat(100)).length)
    }

    @Test
    fun photoAndVideoPathsUseMatchingRoots() {
        assertEquals("DCIM/Lumen", SavePath.photoPath(SaveRoot.DCIM, "Lumen"))
        assertEquals("DCIM/Lumen", SavePath.videoPath(SaveRoot.DCIM, "Lumen"))
        assertEquals("Pictures/Trips", SavePath.photoPath(SaveRoot.PICTURES, "Trips"))
        assertEquals("Movies/Trips", SavePath.videoPath(SaveRoot.PICTURES, "Trips"))
    }
}
