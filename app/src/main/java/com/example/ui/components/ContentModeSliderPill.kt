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
import androidx.compose.material.icons.rounded.CardGiftcard
import androidx.compose.material.icons.rounded.Star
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
import com.example.model.ContentModeFilter
import com.example.ui.theme.LocalAppThemeMode

/**
 * Tactile 2-position sliding pill switcher for [Giveaway | Interesting Demo].
 * Interesting Demo shows real Steam demos with review score strictly higher than 80%.
 */
@Composable
fun ContentModeSliderPill(
    selectedMode: ContentModeFilter,
    onModeSelected: (ContentModeFilter) -> Unit,
    modifier: Modifier = Modifier,
    counts: Map<ContentModeFilter, Int> = emptyMap()
) {
    val modes = ContentModeFilter.entries
    val selectedIndex = modes.indexOf(selectedMode).coerceAtLeast(0)
    val density = LocalDensity.current
    val themeMode = LocalAppThemeMode.current
    val isNeon = themeMode == AppThemeMode.NEON_PASTEL

    val (glowStart, glowEnd) = when (themeMode) {
        AppThemeMode.NEON_PASTEL -> when (selectedMode) {
            ContentModeFilter.GIVEAWAY -> Color(0xFFFF9EEA) to Color(0xFFC9A0FF)        // Bubblegum Pink → Electric Lavender
            ContentModeFilter.INTERESTING_DEMO -> Color(0xFFFFF29B) to Color(0xFFA5F3FF) // Lemon Pop → Neon Aqua
        }
        AppThemeMode.DARK -> when (selectedMode) {
            ContentModeFilter.GIVEAWAY -> Color(0xFF00E5A0) to Color(0xFF3B9EFF)
            ContentModeFilter.INTERESTING_DEMO -> Color(0xFFFFB830) to Color(0xFFC084FC)
        }
        AppThemeMode.LIGHT -> when (selectedMode) {
            ContentModeFilter.GIVEAWAY -> Color(0xFF009E6E) to Color(0xFF0EA5E9)
            ContentModeFilter.INTERESTING_DEMO -> Color(0xFFD97706) to Color(0xFF7C3AED)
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
            .testTag("content_mode_slider_pill"),
        shape = RoundedCornerShape(25.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        border = BorderStroke(if (isNeon) 1.5.dp else 1.dp, trackBorderBrush)
    ) {
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(4.dp)
        ) {
            val segmentWidth = maxWidth / modes.size
            val segmentWidthPx = with(density) { segmentWidth.toPx() }
            var cumulativeDragPx by remember(selectedMode) { mutableFloatStateOf(0f) }

            val thumbOffset by animateDpAsState(
                targetValue = segmentWidth * selectedIndex,
                animationSpec = spring(
                    dampingRatio = 0.78f,
                    stiffness = Spring.StiffnessMediumLow
                ),
                label = "content_slider_offset"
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
                AppThemeMode.DARK -> Color(0xFFFFF2C6).copy(alpha = 0.45f)
                AppThemeMode.LIGHT -> Color.White.copy(alpha = 0.45f)
            }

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
                                    cumulativeDragPx > segmentWidthPx * 0.22f -> 1
                                    cumulativeDragPx < -segmentWidthPx * 0.22f -> -1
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
                        isSelected && themeMode == AppThemeMode.LIGHT -> Color.White
                        isSelected && themeMode == AppThemeMode.NEON_PASTEL -> Color(0xFF27233D)
                        isSelected && themeMode == AppThemeMode.DARK -> Color(0xFF1A1405)
                        else -> MaterialTheme.colorScheme.onSurfaceVariant
                    }

                    val icon = when (mode) {
                        ContentModeFilter.GIVEAWAY -> Icons.Rounded.CardGiftcard
                        ContentModeFilter.INTERESTING_DEMO -> Icons.Rounded.Star
                    }

                    val baseLabel = if (segmentWidth < 152.dp) mode.shortLabel else mode.label
                    val count = counts[mode]
                    val labelText = if (count != null && count > 0) "$baseLabel ($count)" else baseLabel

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
                            .testTag("content_mode_${mode.id}"),
                        contentAlignment = Alignment.Center
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(5.dp)
                        ) {
                            Icon(
                                imageVector = icon,
                                contentDescription = mode.label,
                                tint = contentColor,
                                modifier = Modifier.size(15.dp)
                            )
                            Text(
                                text = labelText,
                                style = MaterialTheme.typography.labelLarge.copy(
                                    fontSize = if (segmentWidth < 156.dp) TextUnit(12f, TextUnitType.Sp)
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
