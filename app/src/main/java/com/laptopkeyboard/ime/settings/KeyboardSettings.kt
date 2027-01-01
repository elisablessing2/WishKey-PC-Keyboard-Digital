package com.laptopkeyboard.ime.settings

import androidx.compose.ui.graphics.Color
import com.laptopkeyboard.ime.R
import com.laptopkeyboard.ime.model.FnKeyAction
import com.laptopkeyboard.ime.model.KeyCategory
import com.laptopkeyboard.ime.model.KeyClickEffect
import com.laptopkeyboard.ime.model.KeyClickSound
import com.laptopkeyboard.ime.model.KeyboardArrangement
import com.laptopkeyboard.ime.model.MetaKeyStyle
import com.laptopkeyboard.ime.model.ModifierKey
import kotlin.math.max
import kotlin.math.min
import kotlin.math.pow
import kotlin.math.roundToInt

enum class KeyboardFont(
    val title: String,
    val fontResId: Int?
) {
    SYSTEM_DEFAULT("System Sans (Default)", null),
    MONOSPACE("Monospace", null),
    BLUU_NEXT("BluuNext Titling", R.font.bluu_next_titling),
    COOLVETICA("Coolvetica", R.font.coolvetica_rg),
    LEMON_MILK("LEMON MILK", R.font.lemonmilk_regular),
    KOLAK("KOLAK", R.font.kolak),
    GAME_OF_SQUIDS("Game Of Squids", R.font.game_of_squids),
    CARENTRO("Carentro", R.font.carentro_demo)
}

enum class ThemePreset(
    val title: String,
    val r: Int,
    val g: Int,
    val b: Int,
    val brightness: Float
) {
    MIDNIGHT_SLATE("Midnight Slate", 30, 41, 59, 0.95f),
    OCEAN_BLUE("Ocean Blue", 29, 78, 216, 0.88f),
    EMERALD_PINE("Emerald Pine", 6, 95, 70, 0.92f),
    DEEP_CORAL("Deep Coral", 216, 55, 33, 0.95f),
    CRIMSON_DARK("Crimson Velvet", 159, 18, 57, 0.90f),
    ROYAL_VIOLET("Royal Violet", 91, 33, 182, 0.92f),
    SOFT_FROST("Soft Frost", 226, 232, 240, 0.98f),
    WARM_SAND("Warm Sand", 245, 224, 185, 0.96f),
    CUSTOM("Custom", 99, 102, 241, 0.95f)
}

enum class SettingsUiThemeMode(val title: String) {
    LIGHT("Light Mode"),
    DARK("Dark Mode"),
    SYSTEM("Follow System");

    fun nextMode(): SettingsUiThemeMode = when (this) {
        LIGHT -> DARK
        DARK -> SYSTEM
        SYSTEM -> LIGHT
    }
}

data class SavedDesignTheme(
    val id: String,
    val name: String,
    val themePreset: ThemePreset,
    val red: Int,
    val green: Int,
    val blue: Int,
    val brightness: Float,
    val keyFont: KeyboardFont,
    val keyFontSizeSp: Int,
    val keyCornerRadiusDp: Float,
    val keyboardHeightPercent: Float,
    val numRowEnabled: Boolean,
    val modifierStickyEnabled: Map<ModifierKey, Boolean>,
    val metaKeyStyle: MetaKeyStyle = MetaKeyStyle.WIN_WORD,
    val customMetaLabel: String = "Win",
    val keyClickEffect: KeyClickEffect = KeyClickEffect.PRESS_DARKEN,
    val pcFKeyRowEnabled: Boolean = true
) {
    val hexCode: String
        get() = ThemeColorUtils.toHex(red, green, blue)
}

