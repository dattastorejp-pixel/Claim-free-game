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
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.DarkMode
import androidx.compose.material.icons.rounded.LightMode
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

/**
 * Tactile 3-position sliding pill switcher for [Light | Neon Pastel | Dark].
 * Supports both single-tap segment selection and horizontal drag-to-slide snapping.
 */
@Composable
fun ThemeModeSliderPill(
    selectedMode: AppThemeMode,
    onModeSelected: (AppThemeMode) -> Unit,
    modifier: Modifier = Modifier,
    compactLabels: Boolean = false
) {
    val modes = AppThemeMode.entries
    val selectedIndex = modes.indexOf(selectedMode).coerceAtLeast(0)
    val density = LocalDensity.current
    val isNeon = selectedMode == AppThemeMode.NEON_PASTEL

    val trackBorderBrush = when (selectedMode) {
        AppThemeMode.LIGHT -> Brush.horizontalGradient(
            listOf(Color(0xFF94A3B8), Color(0xFFCBD5E1), Color(0xFF94A3B8))
        )
        AppThemeMode.NEON_PASTEL -> Brush.horizontalGradient(
            listOf(Color(0xFFC9A0FF), Color(0xFFFF9EEA), Color(0xFFA5F3FF))
        )
        AppThemeMode.DARK -> Brush.horizontalGradient(
            listOf(Color(0xFF2A3447), Color(0xFF00E5A0).copy(alpha = 0.55f), Color(0xFF3B9EFF).copy(alpha = 0.55f))
        )
    }

    val trackGlowModifier = when (selectedMode) {
        AppThemeMode.NEON_PASTEL -> Modifier.neonGradientGlow(
            startColor = Color(0xFFC9A0FF),
            endColor = Color(0xFFFF9EEA),
            cornerRadius = 24.dp,
            spread = 9.dp,
            intensity = 1.05f
        )
        AppThemeMode.DARK -> Modifier.neonGlow(
            color = Color(0xFF00E5A0),
            cornerRadius = 24.dp,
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
            .testTag("theme_mode_slider_pill"),
        shape = RoundedCornerShape(25.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(if (isNeon) 1.5.dp else 1.dp, trackBorderBrush)
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(4.dp)
        ) {
            val trackWidth = maxWidth
            val segmentWidth = trackWidth / modes.size
            val segmentWidthPx = with(density) { segmentWidth.toPx() }
            var cumulativeDragPx by remember(selectedMode) { mutableFloatStateOf(0f) }

            val thumbOffset by animateDpAsState(
                targetValue = segmentWidth * selectedIndex,
                animationSpec = spring(
                    dampingRatio = 0.78f,
                    stiffness = Spring.StiffnessMediumLow
                ),
                label = "theme_slider_offset"
            )

            val thumbBrush = when (selectedMode) {
                AppThemeMode.LIGHT -> Brush.horizontalGradient(
                    listOf(Color(0xFF00A878), Color(0xFF0EA5E9))
                )
                AppThemeMode.NEON_PASTEL -> Brush.horizontalGradient(
                    listOf(Color(0xFFC9A0FF), Color(0xFFFF9EEA), Color(0xFFA5F3FF))
                )
                AppThemeMode.DARK -> Brush.horizontalGradient(
                    listOf(Color(0xFF00E5A0), Color(0xFF3B9EFF))
                )
            }

            val thumbBorderColor = when (selectedMode) {
                AppThemeMode.LIGHT -> Color.White.copy(alpha = 0.45f)
                AppThemeMode.NEON_PASTEL -> Color(0xFFF8F4FF).copy(alpha = 0.85f)
                AppThemeMode.DARK -> Color(0xFFB5FFEE).copy(alpha = 0.55f)
            }

            val thumbGlowModifier = when (selectedMode) {
                AppThemeMode.NEON_PASTEL -> Modifier.neonGradientGlow(
                    startColor = Color(0xFFFF9EEA),
                    endColor = Color(0xFFA5F3FF),
                    cornerRadius = 21.dp,
                    spread = 7.dp,
                    intensity = 1.25f
                )
                AppThemeMode.LIGHT -> Modifier.shadow(
                    elevation = 4.dp,
                    shape = RoundedCornerShape(21.dp),
                    ambientColor = Color(0xFF00A878),
                    spotColor = Color(0xFF0EA5E9)
                )
                AppThemeMode.DARK -> Modifier.neonGradientGlow(
                    startColor = Color(0xFF00E5A0),
                    endColor = Color(0xFF3B9EFF),
                    cornerRadius = 21.dp,
                    spread = 5.dp,
                    intensity = 0.65f
                )
            }

            // Sliding active pill thumb
            Box(
                modifier = Modifier
                    .offset(x = thumbOffset)
                    .width(segmentWidth)
                    .fillMaxHeight()
                    .then(thumbGlowModifier)
                    .clip(RoundedCornerShape(21.dp))
                    .background(thumbBrush)
                    .border(1.dp, thumbBorderColor, RoundedCornerShape(21.dp))
            )

            // Segment labels + drag gesture detection
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .pointerInput(selectedMode, segmentWidthPx) {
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
                                    val target = (selectedIndex + step).coerceIn(0, modes.lastIndex)
                                    if (target != selectedIndex) {
                                        onModeSelected(modes[target])
                                    }
                                }
                                cumulativeDragPx = 0f
                            }
                        )
                    }
            ) {
                modes.forEach { mode ->
                    val isSelected = mode == selectedMode
                    val contentColor = when {
                        isSelected && mode == AppThemeMode.LIGHT -> Color(0xFFFFFFFF)
                        isSelected && mode == AppThemeMode.NEON_PASTEL -> Color(0xFF27233D)
                        isSelected && mode == AppThemeMode.DARK -> Color(0xFF031F16)
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    }

                    val icon = when (mode) {
                        AppThemeMode.LIGHT -> Icons.Rounded.LightMode
                        AppThemeMode.NEON_PASTEL -> Icons.Rounded.AutoAwesome
                        AppThemeMode.DARK -> Icons.Rounded.DarkMode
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
                                onClick = { onModeSelected(mode) }
                            )
                            .testTag("theme_mode_${mode.id}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = mode.label,
                                tint = contentColor,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = if (compactLabels || segmentWidth < 110.dp) mode.shortLabel else mode.label,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontSize = if (segmentWidth < 126.dp) TextUnit(12f, TextUnitType.Sp)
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
