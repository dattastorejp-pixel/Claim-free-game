package com.example.model

enum class StoreType(
    val id: String,
    val displayName: String,
    val shortName: String,
    val loginUrl: String,
    val libraryUrl: String,
    val trustedDomains: List<String>
) {
    EPIC(
        id = "epic",
        displayName = "Epic Games Store",
        shortName = "Epic",
        loginUrl = "https://store.epicgames.com/en-US/free-games",
        libraryUrl = "https://www.epicgames.com/account/transactions",
        trustedDomains = listOf("epicgames.com", "unrealengine.com", "accounts.google.com", "login.live.com")
    ),
    STEAM(
        id = "steam",
        displayName = "Steam",
        shortName = "Steam",
        loginUrl = "https://store.steampowered.com/login/",
        libraryUrl = "https://store.steampowered.com/account/licenses/",
        trustedDomains = listOf("steampowered.com", "steamcommunity.com")
    ),
    GOG(
        id = "gog",
        displayName = "GOG",
        shortName = "GOG",
        loginUrl = "https://www.gog.com/en/games?priceRange=0,0&discounted=true",
        libraryUrl = "https://www.gog.com/en/account",
        trustedDomains = listOf("gog.com", "login.gog.com")
    ),
    ITCHIO(
        id = "itchio",
        displayName = "itch.io",
        shortName = "itch.io",
        loginUrl = "https://itch.io/games/free/on-sale",
        libraryUrl = "https://itch.io/my-collections",
        trustedDomains = listOf("itch.io")
    ),
    HUMBLE(
        id = "humble",
        displayName = "Humble Store",
        shortName = "Humble",
        loginUrl = "https://www.humblebundle.com/store/search?sort=discount&filter=onsale",
        libraryUrl = "https://www.humblebundle.com/home/library",
        trustedDomains = listOf("humblebundle.com")
    ),
    INDIEGALA(
        id = "indiegala",
        displayName = "IndieGala",
        shortName = "IndieGala",
        loginUrl = "https://freebies.indiegala.com/",
        libraryUrl = "https://www.indiegala.com/library",
        trustedDomains = listOf("indiegala.com")
    ),
    PRIME(
        id = "prime",
        displayName = "Prime Gaming",
        shortName = "Prime",
        loginUrl = "https://gaming.amazon.com/home",
        libraryUrl = "https://gaming.amazon.com/claims",
        trustedDomains = listOf("amazon.com", "gaming.amazon.com", "luna.amazon.com")
    ),
    OTHER(
        id = "other",
        displayName = "PC Giveaway",
        shortName = "Other",
        loginUrl = "https://www.gamerpower.com/",
        libraryUrl = "https://www.gamerpower.com/",
        trustedDomains = listOf(
            "fanatical.com",
            "greenmangaming.com",
            "ubisoft.com",
            "store.ubi.com",
            "ea.com",
            "cheapshark.com",
            "gamerpower.com",
            "reddit.com",
            "play.google.com",
            "apps.apple.com",
            "itunes.apple.com"
        )
    );

    companion object {
        fun fromId(id: String): StoreType = entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: OTHER

        fun allTrustedDomains(): List<String> = entries.flatMap { it.trustedDomains }.distinct()
    }
}

enum class FeedSource(
    val id: String,
    val label: String,
    val shortLabel: String,
    val description: String
) {
    EPIC_OFFICIAL("epic", "Epic Official Feed", "Epic", "Weekly & upcoming Epic Store drops"),
    GAMERPOWER("gamerpower", "GamerPower API", "GamerPower", "Steam, GOG, itch.io & PC giveaways"),
    CHEAPSHARK("cheapshark", "CheapShark 100% Off", "CheapShark", "100%-off deals with Steam review scores"),
    FREE_GAME_FINDINGS("fgf", "r/FreeGameFindings", "r/FGF", "Live community feed + Bluesky RSS fallback");

    companion object {
        fun fromId(id: String): FeedSource? = entries.firstOrNull { it.id.equals(id, ignoreCase = true) }
    }
}

enum class OfferCategory(val id: String, val label: String) {
    GAME("game", "Game"),
    LOOT("loot", "DLC / Loot"),
    BETA("beta", "Beta"),
    DEMO("demo", "Demo")
}

enum class OfferAvailability(val id: String) {
    ACTIVE("active"),
    UPCOMING("upcoming")
}