data class KeyboardSettings(
    val hasCompletedOnboarding: Boolean = false,
    val settingsUiThemeMode: SettingsUiThemeMode = SettingsUiThemeMode.SYSTEM,
    val keyboardArrangement: KeyboardArrangement = KeyboardArrangement.PC_QWERTY,
    val keyboardHeightPercent: Float = 40f,
    val keyFontSizeSp: Int = 14,
    val keyFont: KeyboardFont = KeyboardFont.LEMON_MILK,
    val keyCornerRadiusDp: Float = 18f,
    val themePreset: ThemePreset = ThemePreset.EMERALD_PINE,
    val red: Int = ThemePreset.EMERALD_PINE.r,
    val green: Int = ThemePreset.EMERALD_PINE.g,
    val blue: Int = ThemePreset.EMERALD_PINE.b,
    val brightness: Float = ThemePreset.EMERALD_PINE.brightness,
    val metaKeyStyle: MetaKeyStyle = MetaKeyStyle.WIN_WORD,
    val customMetaLabel: String = "Win",
    val keyClickEffect: KeyClickEffect = KeyClickEffect.PRESS_DARKEN,
    val numRowEnabled: Boolean = true,
    val pcFKeyRowEnabled: Boolean = true,
    val vibrationEnabled: Boolean = true,
    val vibrationDurationMs: Int = 25,
    val keyRepeatEnabled: Boolean = true,
    val repeatBackspaceEnabled: Boolean = true,
    val repeatArrowsEnabled: Boolean = true,
    val repeatSpaceEnabled: Boolean = true,
    val repeatInitialDelayMs: Int = 350,
    val repeatIntervalMs: Int = 55,
    val keyClickSound: KeyClickSound = KeyClickSound.SOUND_1,
    val keyAudioVolumePercent: Int = 100,
    val keyAudioPitchPercent: Int = 100,
    val audioVaryPitchSlightly: Boolean = true,
    val audioDifferentSpecialKeys: Boolean = true,
    val audioOnKeyRepeat: Boolean = false,
    val respectSilentMode: Boolean = true,
    val fKeyFunctionsEnabled: Boolean = true,
    val fKeyAssignments: Map<Int, FnKeyAction> = FnKeyAction.defaultMap(),
    val modifierStickyEnabled: Map<ModifierKey, Boolean> = defaultModifierStickyMap(),
    val savedThemes: List<SavedDesignTheme> = emptyList()
) {
    val hexCode: String
        get() = ThemeColorUtils.toHex(red, green, blue)

    companion object {
        const val MAX_SAVED_THEMES = 3
        val FONT_SIZE_OPTIONS = listOf(8, 9, 10, 11, 12, 13, 14, 15, 16, 18, 20, 22, 24, 26, 28)

        fun defaultStickyFor(mod: ModifierKey): Boolean = when (mod) {
            ModifierKey.CTRL,
            ModifierKey.ALT,
            ModifierKey.SHIFT,
            ModifierKey.FN -> true
            else -> false
        }

        fun defaultModifierStickyMap(): Map<ModifierKey, Boolean> =
            ModifierKey.entries.associateWith(::defaultStickyFor)
    }
}

object SavedThemeCodec {
    fun fromSettings(id: String, name: String, settings: KeyboardSettings): SavedDesignTheme {
        return SavedDesignTheme(
            id = id,
            name = name.trim().ifEmpty { "Saved Theme" },
            themePreset = settings.themePreset,
            red = ThemeColorUtils.clampChannel(settings.red),
            green = ThemeColorUtils.clampChannel(settings.green),
            blue = ThemeColorUtils.clampChannel(settings.blue),
            brightness = ThemeColorUtils.clampBrightness(settings.brightness),
            keyFont = settings.keyFont,
            keyFontSizeSp = ThemeColorUtils.clampFontSizeSp(settings.keyFontSizeSp),
            keyCornerRadiusDp = ThemeColorUtils.clampCornerRadiusDp(settings.keyCornerRadiusDp),
            keyboardHeightPercent = ThemeColorUtils.clampHeightPercent(settings.keyboardHeightPercent),
            numRowEnabled = settings.numRowEnabled,
            modifierStickyEnabled = settings.modifierStickyEnabled.toMap(),
            metaKeyStyle = settings.metaKeyStyle,
            customMetaLabel = ThemeColorUtils.sanitizeMetaCustomLabel(settings.customMetaLabel),
            keyClickEffect = settings.keyClickEffect,
            pcFKeyRowEnabled = settings.pcFKeyRowEnabled
        )
    }

