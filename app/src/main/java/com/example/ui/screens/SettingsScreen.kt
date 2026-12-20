package com.example.ui.screens

import android.Manifest
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.OpenInNew
import androidx.compose.material.icons.rounded.Alarm
import androidx.compose.material.icons.rounded.Cookie
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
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
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.background.NotificationHelper
import com.example.model.AppThemeMode
import com.example.model.CheckInterval
import com.example.model.EndingSoonMode
import com.example.model.FeedSource
import com.example.model.StoreRegion
import com.example.model.StoreType
import com.example.ui.components.LibrarySyncSection
import com.example.ui.components.StoreBadgeChip
import com.example.ui.components.ThemeModeSliderPill
import com.example.ui.viewmodel.MainUiState

@Composable
fun SettingsScreen(
    uiState: MainUiState,
    onStoreToggle: (StoreType, Boolean) -> Unit,
    onFeedToggle: (FeedSource, Boolean) -> Unit,
    onCheckIntervalChange: (CheckInterval) -> Unit,
    onListOnlyToggle: (Boolean) -> Unit,
    onGamesOnlyToggle: (Boolean) -> Unit,
    onNotificationsToggle: (Boolean) -> Unit,
    onEndingSoonToggle: (Boolean) -> Unit,
    onEndingSoonModeChange: (EndingSoonMode) -> Unit,
    onSendTestEndingSoon: () -> Unit,
    onRegionChange: (StoreRegion) -> Unit,
    onThemeModeChange: (AppThemeMode) -> Unit,
    onOpenStoreLogin: (StoreType) -> Unit,
    onClearCookies: () -> Unit,
    onSaveSteamAndSync: (String, String) -> Unit,
    onSaveItchAndSync: (String) -> Unit,
    onAutoSyncLibraryToggle: (Boolean) -> Unit,
    onSyncAllLibraries: () -> Unit,
    onOpenLibrarySyncPage: (StoreType) -> Unit,
    onImportLibraryFile: (String) -> Unit,
    onFeedback: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    var showIntervalMenu by remember { mutableStateOf(false) }
    var showRegionMenu by remember { mutableStateOf(false) }
    var showEndingSoonMenu by remember { mutableStateOf(false) }
    var showClearCookiesDialog by remember { mutableStateOf(false) }
    var pendingPermissionAction by remember { mutableStateOf<String?>(null) }

    val notificationPermissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        val action = pendingPermissionAction
        pendingPermissionAction = null
        if (granted) {
            when (action) {
                "drops" -> {
                    onNotificationsToggle(true)
                    onFeedback("Free game drop alerts enabled")
                }
                "ending_soon" -> {
                    onEndingSoonToggle(true)
                    onFeedback("Ending-soon reminders enabled")
                }
                "test" -> onSendTestEndingSoon()
            }
        } else {
            onFeedback("Notification permission denied")
        }
    }

    fun runWithNotificationPermission(actionKey: String, block: () -> Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            !NotificationHelper.hasNotificationPermission(context)
        ) {
            pendingPermissionAction = actionKey
            notificationPermissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        } else {
            block()
        }
    }

    Box(
        modifier = modifier.fillMaxSize(),
        contentAlignment = Alignment.TopCenter
    ) {
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 760.dp)
                .testTag("settings_list"),
            contentPadding = PaddingValues(start = 16.dp, end = 16.dp, top = 12.dp, bottom = 28.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item(key = "appearance_mode") {
                SettingsSectionCard(title = "APPEARANCE") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Color mode",
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.onSurface
                        )
                        ThemeModeSliderPill(
                            selectedMode = uiState.settings.themeMode,
                            onModeSelected = onThemeModeChange,
                            compactLabels = false
                        )
                        Text(
                            text = "Tap a mode or slide left/right to switch between Light, Neon Pastel, and Dark.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }

            item(key = "privacy_header") {
                Surface(
                    color = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(20.dp),
                    border = BorderStroke(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.35f)),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(16.dp),
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Shield,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(26.dp)
                        )
                        Column {
                            Text(
                                text = "Private On-Device Sessions",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            Text(
                                text = "Sign in directly on official store pages inside the claim browser. Passwords are never requested or stored by this app.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                }
            }

            item(key = "ending_soon_card") {
                SettingsSectionCard(title = "ENDING-SOON REMINDERS") {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Alarm,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error
                            )
                            Column {
                                Text(
                                    text = "Ending-soon alerts",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "High-priority alerts for unclaimed games before expiry",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Switch(
                            checked = uiState.settings.endingSoonAlertsEnabled,
                            onCheckedChange = { enable ->
                                if (enable) {
                                    runWithNotificationPermission("ending_soon") {
                                        onEndingSoonToggle(true)
                                    }
                                } else {
                                    onEndingSoonToggle(false)
                                }
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                                checkedTrackColor = MaterialTheme.colorScheme.primary
                            ),
                            modifier = Modifier.testTag("toggle_ending_soon_alerts")
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    Box {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showEndingSoonMenu = true }
                                .testTag("ending_soon_mode_selector")
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "Reminder timing",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = uiState.settings.endingSoonMode.label,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.tertiary
                                )
                            }
                        }
                        DropdownMenu(
                            expanded = showEndingSoonMenu,
                            onDismissRequest = { showEndingSoonMenu = false }
                        ) {
                            EndingSoonMode.entries.forEach { mode ->
                                DropdownMenuItem(
                                    text = { Text(mode.label) },
                                    onClick = {
                                        showEndingSoonMenu = false
                                        onEndingSoonModeChange(mode)
                                    }
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Text(
                            text = "Uses its own notification channel so you can customize sound & vibration separately. Automatically skips claimed/skipped titles.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedButton(
                            onClick = {
                                runWithNotificationPermission("test") {
                                    onSendTestEndingSoon()
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("send_test_ending_soon_button"),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.tertiary.copy(alpha = 0.6f))
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.NotificationsActive,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.tertiary,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Send Test Ending-Soon Alert",
                                color = MaterialTheme.colorScheme.tertiary
                            )
                        }
                    }
                }
            }

            item(key = "feed_sources") {
                SettingsSectionCard(title = "FREE GAME FEED SOURCES") {
                    FeedSource.entries.forEachIndexed { idx, feed ->
                        SettingsToggleRow(
                            title = feed.label,
                            subtitle = feed.description,
                            checked = feed in uiState.settings.enabledFeeds,
                            tag = "toggle_feed_${feed.id}",
                            onCheckedChange = { onFeedToggle(feed, it) }
                        )
                        if (idx < FeedSource.entries.lastIndex) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        }
                    }
                }
            }

            item(key = "quick_signin") {
                SettingsSectionCard(title = "STORE ACCOUNTS & SESSIONS") {
                    val signInStores = listOf(
                        StoreType.EPIC,
                        StoreType.STEAM,
                        StoreType.GOG,
                        StoreType.ITCHIO,
                        StoreType.HUMBLE,
                        StoreType.INDIEGALA,
                        StoreType.PRIME
                    )
                    signInStores.forEachIndexed { idx, store ->
                        val detectedUsername = uiState.settings.storeUsernames[store]?.takeIf { it.isNotBlank() }
                        val displayLabel = detectedUsername ?: store.displayName
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { onOpenStoreLogin(store) }
                                .testTag("login_store_${store.id}")
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(12.dp),
                                modifier = Modifier.weight(1f).padding(end = 8.dp)
                            ) {
                                StoreBadgeChip(store = store)
                                Text(
                                    text = displayLabel,
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = if (detectedUsername != null) {
                                        MaterialTheme.colorScheme.primary
                                    } else {
                                        MaterialTheme.colorScheme.onSurface
                                    },
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis,
                                    modifier = Modifier.weight(1f, fill = false)
                                )
                            }
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                Text(
                                    text = if (detectedUsername != null) "Signed in" else "Open",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.OpenInNew,
                                    contentDescription = if (detectedUsername != null) {
                                        "Manage ${store.displayName} account $detectedUsername"
                                    } else {
                                        "Sign into ${store.displayName}"
                                    },
                                    tint = MaterialTheme.colorScheme.primary,
                                    modifier = Modifier.size(16.dp)
                                )
                            }
                        }
                        if (idx < signInStores.lastIndex) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        }
                    }
                }
            }

            item(key = "monitoring_toggles") {
                SettingsSectionCard(title = "MONITORED STOREFRONTS") {
                    StoreType.entries.forEachIndexed { idx, store ->
                        val enabled = store in uiState.settings.enabledStores
                        SettingsToggleRow(
                            title = store.displayName,
                            subtitle = when (store) {
                                StoreType.EPIC -> "Weekly & upcoming Epic Store drops"
                                StoreType.ITCHIO -> "Indie games & 100%-off sales"
                                StoreType.HUMBLE -> "Humble Store freebies & key drops"
                                else -> "Show offers from ${store.displayName}"
                            },
                            checked = enabled,
                            tag = "toggle_store_${store.id}",
                            onCheckedChange = { onStoreToggle(store, it) }
                        )
                        if (idx < StoreType.entries.lastIndex) {
                            HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)
                        }
                    }
                }
            }

            item(key = "automation_filters") {
                SettingsSectionCard(title = "CHECKING & FILTERS") {
                    Box {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showIntervalMenu = true }
                                .testTag("check_interval_selector")
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Schedule,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "Background check schedule",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = uiState.settings.checkInterval.label,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        DropdownMenu(
                            expanded = showIntervalMenu,
                            onDismissRequest = { showIntervalMenu = false }
                        ) {
                            CheckInterval.entries.forEach { interval ->
                                DropdownMenuItem(
                                    text = { Text(interval.label) },
                                    onClick = {
                                        showIntervalMenu = false
                                        onCheckIntervalChange(interval)
                                    }
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    Box {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable { showRegionMenu = true }
                                .testTag("region_selector")
                                .padding(horizontal = 16.dp, vertical = 14.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Public,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.secondary
                            )
                            Spacer(modifier = Modifier.width(12.dp))
                            Column {
                                Text(
                                    text = "Epic Store region",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = uiState.settings.region.label,
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.secondary
                                )
                            }
                        }
                        DropdownMenu(
                            expanded = showRegionMenu,
                            onDismissRequest = { showRegionMenu = false }
                        ) {
                            StoreRegion.entries.forEach { region ->
                                DropdownMenuItem(
                                    text = { Text(region.label) },
                                    onClick = {
                                        showRegionMenu = false
                                        onRegionChange(region)
                                    }
                                )
                            }
                        }
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(12.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.NotificationsActive,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Column {
                                Text(
                                    text = "New drop alerts",
                                    style = MaterialTheme.typography.bodyLarge,
                                    color = MaterialTheme.colorScheme.onSurface
                                )
                                Text(
                                    text = "Notify when brand-new free games appear",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        Switch(
                            checked = uiState.settings.notificationsEnabled,
                            onCheckedChange = { enable ->
                                if (enable) {
                                    runWithNotificationPermission("drops") {
                                        onNotificationsToggle(true)
                                    }
                                } else {
                                    onNotificationsToggle(false)
                                }
                            },
                            colors = SwitchDefaults.colors(
                                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                                checkedTrackColor = MaterialTheme.colorScheme.primary
                            ),
                            modifier = Modifier.testTag("toggle_notifications")
                        )
                    }

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    SettingsToggleRow(
                        title = "List-only mode",
                        subtitle = "Review offers carefully before opening the claim browser",
                        checked = uiState.settings.listOnlyMode,
                        tag = "toggle_list_only",
                        onCheckedChange = onListOnlyToggle
                    )

                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant)

                    SettingsToggleRow(
                        title = "Free-to-keep games only",
                        subtitle = "Exclude DLC packs, loot, and beta keys by default",
                        checked = uiState.settings.gamesOnlyFilter,
                        tag = "toggle_games_only",
                        onCheckedChange = onGamesOnlyToggle
                    )
                }
            }

            item(key = "library_auto_sync") {
                LibrarySyncSection(
                    settings = uiState.settings,
                    isSyncing = uiState.isSyncingLibrary,
                    onSaveSteamAndSync = onSaveSteamAndSync,
                    onSaveItchAndSync = onSaveItchAndSync,
                    onAutoSyncToggle = onAutoSyncLibraryToggle,
                    onSyncAll = onSyncAllLibraries,
                    onOpenStoreLibrary = onOpenLibrarySyncPage,
                    onImportFileContent = onImportLibraryFile,
                    onFeedback = onFeedback
                )
            }

            item(key = "session_privacy") {
                SettingsSectionCard(title = "SESSION DATA") {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(16.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Text(
                            text = "Embedded browser cookies keep you signed in to Epic Games, Steam, GOG, itch.io, Humble, IndieGala, and Prime Gaming on this device only.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedButton(
                            onClick = { showClearCookiesDialog = true },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .testTag("clear_cookies_button"),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.error.copy(alpha = 0.5f))
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.Cookie,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.error,
                                modifier = Modifier.size(18.dp)
                            )
                            Spacer(modifier = Modifier.width(6.dp))
                            Text(
                                text = "Clear Browser Login Cookies",
                                color = MaterialTheme.colorScheme.error
                            )
                        }
                    }
                }
            }

            item(key = "about_footer") {
                Text(
                    text = "Free Games Vault • Standalone Android App\nSources: Epic Games, GamerPower, CheapShark & r/FreeGameFindings (Bluesky mirror fallback) • Zero telemetry",
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                )
            }
        }
    }

    if (showClearCookiesDialog) {
        AlertDialog(
            onDismissRequest = { showClearCookiesDialog = false },
            title = { Text("Clear browser cookies?") },
            text = { Text("You will be signed out of all storefronts inside the in-app claim browser. Your claim history will stay intact.") },
            confirmButton = {
                TextButton(
                    onClick = {
                        showClearCookiesDialog = false
                        onClearCookies()
                    },
                    modifier = Modifier.testTag("confirm_clear_cookies")
                ) {
                    Text("Clear Cookies", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showClearCookiesDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun SettingsSectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            text = title,
            style = MaterialTheme.typography.labelMedium,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(start = 6.dp)
        )
        Surface(
            color = MaterialTheme.colorScheme.surface,
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                content()
            }
        }
    }
}

@Composable
private fun SettingsToggleRow(
    title: String,
    subtitle: String,
    checked: Boolean,
    tag: String,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onCheckedChange(!checked) }
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                style = MaterialTheme.typography.bodyLarge,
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
                checkedThumbColor = MaterialTheme.colorScheme.onPrimary,
                checkedTrackColor = MaterialTheme.colorScheme.primary
            ),
            modifier = Modifier.testTag(tag)
        )
    }
}
