package com.example.data.remote

import com.example.model.FreeGameOffer
import com.example.model.OfferAvailability
import com.example.model.OfferCategory
import com.example.model.StoreRegion
import com.example.model.StoreType
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Locale
import java.util.TimeZone

object EpicGamesParser {

    private const val BASE_ENDPOINT = "https://store-site-backend-static-ipv4.ak.epicgames.com/freeGamesPromotions"

    fun fetchEpicOffers(region: StoreRegion, nowMs: Long = System.currentTimeMillis()): List<FreeGameOffer> {
        val url = "$BASE_ENDPOINT?locale=${region.locale}&country=${region.code}&allowCountries=${region.code}"
        val raw = StoreApiClient.getJson(url)
        return parseEpicJson(raw, region, nowMs)
    }

    internal fun parseEpicJson(rawJson: String, region: StoreRegion, nowMs: Long): List<FreeGameOffer> {
        val root = JSONObject(rawJson)
        val elements = root
            .optJSONObject("data")
            ?.optJSONObject("Catalog")
            ?.optJSONObject("searchStore")
            ?.optJSONArray("elements") ?: return emptyList()

        val results = mutableListOf<FreeGameOffer>()

        for (i in 0 until elements.length()) {
            val item = elements.optJSONObject(i) ?: continue
            val title = item.optString("title").trim()
            if (title.isBlank()) continue

            val promotions = item.optJSONObject("promotions") ?: continue
            val activeOffer = findZeroPriceOffer(promotions.optJSONArray("promotionalOffers"))
            val upcomingOffer = findZeroPriceOffer(promotions.optJSONArray("upcomingPromotionalOffers"))

            val availability: OfferAvailability
            val startMs: Long?
            val endMs: Long?

            when {
                activeOffer != null -> {
                    val s = parseIsoUtc(activeOffer.optString("startDate"))
                    val e = parseIsoUtc(activeOffer.optString("endDate"))
                    if (e != null && e <= nowMs) continue
                    availability = if (s != null && s > nowMs) OfferAvailability.UPCOMING else OfferAvailability.ACTIVE
                    startMs = s
                    endMs = e
                }
                upcomingOffer != null -> {
                    val s = parseIsoUtc(upcomingOffer.optString("startDate"))
                    val e = parseIsoUtc(upcomingOffer.optString("endDate"))
                    if (e != null && e <= nowMs) continue
                    availability = OfferAvailability.UPCOMING
                    startMs = s
                    endMs = e
                }
                else -> continue
            }

            val priceObj = item.optJSONObject("price")?.optJSONObject("totalPrice")
            val originalFmt = priceObj?.optJSONObject("fmtPrice")?.optString("originalPrice")
                ?.takeIf { it.isNotBlank() && it != "0" }
                ?: ""
            val originalCents = priceObj?.optInt("originalPrice", 0) ?: 0
            val currencyCode = priceObj?.optString("currencyCode", "USD").orEmpty()
            val originalUsd = if (originalCents > 0) originalCents / 100.0 else parsePriceDouble(originalFmt)
            val priceText = when {
                originalFmt.isNotBlank() -> originalFmt
                originalCents > 0 && currencyCode.equals("USD", true) -> String.format(Locale.US, "$%.2f", originalUsd)
                originalCents > 0 -> String.format(Locale.US, "%.2f %s", originalUsd, currencyCode)
                else -> "FREE"
            }

            val imageUrl = pickBestImage(item.optJSONArray("keyImages"))
            val slug = extractSlug(item)
            val isBundle = item.optString("offerType").equals("BUNDLE", ignoreCase = true)
            val claimUrl = if (slug.isNotBlank()) {
                val pathType = if (isBundle) "bundles" else "p"
                "https://store.epicgames.com/${region.locale}/$pathType/$slug"
            } else {
                "https://store.epicgames.com/${region.locale}/free-games"
            }

            val idBase = item.optString("id").ifBlank { slug.ifBlank { title.lowercase(Locale.US) } }
            val description = item.optString("description").trim()
                .ifBlank { "Weekly free promotional title from the Epic Games Store." }
            val category = detectCategory(item)

            results.add(
                FreeGameOffer(
                    id = "epic:$idBase",
                    title = title,
                    store = StoreType.EPIC,
                    description = description,
                    instructions = "1. Sign in to your Epic Games account in the claim browser.\n2. Tap Get and complete the $0.00 checkout.\n3. Return and tap Mark Claimed to log it in your vault.",
                    imageUrl = imageUrl,
                    claimUrl = claimUrl,
                    originalPriceText = priceText,
                    originalPriceUsd = originalUsd,
                    startTimestampMs = startMs,
                    endTimestampMs = endMs,
                    platformsLabel = "PC • Epic Games Store",
                    category = category,
                    availability = availability,
                    source = "Epic Official Feed"
                )
            )
        }

        return results.distinctBy { it.id }
    }

