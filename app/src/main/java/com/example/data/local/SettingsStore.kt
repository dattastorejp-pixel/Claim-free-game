package com.example.data.local

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.model.AppSettings
import com.example.model.AppThemeMode
import com.example.model.CheckInterval
import com.example.model.ContentModeFilter
import com.example.model.EndingSoonMode
import com.example.model.FeedSource
import com.example.model.PlatformFilter
import com.example.model.StoreRegion
import com.example.model.StoreType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "free_games_settings")

class SettingsStore(private val context: Context) {

    private object Keys {
        val ENABLED_STORES = stringSetPreferencesKey("enabled_stores")
        val ENABLED_FEEDS = stringSetPreferencesKey("enabled_feeds")
        val CHECK_INTERVAL = stringPreferencesKey("check_interval")
        val LIST_ONLY_MODE = booleanPreferencesKey("list_only_mode")
        val GAMES_ONLY_FILTER = booleanPreferencesKey("games_only_filter")
        val MIN_REVIEW_SCORE = intPreferencesKey("min_review_score")
        val INCLUDE_UNRATED = booleanPreferencesKey("include_unrated_offers")
        val EXCLUDED_TAGS = stringSetPreferencesKey("excluded_tags")
        val NOTIFICATIONS_ENABLED = booleanPreferencesKey("notifications_enabled")
        val ENDING_SOON_ENABLED = booleanPreferencesKey("ending_soon_enabled")
        val ENDING_SOON_MODE = stringPreferencesKey("ending_soon_mode")
        val STORE_REGION = stringPreferencesKey("store_region")
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val SELECTED_PLATFORM = stringPreferencesKey("selected_platform")
        val CONTENT_MODE = stringPreferencesKey("content_mode")
        val STEAM_PROFILE_INPUT = stringPreferencesKey("steam_profile_input")
        val STEAM_API_KEY = stringPreferencesKey("steam_api_key")
        val ITCH_API_KEY = stringPreferencesKey("itch_api_key")
        val AUTO_SYNC_LIBRARY = booleanPreferencesKey("auto_sync_library")
        val LAST_LIBRARY_SYNC_MS = longPreferencesKey("last_library_sync_ms")
        val LAST_CHECKED_MS = longPreferencesKey("last_checked_ms")
        val NOTIFIED_IDS = stringSetPreferencesKey("notified_game_ids")
        val NOTIFIED_ENDING_SOON_KEYS = stringSetPreferencesKey("notified_ending_soon_keys")
        val STORE_USERNAMES_JSON = stringPreferencesKey("store_usernames_json")
        val EXPIRED_OFFER_IDS = stringSetPreferencesKey("expired_offer_ids")
    }

    val settingsFlow: Flow<AppSettings> = context.dataStore.data.map { prefs ->
        val defaultStores = StoreType.entries.map { it.id }.toSet()
        val storeIds = prefs[Keys.ENABLED_STORES] ?: defaultStores
        val enabledStores = storeIds.map { StoreType.fromId(it) }.toSet()

        val defaultFeeds = FeedSource.entries.map { it.id }.toSet()
        val feedIds = prefs[Keys.ENABLED_FEEDS] ?: defaultFeeds
        val enabledFeeds = feedIds.mapNotNull { FeedSource.fromId(it) }.toSet()

        AppSettings(
            enabledStores = enabledStores,
            enabledFeeds = enabledFeeds,
            checkInterval = CheckInterval.fromId(prefs[Keys.CHECK_INTERVAL] ?: CheckInterval.EVERY_12H.id),
            listOnlyMode = prefs[Keys.LIST_ONLY_MODE] ?: false,
            gamesOnlyFilter = prefs[Keys.GAMES_ONLY_FILTER] ?: true,
            minReviewScore = prefs[Keys.MIN_REVIEW_SCORE] ?: 0,
            includeUnratedOffers = prefs[Keys.INCLUDE_UNRATED] ?: true,
            excludedTags = prefs[Keys.EXCLUDED_TAGS] ?: emptySet(),
            notificationsEnabled = prefs[Keys.NOTIFICATIONS_ENABLED] ?: false,
            endingSoonAlertsEnabled = prefs[Keys.ENDING_SOON_ENABLED] ?: true,
            endingSoonMode = EndingSoonMode.fromId(prefs[Keys.ENDING_SOON_MODE] ?: EndingSoonMode.BOTH_24H_6H.id),
            region = StoreRegion.fromCode(prefs[Keys.STORE_REGION] ?: StoreRegion.US.code),
            themeMode = AppThemeMode.fromId(prefs[Keys.THEME_MODE] ?: AppThemeMode.DARK.id),
            selectedPlatform = PlatformFilter.fromId(prefs[Keys.SELECTED_PLATFORM] ?: PlatformFilter.PC.id),
            contentMode = ContentModeFilter.fromId(prefs[Keys.CONTENT_MODE] ?: ContentModeFilter.GIVEAWAY.id),
            steamProfileInput = prefs[Keys.STEAM_PROFILE_INPUT] ?: "",
            steamApiKey = prefs[Keys.STEAM_API_KEY] ?: "",
            itchIoApiKey = prefs[Keys.ITCH_API_KEY] ?: "",
            autoSyncLibrary = prefs[Keys.AUTO_SYNC_LIBRARY] ?: true,
            lastLibrarySyncMs = prefs[Keys.LAST_LIBRARY_SYNC_MS] ?: 0L,
            lastCheckedMs = prefs[Keys.LAST_CHECKED_MS] ?: 0L,
            storeUsernames = parseUsernamesJson(prefs[Keys.STORE_USERNAMES_JSON])
        )
    }

