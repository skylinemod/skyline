package dev.skylinemod.skyline.economy

import com.google.gson.JsonParser
import dev.skylinemod.skyline.SkylineRegistry
import dev.skylinemod.skyline.api.SettingDescriptor
import dev.skylinemod.skyline.economy.ah.AhProfitCalculator
import dev.skylinemod.skyline.economy.bz.BazaarAnalyzer
import dev.skylinemod.skyline.net.EndpointCategory
import dev.skylinemod.skyline.net.NetworkGate
import dev.skylinemod.skyline.net.SkylineHttpClient
import net.minecraft.client.Minecraft
import net.minecraft.network.chat.ClickEvent
import net.minecraft.network.chat.Component
import net.minecraft.network.chat.Style
import org.slf4j.LoggerFactory
import java.util.concurrent.Executors
import java.util.concurrent.ScheduledExecutorService
import java.util.concurrent.TimeUnit

object MarketPoller {
    private val logger = LoggerFactory.getLogger("SkylineMarket")
    private var executor: ScheduledExecutorService? = null
    private val alertedAuctions = LinkedHashSet<String>()

    fun start() {
        if (executor != null) return
        val exec = Executors.newSingleThreadScheduledExecutor { r ->
            Thread(r, "Skyline-Market-Poller").apply { isDaemon = true }
        }
        executor = exec
        exec.scheduleAtFixedRate({ safePollMoulberry() }, 2, 300, TimeUnit.SECONDS)
        exec.scheduleAtFixedRate({ safePollBazaar() }, 5, 65, TimeUnit.SECONDS)
        exec.scheduleAtFixedRate({ safePollAuctionsPage0() }, 10, 65, TimeUnit.SECONDS)
    }

    private fun safePollMoulberry() {
        if (!NetworkGate.isAllowed(EndpointCategory.MARKET_DATA_API)) return
        SkylineHttpClient.getString("https://moulberry.codes/auction_averages_lbin/3day.json", EndpointCategory.MARKET_DATA_API)
            .onSuccess { body ->
                runCatching {
                    val obj = JsonParser.parseString(body).asJsonObject
                    for ((k, v) in obj.entrySet()) {
                        if (v.isJsonPrimitive) MarketCache.threeDayAvgLbin[k] = v.asLong
                    }
                }
            }
    }

    private fun safePollBazaar() {
        val mod = SkylineRegistry.allModules().firstOrNull { it.id == "bz_manip_detector" } ?: return
        if (!mod.enabled || !NetworkGate.isAllowed(EndpointCategory.MARKET_DATA_API)) return

        val minSpread = (mod.settings.firstOrNull { it.id == "bz_min_spread" } as? SettingDescriptor.Slider)?.value ?: 35.0
        val emaMult = (mod.settings.firstOrNull { it.id == "bz_ema_mult" } as? SettingDescriptor.Slider)?.value ?: 2.5

        SkylineHttpClient.getString("https://api.hypixel.net/v2/skyblock/bazaar", EndpointCategory.MARKET_DATA_API)
            .onSuccess { body ->
                runCatching {
                    val flagged = BazaarAnalyzer.scanHypixelBazaarJson(
                        jsonText = body,
                        baselines7d = MarketCache.bazaar7dBaselines,
                        minSpreadPct = minSpread,
                        baselineMult = emaMult
                    )
                    MarketCache.flaggedBazaar.clear()
                    MarketCache.flaggedBazaar.addAll(flagged.take(15))
                }
            }
            .onFailure { logger.debug("Bazaar poll skipped: {}", it.message) }
    }

