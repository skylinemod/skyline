package dev.skylinemod.skyline.config

import com.google.gson.GsonBuilder
import com.google.gson.JsonObject
import com.google.gson.JsonParser
import dev.skylinemod.skyline.SkylineRegistry
import dev.skylinemod.skyline.api.SettingDescriptor
import dev.skylinemod.skyline.net.NetworkGate
import dev.skylinemod.skyline.net.OfflineMode
import dev.skylinemod.skyline.ui.theme.ThemeRegistry
import net.fabricmc.loader.api.FabricLoader
import java.nio.file.Files
import java.nio.file.Path

object SkylineConfig {
    private val gson = GsonBuilder().setPrettyPrinting().create()
    private val configPath: Path
        get() = FabricLoader.getInstance().configDir.resolve("skyline.json")

    fun save() {
        val root = JsonObject()
        root.addProperty("theme", ThemeRegistry.active.id)
        root.addProperty("offlineMode", NetworkGate.mode.name)

        val modulesJson = JsonObject()
        for (mod in SkylineRegistry.allModules()) {
            val mObj = JsonObject()
            mObj.addProperty("enabled", mod.enabled)
            mObj.addProperty("keyCode", mod.keyCode)
            val sObj = JsonObject()
            for (s in mod.settings) {
                when (s) {
                    is SettingDescriptor.Toggle -> sObj.addProperty(s.id, s.value)
                    is SettingDescriptor.Slider -> sObj.addProperty(s.id, s.value)
                    is SettingDescriptor.Dropdown -> sObj.addProperty(s.id, s.value)
                    is SettingDescriptor.ActionButton -> Unit
                }
            }
            mObj.add("settings", sObj)
            modulesJson.add(mod.id, mObj)
        }
        root.add("modules", modulesJson)

        val hudJson = JsonObject()
        for (w in SkylineRegistry.hudWidgets) {
            val wObj = JsonObject()
            wObj.addProperty("x", w.x)
            wObj.addProperty("y", w.y)
            wObj.addProperty("scale", w.scale)
            hudJson.add(w.id, wObj)
        }
        root.add("hud", hudJson)

        Files.createDirectories(configPath.parent)
        Files.writeString(configPath, gson.toJson(root))
    }

    fun load() {
        if (!Files.exists(configPath)) return
        runCatching {
            val root = JsonParser.parseString(Files.readString(configPath)).asJsonObject
            root.get("theme")?.asString?.let { ThemeRegistry.select(it) }
            root.get("offlineMode")?.asString?.let { name ->
                OfflineMode.entries.firstOrNull { it.name == name }?.let { NetworkGate.mode = it }
            }
            val modulesJson = root.getAsJsonObject("modules")
            if (modulesJson != null) {
                for (mod in SkylineRegistry.allModules()) {
                    val mObj = modulesJson.getAsJsonObject(mod.id) ?: continue
                    mObj.get("enabled")?.asBoolean?.let { mod.enabled = it }
                    mObj.get("keyCode")?.asInt?.let { mod.keyCode = it }
                    val sObj = mObj.getAsJsonObject("settings") ?: continue
                    for (s in mod.settings) {
                        val el = sObj.get(s.id) ?: continue
                        when (s) {
                            is SettingDescriptor.Toggle -> s.value = el.asBoolean
                            is SettingDescriptor.Slider -> s.value = el.asDouble
                            is SettingDescriptor.Dropdown -> s.value = el.asString
                            is SettingDescriptor.ActionButton -> Unit
                        }
                    }
                }
            }
            val hudJson = root.getAsJsonObject("hud")
            if (hudJson != null) {
                for (w in SkylineRegistry.hudWidgets) {
                    val wObj = hudJson.getAsJsonObject(w.id) ?: continue
                    wObj.get("x")?.asInt?.let { w.x = it }
                    wObj.get("y")?.asInt?.let { w.y = it }
                    wObj.get("scale")?.asFloat?.let { w.scale = it }
                }
            }
        }
    }
}