    suspend fun getSettings(): AppSettings = settingsFlow.first()

    suspend fun setStoreEnabled(store: StoreType, enabled: Boolean) {
        context.dataStore.edit { prefs ->
            val current = (prefs[Keys.ENABLED_STORES] ?: StoreType.entries.map { it.id }.toSet()).toMutableSet()
            if (enabled) current.add(store.id) else current.remove(store.id)
            prefs[Keys.ENABLED_STORES] = current
        }
    }

    suspend fun setFeedEnabled(feed: FeedSource, enabled: Boolean) {
        context.dataStore.edit { prefs ->
            val current = (prefs[Keys.ENABLED_FEEDS] ?: FeedSource.entries.map { it.id }.toSet()).toMutableSet()
            if (enabled) current.add(feed.id) else current.remove(feed.id)
            prefs[Keys.ENABLED_FEEDS] = current
        }
    }

    suspend fun setCheckInterval(interval: CheckInterval) {
        context.dataStore.edit { it[Keys.CHECK_INTERVAL] = interval.id }
    }

    suspend fun setListOnlyMode(enabled: Boolean) {
        context.dataStore.edit { it[Keys.LIST_ONLY_MODE] = enabled }
    }

    suspend fun setGamesOnlyFilter(enabled: Boolean) {
        context.dataStore.edit { it[Keys.GAMES_ONLY_FILTER] = enabled }
    }

    suspend fun setMinReviewScore(score: Int) {
        context.dataStore.edit { it[Keys.MIN_REVIEW_SCORE] = score.coerceIn(0, 100) }
    }

    suspend fun setIncludeUnratedOffers(include: Boolean) {
        context.dataStore.edit { it[Keys.INCLUDE_UNRATED] = include }
    }

    suspend fun toggleExcludedTag(tag: String) {
        val norm = normalizeTag(tag)
        if (norm.isBlank()) return
        context.dataStore.edit { prefs ->
            val current = (prefs[Keys.EXCLUDED_TAGS] ?: emptySet()).toMutableSet()
            if (norm in current) current.remove(norm) else current.add(norm)
            prefs[Keys.EXCLUDED_TAGS] = current
        }
    }

    suspend fun addExcludedTag(tag: String) {
        val norm = normalizeTag(tag)
        if (norm.isBlank()) return
        context.dataStore.edit { prefs ->
            val current = (prefs[Keys.EXCLUDED_TAGS] ?: emptySet()).toMutableSet()
            current.add(norm)
            prefs[Keys.EXCLUDED_TAGS] = current
        }
    }

    suspend fun resetSmartFilters() {
        context.dataStore.edit { prefs ->
            prefs[Keys.MIN_REVIEW_SCORE] = 0
            prefs[Keys.INCLUDE_UNRATED] = true
            prefs[Keys.EXCLUDED_TAGS] = emptySet()
        }
    }

