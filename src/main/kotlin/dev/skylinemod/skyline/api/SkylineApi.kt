package dev.skylinemod.skyline.api

import java.util.concurrent.CopyOnWriteArrayList
import java.util.function.Consumer

/**
 * Public MIT-licensed Service Provider Interface for Skyline extensions.
 * Extensions declare the `"skyline-extension"` entrypoint in `fabric.mod.json`.
 */
interface SkylineExtension {
    val id: String
    val displayName: String
    val version: String
    fun onRegister(registry: ExtensionRegistry)
}

interface ExtensionRegistry {
    fun registerCategory(category: CategoryDescriptor)
    fun registerModule(categoryId: String, module: ModuleDescriptor)
    fun registerHudWidget(widget: HudWidgetDescriptor)
    fun eventBus(): SkylineEventBus
}

data class CategoryDescriptor(
    val id: String,
    val name: String,
    val iconGlyph: String = "*",
    val isExtension: Boolean = false,
    val extensionBadge: String? = null
)

data class ModuleDescriptor(
    val id: String,
    val name: String,
    val description: String,
    val tags: List<String> = emptyList(),
    var enabled: Boolean = false,
    var keyCode: Int = -1,
    val settings: MutableList<SettingDescriptor<*>> = mutableListOf(),
    val isExtension: Boolean = false,
    val extensionBadge: String? = null
)

sealed class SettingDescriptor<T>(
    val id: String,
    val name: String,
    val description: String,
    open var value: T,
    val visibleWhen: () -> Boolean = { true }
) {
    class Toggle(
        id: String,
        name: String,
        description: String,
        override var value: Boolean,
        visibleWhen: () -> Boolean = { true }
    ) : SettingDescriptor<Boolean>(id, name, description, value, visibleWhen)

    class Slider(
        id: String,
        name: String,
        description: String,
        override var value: Double,
        val min: Double,
        val max: Double,
        val step: Double = 1.0,
        val suffix: String = "",
        visibleWhen: () -> Boolean = { true }
    ) : SettingDescriptor<Double>(id, name, description, value, visibleWhen)

    class Dropdown(
        id: String,
        name: String,
        description: String,
        override var value: String,
        val options: List<String>,
        visibleWhen: () -> Boolean = { true }
    ) : SettingDescriptor<String>(id, name, description, value, visibleWhen)

    class ActionButton(
        id: String,
        name: String,
        description: String,
        val buttonLabel: String,
        val onClick: () -> Unit,
        visibleWhen: () -> Boolean = { true }
    ) : SettingDescriptor<Unit>(id, name, description, Unit, visibleWhen)
}

data class HudWidgetDescriptor(
    val id: String,
    val label: String,
    val moduleId: String,
    var x: Int,
    var y: Int,
    val width: Int,
    val height: Int,
    var scale: Float = 1.0f,
    val sampleLines: List<String> = listOf("Sample HUD")
)

/**
 * Emitted by Skyline's AH Sniper when a profitable BIN auction is detected.
 * Skyline itself is read-only / alert-only; extensions may subscribe to this event.
 */
data class AhSniperAlertEvent(
    val auctionUuid: String,
    val itemName: String,
    val itemId: String,
    val buyPrice: Long,
    val estimatedResale: Long,
    val netProfitAfterTax: Long,
    val roiPercent: Double
)

class SkylineEventBus {
    private val listeners = mutableMapOf<Class<*>, CopyOnWriteArrayList<Consumer<Any>>>()

    @Suppress("UNCHECKED_CAST")
    fun <T : Any> subscribe(eventType: Class<T>, listener: Consumer<T>) {
        listeners.computeIfAbsent(eventType) { CopyOnWriteArrayList() }.add(listener as Consumer<Any>)
    }

    fun post(event: Any) {
        listeners[event.javaClass]?.forEach { listener ->
            runCatching { listener.accept(event) }
        }
    }
}
