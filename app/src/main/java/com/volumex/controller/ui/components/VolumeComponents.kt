package com.volumex.controller.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.VolumeDown
import androidx.compose.material.icons.automirrored.rounded.VolumeMute
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Call
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.MusicNote
import androidx.compose.material.icons.rounded.Notifications
import androidx.compose.material.icons.rounded.Remove
import androidx.compose.material.icons.rounded.RingVolume
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.R
import com.volumex.controller.audio.StreamRestriction
import com.volumex.controller.audio.StreamVolumeInfo
import com.volumex.controller.audio.VolumeStreamType
import com.volumex.controller.ui.theme.VolumeXThemeTokens

@Composable
fun VolumeXCard(
    modifier: Modifier = Modifier,
    shape: RoundedCornerShape = RoundedCornerShape(24.dp),
    containerColor: Color = MaterialTheme.colorScheme.surface,
    shadowElevation: Dp = 2.dp,
    content: @Composable () -> Unit
) {
    Surface(
        modifier = modifier,
        shape = shape,
        color = containerColor,
        shadowElevation = shadowElevation,
        border = BorderStroke(1.dp, VolumeXThemeTokens.extra.cardBorder),
        content = content
    )
}

@Composable
fun VolumeXLogoMark(
    modifier: Modifier = Modifier,
    size: Dp = 40.dp
) {
    val primary = MaterialTheme.colorScheme.primary
    Box(
        modifier = modifier
            .size(size)
            .clip(RoundedCornerShape(13.dp))
            .background(primary)
            .semantics { contentDescription = "VolumeX logo" },
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = Icons.AutoMirrored.Rounded.VolumeUp,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(size * 0.56f)
        )
    }
}

@Composable
fun CircularVolumeGauge(
    percentage: Int,
    isMuted: Boolean,
    modifier: Modifier = Modifier,
    size: Dp = 188.dp
) {
    val targetSweep = if (isMuted) 0f else (percentage.coerceIn(0, 100) / 100f) * 300f
    val animatedSweep by animateFloatAsState(
        targetValue = targetSweep,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioLowBouncy,
            stiffness = Spring.StiffnessMediumLow
        ),
        label = "gauge_sweep"
    )
    val arcColor by animateColorAsState(
        targetValue = if (isMuted) {
            MaterialTheme.colorScheme.outline
        } else {
            MaterialTheme.colorScheme.primary
        },
        label = "gauge_color"
    )
    val trackColor = MaterialTheme.colorScheme.surfaceVariant
    val successColor = VolumeXThemeTokens.extra.success
    val successContainer = VolumeXThemeTokens.extra.successContainer

    Box(
        modifier = modifier.size(size),
        contentAlignment = Alignment.Center
    ) {
        Canvas(modifier = Modifier.fillMaxSize()) {
            val strokeWidth = 14.dp.toPx()
            val inset = strokeWidth / 2f + 4.dp.toPx()
            val arcSize = Size(this.size.width - inset * 2, this.size.height - inset * 2)
            val topLeft = Offset(inset, inset)

            // Outer tick ring backdrop arc
            drawArc(
                color = trackColor,
                startAngle = 120f,
                sweepAngle = 300f,
                useCenter = false,
                topLeft = topLeft,
                size = arcSize,
                style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
            )

            // Active volume sweep arc
            if (animatedSweep > 0.5f) {
                drawArc(
                    color = arcColor,
                    startAngle = 120f,
                    sweepAngle = animatedSweep,
                    useCenter = false,
                    topLeft = topLeft,
                    size = arcSize,
                    style = Stroke(width = strokeWidth, cap = StrokeCap.Round)
                )
            }
        }

        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            Icon(
                imageVector = when {
                    isMuted || percentage == 0 -> Icons.AutoMirrored.Rounded.VolumeOff
                    percentage < 45 -> Icons.AutoMirrored.Rounded.VolumeDown
                    else -> Icons.AutoMirrored.Rounded.VolumeUp
                },
                contentDescription = null,
                tint = if (isMuted) MaterialTheme.colorScheme.onSurfaceVariant else MaterialTheme.colorScheme.primary,
                modifier = Modifier.size(22.dp)
            )
            Spacer(modifier = Modifier.height(2.dp))
            Text(
                text = if (isMuted) "0%" else "$percentage%",
                style = MaterialTheme.typography.displayMedium,
                color = MaterialTheme.colorScheme.onSurface,
                fontWeight = FontWeight.Bold
            )
            Spacer(modifier = Modifier.height(4.dp))
            Surface(
                shape = CircleShape,
                color = if (isMuted) {
                    MaterialTheme.colorScheme.surfaceVariant
                } else {
                    successContainer
                }
            ) {
                Text(
                    text = if (isMuted) stringResource(R.string.muted_status) else "Active",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (isMuted) {
                        MaterialTheme.colorScheme.onSurfaceVariant
                    } else {
                        successColor
                    },
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 3.dp)
                )
            }
        }
    }
}

fun VolumeStreamType.icon(): ImageVector = when (this) {
    VolumeStreamType.MEDIA -> Icons.Rounded.MusicNote
    VolumeStreamType.RINGTONE -> Icons.Rounded.RingVolume
    VolumeStreamType.NOTIFICATION -> Icons.Rounded.Notifications
    VolumeStreamType.ALARM -> Icons.Rounded.Alarm
    VolumeStreamType.SYSTEM -> Icons.Rounded.Tune
    VolumeStreamType.CALL -> Icons.Rounded.Call
}