    fun encodeList(themes: List<SavedDesignTheme>): String {
        return themes.take(KeyboardSettings.MAX_SAVED_THEMES).joinToString("\n") { theme ->
            val encodedName = java.util.Base64.getEncoder().encodeToString(
                theme.name.toByteArray(Charsets.UTF_8)
            )
            val encodedMetaLabel = java.util.Base64.getEncoder().encodeToString(
                theme.customMetaLabel.toByteArray(Charsets.UTF_8)
            )
            val stickyFlags = ModifierKey.entries.joinToString(",") { mod ->
                "${mod.name}=${theme.modifierStickyEnabled[mod] == true}"
            }
            listOf(
                theme.id,
                encodedName,
                theme.themePreset.name,
                theme.red.toString(),
                theme.green.toString(),
                theme.blue.toString(),
                theme.brightness.toString(),
                theme.keyFont.name,
                theme.keyFontSizeSp.toString(),
                theme.keyCornerRadiusDp.toString(),
                theme.keyboardHeightPercent.toString(),
                theme.numRowEnabled.toString(),
                stickyFlags,
                theme.metaKeyStyle.name,
                encodedMetaLabel,
                theme.keyClickEffect.name,
                theme.pcFKeyRowEnabled.toString()
            ).joinToString("|")
        }
    }

    fun decodeList(raw: String?): List<SavedDesignTheme> {
        if (raw.isNullOrBlank()) return emptyList()
        return raw.lineSequence()
            .filter { it.isNotBlank() }
            .mapNotNull { line ->
                val parts = line.split("|")
                if (parts.size < 12) return@mapNotNull null
                try {
                    val decodedName = String(
                        java.util.Base64.getDecoder().decode(parts[1]),
                        Charsets.UTF_8
                    )
                    val preset = ThemePreset.entries.firstOrNull { it.name == parts[2] }
                        ?: ThemePreset.CUSTOM
                    val font = KeyboardFont.entries.firstOrNull { it.name == parts[7] }
                        ?: KeyboardFont.LEMON_MILK
                    val stickyMap = KeyboardSettings.defaultModifierStickyMap().toMutableMap()
                    if (parts.size >= 13 && parts[12].isNotBlank()) {
                        parts[12].split(",").forEach { pair ->
                            val kv = pair.split("=")
                            if (kv.size == 2) {
                                val mod = ModifierKey.entries.firstOrNull { it.name == kv[0] }
                                if (mod != null) stickyMap[mod] = kv[1].toBoolean()
                            }
                        }
                    }
                    val metaStyle = if (parts.size >= 14) {
                        MetaKeyStyle.entries.firstOrNull { it.name == parts[13] } ?: MetaKeyStyle.WIN_WORD
                    } else {
                        MetaKeyStyle.WIN_WORD
                    }
                    val customMeta = if (parts.size >= 15 && parts[14].isNotBlank()) {
                        ThemeColorUtils.sanitizeMetaCustomLabel(
                            String(java.util.Base64.getDecoder().decode(parts[14]), Charsets.UTF_8)
                        )
                    } else {
                        "Win"
                    }
                    val clickEffect = if (parts.size >= 16) {
                        KeyClickEffect.entries.firstOrNull { it.name == parts[15] } ?: KeyClickEffect.PRESS_DARKEN
                    } else {
                        KeyClickEffect.PRESS_DARKEN
                    }
                    val pcFKeyRowEnabled = if (parts.size >= 17) {
                        parts[16].toBoolean()
                    } else {
                        true
                    }
                    SavedDesignTheme(
                        id = parts[0],
                        name = decodedName,
                        themePreset = preset,
                        red = ThemeColorUtils.clampChannel(parts[3].toInt()),
                        green = ThemeColorUtils.clampChannel(parts[4].toInt()),
                        blue = ThemeColorUtils.clampChannel(parts[5].toInt()),
                        brightness = ThemeColorUtils.clampBrightness(parts[6].toFloat()),
                        keyFont = font,
                        keyFontSizeSp = ThemeColorUtils.clampFontSizeSp(parts[8].toInt()),
                        keyCornerRadiusDp = ThemeColorUtils.clampCornerRadiusDp(parts[9].toFloat()),
                        keyboardHeightPercent = ThemeColorUtils.clampHeightPercent(parts[10].toFloat()),
                        numRowEnabled = parts[11].toBoolean(),
                        modifierStickyEnabled = stickyMap,
                        metaKeyStyle = metaStyle,
                        customMetaLabel = customMeta,
                        keyClickEffect = clickEffect,
                        pcFKeyRowEnabled = pcFKeyRowEnabled
                    )
                } catch (_: Exception) {
                    null
                }
            }
            .take(KeyboardSettings.MAX_SAVED_THEMES)
            .toList()
    }
}

