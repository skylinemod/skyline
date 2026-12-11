# Hypixel SkyBlock Economy, Taxes & Scam Taxonomy

**Last Updated**: 2026-12-11T22:02:00+01:00

## 1. Auction House (BIN) Fee & Tax Tiers
1. **Upfront Listing Fee** (non-refundable): **1%** of listing price + duration fee.
2. **Claim Tax (upon sale)**:
   - `< 10,000,000` coins: **1.0%**
   - `10,000,000 – 100,000,000` coins: **2.0%**
   - `> 100,000,000` coins: **2.5%**
3. **Net Flip Formula**:
   `NetProfit = EstimatedResale * (1 - ClaimTax) - (EstimatedResale * 0.01) - BuyPrice`

## 2. Bazaar Manipulation Mechanics & Detection
- **How manipulators operate**: Target low-volume items -> buy out all cheap `sell_summary` offers -> list fake high sell offers -> trap careless auto-flippers or sack-dumpers -> dump and crash price.
- **Detection Signals**:
  1. **7d Baseline Deviation**: `buyPrice / ema7d` (e.g., `> 2.0x`–`2.5x`).
  2. **Spread %**: `(buyPrice - sellPrice) / buyPrice` (e.g., `> 30%`).
  3. **Order-Book Depth Thinness**: Low volume in top 5 `sell_summary` / `buy_summary` slots relative to `movedWeekly / 7`.

## 3. Common SkyBlock Scams (For Scam Guard)
- **Collateral ("Collat") Scam**: Asking for high coin/item collateral while holding a cheap or BZ-manipulated item.
- **Item Swap / Switch Scam**: Canceling/re-opening trade and swapping a high-tier item for a similar-icon/renamed/lower-tier item.
- **Backpack Swap**: Previewing valuable items then swapping for a junk-filled backpack.
- **RATs & Fake Discord Verification**: Tricking players into running untrusted `.jar` files or logging into fake Microsoft OAuth phishing links.
- **Co-op Add Scam**: Luring players to `/coopadd` strangers who then empty bank/minions.
