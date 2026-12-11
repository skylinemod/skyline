package dev.skylinemod.skyline.ui

import dev.skylinemod.skyline.SkylineRegistry
import dev.skylinemod.skyline.api.CategoryDescriptor
import dev.skylinemod.skyline.api.ModuleDescriptor
import dev.skylinemod.skyline.api.SettingDescriptor
import dev.skylinemod.skyline.config.SkylineConfig
import dev.skylinemod.skyline.economy.MarketCache
import dev.skylinemod.skyline.economy.scam.ScammerRegistry
import dev.skylinemod.skyline.net.NetworkGate
import dev.skylinemod.skyline.net.OfflineMode
import dev.skylinemod.skyline.ui.theme.ThemeRegistry
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.screens.Screen
import net.minecraft.client.input.CharacterEvent
import net.minecraft.client.input.KeyEvent
import net.minecraft.client.input.MouseButtonEvent
import net.minecraft.network.chat.Component
import org.lwjgl.glfw.GLFW

/**
 * Unified, searchable Settings Screen for Skyline & all loaded Skyline+ extensions.
 * Styled after OmniUI's sleek flat dark-mode (pro-obsidian-dark default) with live Theme Picker,
 * Offline Mode pill, and Status Footer.
 * Uses strictly GuiGraphicsExtractor + scissor clipping (Vulkan / OpenGL / Sodium / Iris safe).
 */
class UnifiedSettingsScreen : Screen(Component.literal("Skyline Settings")) {

    private var selectedCategoryId: String = SkylineRegistry.categories.firstOrNull()?.id ?: "economy"
    private var searchQuery: String = ""
    private var searchFocused: Boolean = false
    private var themeMenuOpen: Boolean = false
    private var scrollOffset: Int = 0
    private val expandedModules = mutableSetOf<String>()
    private var draggingSlider: SettingDescriptor.Slider? = null
    private var sliderBounds: Triple<Int, Int, Int>? = null // x, w, y

    private val winW get() = (this.width * 0.86).toInt().coerceAtMost(780).coerceAtMost((this.width - 16).coerceAtLeast(240))
    private val winH get() = (this.height * 0.86).toInt().coerceAtMost(500).coerceAtMost((this.height - 16).coerceAtLeast(180))
    private val winX get() = (this.width - winW) / 2
    private val winY get() = (this.height - winH) / 2
    private val topBarH = 32
    private val footerH = 20
    private val sideW get() = (winW * 0.28).toInt().coerceIn(106, 154)

    override fun extractBackground(g: GuiGraphicsExtractor, mouseX: Int, mouseY: Int, partialTick: Float) {
        val t = ThemeRegistry.active
        g.fill(0, 0, this.width, this.height, 0x88000000.toInt())
        g.fill(winX, winY, winX + winW, winY + winH, t.bg)
        drawBorder(g, winX, winY, winW, winH, t.border)
    }

