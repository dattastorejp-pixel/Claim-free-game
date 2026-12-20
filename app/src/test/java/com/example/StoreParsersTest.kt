package com.example

import com.example.data.local.CachedGameEntity
import com.example.data.local.ClaimHistoryEntity
import com.example.data.local.GameDao
import com.example.data.local.SettingsStore
import com.example.data.remote.CheapSharkParser
import com.example.data.remote.EpicGamesParser
import com.example.data.remote.FreeGameFindingsParser
import com.example.data.remote.GamerPowerParser
import com.example.data.repository.GamesRepository
import com.example.model.AppSettings
import com.example.model.EndingSoonMode
import com.example.model.FreeGameOffer
import com.example.model.OfferAvailability
import com.example.model.OfferCategory
import com.example.model.StoreRegion
import com.example.model.StoreType
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment

@RunWith(RobolectricTestRunner::class)
class StoreParsersTest {

    private fun fakeRepo(): GamesRepository {
        val dummyDao = object : GameDao {
            override fun observeCachedGames(): Flow<List<CachedGameEntity>> = flowOf(emptyList())
            override suspend fun getCachedGameIds(): List<String> = emptyList()
            override suspend fun upsertGames(games: List<CachedGameEntity>) = Unit
            override suspend fun deleteStaleGames(keepIds: List<String>) = Unit
            override suspend fun deleteCachedGame(id: String) = Unit
            override suspend fun clearAllCachedGames() = Unit
            override fun observeClaimHistory(): Flow<List<ClaimHistoryEntity>> = flowOf(emptyList())
            override suspend fun upsertClaimRecord(record: ClaimHistoryEntity) = Unit
            override suspend fun upsertClaimRecordsIgnore(records: List<ClaimHistoryEntity>) = Unit
            override suspend fun deleteClaimRecord(id: String) = Unit
            override suspend fun clearClaimHistory() = Unit
        }
        return GamesRepository(dummyDao, SettingsStore(RuntimeEnvironment.getApplication()))
    }

    @Test
    fun parsesActiveAndUpcomingEpicOffers() {
        val json = """
        {
          "data": {
            "Catalog": {
              "searchStore": {
                "elements": [
                  {
                    "id": "abc123",
                    "title": "Sample Active Game",
                    "description": "Free this week",
                    "offerType": "BASE_GAME",
                    "catalogNs": {
                      "mappings": [{ "pageType": "productHome", "pageSlug": "sample-active" }]
                    },
                    "price": {
                      "totalPrice": {
                        "originalPrice": 1999,
                        "currencyCode": "USD",
                        "fmtPrice": { "originalPrice": "$19.99" }
                      }
                    },
                    "keyImages": [
                      { "type": "OfferImageWide", "url": "https://cdn.example.com/wide.jpg" }
                    ],
                    "promotions": {
                      "promotionalOffers": [
                        {
                          "promotionalOffers": [
                            {
                              "startDate": "2026-12-17T16:00:00.000Z",
                              "endDate": "2026-12-24T16:00:00.000Z",
                              "discountSetting": { "discountPercentage": 0 }
                            }
                          ]
                        }
                      ]
                    }
                  },
                  {
                    "id": "def456",
                    "title": "Next Week Mystery",
                    "description": "Coming soon",
                    "productSlug": "next-week/home",
                    "price": {
                      "totalPrice": {
                        "originalPrice": 2999,
                        "currencyCode": "USD",
                        "fmtPrice": { "originalPrice": "$29.99" }
                      }
                    },
                    "keyImages": [],
                    "promotions": {
                      "upcomingPromotionalOffers": [
                        {
                          "promotionalOffers": [
                            {
                              "startDate": "2026-12-24T16:00:00.000Z",
                              "endDate": "2026-12-31T16:00:00.000Z",
                              "discountSetting": { "discountPercentage": 0 }
                            }
                          ]
                        }
                      ]
                    }
                  }
                ]
              }
            }
          }
        }
        """.trimIndent()

        val nowMs = EpicGamesParser.parseIsoUtc("2026-12-19T17:00:00Z")!!
        val offers = EpicGamesParser.parseEpicJson(json, StoreRegion.US, nowMs)
        assertEquals(2, offers.size)

        val active = offers.first { it.id == "epic:abc123" }
        assertEquals(OfferAvailability.ACTIVE, active.availability)
        assertEquals(StoreType.EPIC, active.store)
        assertEquals("https://store.epicgames.com/en-US/p/sample-active", active.claimUrl)
        assertEquals(19.99, active.originalPriceUsd, 0.001)
        assertNotNull(active.endTimestampMs)

        val upcoming = offers.first { it.id == "epic:def456" }
        assertEquals(OfferAvailability.UPCOMING, upcoming.availability)
        assertEquals("https://store.epicgames.com/en-US/p/next-week", upcoming.claimUrl)
    }

