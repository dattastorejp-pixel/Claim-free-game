package com.example.ui.viewmodel

import android.app.Application
import android.webkit.CookieManager
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.FreeGamesApplication
import com.example.background.GameCheckJobService
import com.example.background.NotificationHelper
import com.example.data.remote.LibrarySyncService
import com.example.data.remote.OwnedGameEntry
import com.example.model.AppSettings
import com.example.model.AppTab
import com.example.model.AppThemeMode
import com.example.model.BrowserSessionState
import com.example.model.CheckInterval
import com.example.model.ClaimHistoryItem
import com.example.model.ClaimStatus
import com.example.model.ContentModeFilter
import com.example.model.EndingSoonMode
import com.example.model.FeedSource
import com.example.model.FreeGameOffer
import com.example.model.OfferAvailability
import com.example.model.OfferCategory
import com.example.model.PlatformFilter
import com.example.model.StoreRegion
import com.example.model.StoreType
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

data class MainUiState(
    val activeTab: AppTab = AppTab.DISCOVER,
    val selectedStoreFilter: StoreType? = null,
    val searchQuery: String = "",
    val hideClaimed: Boolean = false,
    val historySearchQuery: String = "",
    val isRefreshing: Boolean = false,
    val isSyncingLibrary: Boolean = false,
    val statusBanner: String? = null,
    val errorMessage: String? = null,
    val settings: AppSettings = AppSettings(),
    val activeOffers: List<FreeGameOffer> = emptyList(),
    val upcomingOffers: List<FreeGameOffer> = emptyList(),
    val historyItems: List<ClaimHistoryItem> = emptyList(),
    val totalClaimedCount: Int = 0,
    val totalSavedUsd: Double = 0.0,
    val unclaimedActiveCount: Int = 0,
    val platformCounts: Map<PlatformFilter, Int> = emptyMap(),
    val contentModeCounts: Map<ContentModeFilter, Int> = emptyMap(),
    val selectedOfferForDetail: FreeGameOffer? = null,
    val browserSession: BrowserSessionState? = null
)

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val repo = (application as FreeGamesApplication).repository

    private val _activeTab = MutableStateFlow(AppTab.DISCOVER)
    private val _selectedStoreFilter = MutableStateFlow<StoreType?>(null)
    private val _searchQuery = MutableStateFlow("")
    private val _hideClaimed = MutableStateFlow(false)
    private val _historySearchQuery = MutableStateFlow("")
    private val _isRefreshing = MutableStateFlow(false)
    private val _isSyncingLibrary = MutableStateFlow(false)
    private val _statusBanner = MutableStateFlow<String?>(null)
    private val _errorMessage = MutableStateFlow<String?>(null)
    private val _selectedOfferForDetail = MutableStateFlow<FreeGameOffer?>(null)
    private val _browserSession = MutableStateFlow<BrowserSessionState?>(null)
    private val _pendingDeepLinkOfferId = MutableStateFlow<String?>(null)

    private val _snackbarEvents = MutableSharedFlow<String>(extraBufferCapacity = 4)
    val snackbarEvents: SharedFlow<String> = _snackbarEvents.asSharedFlow()

    val uiState: StateFlow<MainUiState> = combine(
        repo.offersFlow,
        repo.historyFlow,
        repo.settingsFlow,
        combine(
            _activeTab,
            _selectedStoreFilter,
            _searchQuery,
            _hideClaimed,
            _historySearchQuery
        ) { tab, storeFilter, query, hideClaimed, historyQuery ->
            FilterParams(tab, storeFilter, query, hideClaimed, historyQuery)
        },
        combine(
            combine(_isRefreshing, _isSyncingLibrary) { r, s -> r to s },
            combine(_statusBanner, _errorMessage) { b, e -> b to e },
            _selectedOfferForDetail,
            _browserSession
        ) { rs, be, detail, browser ->
            TransientParams(rs.first, rs.second, be.first, be.second, detail, browser)
        }
    ) { allOffers, history, settings, filter, transient ->
        val pendingId = _pendingDeepLinkOfferId.value
        val resolvedDetail = if (!pendingId.isNullOrBlank()) {
            val match = allOffers.firstOrNull { it.id == pendingId }
            if (match != null) {
                _pendingDeepLinkOfferId.value = null
                _selectedOfferForDetail.value = match
                match
            } else {
                transient.detail
            }
        } else {
            transient.detail
        }

        val giveawayEligible = allOffers.filter { offer ->
            offer.availability == OfferAvailability.ACTIVE &&
                offer.category != OfferCategory.DEMO &&
                repo.matchesSmartFilters(offer, settings, allowDemos = false)
        }
        val demoEligible = allOffers.filter { offer ->
            offer.availability == OfferAvailability.ACTIVE &&
                offer.category == OfferCategory.DEMO &&
                repo.matchesSmartFilters(offer, settings, allowDemos = true)
        }

        val currentPool = when (settings.contentMode) {
            ContentModeFilter.GIVEAWAY -> giveawayEligible
            ContentModeFilter.INTERESTING_DEMO -> demoEligible
        }

        val platformCounts = PlatformFilter.entries.associateWith { platform ->
            currentPool.count { it.matchesPlatform(platform) }
        }
        val contentModeCounts = mapOf(
            ContentModeFilter.GIVEAWAY to giveawayEligible.count { it.matchesPlatform(settings.selectedPlatform) },
            ContentModeFilter.INTERESTING_DEMO to demoEligible.count { it.matchesPlatform(settings.selectedPlatform) }
        )

        val platformActive = currentPool.filter { it.matchesPlatform(settings.selectedPlatform) }

        val active = platformActive
            .filter { settings.contentMode == ContentModeFilter.INTERESTING_DEMO || filter.storeFilter == null || it.store == filter.storeFilter }
            .filter {
                filter.query.isBlank() ||
                    it.title.contains(filter.query, ignoreCase = true) ||
                    it.store.displayName.contains(filter.query, ignoreCase = true) ||
                    it.source.contains(filter.query, ignoreCase = true) ||
                    it.platformsLabel.contains(filter.query, ignoreCase = true)
            }
            .filter { !filter.hideClaimed || !it.isClaimed }
            .sortedWith(
                if (settings.contentMode == ContentModeFilter.INTERESTING_DEMO) {
                    compareBy<FreeGameOffer> { it.isClaimed }
                        .thenBy { it.isSkipped }
                        .thenByDescending { it.steamRatingPercent }
                        .thenByDescending { it.steamRatingCount }
                } else {
                    compareBy<FreeGameOffer> { it.isClaimed }
                        .thenBy { it.isSkipped }
                        .thenBy { if (it.store == StoreType.EPIC) 0 else 1 }
                        .thenByDescending { it.originalPriceUsd }
                        .thenByDescending { it.steamRatingPercent }
                        .thenBy { it.endTimestampMs ?: Long.MAX_VALUE }
                }
            )

        val upcoming = allOffers
            .filter { it.availability == OfferAvailability.UPCOMING && it.store in settings.enabledStores }
            .filter { filter.storeFilter == null || it.store == filter.storeFilter }
            .sortedBy { it.startTimestampMs ?: Long.MAX_VALUE }

        val filteredHistory = history.filter { item ->
            filter.historyQuery.isBlank() ||
                item.title.contains(filter.historyQuery, ignoreCase = true) ||
                item.store.displayName.contains(filter.historyQuery, ignoreCase = true)
        }

        val claimedHistory = history.filter { it.status == ClaimStatus.CLAIMED }
        val unclaimedActiveCount = platformActive.count { offer ->
            !offer.isClaimed && !offer.isSkipped
        }

        MainUiState(
            activeTab = filter.tab,
            selectedStoreFilter = filter.storeFilter,
            searchQuery = filter.query,
            hideClaimed = filter.hideClaimed,
            historySearchQuery = filter.historyQuery,
            isRefreshing = transient.refreshing,
            isSyncingLibrary = transient.syncingLibrary,
            statusBanner = transient.banner,
            errorMessage = transient.error,
            settings = settings,
            activeOffers = active,
            upcomingOffers = upcoming,
            historyItems = filteredHistory,
            totalClaimedCount = claimedHistory.size,
            totalSavedUsd = claimedHistory.sumOf { it.originalPriceUsd },
            unclaimedActiveCount = unclaimedActiveCount,
            platformCounts = platformCounts,
            contentModeCounts = contentModeCounts,
            selectedOfferForDetail = resolvedDetail,
            browserSession = transient.browser
        )
    }.stateIn(
        scope = viewModelScope,
        started = SharingStarted.WhileSubscribed(5000),
        initialValue = MainUiState()
    )

    init {
        refreshOffers(userInitiated = false)
        viewModelScope.launch {
            val settings = repo.settingsStore.getSettings()
            GameCheckJobService.schedule(getApplication(), settings.checkInterval)
        }
    }

    fun handleDeepLinkOffer(offerId: String?) {
        if (offerId.isNullOrBlank()) return
        _activeTab.value = AppTab.DISCOVER
        val existing = uiState.value.activeOffers.firstOrNull { it.id == offerId }
            ?: uiState.value.upcomingOffers.firstOrNull { it.id == offerId }
        if (existing != null) {
            _selectedOfferForDetail.value = existing
        } else {
            _pendingDeepLinkOfferId.value = offerId
        }
    }

    fun selectTab(tab: AppTab) {
        _activeTab.value = tab
    }

    fun selectStoreFilter(store: StoreType?) {
        _selectedStoreFilter.value = if (_selectedStoreFilter.value == store) null else store
    }

    fun updateSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun toggleHideClaimed() {
        _hideClaimed.value = !_hideClaimed.value
    }

    fun updateHistorySearch(query: String) {
        _historySearchQuery.value = query
    }

    fun openOfferDetail(offer: FreeGameOffer) {
        _selectedOfferForDetail.value = offer
    }

    fun dismissOfferDetail() {
        _selectedOfferForDetail.value = null
    }

    fun refreshOffers(userInitiated: Boolean = true) {
        if (_isRefreshing.value) return
        viewModelScope.launch {
            _isRefreshing.value = true
            _errorMessage.value = null
            if (userInitiated) _statusBanner.value = null

            val outcome = repo.refreshOffers()
            _isRefreshing.value = false

            if (outcome.successfulFeeds == 0) {
                _errorMessage.value = outcome.statusNotice
            } else {
                _statusBanner.value = outcome.statusNotice
                if (userInitiated) {
                    _snackbarEvents.tryEmit("Synced ${outcome.totalOffers} offers from ${outcome.successfulFeeds} sources")
                }
                val settings = repo.settingsStore.getSettings()
                if (settings.notificationsEnabled && outcome.newlyDiscovered.isNotEmpty() && !userInitiated) {
                    val alreadyNotified = repo.settingsStore.getNotifiedIds()
                    val fresh = outcome.newlyDiscovered.filter { it.id !in alreadyNotified }
                    if (fresh.isNotEmpty()) {
                        NotificationHelper.notifyNewGames(getApplication(), fresh)
                        repo.settingsStore.addNotifiedIds(fresh.map { it.id }.toSet())
                    }
                }
                checkAndDispatchEndingSoonAlerts()
                if (settings.autoSyncLibrary && settings.hasLibrarySyncConfigured) {
                    launch { repo.syncAllConfiguredLibraries() }
                }
            }
        }
    }

    private suspend fun checkAndDispatchEndingSoonAlerts() {
        val settings = repo.settingsStore.getSettings()
        if (!settings.endingSoonAlertsEnabled || settings.endingSoonMode == EndingSoonMode.OFF) return
        val allOffers = repo.offersFlow.first()
        val seenKeys = repo.settingsStore.getNotifiedEndingSoonKeys()
        val expiring = repo.findEndingSoonCandidates(allOffers, settings, seenKeys)
        if (expiring.isNotEmpty()) {
            NotificationHelper.notifyEndingSoon(getApplication(), expiring)
            repo.settingsStore.addNotifiedEndingSoonKeys(expiring.map { it.dedupKey }.toSet())
        }
    }

    fun sendTestEndingSoonAlert() {
        val sampleOffer = uiState.value.activeOffers.firstOrNull { !it.isClaimed && it.endTimestampMs != null }
            ?: uiState.value.activeOffers.firstOrNull()
        val sent = NotificationHelper.sendTestEndingSoonNotification(getApplication(), sampleOffer)
        if (sent) {
            _snackbarEvents.tryEmit("Test ending-soon notification sent")
        } else {
            _snackbarEvents.tryEmit("Allow notification permission to preview alerts")
        }
    }

    fun startClaimOffer(offer: FreeGameOffer) {
        _selectedOfferForDetail.value = null
        _browserSession.value = BrowserSessionState(
            activeOffer = offer,
            queue = emptyList(),
            queueIndex = 0
        )
    }

    fun startClaimQueue() {
        val state = uiState.value
        val unclaimed = state.activeOffers.filter { !it.isClaimed && !it.isSkipped }
        if (unclaimed.isEmpty()) {
            _snackbarEvents.tryEmit("All visible free games are already claimed or skipped.")
            return
        }
        _browserSession.value = BrowserSessionState(
            activeOffer = unclaimed.first(),
            queue = unclaimed,
            queueIndex = 0
        )
    }

    fun openStoreLogin(store: StoreType) {
        _browserSession.value = BrowserSessionState(
            activeOffer = null,
            customTitle = "${store.displayName} Sign In",
            customUrl = store.loginUrl
        )
    }

    fun closeBrowser() {
        _browserSession.value = null
    }

    fun markCurrentBrowserOffer(status: ClaimStatus) {
        val session = _browserSession.value ?: return
        val offer = session.activeOffer ?: return
        viewModelScope.launch {
            repo.markClaimStatus(offer, status)
            val verb = if (status == ClaimStatus.CLAIMED) "Claimed" else "Skipped"
            _snackbarEvents.tryEmit("$verb: ${offer.title}")
            advanceBrowserQueue(session)
        }
    }

    fun markCurrentBrowserOfferExpired() {
        val session = _browserSession.value ?: return
        val offer = session.activeOffer ?: return
        viewModelScope.launch {
            repo.markOfferExpired(offer)
            _snackbarEvents.tryEmit("Removed expired offer: ${offer.title}")
            advanceBrowserQueue(session)
        }
    }

    fun stepBrowserQueueNext() {
        val session = _browserSession.value ?: return
        advanceBrowserQueue(session)
    }

    private fun advanceBrowserQueue(session: BrowserSessionState) {
        if (!session.isQueueMode) {
            _browserSession.value = null
            return
        }
        val nextIndex = session.queueIndex + 1
        if (nextIndex < session.queue.size) {
            _browserSession.value = session.copy(
                activeOffer = session.queue[nextIndex],
                queueIndex = nextIndex
            )
        } else {
            _browserSession.value = null
            _snackbarEvents.tryEmit("Claim queue complete! Vault updated.")
        }
    }

    fun markOfferStatus(offer: FreeGameOffer, status: ClaimStatus) {
        viewModelScope.launch {
            repo.markClaimStatus(offer, status)
            _selectedOfferForDetail.value = null
            val verb = if (status == ClaimStatus.CLAIMED) "Marked claimed" else "Skipped"
            _snackbarEvents.tryEmit("$verb: ${offer.title}")
        }
    }

    fun markOfferExpired(offer: FreeGameOffer) {
        viewModelScope.launch {
            repo.markOfferExpired(offer)
            _selectedOfferForDetail.value = null
            _snackbarEvents.tryEmit("Removed expired offer: ${offer.title}")
        }
    }

    fun removeHistoryItem(id: String) {
        viewModelScope.launch {
            repo.removeHistoryItem(id)
            _snackbarEvents.tryEmit("Removed from history")
        }
    }

    fun clearHistory() {
        viewModelScope.launch {
            repo.clearHistory()
            _snackbarEvents.tryEmit("Claim history cleared")
        }
    }

    fun buildCsvExportContent(): String = repo.buildCsvExport(uiState.value.historyItems)

    fun setStoreEnabled(store: StoreType, enabled: Boolean) {
        viewModelScope.launch { repo.setStoreEnabled(store, enabled) }
    }

    fun setFeedEnabled(feed: FeedSource, enabled: Boolean) {
        viewModelScope.launch {
            repo.setFeedEnabled(feed, enabled)
            refreshOffers(userInitiated = false)
        }
    }

    fun setCheckInterval(interval: CheckInterval) {
        viewModelScope.launch {
            repo.setCheckInterval(interval)
            GameCheckJobService.schedule(getApplication(), interval)
            _snackbarEvents.tryEmit("Check schedule: ${interval.label}")
        }
    }

    fun setListOnlyMode(enabled: Boolean) {
        viewModelScope.launch { repo.setListOnlyMode(enabled) }
    }

    fun setGamesOnlyFilter(enabled: Boolean) {
        viewModelScope.launch { repo.setGamesOnlyFilter(enabled) }
    }

    fun setMinReviewScore(score: Int) {
        viewModelScope.launch { repo.setMinReviewScore(score) }
    }

    fun setIncludeUnratedOffers(include: Boolean) {
        viewModelScope.launch { repo.setIncludeUnratedOffers(include) }
    }

    fun toggleExcludedTag(tag: String) {
        viewModelScope.launch { repo.toggleExcludedTag(tag) }
    }

    fun addExcludedTag(tag: String) {
        viewModelScope.launch {
            repo.addExcludedTag(tag)
            _snackbarEvents.tryEmit("Skipping tag: $tag")
        }
    }

    fun resetSmartFilters() {
        viewModelScope.launch {
            repo.resetSmartFilters()
            _searchQuery.value = ""
            _selectedStoreFilter.value = null
            _hideClaimed.value = false
            _snackbarEvents.tryEmit("Filters reset")
        }
    }

    fun setNotificationsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repo.setNotificationsEnabled(enabled)
            if (enabled) ensurePeriodicCheckScheduled()
        }
    }

    fun setEndingSoonAlertsEnabled(enabled: Boolean) {
        viewModelScope.launch {
            repo.setEndingSoonAlertsEnabled(enabled)
            if (enabled) {
                ensurePeriodicCheckScheduled()
                checkAndDispatchEndingSoonAlerts()
            }
        }
    }

    fun setEndingSoonMode(mode: EndingSoonMode) {
        viewModelScope.launch {
            repo.setEndingSoonMode(mode)
            if (mode != EndingSoonMode.OFF) {
                ensurePeriodicCheckScheduled()
                checkAndDispatchEndingSoonAlerts()
            }
            _snackbarEvents.tryEmit("Expiry reminder: ${mode.label}")
        }
    }

    private suspend fun ensurePeriodicCheckScheduled() {
        val interval = uiState.value.settings.checkInterval
        if (interval == CheckInterval.STARTUP) {
            repo.setCheckInterval(CheckInterval.EVERY_12H)
            GameCheckJobService.schedule(getApplication(), CheckInterval.EVERY_12H)
        } else {
            GameCheckJobService.schedule(getApplication(), interval)
        }
    }

    fun setRegion(region: StoreRegion) {
        viewModelScope.launch {
            repo.setRegion(region)
            refreshOffers(userInitiated = true)
        }
    }

    fun setThemeMode(mode: AppThemeMode) {
        viewModelScope.launch {
            repo.setThemeMode(mode)
        }
    }

    fun setSelectedPlatform(platform: PlatformFilter) {
        _selectedStoreFilter.value = null
        viewModelScope.launch {
            repo.setSelectedPlatform(platform)
        }
    }

    fun setContentMode(mode: ContentModeFilter) {
        _selectedStoreFilter.value = null
        viewModelScope.launch {
            repo.setContentMode(mode)
        }
    }

    fun saveSteamSyncAndSync(profileInput: String, apiKey: String) {
        viewModelScope.launch {
            repo.setSteamSyncCredentials(profileInput, apiKey)
            if (profileInput.isBlank()) {
                _snackbarEvents.tryEmit("Steam library sync cleared")
                return@launch
            }
            _isSyncingLibrary.value = true
            val res = repo.syncSteamLibrary(profileInput, apiKey)
            _isSyncingLibrary.value = false
            if (res.errors.isNotEmpty()) {
                _snackbarEvents.tryEmit(res.errors.first())
            } else {
                _snackbarEvents.tryEmit("Steam synced: ${res.totalScanned} games (${res.matchedActiveCount} active drops matched)")
            }
        }
    }

    fun saveItchIoAndSync(apiKey: String) {
        viewModelScope.launch {
            repo.setItchIoApiKey(apiKey)
            if (apiKey.isBlank()) {
                _snackbarEvents.tryEmit("itch.io library sync cleared")
                return@launch
            }
            _isSyncingLibrary.value = true
            val res = repo.syncItchIoLibrary(apiKey)
            _isSyncingLibrary.value = false
            if (res.errors.isNotEmpty()) {
                _snackbarEvents.tryEmit(res.errors.first())
            } else {
                _snackbarEvents.tryEmit("itch.io synced: ${res.totalScanned} games (${res.matchedActiveCount} active drops matched)")
            }
        }
    }

    fun setAutoSyncLibrary(enabled: Boolean) {
        viewModelScope.launch { repo.setAutoSyncLibrary(enabled) }
    }

    fun syncAllLibraries() {
        if (_isSyncingLibrary.value) return
        viewModelScope.launch {
            _isSyncingLibrary.value = true
            val res = repo.syncAllConfiguredLibraries()
            _isSyncingLibrary.value = false
            when {
                res.sourcesSynced.isEmpty() && res.errors.isEmpty() ->
                    _snackbarEvents.tryEmit("Configure Steam or itch.io first to auto-sync")
                res.errors.isNotEmpty() && res.sourcesSynced.isEmpty() ->
                    _snackbarEvents.tryEmit(res.errors.first())
                else -> {
                    val src = res.sourcesSynced.joinToString(" & ")
                    val errSuffix = if (res.errors.isNotEmpty()) " (${res.errors.size} failed)" else ""
                    _snackbarEvents.tryEmit("Synced $src: ${res.totalScanned} games (${res.matchedActiveCount} matched)$errSuffix")
                }
            }
        }
    }

    fun openLibrarySyncPage(store: StoreType) {
        _browserSession.value = BrowserSessionState(
            activeOffer = null,
            customTitle = "Sync ${store.shortName} Library",
            customUrl = store.libraryUrl
        )
    }

    fun importOwnedTitlesFromBrowser(titles: List<String>, store: StoreType) {
        val entries = titles.mapNotNull { raw ->
            val clean = raw.trim()
            if (clean.length in 2..140) OwnedGameEntry(title = clean, store = store) else null
        }.distinctBy { it.title.lowercase() }
        if (entries.isEmpty()) {
            _snackbarEvents.tryEmit("No game titles detected yet—scroll or wait for ${store.shortName} page to finish loading.")
            return
        }
        viewModelScope.launch {
            val matched = repo.importOwnedEntries(entries)
            _snackbarEvents.tryEmit("Detected ${entries.size} ${store.shortName} titles ($matched active drops matched)")
        }
    }

    fun importLibraryFileContent(rawContent: String) {
        viewModelScope.launch {
            val entries = runCatching { LibrarySyncService.parseImportedLibraryFile(rawContent) }
                .getOrElse {
                    _snackbarEvents.tryEmit("Could not read library file format")
                    return@launch
                }
            if (entries.isEmpty()) {
                _snackbarEvents.tryEmit("No game titles found in that file")
                return@launch
            }
            val matched = repo.importOwnedEntries(entries)
            _snackbarEvents.tryEmit("Imported ${entries.size} owned games ($matched active drops matched)")
        }
    }

    fun saveDetectedStoreUsername(store: StoreType, username: String) {
        val clean = username.trim()
        if (clean.isBlank()) return
        val existing = uiState.value.settings.storeUsernames[store]
        if (existing == clean) return
        viewModelScope.launch {
            repo.setStoreUsername(store, clean)
        }
    }

    fun clearBrowserCookies() {
        runCatching {
            val cookieManager = CookieManager.getInstance()
            cookieManager.removeAllCookies { cookieManager.flush() }
            viewModelScope.launch {
                repo.clearAllStoreUsernames()
            }
            _snackbarEvents.tryEmit("Store login cookies & saved usernames cleared")
        }.onFailure {
            _snackbarEvents.tryEmit("Unable to clear cookies")
        }
    }

    fun emitMessage(message: String) {
        _snackbarEvents.tryEmit(message)
    }

    private data class FilterParams(
        val tab: AppTab,
        val storeFilter: StoreType?,
        val query: String,
        val hideClaimed: Boolean,
        val historyQuery: String
    )

    private data class TransientParams(
        val refreshing: Boolean,
        val syncingLibrary: Boolean,
        val banner: String?,
        val error: String?,
        val detail: FreeGameOffer?,
        val browser: BrowserSessionState?
    )
}
