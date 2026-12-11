package dev.skylinemod.skyline

import dev.skylinemod.skyline.api.*
import dev.skylinemod.skyline.net.NetworkGate
import dev.skylinemod.skyline.net.OfflineMode
import dev.skylinemod.skyline.ui.theme.ThemeRegistry
import net.fabricmc.loader.api.FabricLoader
import org.slf4j.LoggerFactory

object SkylineRegistry : ExtensionRegistry {
    private val logger = LoggerFactory.getLogger("SkylineRegistry")
    private val bus = SkylineEventBus()

    val categories = mutableListOf<CategoryDescriptor>()
    val modulesByCategory = linkedMapOf<String, MutableList<ModuleDescriptor>>()
    val hudWidgets = mutableListOf<HudWidgetDescriptor>()

    fun initialize() {
        categories.clear()
        modulesByCategory.clear()
        hudWidgets.clear()

        registerBuiltInModules()
        discoverExtensions()
    }

    override fun registerCategory(category: CategoryDescriptor) {
        if (categories.none { it.id == category.id }) {
            categories.add(category)
            modulesByCategory.putIfAbsent(category.id, mutableListOf())
        }
    }

    override fun registerModule(categoryId: String, module: ModuleDescriptor) {
        modulesByCategory.computeIfAbsent(categoryId) { mutableListOf() }.add(module)
    }

    override fun registerHudWidget(widget: HudWidgetDescriptor) {
        if (hudWidgets.none { it.id == widget.id }) {
            hudWidgets.add(widget)
        }
    }

    override fun eventBus(): SkylineEventBus = bus

    fun allModules(): List<ModuleDescriptor> = modulesByCategory.values.flatten()

    fun searchModules(query: String): List<Pair<CategoryDescriptor, ModuleDescriptor>> {
        val q = query.trim().lowercase()
        if (q.isEmpty()) return emptyList()
        val results = mutableListOf<Pair<CategoryDescriptor, ModuleDescriptor>>()
        for (cat in categories) {
            val mods = modulesByCategory[cat.id].orEmpty()
            for (mod in mods) {
                val match = mod.name.lowercase().contains(q) ||
                    mod.description.lowercase().contains(q) ||
                    cat.name.lowercase().contains(q) ||
                    mod.tags.any { it.lowercase().contains(q) } ||
                    mod.settings.any { it.name.lowercase().contains(q) }
                if (match) results.add(cat to mod)
            }
        }
        return results
    }

