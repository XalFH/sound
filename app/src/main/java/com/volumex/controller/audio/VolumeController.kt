package com.volumex.controller.audio

import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.database.ContentObserver
import android.media.AudioManager
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.core.content.ContextCompat
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlin.math.roundToInt

/**
 * Real Android AudioManager controller with live system volume synchronization.
 * Respects DND, fixed-volume devices, and API-level restrictions honestly.
 */
class VolumeController(private val context: Context) {

    private val audioManager =
        context.applicationContext.getSystemService(Context.AUDIO_SERVICE) as AudioManager
    private val notificationManager =
        context.applicationContext.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

    private val previousNonZeroVolume = mutableMapOf<VolumeStreamType, Int>()
    private val _snapshot = MutableStateFlow(readSnapshot())
    val snapshot: StateFlow<VolumeSnapshot> = _snapshot.asStateFlow()

    private var receiversRegistered = false

    private val volumeBroadcastReceiver = object : BroadcastReceiver() {
        override fun onReceive(ctx: Context?, intent: Intent?) {
            refresh()
        }
    }

    private val settingsObserver = object : ContentObserver(Handler(Looper.getMainLooper())) {
        override fun onChange(selfChange: Boolean) {
            refresh()
        }
    }

    fun startObserving() {
        if (receiversRegistered) return
        val filter = IntentFilter().apply {
            addAction(ACTION_VOLUME_CHANGED)
            addAction(AudioManager.RINGER_MODE_CHANGED_ACTION)
            addAction(NotificationManager.ACTION_INTERRUPTION_FILTER_CHANGED)
            addAction(NotificationManager.ACTION_NOTIFICATION_POLICY_ACCESS_GRANTED_CHANGED)
        }
        ContextCompat.registerReceiver(
            context.applicationContext,
            volumeBroadcastReceiver,
            filter,
            ContextCompat.RECEIVER_NOT_EXPORTED
        )
        runCatching {
            context.applicationContext.contentResolver.registerContentObserver(
                Settings.System.CONTENT_URI,
                true,
                settingsObserver
            )
        }
        receiversRegistered = true
        refresh()
    }

    fun stopObserving() {
        if (!receiversRegistered) return
        runCatching {
            context.applicationContext.unregisterReceiver(volumeBroadcastReceiver)
        }
        runCatching {
            context.applicationContext.contentResolver.unregisterContentObserver(settingsObserver)
        }
        receiversRegistered = false
    }

    fun refresh(): VolumeSnapshot {
        val latest = readSnapshot()
        _snapshot.value = latest
        return latest
    }

    fun readSnapshot(): VolumeSnapshot {
        val isFixed = audioManager.isVolumeFixed
        val interruptionFilter = notificationManager.currentInterruptionFilter
        val isDndActive = interruptionFilter != NotificationManager.INTERRUPTION_FILTER_ALL &&
            interruptionFilter != NotificationManager.INTERRUPTION_FILTER_UNKNOWN
        val hasDndAccess = notificationManager.isNotificationPolicyAccessGranted
        val mode = audioManager.mode
        val isInCall = mode == AudioManager.MODE_IN_CALL ||
            mode == AudioManager.MODE_IN_COMMUNICATION ||
            mode == AudioManager.MODE_RINGTONE

        val map = VolumeStreamType.entries.associateWith { type ->
            val max = runCatching { audioManager.getStreamMaxVolume(type.streamId) }.getOrDefault(0).coerceAtLeast(1)
            val min = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                runCatching { audioManager.getStreamMinVolume(type.streamId) }.getOrDefault(0)
            } else {
                0
            }.coerceIn(0, max - 1)
            val rawCurrent = runCatching { audioManager.getStreamVolume(type.streamId) }
                .getOrDefault(min)
                .coerceIn(min, max)

            if (rawCurrent > min) {
                previousNonZeroVolume[type] = rawCurrent
            }

            val isStreamMuted = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                runCatching { audioManager.isStreamMute(type.streamId) }.getOrDefault(rawCurrent == 0)
            } else {
                rawCurrent == 0
            }

            val percentage = calculatePercentage(rawCurrent, min, max)
            val isDndBlocked = isDndActive && !hasDndAccess &&
                (type == VolumeStreamType.RINGTONE || type == VolumeStreamType.NOTIFICATION || type == VolumeStreamType.SYSTEM)

            val restriction = when {
                isFixed -> StreamRestriction.FIXED_VOLUME
                isDndBlocked -> StreamRestriction.DND_ACTIVE
                type == VolumeStreamType.CALL && !isInCall -> StreamRestriction.CALL_CONTEXT_ONLY
                else -> StreamRestriction.NONE
            }

            val isAdjustable = !isFixed && !isDndBlocked

