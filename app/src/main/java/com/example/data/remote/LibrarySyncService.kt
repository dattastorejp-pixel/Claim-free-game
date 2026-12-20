package com.example.data.remote

import com.example.model.StoreType
import org.json.JSONArray
import org.json.JSONObject
import org.xmlpull.v1.XmlPullParser
import org.xmlpull.v1.XmlPullParserFactory
import java.io.StringReader
import java.net.URLEncoder
import java.util.Locale

data class OwnedGameEntry(
    val title: String,
    val store: StoreType,
    val externalId: String = "",
    val url: String = ""
)

object LibrarySyncService {

    private val validSteamIdentifier = Regex("^[a-zA-Z0-9_-]{2,64}$")
    private val validSteamId64 = Regex("^\\d{17}$")
    private val validApiKey = Regex("^[a-zA-Z0-9_-]{16,128}$")

    fun extractSteamIdentifier(rawInput: String): String {
        val trimmed = rawInput.trim()
        if (trimmed.isBlank()) return ""
        val afterProfiles = Regex("steamcommunity\\.com/profiles/(\\d{17})", RegexOption.IGNORE_CASE)
            .find(trimmed)?.groupValues?.get(1)
        if (!afterProfiles.isNullOrBlank()) return afterProfiles

        val afterId = Regex("steamcommunity\\.com/id/([a-zA-Z0-9_-]{2,64})", RegexOption.IGNORE_CASE)
            .find(trimmed)?.groupValues?.get(1)
        if (!afterId.isNullOrBlank()) return afterId

        return trimmed.trim('/').takeIf { validSteamIdentifier.matches(it) }.orEmpty()
    }

    fun isValidApiKey(raw: String): Boolean = validApiKey.matches(raw.trim())

    /**
     * Fetches owned Steam games using either:
     * 1. Official Steam Web API (`IPlayerService/GetOwnedGames/v1`) when both SteamID64 and API key are provided.
     * 2. Public Steam Community XML games feed for public profiles (no API key required).
     */
    fun fetchSteamLibrary(
        rawSteamInput: String,
        rawApiKey: String = ""
    ): List<OwnedGameEntry> {
        val identifier = extractSteamIdentifier(rawSteamInput)
        require(identifier.isNotBlank()) { "Enter a valid SteamID64, vanity name, or Steam profile URL." }

        val cleanKey = rawApiKey.trim()
        if (cleanKey.isNotEmpty() && validSteamId64.matches(identifier)) {
            require(isValidApiKey(cleanKey)) { "Steam Web API key format looks invalid." }
            val apiUrl = "https://api.steampowered.com/IPlayerService/GetOwnedGames/v1/" +
                "?key=${URLEncoder.encode(cleanKey, "UTF-8")}" +
                "&steamid=${URLEncoder.encode(identifier, "UTF-8")}" +
                "&include_appinfo=1&include_played_free_games=1&format=json"
            val json = StoreApiClient.getJson(apiUrl)
            return parseSteamWebApiJson(json)
        }

        // Public Steam profile XML fallback (works without API key when Game Details are public)
        val xmlUrl = if (validSteamId64.matches(identifier)) {
            "https://steamcommunity.com/profiles/$identifier/games?tab=all&xml=1"
        } else {
            "https://steamcommunity.com/id/$identifier/games?tab=all&xml=1"
        }
        val xml = StoreApiClient.getXml(xmlUrl)
        return parseSteamGamesXml(xml)
    }

    /**
     * Fetches owned itch.io games using the user's personal API key sent via Bearer header.
     */
    fun fetchItchIoLibrary(rawApiKey: String): List<OwnedGameEntry> {
        val cleanKey = rawApiKey.trim()
        require(isValidApiKey(cleanKey)) { "Enter a valid itch.io API key from itch.io/user/settings/api-keys." }

        val allEntries = mutableListOf<OwnedGameEntry>()
        val maxPages = 15

        for (page in 1..maxPages) {
            val url = "https://api.itch.io/profile/owned-keys?page=$page"
            val rawJson = StoreApiClient.getJsonWithBearer(url, cleanKey)
            val parsed = parseItchIoOwnedKeysJson(rawJson)
            if (parsed.entries.isEmpty()) break
            allEntries.addAll(parsed.entries)
            if (parsed.entries.size < parsed.perPage) break
        }

        return allEntries.distinctBy { it.title.lowercase(Locale.US) }
    }

