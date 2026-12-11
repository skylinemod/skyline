package dev.skylinemod.skyline.economy

import dev.skylinemod.skyline.economy.ah.AhFlipEvaluation
import dev.skylinemod.skyline.economy.bz.BazaarAnalysis
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.CopyOnWriteArrayList

object MarketCache {
    val lowestBin = ConcurrentHashMap<String, Long>()
    val threeDayAvgLbin = ConcurrentHashMap<String, Long>()
    val bazaar7dBaselines = ConcurrentHashMap<String, Double>()

    val flaggedBazaar = CopyOnWriteArrayList<BazaarAnalysis>()
    val recentAhSnipes = CopyOnWriteArrayList<AhFlipEvaluation>()

    @Volatile
    var lastBazaarUpdated: Long = 0L

    @Volatile
    var lastAuctionUpdated: Long = 0L
}