            StreamVolumeInfo(
                type = type,
                current = rawCurrent,
                min = min,
                max = max,
                percentage = if (isStreamMuted && rawCurrent == 0) 0 else percentage,
                isMuted = isStreamMuted || rawCurrent == 0,
                isAdjustable = isAdjustable,
                restriction = restriction
            )
        }

        return VolumeSnapshot(
            streams = map,
            isDndActive = isDndActive,
            hasDndPolicyAccess = hasDndAccess,
            isVolumeFixed = isFixed,
            isInCallContext = isInCall
        )
    }

    fun setStreamVolumePercent(type: VolumeStreamType, percent: Int): VolumeOperationResult {
        val currentInfo = readSnapshot().get(type)
        val clamped = percent.coerceIn(0, 100)
        val targetIndex = percentageToVolume(clamped, currentInfo.min, currentInfo.max)
        return setStreamVolume(type, targetIndex)
    }

    fun setStreamVolume(type: VolumeStreamType, targetIndex: Int): VolumeOperationResult {
        val snap = readSnapshot()
        val info = snap.get(type)
        if (snap.isVolumeFixed) {
            return VolumeOperationResult.Restricted(
                "Volume is fixed or managed by an external audio device."
            )
        }
        val clamped = targetIndex.coerceIn(info.min, info.max)
        val before = info.current

        return try {
            if (clamped > info.min && info.isMuted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                // Explicitly unmute first so devices that track mute separately restore audio.
                runCatching {
                    audioManager.adjustStreamVolume(type.streamId, AudioManager.ADJUST_UNMUTE, 0)
                }
            }
            audioManager.setStreamVolume(type.streamId, clamped, 0)
            if (clamped > info.min) {
                previousNonZeroVolume[type] = clamped
            }
            val updated = refresh().get(type)
            if (before != clamped && updated.current == before && snap.isDndActive && !snap.hasDndPolicyAccess &&
                (type == VolumeStreamType.RINGTONE || type == VolumeStreamType.NOTIFICATION || type == VolumeStreamType.SYSTEM)
            ) {
                VolumeOperationResult.Restricted(
                    "Do Not Disturb is active. Android limits changing ${type.name.lowercase()} volume without permission.",
                    requiresDndAccess = true
                )
            } else {
                VolumeOperationResult.Success
            }
        } catch (e: SecurityException) {
            refresh()
            VolumeOperationResult.Restricted(
                "Android blocked changing ${type.name.lowercase()} volume. Do Not Disturb access may be required.",
                requiresDndAccess = snap.isDndActive && !snap.hasDndPolicyAccess
            )
        } catch (e: Exception) {
            refresh()
            VolumeOperationResult.Restricted(
                "Unable to change ${type.name.lowercase()} volume on this device."
            )
        }
    }

    fun adjustStreamByStep(type: VolumeStreamType, delta: Int): VolumeOperationResult {
        val info = readSnapshot().get(type)
        return setStreamVolume(type, info.current + delta)
    }

    fun toggleMute(type: VolumeStreamType): VolumeOperationResult {
        val snap = readSnapshot()
        val info = snap.get(type)
        if (snap.isVolumeFixed) {
            return VolumeOperationResult.Restricted(
                "Volume is fixed or managed by an external audio device."
            )
        }

        return if (!info.isMuted && info.current > info.min) {
            previousNonZeroVolume[type] = info.current
            try {
                if (info.min == 0) {
                    audioManager.setStreamVolume(type.streamId, 0, 0)
                } else {
                    audioManager.adjustStreamVolume(type.streamId, AudioManager.ADJUST_MUTE, 0)
                }
                refresh()
                VolumeOperationResult.Success
            } catch (e: SecurityException) {
                refresh()
                VolumeOperationResult.Restricted(
                    "Android blocked muting ${type.name.lowercase()} volume without Do Not Disturb access.",
                    requiresDndAccess = true
                )
            }
        } else {
            val restoreTarget = (previousNonZeroVolume[type] ?: (info.max / 2).coerceAtLeast(info.min + 1))
                .coerceIn(info.min.coerceAtLeast(if (info.max > 0) 1 else 0), info.max)
            setStreamVolume(type, restoreTarget)
        }
    }

    fun applyPresetLevels(levels: Map<VolumeStreamType, Int>): List<VolumeOperationResult.Restricted> {
        val restrictions = mutableListOf<VolumeOperationResult.Restricted>()
        levels.forEach { (type, percent) ->
            val result = setStreamVolumePercent(type, percent)
            if (result is VolumeOperationResult.Restricted) {
                restrictions.add(result)
            }
        }
        refresh()
        return restrictions
    }

    companion object {
        const val ACTION_VOLUME_CHANGED = "android.media.VOLUME_CHANGED_ACTION"

        fun calculatePercentage(current: Int, min: Int, max: Int): Int {
            val range = (max - min).coerceAtLeast(1)
            val clamped = current.coerceIn(min, max)
            return (((clamped - min).toFloat() / range) * 100f).roundToInt().coerceIn(0, 100)
        }

        fun percentageToVolume(percent: Int, min: Int, max: Int): Int {
            val clamped = percent.coerceIn(0, 100)
            val range = (max - min).coerceAtLeast(1)
            return (min + (clamped / 100f) * range).roundToInt().coerceIn(min, max)
        }
    }
}
