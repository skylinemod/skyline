package dev.skylinemod.skyline.ui.theme

/**
 * Color tokens mapped directly from assets/omni-ui-pack/tokens.json.
 * Defaults to "Obsidian Flat" (pro-obsidian-dark) — sleek, modern, flat dark mode.
 */
data class ThemeTokens(
    val id: String,
    val name: String,
    val bg: Int,
    val surface: Int,
    val surfaceAlt: Int,
    val surfaceRecessed: Int,
    val border: Int,
    val text: Int,
    val textMuted: Int,
    val primary: Int,
    val secondary: Int,
    val danger: Int = 0xFFFF3B30.toInt(),
    val warning: Int = 0xFFF59E0B.toInt(),
    val success: Int = 0xFF10B981.toInt()
)

object ThemeRegistry {
    val presets: List<ThemeTokens> = listOf(
        ThemeTokens(
            id = "obsidian-flat",
            name = "Obsidian Flat",
            bg = 0xEB090C12.toInt(),
            surface = 0xFF131823.toInt(),
            surfaceAlt = 0xFF1A2130.toInt(),
            surfaceRecessed = 0xFF0B0F17.toInt(),
            border = 0xFF273145.toInt(),
            text = 0xFFF1F5F9.toInt(),
            textMuted = 0xFF94A3B8.toInt(),
            primary = 0xFF6366F1.toInt(),
            secondary = 0xFF1E2636.toInt()
        ),
        ThemeTokens(
            id = "matte-carbon",
            name = "Matte Carbon",
            bg = 0xEB141619.toInt(),
            surface = 0xFF1F2227.toInt(),
            surfaceAlt = 0xFF282C33.toInt(),
            surfaceRecessed = 0xFF121417.toInt(),
            border = 0xFF353A44.toInt(),
            text = 0xFFEAECEF.toInt(),
            textMuted = 0xFF8E96A4.toInt(),
            primary = 0xFFD97706.toInt(),
            secondary = 0xFF24282F.toInt()
        ),
        ThemeTokens(
            id = "frosted-slate",
            name = "Frosted Slate",
            bg = 0xEB0B1120.toInt(),
            surface = 0xFF1E293B.toInt(),
            surfaceAlt = 0xFF334155.toInt(),
            surfaceRecessed = 0xFF0F172A.toInt(),
            border = 0xFF64748B.toInt(),
            text = 0xFFF8FAFC.toInt(),
            textMuted = 0xFF94A3B8.toInt(),
            primary = 0xFF3B82F6.toInt(),
            secondary = 0xFF334155.toInt()
        ),
        ThemeTokens(
            id = "cyber-neon",
            name = "Cyber Neon",
            bg = 0xEB05060D.toInt(),
            surface = 0xFF0C1021.toInt(),
            surfaceAlt = 0xFF131933.toInt(),
            surfaceRecessed = 0xFF060812.toInt(),
            border = 0xFF00F0FF.toInt(),
            text = 0xFFE6FAFF.toInt(),
            textMuted = 0xFF7DA5C4.toInt(),
            primary = 0xFF00B8D4.toInt(),
            secondary = 0xFF111730.toInt()
        ),
        ThemeTokens(
            id = "gothic-crimson",
            name = "Gothic Crimson",
            bg = 0xEB0B080A.toInt(),
            surface = 0xFF1A1216.toInt(),
            surfaceAlt = 0xFF261A20.toInt(),
            surfaceRecessed = 0xFF080507.toInt(),
            border = 0xFF8A1C24.toInt(),
            text = 0xFFF5E6E8.toInt(),
            textMuted = 0xFFA3858A.toInt(),
            primary = 0xFF991B1B.toInt(),
            secondary = 0xFF211A1E.toInt()
        ),
        ThemeTokens(
            id = "swiss-flat",
            name = "Swiss Flat",
            bg = 0xEBF4F4F0.toInt(),
            surface = 0xFFFFFFFF.toInt(),
            surfaceAlt = 0xFFEAEAE4.toInt(),
            surfaceRecessed = 0xFFDCDCD4.toInt(),
            border = 0xFF111111.toInt(),
            text = 0xFF111111.toInt(),
            textMuted = 0xFF525252.toInt(),
            primary = 0xFFE63946.toInt(),
            secondary = 0xFF1D3557.toInt()
        )
    )

    @Volatile
    var active: ThemeTokens = presets.first()
        private set

    fun select(id: String): ThemeTokens {
        active = presets.firstOrNull { it.id == id } ?: presets.first()
        return active
    }

    fun cycleNext(): ThemeTokens {
        val idx = presets.indexOfFirst { it.id == active.id }.coerceAtLeast(0)
        active = presets[(idx + 1) % presets.size]
        return active
    }
}
