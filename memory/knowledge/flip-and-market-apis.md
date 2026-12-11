# Coflnet, Moulberry & Flip Market APIs Intel

**Last Updated**: 2026-12-11T22:13:00+01:00

## 1. Coflnet (`sky.coflnet.com` / `github.com/Coflnet`)
- **Open-Source Microservice Architecture**:
  - `HypixelSkyblock` (C#/.NET ingestion & API), `SkyCommands` (WS/HTTP command gateway), `SkyblockMod` (Fabric client), `SkyFlipTracker`, `SkyIndexer`.
- **WebSocket / Command Envelope (`SkyCommands`)**:
  - Dual-envelope JSON/MessagePack: `{ "type": "auctionDetails", "data": "..." }`.
  - Event topics: `sky-newauction`, `sky-soldauction`, `sky-canceledauction`, `sky-bazaarprice`, `sky-flips`.
- **Public REST Endpoints (`https://sky.coflnet.com/api`)**:
  - `GET /api/auction/{auctionUuid}` — single auction details.
  - `GET /api/auctions/tag/{itemTag}/active/bin` — lowest active BINs for an item tag.
  - `GET /api/auctions/active/filter` — memory-backed search (`page`, `pageSize`, `orderBy=LOWEST_PRICE|HIGHEST_PRICE|ENDING_SOON|NEWEST`, `tags`, `q`).
  - `GET /api/item/price/{itemTag}/current` & `/api/item/price/{itemTag}/analysis?days=7` — 7-day price baseline & volume analysis.
  - `GET /api/bazaar/{itemTag}/snapshot` & `/api/bazaar/{itemTag}/history/{hour|day|week}`.
- **Auth (when using gated/player endpoints)**:
  - `Authorization: Bearer <token>` or `X-Api-Key: <key>` (generated via `/cofl api`).

## 2. Hypixel Public API v2 (`https://api.hypixel.net`)
- **Unkeyed Market Endpoints** (`/v2/skyblock/bazaar`, `/v2/skyblock/auctions?page=N`):
  - **No API key required**; does **not** count toward the `300 req / 5 min` keyed rate limit.
  - **Cloudflare-cached (~60s)**: Poll every **60–65s**, inspect `lastUpdated`, and paginate `page=0..totalPages-1` asynchronously.
- **Keyed Endpoints** (`/v2/skyblock/profile`, museum, etc.):
  - **300 requests / 5 minutes**; respect `RateLimit-Limit`, `RateLimit-Remaining`, `RateLimit-Reset` headers.

## 3. Moulberry & NEU Ecosystem
- `https://moulberry.codes/lowestbin.json` & `.json.gz` — live Lowest BIN map (`SKYBLOCK_ID -> price`, enchants as `ENCHANTMENT;TIER`).
- `https://moulberry.codes/auction_averages/3day.json` & `auction_averages_lbin/3day.json` — 3-day averages (essential for filtering manipulated/bait BINs).
- `NotEnoughUpdates-REPO` (`items/*.json`) — craft recipes (`A1–C3`) for craft-flip & upgrade cost calculations.

## 4. Skyline Architecture Takeaways
1. **Never hammer Hypixel `/auctions` faster than 60s**; use `lastUpdated` diffing.
2. **Cross-check LBIN against 3-day Moulberry average + Coflnet 7-day analysis** before firing `AhSniperAlertEvent` so bait/manipulated items are rejected.
3. **All external market calls route through `SkylineHttpClient` + `NetworkGate`** so Offline Mode blocks them cleanly when toggled.