    override fun extractRenderState(g: GuiGraphicsExtractor, mouseX: Int, mouseY: Int, partialTick: Float) {
        super.extractRenderState(g, mouseX, mouseY, partialTick)
        val t = ThemeRegistry.active

        // Top Bar
        g.fill(winX, winY, winX + winW, winY + topBarH, t.surface)
        g.fill(winX, winY + topBarH - 1, winX + winW, winY + topBarH, t.border)
        g.fill(winX, winY, winX + 3, winY + topBarH, t.primary)
        g.text(this.font, "SKYLINE", winX + 12, winY + 13, t.text, false)
        g.text(this.font, "v0.1.0", winX + 60, winY + 13, t.textMuted, false)

        // Search Box
        val sbX = winX + sideW + 8
        val pillW = 76
        val sbW = (winW - sideW - pillW - 44).coerceAtLeast(60)
        val sbY = winY + 5
        val sbH = 22
        g.fill(sbX, sbY, sbX + sbW, sbY + sbH, t.surfaceRecessed)
        drawBorder(g, sbX, sbY, sbW, sbH, if (searchFocused) t.primary else t.border)
        val rawSearch = if (searchQuery.isEmpty() && !searchFocused) "Search (Ctrl+F)..." else searchQuery
        g.text(this.font, clipText(rawSearch, sbW - 12), sbX + 6, sbY + 7, if (searchQuery.isEmpty() && !searchFocused) t.textMuted else t.text, false)

        // Offline Mode Pill
        val pillX = winX + winW - pillW - 32
        val pillColor = when (NetworkGate.mode) {
            OfflineMode.ONLINE -> t.success
            OfflineMode.SKYLINE_SERVERS_OFFLINE -> t.warning
            OfflineMode.STRICT_FULL_OFFLINE -> t.danger
        }
        g.fill(pillX, sbY, pillX + pillW, sbY + sbH, t.surfaceAlt)
        drawBorder(g, pillX, sbY, pillW, sbH, pillColor)
        g.text(this.font, clipText(NetworkGate.mode.displayName, pillW - 10), pillX + 6, sbY + 7, pillColor, false)

        // Close Button
        val closeX = winX + winW - 28
        g.fill(closeX, sbY, closeX + 20, sbY + sbH, t.surfaceAlt)
        drawBorder(g, closeX, sbY, 20, sbH, t.border)
        g.text(this.font, "X", closeX + 7, sbY + 7, t.textMuted, false)

        // Left Sidebar
        val sideY = winY + topBarH
        val sideH = winH - topBarH - footerH
        g.fill(winX, sideY, winX + sideW, sideY + sideH, t.surface)
        g.fill(winX + sideW - 1, sideY, winX + sideW, sideY + sideH, t.border)

        var cy = sideY + 10
        val coreCats = SkylineRegistry.categories.filter { !it.isExtension }
        val extCats = SkylineRegistry.categories.filter { it.isExtension }

        for (cat in coreCats) {
            drawCategoryRow(g, cat, winX + 6, cy, sideW - 12, mouseX, mouseY)
            cy += 22
        }

        if (extCats.isNotEmpty()) {
            cy += 8
            g.text(this.font, "SKYLINE+", winX + 12, cy, t.primary, false)
            cy += 14
            for (cat in extCats) {
                drawCategoryRow(g, cat, winX + 6, cy, sideW - 12, mouseX, mouseY)
                cy += 22
            }
        }

        // Bottom Sidebar Actions: HUD Editor & Theme Picker
        val hudBtnY = winY + winH - footerH - 50
        g.fill(winX + 8, hudBtnY, winX + sideW - 8, hudBtnY + 20, t.surfaceAlt)
        drawBorder(g, winX + 8, hudBtnY, sideW - 16, 20, t.border)
        g.text(this.font, "Edit HUD Layout", winX + 16, hudBtnY + 6, t.text, false)

        val themeBtnY = winY + winH - footerH - 26
        g.fill(winX + 8, themeBtnY, winX + sideW - 8, themeBtnY + 20, t.surfaceAlt)
        drawBorder(g, winX + 8, themeBtnY, sideW - 16, 20, if (themeMenuOpen) t.primary else t.border)
        g.fill(winX + 13, themeBtnY + 6, winX + 21, themeBtnY + 14, t.primary)
        g.text(this.font, t.name, winX + 26, themeBtnY + 6, t.text, false)

        // Content Area (Scissor-clipped)
        val contentX = winX + sideW + 10
        val contentY = winY + topBarH + 8
        val contentW = winW - sideW - 20
        val contentH = winH - topBarH - footerH - 16
        g.enableScissor(contentX, contentY, contentX + contentW, contentY + contentH)

        val items: List<ModuleDescriptor> = if (searchQuery.isNotBlank()) {
            SkylineRegistry.searchModules(searchQuery).map { it.second }
        } else {
            SkylineRegistry.modulesByCategory[selectedCategoryId].orEmpty()
        }

        var my = contentY - scrollOffset
        if (searchQuery.isNotBlank()) {
            g.text(this.font, "SEARCH RESULTS (${items.size})", contentX, my, t.textMuted, false)
            my += 16
        }

        for (mod in items) {
            val expanded = expandedModules.contains(mod.id)
            val visibleSettings = if (expanded) mod.settings.filter { it.visibleWhen() } else emptyList()
            val cardH = 44 + visibleSettings.size * 24

            g.fill(contentX, my, contentX + contentW, my + cardH, t.surface)
            drawBorder(g, contentX, my, contentW, cardH, t.border)
            if (mod.enabled) {
                g.fill(contentX, my, contentX + 2, my + cardH, t.primary)
            }

            // Title & Badge
            val maxTitleW = (contentW - 76).coerceAtLeast(60)
            g.text(this.font, clipText(mod.name, maxTitleW), contentX + 10, my + 8, t.text, false)
            if (mod.isExtension) {
                val badge = mod.extensionBadge ?: "+"
                val bx = (contentX + 16 + this.font.width(mod.name)).coerceAtMost(contentX + contentW - 86)
                g.fill(bx, my + 6, bx + this.font.width(badge) + 8, my + 18, t.secondary)
                g.text(this.font, badge, bx + 4, my + 8, t.primary, false)
            }
            g.text(this.font, clipText(mod.description, contentW - 20), contentX + 10, my + 22, t.textMuted, false)

            // Flat Toggle Pill
            val togX = contentX + contentW - 56
            val togY = my + 10
            g.fill(togX, togY, togX + 34, togY + 14, if (mod.enabled) t.primary else t.surfaceRecessed)
            drawBorder(g, togX, togY, 34, 14, t.border)
            val knobX = if (mod.enabled) togX + 22 else togX + 2
            g.fill(knobX, togY + 2, knobX + 10, togY + 12, t.text)

            if (mod.settings.isNotEmpty()) {
                g.text(this.font, if (expanded) "v" else ">", contentX + contentW - 16, my + 13, t.textMuted, false)
            }

            var sy = my + 42
            for (s in visibleSettings) {
                drawSettingRow(g, s, contentX + 14, sy, contentW - 24)
                sy += 24
            }

            my += cardH + 8
        }

        g.disableScissor()

        // Status Footer
        val footY = winY + winH - footerH
        g.fill(winX, footY, winX + winW, winY + winH, t.surfaceRecessed)
        g.fill(winX, footY, winX + winW, footY + 1, t.border)
        val extLoaded = extCats.isNotEmpty()
        val extLabel = if (extLoaded) "Skyline+ Active" else "Legit Core"
        val statusLine = "$extLabel  |  Scammers: ${ScammerRegistry.count()}  |  BZ Flags: ${MarketCache.flaggedBazaar.size}  |  AH Snipes: ${MarketCache.recentAhSnipes.size}"
        g.text(this.font, clipText(statusLine, winW - 20), winX + 10, footY + 6, t.textMuted, false)

        // Theme Picker Popover (drawn on top)
        if (themeMenuOpen) {
            val popW = sideW - 16
            val popH = ThemeRegistry.presets.size * 20 + 8
            val popX = winX + 8
            val popY = themeBtnY - popH - 4
            g.fill(popX, popY, popX + popW, popY + popH, t.surface)
            drawBorder(g, popX, popY, popW, popH, t.primary)

            var py = popY + 4
            for (preset in ThemeRegistry.presets) {
                val isSel = preset.id == t.id
                val hov = mouseX in popX..(popX + popW) && mouseY in py..(py + 18)
                if (isSel || hov) g.fill(popX + 2, py, popX + popW - 2, py + 18, t.surfaceAlt)
                g.fill(popX + 6, py + 5, popX + 14, py + 13, preset.primary)
                g.text(this.font, preset.name, popX + 18, py + 5, if (isSel) t.text else t.textMuted, false)
                py += 20
            }
        }
    }