enum class ClaimStatus(val id: String, val label: String) {
    CLAIMED("claimed", "Claimed"),
    SKIPPED("skipped", "Skipped")
}

enum class CheckInterval(val id: String, val label: String, val hours: Int) {
    STARTUP("startup", "On app open only", 0),
    EVERY_6H("6h", "Every 6 hours", 6),
    EVERY_12H("12h", "Every 12 hours", 12),
    DAILY("24h", "Once a day", 24);

    companion object {
        fun fromId(id: String): CheckInterval = entries.firstOrNull { it.id == id } ?: EVERY_12H
    }
}

enum class EndingSoonMode(
    val id: String,
    val label: String,
    val stagesHours: List<Int>
) {
    BOTH_24H_6H("both_24_6", "24h & 6h before expiry", listOf(24, 6)),
    HOURS_24("24h", "24 hours before expiry", listOf(24)),
    HOURS_6("6h", "6 hours before expiry", listOf(6)),
    HOURS_2("2h", "2 hours before expiry", listOf(2)),
    OFF("off", "Off", emptyList());

    companion object {
        fun fromId(id: String): EndingSoonMode = entries.firstOrNull { it.id == id } ?: BOTH_24H_6H
    }
}

enum class StoreRegion(val code: String, val locale: String, val label: String) {
    US("US", "en-US", "United States (en-US)"),
    GB("GB", "en-GB", "United Kingdom (en-GB)"),
    CA("CA", "en-CA", "Canada (en-CA)"),
    DE("DE", "de", "Germany (de)"),
    FR("FR", "fr", "France (fr)"),
    JP("JP", "ja", "Japan (ja)");

    companion object {
        fun fromCode(code: String): StoreRegion = entries.firstOrNull { it.code == code } ?: US
    }
}

enum class AppThemeMode(val id: String, val label: String, val shortLabel: String, val isLightSurface: Boolean) {
    LIGHT("light", "Light", "Light", true),
    NEON_PASTEL("neon_pastel", "Neon Pastel", "Pastel", false),
    DARK("dark", "Dark", "Dark", false);

    companion object {
        fun fromId(id: String): AppThemeMode = entries.firstOrNull { it.id == id } ?: DARK
    }
}

enum class PlatformFilter(val id: String, val label: String, val shortLabel: String) {
    PC("pc", "PC", "PC"),
    ANDROID("android", "Android", "Android"),
    IOS("ios", "iOS", "iOS");

    companion object {
        fun fromId(id: String): PlatformFilter = entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: PC
    }
}

enum class ContentModeFilter(val id: String, val label: String, val shortLabel: String) {
    GIVEAWAY("giveaway", "Giveaway", "Giveaway"),
    INTERESTING_DEMO("demo", "Interesting Demo", "Demo 80+");

    companion object {
        fun fromId(id: String): ContentModeFilter = entries.firstOrNull { it.id.equals(id, ignoreCase = true) } ?: GIVEAWAY
    }
}

object PresetSkipTags {
    val ALL: List<Pair<String, String>> = listOf(
        "vr-only" to "VR Only",
        "early-access" to "Early Access",
        "gleam-task" to "Task / Gleam",
        "horror" to "Horror",
        "anime" to "Anime"
    )

    fun labelFor(tag: String): String {
        val norm = tag.lowercase()
        return ALL.firstOrNull { it.first == norm }?.second
            ?: norm.replace('-', ' ').replaceFirstChar { it.uppercase() }
    }
}

