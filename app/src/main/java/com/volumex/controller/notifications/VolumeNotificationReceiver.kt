package com.volumex.controller.notifications

import android.content.BroadcastReceiver
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.service.quicksettings.TileService
import com.volumex.controller.audio.HapticFeedbackHelper
import com.volumex.controller.audio.VolumeController
import com.volumex.controller.audio.VolumeStreamType
import com.volumex.controller.settings.SettingsRepository
import com.volumex.controller.tiles.VolumeQuickTileService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

class VolumeNotificationReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent?) {
        val action = intent?.action ?: return
        val pendingResult = goAsync()
        val appContext = context.applicationContext

        CoroutineScope(Dispatchers.IO).launch {
            try {
                val controller = VolumeController(appContext)
                val settings = SettingsRepository(appContext).settingsFlow.first()
                val haptic = HapticFeedbackHelper(appContext)

                when (action) {
                    VolumeNotificationHelper.ACTION_VOLUME_UP -> {
                        controller.adjustStreamByStep(VolumeStreamType.MEDIA, +1)
                        haptic.tick(settings.vibrationEnabled)
                    }
                    VolumeNotificationHelper.ACTION_VOLUME_DOWN -> {
                        controller.adjustStreamByStep(VolumeStreamType.MEDIA, -1)
                        haptic.tick(settings.vibrationEnabled)
                    }
                    VolumeNotificationHelper.ACTION_TOGGLE_MUTE -> {
                        controller.toggleMute(VolumeStreamType.MEDIA)
                        haptic.tick(settings.vibrationEnabled)
                    }
                }

                if (settings.persistentNotificationEnabled || settings.floatingEnabled) {
                    VolumeNotificationHelper.updateNotificationIfPermitted(
                        appContext,
                        showControls = settings.notificationControlsEnabled,
                        floatingActive = settings.floatingEnabled
                    )
                }

                runCatching {
                    TileService.requestListeningState(
                        appContext,
                        ComponentName(appContext, VolumeQuickTileService::class.java)
                    )
                }
            } finally {
                pendingResult.finish()
            }
        }
    }
}
