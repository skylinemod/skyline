package dev.skylinemod.skyline

import com.mojang.blaze3d.platform.InputConstants
import dev.skylinemod.skyline.config.SkylineConfig
import dev.skylinemod.skyline.net.NetworkGate
import dev.skylinemod.skyline.ui.HudEditScreen
import dev.skylinemod.skyline.ui.UnifiedSettingsScreen
import net.fabricmc.api.ClientModInitializer
import net.fabricmc.fabric.api.client.command.v2.ClientCommandRegistrationCallback
import net.fabricmc.fabric.api.client.command.v2.ClientCommands
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper
import net.minecraft.client.KeyMapping
import net.minecraft.network.chat.Component
import org.lwjgl.glfw.GLFW
import org.slf4j.LoggerFactory

object SkylineClient : ClientModInitializer {
    private val logger = LoggerFactory.getLogger("Skyline")
    private lateinit var openGuiKey: KeyMapping

    override fun onInitializeClient() {
        SkylineRegistry.initialize()
        SkylineConfig.load()

        openGuiKey = KeyMappingHelper.registerKeyMapping(
            KeyMapping("key.skyline.open_gui", InputConstants.Type.KEYSYM, GLFW.GLFW_KEY_RIGHT_SHIFT, KeyMapping.Category.MISC)
        )

        ClientTickEvents.END_CLIENT_TICK.register { client ->
            while (openGuiKey.consumeClick()) {
                client.gui.setScreen(UnifiedSettingsScreen())
            }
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
            )
        }

        logger.info("Skyline initialized ({} modules across {} categories)",
            SkylineRegistry.allModules().size, SkylineRegistry.categories.size)
    }
}
