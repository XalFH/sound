package com.volumex.controller.presets

import com.volumex.controller.audio.VolumeStreamType
import java.util.UUID

enum class PresetIcon(val id: String) {
    SILENT("silent"),
    NORMAL("normal"),
    MAX("max"),
    NIGHT("night"),
    CUSTOM("custom"),
    WORK("work"),
    MEDIA("media");

    companion object {
        fun fromId(id: String?): PresetIcon =
            entries.find { it.id == id } ?: CUSTOM
    }
}

data class VolumePreset(
    val id: String = UUID.randomUUID().toString(),
    val name: String,
    val description: String,
    val icon: PresetIcon = PresetIcon.CUSTOM,
    val levels: Map<VolumeStreamType, Int>,
    val isCustom: Boolean = false
) {
    fun summaryText(): String {
        val media = levels[VolumeStreamType.MEDIA] ?: 0
        val ring = levels[VolumeStreamType.RINGTONE] ?: 0
        val alarm = levels[VolumeStreamType.ALARM] ?: 0
        return "Media $media% · Ring $ring% · Alarm $alarm%"
    }
}

object DefaultPresets {
    val SILENT = VolumePreset(
        id = "default_silent",
        name = "Silent",
        description = "Mute media, ring, notifications & system sounds",
        icon = PresetIcon.SILENT,
        levels = mapOf(
            VolumeStreamType.MEDIA to 0,
            VolumeStreamType.RINGTONE to 0,
            VolumeStreamType.NOTIFICATION to 0,
            VolumeStreamType.SYSTEM to 0,
            VolumeStreamType.ALARM to 40
        ),
        isCustom = false
    )

    val NORMAL = VolumePreset(
        id = "default_normal",
        name = "Normal",
        description = "Balanced everyday volume for home & office",
        icon = PresetIcon.NORMAL,
        levels = mapOf(
            VolumeStreamType.MEDIA to 60,
            VolumeStreamType.RINGTONE to 70,
            VolumeStreamType.NOTIFICATION to 60,
            VolumeStreamType.ALARM to 75,
            VolumeStreamType.SYSTEM to 50
        ),
        isCustom = false
    )

    val MAXIMUM = VolumePreset(
        id = "default_max",
        name = "Maximum",
        description = "Full volume across all adjustable streams",
        icon = PresetIcon.MAX,
        levels = mapOf(
            VolumeStreamType.MEDIA to 100,
            VolumeStreamType.RINGTONE to 100,
            VolumeStreamType.NOTIFICATION to 100,
            VolumeStreamType.ALARM to 100,
            VolumeStreamType.SYSTEM to 100
        ),
        isCustom = false
    )

    val NIGHT = VolumePreset(
        id = "default_night",
        name = "Night",
        description = "Quiet evening alerts with reliable morning alarm",
        icon = PresetIcon.NIGHT,
        levels = mapOf(
            VolumeStreamType.MEDIA to 25,
            VolumeStreamType.RINGTONE to 15,
            VolumeStreamType.NOTIFICATION to 10,
            VolumeStreamType.ALARM to 80,
            VolumeStreamType.SYSTEM to 10
        ),
        isCustom = false
    )

    val ALL: List<VolumePreset> = listOf(SILENT, NORMAL, MAXIMUM, NIGHT)
}