    suspend fun setNotificationsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.NOTIFICATIONS_ENABLED] = enabled }
    }

    suspend fun setEndingSoonAlertsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.ENDING_SOON_ENABLED] = enabled }
    }

    suspend fun setEndingSoonMode(mode: EndingSoonMode) {
        context.dataStore.edit { it[Keys.ENDING_SOON_MODE] = mode.id }
    }

    suspend fun setRegion(region: StoreRegion) {
        context.dataStore.edit { it[Keys.STORE_REGION] = region.code }
    }

    suspend fun setThemeMode(mode: AppThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.id }
    }

    suspend fun setSelectedPlatform(platform: PlatformFilter) {
        context.dataStore.edit { it[Keys.SELECTED_PLATFORM] = platform.id }
    }

    suspend fun setContentMode(mode: ContentModeFilter) {
        context.dataStore.edit { it[Keys.CONTENT_MODE] = mode.id }
    }

    suspend fun setSteamSyncCredentials(profileInput: String, apiKey: String) {
        context.dataStore.edit { prefs ->
            prefs[Keys.STEAM_PROFILE_INPUT] = profileInput.trim()
            prefs[Keys.STEAM_API_KEY] = apiKey.trim()
        }
    }

    suspend fun setItchIoApiKey(apiKey: String) {
        context.dataStore.edit { it[Keys.ITCH_API_KEY] = apiKey.trim() }
    }

    suspend fun setAutoSyncLibrary(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_SYNC_LIBRARY] = enabled }
    }

    suspend fun setLastLibrarySyncMs(timestampMs: Long) {
        context.dataStore.edit { it[Keys.LAST_LIBRARY_SYNC_MS] = timestampMs }
    }

    suspend fun setLastCheckedMs(timestampMs: Long) {
        context.dataStore.edit { it[Keys.LAST_CHECKED_MS] = timestampMs }
    }

    suspend fun getNotifiedIds(): Set<String> {
        return context.dataStore.data.first()[Keys.NOTIFIED_IDS] ?: emptySet()
    }

    suspend fun addNotifiedIds(ids: Set<String>) {
        context.dataStore.edit { prefs ->
            val updated = (prefs[Keys.NOTIFIED_IDS] ?: emptySet()) + ids
            prefs[Keys.NOTIFIED_IDS] = updated.toList().takeLast(250).toSet()
        }
    }

    suspend fun getNotifiedEndingSoonKeys(): Set<String> {
        return context.dataStore.data.first()[Keys.NOTIFIED_ENDING_SOON_KEYS] ?: emptySet()
    }

    suspend fun addNotifiedEndingSoonKeys(keys: Set<String>) {
        context.dataStore.edit { prefs ->
            val updated = (prefs[Keys.NOTIFIED_ENDING_SOON_KEYS] ?: emptySet()) + keys
            prefs[Keys.NOTIFIED_ENDING_SOON_KEYS] = updated.toList().takeLast(300).toSet()
        }
    }

    suspend fun setStoreUsername(store: StoreType, username: String) {
        val clean = username.trim().take(36)
        context.dataStore.edit { prefs ->
            val map = parseUsernamesJson(prefs[Keys.STORE_USERNAMES_JSON]).toMutableMap()
            if (clean.isBlank()) {
                map.remove(store)
            } else {
                map[store] = clean
            }
            prefs[Keys.STORE_USERNAMES_JSON] = encodeUsernamesJson(map)
        }
    }

    suspend fun clearAllStoreUsernames() {
        context.dataStore.edit { prefs ->
            prefs.remove(Keys.STORE_USERNAMES_JSON)
        }
    }

    val expiredOfferIdsFlow: Flow<Set<String>> = context.dataStore.data.map { prefs ->
        prefs[Keys.EXPIRED_OFFER_IDS] ?: emptySet()
    }

    suspend fun getExpiredOfferIds(): Set<String> {
        return context.dataStore.data.first()[Keys.EXPIRED_OFFER_IDS] ?: emptySet()
    }

    suspend fun addExpiredOfferId(offerId: String) {
        val clean = offerId.trim()
        if (clean.isBlank()) return
        context.dataStore.edit { prefs ->
            val updated = (prefs[Keys.EXPIRED_OFFER_IDS] ?: emptySet()) + clean
            prefs[Keys.EXPIRED_OFFER_IDS] = updated.toList().takeLast(500).toSet()
        }
    }

    private fun parseUsernamesJson(raw: String?): Map<StoreType, String> {
        if (raw.isNullOrBlank()) return emptyMap()
        return runCatching {
            val json = org.json.JSONObject(raw)
            buildMap {
                val keys = json.keys()
                while (keys.hasNext()) {
                    val key = keys.next()
                    val value = json.optString(key).trim()
                    val store = StoreType.fromId(key)
                    if (store != StoreType.OTHER && value.isNotBlank()) {
                        put(store, value)
                    }
                }
            }
        }.getOrDefault(emptyMap())
    }

    private fun encodeUsernamesJson(map: Map<StoreType, String>): String {
        val json = org.json.JSONObject()
        map.forEach { (store, name) ->
            if (store != StoreType.OTHER && name.isNotBlank()) {
                json.put(store.id, name)
            }
        }
        return json.toString()
    }

    private fun normalizeTag(raw: String): String {
        return raw.trim().lowercase().replace(Regex("\\s+"), "-").replace(Regex("[^a-z0-9-]"), "")
    }
}