    private fun safePollAuctionsPage0() {
        val mod = SkylineRegistry.allModules().firstOrNull { it.id == "ah_profit_sniper" } ?: return
        if (!mod.enabled || !NetworkGate.isAllowed(EndpointCategory.MARKET_DATA_API)) return

        val minProfitK = (mod.settings.firstOrNull { it.id == "ah_min_profit" } as? SettingDescriptor.Slider)?.value ?: 500.0
        val minRoi = (mod.settings.firstOrNull { it.id == "ah_min_roi" } as? SettingDescriptor.Slider)?.value ?: 15.0

        SkylineHttpClient.getString("https://api.hypixel.net/v2/skyblock/auctions?page=0", EndpointCategory.MARKET_DATA_API)
            .onSuccess { body ->
                val snipes = processAuctionPageJson(body, (minProfitK * 1000.0).toLong(), minRoi, emitEvents = true)
                for (snipe in snipes) {
                    if (alertedAuctions.add(snipe.auctionUuid)) {
                        if (alertedAuctions.size > 300) alertedAuctions.remove(alertedAuctions.first())
                        notifyInGame(snipe)
                    }
                }
            }
            .onFailure { logger.debug("Auction poll skipped: {}", it.message) }
    }

    fun processAuctionPageJson(
        jsonText: String,
        minProfitCoins: Long = 500_000L,
        minRoiPercent: Double = 15.0,
        emitEvents: Boolean = false
    ): List<dev.skylinemod.skyline.economy.ah.AhFlipEvaluation> {
        val root = JsonParser.parseString(jsonText).asJsonObject
        val updated = root.get("lastUpdated")?.asLong ?: 0L
        if (updated != 0L && updated == MarketCache.lastAuctionUpdated) return emptyList()
        if (updated != 0L) MarketCache.lastAuctionUpdated = updated

        val auctions = root.getAsJsonArray("auctions") ?: return emptyList()
        data class BinListing(val uuid: String, val itemName: String, val itemKey: String, val price: Long)

        val binsByItem = mutableMapOf<String, MutableList<BinListing>>()
        for (el in auctions) {
            val a = el.asJsonObject
            if (a.get("bin")?.asBoolean != true) continue
            val uuid = a.get("uuid")?.asString ?: continue
            val name = a.get("item_name")?.asString ?: continue
            val price = a.get("starting_bid")?.asLong ?: continue
            val key = name.replace(Regex("§."), "").trim().uppercase().replace(" ", "_")
            binsByItem.computeIfAbsent(key) { mutableListOf() }.add(BinListing(uuid, name, key, price))
        }

        val hits = mutableListOf<dev.skylinemod.skyline.economy.ah.AhFlipEvaluation>()
        for ((key, list) in binsByItem) {
            if (list.size < 2) continue
            list.sortBy { it.price }
            val lowest = list[0]
            val second = list[1]
            val threeDay = MarketCache.threeDayAvgLbin[key] ?: second.price

            val eval = AhProfitCalculator.evaluateBin(
                auctionUuid = lowest.uuid,
                itemId = key,
                itemName = lowest.itemName,
                buyPrice = lowest.price,
                secondLowestBin = second.price,
                threeDayAvgLbin = threeDay,
                minProfitCoins = minProfitCoins,
                minRoiPercent = minRoiPercent,
                emitEvent = emitEvents
            )
            if (eval.isProfitable) {
                hits.add(eval)
            }
        }
        if (hits.isNotEmpty()) {
            MarketCache.recentAhSnipes.clear()
            MarketCache.recentAhSnipes.addAll(hits.take(10))
        }
        return hits
    }

    private fun notifyInGame(eval: dev.skylinemod.skyline.economy.ah.AhFlipEvaluation) {
        val mc = Minecraft.getInstance()
        mc.execute {
            val player = mc.player ?: return@execute
            val profitM = String.format("%.2fM", eval.netProfit / 1_000_000.0)
            val roi = String.format("%.1f%%", eval.roiPercent)
            val msg = Component.literal("§b[Skyline AH] §a${eval.itemName} §7| Net: §a+$profitM §7($roi) §e[Click /viewauction]")
                .setStyle(Style.EMPTY.withClickEvent(ClickEvent.RunCommand("/viewauction ${eval.auctionUuid}")))
            player.sendSystemMessage(msg)
        }
    }
}
