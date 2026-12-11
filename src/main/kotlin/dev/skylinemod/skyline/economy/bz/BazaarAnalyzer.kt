package dev.skylinemod.skyline.economy.bz

import com.google.gson.JsonParser
import kotlin.math.roundToInt

enum class ManipulationLevel {
    NORMAL,
    ELEVATED,
    HIGH,
    MANIPULATED
}

data class BazaarAnalysis(
    val productId: String,
    val buyPrice: Double,
    val sellPrice: Double,
    val spreadPct: Double,
    val baselineRatio: Double,
    val dailyVolume: Double,
    val riskScore: Int,
    val level: ManipulationLevel
)

object BazaarAnalyzer {

    fun analyzeProduct(
        productId: String,
        buyPrice: Double,
        sellPrice: Double,
        buyVolume: Double,
        movedWeekly: Double,
        baseline7d: Double? = null,
        minSpreadPct: Double = 35.0,
        baselineMult: Double = 2.5
    ): BazaarAnalysis {
        val spreadPct = if (buyPrice > 0.0) ((buyPrice - sellPrice) / buyPrice) * 100.0 else 0.0
        val dailyVolume = movedWeekly / 7.0
        val baselineRatio = if (baseline7d != null && baseline7d > 0.0) buyPrice / baseline7d else 1.0

        var score = 0
        if (spreadPct >= minSpreadPct) score += 40
        else if (spreadPct >= minSpreadPct * 0.6) score += 20

        if (baselineRatio >= baselineMult) score += 40
        else if (baselineRatio >= 1.6) score += 20

        if (dailyVolume < 200.0 || buyVolume < 20.0) score += 20

        val clamped = score.coerceIn(0, 100)
        val level = when {
            clamped >= 75 -> ManipulationLevel.MANIPULATED
            clamped >= 50 -> ManipulationLevel.HIGH
            clamped >= 25 -> ManipulationLevel.ELEVATED
            else -> ManipulationLevel.NORMAL
        }

        return BazaarAnalysis(
            productId = productId,
            buyPrice = buyPrice,
            sellPrice = sellPrice,
            spreadPct = (spreadPct * 10.0).roundToInt() / 10.0,
            baselineRatio = (baselineRatio * 100.0).roundToInt() / 100.0,
            dailyVolume = dailyVolume,
            riskScore = clamped,
            level = level
        )
    }

    fun scanHypixelBazaarJson(
        jsonText: String,
        baselines7d: Map<String, Double> = emptyMap(),
        minSpreadPct: Double = 35.0,
        baselineMult: Double = 2.5
    ): List<BazaarAnalysis> {
        val root = JsonParser.parseString(jsonText).asJsonObject
        val products = root.getAsJsonObject("products") ?: return emptyList()
        val flagged = mutableListOf<BazaarAnalysis>()

        for ((id, el) in products.entrySet()) {
            val qs = el.asJsonObject.getAsJsonObject("quick_status") ?: continue
            val buyPrice = qs.get("buyPrice")?.asDouble ?: continue
            val sellPrice = qs.get("sellPrice")?.asDouble ?: continue
            val buyVol = qs.get("buyVolume")?.asDouble ?: 0.0
            val movedWeekly = qs.get("movedWeekly")?.asDouble ?: 0.0

            val analysis = analyzeProduct(
                productId = id,
                buyPrice = buyPrice,
                sellPrice = sellPrice,
                buyVolume = buyVol,
                movedWeekly = movedWeekly,
                baseline7d = baselines7d[id],
                minSpreadPct = minSpreadPct,
                baselineMult = baselineMult
            )
            if (analysis.level != ManipulationLevel.NORMAL) {
                flagged.add(analysis)
            }
        }
        return flagged.sortedByDescending { it.riskScore }
    }
}
