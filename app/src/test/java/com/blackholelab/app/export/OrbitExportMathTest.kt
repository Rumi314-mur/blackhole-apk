package com.blackholelab.app.export

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.max

/**
 * Pure JVM tests for Stage 5 poster sizing and seamless 360-frame orbit video math.
 */
class OrbitExportMathTest {

    @Test
    fun posterDimensions_alwaysProduceEven3840LongEdge() {
        val (lw, lh) = ExportMath.computePosterDimensions(16, 9)
        assertEquals(3840, max(lw, lh))
        assertEquals(0, lw % 2)
        assertEquals(0, lh % 2)
        assertEquals(2160, lh)

        val (pw, ph) = ExportMath.computePosterDimensions(1080, 2400)
        assertEquals(3840, max(pw, ph))
        assertEquals(0, pw % 2)
        assertEquals(0, ph % 2)
        assertTrue(ph > pw)
    }

    @Test
    fun orbitVideo_spans360DistinctFramesWithoutDuplicatingStartFrame() {
        val total = ExportMath.ORBIT_VIDEO_TOTAL_FRAMES
        assertEquals(360, total)
        val startYaw = 0.35f
        val first = ExportMath.orbitYawRad(startYaw, 0, total)
        val last = ExportMath.orbitYawRad(startYaw, total - 1, total)

        assertEquals(startYaw, first, 1e-6f)
        // Frame 359 must stop 1 step (2*pi/360) short of startYaw + 2*pi so frame 0 is not duplicated
        val expectedLast = (startYaw + 2.0 * PI * (359.0 / 360.0)).toFloat()
        assertEquals(expectedLast, last, 1e-5f)
        assertTrue(last < startYaw + (2.0 * PI).toFloat() - 0.01f)
    }
}
