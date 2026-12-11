# F7/M7 Terminal Solvers & MC 26.2 Mixin Hooks

**Last Updated**: 2026-12-11T22:22:00+01:00

## 1. MC 26.2 (Mojmap) Verified Hook Points
- **Container / Trade / Terminal / AH / BZ Screens**:
  `net.minecraft.client.gui.screens.inventory.AbstractContainerScreen`
- **Packet / Chat / Container Sync**:
  `net.minecraft.client.multiplayer.ClientPacketListener`
- **Item Tooltip Injection**:
  `net.minecraft.client.gui.screens.inventory.tooltip.TooltipRenderUtil`
- **Fabric Client Commands & Keybinds**:
  - `net.fabricmc.fabric.api.client.command.v2.ClientCommands`
  - `net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper`
  - Screen open: `minecraft.gui.setScreen(...)`
- **Rendering**:
  - 2D UI: `net.minecraft.client.gui.GuiGraphicsExtractor` (`fill`, `text`, `enableScissor`, `disableScissor`)
  - 3D World: Blaze3D `Gizmos` (zero raw `GL11` calls)

## 2. Catacombs F7/M7 Phase 3 Terminal & Device Specs
### Container Terminals
1. **Color ("Select all [Color] items")**: Match by item name/NBT rather than texture color (avoids resource-pack mismatches); wrong click resets terminal.
2. **Order ("Click in order")**: Stained glass panes `1..14` clicked in ascending numerical order.
3. **Name ("Starts with [Letter]")**: Click all items whose SkyBlock display name starts with target letter.
4. **Maze**: White glass pane path from Green pane (start) to Red pane (end).
5. **Panes ("Correct all the panes")**: Click Red panes to turn them Green.
6. **Storage / Numbers**: `3x3` grid — positive number = Left-click `N` times; negative = Right-click `N` times.
7. **Melody (Hacked Terminal)**: Moving Green pane across track with Red target column above; ignore audio (ping drift) and align visually.

### World Devices
- **Levers (Lights)**: Toggle indicated levers (only turn lights ON).
- **Arrow Alignment**: Click directional arrows `N` times to form path from start to end.
- **Arrow Shooting**: Stand on pressure plate, shoot target block.
- **Simon Says (SS)**: Click start button -> record sea lantern sequence -> click obsidian buttons in order (up to 4 rounds).

> **Modrinth Rule**: `Skyline` implements **visual highlight overlays only**; any automated clicking belongs strictly in `Skyline+`.
