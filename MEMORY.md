# MEMORY.md — Skyline (Main Mod)

**Last Updated**: 2026-12-11T21:12:00+01:00
**Repository**: `skylinemod/skyline` (Public, MIT License, Modrinth-ready)
**Target Stack**: Minecraft 26.2 · Fabric Loader >= 0.19.3 · Fabric API 0.161.0+26.2 · Java 25 · Kotlin 2.4.21

## Collaboration Rules (Mandatory for All AI Assistants)
1. **Never push to `main` or modify shared branches without both partners' explicit approval.**
2. **Modrinth & Open-Source Boundary**: `Skyline` must **never** contain cheats, macros, auto-buyers, DRM, obfuscation, or session/token access.
3. **Clean-Room Rule**: Never copy GPL-3.0 or proprietary code verbatim; write original MIT-licensed implementations.
4. **Renderer Safety**: Use Minecraft 26.2 `GuiGraphicsExtractor` and `Gizmos` only (zero raw `GL11` calls).
5. **Privacy (`NetworkGate`)**: All outbound HTTP requests must route through `SkylineHttpClient` and respect `OfflineMode`.

## Current Architecture Decisions
- **Default Theme**: `Obsidian Flat` (`#090C12` bg, `#131823` surface, `#273145` border, `#6366F1` accent) + 5 switchable presets.
- **Extension SPI**: Fabric entrypoint `"skyline-extension"` (`SkylineExtension`).
- **Economy & Anti-Scam**: Hypixel API v2 + Coflnet + Moulberry; alert-only AH Sniper (`AhSniperAlertEvent`); Trade Guard + bright-red (`#FF3B30`) Scammer Highlighting + federated list importer.
