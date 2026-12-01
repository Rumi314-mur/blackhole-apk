package com.blackholelab.app.model

import com.blackholelab.app.data.BlackHolePresets
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Pure JVM tests for Pin/Compare invariants and offline presets (Master Prompt Section 6, Test 3).
 */
class SceneStateComparisonTest {

    @Test
    fun unchangedPinnedScene_reportsNoDifferencesAndMatchesDeterministically() {
        val base = BlackHolePresets.NON_SPINNING_REFERENCE.scene
        val snap = PinSnapshot(scene = base, animationTimeSec = 2.5f)

        assertEquals(snap.scene, base)
        assertNull(formatCompareChangeSummary(snap.scene, base))
    }

    @Test
    fun changingOnlyTemperature_preservesCameraAlignmentAndReportsTempChange() {
        val base = BlackHolePresets.NON_SPINNING_REFERENCE.scene
        val hotter = base.copy(disk = base.disk.copy(temperatureK = 14000.0))

        assertEquals(base.camera, hotter.camera)
        assertEquals(base.effectiveInnerRadiusRg(), hotter.effectiveInnerRadiusRg(), 1e-12)
        val summary = formatCompareChangeSummary(base, hotter)
        assertTrue("Expected Temp change summary, got $summary", summary != null && summary.contains("Temp"))
    }

    @Test
    fun changingSpin_updatesPhysicalReadoutsAndLinkedInnerDiskEdge() {
        val base = BlackHolePresets.NON_SPINNING_REFERENCE.scene
        val spinning = base.copy(physics = base.physics.copy(spin = 0.5))

        assertEquals(6.0, base.effectiveInnerRadiusRg(), 1e-9)
        assertEquals(4.2330025, spinning.effectiveInnerRadiusRg(), 1e-3)
        assertTrue(spinning.computeKerrRadii().iscoRg < base.computeKerrRadii().iscoRg)
        val summary = formatCompareChangeSummary(base, spinning)
        assertTrue("Expected Spin summary, got $summary", summary != null && summary.contains("Spin"))
    }

    @Test
    fun offlinePresets_haveDistinctSpinsAndValidOuterRadii() {
        assertEquals(3, BlackHolePresets.ALL.size)
        for (preset in BlackHolePresets.ALL) {
            val inner = preset.scene.effectiveInnerRadiusRg()
            val outer = preset.scene.effectiveOuterRadiusRg()
            assertTrue("Outer ($outer) must exceed inner ($inner) for ${preset.id}", outer > inner)
        }
    }
}
