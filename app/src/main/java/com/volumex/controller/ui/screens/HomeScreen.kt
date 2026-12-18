package com.volumex.controller.ui.screens

import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.DoNotDisturbOn
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.PictureInPictureAlt
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilledTonalIconButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.volumex.controller.audio.VolumeStreamType
import com.volumex.controller.ui.VolumeXUiState
import com.volumex.controller.ui.components.CircularVolumeGauge
import com.volumex.controller.ui.components.QuickTogglePill
import com.volumex.controller.ui.components.StreamControlCard
import com.volumex.controller.ui.components.VolumeXCard
import com.volumex.controller.ui.components.VolumeXLogoMark
import com.volumex.controller.ui.theme.VolumeXThemeTokens

@Composable
fun HomeScreen(
    uiState: VolumeXUiState,
    onSetPercent: (VolumeStreamType, Int) -> Unit,
    onStepStream: (VolumeStreamType, Int) -> Unit,
    onToggleMute: (VolumeStreamType) -> Unit,
    onToggleFloating: (Boolean) -> Unit,
    onToggleNotification: (Boolean) -> Unit,
    onOpenSettings: () -> Unit,
    onOpenDndSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    val mediaInfo = uiState.snapshot.media
    val showDndBanner = uiState.snapshot.isDndActive && !uiState.snapshot.hasDndPolicyAccess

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
            // Header
            item {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    VolumeXLogoMark(size = 42.dp)
                    Spacer(modifier = Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = stringResource(R.string.app_name),
                            style = MaterialTheme.typography.titleLarge,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Text(
                            text = stringResource(R.string.app_tagline),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = MaterialTheme.colorScheme.surface,
                        border = BorderStroke(1.dp, VolumeXThemeTokens.extra.cardBorder)
                    ) {
                        IconButton(
                            onClick = onOpenSettings,
                            modifier = Modifier.testTag("home_settings_button")
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Settings,
                                contentDescription = stringResource(R.string.open_settings_desc),
                                tint = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.size(22.dp)
                            )
                        }
                    }
                }
            }

            // Hero Main Media Volume Card
            item {
                VolumeXCard(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("main_volume_card"),
                    shape = RoundedCornerShape(28.dp),
                    shadowElevation = 3.dp
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 20.dp, vertical = 22.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Text(
                            text = stringResource(R.string.media_volume_label),
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Spacer(modifier = Modifier.height(14.dp))

                        CircularVolumeGauge(
                            percentage = mediaInfo.percentage,
                            isMuted = mediaInfo.isMuted
                        )

                        Spacer(modifier = Modifier.height(20.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FilledTonalIconButton(
                                onClick = { onStepStream(VolumeStreamType.MEDIA, -1) },
                                enabled = mediaInfo.isAdjustable,
                                colors = IconButtonDefaults.filledTonalIconButtonColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                    contentColor = MaterialTheme.colorScheme.onSurface
                                ),
                                shape = RoundedCornerShape(18.dp),
                                modifier = Modifier
                                    .size(56.dp)
                                    .testTag("hero_volume_down")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Remove,
                                    contentDescription = stringResource(R.string.volume_down),
                                    modifier = Modifier.size(24.dp)
                                )
                            }

                            Button(
                                onClick = { onToggleMute(VolumeStreamType.MEDIA) },
                                enabled = mediaInfo.isAdjustable,
                                shape = RoundedCornerShape(18.dp),
                                colors = ButtonDefaults.buttonColors(
                                    containerColor = if (mediaInfo.isMuted) {
                                        MaterialTheme.colorScheme.surfaceVariant
                                    } else {
                                        MaterialTheme.colorScheme.primary
                                    },
                                    contentColor = if (mediaInfo.isMuted) {
                                        MaterialTheme.colorScheme.onSurface
                                    } else {
                                        MaterialTheme.colorScheme.onPrimary
                                    }
                                ),
                                modifier = Modifier
                                    .weight(1f)
                                    .height(56.dp)
                                    .testTag("hero_mute_button")
                            ) {
                                Icon(
                                    imageVector = if (mediaInfo.isMuted) {
                                        Icons.AutoMirrored.Rounded.VolumeUp
                                    } else {
                                        Icons.AutoMirrored.Rounded.VolumeOff
                                    },
                                    contentDescription = null,
                                    modifier = Modifier.size(20.dp)
                                )
                                Spacer(modifier = Modifier.width(8.dp))
                                Text(
                                    text = if (mediaInfo.isMuted) {
                                        stringResource(R.string.unmute)
                                    } else {
                                        stringResource(R.string.mute)
                                    },
                                    style = MaterialTheme.typography.labelLarge,
                                    fontWeight = FontWeight.SemiBold
                                )
                            }

                            FilledTonalIconButton(
                                onClick = { onStepStream(VolumeStreamType.MEDIA, +1) },
                                enabled = mediaInfo.isAdjustable,
                                colors = IconButtonDefaults.filledTonalIconButtonColors(
                                    containerColor = MaterialTheme.colorScheme.surfaceVariant,
                                    contentColor = MaterialTheme.colorScheme.onSurface
                                ),
                                shape = RoundedCornerShape(18.dp),
                                modifier = Modifier
                                    .size(56.dp)
                                    .testTag("hero_volume_up")
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Add,
                                    contentDescription = stringResource(R.string.volume_up),
                                    modifier = Modifier.size(24.dp)
                                )
                            }
                        }
                    }
                }
            }

            // Quick service toggles
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    QuickTogglePill(
                        title = stringResource(R.string.floating_button_label),
                        active = uiState.settings.floatingEnabled && uiState.hasOverlayPermission,
                        icon = Icons.Rounded.PictureInPictureAlt,
                        onClick = {
                            val currentlyOn = uiState.settings.floatingEnabled && uiState.hasOverlayPermission
                            onToggleFloating(!currentlyOn)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_floating_toggle")
                    )
                    QuickTogglePill(
                        title = stringResource(R.string.notification_controls_label),
                        active = uiState.settings.persistentNotificationEnabled && uiState.hasNotificationPermission,
                        icon = Icons.Rounded.NotificationsActive,
                        onClick = {
                            val currentlyOn = uiState.settings.persistentNotificationEnabled && uiState.hasNotificationPermission
                            onToggleNotification(!currentlyOn)
                        },
                        modifier = Modifier
                            .weight(1f)
                            .testTag("quick_notification_toggle")
                    )
                }
            }

            // Honest DND restriction notice
            if (showDndBanner) {
                item {
                    Surface(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        color = VolumeXThemeTokens.extra.warningContainer,
                        border = BorderStroke(1.dp, VolumeXThemeTokens.extra.warning.copy(alpha = 0.25f))
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.DoNotDisturbOn,
                                contentDescription = null,
                                tint = VolumeXThemeTokens.extra.warning,
                                modifier = Modifier.size(20.dp)
                            )
                            Spacer(modifier = Modifier.width(10.dp))
                            Text(
                                text = stringResource(R.string.dnd_restricted_message),
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            TextButton(onClick = onOpenDndSettings) {
                                Text(text = "Allow")
                            }
                        }
                    }
                }
            }

            // Section header
            item {
                Text(
                    text = stringResource(R.string.all_controls_section),
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    modifier = Modifier.padding(top = 6.dp, start = 2.dp)
                )
            }

            // All 6 real AudioManager streams
            items(
                items = VolumeStreamType.entries,
                key = { it.id }
            ) { streamType ->
                StreamControlCard(
                    info = uiState.snapshot.get(streamType),
                    onPercentChange = { percent -> onSetPercent(streamType, percent) },
                    onStepDown = { onStepStream(streamType, -1) },
                    onStepUp = { onStepStream(streamType, +1) },
                    onToggleMute = { onToggleMute(streamType) }
                )
            }

            item {
                Spacer(modifier = Modifier.height(12.dp))
            }
        }
    }
}
