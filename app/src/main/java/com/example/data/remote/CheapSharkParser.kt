package com.example.data.remote

import com.example.model.FreeGameOffer
import com.example.model.OfferAvailability
import com.example.model.OfferCategory
import com.example.model.StoreType
import org.json.JSONArray
import java.util.Locale

object CheapSharkParser {

    private const val DEALS_ENDPOINT = "https://www.cheapshark.com/api/1.0/deals?upperPrice=0&pageSize=60"
    private const val STORES_ENDPOINT = "https://www.cheapshark.com/api/1.0/stores"

    private val defaultStoreNames = mapOf(
        "1" to "Steam",
        "3" to "Green Man Gaming",
        "7" to "GOG",
        "11" to "Humble Store",
        "13" to "Ubisoft",
        "15" to "Fanatical",
        "25" to "Epic Games Store"
    )

    fun fetchFreeDeals(nowMs: Long = System.currentTimeMillis()): List<FreeGameOffer> {
        val storeMap = runCatching {
            parseStoresJson(StoreApiClient.getJson(STORES_ENDPOINT))
        }.getOrDefault(defaultStoreNames)

        val dealsJson = StoreApiClient.getJson(DEALS_ENDPOINT)
        return parseDealsJson(dealsJson, storeMap, nowMs)
    }

    internal fun parseStoresJson(rawJson: String): Map<String, String> {
        val trimmed = rawJson.trim()
        if (!trimmed.startsWith("[")) return defaultStoreNames
        val array = JSONArray(trimmed)
        val map = mutableMapOf<String, String>()
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            val id = obj.optString("storeID")
            val name = obj.optString("storeName")
            if (id.isNotBlank() && name.isNotBlank()) {
                map[id] = name
            }
        }
        return if (map.isNotEmpty()) map else defaultStoreNames
    }

    internal fun parseDealsJson(
        rawJson: String,
        storeNames: Map<String, String> = defaultStoreNames,
        nowMs: Long = System.currentTimeMillis()
    ): List<FreeGameOffer> {
        val trimmed = rawJson.trim()
        if (!trimmed.startsWith("[")) return emptyList()
        val array = JSONArray(trimmed)
        val results = mutableListOf<FreeGameOffer>()

        for (i in 0 until array.length()) {
            val item = array.optJSONObject(i) ?: continue
            val title = item.optString("title").trim()
            val dealId = item.optString("dealID").trim()
            if (title.isBlank() || dealId.isBlank()) continue

            val salePrice = item.optString("salePrice", "1").toDoubleOrNull() ?: 1.0
            if (salePrice > 0.0) continue

            val normalPrice = item.optString("normalPrice", "0").toDoubleOrNull() ?: 0.0
            // Skip permanently free games where normalPrice is 0 and savings is 0
            val savings = item.optString("savings", "0").toDoubleOrNull() ?: 0.0
            if (normalPrice <= 0.0 && savings < 99.0) continue

            val storeId = item.optString("storeID")
            val storeName = storeNames[storeId] ?: defaultStoreNames[storeId] ?: "PC Store"
            val storeType = mapStoreType(storeId, storeName)

            val steamAppId = item.optString("steamAppID").takeIf { it.isNotBlank() && it != "null" }
            val claimUrl = if (storeType == StoreType.STEAM && steamAppId != null) {
                "https://store.steampowered.com/app/$steamAppId/"
            } else {
                "https://www.cheapshark.com/redirect?dealID=$dealId"
            }

            val steamRatingPercent = item.optString("steamRatingPercent").toIntOrNull()?.takeIf { it in 1..100 } ?: -1
            val steamRatingText = item.optString("steamRatingText").takeIf { it.isNotBlank() && it != "null" }.orEmpty()
            val steamRatingCount = item.optString("steamRatingCount").toIntOrNull() ?: 0
            val metacriticScore = item.optString("metacriticScore").toIntOrNull()?.takeIf { it in 1..100 } ?: -1

            val thumb = item.optString("thumb").takeIf { it.startsWith("https://") }.orEmpty()
            val betterImage = if (steamAppId != null) {
                "https://cdn.cloudflare.steamstatic.com/steam/apps/$steamAppId/header.jpg"
            } else {
                thumb
            }

            val lastChangeSec = item.optLong("lastChange", 0L)
            val publishedMs = if (lastChangeSec > 0L) lastChangeSec * 1000L else nowMs
            val priceText = if (normalPrice > 0.0) String.format(Locale.US, "$%.2f", normalPrice) else "FREE"
            val ratingDesc = if (steamRatingPercent > 0) {
                "Rated $steamRatingPercent% ($steamRatingText) on Steam."
            } else {
                "100% off limited-time deal tracked by CheapShark."
            }

            results.add(
                FreeGameOffer(
                    id = "cs:$dealId",
                    title = title,
                    store = storeType,
                    description = "Currently $0.00 on $storeName (normally $priceText). $ratingDesc",
                    instructions = "1. Open the deal page in the claim browser.\n2. Sign in to $storeName.\n3. Claim while the 100% discount is live, then tap Mark Claimed.",
                    imageUrl = betterImage,
                    claimUrl = claimUrl,
                    originalPriceText = priceText,
                    originalPriceUsd = normalPrice,
                    startTimestampMs = publishedMs,
                    endTimestampMs = null,
                    platformsLabel = "PC • $storeName",
                    category = OfferCategory.GAME,
                    availability = OfferAvailability.ACTIVE,
                    source = "CheapShark",
                    steamRatingPercent = steamRatingPercent,
                    steamRatingText = steamRatingText,
                    steamRatingCount = steamRatingCount,
                    metacriticScore = metacriticScore,
                    tags = TagExtractor.extract("$title $storeName $steamRatingText")
                )
            )
        }

        return results.distinctBy { it.id }
    }

    private fun mapStoreType(storeId: String, storeName: String): StoreType {
        val name = storeName.lowercase(Locale.US)
        return when {
            storeId == "1" || name.contains("steam") -> StoreType.STEAM
            storeId == "7" || name.contains("gog") -> StoreType.GOG
            storeId == "11" || name.contains("humble") -> StoreType.HUMBLE
            storeId == "25" || name.contains("epic") -> StoreType.EPIC
            name.contains("itch") -> StoreType.ITCHIO
            name.contains("indiegala") -> StoreType.INDIEGALA
            name.contains("prime") || name.contains("amazon") -> StoreType.PRIME
            else -> StoreType.OTHER
        }
    }
}
