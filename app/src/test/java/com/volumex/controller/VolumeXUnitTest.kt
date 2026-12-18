package com.volumex.controller

import com.volumex.controller.audio.VolumeController
import com.volumex.controller.audio.VolumeStreamType
import com.volumex.controller.presets.DefaultPresets
import com.volumex.controller.presets.PresetIcon
import com.volumex.controller.presets.VolumePreset
import com.volumex.controller.settings.AppSettings
import com.volumex.controller.settings.ThemeMode
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class VolumeXUnitTest {

    @Test
    fun `percentage calculation clamps and handles min greater than zero`() {
        assertEquals(0, VolumeController.calculatePercentage(current = 0, min = 0, max = 15))
        assertEquals(100, VolumeController.calculatePercentage(current = 15, min = 0, max = 15))
        assertEquals(47, VolumeController.calculatePercentage(current = 7, min = 0, max = 15))
        assertEquals(0, VolumeController.calculatePercentage(current = 1, min = 1, max = 7))
        assertEquals(100, VolumeController.calculatePercentage(current = 7, min = 1, max = 7))
        assertEquals(50, VolumeController.calculatePercentage(current = 4, min = 1, max = 7))
    }

    @Test
    fun `percentage to volume maps accurately within stream bounds`() {
        assertEquals(0, VolumeController.percentageToVolume(0, 0, 15))
        assertEquals(15, VolumeController.percentageToVolume(100, 0, 15))
        assertEquals(8, VolumeController.percentageToVolume(50, 0, 15))
        assertEquals(1, VolumeController.percentageToVolume(0, 1, 7))
        assertEquals(7, VolumeController.percentageToVolume(100, 1, 7))
    }

    @Test
    fun `default settings use white light theme`() {
        val settings = AppSettings()
        assertEquals(ThemeMode.LIGHT, settings.themeMode)
        assertTrue(settings.floatingButtonOpacity in 0.35f..1.0f)
        assertTrue(settings.floatingButtonSizeDp in 48f..72f)
    }

    @Test
    fun `built in presets include silent normal maximum and night`() {
        val names = DefaultPresets.ALL.map { it.name }
        assertEquals(listOf("Silent", "Normal", "Maximum", "Night"), names)
        assertEquals(0, DefaultPresets.SILENT.levels[VolumeStreamType.MEDIA])
        assertEquals(100, DefaultPresets.MAXIMUM.levels[VolumeStreamType.MEDIA])
        assertEquals(PresetIcon.NIGHT, DefaultPresets.NIGHT.icon)
    }

    @Test
    fun `preset summary text formats key stream levels`() {
        val preset = VolumePreset(
            id = "p1",
            name = "Desk",
            description = "Quiet work setup",
            levels = mapOf(
                VolumeStreamType.MEDIA to 30,
                VolumeStreamType.RINGTONE to 45,
                VolumeStreamType.ALARM to 80
            )
        )
        assertEquals("Media 30% · Ring 45% · Alarm 80%", preset.summaryText())
    }
}
