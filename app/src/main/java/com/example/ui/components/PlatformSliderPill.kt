package com.example.ui.components

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Android
import androidx.compose.material.icons.rounded.Computer
import androidx.compose.material.icons.rounded.PhoneIphone
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.TextUnitType
import androidx.compose.ui.unit.dp
import com.example.model.AppThemeMode
import com.example.model.PlatformFilter
import com.example.ui.theme.LocalAppThemeMode

/**
 * Tactile 3-position sliding pill switcher for [PC | Android | iOS].
 * Supports both single-tap segment selection and horizontal drag-to-slide snapping.
 */
@Composable
fun PlatformSliderPill(
    selectedPlatform: PlatformFilter,
    onPlatformSelected: (PlatformFilter) -> Unit,
    modifier: Modifier = Modifier,
    counts: Map<PlatformFilter, Int> = emptyMap()
) {
    val platforms = PlatformFilter.entries
    val selectedIndex = platforms.indexOf(selectedPlatform).coerceAtLeast(0)
    val density = LocalDensity.current
    val themeMode = LocalAppThemeMode.current
    val isNeon = themeMode == AppThemeMode.NEON_PASTEL

    val (glowStart, glowEnd) = when (themeMode) {
        AppThemeMode.NEON_PASTEL -> when (selectedPlatform) {
            PlatformFilter.PC -> Color(0xFFC9A0FF) to Color(0xFFA5F3FF)      // Electric Lavender → Neon Aqua
            PlatformFilter.ANDROID -> Color(0xFFB5FFB8) to Color(0xFFA5F3FF) // Mint Glow → Neon Aqua
            PlatformFilter.IOS -> Color(0xFFFF9EEA) to Color(0xFFC9A0FF)     // Bubblegum Pink → Electric Lavender
        }
        AppThemeMode.DARK -> when (selectedPlatform) {
            PlatformFilter.PC -> Color(0xFF3B9EFF) to Color(0xFF00E5A0)
            PlatformFilter.ANDROID -> Color(0xFF00E5A0) to Color(0xFF22D3EE)
            PlatformFilter.IOS -> Color(0xFFC084FC) to Color(0xFF3B9EFF)
        }
        AppThemeMode.LIGHT -> when (selectedPlatform) {
            PlatformFilter.PC -> Color(0xFF1A73E8) to Color(0xFF0EA5E9)
            PlatformFilter.ANDROID -> Color(0xFF009E6E) to Color(0xFF0EA5E9)
            PlatformFilter.IOS -> Color(0xFF7C3AED) to Color(0xFF2563EB)
        }
    }

    val trackBorderBrush = when (themeMode) {
        AppThemeMode.NEON_PASTEL -> Brush.horizontalGradient(listOf(glowStart, glowEnd, glowStart))
        AppThemeMode.DARK -> Brush.horizontalGradient(
            listOf(Color(0xFF2A3447), glowStart.copy(alpha = 0.5f), glowEnd.copy(alpha = 0.5f))
        )
        AppThemeMode.LIGHT -> Brush.horizontalGradient(
            listOf(Color(0xFFCBD5E1), Color(0xFF94A3B8), Color(0xFFCBD5E1))
        )
    }

    val trackGlowModifier = when (themeMode) {
        AppThemeMode.NEON_PASTEL -> Modifier.neonGradientGlow(
            startColor = glowStart,
            endColor = glowEnd,
            cornerRadius = 25.dp,
            spread = 8.dp,
            intensity = 0.95f
        )
        AppThemeMode.DARK -> Modifier.neonGradientGlow(
            startColor = glowStart,
            endColor = glowEnd,
            cornerRadius = 25.dp,
            spread = 5.dp,
            intensity = 0.35f
        )
        AppThemeMode.LIGHT -> Modifier
    }

    Surface(
        modifier = modifier
            .fillMaxWidth()
            .height(50.dp)
            .then(trackGlowModifier)
            .testTag("platform_slider_pill"),
        shape = RoundedCornerShape(25.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(if (isNeon) 1.5.dp else 1.dp, trackBorderBrush)
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(4.dp)
        ) {
            val segmentWidth = maxWidth / platforms.size
            val segmentWidthPx = with(density) { segmentWidth.toPx() }
            var cumulativeDragPx by remember(selectedPlatform) { mutableFloatStateOf(0f) }

            val thumbOffset by animateDpAsState(
                targetValue = segmentWidth * selectedIndex,
                animationSpec = spring(
                    dampingRatio = 0.78f,
                    stiffness = Spring.StiffnessMediumLow
                ),
                label = "platform_slider_offset"
            )

            val thumbGlowModifier = when (themeMode) {
                AppThemeMode.NEON_PASTEL -> Modifier.neonGradientGlow(
                    startColor = glowStart,
                    endColor = glowEnd,
                    cornerRadius = 21.dp,
                    spread = 6.dp,
                    intensity = 1.2f
                )
                AppThemeMode.LIGHT -> Modifier.shadow(
                    elevation = 4.dp,
                    shape = RoundedCornerShape(21.dp),
                    ambientColor = glowStart,
                    spotColor = glowEnd
                )
                AppThemeMode.DARK -> Modifier.neonGradientGlow(
                    startColor = glowStart,
                    endColor = glowEnd,
                    cornerRadius = 21.dp,
                    spread = 5.dp,
                    intensity = 0.65f
                )
            }

            val thumbBorderColor = when (themeMode) {
                AppThemeMode.NEON_PASTEL -> Color(0xFFF8F4FF).copy(alpha = 0.85f)
                AppThemeMode.DARK -> Color(0xFFD6F7FF).copy(alpha = 0.45f)
                AppThemeMode.LIGHT -> Color.White.copy(alpha = 0.45f)
            }

            // Sliding active pill thumb
            Box(
                modifier = Modifier
                    .offset(x = thumbOffset)
                    .width(segmentWidth)
                    .fillMaxHeight()
                    .then(thumbGlowModifier)
                    .clip(RoundedCornerShape(21.dp))
                    .background(Brush.horizontalGradient(listOf(glowStart, glowEnd)))
                    .border(1.dp, thumbBorderColor, RoundedCornerShape(21.dp))
            )

            // Segment labels + drag gesture detection
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(selectedPlatform, segmentWidthPx) {
                        detectHorizontalDragGestures(
                            onDragStart = { cumulativeDragPx = 0f },
                            onHorizontalDrag = { change, dragAmount ->
                                change.consume()
                                cumulativeDragPx += dragAmount
                            },
                            onDragEnd = {
                                val step = when {
                                    cumulativeDragPx > segmentWidthPx * 0.25f -> 1
                                    cumulativeDragPx < -segmentWidthPx * 0.25f -> -1
                                    else -> 0
                                }
                                if (step != 0) {
                                    val target = (selectedIndex + step).coerceIn(0, platforms.lastIndex)
                                    if (target != selectedIndex) {
                                        onPlatformSelected(platforms[target])
                                    }
                                }
                                cumulativeDragPx = 0f
                            }
                        )
                    }
            ) {
                platforms.forEach { platform ->
                    val isSelected = platform == selectedPlatform
                    val contentColor = when {
                        isSelected && themeMode == AppThemeMode.LIGHT -> Color.White
                        isSelected && themeMode == AppThemeMode.NEON_PASTEL -> Color(0xFF27233D)
                        isSelected && themeMode == AppThemeMode.DARK -> Color(0xFF041A24)
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    }

                    val icon = when (platform) {
                        PlatformFilter.PC -> Icons.Rounded.Computer
                        PlatformFilter.ANDROID -> Icons.Rounded.Android
                        PlatformFilter.IOS -> Icons.Rounded.PhoneIphone
                    }

                    val count = counts[platform]
                    val labelText = if (count != null && count > 0 && segmentWidth >= 104.dp) {
                        "${platform.label} $count"
                    } else {
                        platform.label
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxHeight()
                            .clip(RoundedCornerShape(21.dp))
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null,
                                role = Role.Tab,
                                onClick = { onPlatformSelected(platform) }
                            )
                            .testTag("platform_mode_${platform.id}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = platform.label,
                                tint = contentColor,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = labelText,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontSize = if (segmentWidth < 120.dp) TextUnit(12f, TextUnitType.Sp)
                                    else MaterialTheme.typography.labelLarge.fontSize
                                ),
                                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                color = contentColor,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }
    }
}
