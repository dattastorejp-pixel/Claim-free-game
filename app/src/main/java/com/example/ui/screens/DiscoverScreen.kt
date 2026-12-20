package com.example.ui.screens

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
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
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.model.AppThemeMode
import com.example.model.ContentModeFilter
import com.example.model.FreeGameOffer
import com.example.model.PlatformFilter
import com.example.model.StoreType
import com.example.ui.components.ContentModeSliderPill
import com.example.ui.components.FreeGameCard
import com.example.ui.components.PlatformSliderPill
import com.example.ui.components.SmartFiltersSheet
import com.example.ui.components.StatMiniCard
import com.example.ui.components.StoreFilterRow
import com.example.ui.components.ThemeModeSliderPill
import com.example.ui.components.VaultEmptyState
import com.example.ui.components.formatRelativeCheckTime
import com.example.ui.components.neonGlow
import com.example.ui.components.neonGradientGlow
import com.example.ui.theme.LocalAppThemeMode
import com.example.ui.viewmodel.MainUiState
import java.util.Locale

@Composable
fun DiscoverScreen(
    uiState: MainUiState,
    onRefresh: () -> Unit,
    onSelectStoreFilter: (StoreType?) -> Unit,
    onSearchChange: (String) -> Unit,
    onToggleHideClaimed: () -> Unit,
    onMinScoreChange: (Int) -> Unit,
    onIncludeUnratedChange: (Boolean) -> Unit,
    onToggleExcludedTag: (String) -> Unit,
    onAddCustomTag: (String) -> Unit,
    onResetFilters: () -> Unit,
    onStartQueue: () -> Unit,
    onOfferClick: (FreeGameOffer) -> Unit,
    onClaimClick: (FreeGameOffer) -> Unit,
    onMarkClaimedClick: (FreeGameOffer) -> Unit,
    onShareClick: (FreeGameOffer) -> Unit,
    onThemeModeChange: (AppThemeMode) -> Unit,
    onPlatformChange: (PlatformFilter) -> Unit,
    onContentModeChange: (ContentModeFilter) -> Unit,
    onOpenSettings: () -> Unit,
    modifier: Modifier = Modifier
) {
    var showSmartFilters by remember { mutableStateOf(false) }
    val activeFilterCount = uiState.settings.activeSmartFilterCount + (if (uiState.hideClaimed) 1 else 0)

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .testTag("discover_list"),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 14.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item(key = "theme_slider") {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    ThemeModeSliderPill(
                        selectedMode = uiState.settings.themeMode,
                        onModeSelected = onThemeModeChange,
                        compactLabels = false
                    )
                    PlatformSliderPill(
                        selectedPlatform = uiState.settings.selectedPlatform,
                        onPlatformSelected = onPlatformChange,
                        counts = uiState.platformCounts
                    )
                    ContentModeSliderPill(
                        selectedMode = uiState.settings.contentMode,
                        onModeSelected = onContentModeChange,
                        counts = uiState.contentModeCounts
                    )
                }
            }

            item(key = "hero_vault") {
                VaultHeroBanner(
                    uiState = uiState,
                    onRefresh = onRefresh,
                    onStartQueue = onStartQueue
                )
            }

            item(key = "alerts") {
                AnimatedVisibility(visible = uiState.errorMessage != null || uiState.statusBanner != null) {
                    val isError = uiState.errorMessage != null
                    val message = uiState.errorMessage ?: uiState.statusBanner.orEmpty()
                    Surface(
                        color = if (isError) MaterialTheme.colorScheme.errorContainer else MaterialTheme.colorScheme.tertiaryContainer,
                        shape = RoundedCornerShape(14.dp),
                        border = BorderStroke(
                            1.dp,
                            if (isError) MaterialTheme.colorScheme.error.copy(alpha = 0.5f)
                            else MaterialTheme.colorScheme.tertiary.copy(alpha = 0.45f)
                        ),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CloudOff,
                                contentDescription = null,
                                tint = if (isError) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(20.dp)
                            )
                            Text(
                                text = message,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedButton(
                                onClick = onRefresh,
                                modifier = Modifier
                                    .height(48.dp)
                                    .testTag("retry_sync_button"),
                                shape = RoundedCornerShape(10.dp),
                                contentPadding = PaddingValues(horizontal = 12.dp)
                            ) {
                                Text("Retry", color = MaterialTheme.colorScheme.onSurface)
                            }
                        }
                    }
                }
            }

            item(key = "search_filters") {
                val isNeon = LocalAppThemeMode.current == AppThemeMode.NEON_PASTEL
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        OutlinedTextField(
                            value = uiState.searchQuery,
                            onValueChange = onSearchChange,
                            placeholder = {
                                Text(
                                    text = "Search games & stores",
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Search,
                                    contentDescription = "Search",
                                    tint = if (isNeon) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            },
                            trailingIcon = {
                                if (uiState.searchQuery.isNotEmpty()) {
                                    IconButton(
                                        onClick = { onSearchChange("") },
                                        modifier = Modifier.testTag("clear_search_button")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Rounded.Close,
                                            contentDescription = "Clear search"
                                        )
                                    }
                                }
                            },
                            singleLine = true,
                            shape = RoundedCornerShape(14.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = MaterialTheme.colorScheme.surface,
                                unfocusedContainerColor = MaterialTheme.colorScheme.surface,
                                focusedBorderColor = MaterialTheme.colorScheme.primary,
                                unfocusedBorderColor = if (isNeon) MaterialTheme.colorScheme.outline.copy(alpha = 0.85f) else MaterialTheme.colorScheme.outlineVariant
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("discover_search_input")
                        )

                        FilterChip(
                            selected = activeFilterCount > 0,
                            onClick = { showSmartFilters = true },
                            label = {
                                Text(
                                    text = if (activeFilterCount > 0) "Filters ($activeFilterCount)" else "Filters",
                                    maxLines = 1
                                )
                            },
                            leadingIcon = {
                                Icon(
                                    imageVector = Icons.Rounded.Tune,
                                    contentDescription = "Open smart filters",
                                    modifier = Modifier.size(16.dp)
                                )
                            },
                            colors = FilterChipDefaults.filterChipColors(
                                containerColor = if (isNeon) MaterialTheme.colorScheme.surface else Color.Transparent,
                                selectedContainerColor = MaterialTheme.colorScheme.primaryContainer,
                                selectedLabelColor = MaterialTheme.colorScheme.primary,
                                selectedLeadingIconColor = MaterialTheme.colorScheme.primary
                            ),
                            border = FilterChipDefaults.filterChipBorder(
                                enabled = true,
                                selected = activeFilterCount > 0,
                                borderColor = if (isNeon) MaterialTheme.colorScheme.secondary.copy(alpha = 0.65f) else MaterialTheme.colorScheme.outlineVariant,
                                selectedBorderColor = MaterialTheme.colorScheme.primary.copy(alpha = 0.9f)
                            ),
                            modifier = Modifier
                                .height(48.dp)
                                .neonGlow(
                                    color = MaterialTheme.colorScheme.primary,
                                    cornerRadius = 12.dp,
                                    spread = 5.dp,
                                    intensity = 0.8f,
                                    enabled = isNeon && activeFilterCount > 0
                                )
                                .testTag("smart_filters_button")
                        )
                    }

                    if (uiState.settings.contentMode == ContentModeFilter.GIVEAWAY) {
                        StoreFilterRow(
                            enabledStores = uiState.settings.enabledStores,
                            selectedStore = uiState.selectedStoreFilter,
                            onSelectStore = onSelectStoreFilter
                        )
                    }
                }
            }

            if (uiState.isRefreshing && uiState.activeOffers.isEmpty()) {
                item(key = "loading_state") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(vertical = 56.dp),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        CircularProgressIndicator(color = MaterialTheme.colorScheme.primary)
                        Text(
                            text = "Scanning Epic, GamerPower, CheapShark & r/FGF...",
                            style = MaterialTheme.typography.bodyMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else if (uiState.activeOffers.isEmpty()) {
                item(key = "empty_state") {
                    VaultEmptyState(
                        title = when {
                            uiState.settings.contentMode == ContentModeFilter.INTERESTING_DEMO &&
                                uiState.settings.selectedPlatform != PlatformFilter.PC ->
                                "Steam Demos Are on PC"
                            uiState.settings.contentMode == ContentModeFilter.INTERESTING_DEMO ->
                                "No 80+ Demos Found Yet"
                            uiState.settings.enabledStores.isEmpty() || uiState.settings.enabledFeeds.isEmpty() -> "No Sources Enabled"
                            activeFilterCount > 0 -> "Filtered Out All Offers"
                            else -> "No ${uiState.settings.selectedPlatform.label} Drops"
                        },
                        subtitle = when {
                            uiState.settings.contentMode == ContentModeFilter.INTERESTING_DEMO &&
                                uiState.settings.selectedPlatform != PlatformFilter.PC ->
                                "Interesting demos (review score above 80%) are pulled live from Steam for PC. Switch to PC to browse them."
                            uiState.settings.contentMode == ContentModeFilter.INTERESTING_DEMO ->
                                "Refresh to pull top-rated playable Steam demos scoring strictly higher than 80%."
                            uiState.settings.enabledStores.isEmpty() || uiState.settings.enabledFeeds.isEmpty() ->
                                "Turn on at least one storefront and feed source in Settings to monitor free game giveaways."
                            activeFilterCount > 0 ->
                                "Your review score or skip tag filters hid all active giveaways. Reset filters to see them again."
                            else ->
                                "No free-to-keep ${uiState.settings.selectedPlatform.label} offers are live right now. Switch platforms or refresh to scan again."
                        },
                        action = {
                            when {
                                uiState.settings.contentMode == ContentModeFilter.GIVEAWAY &&
                                    (uiState.settings.enabledStores.isEmpty() || uiState.settings.enabledFeeds.isEmpty()) -> {
                                    Button(
                                        onClick = onOpenSettings,
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("open_settings_empty_button"),
                                        shape = RoundedCornerShape(12.dp)
                                    ) { Text("Open Settings") }
                                }
                                activeFilterCount > 0 -> {
                                    Button(
                                        onClick = onResetFilters,
                                        modifier = Modifier
                                            .height(48.dp)
                                            .testTag("reset_filters_empty_button"),
                                        shape = RoundedCornerShape(12.dp)
                                    ) { Text("Reset Filters") }
                                }
                                else -> {
                                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                        if (uiState.settings.selectedPlatform != PlatformFilter.PC) {
                                            OutlinedButton(
                                                onClick = { onPlatformChange(PlatformFilter.PC) },
                                                modifier = Modifier
                                                    .height(48.dp)
                                                    .testTag("switch_to_pc_empty_button"),
                                                shape = RoundedCornerShape(12.dp)
                                            ) { Text("Show PC") }
                                        }
                                        Button(
                                            onClick = onRefresh,
                                            modifier = Modifier
                                                .height(48.dp)
                                                .testTag("refresh_empty_button"),
                                            shape = RoundedCornerShape(12.dp)
                                        ) {
                                            Icon(
                                                imageVector = Icons.Rounded.Refresh,
                                                contentDescription = null,
                                                modifier = Modifier.size(18.dp)
                                            )
                                            Spacer(modifier = Modifier.width(6.dp))
                                            Text("Scan Now")
                                        }
                                    }
                                }
                            }
                        }
                    )
                }
            } else {
                item(key = "section_header") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(top = 4.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = buildString {
                                append(
                                    when {
                                        uiState.settings.contentMode == ContentModeFilter.INTERESTING_DEMO -> "INTERESTING DEMOS (SCORE > 80)"
                                        uiState.settings.listOnlyMode -> "FREE OFFERS (LIST ONLY)"
                                        uiState.settings.gamesOnlyFilter -> "FREE-TO-KEEP GAMES"
                                        else -> "ALL ACTIVE FREE DROPS"
                                    }
                                )
                                append(" • ${uiState.settings.selectedPlatform.label.uppercase(Locale.US)}")
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Text(
                            text = "${uiState.activeOffers.size} shown",
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                }

                items(
                    items = uiState.activeOffers,
                    key = { it.id }
                ) { offer ->
                    FreeGameCard(
                        offer = offer,
                        listOnlyMode = uiState.settings.listOnlyMode,
                        onCardClick = { onOfferClick(offer) },
                        onClaimClick = { onClaimClick(offer) },
                        onMarkClaimedClick = { onMarkClaimedClick(offer) },
                        onShareClick = { onShareClick(offer) }
                    )
                }
            }
        }
    }

    if (showSmartFilters) {
        SmartFiltersSheet(
            settings = uiState.settings,
            hideClaimed = uiState.hideClaimed,
            onToggleHideClaimed = onToggleHideClaimed,
            onMinScoreChange = onMinScoreChange,
            onIncludeUnratedChange = onIncludeUnratedChange,
            onToggleExcludedTag = onToggleExcludedTag,
            onAddCustomTag = onAddCustomTag,
            onResetFilters = onResetFilters,
            onDismiss = { showSmartFilters = false }
        )
    }
}

