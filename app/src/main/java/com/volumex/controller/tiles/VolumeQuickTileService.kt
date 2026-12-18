package com.volumex.controller.tiles

import android.app.PendingIntent
import android.content.Intent
import android.graphics.drawable.Icon
import android.os.Build
import android.service.quicksettings.Tile
import android.service.quicksettings.TileService
import com.example.R
import com.volumex.controller.audio.VolumeController
import com.volumex.controller.ui.QuickVolumePanelActivity

/**
 * Native Android Quick Settings Tile giving instant access to VolumeX controls
 * directly from the pull-down notification shade.
 */
class VolumeQuickTileService : TileService() {

    override fun onStartListening() {
        super.onStartListening()
        updateTileState()
    }

    override fun onClick() {
        super.onClick()
        val intent = Intent(this, QuickVolumePanelActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            val pendingIntent = PendingIntent.getActivity(
                this,
                201,
                intent,
                PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
            )
            startActivityAndCollapse(pendingIntent)
        } else {
            @Suppress("DEPRECATION")
            startActivityAndCollapse(intent)
        }
    }

    private fun updateTileState() {
        val tile = qsTile ?: return
        val media = VolumeController(this).readSnapshot().media
        tile.label = getString(R.string.tile_label)
        tile.state = if (media.isMuted) Tile.STATE_INACTIVE else Tile.STATE_ACTIVE
        tile.icon = Icon.createWithResource(
            this,
            if (media.isMuted) R.drawable.ic_volumex_muted else R.drawable.ic_volumex_notification
        )
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            tile.subtitle = if (media.isMuted) {
                getString(R.string.muted_status)
            } else {
                getString(R.string.tile_subtitle_format, media.percentage)
            }
        }
        tile.updateTile()
    }
}
