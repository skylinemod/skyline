package dev.skylinemod.skyline.economy.ah

import dev.skylinemod.skyline.SkylineRegistry
import dev.skylinemod.skyline.api.AhSniperAlertEvent
import kotlin.math.min
import kotlin.math.roundToLong

data class AhFlipEvaluation(
    val auctionUuid: String,
    val itemId: String,
    val itemName: String,
    val buyPrice: Long,
    val estimatedResale: Long,
    val listingFee: Long,
    val claimTax: Long,
    val netProfit: Long,
    val roiPercent: Double,
    val isProfitable: Boolean
)

object AhProfitCalculator {

    fun listingFee(listPrice: Long): Long = (listPrice * 0.01).roundToLong()

    fun claimTaxRate(salePrice: Long): Double = when {
        salePrice < 10_000_000L -> 0.01
        salePrice <= 100_000_000L -> 0.02
        else -> 0.025
    }

    fun claimTax(salePrice: Long): Long = (salePrice * claimTaxRate(salePrice)).roundToLong()

    fun evaluateBin(
        auctionUuid: String,
        itemId: String,
        itemName: String,
        buyPrice: Long,
        secondLowestBin: Long,
        threeDayAvgLbin: Long,
        minProfitCoins: Long = 500_000L,
        minRoiPercent: Double = 15.0,
        emitEvent: Boolean = false
    ): AhFlipEvaluation {
        // Conservative resale estimate: cap by both 2nd-lowest BIN and 3-day average to avoid bait listings
        val conservativeResale = when {
            secondLowestBin > 0 && threeDayAvgLbin > 0 -> min(secondLowestBin, threeDayAvgLbin)
            secondLowestBin > 0 -> secondLowestBin
            else -> threeDayAvgLbin
        }

        val listFee = listingFee(conservativeResale)
        val cTax = claimTax(conservativeResale)
        val netProfit = conservativeResale - listFee - cTax - buyPrice
        val roi = if (buyPrice > 0) (netProfit.toDouble() / buyPrice.toDouble()) * 100.0 else 0.0
        val profitable = netProfit >= minProfitCoins && roi >= minRoiPercent

        if (profitable && emitEvent) {
            SkylineRegistry.eventBus().post(
                AhSniperAlertEvent(
                    auctionUuid = auctionUuid,
                    itemName = itemName,
                    itemId = itemId,
                    buyPrice = buyPrice,
                    estimatedResale = conservativeResale,
                    netProfitAfterTax = netProfit,
                    roiPercent = roi
                )
            )
        }

        return AhFlipEvaluation(
            auctionUuid = auctionUuid,
            itemId = itemId,
            itemName = itemName,
            buyPrice = buyPrice,
            estimatedResale = conservativeResale,
            listingFee = listFee,
            claimTax = cTax,
            netProfit = netProfit,
            roiPercent = roi,
            isProfitable = profitable
        )
    }
}