    internal fun parseSteamWebApiJson(rawJson: String): List<OwnedGameEntry> {
        val trimmed = rawJson.trim()
        if (!trimmed.startsWith("{")) return emptyList()
        val root = JSONObject(trimmed)
        val response = root.optJSONObject("response") ?: return emptyList()
        val games = response.optJSONArray("games") ?: return emptyList()
        val result = mutableListOf<OwnedGameEntry>()
        for (i in 0 until games.length()) {
            val item = games.optJSONObject(i) ?: continue
            val name = item.optString("name").trim()
            val appId = item.optLong("appid", -1L)
            if (name.isBlank()) continue
            val url = if (appId > 0L) "https://store.steampowered.com/app/$appId/" else ""
            result.add(
                OwnedGameEntry(
                    title = name,
                    store = StoreType.STEAM,
                    externalId = if (appId > 0L) "steam:$appId" else "",
                    url = url
                )
            )
        }
        return result.distinctBy { it.title.lowercase(Locale.US) }
    }

    internal fun parseSteamGamesXml(rawXml: String): List<OwnedGameEntry> {
        val trimmed = rawXml.trim()
        if (!trimmed.contains("<game")) {
            if (trimmed.contains("<error>", ignoreCase = true)) {
                throw IllegalStateException("Steam profile is private or not found. Set Game Details to Public or add a Steam Web API key.")
            }
            return emptyList()
        }

        val factory = XmlPullParserFactory.newInstance().apply { isNamespaceAware = false }
        val parser = factory.newPullParser().apply { setInput(StringReader(trimmed)) }
        val result = mutableListOf<OwnedGameEntry>()

        var inGame = false
        var currentTag = ""
        var appId = ""
        var name = ""
        var event = parser.eventType

        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> {
                    currentTag = parser.name.orEmpty().lowercase(Locale.US)
                    if (currentTag == "game") {
                        inGame = true
                        appId = ""
                        name = ""
                    }
                }
                XmlPullParser.TEXT, XmlPullParser.CDSECT -> {
                    if (inGame) {
                        val txt = parser.text.orEmpty()
                        when (currentTag) {
                            "appid" -> appId += txt
                            "name" -> name += txt
                        }
                    }
                }
                XmlPullParser.END_TAG -> {
                    val tag = parser.name.orEmpty().lowercase(Locale.US)
                    if (tag == "game" && inGame) {
                        val cleanName = name.trim()
                        val cleanId = appId.trim()
                        if (cleanName.isNotBlank()) {
                            result.add(
                                OwnedGameEntry(
                                    title = cleanName,
                                    store = StoreType.STEAM,
                                    externalId = if (cleanId.isNotBlank()) "steam:$cleanId" else "",
                                    url = if (cleanId.isNotBlank()) "https://store.steampowered.com/app/$cleanId/" else ""
                                )
                            )
                        }
                        inGame = false
                    }
                    currentTag = ""
                }
            }
            event = parser.next()
        }

        return result.distinctBy { it.title.lowercase(Locale.US) }
    }

    internal data class ItchPage(val entries: List<OwnedGameEntry>, val perPage: Int)

    internal fun parseItchIoOwnedKeysJson(rawJson: String): ItchPage {
        val trimmed = rawJson.trim()
        if (!trimmed.startsWith("{")) return ItchPage(emptyList(), 50)
        val root = JSONObject(trimmed)
        if (root.has("errors")) {
            throw IllegalStateException("itch.io rejected the API key. Double-check your key in itch.io settings.")
        }
        val perPage = root.optInt("per_page", 50).coerceAtLeast(1)
        val keys = root.optJSONArray("owned_keys") ?: return ItchPage(emptyList(), perPage)
        val result = mutableListOf<OwnedGameEntry>()
        for (i in 0 until keys.length()) {
            val keyObj = keys.optJSONObject(i) ?: continue
            val gameObj = keyObj.optJSONObject("game") ?: continue
            val title = gameObj.optString("title").trim()
            val url = gameObj.optString("url").trim().takeIf { it.startsWith("https://") || it.startsWith("http://") }
                ?.replace("http://", "https://")
                .orEmpty()
            val gameId = gameObj.optLong("id", -1L)
            if (title.isBlank()) continue
            result.add(
                OwnedGameEntry(
                    title = title,
                    store = StoreType.ITCHIO,
                    externalId = if (gameId > 0L) "itch:$gameId" else "",
                    url = url
                )
            )
        }
        return ItchPage(result, perPage)
    }

    /**
     * Parses user-selected CSV or JSON library exports (e.g., Playnite, GOG Galaxy, or custom lists).
     */
    fun parseImportedLibraryFile(rawContent: String, fallbackStore: StoreType = StoreType.OTHER): List<OwnedGameEntry> {
        val trimmed = rawContent.trim()
        if (trimmed.isBlank()) return emptyList()
        return if (trimmed.startsWith("[") || trimmed.startsWith("{")) {
            parseImportedJson(trimmed, fallbackStore)
        } else {
            parseImportedCsv(trimmed, fallbackStore)
        }.distinctBy { "${it.store.id}:${it.title.lowercase(Locale.US)}" }
    }

    private fun parseImportedJson(rawJson: String, fallbackStore: StoreType): List<OwnedGameEntry> {
        val array: JSONArray = if (rawJson.startsWith("[")) {
            JSONArray(rawJson)
        } else {
            val root = JSONObject(rawJson)
            root.optJSONArray("games")
                ?: root.optJSONArray("library")
                ?: root.optJSONArray("owned_keys")
                ?: root.optJSONArray("items")
                ?: JSONArray()
        }

        val results = mutableListOf<OwnedGameEntry>()
        for (i in 0 until array.length()) {
            val elem = array.opt(i)
            when (elem) {
                is String -> {
                    val title = elem.trim()
                    if (title.isNotBlank()) results.add(OwnedGameEntry(title = title, store = fallbackStore))
                }
                is JSONObject -> {
                    val nestedGame = elem.optJSONObject("game")
                    val title = (nestedGame?.optString("title")
                        ?: elem.optString("title").ifBlank { elem.optString("name") })
                        .trim()
                    if (title.isBlank()) continue
                    val storeHint = elem.optString("store")
                        .ifBlank { elem.optString("platform") }
                        .ifBlank { elem.optString("source") }
                    val store = inferStoreFromHint(storeHint, fallbackStore)
                    val url = elem.optString("url").ifBlank { elem.optString("claimUrl") }
                        .takeIf { it.startsWith("https://") }.orEmpty()
                    results.add(OwnedGameEntry(title = title, store = store, url = url))
                }
            }
        }
        return results
    }

    private fun parseImportedCsv(rawCsv: String, fallbackStore: StoreType): List<OwnedGameEntry> {
        val lines = rawCsv.lineSequence().map { it.trim() }.filter { it.isNotBlank() }.toList()
        if (lines.isEmpty()) return emptyList()

        val firstCols = splitCsvLine(lines[0]).map { it.lowercase(Locale.US).trim() }
        val titleCol = firstCols.indexOfFirst { it == "title" || it == "name" || it == "game" }
        val storeCol = firstCols.indexOfFirst { it == "store" || it == "source" || it == "platform" || it == "launcher" }
        val hasHeader = titleCol >= 0

        val startIdx = if (hasHeader) 1 else 0
        val effectiveTitleCol = if (hasHeader) titleCol else 0

        val results = mutableListOf<OwnedGameEntry>()
        for (i in startIdx until lines.size) {
            val cols = splitCsvLine(lines[i])
            val title = cols.getOrNull(effectiveTitleCol)?.trim().orEmpty()
            if (title.isBlank() || title.length > 160) continue
            val storeHint = if (storeCol >= 0) cols.getOrNull(storeCol).orEmpty() else ""
            val store = inferStoreFromHint(storeHint, fallbackStore)
            results.add(OwnedGameEntry(title = title, store = store))
        }
        return results
    }

    private fun splitCsvLine(line: String): List<String> {
        val out = mutableListOf<String>()
        val sb = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val c = line[i]
            when {
                c == '"' && inQuotes && i + 1 < line.length && line[i + 1] == '"' -> {
                    sb.append('"')
                    i++
                }
                c == '"' -> inQuotes = !inQuotes
                c == ',' && !inQuotes -> {
                    out.add(sb.toString())
                    sb.clear()
                }
                else -> sb.append(c)
            }
            i++
        }
        out.add(sb.toString())
        return out
    }

    private fun inferStoreFromHint(hint: String, fallback: StoreType): StoreType {
        val low = hint.lowercase(Locale.US)
        return when {
            low.contains("epic") -> StoreType.EPIC
            low.contains("steam") -> StoreType.STEAM
            low.contains("gog") -> StoreType.GOG
            low.contains("itch") -> StoreType.ITCHIO
            low.contains("humble") -> StoreType.HUMBLE
            low.contains("indiegala") -> StoreType.INDIEGALA
            low.contains("prime") || low.contains("amazon") -> StoreType.PRIME
            else -> fallback
        }
    }
}