@Composable
private fun VaultHeroBanner(
    uiState: MainUiState,
    onRefresh: () -> Unit,
    onStartQueue: () -> Unit
) {
    val themeMode = LocalAppThemeMode.current
    val scrimBrush = when (themeMode) {
        AppThemeMode.NEON_PASTEL -> Brush.horizontalGradient(
            0.0f to Color(0xFF27233D).copy(alpha = 0.96f),
            0.58f to Color(0xFF392B5B).copy(alpha = 0.80f),
            1.0f to Color(0xFF224256).copy(alpha = 0.45f)
        )
        AppThemeMode.LIGHT -> Brush.horizontalGradient(
            0.0f to MaterialTheme.colorScheme.surface.copy(alpha = 0.94f),
            0.62f to MaterialTheme.colorScheme.surface.copy(alpha = 0.80f),
            1.0f to MaterialTheme.colorScheme.surface.copy(alpha = 0.56f)
        )
        AppThemeMode.DARK -> Brush.horizontalGradient(
            0.0f to MaterialTheme.colorScheme.background.copy(alpha = 0.96f),
            0.62f to MaterialTheme.colorScheme.background.copy(alpha = 0.78f),
            1.0f to MaterialTheme.colorScheme.background.copy(alpha = 0.40f)
        )
    }

    val isNeon = themeMode == AppThemeMode.NEON_PASTEL
    val heroBorder = if (isNeon) {
        BorderStroke(
            1.5.dp,
            Brush.horizontalGradient(
                listOf(Color(0xFFFF9EEA), Color(0xFFC9A0FF), Color(0xFFA5F3FF))
            )
        )
    } else {
        BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
    }

    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .neonGradientGlow(
                startColor = Color(0xFFFF9EEA),
                endColor = Color(0xFFA5F3FF),
                cornerRadius = 24.dp,
                spread = 11.dp,
                intensity = 1.0f,
                enabled = isNeon
            )
            .clip(RoundedCornerShape(24.dp)),
        shape = RoundedCornerShape(24.dp),
        border = heroBorder
    ) {
        Box(modifier = Modifier.fillMaxWidth()) {
            Image(
                painter = painterResource(id = R.drawable.img_vault_hero_1797728489774),
                contentDescription = "Free Games Vault header",
                contentScale = ContentScale.Crop,
                modifier = Modifier.matchParentSize()
            )
            Box(
                modifier = Modifier
                    .matchParentSize()
                    .background(scrimBrush)
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Top
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        val isDemoMode = uiState.settings.contentMode == ContentModeFilter.INTERESTING_DEMO
                        Text(
                            text = if (isDemoMode) {
                                "STEAM DEMOS • SCORE > 80%"
                            } else {
                                "FREE GAMES VAULT • ${uiState.settings.enabledFeeds.size} FEEDS"
                            },
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary
                        )
                        Spacer(modifier = Modifier.height(4.dp))
                        Text(
                            text = when {
                                isDemoMode && uiState.unclaimedActiveCount > 0 -> "${uiState.unclaimedActiveCount} Top Demos"
                                isDemoMode -> "No Demos Yet"
                                uiState.unclaimedActiveCount > 0 -> "${uiState.unclaimedActiveCount} Ready to Claim"
                                else -> "All Caught Up"
                            },
                            style = MaterialTheme.typography.headlineMedium,
                            color = MaterialTheme.colorScheme.onBackground
                        )
                        Spacer(modifier = Modifier.height(2.dp))
                        Text(
                            text = formatRelativeCheckTime(uiState.settings.lastCheckedMs),
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }

                    IconButton(
                        onClick = onRefresh,
                        enabled = !uiState.isRefreshing,
                        modifier = Modifier
                            .clip(RoundedCornerShape(12.dp))
                            .background(MaterialTheme.colorScheme.surface.copy(alpha = 0.78f))
                            .testTag("refresh_offers_button")
                    ) {
                        if (uiState.isRefreshing) {
                            CircularProgressIndicator(
                                color = MaterialTheme.colorScheme.primary,
                                strokeWidth = 2.dp,
                                modifier = Modifier.size(20.dp)
                            )
                        } else {
                            Icon(
                                imageVector = Icons.Rounded.Refresh,
                                contentDescription = "Refresh free games",
                                tint = MaterialTheme.colorScheme.onBackground
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(14.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    StatMiniCard(
                        label = "Unclaimed",
                        value = uiState.unclaimedActiveCount.toString(),
                        accent = MaterialTheme.colorScheme.primary,
                        modifier = Modifier.weight(1f)
                    )
                    StatMiniCard(
                        label = "Claimed",
                        value = uiState.totalClaimedCount.toString(),
                        accent = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.weight(1f)
                    )
                    StatMiniCard(
                        label = "Saved",
                        value = String.format(Locale.US, "$%.0f", uiState.totalSavedUsd),
                        accent = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.weight(1f)
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))

                Button(
                    onClick = onStartQueue,
                    enabled = uiState.activeOffers.any { !it.isClaimed && !it.isSkipped },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .neonGradientGlow(
                            startColor = Color(0xFFFF9EEA),
                            endColor = Color(0xFFC9A0FF),
                            cornerRadius = 14.dp,
                            spread = 8.dp,
                            intensity = 1.15f,
                            enabled = isNeon && uiState.activeOffers.any { !it.isClaimed && !it.isSkipped }
                        )
                        .testTag("claim_queue_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary,
                        disabledContainerColor = MaterialTheme.colorScheme.surfaceVariant,
                        disabledContentColor = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Bolt,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    val unclaimedVisible = uiState.activeOffers.count { !it.isClaimed && !it.isSkipped }
                    Text(
                        text = when {
                            unclaimedVisible == 0 -> "Nothing Left to Claim"
                            uiState.settings.listOnlyMode -> "Review Unclaimed Queue ($unclaimedVisible)"
                            else -> "Claim All Unclaimed ($unclaimedVisible)"
                        },
                        maxLines = 1
                    )
                }
            }
        }
    }
}
