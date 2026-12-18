package com.volumex.controller.ui

import android.app.Application
import android.content.ComponentName
import android.os.Build
import android.provider.Settings
import android.service.quicksettings.TileService
import androidx.core.app.NotificationManagerCompat
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.volumex.controller.audio.HapticFeedbackHelper
import com.volumex.controller.audio.VolumeController
import com.volumex.controller.audio.VolumeOperationResult
import com.volumex.controller.audio.VolumeSnapshot
import com.volumex.controller.audio.VolumeStreamType
import com.volumex.controller.presets.DefaultPresets
import com.volumex.controller.presets.PresetIcon
import com.volumex.controller.presets.PresetRepository
import com.volumex.controller.presets.VolumePreset
import com.volumex.controller.services.VolumeControllerService
import com.volumex.controller.settings.AppSettings
import com.volumex.controller.settings.SettingsRepository
import com.volumex.controller.settings.ThemeMode
import com.volumex.controller.tiles.VolumeQuickTileService
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

data class VolumeXUiState(
    val snapshot: VolumeSnapshot = VolumeSnapshot(),
    val settings: AppSettings = AppSettings(),
    val builtInPresets: List<VolumePreset> = DefaultPresets.ALL,
    val customPresets: List<VolumePreset> = emptyList(),
    val activePresetId: String? = null,
    val hasOverlayPermission: Boolean = false,
    val hasNotificationPermission: Boolean = false
)

sealed interface UiEvent {
    data class ShowMessage(val message: String, val requiresDndAccess: Boolean = false) : UiEvent
    data object ShowOverlayPermissionDialog : UiEvent
    data object ShowNotificationPermissionDialog : UiEvent
}

class VolumeXViewModel(application: Application) : AndroidViewModel(application) {

    private val appContext = application.applicationContext
    private val volumeController = VolumeController(appContext)
    private val settingsRepository = SettingsRepository(appContext)
    private val presetRepository = PresetRepository(appContext)
    private val hapticHelper = HapticFeedbackHelper(appContext)

    private val _uiState = MutableStateFlow(
        VolumeXUiState(
            snapshot = volumeController.readSnapshot(),
            hasOverlayPermission = Settings.canDrawOverlays(appContext),
            hasNotificationPermission = checkNotificationPermission()
        )
    )
    val uiState: StateFlow<VolumeXUiState> = _uiState.asStateFlow()

    private val _events = MutableSharedFlow<UiEvent>(extraBufferCapacity = 8)
    val events: SharedFlow<UiEvent> = _events.asSharedFlow()

    init {
        volumeController.startObserving()

        viewModelScope.launch {
            volumeController.snapshot.collectLatest { snap ->
                _uiState.update { it.copy(snapshot = snap) }
                requestTileUpdate()
            }
        }

        viewModelScope.launch {
            settingsRepository.settingsFlow.collectLatest { settings ->
                _uiState.update { it.copy(settings = settings) }
                VolumeControllerService.syncService(appContext, settings)
            }
        }

        viewModelScope.launch {
            presetRepository.customPresetsFlow.collectLatest { custom ->
                _uiState.update { it.copy(customPresets = custom) }
            }
        }
    }

    override fun onCleared() {
        volumeController.stopObserving()
        super.onCleared()
    }

    fun refreshPermissionsAndVolume() {
        val overlayGranted = Settings.canDrawOverlays(appContext)
        val notifGranted = checkNotificationPermission()
        val snap = volumeController.refresh()
        _uiState.update {
            it.copy(
                snapshot = snap,
                hasOverlayPermission = overlayGranted,
                hasNotificationPermission = notifGranted
            )
        }
        VolumeControllerService.syncService(appContext, _uiState.value.settings)
        requestTileUpdate()
    }

    fun setStreamPercent(type: VolumeStreamType, percent: Int) {
        val result = volumeController.setStreamVolumePercent(type, percent)
        _uiState.update { it.copy(activePresetId = null) }
        handleOperationResult(result)
    }

    fun adjustStream(type: VolumeStreamType, delta: Int) {
        val result = volumeController.adjustStreamByStep(type, delta)
        hapticHelper.tick(_uiState.value.settings.vibrationEnabled)
        _uiState.update { it.copy(activePresetId = null) }
        handleOperationResult(result)
    }

    fun toggleMute(type: VolumeStreamType) {
        val result = volumeController.toggleMute(type)
        hapticHelper.tick(_uiState.value.settings.vibrationEnabled)
        _uiState.update { it.copy(activePresetId = null) }
        handleOperationResult(result)
    }

    fun applyPreset(preset: VolumePreset) {
        hapticHelper.tick(_uiState.value.settings.vibrationEnabled)
        val restrictions = volumeController.applyPresetLevels(preset.levels)
        _uiState.update { it.copy(activePresetId = preset.id) }
        if (restrictions.isEmpty()) {
            _events.tryEmit(UiEvent.ShowMessage("${preset.name} preset applied"))
        } else {
            val needsDnd = restrictions.any { it.requiresDndAccess }
            _events.tryEmit(
                UiEvent.ShowMessage(
                    message = "${preset.name} applied partially. ${restrictions.first().message}",
                    requiresDndAccess = needsDnd
                )
            )
        }
    }

