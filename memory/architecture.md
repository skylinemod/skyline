# Skyline Architecture

**Last Updated**: 2026-12-11T21:20:00+01:00

- **Target**: Minecraft `26.2` · Fabric Loader `>= 0.19.3` · Fabric API `0.161.0+26.2` · Java `25` · Kotlin `2.4.21`
- **Renderer Safety**: Strictly `GuiGraphicsExtractor` & `Gizmos` (zero raw `GL11` calls; Vulkan/OpenGL/Sodium/Iris compatible).
- **Default Theme**: `Obsidian Flat` (`#090C12` bg, `#131823` surface, `#273145` border, `#6366F1` accent) + 5 switchable OmniUI presets.
- **Privacy (`NetworkGate`)**: All outbound HTTP routes through `SkylineHttpClient` with `ONLINE`, `SKYLINE_SERVERS_OFFLINE`, and `STRICT_FULL_OFFLINE` modes.
- **Extension SPI**: Fabric entrypoint `"skyline-extension"` (`dev.skylinemod.skyline.api.SkylineExtension`).
- **Economy & Anti-Scam**: Hypixel API v2 + Coflnet + Moulberry; alert-only AH Sniper (`AhSniperAlertEvent`); BZ manipulation detector; Trade Guard + bright-red (`#FF3B30`) Scammer Highlighting + federated list importer.