    private fun drawCategoryRow(g: GuiGraphicsExtractor, cat: CategoryDescriptor, x: Int, y: Int, w: Int, mx: Int, my: Int) {
        val t = ThemeRegistry.active
        val active = searchQuery.isBlank() && selectedCategoryId == cat.id
        val hovered = mx in x..(x + w) && my in y..(y + 20)
        if (active || hovered) {
            g.fill(x, y, x + w, y + 20, t.surfaceAlt)
        }
        if (active) {
            g.fill(x, y + 3, x + 2, y + 17, t.primary)
        }
        val label = if (cat.isExtension) "[+] ${cat.name}" else "${cat.iconGlyph} ${cat.name}"
        g.text(this.font, clipText(label, w - 12), x + 8, y + 6, if (active) t.text else t.textMuted, false)
    }

    private fun drawSettingRow(g: GuiGraphicsExtractor, s: SettingDescriptor<*>, x: Int, y: Int, w: Int) {
        val t = ThemeRegistry.active
        g.text(this.font, s.name, x, y + 5, t.text, false)
        when (s) {
            is SettingDescriptor.Toggle -> {
                val bx = x + w - 28
                g.fill(bx, y + 3, bx + 26, y + 15, if (s.value) t.primary else t.surfaceRecessed)
                drawBorder(g, bx, y + 3, 26, 12, t.border)
            }
            is SettingDescriptor.Slider -> {
                val slX = x + w - 140
                val slW = 90
                val pct = ((s.value - s.min) / (s.max - s.min)).coerceIn(0.0, 1.0)
                g.fill(slX, y + 8, slX + slW, y + 12, t.surfaceRecessed)
                g.fill(slX, y + 8, slX + (slW * pct).toInt(), y + 12, t.primary)
                val valText = "${String.format("%.1f", s.value).removeSuffix(".0")}${s.suffix}"
                g.text(this.font, valText, slX + slW + 6, y + 5, t.textMuted, false)
            }
            is SettingDescriptor.Dropdown -> {
                val dx = x + w - 110
                g.fill(dx, y + 2, dx + 108, y + 16, t.surfaceRecessed)
                drawBorder(g, dx, y + 2, 108, 14, t.border)
                g.text(this.font, s.value, dx + 6, y + 5, t.primary, false)
            }
            is SettingDescriptor.ActionButton -> {
                val bx = x + w - 100
                g.fill(bx, y + 2, bx + 98, y + 16, t.secondary)
                drawBorder(g, bx, y + 2, 98, 14, t.border)
                g.text(this.font, s.buttonLabel, bx + 8, y + 5, t.text, false)
            }
        }
    }