    fun saveCustomPreset(
        name: String,
        description: String,
        icon: PresetIcon,
        levels: Map<VolumeStreamType, Int>,
        editingId: String? = null
    ) {
        val cleanName = name.trim().ifEmpty { "Custom Preset" }
        val cleanDesc = description.trim().ifEmpty { "Custom volume configuration" }
        viewModelScope.launch {
            if (editingId == null) {
                presetRepository.addPreset(
                    VolumePreset(
                        name = cleanName,
                        description = cleanDesc,
                        icon = icon,
                        levels = levels,
                        isCustom = true
                    )
                )
                _events.tryEmit(UiEvent.ShowMessage("Saved \"$cleanName\""))
            } else {
                presetRepository.updatePreset(
                    VolumePreset(
                        id = editingId,
                        name = cleanName,
                        description = cleanDesc,
                        icon = icon,
                        levels = levels,
                        isCustom = true
                    )
                )
                _events.tryEmit(UiEvent.ShowMessage("Updated \"$cleanName\""))
            }
        }
    }

    fun deleteCustomPreset(id: String) {
        viewModelScope.launch {
            presetRepository.deletePreset(id)
            if (_uiState.value.activePresetId == id) {
                _uiState.update { it.copy(activePresetId = null) }
            }
            _events.tryEmit(UiEvent.ShowMessage("Preset deleted"))
        }
    }

    fun setThemeMode(mode: ThemeMode) {
        hapticHelper.tick(_uiState.value.settings.vibrationEnabled)
        viewModelScope.launch {
            settingsRepository.setThemeMode(mode)
        }
    }

    fun onFloatingToggleRequested(enabled: Boolean) {
        hapticHelper.tick(_uiState.value.settings.vibrationEnabled)
        if (enabled && !Settings.canDrawOverlays(appContext)) {
            _events.tryEmit(UiEvent.ShowOverlayPermissionDialog)
            return
        }
        viewModelScope.launch {
            settingsRepository.setFloatingEnabled(enabled)
        }
    }

    fun enableFloatingAfterPermissionGranted() {
        refreshPermissionsAndVolume()
        if (Settings.canDrawOverlays(appContext)) {
            viewModelScope.launch {
                settingsRepository.setFloatingEnabled(true)
            }
            _events.tryEmit(UiEvent.ShowMessage("Floating controller enabled"))
        } else {
            _events.tryEmit(
                UiEvent.ShowMessage("Overlay permission denied. Enable it in Android Settings → Display over other apps.")
            )
        }
    }

    fun setFloatingSize(sizeDp: Float) {
        viewModelScope.launch {
            settingsRepository.setFloatingSizeDp(sizeDp)
        }
    }

    fun setFloatingOpacity(opacity: Float) {
        viewModelScope.launch {
            settingsRepository.setFloatingOpacity(opacity)
        }
    }

    fun setVibrationEnabled(enabled: Boolean) {
        if (enabled) hapticHelper.tick(true)
        viewModelScope.launch {
            settingsRepository.setVibrationEnabled(enabled)
        }
    }

    fun onPersistentNotificationToggleRequested(enabled: Boolean) {
        hapticHelper.tick(_uiState.value.settings.vibrationEnabled)
        if (enabled && !checkNotificationPermission()) {
            _events.tryEmit(UiEvent.ShowNotificationPermissionDialog)
            return
        }
        viewModelScope.launch {
            settingsRepository.setPersistentNotificationEnabled(enabled)
        }
    }

    fun enableNotificationAfterPermissionResult(granted: Boolean) {
        refreshPermissionsAndVolume()
        if (granted) {
            viewModelScope.launch {
                settingsRepository.setPersistentNotificationEnabled(true)
            }
            _events.tryEmit(UiEvent.ShowMessage("Persistent notification enabled"))
        } else {
            _events.tryEmit(
                UiEvent.ShowMessage("Notification permission denied. Enable notifications in Android Settings.")
            )
        }
    }

    fun setNotificationControlsEnabled(enabled: Boolean) {
        hapticHelper.tick(_uiState.value.settings.vibrationEnabled)
        viewModelScope.launch {
            settingsRepository.setNotificationControlsEnabled(enabled)
        }
    }

    fun resetSettings() {
        viewModelScope.launch {
            settingsRepository.resetSettings()
            _events.tryEmit(UiEvent.ShowMessage("Settings restored to defaults"))
        }
    }

    fun currentAdjustableLevelsMap(): Map<VolumeStreamType, Int> {
        val snap = _uiState.value.snapshot
        return listOf(
            VolumeStreamType.MEDIA,
            VolumeStreamType.RINGTONE,
            VolumeStreamType.NOTIFICATION,
            VolumeStreamType.ALARM,
            VolumeStreamType.SYSTEM
        ).associateWith { snap.get(it).percentage }
    }

    private fun handleOperationResult(result: VolumeOperationResult) {
        if (result is VolumeOperationResult.Restricted) {
            _events.tryEmit(
                UiEvent.ShowMessage(
                    message = result.message,
                    requiresDndAccess = result.requiresDndAccess
                )
            )
        }
    }

    private fun checkNotificationPermission(): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            NotificationManagerCompat.from(appContext).areNotificationsEnabled()
        } else {
            true
        }
    }

    private fun requestTileUpdate() {
        runCatching {
            TileService.requestListeningState(
                appContext,
                ComponentName(appContext, VolumeQuickTileService::class.java)
            )
        }
    }
}
