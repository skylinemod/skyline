package dev.skylinemod.skyline.economy.scam

import com.google.gson.JsonObject
import com.google.gson.JsonParser
import dev.skylinemod.skyline.net.EndpointCategory
import dev.skylinemod.skyline.net.SkylineHttpClient
import net.minecraft.network.chat.Component
import net.minecraft.network.chat.HoverEvent
import net.minecraft.network.chat.MutableComponent
import net.minecraft.network.chat.Style
import net.minecraft.network.chat.TextColor
import java.nio.file.Files
import java.nio.file.Path
import java.util.concurrent.ConcurrentHashMap

data class ScammerEntry(
    val uuid: String,
    val name: String,
    val reason: String,
    val severity: String = "HIGH",
    val source: String = "skyline-official"
)

object ScammerRegistry {
    const val BRIGHT_RED_RGB = 0xFF3B30
    private val byUuid = ConcurrentHashMap<String, ScammerEntry>()
    private val byIgnLower = ConcurrentHashMap<String, ScammerEntry>()
    private val wordRegex = Regex("\\b[A-Za-z0-9_]{3,16}\\b")

    fun normalizeUuid(raw: String): String = raw.trim().replace("-", "").lowercase()

    fun clear() {
        byUuid.clear()
        byIgnLower.clear()
    }

    fun register(entry: ScammerEntry) {
        val normUuid = normalizeUuid(entry.uuid)
        if (normUuid.length == 32) {
            byUuid[normUuid] = entry.copy(uuid = normUuid)
        }
        if (entry.name.isNotBlank()) {
            byIgnLower[entry.name.lowercase()] = entry.copy(uuid = normUuid)
        }
    }

    fun findByUuid(uuid: String): ScammerEntry? = byUuid[normalizeUuid(uuid)]

    fun findByIgn(ign: String): ScammerEntry? = byIgnLower[ign.trim().lowercase()]

    fun count(): Int = byUuid.size.coerceAtLeast(byIgnLower.size)

    fun parseCommunityJson(jsonText: String, defaultSource: String): Int {
        var added = 0
        val root = JsonParser.parseString(jsonText)
        if (root.isJsonObject) {
            val obj = root.asJsonObject
            val blacklists = obj.getAsJsonObject("blacklists")
            if (blacklists != null) {
                for ((keyUuid, el) in blacklists.entrySet()) {
                    if (!el.isJsonObject) continue
                    val item = el.asJsonObject
                    val uuid = item.get("uuid")?.asString ?: keyUuid
                    val name = item.get("name")?.asString ?: continue
                    val reason = item.get("reason")?.asString ?: "Flagged scammer"
                    val severity = item.get("severity")?.asString ?: "HIGH"
                    val source = item.get("source")?.asString ?: defaultSource
                    register(ScammerEntry(uuid, name, reason, severity, source))
                    added++
                }
            }
        } else if (root.isJsonArray) {
            for (el in root.asJsonArray) {
                if (!el.isJsonObject) continue
                val item = el.asJsonObject
                val uuid = item.get("uuid")?.asString ?: ""
                val name = item.get("name")?.asString ?: item.get("ign")?.asString ?: continue
                val reason = item.get("reason")?.asString ?: "Flagged scammer"
                val severity = item.get("severity")?.asString ?: "HIGH"
                val source = item.get("source")?.asString ?: defaultSource
                register(ScammerEntry(uuid, name, reason, severity, source))
                added++
            }
        }
        return added
    }

    fun syncFromUrl(url: String, category: EndpointCategory, sourceName: String): Result<Int> {
        return SkylineHttpClient.getString(url, category).mapCatching { body ->
            parseCommunityJson(body, sourceName)
        }
    }

    fun importLocalFile(path: Path, sourceName: String = "local-import"): Result<Int> = runCatching {
        parseCommunityJson(Files.readString(path), sourceName)
    }

    fun submitReport(
        backendBaseUrl: String,
        targetUuid: String,
        targetIgn: String,
        reason: String,
        evidenceNote: String = ""
    ): Result<String> {
        val payload = JsonObject().apply {
            addProperty("target_uuid", normalizeUuid(targetUuid))
            addProperty("target_ign", targetIgn.trim())
            addProperty("reason", reason.trim())
            addProperty("evidence_note", evidenceNote.trim())
        }
        val cleanBase = backendBaseUrl.trimEnd('/')
        return SkylineHttpClient.postJson(
            "$cleanBase/v1/reports",
            payload.toString(),
            EndpointCategory.SKYLINE_BACKEND
        )
    }

    /**
     * Checks an incoming chat message for known scammer IGNs and returns a highlighted
     * Component in bright red (#FF3B30) with hover details if any match is found.
     */
    fun highlightIfScammerPresent(original: Component): Component? {
        val raw = original.string
        val matches = wordRegex.findAll(raw)
            .mapNotNull { m -> findByIgn(m.value)?.let { m.value to it } }
            .toList()
        if (matches.isEmpty()) return null

        val (_, primary) = matches.first()
        val hoverText = Component.literal(
            "§c§lSCAMMER WARNING\n" +
                "§7Player: §f${primary.name}\n" +
                "§7Severity: §c${primary.severity}\n" +
                "§7Reason: §e${primary.reason}\n" +
                "§7Source: §b${primary.source}"
        )
        val badgeStyle = Style.EMPTY
            .withColor(TextColor.fromRgb(BRIGHT_RED_RGB))
            .withBold(true)
            .withHoverEvent(HoverEvent.ShowText(hoverText))

        val out: MutableComponent = Component.literal("[SCAMMER: ${primary.name}] ").setStyle(badgeStyle)
        out.append(original)
        return out
    }
}
