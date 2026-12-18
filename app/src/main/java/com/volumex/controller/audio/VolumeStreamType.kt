package com.volumex.controller.audio

import android.media.AudioManager
import androidx.annotation.StringRes
import com.example.R

enum class VolumeStreamType(
    val id: String,
    val streamId: Int,
    @StringRes val titleRes: Int,
    @StringRes val descriptionRes: Int
) {
    MEDIA(
        id = "media",
        streamId = AudioManager.STREAM_MUSIC,
        titleRes = R.string.stream_media,
        descriptionRes = R.string.stream_media_desc
    ),
    RINGTONE(
        id = "ringtone",
        streamId = AudioManager.STREAM_RING,
        titleRes = R.string.stream_ringtone,
        descriptionRes = R.string.stream_ringtone_desc
    ),
    NOTIFICATION(
        id = "notification",
        streamId = AudioManager.STREAM_NOTIFICATION,
        titleRes = R.string.stream_notification,
        descriptionRes = R.string.stream_notification_desc
    ),
    ALARM(
        id = "alarm",
        streamId = AudioManager.STREAM_ALARM,
        titleRes = R.string.stream_alarm,
        descriptionRes = R.string.stream_alarm_desc
    ),
    SYSTEM(
        id = "system",
        streamId = AudioManager.STREAM_SYSTEM,
        titleRes = R.string.stream_system,
        descriptionRes = R.string.stream_system_desc
    ),
    CALL(
        id = "call",
        streamId = AudioManager.STREAM_VOICE_CALL,
        titleRes = R.string.stream_call,
        descriptionRes = R.string.stream_call_desc
    );

    companion object {
        fun fromId(id: String): VolumeStreamType? = entries.find { it.id == id }
    }
}
