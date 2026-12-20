package com.example.data.remote

import com.example.model.FreeGameOffer
import com.example.model.OfferAvailability
import com.example.model.OfferCategory
import com.example.model.StoreType
import org.json.JSONObject
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.StringReader
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

data class FgfFetchResult(
    val offers: List<FreeGameOffer>,
    val usedBlueskyFallback: Boolean
)

object FreeGameFindingsParser {

    private const val REDDIT_JSON_ENDPOINT = "https://www.reddit.com/r/FreeGameFindings/new.json?limit=50"
    private const val BLUESKY_RSS_ENDPOINT = "https://bsky.app/profile/freegamefindings.bsky.social/rss"

    private val titlePattern = Regex("^\\[([^\\]]+)]\\s*\\(([^)]+)\\)\\s*(.+)$")
    private val httpsUrlPattern = Regex("https://[^\\s\"'<>]+")

    fun fetchCommunityOffers(nowMs: Long = System.currentTimeMillis()): FgfFetchResult {
        val redditResult = runCatching {
            val raw = StoreApiClient.getJson(REDDIT_JSON_ENDPOINT)
            parseRedditJson(raw, nowMs)
        }.getOrNull()

        if (redditResult != null) {
            return FgfFetchResult(offers = redditResult, usedBlueskyFallback = false)
        }

        // Resilient fallback to official @freegamefindings.bsky.social RSS mirror
        val rssRaw = StoreApiClient.getXml(BLUESKY_RSS_ENDPOINT)
        return FgfFetchResult(
            offers = parseBlueskyRss(rssRaw, nowMs),
            usedBlueskyFallback = true
        )
    }

    internal fun parseRedditJson(rawJson: String, nowMs: Long = System.currentTimeMillis()): List<FreeGameOffer> {
        val root = JSONObject(rawJson)
        val children = root.optJSONObject("data")?.optJSONArray("children") ?: return emptyList()
        val results = mutableListOf<FreeGameOffer>()

        for (i in 0 until children.length()) {
            val data = children.optJSONObject(i)?.optJSONObject("data") ?: continue
            val id = data.optString("id").trim()
            val rawTitle = data.optString("title").trim()
            val flair = data.optString("link_flair_text").trim()
            val url = data.optString("url").trim()
            val selfText = data.optString("selftext").trim()
            val createdUtcSec = data.optLong("created_utc", 0L)
            val thumbnail = data.optString("thumbnail").takeIf { it.startsWith("https://") }.orEmpty()

            if (id.isBlank() || rawTitle.isBlank()) continue
            if (isExpired(rawTitle, flair)) continue

            val parsed = buildOfferFromCommunityPost(
                postId = "fgf:$id",
                rawTitle = rawTitle,
                rawBody = selfText,
                rawFlair = flair,
                candidateUrl = url,
                imageUrl = thumbnail,
                publishedMs = if (createdUtcSec > 0L) createdUtcSec * 1000L else nowMs,
                sourceLabel = "r/FreeGameFindings"
            )
            if (parsed != null) results.add(parsed)
        }

        return results.distinctBy { it.id }
    }

    internal fun parseBlueskyRss(rawXml: String, nowMs: Long = System.currentTimeMillis()): List<FreeGameOffer> {
        val results = mutableListOf<FreeGameOffer>()
        val factory = XmlPullParserFactory.newInstance().apply {
            isNamespaceAware = false
        }
        val parser = factory.newPullParser()
        parser.setInput(StringReader(rawXml))

        var inItem = false
        var currentTag = ""
        var title = ""
        var description = ""
        var link = ""
        var guid = ""
        var pubDate = ""

        var eventType = parser.eventType
        while (eventType != XmlPullParser.END_DOCUMENT) {
            when (eventType) {
                XmlPullParser.START_TAG -> {
                    currentTag = parser.name.orEmpty().lowercase(Locale.US)
                    if (currentTag == "item") {
                        inItem = true
                        title = ""
                        description = ""
                        link = ""
                        guid = ""
                        pubDate = ""
                    }
                }
                XmlPullParser.TEXT -> {
                    if (inItem) {
                        val txt = parser.text.orEmpty()
                        when (currentTag) {
                            "title" -> title += txt
                            "description" -> description += txt
                            "link" -> link += txt
                            "guid" -> guid += txt
                            "pubdate" -> pubDate += txt
                        }
                    }
                }
                XmlPullParser.END_TAG -> {
                    val endTag = parser.name.orEmpty().lowercase(Locale.US)
                    if (endTag == "item" && inItem) {
                        inItem = false
                        val effectiveTitle = title.trim().ifBlank { description.lineSequence().firstOrNull().orEmpty().trim() }
                        if (effectiveTitle.isNotBlank() && !isExpired(effectiveTitle, "")) {
                            val extractedUrl = httpsUrlPattern.find(description)?.value
                                ?: link.trim().takeIf { it.startsWith("https://") }.orEmpty()
                            val postIdSeed = guid.trim().ifBlank { effectiveTitle }.hashCode().toUInt().toString(16)
                            val offer = buildOfferFromCommunityPost(
                                postId = "fgfbsky:$postIdSeed",
                                rawTitle = effectiveTitle,
                                rawBody = description.trim(),
                                rawFlair = "",
                                candidateUrl = extractedUrl,
                                imageUrl = "",
                                publishedMs = parseRssDate(pubDate.trim()) ?: nowMs,
                                sourceLabel = "r/FGF Mirror"
                            )
                            if (offer != null) results.add(offer)
                        }
                    }
                    currentTag = ""
                }
            }
            eventType = parser.next()
        }

        return results.distinctBy { it.id }
    }

