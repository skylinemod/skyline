package dev.skylinemod.skyline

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
}