data class ResolvedKeyboardPalette(
    val boardBackground: Color,
    val characterKeySurface: Color,
    val functionalKeySurface: Color,
    val keyBorder: Color,
    val characterTextPrimary: Color,
    val characterTextSecondary: Color,
    val functionalTextPrimary: Color,
    val functionalTextSecondary: Color,
    val stripText: Color,
    val accent: Color,
    val stickyArmedSurface: Color,
    val stickyArmedBorder: Color,
    val stickyArmedText: Color,
    val lockedSurface: Color,
    val lockedBorder: Color,
    val lockedText: Color
)

object ThemeColorUtils {

    private val LIGHT_INK = Color(0xFFF8FAFC)
    private val DARK_INK = Color(0xFF0F172A)

    fun clampChannel(value: Int): Int = value.coerceIn(0, 255)

    fun clampBrightness(value: Float): Float = value.coerceIn(0.15f, 1.0f)

    fun clampHeightPercent(value: Float): Float = value.coerceIn(20f, 95f)

    fun clampFontSizeSp(value: Int): Int = value.coerceIn(8, 28)

    fun clampCornerRadiusDp(value: Float): Float = value.coerceIn(0f, 20f)

    fun clampRepeatInitialDelayMs(value: Int): Int = value.coerceIn(150, 1000)

    fun clampRepeatIntervalMs(value: Int): Int = value.coerceIn(20, 250)

    fun clampAudioVolumePercent(value: Int): Int = value.coerceIn(0, 200)

    fun clampAudioPitchPercent(value: Int): Int = value.coerceIn(75, 150)

    fun sanitizeMetaCustomLabel(input: String): String =
        input.trim().replace("|", "").take(8).ifEmpty { "Win" }

    fun isRepeatEnabledForKeyId(settings: KeyboardSettings, keyId: String): Boolean {
        if (!settings.keyRepeatEnabled) return false
        return when (keyId) {
            "backspace" -> settings.repeatBackspaceEnabled
            "space" -> settings.repeatSpaceEnabled
            "arrow_up", "arrow_down", "arrow_left", "arrow_right" -> settings.repeatArrowsEnabled
            else -> false
        }
    }

    fun isCharacterKey(category: KeyCategory): Boolean = when (category) {
        KeyCategory.ALPHA,
        KeyCategory.SYMBOL,
        KeyCategory.NUMBER,
        KeyCategory.SPACE -> true

        KeyCategory.MODIFIER,
        KeyCategory.FUNCTION,
        KeyCategory.ACTION,
        KeyCategory.ARROW,
        KeyCategory.COMBO_TRIGGER -> false
    }

    fun toHex(r: Int, g: Int, b: Int): String {
        return String.format(
            "#%02X%02X%02X",
            clampChannel(r),
            clampChannel(g),
            clampChannel(b)
        )
    }

    fun parseHex(input: String): Triple<Int, Int, Int>? {
        val cleaned = input.trim().removePrefix("#")
        if (cleaned.length != 6) return null
        return try {
            val r = cleaned.substring(0, 2).toInt(16)
            val g = cleaned.substring(2, 4).toInt(16)
            val b = cleaned.substring(4, 6).toInt(16)
            Triple(r, g, b)
        } catch (_: NumberFormatException) {
            null
        }
    }