    override fun mouseClicked(event: MouseButtonEvent, doubleClick: Boolean): Boolean {
        val mx = event.x().toInt()
        val my = event.y().toInt()
        val themeBtnY = winY + winH - footerH - 26

        // Handle Theme Popover clicks first
        if (themeMenuOpen) {
            val popW = sideW - 16
            val popH = ThemeRegistry.presets.size * 20 + 8
            val popX = winX + 8
            val popY = themeBtnY - popH - 4
            if (mx in popX..(popX + popW) && my in popY..(popY + popH)) {
                var py = popY + 4
                for (preset in ThemeRegistry.presets) {
                    if (my in py..(py + 18)) {
                        ThemeRegistry.select(preset.id)
                        themeMenuOpen = false
                        SkylineConfig.save()
                        return true
                    }
                    py += 20
                }
            }
            themeMenuOpen = false
        }

        // Search box focus
        val sbX = winX + sideW + 8
        val pillW = 76
        val sbW = (winW - sideW - pillW - 44).coerceAtLeast(60)
        val sbY = winY + 5
        searchFocused = mx in sbX..(sbX + sbW) && my in sbY..(sbY + 22)

        // Offline pill
        val pillX = winX + winW - pillW - 32
        if (mx in pillX..(pillX + pillW) && my in sbY..(sbY + 22)) {
            NetworkGate.cycleMode()
            SkylineConfig.save()
            return true
        }

        // Close button
        val closeX = winX + winW - 28
        if (mx in closeX..(closeX + 20) && my in sbY..(sbY + 22)) {
            onClose()
            return true
        }

        // Sidebar buttons
        val hudBtnY = winY + winH - footerH - 50
        if (mx in (winX + 8)..(winX + sideW - 8) && my in hudBtnY..(hudBtnY + 20)) {
            this.minecraft.gui.setScreen(HudEditScreen())
            return true
        }
        if (mx in (winX + 8)..(winX + sideW - 8) && my in themeBtnY..(themeBtnY + 20)) {
            themeMenuOpen = !themeMenuOpen
            return true
        }

        // Categories
        var cy = winY + topBarH + 10
        val coreCats = SkylineRegistry.categories.filter { !it.isExtension }
        val extCats = SkylineRegistry.categories.filter { it.isExtension }
        for (cat in coreCats) {
            if (mx in (winX + 6)..(winX + sideW - 6) && my in cy..(cy + 20)) {
                selectedCategoryId = cat.id
                searchQuery = ""
                scrollOffset = 0
                return true
            }
            cy += 22
        }
        if (extCats.isNotEmpty()) {
            cy += 22
            for (cat in extCats) {
                if (mx in (winX + 6)..(winX + sideW - 6) && my in cy..(cy + 20)) {
                    selectedCategoryId = cat.id
                    searchQuery = ""
                    scrollOffset = 0
                    return true
                }
                cy += 22
            }
        }

        // Module cards & settings
        val contentX = winX + sideW + 10
        val contentY = winY + topBarH + 8
        val contentW = winW - sideW - 20
        val items = if (searchQuery.isNotBlank()) {
            SkylineRegistry.searchModules(searchQuery).map { it.second }
        } else {
            SkylineRegistry.modulesByCategory[selectedCategoryId].orEmpty()
        }

        var cardY = contentY - scrollOffset + if (searchQuery.isNotBlank()) 16 else 0
        for (mod in items) {
            val expanded = expandedModules.contains(mod.id)
            val visibleSettings = if (expanded) mod.settings.filter { it.visibleWhen() } else emptyList()
            val cardH = 44 + visibleSettings.size * 24

            if (mx in contentX..(contentX + contentW) && my in cardY..(cardY + 40)) {
                val togX = contentX + contentW - 56
                if (mx in togX..(togX + 34)) {
                    mod.enabled = !mod.enabled
                    SkylineConfig.save()
                } else if (mod.settings.isNotEmpty()) {
                    if (expanded) expandedModules.remove(mod.id) else expandedModules.add(mod.id)
                }
                return true
            }

            var sy = cardY + 42
            for (s in visibleSettings) {
                if (my in sy..(sy + 20) && mx in contentX..(contentX + contentW)) {
                    when (s) {
                        is SettingDescriptor.Toggle -> {
                            s.value = !s.value
                            SkylineConfig.save()
                        }
                        is SettingDescriptor.Slider -> {
                            val slX = contentX + 14 + (contentW - 24) - 140
                            draggingSlider = s
                            sliderBounds = Triple(slX, 90, sy)
                            updateSliderFromMouse(mx)
                        }
                        is SettingDescriptor.Dropdown -> {
                            val idx = s.options.indexOf(s.value)
                            s.value = s.options[(idx + 1) % s.options.size]
                            if (s.id == "offline_mode") {
                                OfflineMode.entries.firstOrNull { it.displayName == s.value }?.let { NetworkGate.mode = it }
                            }
                            SkylineConfig.save()
                        }
                        is SettingDescriptor.ActionButton -> {
                            s.onClick()
                            SkylineConfig.save()
                        }
                    }
                    return true
                }
                sy += 24
            }
            cardY += cardH + 8
        }

        return super.mouseClicked(event, doubleClick)
    }

