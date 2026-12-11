# Hypixel SkyBlock APIs, ModAPI & Item NBT Reference

**Last Updated**: 2026-12-11T22:02:00+01:00

## 1. Hypixel Public API v2 (`api.hypixel.net`)
- **Bazaar (`GET /v2/skyblock/bazaar`)**:
  - `lastUpdated` (ms), `products` map keyed by `product_id` (e.g., `ENCHANTED_DIAMOND`).
  - `sell_summary[]` & `buy_summary[]`: top 30 orderbook levels (`amount`, `pricePerUnit`, `orders`).
  - `quick_status`: `sellPrice` (instant-sell to buy orders), `buyPrice` (instant-buy from sell orders), `sellVolume`, `buyVolume`, `sellOrders`, `buyOrders`, `movedWeekly`.
- **Auctions (`GET /v2/skyblock/auctions?page=<n>`)**:
  - Paginated (`page`, `totalPages`, `totalAuctions`, `lastUpdated`).
  - Per auction: `uuid`, `auctioneer`, `profile_id`, `start`, `end`, `item_name`, `item_lore`, `item_bytes` (Base64+Gzip NBT), `starting_bid`, `highest_bid_amount`, `item_tier`, `bin` (`true` = BIN, `false` = bid auction).

## 2. Coflnet SkyBlock API (`https://sky.coflnet.com`)
- `GET /api/auctions/tag/{itemTag}/active/bin` — top lowest active BINs.
- `GET /api/auctions/active/filter` — filtered active auctions (`orderBy=LOWEST_PRICE|NEWEST|ENDING_SOON`).
- `GET /api/item/price/{itemTag}/current` & `GET /api/item/price/{itemTag}/analysis?days=7` — 7-day baseline analysis.
- `GET /api/bazaar/{itemTag}/snapshot` & `/api/bazaar/{itemTag}/history/{hour|day|week}`.

## 3. Moulberry & NEU-REPO
- `https://moulberry.codes/lowestbin.json` (or `.json.gz`) — flat map `SKYBLOCK_ID -> lowest BIN` (enchants formatted as `ENCHANTMENT;TIER`, e.g., `ULTIMATE_WISE;5`).
- `https://moulberry.codes/auction_averages_lbin/3day.json` — 3-day LBIN averages (critical for filtering bait auctions).
- **NEU-REPO (`items/*.json`)**: `itemid`, `displayname`, `nbttag`, `lore[]`, `recipe` (`A1`–`C3` map `"ID:qty"`), `internalname`.

## 4. Hypixel Mod API (`net.hypixel:mod-api:1.0.3`)
- Repo: `https://repo.hypixel.net/repository/Hypixel/`
- **Location**: Subscribe to `ClientboundLocationPacket` (`serverName`, `serverType` == `"SKYBLOCK"`, `mode`).
- **Party**: Send `ServerboundPartyInfoPacket`, handle `ClientboundPartyInfoPacket` (member UUIDs & roles).

## 5. Item `ExtraAttributes` NBT
- `id` (String): Internal SkyBlock item ID (`HYPERION`, `TERMINATOR`, `NECRON_CHESTPLATE`).
- `rarity_upgrades` (Int): `1` if Recombobulated.
- `enchantments` (Compound): lowercase `enchant -> level`.
- `dungeon_item_level` (Int): Dungeon star count; `upgrade_level` (Int): specific upgrade tiers.
- `hot_potato_count` (Int), `modifier` (String reforge).
- `petInfo` (JSON string): `uuid`, `type`, `tier`, `exp`, `active`, `candyUsed`.
