package com.example.data.remote

import com.example.model.FreeGameOffer
import com.example.model.OfferAvailability
import com.example.model.OfferCategory
import com.example.model.StoreRegion
import com.example.model.StoreType
import org.json.JSONObject
import java.util.Locale

/**
 * Fetches real, live top-rated Steam game demos (`category1=10`, sorted by user reviews)
 * from Steam's public search JSON endpoint and strictly retains only demos with a
 * review score strictly higher than 80% (81–100%).
 */
object SteamDemosParser {

    const val MIN_EXCLUSIVE_SCORE = 80

    private val rowRegex = Regex(
        pattern = "<a\\b[^>]*class=\"[^\"]*search_result_row[^\"]*\"[^>]*>.*?</a>",
        options = setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE)
    )
    private val appIdRegex = Regex("data-ds-appid=\"(\\d+)\"")
    private val titleRegex = Regex("<span\\s+class=\"title\">(.*?)</span>", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
    private val imgSrcRegex = Regex("<img[^>]*src=\"(https://[^\"]+)\"", RegexOption.IGNORE_CASE)
    private val tooltipRegex = Regex("data-tooltip-html=\"([^\"]+)\"", RegexOption.IGNORE_CASE)
    private val scorePercentRegex = Regex("(\\d{1,3})%\\s+of\\s+the", RegexOption.IGNORE_CASE)
    private val reviewCountRegex = Regex("of\\s+the\\s+([\\d,]+)\\s+user\\s+reviews", RegexOption.IGNORE_CASE)
    private val releasedRegex = Regex("<div\\s+class=\"col\\s+search_released[^\"]*\">(.*?)</div>", setOf(RegexOption.DOT_MATCHES_ALL, RegexOption.IGNORE_CASE))
    private val tagStripRegex = Regex("<[^>]+>")

    fun fetchHighRatedDemos(
        region: StoreRegion = StoreRegion.US,
        nowMs: Long = System.currentTimeMillis()
    ): List<FreeGameOffer> {
        val cc = region.code.ifBlank { "US" }
        val url = "https://store.steampowered.com/search/results/?query=&category1=10&sort_by=Reviews_DESC&infinite=1&count=60&l=english&cc=$cc"
        val rawJson = StoreApiClient.getJson(url)
        return parseSearchResponse(rawJson, nowMs)
    }

    internal fun parseSearchResponse(
        rawJson: String,
        nowMs: Long = System.currentTimeMillis()
    ): List<FreeGameOffer> {
        val trimmed = rawJson.trim()
        if (!trimmed.startsWith("{")) return emptyList()

        val root = JSONObject(trimmed)
        val html = root.optString("results_html")
        if (html.isBlank()) return emptyList()

        val results = mutableListOf<FreeGameOffer>()

        for (match in rowRegex.findAll(html)) {
            val rowHtml = match.value
            val appId = appIdRegex.find(rowHtml)?.groupValues?.get(1) ?: continue
            val rawTitle = titleRegex.find(rowHtml)?.groupValues?.get(1) ?: continue
            val title = unescapeHtml(rawTitle.replace(tagStripRegex, "")).trim()
            if (title.isBlank()) continue

            val rawTooltip = tooltipRegex.find(rowHtml)?.groupValues?.get(1) ?: continue
            val tooltip = unescapeHtml(rawTooltip)
            val percent = scorePercentRegex.find(tooltip)?.groupValues?.get(1)?.toIntOrNull() ?: continue
            if (percent <= MIN_EXCLUSIVE_SCORE) continue // strictly > 80 only

            val reviewCount = reviewCountRegex.find(tooltip)
                ?.groupValues?.get(1)
                ?.replace(",", "")
                ?.toIntOrNull()
                ?: 0
            val reviewText = tooltip
                .substringBefore("<br")
                .substringBefore("\n")
                .replace(tagStripRegex, "")
                .trim()
                .ifBlank { "Positive" }

            val rawReleased = releasedRegex.find(rowHtml)?.groupValues?.get(1).orEmpty()
            val released = unescapeHtml(rawReleased.replace(tagStripRegex, "")).trim()

            val fallbackImg = imgSrcRegex.find(rowHtml)?.groupValues?.get(1).orEmpty()
            val imageUrl = "https://cdn.cloudflare.steamstatic.com/steam/apps/$appId/header.jpg"
                .ifBlank { fallbackImg }

            val platforms = buildList {
                if (rowHtml.contains("platform_img win", ignoreCase = true)) add("Windows")
                if (rowHtml.contains("platform_img mac", ignoreCase = true)) add("Mac")
                if (rowHtml.contains("platform_img linux", ignoreCase = true)) add("Linux")
            }
            val platformsLabel = if (platforms.isNotEmpty()) {
                "PC • ${platforms.joinToString(" / ")}"
            } else {
                "PC • Steam Demo"
            }

            val description = buildString {
                append("$reviewText ($percent%")
                if (reviewCount > 0) append(" of $reviewCount reviews")
                append(")")
                if (released.isNotBlank()) append(" • Released $released")
                append(". Free playable demo on Steam.")
            }

            val tags = TagExtractor.extract("$title $description")

            results.add(
                FreeGameOffer(
                    id = "steamdemo:$appId",
                    title = title,
                    store = StoreType.STEAM,
                    description = description,
                    instructions = "Open the Steam demo page, sign in to Steam, and click Download Demo to play free.",
                    imageUrl = imageUrl,
                    claimUrl = "https://store.steampowered.com/app/$appId/",
                    originalPriceText = "DEMO",
                    originalPriceUsd = 0.0,
                    startTimestampMs = nowMs,
                    endTimestampMs = null,
                    platformsLabel = platformsLabel,
                    category = OfferCategory.DEMO,
                    availability = OfferAvailability.ACTIVE,
                    source = "Steam Demos (80+)",
                    steamRatingPercent = percent,
                    steamRatingText = reviewText,
                    steamRatingCount = reviewCount,
                    tags = tags
                )
            )
        }

        return results
            .distinctBy { it.id }
            .sortedWith(
                compareByDescending<FreeGameOffer> { it.steamRatingPercent }
                    .thenByDescending { it.steamRatingCount }
            )
    }

    private fun unescapeHtml(raw: String): String {
        return raw
            .replace("&amp;", "&")
            .replace("&quot;", "\"")
            .replace("&#39;", "'")
            .replace("&apos;", "'")
            .replace("&lt;", "<")
            .replace("&gt;", ">")
            .replace("&#x27;", "'")
            .replace("&nbsp;", " ")
            .replace(Regex("\\s+"), " ")
    }
}
