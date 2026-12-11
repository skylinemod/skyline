package dev.skylinemod.skyline.ui

import dev.skylinemod.skyline.SkylineRegistry
import dev.skylinemod.skyline.api.HudWidgetDescriptor
import dev.skylinemod.skyline.config.SkylineConfig
import dev.skylinemod.skyline.ui.theme.ThemeRegistry
import net.minecraft.client.gui.GuiGraphicsExtractor
import net.minecraft.client.gui.screens.Screen
import net.minecraft.client.input.MouseButtonEvent
import net.minecraft.network.chat.Component

/**
 * Interactive drag-and-drop HUD Editor with center snap guides and scroll-to-scale.
 */
class HudEditScreen : Screen(Component.literal("Skyline HUD Editor")) {

    private var dragging: HudWidgetDescriptor? = null
    private var dragOffX = 0
    private var dragOffY = 0
    private var snapCenterX = false
    private var snapCenterY = false

    override fun extractBackground(g: GuiGraphicsExtractor, mouseX: Int, mouseY: Int, partialTick: Float) {
        g.fill(0, 0, this.width, this.height, 0x88000000.toInt())
    }

    override fun extractRenderState(g: GuiGraphicsExtractor, mouseX: Int, mouseY: Int, partialTick: Float) {
        super.extractRenderState(g, mouseX, mouseY, partialTick)
        val t = ThemeRegistry.active

        g.text(this.font, "Skyline HUD Editor  |  Drag to move · Scroll to scale · ESC to save", 12, 10, t.textMuted, false)

        if (snapCenterX) g.fill(this.width / 2, 0, this.width / 2 + 1, this.height, t.primary)
        if (snapCenterY) g.fill(0, this.height / 2, this.width, this.height / 2 + 1, t.primary)

        for (w in SkylineRegistry.hudWidgets) {
            val scaledW = (w.width * w.scale).toInt()
            val scaledH = (w.height * w.scale).toInt()
            g.fill(w.x, w.y, w.x + scaledW, w.y + scaledH, t.surface)
            val borderColor = if (dragging == w) t.primary else t.border
            g.fill(w.x, w.y, w.x + scaledW, w.y + 1, borderColor)
            g.fill(w.x, w.y + scaledH - 1, w.x + scaledW, w.y + scaledH, borderColor)
            g.fill(w.x, w.y, w.x + 1, w.y + scaledH, borderColor)
            g.fill(w.x + scaledW - 1, w.y, w.x + scaledW, w.y + scaledH, borderColor)

            g.text(this.font, "${w.label} (${String.format("%.1fx", w.scale)})", w.x + 6, w.y + 5, t.primary, false)
            var ly = w.y + 18
            for (line in w.sampleLines) {
                if (ly + 10 <= w.y + scaledH) {
                    g.text(this.font, line, w.x + 6, ly, t.text, false)
                }
                ly += 11
            }
        }
    }

    override fun mouseClicked(event: MouseButtonEvent, doubleClick: Boolean): Boolean {
        val mx = event.x().toInt()
        val my = event.y().toInt()
        for (w in SkylineRegistry.hudWidgets.reversed()) {
            val scaledW = (w.width * w.scale).toInt()
            val scaledH = (w.height * w.scale).toInt()
            if (mx in w.x..(w.x + scaledW) && my in w.y..(w.y + scaledH)) {
                dragging = w
                dragOffX = mx - w.x
                dragOffY = my - w.y
                return true
            }
        }
        return super.mouseClicked(event, doubleClick)
    }

    override fun mouseDragged(event: MouseButtonEvent, dragX: Double, dragY: Double): Boolean {
        val w = dragging ?: return super.mouseDragged(event, dragX, dragY)
        val scaledW = (w.width * w.scale).toInt()
        val scaledH = (w.height * w.scale).toInt()
        var nx = (event.x().toInt() - dragOffX).coerceIn(0, (this.width - scaledW).coerceAtLeast(0))
        var ny = (event.y().toInt() - dragOffY).coerceIn(0, (this.height - scaledH).coerceAtLeast(0))

        val centerX = nx + scaledW / 2
        val centerY = ny + scaledH / 2
        snapCenterX = kotlin.math.abs(centerX - this.width / 2) <= 6
        snapCenterY = kotlin.math.abs(centerY - this.height / 2) <= 6
        if (snapCenterX) nx = this.width / 2 - scaledW / 2
        if (snapCenterY) ny = this.height / 2 - scaledH / 2

        w.x = nx
        w.y = ny
        return true
    }

    override fun mouseReleased(event: MouseButtonEvent): Boolean {
        if (dragging != null) {
            dragging = null
            snapCenterX = false
            snapCenterY = false
            SkylineConfig.save()
            return true
        }
        return super.mouseReleased(event)
    }

    override fun mouseScrolled(mouseX: Double, mouseY: Double, horizontalAmount: Double, verticalAmount: Double): Boolean {
        val mx = mouseX.toInt()
        val my = mouseY.toInt()
        for (w in SkylineRegistry.hudWidgets.reversed()) {
            val scaledW = (w.width * w.scale).toInt()
            val scaledH = (w.height * w.scale).toInt()
            if (mx in w.x..(w.x + scaledW) && my in w.y..(w.y + scaledH)) {
                w.scale = (w.scale + (verticalAmount.toFloat() * 0.1f)).coerceIn(0.5f, 2.5f)
                SkylineConfig.save()
                return true
            }
        }
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount)
    }

    override fun onClose() {
        SkylineConfig.save()
        super.onClose()
    }
}