data class FreeGameOffer(
    val id: String,
    val title: String,
    val store: StoreType,
    val description: String,
    val instructions: String,
    val imageUrl: String,
    val claimUrl: String,
    val originalPriceText: String,
    val originalPriceUsd: Double,
    val startTimestampMs: Long?,
    val endTimestampMs: Long?,
    val platformsLabel: String,
    val category: OfferCategory,
    val availability: OfferAvailability,
    val source: String,
    val steamRatingPercent: Int = -1,
    val steamRatingText: String = "",
    val steamRatingCount: Int = 0,
    val metacriticScore: Int = -1,
    val tags: List<String> = emptyList(),
    val isClaimed: Boolean = false,
    val isSkipped: Boolean = false
) {
    val hasSteamRating: Boolean get() = steamRatingPercent in 0..100

    fun matchesPlatform(platform: PlatformFilter): Boolean {
        val hay = "$platformsLabel $description $claimUrl".lowercase()
        val isEpicMobile = hay.contains("epic mobile") || hay.contains("epic games mobile")
        val isAndroid = isEpicMobile ||
            hay.contains("android") ||
            hay.contains("google play") ||
            hay.contains("play.google.com") ||
            Regex("\\bapk\\b").containsMatchIn(hay)
        val isIos = isEpicMobile ||
            hay.contains("ios") ||
            hay.contains("iphone") ||
            hay.contains("ipad") ||
            hay.contains("app store") ||
            hay.contains("apps.apple.com") ||
            hay.contains("itunes.apple.com")
        val isDesktopIndicator = hay.contains("pc") ||
            hay.contains("windows") ||
            hay.contains("steam") ||
            hay.contains("gog") ||
            hay.contains("drm-free") ||
            hay.contains("itch.io") ||
            hay.contains("humble") ||
            hay.contains("indiegala") ||
            hay.contains("mac") ||
            hay.contains("linux") ||
            (hay.contains("epic games") && !isEpicMobile)
        val isMobileOnly = (isAndroid || isIos) && !isDesktopIndicator

        return when (platform) {
            PlatformFilter.ANDROID -> isAndroid
            PlatformFilter.IOS -> isIos
            PlatformFilter.PC -> !isMobileOnly
        }
    }
}

data class ClaimHistoryItem(
    val id: String,
    val title: String,
    val store: StoreType,
    val originalPriceText: String,
    val originalPriceUsd: Double,
    val claimUrl: String,
    val imageUrl: String,
    val status: ClaimStatus,
    val recordedAtMs: Long,
    val monthKey: String
)

data class AppSettings(
    val enabledStores: Set<StoreType> = StoreType.entries.toSet(),
    val enabledFeeds: Set<FeedSource> = FeedSource.entries.toSet(),
    val checkInterval: CheckInterval = CheckInterval.EVERY_12H,
    val listOnlyMode: Boolean = false,
    val gamesOnlyFilter: Boolean = true,
    val minReviewScore: Int = 0,
    val includeUnratedOffers: Boolean = true,
    val excludedTags: Set<String> = emptySet(),
    val notificationsEnabled: Boolean = false,
    val endingSoonAlertsEnabled: Boolean = true,
    val endingSoonMode: EndingSoonMode = EndingSoonMode.BOTH_24H_6H,
    val region: StoreRegion = StoreRegion.US,
    val themeMode: AppThemeMode = AppThemeMode.DARK,
    val selectedPlatform: PlatformFilter = PlatformFilter.PC,
    val contentMode: ContentModeFilter = ContentModeFilter.GIVEAWAY,
    val steamProfileInput: String = "",
    val steamApiKey: String = "",
    val itchIoApiKey: String = "",
    val autoSyncLibrary: Boolean = true,
    val lastLibrarySyncMs: Long = 0L,
    val lastCheckedMs: Long = 0L,
    val storeUsernames: Map<StoreType, String> = emptyMap()
) {
    val activeSmartFilterCount: Int
        get() = (if (minReviewScore > 0) 1 else 0) +
            (if (!includeUnratedOffers) 1 else 0) +
            excludedTags.size

    val hasLibrarySyncConfigured: Boolean
        get() = steamProfileInput.isNotBlank() || itchIoApiKey.isNotBlank()

    fun accountLabelFor(store: StoreType): String =
        storeUsernames[store]?.takeIf { it.isNotBlank() } ?: store.displayName
}

data class BrowserSessionState(
    val activeOffer: FreeGameOffer? = null,
    val customTitle: String = "",
    val customUrl: String = "",
    val queue: List<FreeGameOffer> = emptyList(),
    val queueIndex: Int = 0
) {
    val isQueueMode: Boolean get() = queue.isNotEmpty()
    val displayTitle: String get() = activeOffer?.title ?: customTitle.ifBlank { "Store Browser" }
    val targetUrl: String get() = activeOffer?.claimUrl ?: customUrl
}

enum class AppTab(val route: String, val label: String) {
    DISCOVER("discover", "Discover"),
    UPCOMING("upcoming", "Upcoming"),
    HISTORY("history", "History"),
    SETTINGS("settings", "Settings")
}