    @Test
    fun parsesGamerPowerOffersIncludingItchIo() {
        val json = """
        [
          {
            "id": 991,
            "title": "Space Drift (Steam) Giveaway",
            "worth": "$14.99",
            "image": "https://www.gamerpower.com/offers/1/991.jpg",
            "description": "Free to keep on Steam.",
            "instructions": "Click Add to Account.",
            "open_giveaway_url": "https://store.steampowered.com/app/991",
            "published_date": "2026-12-18 12:00:00",
            "type": "Game",
            "platforms": "PC, Steam",
            "end_date": "2026-12-28 23:59:00",
            "status": "Active"
          },
          {
            "id": 993,
            "title": "Pixel Cat (itch.io) Giveaway",
            "worth": "$4.99",
            "image": "https://www.gamerpower.com/offers/1/993.jpg",
            "description": "Indie platformer on itch.io.",
            "instructions": "Claim on itch.io.",
            "open_giveaway_url": "https://dev.itch.io/pixel-cat",
            "published_date": "2026-12-18 12:00:00",
            "type": "Game",
            "platforms": "PC, itch.io, DRM-Free",
            "end_date": "N/A",
            "status": "Active"
          }
        ]
        """.trimIndent()

        val nowMs = EpicGamesParser.parseIsoUtc("2026-12-19T17:00:00Z")!!
        val offers = GamerPowerParser.parseGiveawaysJson(json, nowMs)
        assertEquals(2, offers.size)
        assertTrue(offers.any { it.store == StoreType.STEAM && it.title == "Space Drift" })
        assertTrue(offers.any { it.store == StoreType.ITCHIO && it.title == "Pixel Cat" })
    }

    @Test
    fun parsesCheapSharkFreeDealsAndRatings() {
        val json = """
        [
          {
            "title": "Orbital Colony",
            "dealID": "DEAL_1",
            "storeID": "1",
            "salePrice": "0.00",
            "normalPrice": "19.99",
            "savings": "100.000000",
            "metacriticScore": "82",
            "steamRatingText": "Very Positive",
            "steamRatingPercent": "91",
            "steamRatingCount": "2400",
            "steamAppID": "555123",
            "lastChange": 1766100000,
            "thumb": "https://cdn.example.com/thumb.jpg"
          },
          {
            "title": "Humble Indie Gem",
            "dealID": "DEAL_2",
            "storeID": "11",
            "salePrice": "0.00",
            "normalPrice": "9.99",
            "savings": "100.000000",
            "metacriticScore": "0",
            "steamRatingText": "Mostly Positive",
            "steamRatingPercent": "74",
            "steamRatingCount": "310",
            "steamAppID": null,
            "lastChange": 1766100000,
            "thumb": "https://cdn.example.com/humble.jpg"
          },
          {
            "title": "Permanent Free Game",
            "dealID": "DEAL_3",
            "storeID": "1",
            "salePrice": "0.00",
            "normalPrice": "0.00",
            "savings": "0.00",
            "lastChange": 1766100000
          }
        ]
        """.trimIndent()

        val deals = CheapSharkParser.parseDealsJson(json)
        assertEquals(2, deals.size)
        val steamDeal = deals.first { it.id == "cs:DEAL_1" }
        assertEquals(StoreType.STEAM, steamDeal.store)
        assertEquals(91, steamDeal.steamRatingPercent)
        assertEquals(82, steamDeal.metacriticScore)
        assertEquals("https://store.steampowered.com/app/555123/", steamDeal.claimUrl)

        val humbleDeal = deals.first { it.id == "cs:DEAL_2" }
        assertEquals(StoreType.HUMBLE, humbleDeal.store)
        assertEquals(74, humbleDeal.steamRatingPercent)
    }