    private fun findZeroPriceOffer(offerGroups: JSONArray?): JSONObject? {
        if (offerGroups == null) return null
        for (g in 0 until offerGroups.length()) {
            val group = offerGroups.optJSONObject(g) ?: continue
            val innerOffers = group.optJSONArray("promotionalOffers") ?: continue
            for (o in 0 until innerOffers.length()) {
                val offer = innerOffers.optJSONObject(o) ?: continue
                val discount = offer.optJSONObject("discountSetting")
                val discountPercentage = discount?.optInt("discountPercentage", -1) ?: -1
                if (discountPercentage == 0) {
                    return offer
                }
            }
        }
        return null
    }

    private fun pickBestImage(images: JSONArray?): String {
        if (images == null) return ""
        val preferredTypes = listOf("OfferImageWide", "DieselStoreFrontWide", "VaultClosed", "Thumbnail", "OfferImageTall")
        val map = mutableMapOf<String, String>()
        for (i in 0 until images.length()) {
            val obj = images.optJSONObject(i) ?: continue
            val type = obj.optString("type")
            val url = obj.optString("url")
            if (url.startsWith("https://")) {
                map[type] = url
            }
        }
        for (type in preferredTypes) {
            map[type]?.let { return it }
        }
        return map.values.firstOrNull().orEmpty()
    }

    private fun extractSlug(item: JSONObject): String {
        val mappings = item.optJSONObject("catalogNs")?.optJSONArray("mappings")
        if (mappings != null) {
            for (i in 0 until mappings.length()) {
                val m = mappings.optJSONObject(i) ?: continue
                if (m.optString("pageType") == "productHome") {
                    val slug = m.optString("pageSlug").trim()
                    if (slug.isNotBlank()) return slug
                }
            }
        }
        val productSlug = item.optString("productSlug").trim()
        if (productSlug.isNotBlank() && productSlug != "[]") {
            return productSlug.substringBefore("/home")
        }
        val urlSlug = item.optString("urlSlug").trim()
        if (urlSlug.isNotBlank() && urlSlug != "[]") return urlSlug
        return ""
    }

    private fun detectCategory(item: JSONObject): OfferCategory {
        val offerType = item.optString("offerType").uppercase(Locale.US)
        if (offerType.contains("DLC") || offerType.contains("ADD_ON")) return OfferCategory.LOOT
        val categories = item.optJSONArray("categories")
        if (categories != null) {
            for (i in 0 until categories.length()) {
                val path = categories.optJSONObject(i)?.optString("path").orEmpty()
                if (path == "addons") return OfferCategory.LOOT
            }
        }
        return OfferCategory.GAME
    }

    internal fun parseIsoUtc(raw: String): Long? {
        if (raw.isBlank()) return null
        val normalized = raw
            .replace(Regex("\\.\\d+Z$"), "Z")
            .trim()
        return runCatching {
            val sdf = SimpleDateFormat("yyyy-MM-dd'T'HH:mm:ss'Z'", Locale.US)
            sdf.timeZone = TimeZone.getTimeZone("UTC")
            sdf.parse(normalized)?.time
        }.getOrNull()
    }

    internal fun parsePriceDouble(text: String): Double {
        val cleaned = text.replace(Regex("[^0-9.,]"), "").replace(",", ".")
        return cleaned.toDoubleOrNull() ?: 0.0
    }
}
