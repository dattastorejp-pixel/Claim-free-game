package com.example.data.repository

import com.example.data.local.CachedGameEntity
import com.example.data.local.ClaimHistoryEntity
import com.example.data.local.GameDao
import com.example.data.local.SettingsStore
import com.example.data.remote.CheapSharkParser
import com.example.data.remote.EpicGamesParser
import com.example.data.remote.FreeGameFindingsParser
import com.example.data.remote.GamerPowerParser
import com.example.data.remote.LibrarySyncService
import com.example.data.remote.OwnedGameEntry
import com.example.data.remote.SteamDemosParser
import com.example.model.AppSettings
import com.example.model.AppThemeMode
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
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.firstOrNull
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class EndingSoonAlertCandidate(
    val offer: FreeGameOffer,
    val stageHours: Int,
    val dedupKey: String
)

data class RefreshOutcome(
    val totalOffers: Int,
    val newlyDiscovered: List<FreeGameOffer>,
    val successfulFeeds: Int,
    val enabledFeedsCount: Int,
    val statusNotice: String? = null
)

data class LibrarySyncSummary(
    val totalScanned: Int,
    val matchedActiveCount: Int,
    val sourcesSynced: List<String>,
    val errors: List<String> = emptyList()
)

class GamesRepository(
    private val gameDao: GameDao,
    val settingsStore: SettingsStore
) {

    val settingsFlow: Flow<AppSettings> = settingsStore.settingsFlow

    val historyFlow: Flow<List<ClaimHistoryItem>> = gameDao.observeClaimHistory().map { list ->
        list.map { it.toDomain() }
    }

    val offersFlow: Flow<List<FreeGameOffer>> = combine(
        gameDao.observeCachedGames(),
        gameDao.observeClaimHistory(),
        settingsStore.expiredOfferIdsFlow
    ) { cached, history, expiredIds ->
        val historyById = history.associateBy { it.id }
        val claimedNormalizedTitles = history
            .filter { it.statusId == ClaimStatus.CLAIMED.id }
            .map { normalizeTitle(it.title) }
            .toSet()
        val skippedNormalizedTitles = history
            .filter { it.statusId == ClaimStatus.SKIPPED.id }
            .map { normalizeTitle(it.title) }
            .toSet()

        cached
            .filter { it.id !in expiredIds }
            .map { entity ->
                val record = historyById[entity.id]
                val norm = normalizeTitle(entity.title)
                val isClaimed = record?.statusId == ClaimStatus.CLAIMED.id || norm in claimedNormalizedTitles
                val isSkipped = !isClaimed && (record?.statusId == ClaimStatus.SKIPPED.id || norm in skippedNormalizedTitles)
                entity.toDomain(isClaimed = isClaimed, isSkipped = isSkipped)
            }
    }

    suspend fun refreshOffers(): RefreshOutcome = withContext(Dispatchers.IO) {
        val settings = settingsStore.getSettings()
        val enabledFeeds = settings.enabledFeeds
        if (enabledFeeds.isEmpty()) {
            return@withContext RefreshOutcome(
                totalOffers = 0,
                newlyDiscovered = emptyList(),
                successfulFeeds = 0,
                enabledFeedsCount = 0,
                statusNotice = "Enable at least one feed source in Settings to scan for free games."
            )
        }

        val nowMs = System.currentTimeMillis()
        val previousIds = gameDao.getCachedGameIds().toSet()
        val failedFeeds = mutableListOf<String>()
        var usedBlueskyFallback = false

        val (epicOffers, gpOffers, csOffers, fgfResult, demoOffers) = coroutineScope {
            val epicDef = async {
                if (FeedSource.EPIC_OFFICIAL in enabledFeeds) {
                    runCatching { EpicGamesParser.fetchEpicOffers(settings.region, nowMs) }
                        .onFailure { failedFeeds.add("Epic") }
                        .getOrNull()
                } else null
            }
            val gpDef = async {
                if (FeedSource.GAMERPOWER in enabledFeeds) {
                    runCatching { GamerPowerParser.fetchGiveaways(nowMs) }
                        .onFailure { failedFeeds.add("GamerPower") }
                        .getOrNull()
                } else null
            }
            val csDef = async {
                if (FeedSource.CHEAPSHARK in enabledFeeds) {
                    runCatching { CheapSharkParser.fetchFreeDeals(nowMs) }
                        .onFailure { failedFeeds.add("CheapShark") }
                        .getOrNull()
                } else null
            }
            val fgfDef = async {
                if (FeedSource.FREE_GAME_FINDINGS in enabledFeeds) {
                    runCatching { FreeGameFindingsParser.fetchCommunityOffers(nowMs) }
                        .onFailure { failedFeeds.add("r/FGF") }
                        .getOrNull()
                } else null
            }
            val demoDef = async {
                runCatching { SteamDemosParser.fetchHighRatedDemos(settings.region, nowMs) }
                    .onFailure { failedFeeds.add("Steam Demos") }
                    .getOrNull()
            }
            Quint(epicDef.await(), gpDef.await(), csDef.await(), fgfDef.await(), demoDef.await())
        }

        if (fgfResult?.usedBlueskyFallback == true) {
            usedBlueskyFallback = true
        }

        val successfulFeeds = listOfNotNull(epicOffers, gpOffers, csOffers, fgfResult, demoOffers).size
        if (successfulFeeds == 0) {
            return@withContext RefreshOutcome(
                totalOffers = 0,
                newlyDiscovered = emptyList(),
                successfulFeeds = 0,
                enabledFeedsCount = enabledFeeds.size,
                statusNotice = "Could not reach game storefronts. Check your connection and retry."
            )
        }

        val merged = mergeAndEnrichOffers(
            epicOffers = epicOffers.orEmpty(),
            gamerPowerOffers = gpOffers.orEmpty(),
            cheapSharkOffers = csOffers.orEmpty(),
            fgfOffers = fgfResult?.offers.orEmpty(),
            demoOffers = demoOffers.orEmpty(),
            nowMs = nowMs
        )

        val expiredIds = settingsStore.getExpiredOfferIds()
        val freshMerged = merged.filter { it.id !in expiredIds }
        val entities = freshMerged.map { it.toEntity(nowMs) }
        if (entities.isNotEmpty()) {
            gameDao.upsertGames(entities)
            gameDao.deleteStaleGames(entities.map { it.id })
        }

        settingsStore.setLastCheckedMs(nowMs)

        val newlyDiscovered = freshMerged.filter { offer ->
            offer.availability == OfferAvailability.ACTIVE &&
                offer.category != OfferCategory.DEMO &&
                offer.id !in previousIds &&
                matchesSmartFilters(offer, settings)
        }

        val notice = buildStatusNotice(failedFeeds, usedBlueskyFallback)

        RefreshOutcome(
            totalOffers = freshMerged.size,
            newlyDiscovered = newlyDiscovered,
            successfulFeeds = successfulFeeds,
            enabledFeedsCount = enabledFeeds.size,
            statusNotice = notice
        )
    }

    internal fun mergeAndEnrichOffers(
        epicOffers: List<FreeGameOffer>,
        gamerPowerOffers: List<FreeGameOffer>,
        cheapSharkOffers: List<FreeGameOffer>,
        fgfOffers: List<FreeGameOffer>,
        demoOffers: List<FreeGameOffer> = emptyList(),
        nowMs: Long = System.currentTimeMillis()
    ): List<FreeGameOffer> {
        val result = mutableListOf<FreeGameOffer>()
        val keyToIndex = mutableMapOf<String, Int>()

        fun keyFor(offer: FreeGameOffer): String {
            val catPrefix = if (offer.category == OfferCategory.DEMO) "demo:" else ""
            return "${offer.store.id}:$catPrefix${normalizeTitle(offer.title)}"
        }

        fun addOrEnrich(incoming: FreeGameOffer) {
            if (incoming.endTimestampMs != null && incoming.endTimestampMs <= nowMs) return
            val titleNorm = normalizeTitle(incoming.title)
            if (titleNorm.isBlank()) return

            val primaryKey = keyFor(incoming)
            val existingIdx = keyToIndex[primaryKey] ?: result.indexOfFirst { existing ->
                existing.store == incoming.store &&
                    (existing.category == OfferCategory.DEMO) == (incoming.category == OfferCategory.DEMO) &&
                    titlesCloseMatch(normalizeTitle(existing.title), titleNorm)
            }.takeIf { it >= 0 }

            if (existingIdx == null) {
                keyToIndex[primaryKey] = result.size
                result.add(incoming)
            } else {
                val existing = result[existingIdx]
                // Enrich existing higher-priority offer with ratings, tags, price, or artwork from secondary sources
                val mergedTags = (existing.tags + incoming.tags).distinct().sorted()
                val enriched = existing.copy(
                    steamRatingPercent = if (existing.hasSteamRating) existing.steamRatingPercent else incoming.steamRatingPercent,
                    steamRatingText = existing.steamRatingText.ifBlank { incoming.steamRatingText },
                    steamRatingCount = if (existing.steamRatingCount > 0) existing.steamRatingCount else incoming.steamRatingCount,
                    metacriticScore = if (existing.metacriticScore > 0) existing.metacriticScore else incoming.metacriticScore,
                    imageUrl = existing.imageUrl.ifBlank { incoming.imageUrl },
                    originalPriceUsd = if (existing.originalPriceUsd > 0.0) existing.originalPriceUsd else incoming.originalPriceUsd,
                    originalPriceText = if (existing.originalPriceText != "FREE" && existing.originalPriceText.isNotBlank()) {
                        existing.originalPriceText
                    } else {
                        incoming.originalPriceText
                    },
                    endTimestampMs = existing.endTimestampMs ?: incoming.endTimestampMs,
                    tags = mergedTags
                )
                result[existingIdx] = enriched
            }
        }

        // Priority order: Epic Official -> GamerPower -> CheapShark (enriches Steam ratings!) -> r/FreeGameFindings -> Steam Demos
        epicOffers.forEach(::addOrEnrich)
        gamerPowerOffers.forEach(::addOrEnrich)
        cheapSharkOffers.forEach(::addOrEnrich)
        fgfOffers.forEach(::addOrEnrich)
        demoOffers.forEach(::addOrEnrich)

        return result.distinctBy { it.id }
    }

    fun matchesSmartFilters(
        offer: FreeGameOffer,
        settings: AppSettings,
        allowDemos: Boolean = false
    ): Boolean {
        if (offer.category == OfferCategory.DEMO) {
            if (!allowDemos) return false
            if (offer.steamRatingPercent <= SteamDemosParser.MIN_EXCLUSIVE_SCORE) return false
        } else {
            if (offer.store !in settings.enabledStores) return false
            if (settings.gamesOnlyFilter && offer.category != OfferCategory.GAME) return false
        }

        // Review score threshold
        if (settings.minReviewScore > 0) {
            if (offer.hasSteamRating) {
                if (offer.steamRatingPercent < settings.minReviewScore) return false
            } else {
                if (!settings.includeUnratedOffers) return false
            }
        }

        // Excluded tags / keywords
        if (settings.excludedTags.isNotEmpty()) {
            val offerTagsLower = offer.tags.map { it.lowercase(Locale.US) }.toSet()
            val textHay = "${offer.title} ${offer.description} ${offer.platformsLabel}".lowercase(Locale.US)
            for (excluded in settings.excludedTags) {
                val norm = excluded.lowercase(Locale.US)
                val keyword = norm.replace('-', ' ')
                if (norm in offerTagsLower || (keyword.length >= 3 && textHay.contains(keyword))) {
                    return false
                }
            }
        }

        return true
    }

    fun findEndingSoonCandidates(
        offers: List<FreeGameOffer>,
        settings: AppSettings,
        alreadyNotifiedKeys: Set<String>,
        nowMs: Long = System.currentTimeMillis()
    ): List<EndingSoonAlertCandidate> {
        if (!settings.endingSoonAlertsEnabled || settings.endingSoonMode == EndingSoonMode.OFF) {
            return emptyList()
        }

        val sortedStages = settings.endingSoonMode.stagesHours.sorted() // smallest threshold first (e.g., 6h before 24h)
        val candidates = mutableListOf<EndingSoonAlertCandidate>()

        for (offer in offers) {
            if (offer.availability != OfferAvailability.ACTIVE) continue
            if (offer.category == OfferCategory.DEMO) continue
            if (offer.isClaimed || offer.isSkipped) continue
            if (!matchesSmartFilters(offer, settings)) continue
            val endMs = offer.endTimestampMs ?: continue
            val remainingMs = endMs - nowMs
            if (remainingMs <= 0L) continue

            // Find the tightest matching stage that hasn't been notified yet
            val matchedStage = sortedStages.firstOrNull { stageHours ->
                remainingMs <= stageHours * 60L * 60L * 1000L
            } ?: continue

            val key = "${offer.id}:${matchedStage}h"
            if (key in alreadyNotifiedKeys) continue

            candidates.add(
                EndingSoonAlertCandidate(
                    offer = offer,
                    stageHours = matchedStage,
                    dedupKey = key
                )
            )
        }

        return candidates.sortedBy { it.offer.endTimestampMs ?: Long.MAX_VALUE }
    }

    suspend fun markClaimStatus(offer: FreeGameOffer, status: ClaimStatus) = withContext(Dispatchers.IO) {
        val nowMs = System.currentTimeMillis()
        val monthFormat = SimpleDateFormat("yyyy-MM", Locale.US)
        gameDao.upsertClaimRecord(
            ClaimHistoryEntity(
                id = offer.id,
                title = offer.title,
                storeId = offer.store.id,
                originalPriceText = offer.originalPriceText,
                originalPriceUsd = offer.originalPriceUsd,
                claimUrl = offer.claimUrl,
                imageUrl = offer.imageUrl,
                statusId = status.id,
                recordedAtMs = nowMs,
                monthKey = monthFormat.format(Date(nowMs))
            )
        )
    }

    suspend fun markOfferExpired(offer: FreeGameOffer) = withContext(Dispatchers.IO) {
        settingsStore.addExpiredOfferId(offer.id)
        gameDao.deleteCachedGame(offer.id)
    }

    suspend fun removeHistoryItem(id: String) = withContext(Dispatchers.IO) {
        gameDao.deleteClaimRecord(id)
    }

    suspend fun clearHistory() = withContext(Dispatchers.IO) {
        gameDao.clearClaimHistory()
    }

    suspend fun setStoreEnabled(store: StoreType, enabled: Boolean) = settingsStore.setStoreEnabled(store, enabled)
    suspend fun setFeedEnabled(feed: FeedSource, enabled: Boolean) = settingsStore.setFeedEnabled(feed, enabled)
    suspend fun setCheckInterval(interval: CheckInterval) = settingsStore.setCheckInterval(interval)
    suspend fun setListOnlyMode(enabled: Boolean) = settingsStore.setListOnlyMode(enabled)
    suspend fun setGamesOnlyFilter(enabled: Boolean) = settingsStore.setGamesOnlyFilter(enabled)
    suspend fun setMinReviewScore(score: Int) = settingsStore.setMinReviewScore(score)
    suspend fun setIncludeUnratedOffers(include: Boolean) = settingsStore.setIncludeUnratedOffers(include)
    suspend fun toggleExcludedTag(tag: String) = settingsStore.toggleExcludedTag(tag)
    suspend fun addExcludedTag(tag: String) = settingsStore.addExcludedTag(tag)
    suspend fun resetSmartFilters() = settingsStore.resetSmartFilters()
    suspend fun setNotificationsEnabled(enabled: Boolean) = settingsStore.setNotificationsEnabled(enabled)
    suspend fun setEndingSoonAlertsEnabled(enabled: Boolean) = settingsStore.setEndingSoonAlertsEnabled(enabled)
    suspend fun setEndingSoonMode(mode: EndingSoonMode) = settingsStore.setEndingSoonMode(mode)
    suspend fun setRegion(region: StoreRegion) = settingsStore.setRegion(region)
    suspend fun setThemeMode(mode: AppThemeMode) = settingsStore.setThemeMode(mode)
    suspend fun setSelectedPlatform(platform: PlatformFilter) = settingsStore.setSelectedPlatform(platform)
    suspend fun setContentMode(mode: ContentModeFilter) = settingsStore.setContentMode(mode)
    suspend fun setSteamSyncCredentials(profileInput: String, apiKey: String) =
        settingsStore.setSteamSyncCredentials(profileInput, apiKey)
    suspend fun setItchIoApiKey(apiKey: String) = settingsStore.setItchIoApiKey(apiKey)
    suspend fun setAutoSyncLibrary(enabled: Boolean) = settingsStore.setAutoSyncLibrary(enabled)
    suspend fun setStoreUsername(store: StoreType, username: String) = settingsStore.setStoreUsername(store, username)
    suspend fun clearAllStoreUsernames() = settingsStore.clearAllStoreUsernames()

    suspend fun syncSteamLibrary(
        profileInputOverride: String? = null,
        apiKeyOverride: String? = null
    ): LibrarySyncSummary = withContext(Dispatchers.IO) {
        val settings = settingsStore.getSettings()
        val profile = (profileInputOverride ?: settings.steamProfileInput).trim()
        val apiKey = (apiKeyOverride ?: settings.steamApiKey).trim()
        if (profile.isBlank()) {
            return@withContext LibrarySyncSummary(0, 0, emptyList(), listOf("Enter your SteamID64 or profile URL first."))
        }
        return@withContext runCatching {
            val entries = LibrarySyncService.fetchSteamLibrary(profile, apiKey)
            val matched = importOwnedEntriesInternal(entries)
            settingsStore.setLastLibrarySyncMs(System.currentTimeMillis())
            LibrarySyncSummary(entries.size, matched, listOf("Steam"))
        }.getOrElse { err ->
            LibrarySyncSummary(0, 0, emptyList(), listOf(err.message ?: "Steam library sync failed."))
        }
    }

    suspend fun syncItchIoLibrary(
        apiKeyOverride: String? = null
    ): LibrarySyncSummary = withContext(Dispatchers.IO) {
        val settings = settingsStore.getSettings()
        val apiKey = (apiKeyOverride ?: settings.itchIoApiKey).trim()
        if (apiKey.isBlank()) {
            return@withContext LibrarySyncSummary(0, 0, emptyList(), listOf("Enter your itch.io API key first."))
        }
        return@withContext runCatching {
            val entries = LibrarySyncService.fetchItchIoLibrary(apiKey)
            val matched = importOwnedEntriesInternal(entries)
            settingsStore.setLastLibrarySyncMs(System.currentTimeMillis())
            LibrarySyncSummary(entries.size, matched, listOf("itch.io"))
        }.getOrElse { err ->
            LibrarySyncSummary(0, 0, emptyList(), listOf(err.message ?: "itch.io library sync failed."))
        }
    }

    suspend fun syncAllConfiguredLibraries(): LibrarySyncSummary = withContext(Dispatchers.IO) {
        val settings = settingsStore.getSettings()
        val sources = mutableListOf<String>()
        val errors = mutableListOf<String>()
        var totalScanned = 0
        var totalMatched = 0

        if (settings.steamProfileInput.isNotBlank()) {
            val res = syncSteamLibrary(settings.steamProfileInput, settings.steamApiKey)
            totalScanned += res.totalScanned
            totalMatched += res.matchedActiveCount
            sources.addAll(res.sourcesSynced)
            errors.addAll(res.errors)
        }
        if (settings.itchIoApiKey.isNotBlank()) {
            val res = syncItchIoLibrary(settings.itchIoApiKey)
            totalScanned += res.totalScanned
            totalMatched += res.matchedActiveCount
            sources.addAll(res.sourcesSynced)
            errors.addAll(res.errors)
        }
        LibrarySyncSummary(totalScanned, totalMatched, sources, errors)
    }

    suspend fun importOwnedEntries(entries: List<OwnedGameEntry>): Int = withContext(Dispatchers.IO) {
        val matched = importOwnedEntriesInternal(entries)
        if (entries.isNotEmpty()) {
            settingsStore.setLastLibrarySyncMs(System.currentTimeMillis())
        }
        matched
    }

    private suspend fun importOwnedEntriesInternal(entries: List<OwnedGameEntry>): Int {
        if (entries.isEmpty()) return 0
        val nowMs = System.currentTimeMillis()
        val monthFormat = SimpleDateFormat("yyyy-MM", Locale.US)
        val monthKey = monthFormat.format(Date(nowMs))

        val records = entries.mapNotNull { entry ->
            val cleanTitle = entry.title.trim()
            val norm = normalizeTitle(cleanTitle)
            if (norm.isBlank()) return@mapNotNull null
            ClaimHistoryEntity(
                id = "lib:${entry.store.id}:$norm",
                title = cleanTitle,
                storeId = entry.store.id,
                originalPriceText = "Synced",
                originalPriceUsd = 0.0,
                claimUrl = entry.url.takeIf { it.startsWith("https://") } ?: entry.store.libraryUrl,
                imageUrl = "",
                statusId = ClaimStatus.CLAIMED.id,
                recordedAtMs = nowMs,
                monthKey = monthKey
            )
        }.distinctBy { it.id }

        if (records.isNotEmpty()) {
            gameDao.upsertClaimRecordsIgnore(records)
        }

        val ownedNorms = entries.map { normalizeTitle(it.title) }.filter { it.isNotBlank() }.toSet()
        val cachedIds = gameDao.getCachedGameIds()
        if (cachedIds.isEmpty() || ownedNorms.isEmpty()) return 0

        // Count how many currently cached active offers matched synced titles
        var matched = 0
        val currentOffers = withTimeoutOrNull(1000L) { offersFlow.firstOrNull() }.orEmpty()
        for (offer in currentOffers) {
            if (offer.availability == OfferAvailability.ACTIVE &&
                offer.category != OfferCategory.DEMO &&
                normalizeTitle(offer.title) in ownedNorms
            ) {
                matched++
            }
        }
        return matched
    }

    fun buildCsvExport(items: List<ClaimHistoryItem>): String {
        val dateFormat = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US)
        val sb = StringBuilder()
        sb.appendLine("Title,Store,Status,Original Price,Value USD,Date,URL")
        for (item in items) {
            val dateStr = dateFormat.format(Date(item.recordedAtMs))
            sb.append(escapeCsv(item.title)).append(',')
                .append(escapeCsv(item.store.displayName)).append(',')
                .append(escapeCsv(item.status.label)).append(',')
                .append(escapeCsv(item.originalPriceText)).append(',')
                .append(escapeCsv(String.format(Locale.US, "%.2f", item.originalPriceUsd))).append(',')
                .append(escapeCsv(dateStr)).append(',')
                .append(escapeCsv(item.claimUrl))
                .append('\n')
        }
        return sb.toString()
    }

    private fun buildStatusNotice(failedFeeds: List<String>, usedBlueskyFallback: Boolean): String? {
        val parts = mutableListOf<String>()
        if (failedFeeds.isNotEmpty()) {
            parts.add("Temporarily unreachable: ${failedFeeds.joinToString(", ")}.")
        }
        if (usedBlueskyFallback) {
            parts.add("Using r/FGF Bluesky mirror feed.")
        }
        return parts.takeIf { it.isNotEmpty() }?.joinToString(" ")
    }

    private fun escapeCsv(value: String): String {
        val neutralized = if (value.isNotEmpty() && value[0] in charArrayOf('=', '+', '-', '@', '\t', '\r')) {
            "'$value"
        } else {
            value
        }
        val escaped = neutralized.replace("\"", "\"\"")
        return "\"$escaped\""
    }

    private fun titlesCloseMatch(a: String, b: String): Boolean {
        if (a == b) return true
        if (a.length >= 6 && b.length >= 6) {
            if (a.startsWith(b) || b.startsWith(a)) return true
        }
        return false
    }

    private fun normalizeTitle(raw: String): String {
        return raw.lowercase(Locale.US)
            .replace(Regex("[^a-z0-9]"), "")
            .trim()
    }

    private fun FreeGameOffer.toEntity(fetchedAtMs: Long): CachedGameEntity = CachedGameEntity(
        id = id,
        title = title,
        storeId = store.id,
        description = description,
        instructions = instructions,
        imageUrl = imageUrl,
        claimUrl = claimUrl,
        originalPriceText = originalPriceText,
        originalPriceUsd = originalPriceUsd,
        startTimestampMs = startTimestampMs,
        endTimestampMs = endTimestampMs,
        platformsLabel = platformsLabel,
        categoryId = category.id,
        availabilityId = availability.id,
        source = source,
        steamRatingPercent = steamRatingPercent,
        steamRatingText = steamRatingText,
        steamRatingCount = steamRatingCount,
        metacriticScore = metacriticScore,
        tagsCsv = tags.joinToString(","),
        fetchedAtMs = fetchedAtMs
    )

    private fun CachedGameEntity.toDomain(isClaimed: Boolean, isSkipped: Boolean): FreeGameOffer = FreeGameOffer(
        id = id,
        title = title,
        store = StoreType.fromId(storeId),
        description = description,
        instructions = instructions,
        imageUrl = imageUrl,
        claimUrl = claimUrl,
        originalPriceText = originalPriceText,
        originalPriceUsd = originalPriceUsd,
        startTimestampMs = startTimestampMs,
        endTimestampMs = endTimestampMs,
        platformsLabel = platformsLabel,
        category = OfferCategory.entries.firstOrNull { it.id == categoryId } ?: OfferCategory.GAME,
        availability = if (availabilityId == OfferAvailability.UPCOMING.id) OfferAvailability.UPCOMING else OfferAvailability.ACTIVE,
        source = source,
        steamRatingPercent = steamRatingPercent,
        steamRatingText = steamRatingText,
        steamRatingCount = steamRatingCount,
        metacriticScore = metacriticScore,
        tags = tagsCsv.split(",").map { it.trim() }.filter { it.isNotBlank() },
        isClaimed = isClaimed,
        isSkipped = isSkipped
    )

    private fun ClaimHistoryEntity.toDomain(): ClaimHistoryItem = ClaimHistoryItem(
        id = id,
        title = title,
        store = StoreType.fromId(storeId),
        originalPriceText = originalPriceText,
        originalPriceUsd = originalPriceUsd,
        claimUrl = claimUrl,
        imageUrl = imageUrl,
        status = if (statusId == ClaimStatus.CLAIMED.id) ClaimStatus.CLAIMED else ClaimStatus.SKIPPED,
        recordedAtMs = recordedAtMs,
        monthKey = monthKey
    )

    private data class Quint<A, B, C, D, E>(val first: A, val second: B, val third: C, val fourth: D, val fifth: E)
}
