package com.volumex.controller

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.volumex.controller.audio.VolumeController
import com.volumex.controller.audio.VolumeStreamType
import com.volumex.controller.presets.DefaultPresets
import com.volumex.controller.presets.PresetIcon
import com.volumex.controller.presets.PresetRepository
import com.volumex.controller.presets.VolumePreset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class VolumeXRobolectricTest {

    @Test
    fun `preset JSON round trip preserves all custom fields`() {
        val original = listOf(
            VolumePreset(
                id = "custom_1",
                name = "Workout",
                description = "High music, quiet alerts",
                icon = PresetIcon.MEDIA,
                levels = mapOf(
                    VolumeStreamType.MEDIA to 90,
                    VolumeStreamType.RINGTONE to 20,
                    VolumeStreamType.NOTIFICATION to 10,
                    VolumeStreamType.ALARM to 60,
                    VolumeStreamType.SYSTEM to 15
                ),
                isCustom = true
            )
        )
        val json = PresetRepository.encodePresets(original)
        val decoded = PresetRepository.decodePresets(json)
        assertEquals(1, decoded.size)
        assertEquals("Workout", decoded[0].name)
        assertEquals(PresetIcon.MEDIA, decoded[0].icon)
        assertEquals(90, decoded[0].levels[VolumeStreamType.MEDIA])
        assertTrue(decoded[0].isCustom)
    }

    @Test
    fun `volume controller reads adjusts mutes and applies presets`() {
        val context = ApplicationProvider.getApplicationContext<Context>()
        val controller = VolumeController(context)

        controller.setStreamVolumePercent(VolumeStreamType.MEDIA, 50)
        val mid = controller.readSnapshot().media
        assertFalse(mid.isMuted)
        assertTrue("Expected media percentage near 50, got ${mid.percentage}", mid.percentage in 40..60)

        controller.adjustStreamByStep(VolumeStreamType.MEDIA, +1)
        val higher = controller.readSnapshot().media
        assertTrue(higher.current >= mid.current)

        controller.toggleMute(VolumeStreamType.MEDIA)
        val muted = controller.readSnapshot().media
        assertTrue(muted.isMuted)

        controller.toggleMute(VolumeStreamType.MEDIA)
        val restored = controller.readSnapshot().media
        assertFalse(restored.isMuted)
        assertEquals(higher.current, restored.current)

        controller.applyPresetLevels(DefaultPresets.MAXIMUM.levels)
        assertEquals(100, controller.readSnapshot().media.percentage)
    }
}
