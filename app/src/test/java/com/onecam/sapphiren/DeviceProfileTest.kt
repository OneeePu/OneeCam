package com.onecam.sapphiren

import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Guards the sapphiren profile against the HAL dump values in OneeCam.txt.
 * Runs on the JVM in CI (`testDebugUnitTest`).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class DeviceProfileTest {

    @Test
    fun idsMatchHalLegacyIndexes() {
        assertEquals("0", DeviceProfile.ID_BACK_MAIN)
        assertEquals("1", DeviceProfile.ID_FRONT)
        assertEquals("2", DeviceProfile.ID_BACK_ULTRA)
    }

    @Test
    fun backMainFullResIsActiveArray() {
        val first = DeviceProfile.backMainSizes.first()
        assertEquals(4000, first.width)
        assertEquals(3000, first.height)
    }

    @Test
    fun frontFullResIsActiveArray() {
        val first = DeviceProfile.frontSizes.first()
        assertEquals(2304, first.width)
        assertEquals(1728, first.height)
    }

    @Test
    fun highSpeedIncludes720p120() {
        val entry = DeviceProfile.backHighSpeedFps.entries.first { it.key.width == 1280 }
        assertEquals(720, entry.key.height)
        assertEquals(listOf(30, 120), entry.value.toList())
    }

    @Test
    fun codenameMatches() {
        assertEquals("sapphiren", DeviceProfile.CODENAME)
    }
}
