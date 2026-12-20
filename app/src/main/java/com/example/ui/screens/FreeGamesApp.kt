package com.example.ui.screens

import android.content.Intent
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.outlined.CalendarMonth
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.SportsEsports
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.EventBusy
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Settings
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SkipNext
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextDecoration
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import coil.compose.AsyncImage
import com.example.model.AppTab
import com.example.model.AppThemeMode
import com.example.model.ClaimStatus
import com.example.model.FreeGameOffer
import com.example.model.OfferAvailability
import com.example.model.PresetSkipTags
import com.example.ui.components.CountdownBadge
import com.example.ui.components.NeonAmbientBackdrop
import com.example.ui.components.ReviewScorePill
import com.example.ui.components.StatusPill
import com.example.ui.components.StoreBadgeChip
import com.example.ui.components.formatShortDate
import com.example.ui.components.formatStartsIn
import com.example.ui.components.formatTimeRemaining
import com.example.ui.theme.LocalAppThemeMode
import com.example.ui.util.ShareCalendarUtils
import com.example.ui.viewmodel.MainViewModel

@Composable
fun FreeGamesApp(
    viewModel: MainViewModel
) {
    val context = LocalContext.current
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(Unit) {
        viewModel.snackbarEvents.collect { msg ->
            snackbarHostState.showSnackbar(msg)
        }
    }

    BackHandler(enabled = uiState.browserSession == null && uiState.activeTab != AppTab.DISCOVER) {
        viewModel.selectTab(AppTab.DISCOVER)
    }

    val handleShare: (FreeGameOffer) -> Unit = { offer ->
        val ok = ShareCalendarUtils.shareOffer(context, offer)
        if (!ok) viewModel.emitMessage("Unable to open share menu")
    }

    val handleRemind: (FreeGameOffer) -> Unit = { offer ->
        val ok = ShareCalendarUtils.addOfferReminderToCalendar(context, offer)
        if (!ok) viewModel.emitMessage("No calendar app found on this device")
    }

    val themeMode = LocalAppThemeMode.current
    val backdropModifier = if (themeMode == AppThemeMode.NEON_PASTEL) {
        Modifier.background(
            Brush.linearGradient(
                colors = listOf(
                    Color(0xFF27233D),
                    Color(0xFF32274E),
                    Color(0xFF22304B)
                )
            )
        )
    } else {
        Modifier.background(MaterialTheme.colorScheme.background)
    }

    Box(modifier = Modifier.fillMaxSize().then(backdropModifier)) {
        if (themeMode == AppThemeMode.NEON_PASTEL) {
            NeonAmbientBackdrop()
        }
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp

            Scaffold(
                containerColor = Color.Transparent,
                contentWindowInsets = WindowInsets.safeDrawing,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                bottomBar = {
                    if (!useRail) {
                        Column {
                            if (themeMode == AppThemeMode.NEON_PASTEL) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .height(1.5.dp)
                                        .background(
                                            Brush.horizontalGradient(
                                                listOf(
                                                    Color(0xFFC9A0FF).copy(alpha = 0.75f),
                                                    Color(0xFFFF9EEA).copy(alpha = 0.9f),
                                                    Color(0xFFA5F3FF).copy(alpha = 0.75f)
                                                )
                                            )
                                        )
                                )
                            }
                            NavigationBar(
                                containerColor = if (themeMode == AppThemeMode.NEON_PASTEL) {
                                    MaterialTheme.colorScheme.surface.copy(alpha = 0.94f)
                                } else {
                                    MaterialTheme.colorScheme.surface
                                },
                                windowInsets = WindowInsets.navigationBars,
                                modifier = Modifier.testTag("bottom_nav_bar")
                            ) {
                                AppTab.entries.forEach { tab ->
                                    val selected = uiState.activeTab == tab
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { viewModel.selectTab(tab) },
                                        icon = {
                                            Icon(
                                                imageVector = tabIcon(tab, selected),
                                                contentDescription = tab.label
                                            )
                                        },
                                        label = { Text(tab.label, maxLines = 1) },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = MaterialTheme.colorScheme.primary,
                                            selectedTextColor = MaterialTheme.colorScheme.primary,
                                            indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                        ),
                                        modifier = Modifier.testTag("nav_tab_${tab.route}")
                                    )
                                }
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                ) {
                    if (useRail) {
                        NavigationRail(
                            containerColor = MaterialTheme.colorScheme.surface,
                            modifier = Modifier.testTag("nav_rail")
                        ) {
                            Spacer(modifier = Modifier.height(12.dp))
                            AppTab.entries.forEach { tab ->
                                val selected = uiState.activeTab == tab
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { viewModel.selectTab(tab) },
                                    icon = {
                                        Icon(
                                            imageVector = tabIcon(tab, selected),
                                            contentDescription = tab.label
                                        )
                                    },
                                    label = { Text(tab.label, maxLines = 1) },
                                    colors = NavigationRailItemDefaults.colors(
                                        selectedIconColor = MaterialTheme.colorScheme.primary,
                                        selectedTextColor = MaterialTheme.colorScheme.primary,
                                        indicatorColor = MaterialTheme.colorScheme.primaryContainer,
                                        unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                                        unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                                    ),
                                    modifier = Modifier.testTag("rail_tab_${tab.route}")
                                )
                            }
                        }
                    }

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize()
                    ) {
                        when (uiState.activeTab) {
                            AppTab.DISCOVER -> DiscoverScreen(
                                uiState = uiState,
                                onRefresh = { viewModel.refreshOffers(userInitiated = true) },
                                onSelectStoreFilter = viewModel::selectStoreFilter,
                                onSearchChange = viewModel::updateSearchQuery,
                                onToggleHideClaimed = viewModel::toggleHideClaimed,
                                onMinScoreChange = viewModel::setMinReviewScore,
                                onIncludeUnratedChange = viewModel::setIncludeUnratedOffers,
                                onToggleExcludedTag = viewModel::toggleExcludedTag,
                                onAddCustomTag = viewModel::addExcludedTag,
                                onResetFilters = viewModel::resetSmartFilters,
                                onStartQueue = viewModel::startClaimQueue,
                                onOfferClick = viewModel::openOfferDetail,
                                onClaimClick = viewModel::startClaimOffer,
                                onMarkClaimedClick = { viewModel.markOfferStatus(it, ClaimStatus.CLAIMED) },
                                onShareClick = handleShare,
                                onThemeModeChange = viewModel::setThemeMode,
                                onPlatformChange = viewModel::setSelectedPlatform,
                                onContentModeChange = viewModel::setContentMode,
                                onOpenSettings = { viewModel.selectTab(AppTab.SETTINGS) }
                            )
                            AppTab.UPCOMING -> UpcomingScreen(
                                uiState = uiState,
                                onRefresh = { viewModel.refreshOffers(userInitiated = true) },
                                onOfferClick = viewModel::openOfferDetail,
                                onRemindClick = handleRemind,
                                onShareClick = handleShare
                            )
                            AppTab.HISTORY -> HistoryScreen(
                                uiState = uiState,
                                onSearchChange = viewModel::updateHistorySearch,
                                onDeleteItem = viewModel::removeHistoryItem,
                                onClearAll = viewModel::clearHistory,
                                buildCsvContent = viewModel::buildCsvExportContent,
                                onExportFeedback = viewModel::emitMessage
                            )
                            AppTab.SETTINGS -> SettingsScreen(
                                uiState = uiState,
                                onStoreToggle = viewModel::setStoreEnabled,
                                onFeedToggle = viewModel::setFeedEnabled,
                                onCheckIntervalChange = viewModel::setCheckInterval,
                                onListOnlyToggle = viewModel::setListOnlyMode,
                                onGamesOnlyToggle = viewModel::setGamesOnlyFilter,
                                onNotificationsToggle = viewModel::setNotificationsEnabled,
                                onEndingSoonToggle = viewModel::setEndingSoonAlertsEnabled,
                                onEndingSoonModeChange = viewModel::setEndingSoonMode,
                                onSendTestEndingSoon = viewModel::sendTestEndingSoonAlert,
                                onRegionChange = viewModel::setRegion,
                                onThemeModeChange = viewModel::setThemeMode,
                                onOpenStoreLogin = viewModel::openStoreLogin,
                                onClearCookies = viewModel::clearBrowserCookies,
                                onSaveSteamAndSync = viewModel::saveSteamSyncAndSync,
                                onSaveItchAndSync = viewModel::saveItchIoAndSync,
                                onAutoSyncLibraryToggle = viewModel::setAutoSyncLibrary,
                                onSyncAllLibraries = viewModel::syncAllLibraries,
                                onOpenLibrarySyncPage = viewModel::openLibrarySyncPage,
                                onImportLibraryFile = viewModel::importLibraryFileContent,
                                onFeedback = viewModel::emitMessage
                            )
                        }
                    }
                }
            }
        }

        uiState.selectedOfferForDetail?.let { offer ->
            OfferDetailSheet(
                offer = offer,
                onDismiss = viewModel::dismissOfferDetail,
                onClaimInApp = { viewModel.startClaimOffer(offer) },
                onMarkClaimed = { viewModel.markOfferStatus(offer, ClaimStatus.CLAIMED) },
                onSkip = { viewModel.markOfferStatus(offer, ClaimStatus.SKIPPED) },
                onMarkExpired = { viewModel.markOfferExpired(offer) },
                onShare = { handleShare(offer) },
                onRemind = { handleRemind(offer) },
                onFeedback = viewModel::emitMessage
            )
        }

        uiState.browserSession?.let { session ->
            ClaimBrowserScreen(
                session = session,
                onClose = viewModel::closeBrowser,
                onMarkClaimed = { viewModel.markCurrentBrowserOffer(ClaimStatus.CLAIMED) },
                onSkip = { viewModel.markCurrentBrowserOffer(ClaimStatus.SKIPPED) },
                onMarkExpired = viewModel::markCurrentBrowserOfferExpired,
                onNextInQueue = viewModel::stepBrowserQueueNext,
                onFeedback = viewModel::emitMessage,
                onSyncOwnedTitles = viewModel::importOwnedTitlesFromBrowser,
                onUsernameDetected = viewModel::saveDetectedStoreUsername
            )
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class, ExperimentalLayoutApi::class)
@Composable
private fun OfferDetailSheet(
    offer: FreeGameOffer,
    onDismiss: () -> Unit,
    onClaimInApp: () -> Unit,
    onMarkClaimed: () -> Unit,
    onSkip: () -> Unit,
    onMarkExpired: () -> Unit,
    onShare: () -> Unit,
    onRemind: () -> Unit,
    onFeedback: (String) -> Unit
) {
    val context = LocalContext.current
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    val isUpcoming = offer.availability == OfferAvailability.UPCOMING
    val (timeText, isUrgent) = if (isUpcoming) {
        formatStartsIn(offer.startTimestampMs) to false
    } else {
        formatTimeRemaining(offer.endTimestampMs)
    }

    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        modifier = Modifier.testTag("offer_detail_sheet")
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .windowInsetsPadding(WindowInsets.navigationBars)
        ) {
            if (offer.imageUrl.isNotBlank()) {
                AsyncImage(
                    model = offer.imageUrl,
                    contentDescription = offer.title,
                    contentScale = ContentScale.Crop,
                    modifier = Modifier
                        .fillMaxWidth()
                        .aspectRatio(16f / 9f)
                        .clip(RoundedCornerShape(18.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                )
                Spacer(modifier = Modifier.height(14.dp))
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                StoreBadgeChip(store = offer.store)
                if (offer.hasSteamRating) {
                    ReviewScorePill(percent = offer.steamRatingPercent)
                }
                if (offer.isClaimed) {
                    StatusPill(
                        label = "CLAIMED",
                        tint = MaterialTheme.colorScheme.primary,
                        container = MaterialTheme.colorScheme.primaryContainer,
                        leadingCheck = true
                    )
                }
                Spacer(modifier = Modifier.weight(1f))
                CountdownBadge(label = timeText, urgent = isUrgent)
            }

            Spacer(modifier = Modifier.height(10.dp))
            Text(
                text = offer.title,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onSurface
            )

            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = buildString {
                    append("Source: ${offer.source}")
                    if (offer.steamRatingText.isNotBlank()) {
                        append(" • Steam: ${offer.steamRatingText}")
                        if (offer.steamRatingCount > 0) append(" (${offer.steamRatingCount})")
                    }
                    if (offer.metacriticScore > 0) {
                        append(" • Metacritic ${offer.metacriticScore}")
                    }
                },
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(8.dp))
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                if (offer.originalPriceText.isNotBlank() && offer.originalPriceText != "FREE") {
                    Text(
                        text = offer.originalPriceText,
                        style = MaterialTheme.typography.bodyLarge,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textDecoration = TextDecoration.LineThrough
                    )
                }
                Text(
                    text = when {
                        offer.category == com.example.model.OfferCategory.DEMO -> "FREE DEMO"
                        isUpcoming -> "FREE SOON"
                        else -> "FREE TO KEEP"
                    },
                    style = MaterialTheme.typography.labelLarge,
                    color = if (isUpcoming) MaterialTheme.colorScheme.tertiary else MaterialTheme.colorScheme.primary
                )
            }

            if (offer.tags.isNotEmpty()) {
                Spacer(modifier = Modifier.height(10.dp))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    offer.tags.forEach { tag ->
                        StatusPill(
                            label = PresetSkipTags.labelFor(tag),
                            tint = MaterialTheme.colorScheme.secondary,
                            container = MaterialTheme.colorScheme.secondaryContainer
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = offer.description,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            Spacer(modifier = Modifier.height(14.dp))
            Surface(
                color = MaterialTheme.colorScheme.surfaceVariant,
                shape = RoundedCornerShape(14.dp),
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = "HOW TO CLAIM",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.primary
                    )
                    Text(
                        text = offer.instructions,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Platforms: ${offer.platformsLabel} • Ends: ${formatShortDate(offer.endTimestampMs)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Spacer(modifier = Modifier.height(14.dp))

            // Zero-permission Calendar Reminder & Share row
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                OutlinedButton(
                    onClick = onRemind,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("sheet_remind_button"),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.55f))
                ) {
                    Icon(
                        imageVector = Icons.Rounded.CalendarMonth,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.tertiary,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Remind", color = MaterialTheme.colorScheme.tertiary, maxLines = 1)
                }
                OutlinedButton(
                    onClick = onShare,
                    modifier = Modifier
                        .weight(1f)
                        .height(48.dp)
                        .testTag("sheet_share_button"),
                    shape = RoundedCornerShape(12.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Share,
                        contentDescription = null,
                        tint = MaterialTheme.colorScheme.onSurface,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Share Drop", color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
                }
            }

            Spacer(modifier = Modifier.height(10.dp))

            if (!isUpcoming) {
                Button(
                    onClick = onClaimInApp,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("sheet_claim_button"),
                    shape = RoundedCornerShape(14.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = MaterialTheme.colorScheme.onPrimary
                    )
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Open in Claim Browser")
                }

                Spacer(modifier = Modifier.height(10.dp))

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onMarkClaimed,
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .testTag("sheet_mark_claimed_button"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        contentPadding = PaddingValues(horizontal = 10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Check,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Claimed", color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
                    }

                    OutlinedButton(
                        onClick = onSkip,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("sheet_skip_button"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        contentPadding = PaddingValues(horizontal = 12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.SkipNext,
                            contentDescription = "Skip offer",
                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Skip", color = MaterialTheme.colorScheme.onSurface, maxLines = 1)
                    }

                    OutlinedButton(
                        onClick = onMarkExpired,
                        modifier = Modifier
                            .height(48.dp)
                            .testTag("sheet_expired_button"),
                        shape = RoundedCornerShape(12.dp),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.65f)),
                        contentPadding = PaddingValues(horizontal = 12.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.EventBusy,
                            contentDescription = "Mark expired and remove",
                            tint = MaterialTheme.colorScheme.error,
                            modifier = Modifier.size(18.dp)
                        )
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Expired", color = MaterialTheme.colorScheme.error, maxLines = 1)
                    }
                }
            } else {
                Button(
                    onClick = {
                        if (offer.claimUrl.startsWith("https://")) {
                            runCatching {
                                context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(offer.claimUrl)))
                            }.onFailure {
                                onFeedback("Could not open store page")
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("sheet_preview_store_button"),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text("Preview on ${offer.store.shortName}")
                }
            }

            Spacer(modifier = Modifier.height(20.dp))
        }
    }
}

private fun tabIcon(tab: AppTab, selected: Boolean) = when (tab) {
    AppTab.DISCOVER -> if (selected) Icons.Rounded.SportsEsports else Icons.Outlined.SportsEsports
    AppTab.UPCOMING -> if (selected) Icons.Rounded.CalendarMonth else Icons.Outlined.CalendarMonth
    AppTab.HISTORY -> if (selected) Icons.Rounded.History else Icons.Outlined.History
    AppTab.SETTINGS -> if (selected) Icons.Rounded.Settings else Icons.Outlined.Settings
}