    private fun registerBuiltInModules() {
        registerCategory(CategoryDescriptor("economy", "Economy & Anti-Scam", "$"))
        registerCategory(CategoryDescriptor("dungeons", "Dungeons", "D"))
        registerCategory(CategoryDescriptor("mining", "Mining", "M"))
        registerCategory(CategoryDescriptor("farming", "Garden & Foraging", "G"))
        registerCategory(CategoryDescriptor("fishing", "Fishing", "F"))
        registerCategory(CategoryDescriptor("slayers", "Slayers & Combat", "S"))
        registerCategory(CategoryDescriptor("qol", "General QOL", "Q"))

        registerModule(
            "economy",
            ModuleDescriptor(
                id = "bz_manip_detector",
                name = "Bazaar Manipulation Detector",
                description = "Detects abnormal spread, shallow order-book depth, and 7d EMA spikes.",
                tags = listOf("bazaar", "bz", "manipulation", "scam"),
                enabled = true,
                settings = mutableListOf(
                    SettingDescriptor.Slider("bz_min_spread", "Min Spread %", "Minimum bid-ask spread to flag", 35.0, 10.0, 200.0, 5.0, "%"),
                    SettingDescriptor.Slider("bz_ema_mult", "7d Baseline Mult", "Price multiplier vs 7-day average", 2.5, 1.5, 10.0, 0.25, "x"),
                    SettingDescriptor.Toggle("bz_tooltip", "Show Tooltip Badge", "Inject risk badge into item tooltips", true)
                )
            )
        )

        registerModule(
            "economy",
            ModuleDescriptor(
                id = "ah_profit_sniper",
                name = "AH Lowest-BIN Sniper (Alerts)",
                description = "Alerts on underpriced BINs after AH listing & claim taxes with clickable /viewauction.",
                tags = listOf("auction", "ah", "lbin", "flip", "profit"),
                enabled = true,
                settings = mutableListOf(
                    SettingDescriptor.Slider("ah_min_profit", "Min Net Profit (K)", "Minimum profit after AH taxes in thousands", 500.0, 50.0, 50000.0, 50.0, "K"),
                    SettingDescriptor.Slider("ah_min_roi", "Min ROI %", "Minimum return on investment", 15.0, 5.0, 200.0, 5.0, "%"),
                    SettingDescriptor.Toggle("ah_sound", "Alert Sound", "Play chime on profitable BIN alert", true)
                )
            )
        )

        registerModule(
            "economy",
            ModuleDescriptor(
                id = "scam_guard",
                name = "Scammer List & Trade Guard",
                description = "Highlights known scammers in bright red (#FF3B30) in chat/trades and checks trade value gaps.",
                tags = listOf("scam", "scammer", "trade", "chat", "report"),
                enabled = true,
                settings = mutableListOf(
                    SettingDescriptor.Toggle("scam_red_chat", "Red Chat Highlight", "Highlight known scammers in bright red", true),
                    SettingDescriptor.Toggle("scam_trade_warn", "Trade Collateral Guard", "Warn on manipulated or lopsided trades", true),
                    SettingDescriptor.Dropdown("offline_mode", "Network Privacy Mode", "Control Skyline server & API access", OfflineMode.ONLINE.displayName, OfflineMode.entries.map { it.displayName })
                )
            )
        )

        registerModule(
            "dungeons",
            ModuleDescriptor(
                id = "dungeon_map",
                name = "Legit Dungeon Map",
                description = "Clean minimap overlay with room status and secret counts.",
                tags = listOf("dungeon", "map", "secrets")
            )
        )

        registerModule(
            "mining",
            ModuleDescriptor(
                id = "mining_hud",
                name = "Commission & Powder HUD",
                description = "Displays active Dwarven/Glacite commissions, Mithril/Gemstone powder, and drill fuel.",
                tags = listOf("mining", "powder", "commissions")
            )
        )

        registerModule(
            "qol",
            ModuleDescriptor(
                id = "skyline_appearance",
                name = "Skyline UI & Theme",
                description = "Switch live flat dark-mode themes and manage HUD layout.",
                tags = listOf("theme", "ui", "obsidian", "offline"),
                enabled = true,
                settings = mutableListOf(
                    SettingDescriptor.ActionButton("cycle_theme", "Active Theme", "Cycle OmniUI theme preset", "Cycle Theme", onClick = {
                        ThemeRegistry.cycleNext()
                    }),
                    SettingDescriptor.ActionButton("cycle_offline", "Privacy Mode", "Toggle Online / Local Only / Offline", "Toggle Network", onClick = {
                        NetworkGate.cycleMode()
                    })
                )
            )
        )

        registerHudWidget(
            HudWidgetDescriptor(
                id = "economy_feed",
                label = "Economy & Scam Feed",
                moduleId = "ah_profit_sniper",
                x = 12,
                y = 12,
                width = 185,
                height = 46,
                sampleLines = listOf(
                    "AH SNIPE: Hyperion +182M (16% ROI)",
                    "BZ WARN: Manipulated (+240% | 48% spr)"
                )
            )
        )
    }

    private fun discoverExtensions() {
        val extensions = FabricLoader.getInstance().getEntrypoints("skyline-extension", SkylineExtension::class.java)
        for (ext in extensions) {
            runCatching {
                logger.info("Loading Skyline extension: {} ({}) v{}", ext.displayName, ext.id, ext.version)
                ext.onRegister(this)
            }.onFailure { err ->
                logger.error("Failed to load Skyline extension ${ext.id}", err)
            }
        }
    }
}
