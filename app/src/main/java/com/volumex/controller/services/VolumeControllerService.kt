package com.volumex.controller.services

import android.annotation.SuppressLint
import android.app.Service
import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.graphics.Color
import android.graphics.PixelFormat
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.os.Build
import android.os.IBinder
import android.provider.Settings
import android.service.quicksettings.TileService
import android.util.TypedValue
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.view.ViewConfiguration
import android.view.WindowManager
import android.widget.FrameLayout
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.SeekBar
import android.widget.TextView
import androidx.core.content.ContextCompat
import com.example.MainActivity
import com.example.R
import com.volumex.controller.audio.HapticFeedbackHelper
import com.volumex.controller.audio.VolumeController
import com.volumex.controller.audio.VolumeStreamType
import com.volumex.controller.notifications.VolumeNotificationHelper
import com.volumex.controller.settings.AppSettings
import com.volumex.controller.settings.SettingsRepository
import com.volumex.controller.tiles.VolumeQuickTileService
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * Lightweight foreground service managing the optional persistent volume notification
 * and draggable floating volume button + compact white overlay panel.
 */
class VolumeControllerService : Service() {

    private val serviceScope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)

    private lateinit var windowManager: WindowManager
    private lateinit var volumeController: VolumeController
    private lateinit var settingsRepository: SettingsRepository
    private lateinit var hapticHelper: HapticFeedbackHelper

    private var currentSettings: AppSettings = AppSettings()

    private var bubbleView: View? = null
    private var bubbleIcon: ImageView? = null
    private var bubbleParams: WindowManager.LayoutParams? = null

    private var panelView: View? = null
    private var panelPercentText: TextView? = null
    private var panelSeekBar: SeekBar? = null
    private var panelMuteButton: TextView? = null

    override fun onCreate() {
        super.onCreate()
        windowManager = getSystemService(Context.WINDOW_SERVICE) as WindowManager
        volumeController = VolumeController(this)
        settingsRepository = SettingsRepository(this)
        hapticHelper = HapticFeedbackHelper(this)
        volumeController.startObserving()

        serviceScope.launch {
            settingsRepository.settingsFlow
                .distinctUntilChanged()
                .collectLatest { settings ->
                    currentSettings = settings
                    reconcileState(settings)
                }
        }

        serviceScope.launch {
            volumeController.snapshot.collectLatest { snap ->
                val media = snap.media
                bubbleIcon?.setImageResource(
                    if (media.isMuted) R.drawable.ic_volumex_muted else R.drawable.ic_volumex_notification
                )
                panelPercentText?.text = if (media.isMuted) "Muted · 0%" else "${media.percentage}%"
                panelSeekBar?.let { seek ->
                    if (seek.progress != media.percentage) {
                        seek.progress = media.percentage
                    }
                }
                panelMuteButton?.text = if (media.isMuted) "Unmute" else "Mute"
                if (currentSettings.persistentNotificationEnabled || currentSettings.floatingEnabled) {
                    VolumeNotificationHelper.updateNotificationIfPermitted(
                        this@VolumeControllerService,
                        showControls = currentSettings.notificationControlsEnabled,
                        floatingActive = bubbleView != null
                    )
                }
                runCatching {
                    TileService.requestListeningState(
                        this@VolumeControllerService,
                        ComponentName(this@VolumeControllerService, VolumeQuickTileService::class.java)
                    )
                }
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            removeOverlayViews()
            stopForegroundCompat()
            stopSelf()
            return START_NOT_STICKY
        }

        startForegroundSafely(currentSettings)
        return START_STICKY
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        removeOverlayViews()
        volumeController.stopObserving()
        serviceScope.cancel()
        super.onDestroy()
    }

    private fun startForegroundSafely(settings: AppSettings) {
        val notification = VolumeNotificationHelper.buildNotification(
            context = this,
            showControls = settings.notificationControlsEnabled,
            floatingActive = settings.floatingEnabled && canDrawOverlays()
        )
        runCatching {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
                startForeground(
                    VolumeNotificationHelper.NOTIFICATION_ID,
                    notification,
                    ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
                )
            } else {
                startForeground(VolumeNotificationHelper.NOTIFICATION_ID, notification)
            }
        }
    }

    private fun stopForegroundCompat() {
        runCatching {
            stopForeground(STOP_FOREGROUND_REMOVE)
        }
    }

    private fun reconcileState(settings: AppSettings) {
        val wantsFloating = settings.floatingEnabled && canDrawOverlays()
        val wantsNotification = settings.persistentNotificationEnabled

        if (!wantsFloating && !wantsNotification) {
            removeOverlayViews()
            stopForegroundCompat()
            stopSelf()
            return
        }

        VolumeNotificationHelper.updateNotificationIfPermitted(
            this,
            showControls = settings.notificationControlsEnabled,
            floatingActive = wantsFloating
        )

        if (wantsFloating) {
            if (bubbleView == null) {
                showFloatingBubble(settings)
            } else {
                updateFloatingBubbleAppearance(settings)
            }
        } else {
            removeOverlayViews()
        }
    }

    private fun canDrawOverlays(): Boolean = Settings.canDrawOverlays(this)

    private fun overlayWindowType(): Int =
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
        } else {
            @Suppress("DEPRECATION")
            WindowManager.LayoutParams.TYPE_PHONE
        }

    @SuppressLint("ClickableViewAccessibility")
    private fun showFloatingBubble(settings: AppSettings) {
        val sizePx = dp(settings.floatingButtonSizeDp)
        val mediaMuted = volumeController.readSnapshot().media.isMuted

        val container = FrameLayout(this).apply {
            background = GradientDrawable().apply {
                shape = GradientDrawable.OVAL
                setColor(ContextCompat.getColor(this@VolumeControllerService, R.color.volumex_primary))
                setStroke(dp(2f), Color.argb(60, 255, 255, 255))
            }
            elevation = dp(8f).toFloat()
            alpha = settings.floatingButtonOpacity
            contentDescription = "VolumeX floating controller"
        }

        val icon = ImageView(this).apply {
            setImageResource(
                if (mediaMuted) R.drawable.ic_volumex_muted else R.drawable.ic_volumex_notification
            )
            setColorFilter(Color.WHITE)
            scaleType = ImageView.ScaleType.CENTER_INSIDE
        }
        val iconSize = (sizePx * 0.46f).toInt()
        container.addView(icon, FrameLayout.LayoutParams(iconSize, iconSize, Gravity.CENTER))

        val params = WindowManager.LayoutParams(
            sizePx,
            sizePx,
            overlayWindowType(),
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE or WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.TOP or Gravity.START
            x = settings.floatingPosX.coerceAtLeast(0)
            y = settings.floatingPosY.coerceAtLeast(dp(48f))
        }

        val touchSlop = ViewConfiguration.get(this).scaledTouchSlop
        var initialX = 0
        var initialY = 0
        var touchStartX = 0f
        var touchStartY = 0f
        var moved = false

        container.setOnTouchListener { _, event ->
            when (event.actionMasked) {
                MotionEvent.ACTION_DOWN -> {
                    initialX = params.x
                    initialY = params.y
                    touchStartX = event.rawX
                    touchStartY = event.rawY
                    moved = false
                    true
                }
                MotionEvent.ACTION_MOVE -> {
                    val dx = (event.rawX - touchStartX).toInt()
                    val dy = (event.rawY - touchStartY).toInt()
                    if (abs(dx) > touchSlop || abs(dy) > touchSlop) {
                        moved = true
                    }
                    if (moved) {
                        val metrics = resources.displayMetrics
                        params.x = (initialX + dx).coerceIn(0, (metrics.widthPixels - params.width).coerceAtLeast(0))
                        params.y = (initialY + dy).coerceIn(dp(24f), (metrics.heightPixels - params.height - dp(24f)).coerceAtLeast(dp(24f)))
                        runCatching { windowManager.updateViewLayout(container, params) }
                    }
                    true
                }
                MotionEvent.ACTION_UP -> {
                    if (!moved) {
                        hapticHelper.tick(currentSettings.vibrationEnabled)
                        togglePanel()
                    } else {
                        serviceScope.launch {
                            settingsRepository.saveFloatingPosition(params.x, params.y)
                        }
                    }
                    true
                }
                else -> false
            }
        }

        runCatching {
            windowManager.addView(container, params)
            bubbleView = container
            bubbleIcon = icon
            bubbleParams = params
        }
    }

    private fun updateFloatingBubbleAppearance(settings: AppSettings) {
        val view = bubbleView ?: return
        val params = bubbleParams ?: return
        val sizePx = dp(settings.floatingButtonSizeDp)
        view.alpha = settings.floatingButtonOpacity
        if (params.width != sizePx || params.height != sizePx) {
            params.width = sizePx
            params.height = sizePx
            val iconSize = (sizePx * 0.46f).toInt()
            bubbleIcon?.layoutParams = FrameLayout.LayoutParams(iconSize, iconSize, Gravity.CENTER)
            runCatching { windowManager.updateViewLayout(view, params) }
        }
    }

    private fun togglePanel() {
        if (panelView != null) {
            hidePanel()
        } else {
            showPanel()
        }
    }

    private fun showPanel() {
        if (panelView != null) return
        val primary = ContextCompat.getColor(this, R.color.volumex_primary)
        val textPrimary = ContextCompat.getColor(this, R.color.volumex_text_primary)
        val textSecondary = ContextCompat.getColor(this, R.color.volumex_text_secondary)
        val borderColor = ContextCompat.getColor(this, R.color.volumex_border)
        val bgSoft = ContextCompat.getColor(this, R.color.volumex_background)

        val media = volumeController.readSnapshot().media

        val card = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18f), dp(16f), dp(18f), dp(14f))
            background = GradientDrawable().apply {
                shape = GradientDrawable.RECTANGLE
                cornerRadius = dp(24f).toFloat()
                setColor(Color.WHITE)
                setStroke(dp(1f), borderColor)
            }
            elevation = dp(12f).toFloat()
        }

        // Header row
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val titleCol = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            layoutParams = LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f)
        }
        val title = TextView(this).apply {
            text = "VolumeX"
            setTextColor(textPrimary)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 15f)
            typeface = Typeface.DEFAULT_BOLD
        }
        val percent = TextView(this).apply {
            text = if (media.isMuted) "Muted · 0%" else "${media.percentage}%"
            setTextColor(primary)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 13f)
            typeface = Typeface.DEFAULT_BOLD
        }
        titleCol.addView(title)
        titleCol.addView(percent)

        val openBtn = buildSmallPill("Open", bgSoft, textPrimary) {
            hidePanel()
            val intent = Intent(this, MainActivity::class.java).apply {
                flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP
            }
            startActivity(intent)
        }
        val closeBtn = buildSmallPill("×", bgSoft, textSecondary) {
            hidePanel()
        }
        header.addView(titleCol)
        header.addView(openBtn)
        header.addView(spacerWidth(dp(6f)))
        header.addView(closeBtn)
        card.addView(header)

        // SeekBar
        val seekBar = SeekBar(this).apply {
            max = 100
            progress = media.percentage
            setPadding(dp(4f), dp(14f), dp(4f), dp(14f))
            setOnSeekBarChangeListener(object : SeekBar.OnSeekBarChangeListener {
                override fun onProgressChanged(sb: SeekBar?, progress: Int, fromUser: Boolean) {
                    if (fromUser) {
                        volumeController.setStreamVolumePercent(VolumeStreamType.MEDIA, progress)
                    }
                }
                override fun onStartTrackingTouch(sb: SeekBar?) = Unit
                override fun onStopTrackingTouch(sb: SeekBar?) = Unit
            })
        }
        card.addView(seekBar, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))

        // Control row: -, Mute, +
        val controls = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val downBtn = buildActionButton("−", bgSoft, textPrimary) {
            volumeController.adjustStreamByStep(VolumeStreamType.MEDIA, -1)
            hapticHelper.tick(currentSettings.vibrationEnabled)
        }
        val muteBtn = buildActionButton(if (media.isMuted) "Unmute" else "Mute", primary, Color.WHITE) {
            volumeController.toggleMute(VolumeStreamType.MEDIA)
            hapticHelper.tick(currentSettings.vibrationEnabled)
        }
        val upBtn = buildActionButton("+", bgSoft, textPrimary) {
            volumeController.adjustStreamByStep(VolumeStreamType.MEDIA, +1)
            hapticHelper.tick(currentSettings.vibrationEnabled)
        }

        controls.addView(downBtn, LinearLayout.LayoutParams(0, dp(48f), 1f))
        controls.addView(spacerWidth(dp(8f)))
        controls.addView(muteBtn, LinearLayout.LayoutParams(0, dp(48f), 1.3f))
        controls.addView(spacerWidth(dp(8f)))
        controls.addView(upBtn, LinearLayout.LayoutParams(0, dp(48f), 1f))
        card.addView(controls)

        // Footer hide floating button
        val hideFloating = TextView(this).apply {
            text = "Close floating controller"
            setTextColor(textSecondary)
            setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
            gravity = Gravity.CENTER
            minimumHeight = dp(48f)
            setOnClickListener {
                hapticHelper.tick(currentSettings.vibrationEnabled)
                hidePanel()
                serviceScope.launch {
                    settingsRepository.setFloatingEnabled(false)
                }
            }
        }
        card.addView(hideFloating, LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT))

        val panelParams = WindowManager.LayoutParams(
            dp(296f),
            WindowManager.LayoutParams.WRAP_CONTENT,
            overlayWindowType(),
            WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL or WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.CENTER
        }

        card.setOnTouchListener { _, event ->
            if (event.action == MotionEvent.ACTION_OUTSIDE) {
                hidePanel()
                true
            } else {
                false
            }
        }

        runCatching {
            windowManager.addView(card, panelParams)
            panelView = card
            panelPercentText = percent
            panelSeekBar = seekBar
            panelMuteButton = muteBtn
        }
    }

    private fun hidePanel() {
        panelView?.let { runCatching { windowManager.removeView(it) } }
        panelView = null
        panelPercentText = null
        panelSeekBar = null
        panelMuteButton = null
    }

    private fun removeOverlayViews() {
        hidePanel()
        bubbleView?.let { runCatching { windowManager.removeView(it) } }
        bubbleView = null
        bubbleIcon = null
        bubbleParams = null
    }

    private fun buildSmallPill(
        label: String,
        bgColor: Int,
        textColor: Int,
        onClick: () -> Unit
    ): TextView = TextView(this).apply {
        text = label
        setTextColor(textColor)
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 12f)
        typeface = Typeface.DEFAULT_BOLD
        gravity = Gravity.CENTER
        minimumWidth = dp(48f)
        minimumHeight = dp(48f)
        setPadding(dp(12f), 0, dp(12f), 0)
        background = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(14f).toFloat()
            setColor(bgColor)
        }
        setOnClickListener { onClick() }
    }

    private fun buildActionButton(
        label: String,
        bgColor: Int,
        textColor: Int,
        onClick: () -> Unit
    ): TextView = TextView(this).apply {
        text = label
        setTextColor(textColor)
        setTextSize(TypedValue.COMPLEX_UNIT_SP, 16f)
        typeface = Typeface.DEFAULT_BOLD
        gravity = Gravity.CENTER
        minimumHeight = dp(48f)
        background = GradientDrawable().apply {
            shape = GradientDrawable.RECTANGLE
            cornerRadius = dp(16f).toFloat()
            setColor(bgColor)
        }
        setOnClickListener { onClick() }
    }

    private fun spacerWidth(px: Int): View = View(this).apply {
        layoutParams = LinearLayout.LayoutParams(px, 1)
    }

    private fun dp(value: Float): Int =
        TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, value, resources.displayMetrics).toInt()

    companion object {
        const val ACTION_START_OR_UPDATE = "com.volumex.controller.action.SERVICE_UPDATE"
        const val ACTION_STOP = "com.volumex.controller.action.SERVICE_STOP"

        fun syncService(context: Context, settings: AppSettings) {
            val needsService = (settings.floatingEnabled && Settings.canDrawOverlays(context)) ||
                settings.persistentNotificationEnabled
            val intent = Intent(context, VolumeControllerService::class.java).apply {
                action = if (needsService) ACTION_START_OR_UPDATE else ACTION_STOP
            }
            if (needsService) {
                runCatching {
                    ContextCompat.startForegroundService(context, intent)
                }
            } else {
                runCatching {
                    context.stopService(intent)
                }
            }
        }
    }
}