@Composable
fun StreamControlCard(
    info: StreamVolumeInfo,
    onPercentChange: (Int) -> Unit,
    onStepDown: () -> Unit,
    onStepUp: () -> Unit,
    onToggleMute: () -> Unit,
    modifier: Modifier = Modifier
) {
    var isDragging by remember { mutableStateOf(false) }
    var sliderValue by remember { mutableFloatStateOf(info.percentage.toFloat()) }

    LaunchedEffect(info.percentage, isDragging) {
        if (!isDragging) {
            sliderValue = info.percentage.toFloat()
        }
    }

    val title = stringResource(info.type.titleRes)
    val subtitle = stringResource(info.type.descriptionRes)
    val primary = MaterialTheme.colorScheme.primary
    val restrictionText = when (info.restriction) {
        StreamRestriction.FIXED_VOLUME -> stringResource(R.string.fixed_volume_hint)
        StreamRestriction.DND_ACTIVE -> stringResource(R.string.dnd_restricted_message)
        StreamRestriction.CALL_CONTEXT_ONLY -> stringResource(R.string.call_stream_restricted_hint)
        else -> null
    }

    VolumeXCard(
        modifier = modifier
            .fillMaxWidth()
            .testTag("stream_card_${info.type.id}"),
        shape = RoundedCornerShape(22.dp),
        shadowElevation = 1.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 16.dp, vertical = 14.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(CircleShape)
                        .background(
                            if (info.isMuted) MaterialTheme.colorScheme.surfaceVariant
                            else MaterialTheme.colorScheme.primaryContainer
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (info.isMuted) Icons.AutoMirrored.Rounded.VolumeMute else info.type.icon(),
                        contentDescription = title,
                        tint = if (info.isMuted) MaterialTheme.colorScheme.onSurfaceVariant else primary,
                        modifier = Modifier.size(21.dp)
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        color = MaterialTheme.colorScheme.onSurface,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Surface(
                    shape = RoundedCornerShape(10.dp),
                    color = if (info.isMuted) {
                        MaterialTheme.colorScheme.surfaceVariant
                    } else {
                        MaterialTheme.colorScheme.primaryContainer
                    }
                ) {
                    Text(
                        text = "${if (isDragging) sliderValue.toInt() else info.percentage}%",
                        style = MaterialTheme.typography.labelLarge,
                        color = if (info.isMuted) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            primary
                        },
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp)
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onStepDown,
                    enabled = info.isAdjustable,
                    modifier = Modifier.testTag("stream_down_${info.type.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Remove,
                        contentDescription = "Decrease $title volume",
                        tint = if (info.isAdjustable) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                        },
                        modifier = Modifier.size(20.dp)
                    )
                }

                Slider(
                    value = sliderValue,
                    onValueChange = { value ->
                        isDragging = true
                        sliderValue = value
                        onPercentChange(value.toInt())
                    },
                    onValueChangeFinished = {
                        isDragging = false
                        onPercentChange(sliderValue.toInt())
                    },
                    valueRange = 0f..100f,
                    enabled = info.isAdjustable,
                    colors = SliderDefaults.colors(
                        thumbColor = primary,
                        activeTrackColor = primary,
                        inactiveTrackColor = MaterialTheme.colorScheme.surfaceVariant
                    ),
                    modifier = Modifier
                        .weight(1f)
                        .testTag("stream_slider_${info.type.id}")
                )

                IconButton(
                    onClick = onStepUp,
                    enabled = info.isAdjustable,
                    modifier = Modifier.testTag("stream_up_${info.type.id}")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Add,
                        contentDescription = "Increase $title volume",
                        tint = if (info.isAdjustable) {
                            MaterialTheme.colorScheme.onSurface
                        } else {
                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.45f)
                        },
                        modifier = Modifier.size(20.dp)
                    )
                }

                IconButton(
                    onClick = onToggleMute,
                    enabled = info.isAdjustable,
                    modifier = Modifier.testTag("stream_mute_${info.type.id}")
                ) {
                    Icon(
                        imageVector = if (info.isMuted) {
                            Icons.AutoMirrored.Rounded.VolumeOff
                        } else {
                            Icons.AutoMirrored.Rounded.VolumeUp
                        },
                        contentDescription = if (info.isMuted) "Unmute $title" else "Mute $title",
                        tint = if (info.isMuted) {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            primary
                        },
                        modifier = Modifier.size(20.dp)
                    )
                }
            }

            if (restrictionText != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 2.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = null,
                        tint = VolumeXThemeTokens.extra.warning,
                        modifier = Modifier.size(14.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                        text = restrictionText,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
fun QuickTogglePill(
    title: String,
    active: Boolean,
    icon: ImageVector,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val bgColor = if (active) MaterialTheme.colorScheme.primaryContainer else MaterialTheme.colorScheme.surface
    val borderColor = if (active) MaterialTheme.colorScheme.primary.copy(alpha = 0.35f) else VolumeXThemeTokens.extra.cardBorder
    val contentTint = if (active) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant

    Surface(
        modifier = modifier
            .height(60.dp)
            .clip(RoundedCornerShape(18.dp))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(18.dp),
        color = bgColor,
        border = BorderStroke(1.dp, borderColor),
        shadowElevation = if (active) 0.dp else 1.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxSize()
                .padding(horizontal = 14.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(
                        if (active) MaterialTheme.colorScheme.primary.copy(alpha = 0.14f)
                        else MaterialTheme.colorScheme.surfaceVariant
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = icon,
                    contentDescription = title,
                    tint = contentTint,
                    modifier = Modifier.size(18.dp)
                )
            }
            Spacer(modifier = Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = title,
                    style = MaterialTheme.typography.labelLarge,
                    color = MaterialTheme.colorScheme.onSurface,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = if (active) "On" else "Off",
                    style = MaterialTheme.typography.labelSmall,
                    color = if (active) VolumeXThemeTokens.extra.success else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }
}