    override fun mouseDragged(event: MouseButtonEvent, dragX: Double, dragY: Double): Boolean {
        if (draggingSlider != null) {
            updateSliderFromMouse(event.x().toInt())
            return true
        }
        return super.mouseDragged(event, dragX, dragY)
    }

    override fun mouseReleased(event: MouseButtonEvent): Boolean {
        if (draggingSlider != null) {
            draggingSlider = null
            sliderBounds = null
            SkylineConfig.save()
            return true
        }
        return super.mouseReleased(event)
    }

    private fun updateSliderFromMouse(mx: Int) {
        val slider = draggingSlider ?: return
        val (slX, slW, _) = sliderBounds ?: return
        val pct = ((mx - slX).toDouble() / slW).coerceIn(0.0, 1.0)
        val raw = slider.min + pct * (slider.max - slider.min)
        val stepped = Math.round(raw / slider.step) * slider.step
        slider.value = stepped.coerceIn(slider.min, slider.max)
    }

    override fun mouseScrolled(mouseX: Double, mouseY: Double, horizontalAmount: Double, verticalAmount: Double): Boolean {
        scrollOffset = (scrollOffset - (verticalAmount * 18).toInt()).coerceAtLeast(0)
        return true
    }

    override fun keyPressed(event: KeyEvent): Boolean {
        if (event.key() == GLFW.GLFW_KEY_F && event.hasControlDown()) {
            searchFocused = true
            return true
        }
        if (searchFocused && event.key() == GLFW.GLFW_KEY_BACKSPACE && searchQuery.isNotEmpty()) {
            searchQuery = searchQuery.dropLast(1)
            return true
        }
        return super.keyPressed(event)
    }

    override fun charTyped(event: CharacterEvent): Boolean {
        if (searchFocused && event.codepoint() >= 32) {
            searchQuery += event.codepointAsString()
            scrollOffset = 0
            return true
        }
        return super.charTyped(event)
    }

    override fun onClose() {
        SkylineConfig.save()
        super.onClose()
    }

    private fun clipText(text: String, maxWidth: Int): String {
        if (maxWidth <= 8 || this.font.width(text) <= maxWidth) return text
        val ellipsisW = this.font.width("...")
        return this.font.plainSubstrByWidth(text, (maxWidth - ellipsisW).coerceAtLeast(0)) + "..."
    }

    private fun drawBorder(g: GuiGraphicsExtractor, x: Int, y: Int, w: Int, h: Int, color: Int) {
        g.fill(x, y, x + w, y + 1, color)
        g.fill(x, y + h - 1, x + w, y + h, color)
        g.fill(x, y, x + 1, y + h, color)
        g.fill(x + w - 1, y, x + w, y + h, color)
    }
}
