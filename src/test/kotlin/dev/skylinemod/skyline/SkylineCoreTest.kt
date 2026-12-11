package dev.skylinemod.skyline

import dev.skylinemod.skyline.net.EndpointCategory
import dev.skylinemod.skyline.net.NetworkGate
import dev.skylinemod.skyline.net.OfflineMode
import dev.skylinemod.skyline.net.OfflineModeException
import dev.skylinemod.skyline.net.SkylineHttpClient
import dev.skylinemod.skyline.ui.theme.ThemeRegistry
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertTrue

class SkylineCoreTest {

    @AfterTest
    fun reset() {
        NetworkGate.mode = OfflineMode.ONLINE
        ThemeRegistry.select("obsidian-flat")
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
}
