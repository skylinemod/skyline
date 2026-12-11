# Skyline

> Open-source, Modrinth-ready Hypixel SkyBlock QOL & Economy suite for **Minecraft 26.2 (Fabric)**.

## Overview
- **Unified Searchable Settings UI & Drag-and-Drop HUD Editor** (`GuiGraphicsExtractor` + `Gizmos`, Vulkan/OpenGL/Sodium/Iris compatible)
- **Multi-Theme Engine**: Defaults to `Obsidian Flat` (sleek flat dark mode) with live-switchable presets
- **Economy & Anti-Scam Engine**:
  - Bazaar Manipulation Detector (7d EMA, spread %, book depth)
  - Auction House Lowest-BIN Profit Sniper (alert-only + clickable `/viewauction`, tax-adjusted)
  - Trade GUI Scam Guard, bright-red (`#FF3B30`) Scammer Highlighting, `/skyline report`, and importable Official + 3rd-party scammer lists
- **Privacy & Offline Mode**: Toggleable `NetworkGate` (`ONLINE`, `SKYLINE_SERVERS_OFFLINE`, `STRICT_FULL_OFFLINE`)
- **Public Extension SPI (`skyline-extension`)**: MIT-licensed entrypoint for modular addons

## License
Licensed under the **MIT License**. See [LICENSE](LICENSE).
