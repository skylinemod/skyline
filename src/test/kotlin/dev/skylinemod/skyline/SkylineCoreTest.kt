package dev.skylinemod.skyline

import dev.skylinemod.skyline.api.AhSniperAlertEvent
import dev.skylinemod.skyline.economy.MarketCache
import dev.skylinemod.skyline.economy.MarketPoller
import dev.skylinemod.skyline.economy.ah.AhProfitCalculator
import dev.skylinemod.skyline.economy.bz.BazaarAnalyzer
import dev.skylinemod.skyline.economy.bz.ManipulationLevel
import dev.skylinemod.skyline.economy.scam.ScammerRegistry
import dev.skylinemod.skyline.net.EndpointCategory
import dev.skylinemod.skyline.net.NetworkGate
import dev.skylinemod.skyline.net.OfflineMode
import dev.skylinemod.skyline.net.OfflineModeException
import dev.skylinemod.skyline.net.SkylineHttpClient
import dev.skylinemod.skyline.ui.theme.ThemeRegistry
import net.minecraft.network.chat.Component
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNotNull
import kotlin.test.assertTrue

class SkylineCoreTest {

    @AfterTest
    fun reset() {
        NetworkGate.mode = OfflineMode.ONLINE
        ThemeRegistry.select("obsidian-flat")
        ScammerRegistry.clear()
    }

    @Test
    fun `offline mode blocks Skyline backend while allowing market APIs in LOCAL ONLY`() {
        NetworkGate.mode = OfflineMode.SKYLINE_SERVERS_OFFLINE
        assertFalse(NetworkGate.isAllowed(EndpointCategory.SKYLINE_BACKEND))
        assertTrue(NetworkGate.isAllowed(EndpointCategory.MARKET_DATA_API))

        val res = SkylineHttpClient.getString("https://example.invalid/v1/scammers.json", EndpointCategory.SKYLINE_BACKEND)
        assertTrue(res.isFailure)
        assertTrue(res.exceptionOrNull() is OfflineModeException)
    }

    @Test
    fun `strict full offline mode blocks all outbound categories`() {
        NetworkGate.mode = OfflineMode.STRICT_FULL_OFFLINE
        for (cat in EndpointCategory.entries) {
            assertFalse(NetworkGate.isAllowed(cat))
        }
    }

    @Test
    fun `theme registry defaults to Obsidian Flat and cycles all 6 presets`() {
        assertEquals("obsidian-flat", ThemeRegistry.active.id)
        assertEquals(6, ThemeRegistry.presets.size)
        val next = ThemeRegistry.cycleNext()
        assertEquals("matte-carbon", next.id)
    }

    @Test
    fun `scammer registry parses community JSON, highlights chat, and respects OfflineMode`() {
        val sampleJson = """
            {
              "success": true,
              "count": 1,
              "blacklists": {
                "f78a7187bc594955ba0aa0f1ae9af93a": {
                  "uuid": "f78a7187-bc59-4955-ba0a-a0f1ae9af93a",
                  "name": "EvilScammer",
                  "reason": "Collateral scam",
                  "severity": "HIGH",
                  "source": "skyline-official"
                }
              }
            }
        """.trimIndent()

        val added = ScammerRegistry.parseCommunityJson(sampleJson, "skyline-official")
        assertEquals(1, added)
        assertNotNull(ScammerRegistry.findByUuid("f78a7187bc594955ba0aa0f1ae9af93a"))
        assertNotNull(ScammerRegistry.findByIgn("evilscammer"))

        val highlighted = ScammerRegistry.highlightIfScammerPresent(Component.literal("EvilScammer: trading hyperion"))
        assertNotNull(highlighted)
        assertTrue(highlighted.string.contains("[SCAMMER: EvilScammer]"))

        NetworkGate.mode = OfflineMode.SKYLINE_SERVERS_OFFLINE
        val reportRes = ScammerRegistry.submitReport(
            "https://scammers.example.invalid",
            "f78a7187bc594955ba0aa0f1ae9af93a",
            "EvilScammer",
            "Item swap"
        )
        assertTrue(reportRes.isFailure)
        assertTrue(reportRes.exceptionOrNull() is OfflineModeException)
    }

    @Test
    fun `bazaar analyzer flags manipulated low-volume spread spikes`() {
        val manipulated = BazaarAnalyzer.analyzeProduct(
            productId = "FACTION_RABBIT_WALKER",
            buyPrice = 829_510.6,
            sellPrice = 100_000.0,
            buyVolume = 15.0,
            movedWeekly = 42.0,
            baseline7d = 120_000.0
        )
        assertEquals(ManipulationLevel.MANIPULATED, manipulated.level)
        assertTrue(manipulated.spreadPct > 85.0)

        val healthy = BazaarAnalyzer.analyzeProduct(
            productId = "ENCHANTED_DIAMOND",
            buyPrice = 1_280.0,
            sellPrice = 1_260.0,
            buyVolume = 50_000.0,
            movedWeekly = 1_400_000.0,
            baseline7d = 1_270.0
        )
        assertEquals(ManipulationLevel.NORMAL, healthy.level)
    }

    @Test
    fun `ah profit calculator applies exact tax tiers and emits sniper event`() {
        SkylineRegistry.initialize()
        var received: AhSniperAlertEvent? = null
        SkylineRegistry.eventBus().subscribe(AhSniperAlertEvent::class.java) { received = it }

        val eval = AhProfitCalculator.evaluateBin(
            auctionUuid = "abc123",
            itemId = "HYPERION",
            itemName = "§dHeroic Hyperion",
            buyPrice = 400_000_000L,
            secondLowestBin = 1_450_000_000L,
            threeDayAvgLbin = 1_400_000_000L,
            emitEvent = true
        )

        assertTrue(eval.isProfitable)
        assertEquals(14_000_000L, eval.listingFee)
        assertEquals(35_000_000L, eval.claimTax)
        assertEquals(951_000_000L, eval.netProfit)
        assertNotNull(received)
        assertEquals("abc123", received?.auctionUuid)
    }

    @Test
    fun `market poller extracts cheapest BIN vs 2nd lowest BIN and emits alert`() {
        SkylineRegistry.initialize()
        MarketCache.lastAuctionUpdated = 0L
        MarketCache.recentAhSnipes.clear()

        val samplePage = """
            {
              "success": true,
              "lastUpdated": 1797024100000,
              "auctions": [
                { "uuid": "cheap1", "bin": true, "item_name": "§dHyperion", "starting_bid": 400000000 },
                { "uuid": "norm2",  "bin": true, "item_name": "§dHyperion", "starting_bid": 1400000000 }
              ]
            }
        """.trimIndent()

        val hits = MarketPoller.processAuctionPageJson(samplePage, emitEvents = true)
        assertEquals(1, hits.size)
        assertEquals("cheap1", hits[0].auctionUuid)
        assertTrue(hits[0].netProfit > 900_000_000L)
    }
}
