package dev.skylinemod.skyline

import com.mojang.blaze3d.platform.InputConstants
import com.mojang.brigadier.arguments.StringArgumentType
import dev.skylinemod.skyline.config.SkylineConfig
import dev.skylinemod.skyline.economy.MarketPoller
import dev.skylinemod.skyline.economy.scam.ScammerRegistry
import dev.skylinemod.skyline.net.NetworkGate
import dev.skylinemod.skyline.ui.HudEditScreen
import dev.skylinemod.skyline.ui.SkylineHudRenderer
import dev.skylinemod.skyline.ui.UnifiedSettingsScreen
import net.fabricmc.api.ClientModInitializer
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback
import net.fabricmc.fabric.api.client.command.v2.ClientCommands
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry
import net.minecraft.client.KeyMapping
import net.minecraft.network.chat.Component
import net.minecraft.resources.Identifier
import org.lwjgl.glfw.GLFW
import org.slf4j.LoggerFactory

object SkylineClient : ClientModInitializer {
    private val logger = LoggerFactory.getLogger("Skyline")
    private lateinit var openGuiKey: KeyMapping

    override fun onInitializeClient() {
        SkylineRegistry.initialize()
        SkylineConfig.load()
        MarketPoller.start()

        HudElementRegistry.addLast(Identifier.fromNamespaceAndPath("skyline", "hud"), SkylineHudRenderer::render)

        openGuiKey = KeyMappingHelper.registerKeyMapping(
            KeyMapping("key.skyline.open_gui", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, KeyMapping.Category.MISC)
        )

        ClientTickEvents.END_CLIENT_TICK.register { client ->
            while (openGuiKey.consumeClick()) {
                client.gui.setScreen(UnifiedSettingsScreen())
            }
        }

        ClientReceiveMessageEvents.MODIFY_GAME.register { message, _ ->
            val highlightEnabled = SkylineRegistry.allModules()
                .firstOrNull { it.id == "scam_guard" }?.enabled == true
            if (!highlightEnabled) return@register message
            ScammerRegistry.highlightIfScammerPresent(message) ?: message
        }

        ClientCommandRegistrationCallback.EVENT.register { dispatcher, _ ->
            dispatcher.register(
                ClientCommands.literal("skyline")
                    .executes { ctx ->
                        ctx.source.client.execute {
                            ctx.source.client.gui.setScreen(UnifiedSettingsScreen())
                        }
                        1
                    }
                    .then(ClientCommands.literal("hud").executes { ctx ->
                        ctx.source.client.execute {
                            ctx.source.client.gui.setScreen(HudEditScreen())
                        }
                        1
                    })
                    .then(ClientCommands.literal("offline").executes { ctx ->
                        val next = NetworkGate.cycleMode()
                        SkylineConfig.save()
                        ctx.source.sendFeedback(Component.literal("§b[Skyline] §fNetwork mode: §e${next.displayName}"))
                        1
                    })
                    .then(
                        ClientCommands.literal("report")
                            .then(
                                ClientCommands.argument("ign", StringArgumentType.word())
                                    .then(
                                        ClientCommands.argument("reason", StringArgumentType.greedyString())
                                            .executes { ctx ->
                                                val ign = StringArgumentType.getString(ctx, "ign")
                                                val reason = StringArgumentType.getString(ctx, "reason")
                                                ctx.source.sendFeedback(
                                                    Component.literal("§b[Skyline] §7Queued report for §f$ign §7(OfflineMode: ${NetworkGate.mode.displayName}).")
                                                )
                                                1
                                            }
                                    )
                            )
                    )
            )
        }

        logger.info("Skyline initialized ({} modules across {} categories)",
            SkylineRegistry.allModules().size, SkylineRegistry.categories.size)
    }
}
