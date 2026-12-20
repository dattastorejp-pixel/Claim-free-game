package com.example.data.remote

import com.example.model.FreeGameOffer
import com.example.model.OfferAvailability
import com.example.model.OfferCategory
import com.example.model.StoreType
import org.json.JSONArray
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

object GamerPowerParser {

    private const val ALL_ENDPOINT = "https://www.gamerpower.com/api/giveaways?sort-by=date"
    private const val ITCHIO_ENDPOINT = "https://www.gamerpower.com/api/giveaways?platform=itchio&sort-by=date"
    private const val ANDROID_ENDPOINT = "https://www.gamerpower.com/api/giveaways?platform=android&sort-by=date"
    private const val IOS_ENDPOINT = "https://www.gamerpower.com/api/giveaways?platform=ios&sort-by=date"

    fun fetchGiveaways(nowMs: Long = System.currentTimeMillis()): List<FreeGameOffer> {
        val mainList = parseGiveawaysJson(StoreApiClient.getJson(ALL_ENDPOINT), nowMs)
        val itchList = runCatching {
            parseGiveawaysJson(StoreApiClient.getJson(ITCHIO_ENDPOINT), nowMs)
        }.getOrDefault(emptyList())
        val androidList = runCatching {
            parseGiveawaysJson(StoreApiClient.getJson(ANDROID_ENDPOINT), nowMs)
        }.getOrDefault(emptyList())
        val iosList = runCatching {
            parseGiveawaysJson(StoreApiClient.getJson(IOS_ENDPOINT), nowMs)
        }.getOrDefault(emptyList())
        return (mainList + itchList + androidList + iosList).distinctBy { it.id }
    }

    internal fun parseGiveawaysJson(rawJson: String, nowMs: Long): List<FreeGameOffer> {
        val trimmed = rawJson.trim()
        if (!trimmed.startsWith("[")) return emptyList()

        val array = JSONArray(trimmed)
        val results = mutableListOf<FreeGameOffer>()

        for (i in 0 until array.length()) {
            val item = array.optJSONObject(i) ?: continue
            val status = item.optString("status", "Active")
            if (!status.equals("Active", ignoreCase = true)) continue

            val id = item.optInt("id", -1)
            val title = item.optString("title").trim()
            if (id <= 0 || title.isBlank()) continue

            val platformsRaw = item.optString("platforms")
            val instructions = item.optString("instructions").trim()
            val giveawayUrl = item.optString("open_giveaway_url").trim()
            val fallbackUrl = item.optString("gamerpower_url").trim()
            val claimUrl = when {
                giveawayUrl.startsWith("https://") -> giveawayUrl
                fallbackUrl.startsWith("https://") -> fallbackUrl
                else -> continue
            }

            val endMs = parseGamerPowerDate(item.optString("end_date"))
            if (endMs != null && endMs <= nowMs) continue

            val store = detectStore(platformsRaw, title, instructions, claimUrl)
            val category = when (item.optString("type").lowercase(Locale.US)) {
                "game" -> OfferCategory.GAME
                "beta" -> OfferCategory.BETA
                else -> OfferCategory.LOOT
            }

            val worth = item.optString("worth").trim()
            val worthText = if (worth.isBlank() || worth.equals("N/A", ignoreCase = true)) "FREE" else worth
            val worthUsd = EpicGamesParser.parsePriceDouble(worthText)
            val imageUrl = item.optString("image")
                .takeIf { it.startsWith("https://") }
                ?: item.optString("thumbnail").takeIf { it.startsWith("https://") }
                ?: ""

            val publishedMs = parseGamerPowerDate(item.optString("published_date"))
            val description = item.optString("description").trim()
                .ifBlank { "Limited-time giveaway available on ${store.displayName}." }
            val tags = TagExtractor.extract("$title $description $instructions $platformsRaw")

            results.add(
                FreeGameOffer(
                    id = "gp:$id",
                    title = cleanTitle(title),
                    store = store,
                    description = description,
                    instructions = instructions.ifBlank { "Open the giveaway page, sign in to your store account, and claim while active." },
                    imageUrl = imageUrl,
                    claimUrl = claimUrl,
                    originalPriceText = worthText,
                    originalPriceUsd = worthUsd,
                    startTimestampMs = publishedMs,
                    endTimestampMs = endMs,
                    platformsLabel = platformsRaw.ifBlank { store.displayName },
                    category = category,
                    availability = OfferAvailability.ACTIVE,
                    source = "GamerPower",
                    tags = tags
                )
            )
        }

        return results
    }

    private fun detectStore(platforms: String, title: String, instructions: String, url: String): StoreType {
        val hay = "$platforms $title $instructions $url".lowercase(Locale.US)
        return when {
            hay.contains("epic games") || hay.contains("epicgames.com") -> StoreType.EPIC
            hay.contains("humble bundle") || hay.contains("humble store") || hay.contains("humblebundle.com") -> StoreType.HUMBLE
            hay.contains("itch.io") || hay.contains("itchio") -> StoreType.ITCHIO
            hay.contains("steam") || hay.contains("steampowered.com") -> StoreType.STEAM
            hay.contains("gog") || hay.contains("gog.com") -> StoreType.GOG
            hay.contains("indiegala") -> StoreType.INDIEGALA
            hay.contains("prime gaming") || hay.contains("gaming.amazon") || hay.contains("amazon games") -> StoreType.PRIME
            else -> StoreType.OTHER
        }
    }

    private fun cleanTitle(raw: String): String {
        return raw
            .replace(Regex("\\s+Giveaway\\s*$", RegexOption.IGNORE_CASE), "")
            .replace(
                Regex("\\s*\\((?:Steam|Epic Games|GOG|itch\\.io|Itch\\.io|Humble|IndieGala|PC|Android|iOS|Mobile|Giveaway)\\)\\s*$", RegexOption.IGNORE_CASE),
                ""
            )
            .trim()
    }

    private fun parseGamerPowerDate(raw: String): Long? {
        if (raw.isBlank() || raw.equals("N/A", ignoreCase = true)) return null
        return runCatching {
            val sdf = SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US)
            sdf.timeZone = TimeZone.getTimeZone("UTC")
            sdf.parse(raw.trim())?.time
        }.getOrNull()
    }
}