    private fun buildOfferFromCommunityPost(
        postId: String,
        rawTitle: String,
        rawBody: String,
        rawFlair: String,
        candidateUrl: String,
        imageUrl: String,
        publishedMs: Long,
        sourceLabel: String
    ): FreeGameOffer? {
        val match = titlePattern.find(rawTitle) ?: return null
        val platformText = match.groupValues[1].trim()
        val categoryText = match.groupValues[2].trim()
        val gameTitle = match.groupValues[3].trim()

        if (gameTitle.isBlank()) return null

        val catLower = categoryText.lowercase(Locale.US)
        val category = when {
            catLower == "game" || catLower == "games" || catLower.contains("free to keep") -> OfferCategory.GAME
            catLower.contains("alpha") || catLower.contains("beta") -> OfferCategory.BETA
            else -> OfferCategory.LOOT
        }

        val safeUrl = candidateUrl.takeIf { it.startsWith("https://") }
            ?: httpsUrlPattern.find(rawBody)?.value
            ?: return null

        val store = detectStore(platformText, safeUrl)
        val tags = TagExtractor.extract("$rawTitle $rawFlair $rawBody").toMutableSet()
        if (safeUrl.contains("gleam.io", ignoreCase = true) || rawBody.contains("gleam", ignoreCase = true)) {
            tags.add("gleam-task")
        }
        if (rawTitle.contains("PSA", ignoreCase = true) || rawFlair.contains("PSA", ignoreCase = true)) {
            return null
        }

        val description = buildString {
            append("Community-verified free drop on ${store.displayName} ($platformText).")
            if (rawFlair.isNotBlank()) append(" Note: $rawFlair.")
        }

        return FreeGameOffer(
            id = postId,
            title = gameTitle,
            store = store,
            description = description,
            instructions = "1. Review the post notes carefully before claiming.\n2. Open the link in the claim browser and sign in to ${store.displayName}.\n3. Tap Mark Claimed when added to your library.",
            imageUrl = imageUrl,
            claimUrl = safeUrl,
            originalPriceText = "FREE",
            originalPriceUsd = 0.0,
            startTimestampMs = publishedMs,
            endTimestampMs = null,
            platformsLabel = platformText,
            category = category,
            availability = OfferAvailability.ACTIVE,
            source = sourceLabel,
            tags = tags.toList().sorted()
        )
    }

    private fun isExpired(title: String, flair: String): Boolean {
        val hay = "$title $flair".lowercase(Locale.US)
        return hay.contains("expired") || hay.contains("ended") || hay.contains("out of keys") || hay.contains("restocked?")
    }

    private fun detectStore(platformText: String, url: String): StoreType {
        val hay = "$platformText $url".lowercase(Locale.US)
        return when {
            hay.contains("epic") || hay.contains("epicgames.com") -> StoreType.EPIC
            hay.contains("humble") || hay.contains("humblebundle.com") -> StoreType.HUMBLE
            hay.contains("itch.io") || hay.contains("itchio") || hay.contains("itch ") -> StoreType.ITCHIO
            hay.contains("steam") || hay.contains("steampowered.com") -> StoreType.STEAM
            hay.contains("gog") || hay.contains("gog.com") -> StoreType.GOG
            hay.contains("indiegala") -> StoreType.INDIEGALA
            hay.contains("prime") || hay.contains("amazon") -> StoreType.PRIME
            else -> StoreType.OTHER
        }
    }

    private fun parseRssDate(raw: String): Long? {
        if (raw.isBlank()) return null
        return runCatching {
            val sdf = SimpleDateFormat("EEE, dd MMM yyyy HH:mm:ss Z", Locale.US)
            sdf.parse(raw)?.time
        }.getOrNull()
    }
}

object TagExtractor {
    fun extract(rawText: String): List<String> {
        val hay = rawText.lowercase(Locale.US)
        val tags = mutableSetOf<String>()
        if (hay.contains("vr only") || hay.contains("virtual reality") || hay.contains("steamvr") || Regex("\\bvr\\b").containsMatchIn(hay)) {
            tags.add("vr-only")
        }
        if (hay.contains("early access")) tags.add("early-access")
        if (hay.contains("gleam") || hay.contains("sweepstake") || hay.contains("raffle") || hay.contains("social task") || hay.contains("discord")) {
            tags.add("gleam-task")
        }
        if (hay.contains("horror") || hay.contains("survival horror") || hay.contains("thriller")) {
            tags.add("horror")
        }
        if (hay.contains("anime") || hay.contains("visual novel") || hay.contains("jrpg")) {
            tags.add("anime")
        }
        if (hay.contains("itch.io") || hay.contains("itchio")) tags.add("itchio")
        if (hay.contains("humble")) tags.add("humble")
        if (hay.contains("indie")) tags.add("indie")
        return tags.toList().sorted()
    }
}
