# Architectural Decisions

- **DEC-001 (2026-12-11)**: `Skyline` uses **MIT License** so `Skyline+` can remain closed-source/proprietary while linking against the public `skyline-extension` SPI.
- **DEC-002 (2026-12-11)**: `Skyline` is **100% Modrinth-compliant** — zero cheats, zero auto-buy, zero DRM, zero obfuscation. AH Sniper in `Skyline` emits `AhSniperAlertEvent` + clickable `/viewauction` only.
- **DEC-003 (2026-12-11)**: Default theme is `Obsidian Flat` (`pro-obsidian-dark` from `omni-ui-pack`) with live theme switching.
- **DEC-004 (2026-12-11)**: `NetworkGate` enforces user-controlled `OfflineMode` before any socket is opened.