    fun applyBrightness(r: Int, g: Int, b: Int, brightness: Float): Color {
        val factor = clampBrightness(brightness)
        val sr = (clampChannel(r) * factor).roundToInt().coerceIn(0, 255)
        val sg = (clampChannel(g) * factor).roundToInt().coerceIn(0, 255)
        val sb = (clampChannel(b) * factor).roundToInt().coerceIn(0, 255)
        return Color(sr, sg, sb)
    }

    fun relativeLuminance(color: Color): Float {
        fun lin(c: Float): Float =
            if (c <= 0.04045f) c / 12.92f else ((c + 0.055f) / 1.055f).pow(2.4f)
        return 0.2126f * lin(color.red) + 0.7152f * lin(color.green) + 0.0722f * lin(color.blue)
    }

    fun contrastRatio(a: Color, b: Color): Float {
        val l1 = relativeLuminance(a)
        val l2 = relativeLuminance(b)
        val lighter = max(l1, l2)
        val darker = min(l1, l2)
        return (lighter + 0.05f) / (darker + 0.05f)
    }

    fun bestContrastInk(background: Color): Color {
        return if (contrastRatio(LIGHT_INK, background) >= contrastRatio(DARK_INK, background)) {
            LIGHT_INK
        } else {
            DARK_INK
        }
    }

    private fun mix(a: Color, b: Color, t: Float): Color {
        val f = t.coerceIn(0f, 1f)
        return Color(
            red = a.red + (b.red - a.red) * f,
            green = a.green + (b.green - a.green) * f,
            blue = a.blue + (b.blue - a.blue) * f,
            alpha = 1f
        )
    }

    fun resolvePalette(settings: KeyboardSettings): ResolvedKeyboardPalette {
        val base = applyBrightness(settings.red, settings.green, settings.blue, settings.brightness)
        val isLightBase = relativeLuminance(base) >= 0.36f

        val boardBackground = if (isLightBase) {
            mix(base, Color.Black, 0.28f)
        } else {
            mix(base, Color.Black, 0.42f)
        }

        val characterKeySurface = if (isLightBase) {
            mix(base, Color.White, 0.16f)
        } else {
            mix(base, Color.White, 0.13f)
        }

        val functionalKeySurface = if (isLightBase) {
            mix(base, Color.Black, 0.14f)
        } else {
            mix(base, Color.White, 0.04f)
        }

        val charText = bestContrastInk(characterKeySurface)
        val funcText = bestContrastInk(functionalKeySurface)
        val stripText = bestContrastInk(boardBackground)

        val accent = if (isLightBase) {
            mix(Color(0xFF0284C7), base, 0.25f)
        } else {
            Color(0xFF38BDF8)
        }

        val stickyArmedSurface = mix(functionalKeySurface, accent, 0.34f)
        val stickyArmedText = bestContrastInk(stickyArmedSurface)

        val lockedSurface = accent
        val lockedText = bestContrastInk(lockedSurface)

        val borderColor = if (isLightBase) {
            Color.Black.copy(alpha = 0.16f)
        } else {
            Color.White.copy(alpha = 0.16f)
        }

        return ResolvedKeyboardPalette(
            boardBackground = boardBackground,
            characterKeySurface = characterKeySurface,
            functionalKeySurface = functionalKeySurface,
            keyBorder = borderColor,
            characterTextPrimary = charText,
            characterTextSecondary = charText.copy(alpha = 0.72f),
            functionalTextPrimary = funcText,
            functionalTextSecondary = funcText.copy(alpha = 0.72f),
            stripText = stripText,
            accent = accent,
            stickyArmedSurface = stickyArmedSurface,
            stickyArmedBorder = accent,
            stickyArmedText = stickyArmedText,
            lockedSurface = lockedSurface,
            lockedBorder = bestContrastInk(lockedSurface),
            lockedText = lockedText
        )
    }
}