    @Test
    fun parsesRedditJsonAndBlueskyRssFallback() {
        val redditJson = """
        {
          "data": {
            "children": [
              {
                "data": {
                  "id": "r1",
                  "title": "[Itch.io] (Game) Neon Runner",
                  "link_flair_text": "",
                  "url": "https://creator.itch.io/neon-runner",
                  "selftext": "Free for 48 hours",
                  "created_utc": 1766100000,
                  "thumbnail": "self"
                }
              },
              {
                "data": {
                  "id": "r2",
                  "title": "[Steam] (Game) Expired One",
                  "link_flair_text": "Expired",
                  "url": "https://store.steampowered.com/app/1",
                  "selftext": "",
                  "created_utc": 1766100000,
                  "thumbnail": "self"
                }
              },
              {
                "data": {
                  "id": "r3",
                  "title": "[Steam] (DLC) Costume Pack",
                  "link_flair_text": "",
                  "url": "https://store.steampowered.com/app/2",
                  "selftext": "Requires base game",
                  "created_utc": 1766100000,
                  "thumbnail": "self"
                }
              }
            ]
          }
        }
        """.trimIndent()

        val redditOffers = FreeGameFindingsParser.parseRedditJson(redditJson)
        assertEquals(2, redditOffers.size)
        assertEquals(StoreType.ITCHIO, redditOffers.first { it.id == "fgf:r1" }.store)
        assertEquals(OfferCategory.GAME, redditOffers.first { it.id == "fgf:r1" }.category)
        assertEquals(OfferCategory.LOOT, redditOffers.first { it.id == "fgf:r3" }.category)

        val rssXml = """
        <rss version="2.0">
          <channel>
            <item>
              <title>[Humble] (Game) Forest Echo</title>
              <description>Claim on https://www.humblebundle.com/store/forest-echo</description>
              <link>https://bsky.app/profile/freegamefindings.bsky.social/post/123</link>
              <guid>at://did:plc:abc/123</guid>
              <pubDate>Sat, 19 Dec 2026 12:00:00 +0000</pubDate>
            </item>
          </channel>
        </rss>
        """.trimIndent()

        val rssOffers = FreeGameFindingsParser.parseBlueskyRss(rssXml)
        assertEquals(1, rssOffers.size)
        assertEquals(StoreType.HUMBLE, rssOffers[0].store)
        assertEquals("https://www.humblebundle.com/store/forest-echo", rssOffers[0].claimUrl)
    }

