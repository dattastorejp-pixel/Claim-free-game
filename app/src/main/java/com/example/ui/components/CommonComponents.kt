package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.StoreType
import com.example.ui.theme.LocalAppThemeMode
import com.example.ui.theme.badgeColor
import com.example.ui.theme.badgeContainerColor
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.concurrent.TimeUnit

@Composable
fun StoreBadgeChip(
    store: StoreType,
    modifier: Modifier = Modifier
) {
    val themeMode = LocalAppThemeMode.current
    val isNeon = themeMode == com.example.model.AppThemeMode.NEON_PASTEL
    val fg = store.badgeColor(themeMode)
    val bg = store.badgeContainerColor(themeMode)
    Surface(
        modifier = modifier.neonGlow(
            color = fg,
            cornerRadius = 8.dp,
            spread = 4.dp,
            intensity = 0.7f,
            enabled = isNeon
        ),
        color = bg.copy(alpha = 0.92f),
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, fg.copy(alpha = if (isNeon) 0.75f else 0.35f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .neonGlow(color = fg, cornerRadius = 3.dp, spread = 3.dp, intensity = 1.1f, enabled = isNeon)
                    .clip(CircleShape)
                    .background(fg)
            )
            Text(
                text = store.shortName.uppercase(Locale.US),
                style = MaterialTheme.typography.labelSmall,
                color = fg,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}

@Composable
fun StatusPill(
    label: String,
    tint: Color,
    container: Color,
    leadingCheck: Boolean = false,
    modifier: Modifier = Modifier
) {
    Surface(
        modifier = modifier,
        color = container,
        shape = RoundedCornerShape(8.dp),
        border = BorderStroke(1.dp, tint.copy(alpha = 0.4f))
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (leadingCheck) {
                Icon(
                    imageVector = Icons.Rounded.CheckCircle,
                    contentDescription = null,
                    tint = tint,
                    modifier = Modifier.size(12.dp)
                )
            }
            Text(
                text = label,
                style = MaterialTheme.typography.labelSmall,
                color = tint,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}

@Composable
fun ReviewScorePill(
    percent: Int,
    modifier: Modifier = Modifier
) {
    val tint = when {
        percent >= 80 -> MaterialTheme.colorScheme.primary
        percent >= 55 -> MaterialTheme.colorScheme.tertiary
        else -> MaterialTheme.colorScheme.error
    }
    val container = when {
        percent >= 80 -> MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.92f)
        percent >= 55 -> MaterialTheme.colorScheme.tertiaryContainer.copy(alpha = 0.92f)
        else -> MaterialTheme.colorScheme.errorContainer.copy(alpha = 0.92f)
    }
    StatusPill(
        label = "$percent% ★",
        tint = tint,
        container = container,
        modifier = modifier
    )
}

@Composable
fun StoreFilterRow(
    enabledStores: Set<StoreType>,
    selectedStore: StoreType?,
    onSelectStore: (StoreType?) -> Unit,
    modifier: Modifier = Modifier
) {
    val themeMode = LocalAppThemeMode.current
    Row(
        modifier = modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState())
            .padding(vertical = 4.dp),
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        FilterPillButton(
            label = "All",
            accent = MaterialTheme.colorScheme.primary,
            selected = selectedStore == null,
            tag = "filter_store_all",
            onClick = { onSelectStore(null) }
        )
        StoreType.entries.filter { it in enabledStores }.forEach { store ->
            FilterPillButton(
                label = store.shortName,
                accent = store.badgeColor(themeMode),
                selected = selectedStore == store,
                tag = "filter_store_${store.id}",
                onClick = { onSelectStore(store) }
            )
        }
    }
}

@Composable
private fun FilterPillButton(
    label: String,
    accent: Color,
    selected: Boolean,
    tag: String,
    onClick: () -> Unit
) {
    val isNeon = LocalAppThemeMode.current == com.example.model.AppThemeMode.NEON_PASTEL
    val bg = if (selected) accent.copy(alpha = if (isNeon) 0.24f else 0.18f) else MaterialTheme.colorScheme.surfaceVariant
    val border = if (selected) accent.copy(alpha = if (isNeon) 0.95f else 0.72f) else MaterialTheme.colorScheme.outlineVariant
    val fg = if (selected) accent else MaterialTheme.colorScheme.onSurfaceVariant

    Box(
        modifier = Modifier
            .minimumInteractiveComponentSize()
            .neonGlow(
                color = accent,
                cornerRadius = 12.dp,
                spread = 6.dp,
                intensity = 0.95f,
                enabled = isNeon && selected
            )
            .clip(RoundedCornerShape(12.dp))
            .background(bg)
            .border(if (isNeon && selected) 1.5.dp else 1.dp, border, RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .testTag(tag)
            .padding(horizontal = 14.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            style = MaterialTheme.typography.titleSmall,
            color = fg,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

@Composable
fun VaultEmptyState(
    title: String,
    subtitle: String,
    modifier: Modifier = Modifier,
    action: (@Composable () -> Unit)? = null
) {
    Column(
        modifier = modifier
            .fillMaxWidth()
            .padding(horizontal = 28.dp, vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Image(
            painter = painterResource(id = R.drawable.img_empty_vault_1797728489952),
            contentDescription = title,
            contentScale = ContentScale.Crop,
            modifier = Modifier
                .size(148.dp)
                .clip(RoundedCornerShape(28.dp))
                .border(1.dp, MaterialTheme.colorScheme.outlineVariant, RoundedCornerShape(28.dp))
        )
        Spacer(modifier = Modifier.height(20.dp))
        Text(
            text = title,
            style = MaterialTheme.typography.headlineSmall,
            color = MaterialTheme.colorScheme.onBackground,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(8.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            textAlign = TextAlign.Center
        )
        if (action != null) {
            Spacer(modifier = Modifier.height(20.dp))
            action()
        }
    }
}

@Composable
fun StatMiniCard(
    label: String,
    value: String,
    accent: Color,
    modifier: Modifier = Modifier
) {
    val isNeon = LocalAppThemeMode.current == com.example.model.AppThemeMode.NEON_PASTEL
    Surface(
        modifier = modifier.neonGlow(
            color = accent,
            cornerRadius = 14.dp,
            spread = 5.dp,
            intensity = 0.65f,
            enabled = isNeon
        ),
        color = MaterialTheme.colorScheme.surface.copy(alpha = if (isNeon) 0.88f else 0.90f),
        shape = RoundedCornerShape(14.dp),
        border = BorderStroke(1.dp, if (isNeon) accent.copy(alpha = 0.65f) else MaterialTheme.colorScheme.outlineVariant)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp)
        ) {
            Text(
                text = label.uppercase(Locale.US),
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                maxLines = 1
            )
            Spacer(modifier = Modifier.height(3.dp))
            Text(
                text = value,
                style = MaterialTheme.typography.titleLarge,
                color = accent,
                fontWeight = FontWeight.Bold,
                maxLines = 1
            )
        }
    }
}

@Composable
fun CountdownBadge(
    label: String,
    urgent: Boolean = false,
    modifier: Modifier = Modifier
) {
    val tint = if (urgent) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.tertiary
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.Schedule,
            contentDescription = null,
            tint = tint,
            modifier = Modifier.size(14.dp)
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            color = tint,
            maxLines = 1
        )
    }
}

@Composable
fun VerifiedDomainBadge(
    domain: String,
    isTrusted: Boolean,
    modifier: Modifier = Modifier
) {
    val tint = if (isTrusted) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.tertiary
    Row(
        modifier = modifier,
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Icon(
            imageVector = Icons.Rounded.VerifiedUser,
            contentDescription = if (isTrusted) "Verified storefront" else "External site",
            tint = tint,
            modifier = Modifier.size(14.dp)
        )
        Text(
            text = domain.ifBlank { "Loading..." },
            style = MaterialTheme.typography.labelSmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis
        )
    }
}

fun formatTimeRemaining(endTimestampMs: Long?, nowMs: Long = System.currentTimeMillis()): Pair<String, Boolean> {
    if (endTimestampMs == null) return "Limited time" to false
    val diff = endTimestampMs - nowMs
    if (diff <= 0) return "Ending soon" to true
    val days = TimeUnit.MILLISECONDS.toDays(diff)
    val hours = TimeUnit.MILLISECONDS.toHours(diff) % 24
    val minutes = TimeUnit.MILLISECONDS.toMinutes(diff) % 60
    return when {
        days >= 2 -> "${days}d ${hours}h left" to false
        days == 1L -> "1d ${hours}h left" to false
        hours >= 1 -> "${hours}h ${minutes}m left" to true
        else -> "${minutes.coerceAtLeast(1)}m left" to true
    }
}

fun formatStartsIn(startTimestampMs: Long?, nowMs: Long = System.currentTimeMillis()): String {
    if (startTimestampMs == null) return "Coming soon"
    val diff = startTimestampMs - nowMs
    if (diff <= 0) return "Unlocks now"
    val days = TimeUnit.MILLISECONDS.toDays(diff)
    val hours = TimeUnit.MILLISECONDS.toHours(diff) % 24
    return when {
        days >= 2 -> "Unlocks in ${days}d ${hours}h"
        days == 1L -> "Unlocks tomorrow (${hours}h)"
        else -> "Unlocks in ${hours.coerceAtLeast(1)}h"
    }
}

fun formatShortDate(timestampMs: Long?): String {
    if (timestampMs == null) return "TBA"
    return SimpleDateFormat("MMM d, HH:mm", Locale.US).format(Date(timestampMs))
}

fun formatRelativeCheckTime(timestampMs: Long): String {
    if (timestampMs <= 0L) return "Not synced yet"
    val diffMin = TimeUnit.MILLISECONDS.toMinutes(System.currentTimeMillis() - timestampMs)
    return when {
        diffMin < 1 -> "Synced just now"
        diffMin < 60 -> "Synced ${diffMin}m ago"
        diffMin < 1440 -> "Synced ${diffMin / 60}h ago"
        else -> "Synced ${SimpleDateFormat("MMM d", Locale.US).format(Date(timestampMs))}"
    }
}
