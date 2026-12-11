package dev.skylinemod.skyline.ui

import dev.skylinemod.skyline.SkylineRegistry
import dev.skylinemod.skyline.economy.MarketCache
import dev.skylinemod.skyline.ui.theme.ThemeRegistry
import net.minecraft.client.DeltaTracker
import net.minecraft.client.Minecraft
import net.minecraft.client.gui.GuiGraphicsExtractor

object SkylineHudRenderer {

    fun render(g: GuiGraphicsExtractor, @Suppress("UNUSED_PARAMETER") delta: DeltaTracker) {
        val mc = Minecraft.getInstance()
        if (mc.player == null) return

        val t = ThemeRegistry.active
        val font = mc.font

        for (w in SkylineRegistry.hudWidgets) {
            val modEnabled = SkylineRegistry.allModules().firstOrNull { it.id == w.moduleId }?.enabled == true
            if (!modEnabled) continue

            val lines = when (w.id) {
                "economy_feed" -> buildEconomyLines()
                else -> w.sampleLines
            }
            if (lines.isEmpty()) continue

            val scaledW = (w.width * w.scale).toInt()
            val scaledH = (18 + lines.size * 11).coerceAtLeast((w.height * w.scale).toInt())

            g.fill(w.x, w.y, w.x + scaledW, w.y + scaledH, t.bg)
            g.fill(w.x, w.y, w.x + scaledW, w.y + 1, t.border)
            g.fill(w.x, w.y + scaledH - 1, w.x + scaledW, w.y + scaledH, t.border)
            g.fill(w.x, w.y, w.x + 1, w.y + scaledH, t.border)
            g.fill(w.x + scaledW - 1, w.y, w.x + scaledW, w.y + scaledH, t.border)

            g.text(font, w.label, w.x + 6, w.y + 5, t.primary, false)
            var ly = w.y + 16
            for (line in lines) {
                g.text(font, line, w.x + 6, ly, t.text, false)
                ly += 11
            }
        }
    }

    private fun buildEconomyLines(): List<String> {
        val out = mutableListOf<String>()
        MarketCache.recentAhSnipes.firstOrNull()?.let { snipe ->
            val m = String.format("%.1fM", snipe.netProfit / 1_000_000.0)
            out.add("AH: ${snipe.itemId.take(14)} +$m")
        }
        MarketCache.flaggedBazaar.firstOrNull()?.let { bz ->
            out.add("BZ: ${bz.productId.take(14)} ${bz.spreadPct}% spr")
        }
        if (out.isEmpty()) out.add("Market: Monitoring...")
        return out
    }
}