    @Test
    fun enrichesRatingsAppliesSmartFiltersAndDetectsEndingSoon() {
        val repo = fakeRepo()
        val nowMs = 1_700_000_000_000L
        val fiveHoursMs = 5L * 60L * 60L * 1000L
        val twentyHoursMs = 20L * 60L * 60L * 1000L

        val gpOffer = FreeGameOffer(
            id = "gp:1",
            title = "Orbital Colony",
            store = StoreType.STEAM,
            description = "Space strategy game",
            instructions = "",
            imageUrl = "https://img.example.com/1.jpg",
            claimUrl = "https://store.steampowered.com/app/1/",
            originalPriceText = "$19.99",
            originalPriceUsd = 19.99,
            startTimestampMs = nowMs - 1000L,
            endTimestampMs = nowMs + fiveHoursMs,
            platformsLabel = "PC, Steam",
            category = OfferCategory.GAME,
            availability = OfferAvailability.ACTIVE,
            source = "GamerPower"
        )
        val csOffer = gpOffer.copy(
            id = "cs:DEAL_1",
            source = "CheapShark",
            steamRatingPercent = 88,
            steamRatingText = "Very Positive",
            metacriticScore = 80,
            tags = listOf("indie")
        )
        val vrOffer = gpOffer.copy(
            id = "epic:vr1",
            title = "VR Dungeon",
            store = StoreType.EPIC,
            endTimestampMs = nowMs + twentyHoursMs,
            steamRatingPercent = -1,
            tags = listOf("vr-only")
        )

        val merged = repo.mergeAndEnrichOffers(
            epicOffers = listOf(vrOffer),
            gamerPowerOffers = listOf(gpOffer),
            cheapSharkOffers = listOf(csOffer),
            fgfOffers = emptyList(),
            nowMs = nowMs
        )
        assertEquals(2, merged.size)
        val enriched = merged.first { it.id == "gp:1" }
        assertEquals(88, enriched.steamRatingPercent)
        assertEquals(80, enriched.metacriticScore)

        val filterSettings = AppSettings(
            minReviewScore = 70,
            includeUnratedOffers = true,
            excludedTags = setOf("vr-only"),
            endingSoonAlertsEnabled = true,
            endingSoonMode = EndingSoonMode.BOTH_24H_6H
        )
        assertTrue(repo.matchesSmartFilters(enriched, filterSettings))
        assertFalse(repo.matchesSmartFilters(merged.first { it.id == "epic:vr1" }, filterSettings))

        val candidates = repo.findEndingSoonCandidates(
            offers = merged,
            settings = filterSettings,
            alreadyNotifiedKeys = emptySet(),
            nowMs = nowMs
        )
        assertEquals(1, candidates.size)
        assertEquals("gp:1:6h", candidates[0].dedupKey)

        // Already notified at 6h stage -> suppressed!
        val suppressed = repo.findEndingSoonCandidates(
            offers = merged,
            settings = filterSettings,
            alreadyNotifiedKeys = setOf("gp:1:6h"),
            nowMs = nowMs
        )
        assertTrue(suppressed.isEmpty())
    }

    @Test
    fun parsesSteamDemosStrictlyAbove80AndIsolatesFromGiveaways() {
        val sampleJson = """
        {
          "success": 1,
          "results_html": "<a href=\"https://store.steampowered.com/app/101/Alpha/\" data-ds-appid=\"101\" class=\"search_result_row\"><div class=\"col search_capsule\"><img src=\"https://cdn.example.com/101.jpg\"></div><div class=\"col search_name\"><span class=\"title\">Alpha Demo &amp; Knuckles</span><p><span class=\"platform_img win\"></span><span class=\"platform_img linux\"></span></p></div><div class=\"col search_released\">Dec 10, 2026</div><div class=\"col search_reviewscore\"><span class=\"search_review_summary positive\" data-tooltip-html=\"Overwhelmingly Positive&lt;br&gt;95% of the 1,240 user reviews for this game are positive.\"></span></div></a><a href=\"https://store.steampowered.com/app/102/Edge/\" data-ds-appid=\"102\" class=\"search_result_row\"><div class=\"col search_name\"><span class=\"title\">Exactly Eighty Demo</span></div><div class=\"col search_reviewscore\"><span class=\"search_review_summary positive\" data-tooltip-html=\"Very Positive&lt;br&gt;80% of the 500 user reviews for this game are positive.\"></span></div></a><a href=\"https://store.steampowered.com/app/103/Pass/\" data-ds-appid=\"103\" class=\"search_result_row\"><div class=\"col search_name\"><span class=\"title\">Eighty One Demo</span></div><div class=\"col search_reviewscore\"><span class=\"search_review_summary positive\" data-tooltip-html=\"Very Positive&lt;br&gt;81% of the 320 user reviews for this game are positive.\"></span></div></a>"
        }
        """.trimIndent()

        val demos = com.example.data.remote.SteamDemosParser.parseSearchResponse(sampleJson)
        assertEquals(2, demos.size)
        assertEquals("Alpha Demo & Knuckles", demos[0].title)
        assertEquals(95, demos[0].steamRatingPercent)
        assertEquals(1240, demos[0].steamRatingCount)
        assertEquals(OfferCategory.DEMO, demos[0].category)
        assertEquals("PC • Windows / Linux", demos[0].platformsLabel)
        assertEquals("Eighty One Demo", demos[1].title)
        assertEquals(81, demos[1].steamRatingPercent)
        assertFalse(demos.any { it.title == "Exactly Eighty Demo" })

        val repo = fakeRepo()
        val settings = AppSettings(gamesOnlyFilter = true)
        assertFalse(repo.matchesSmartFilters(demos[0], settings, allowDemos = false))
        assertTrue(repo.matchesSmartFilters(demos[0], settings, allowDemos = true))
    }

