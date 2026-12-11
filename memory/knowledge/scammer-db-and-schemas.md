# Scammer Database, Live Schemas & Backend Spec

**Last Updated**: 2026-12-11T22:22:00+01:00

## 1. Community Scammer List JSON Schema (Official + 3rd-Party Import)
Standard UUID-keyed format compatible with community lists (`SkyblockZ`, `JerryRune`, `MarketGuard`) and `skyline-scammer-api`:

```json
{
  "success": true,
  "lastUpdated": 1797024000000,
  "count": 1,
  "blacklists": {
    "f78a7187bc594955ba0aa0f1ae9af93a": {
      "uuid": "f78a7187bc594955ba0aa0f1ae9af93a",
      "name": "ExampleScammer",
      "type": "SCAMMER",
      "reason": "Collateral scamming / BZ manipulated item",
      "severity": "HIGH",
      "timestamp": 1797024000000,
      "source": "skyline-official"
    }
  }
}
```
- **Matching**: Primary match by 32-char lowercase hex `uuid` (dashes stripped); fallback match by `name` (case-insensitive).
- **Client Highlighting**: Render IGN in bright red (`#FF3B30`) with `§c§l[SCAMMER]` prefix + hover tooltip (`reason`, `severity`, `source`).
- **Live Chat Heuristics**: Pair static lists with regex + Levenshtein similarity checks for phishing/ratting links and impersonation.

## 2. Live Hypixel Bazaar JSON (`GET /v2/skyblock/bazaar`)
Verified live: `2,263` products.
```json
{
  "product_id": "FACTION_RABBIT_WALKER",
  "sell_summary": [{ "amount": 3, "pricePerUnit": 100000.0, "orders": 1 }],
  "buy_summary": [{ "amount": 1, "pricePerUnit": 829510.6, "orders": 2 }],
  "quick_status": {
    "productId": "FACTION_RABBIT_WALKER",
    "sellPrice": 100000.0, "sellVolume": 3, "sellOrders": 1,
    "buyPrice": 829510.6, "buyVolume": 15, "buyOrders": 10,
    "movedWeekly": 42
  }
}
```
*(Notice how `FACTION_RABBIT_WALKER` in the live snapshot is a textbook manipulation example: `buyPrice` 829.5K vs `sellPrice` 100K = 87.9% spread on tiny volume!)*

## 3. `skyline-scammer-api` Security Spec (Rust + Axum + SQLx)
- **SQLx Parameterized Queries**: Zero string interpolation; compile-time checked SQL.
- **Tables**: `scammers` (verified), `scammer_reports` (`status = 'pending' | 'approved' | 'rejected'`), `admin_audit_log` (immutable).
- **Rate Limits**: `GET /v1/scammers.json` (60/min/IP + ETag), `POST /v1/reports` (3/hr/IP, 1/target/24h, UUID regex `^[0-9a-f]{32}$`, max 1 KB).
- **Auth**: Constant-time Bearer token for `/v1/admin/*` behind TLS 1.3 reverse proxy (Caddy/Nginx).
