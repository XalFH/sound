package com.volumex.controller.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.DashboardCustomize
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.LightMode
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Opacity
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.RestartAlt
import androidx.compose.material.icons.rounded.SettingsBrightness
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material.icons.rounded.Vibration
import androidx.compose.material.icons.rounded.ZoomOutMap
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.volumex.controller.settings.ThemeMode
import com.volumex.controller.ui.VolumeXUiState
import com.volumex.controller.ui.components.VolumeXCard
import com.volumex.controller.ui.theme.VolumeXThemeTokens
import kotlin.math.roundToInt

@Composable
fun SettingsScreen(
    uiState: VolumeXUiState,
    onThemeChange: (ThemeMode) -> Unit,
    onFloatingToggle: (Boolean) -> Unit,
    onFloatingSizeChange: (Float) -> Unit,
    onFloatingOpacityChange: (Float) -> Unit,
    onVibrationToggle: (Boolean) -> Unit,
    onPersistentNotificationToggle: (Boolean) -> Unit,
    onNotificationControlsToggle: (Boolean) -> Unit,
    onResetSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val settings = uiState.settings
    var showTileGuide by remember { mutableStateOf(false) }
    var showPrivacy by remember { mutableStateOf(false) }
    var showAbout by remember { mutableStateOf(false) }
    var showResetConfirm by remember { mutableStateOf(false) }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 640.dp),
            contentPadding = PaddingValues(horizontal = 20.dp, vertical = 14.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Text(
                    text = stringResource(R.string.settings_title),
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(top = 4.dp)
                )
            }

            // Appearance Section
            item {
                SectionLabel(stringResource(R.string.settings_appearance))
                VolumeXCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(16.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            SettingIconBadge(Icons.Rounded.Palette)
                            Spacer(modifier = Modifier.width(12.dp))
                            Text(
                                text = stringResource(R.string.theme_label),
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                        }
                        Spacer(modifier = Modifier.height(14.dp))
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(14.dp))
                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                .padding(4.dp),
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            ThemeSegmentOption(
                                label = stringResource(R.string.theme_light),
                                icon = Icons.Rounded.LightMode,
                                selected = settings.themeMode == ThemeMode.LIGHT,
                                onClick = { onThemeChange(ThemeMode.LIGHT) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("theme_light_option")
                            )
                            ThemeSegmentOption(
                                label = stringResource(R.string.theme_dark),
                                icon = Icons.Rounded.DarkMode,
                                selected = settings.themeMode == ThemeMode.DARK,
                                onClick = { onThemeChange(ThemeMode.DARK) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("theme_dark_option")
                            )
                            ThemeSegmentOption(
                                label = stringResource(R.string.theme_system),
                                icon = Icons.Rounded.SettingsBrightness,
                                selected = settings.themeMode == ThemeMode.SYSTEM,
                                onClick = { onThemeChange(ThemeMode.SYSTEM) },
                                modifier = Modifier
                                    .weight(1f)
                                    .testTag("theme_system_option")
                            )
                        }
                    }
                }
            }

            // Controller Section
            item {
                SectionLabel(stringResource(R.string.settings_controller))
                VolumeXCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        SwitchSettingRow(
                            icon = Icons.Rounded.PictureInPictureAlt,
                            title = stringResource(R.string.floating_controller_title),
                            subtitle = if (uiState.hasOverlayPermission) {
                                stringResource(R.string.floating_controller_desc)
                            } else {
                                "Tap to grant Display over other apps permission"
                            },
                            checked = settings.floatingEnabled && uiState.hasOverlayPermission,
                            onCheckedChange = onFloatingToggle,
                            testTag = "setting_floating_switch"
                        )
                        SettingsDivider()
                        SliderSettingRow(
                            icon = Icons.Rounded.ZoomOutMap,
                            title = stringResource(R.string.floating_size_title),
                            valueLabel = "${settings.floatingButtonSizeDp.roundToInt()} dp",
                            value = settings.floatingButtonSizeDp,
                            valueRange = 48f..72f,
                            onValueChange = onFloatingSizeChange
                        )
                        SettingsDivider()
                        SliderSettingRow(
                            icon = Icons.Rounded.Opacity,
                            title = stringResource(R.string.floating_opacity_title),
                            valueLabel = "${(settings.floatingButtonOpacity * 100).roundToInt()}%",
                            value = settings.floatingButtonOpacity,
                            valueRange = 0.35f..1.0f,
                            onValueChange = onFloatingOpacityChange
                        )
                        SettingsDivider()
                        SwitchSettingRow(
                            icon = Icons.Rounded.Vibration,
                            title = stringResource(R.string.vibration_feedback_title),
                            subtitle = stringResource(R.string.vibration_feedback_desc),
                            checked = settings.vibrationEnabled,
                            onCheckedChange = onVibrationToggle,
                            testTag = "setting_vibration_switch"
                        )
                    }
                }
            }

            // Notifications Section
            item {
                SectionLabel(stringResource(R.string.settings_notifications))
                VolumeXCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        SwitchSettingRow(
                            icon = Icons.Rounded.NotificationsActive,
                            title = stringResource(R.string.persistent_notification_title),
                            subtitle = if (uiState.hasNotificationPermission) {
                                stringResource(R.string.persistent_notification_desc)
                            } else {
                                "Tap to allow notifications for quick controls"
                            },
                            checked = settings.persistentNotificationEnabled && uiState.hasNotificationPermission,
                            onCheckedChange = onPersistentNotificationToggle,
                            testTag = "setting_notification_switch"
                        )
                        SettingsDivider()
                        SwitchSettingRow(
                            icon = Icons.Rounded.Tune,
                            title = stringResource(R.string.notification_controls_setting_title),
                            subtitle = stringResource(R.string.notification_controls_setting_desc),
                            checked = settings.notificationControlsEnabled,
                            onCheckedChange = onNotificationControlsToggle,
                            testTag = "setting_notification_controls_switch"
                        )
                    }
                }
            }

            // Other Section
            item {
                SectionLabel(stringResource(R.string.settings_other))
                VolumeXCard(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.fillMaxWidth()) {
                        ActionSettingRow(
                            icon = Icons.Rounded.DashboardCustomize,
                            title = stringResource(R.string.tile_instructions_title),
                            subtitle = stringResource(R.string.tile_instructions_desc),
                            onClick = { showTileGuide = true },
                            testTag = "setting_tile_guide"
                        )
                        SettingsDivider()
                        ActionSettingRow(
                            icon = Icons.Rounded.RestartAlt,
                            title = stringResource(R.string.reset_settings_title),
                            subtitle = stringResource(R.string.reset_settings_desc),
                            onClick = { showResetConfirm = true },
                            testTag = "setting_reset_button"
                        )
                        SettingsDivider()
                        ActionSettingRow(
                            icon = Icons.Rounded.PrivacyTip,
                            title = stringResource(R.string.privacy_policy_title),
                            subtitle = "100% offline · Zero data collected",
                            onClick = { showPrivacy = true },
                            testTag = "setting_privacy_button"
                        )
                        SettingsDivider()
                        ActionSettingRow(
                            icon = Icons.Rounded.Info,
                            title = stringResource(R.string.about_title),
                            subtitle = "${stringResource(R.string.app_version_title)} ${stringResource(R.string.app_version)}",
                            onClick = { showAbout = true },
                            testTag = "setting_about_button"
                        )
                    }
                }
            }

            item {
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }

    if (showTileGuide) {
        AlertDialog(
            onDismissRequest = { showTileGuide = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text(stringResource(R.string.tile_guide_title)) },
            text = { Text(stringResource(R.string.tile_guide_body)) },
            confirmButton = {
                TextButton(onClick = { showTileGuide = false }) {
                    Text(stringResource(R.string.close))
                }
            }
        )
    }

    if (showPrivacy) {
        AlertDialog(
            onDismissRequest = { showPrivacy = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text(stringResource(R.string.privacy_policy_title)) },
            text = { Text(stringResource(R.string.privacy_policy_body)) },
            confirmButton = {
                TextButton(onClick = { showPrivacy = false }) {
                    Text(stringResource(R.string.close))
                }
            }
        )
    }

    if (showAbout) {
        AlertDialog(
            onDismissRequest = { showAbout = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text(stringResource(R.string.about_title)) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(stringResource(R.string.about_body))
                    Text(
                        text = "${stringResource(R.string.app_version_title)}: ${stringResource(R.string.app_version)}",
                        style = MaterialTheme.typography.labelLarge,
                        color = MaterialTheme.colorScheme.primary
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = { showAbout = false }) {
                    Text(stringResource(R.string.close))
                }
            }
        )
    }

    if (showResetConfirm) {
        AlertDialog(
            onDismissRequest = { showResetConfirm = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text(stringResource(R.string.reset_confirm_title)) },
            text = { Text(stringResource(R.string.reset_confirm_body)) },
            confirmButton = {
                TextButton(
                    onClick = {
                        onResetSettings()
                        showResetConfirm = false
                    }
                ) {
                    Text(
                        text = stringResource(R.string.reset),
                        color = MaterialTheme.colorScheme.error
                    )
                }
            },
            dismissButton = {
                TextButton(onClick = { showResetConfirm = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }
}

@Composable
private fun SectionLabel(text: String) {
    Text(
        text = text,
        style = MaterialTheme.typography.labelLarge,
        color = MaterialTheme.colorScheme.primary,
        modifier = Modifier.padding(start = 4.dp, bottom = 8.dp)
    )
}

@Composable
private fun SettingIconBadge(icon: ImageVector) {
    Box(
        modifier = Modifier
            .size(38.dp)
            .clip(CircleShape)
            .background(MaterialTheme.colorScheme.primaryContainer),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.primary,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun SettingsDivider() {
    HorizontalDivider(
        color = VolumeXThemeTokens.extra.cardBorder,
        modifier = Modifier.padding(horizontal = 16.dp)
    )
}

@Composable
private fun ThemeSegmentOption(
    label: String,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier
            .height(48.dp)
            .clip(RoundedCornerShape(11.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(11.dp),
        color = if (selected) MaterialTheme.colorScheme.surface else Color.Transparent,
        shadowElevation = if (selected) 1.dp else 0.dp
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = if (selected) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant,
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) MaterialTheme.colorScheme.onSurface else MaterialTheme.colorScheme.onSurfaceVariant,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Medium
            )
        }
    }
}

@Composable
private fun SwitchSettingRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SettingIconBadge(icon)
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Spacer(modifier = Modifier.width(8.dp))
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = MaterialTheme.colorScheme.primary
            )
        )
    }
}

@Composable
private fun SliderSettingRow(
    icon: ImageVector,
    title: String,
    valueLabel: String,
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    onValueChange: (Float) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            SettingIconBadge(icon)
            Spacer(modifier = Modifier.width(12.dp))
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.weight(1f)
            )
            Text(
                text = valueLabel,
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.primary
            )
        }
        Spacer(modifier = Modifier.height(4.dp))
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            colors = SliderDefaults.colors(
                thumbColor = MaterialTheme.colorScheme.primary,
                activeTrackColor = MaterialTheme.colorScheme.primary,
                inactiveTrackColor = MaterialTheme.colorScheme.surfaceVariant
            )
        )
    }
}

@Composable
private fun ActionSettingRow(
    icon: ImageVector,
    title: String,
    subtitle: String,
    onClick: () -> Unit,
    testTag: String
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 16.dp, vertical = 14.dp)
            .testTag(testTag),
        verticalAlignment = Alignment.CenterVertically
    ) {
        SettingIconBadge(icon)
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.titleSmall,
                color = MaterialTheme.colorScheme.onSurface
            )
            Text(
                text = subtitle,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
            contentDescription = null,
            tint = MaterialTheme.colorScheme.onSurfaceVariant
        )
    }
}