    @Test
    fun parsesSteamItchAndImportedLibraries() {
        val svc = com.example.data.remote.LibrarySyncService
        assertEquals("76561198012345678", svc.extractSteamIdentifier("https://steamcommunity.com/profiles/76561198012345678/"))
        assertEquals("coolgamer", svc.extractSteamIdentifier("https://steamcommunity.com/id/coolgamer"))
        assertEquals("", svc.extractSteamIdentifier("../bad/path"))

        val steamXml = """
            <gamesList>
              <games>
                <game><appID>620</appID><name><![CDATA[Portal 2]]></name></game>
                <game><appID>220</appID><name>Half-Life 2</name></game>
              </games>
            </gamesList>
        """.trimIndent()
        val xmlGames = svc.parseSteamGamesXml(steamXml)
        assertEquals(2, xmlGames.size)
        assertEquals("Portal 2", xmlGames[0].title)
        assertEquals(StoreType.STEAM, xmlGames[0].store)

        val steamJson = """{"response":{"games":[{"appid":440,"name":"Team Fortress 2"}]}}"""
        val apiGames = svc.parseSteamWebApiJson(steamJson)
        assertEquals(1, apiGames.size)
        assertEquals("Team Fortress 2", apiGames[0].title)

        val itchJson = """{"page":1,"per_page":50,"owned_keys":[{"id":1,"game":{"id":99,"title":"Celeste","url":"https://mattmakesgames.itch.io/celeste"}}]}"""
        val itchPage = svc.parseItchIoOwnedKeysJson(itchJson)
        assertEquals(1, itchPage.entries.size)
        assertEquals("Celeste", itchPage.entries[0].title)
        assertEquals(StoreType.ITCHIO, itchPage.entries[0].store)

        val csv = "Title,Store\n\"Hollow Knight\",Steam\nControl,Epic"
        val importedCsv = svc.parseImportedLibraryFile(csv)
        assertEquals(2, importedCsv.size)
        assertEquals(StoreType.STEAM, importedCsv[0].store)
        assertEquals(StoreType.EPIC, importedCsv[1].store)

        val jsonImport = """{"games":[{"name":"Witcher 3","platform":"GOG"}]}"""
        val importedJson = svc.parseImportedLibraryFile(jsonImport)
        assertEquals(1, importedJson.size)
        assertEquals(StoreType.GOG, importedJson[0].store)
    }

    @Test
    fun detectsAndSanitizesStoreUsernames() {
        val det = com.example.ui.util.StoreUsernameDetector
        assertEquals(StoreType.EPIC, det.detectAccountStore("store.epicgames.com"))
        assertEquals(StoreType.STEAM, det.detectAccountStore("steamcommunity.com"))
        assertEquals(StoreType.GOG, det.detectAccountStore("www.gog.com"))
        assertEquals(StoreType.ITCHIO, det.detectAccountStore("itch.io"))
        assertEquals(StoreType.HUMBLE, det.detectAccountStore("www.humblebundle.com"))
        assertEquals(StoreType.INDIEGALA, det.detectAccountStore("freebies.indiegala.com"))
        assertEquals(StoreType.PRIME, det.detectAccountStore("gaming.amazon.com"))
        assertEquals(null, det.detectAccountStore("accounts.google.com"))

        assertEquals("NeonPlayer99", det.decodeJsStringResult("\"NeonPlayer99\""))
        assertEquals("Alex", det.decodeJsStringResult("\"Hello, Alex\""))
        assertEquals(null, det.sanitizeDetectedUsername("Sign In"))
        assertEquals(null, det.sanitizeDetectedUsername("Hello, sign in"))
        assertEquals(null, det.sanitizeDetectedUsername("Epic Games Store"))
        assertEquals(null, det.decodeJsStringResult("null"))

        val settings = AppSettings(storeUsernames = mapOf(StoreType.STEAM to "ValveFan"))
        assertEquals("ValveFan", settings.accountLabelFor(StoreType.STEAM))
        assertEquals("Epic Games Store", settings.accountLabelFor(StoreType.EPIC))
    }
}
