package com.laptopkeyboard.ime.settings

import com.laptopkeyboard.ime.ime.KeySoundPlayer
import com.laptopkeyboard.ime.model.KeyCategory
import com.laptopkeyboard.ime.model.KeyClickEffect
import com.laptopkeyboard.ime.model.KeyClickSound
import com.laptopkeyboard.ime.model.KeySpec
import com.laptopkeyboard.ime.model.KeyboardArrangement
import com.laptopkeyboard.ime.model.MetaKeyStyle
import com.laptopkeyboard.ime.model.ModifierKey
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ThemeColorUtilsTest {

    @Test
    fun hexRoundTripMatchesRgbChannels() {
        val hex = ThemeColorUtils.toHex(56, 189, 248)
        assertEquals("#38BDF8", hex)

        val parsed = ThemeColorUtils.parseHex(hex)
        assertEquals(Triple(56, 189, 248), parsed)
    }

    @Test
    fun parseHexSupportsWithoutHashAndRejectsInvalid() {
        assertEquals(Triple(255, 0, 128), ThemeColorUtils.parseHex("ff0080"))
        assertNull(ThemeColorUtils.parseHex("#12345"))
        assertNull(ThemeColorUtils.parseHex("#GGGGGG"))
    }

    @Test
    fun brightnessScalesOutputColor() {
        val half = ThemeColorUtils.applyBrightness(200, 100, 50, 0.5f)
        assertEquals(100 / 255f, half.red, 0.02f)
        assertEquals(50 / 255f, half.green, 0.02f)
        assertEquals(25 / 255f, half.blue, 0.02f)
    }

    @Test
    fun heightPercentFontSizeAndCornerRadiusClampProperly() {
        assertEquals(95f, ThemeColorUtils.clampHeightPercent(95f), 0.001f)
        assertEquals(95f, ThemeColorUtils.clampHeightPercent(120f), 0.001f)
        assertEquals(20f, ThemeColorUtils.clampHeightPercent(5f), 0.001f)
        assertEquals(28, ThemeColorUtils.clampFontSizeSp(40))
        assertEquals(8, ThemeColorUtils.clampFontSizeSp(4))
        assertEquals(0f, ThemeColorUtils.clampCornerRadiusDp(-3f), 0.001f)
        assertEquals(20f, ThemeColorUtils.clampCornerRadiusDp(30f), 0.001f)
        assertEquals(4, KeyboardSettings().modifierStickyEnabled.values.count { it })
        assertEquals(8, KeyboardFont.entries.size)
    }

    @Test
    fun defaultDesignMatchesRequestedConfigurationAndIncludesDeepCoralPreset() {
        val defaults = KeyboardSettings()
        assertEquals(KeyboardArrangement.PC_QWERTY, defaults.keyboardArrangement)
        assertEquals("PC QWERTY Keyboard", KeyboardArrangement.PC_QWERTY.title)
        assertEquals("Mobile QWERTY Keyboard", KeyboardArrangement.MOBILE_QWERTY.title)
        assertEquals(ThemePreset.EMERALD_PINE, defaults.themePreset)
        assertEquals(6, defaults.red)
        assertEquals(95, defaults.green)
        assertEquals(70, defaults.blue)
        assertEquals(KeyboardFont.LEMON_MILK, defaults.keyFont)
        assertEquals(14, defaults.keyFontSizeSp)
        assertEquals(40f, defaults.keyboardHeightPercent, 0.001f)
        assertEquals(18f, defaults.keyCornerRadiusDp, 0.001f)
        assertEquals(MetaKeyStyle.WIN_WORD, defaults.metaKeyStyle)
        assertEquals("Win", defaults.customMetaLabel)
        assertEquals(KeyClickEffect.PRESS_DARKEN, defaults.keyClickEffect)
        assertTrue(defaults.pcFKeyRowEnabled)
        assertEquals("Light Mode", SettingsUiThemeMode.LIGHT.title)
        assertEquals("Dark Mode", SettingsUiThemeMode.DARK.title)
        assertEquals("Follow System", SettingsUiThemeMode.SYSTEM.title)

        // Multiple click animations without highlight (darken + motion only)
        val noHighlightEffects = listOf(
            KeyClickEffect.PRESS_DARKEN,
            KeyClickEffect.SOFT_SINK_DARKEN,
            KeyClickEffect.LIFT_DARKEN,
            KeyClickEffect.SHADE_DARK_ONLY
        )
        noHighlightEffects.forEach { effect ->
            assertFalse("${effect.name} must not have highlight", effect.hasHighlight)
        }
        assertTrue(KeyClickEffect.BOUNCE_GLOW.hasHighlight)
        assertTrue(KeyClickEffect.RIPPLE_ONLY.hasHighlight)

        assertTrue(defaults.modifierStickyEnabled[ModifierKey.CTRL] == true)
        assertTrue(defaults.modifierStickyEnabled[ModifierKey.ALT] == true)
        assertTrue(defaults.modifierStickyEnabled[ModifierKey.SHIFT] == true)
        assertTrue(defaults.modifierStickyEnabled[ModifierKey.FN] == true)
        assertFalse(defaults.modifierStickyEnabled[ModifierKey.ESC] == true)
        assertFalse(defaults.modifierStickyEnabled[ModifierKey.WIN] == true)
        assertFalse(defaults.modifierStickyEnabled[ModifierKey.TAB] == true)
        assertFalse(defaults.modifierStickyEnabled[ModifierKey.CAPS_LOCK] == true)

        assertEquals("Win", ThemeColorUtils.sanitizeMetaCustomLabel("   "))
        assertEquals("Meta", ThemeColorUtils.sanitizeMetaCustomLabel("Me|ta"))

        assertEquals("Deep Coral", ThemePreset.DEEP_CORAL.title)
        assertEquals("#D83721", ThemeColorUtils.toHex(
            ThemePreset.DEEP_CORAL.r,
            ThemePreset.DEEP_CORAL.g,
            ThemePreset.DEEP_CORAL.b
        ))
    }

    @Test
    fun savedThemeCodecRoundTripsAndCapsAtThreeThemes() {
        val themes = (1..5).map { idx ->
            SavedDesignTheme(
                id = "id_$idx",
                name = "Theme | $idx",
                themePreset = ThemePreset.DEEP_CORAL,
                red = 216,
                green = 55,
                blue = 33,
                brightness = 0.95f,
                keyFont = KeyboardFont.BLUU_NEXT,
                keyFontSizeSp = 15,
                keyCornerRadiusDp = 12f,
                keyboardHeightPercent = 45f,
                numRowEnabled = false,
                modifierStickyEnabled = mapOf(
                    ModifierKey.CTRL to true,
                    ModifierKey.SHIFT to false,
                    ModifierKey.CAPS_LOCK to true
                ),
                metaKeyStyle = MetaKeyStyle.DIAMOND_LOGO,
                customMetaLabel = "Super",
                keyClickEffect = KeyClickEffect.LIFT_DARKEN,
                pcFKeyRowEnabled = false
            )
        }
        val encoded = SavedThemeCodec.encodeList(themes)
        val decoded = SavedThemeCodec.decodeList(encoded)

        assertEquals(3, decoded.size)
        assertEquals("Theme | 1", decoded[0].name)
        assertEquals(ThemePreset.DEEP_CORAL, decoded[0].themePreset)
        assertEquals(KeyboardFont.BLUU_NEXT, decoded[0].keyFont)
        assertEquals(15, decoded[0].keyFontSizeSp)
        assertEquals(45f, decoded[0].keyboardHeightPercent, 0.001f)
        assertEquals(12f, decoded[0].keyCornerRadiusDp, 0.001f)
        assertTrue(decoded[0].modifierStickyEnabled[ModifierKey.CTRL] == true)
        assertFalse(decoded[0].modifierStickyEnabled[ModifierKey.SHIFT] == true)
        assertTrue(decoded[0].modifierStickyEnabled[ModifierKey.CAPS_LOCK] == true)
        assertEquals(MetaKeyStyle.DIAMOND_LOGO, decoded[0].metaKeyStyle)
        assertEquals("Super", decoded[0].customMetaLabel)
        assertEquals(KeyClickEffect.LIFT_DARKEN, decoded[0].keyClickEffect)
        assertFalse(decoded[0].pcFKeyRowEnabled)
    }

    @Test
    fun characterKeysAndFunctionalKeysAreClassifiedCorrectly() {
        assertTrue(ThemeColorUtils.isCharacterKey(KeyCategory.ALPHA))
        assertTrue(ThemeColorUtils.isCharacterKey(KeyCategory.SYMBOL))
        assertTrue(ThemeColorUtils.isCharacterKey(KeyCategory.NUMBER))
        assertTrue(ThemeColorUtils.isCharacterKey(KeyCategory.SPACE))

        assertFalse(ThemeColorUtils.isCharacterKey(KeyCategory.MODIFIER))
        assertFalse(ThemeColorUtils.isCharacterKey(KeyCategory.FUNCTION))
        assertFalse(ThemeColorUtils.isCharacterKey(KeyCategory.ACTION))
        assertFalse(ThemeColorUtils.isCharacterKey(KeyCategory.ARROW))
        assertFalse(ThemeColorUtils.isCharacterKey(KeyCategory.COMBO_TRIGGER))
    }

    @Test
    fun universalPaletteMaintainsHighFontContrastAndDistinctKeyShades() {
        val testColors = listOf(
            Triple(0, 0, 0),       // pure black
            Triple(30, 41, 59),    // dark slate
            Triple(159, 18, 57),   // crimson
            Triple(245, 224, 185), // warm sand
            Triple(255, 255, 255)  // pure white
        )

        testColors.forEach { (r, g, b) ->
            val palette = ThemeColorUtils.resolvePalette(
                KeyboardSettings(red = r, green = g, blue = b, brightness = 1.0f)
            )
            assertNotEquals(
                "Character & functional shades must differ for ($r,$g,$b)",
                palette.characterKeySurface,
                palette.functionalKeySurface
            )
            assertTrue(
                "Character font contrast too low for ($r,$g,$b)",
                ThemeColorUtils.contrastRatio(palette.characterTextPrimary, palette.characterKeySurface) >= 4.5f
            )
            assertTrue(
                "Functional font contrast too low for ($r,$g,$b)",
                ThemeColorUtils.contrastRatio(palette.functionalTextPrimary, palette.functionalKeySurface) >= 4.5f
            )
        }
    }

    @Test
    fun repeatKeyFilteringAndTimingClampsWorkCorrectly() {
        val defaultSettings = KeyboardSettings()
        assertTrue(ThemeColorUtils.isRepeatEnabledForKeyId(defaultSettings, "backspace"))
        assertTrue(ThemeColorUtils.isRepeatEnabledForKeyId(defaultSettings, "space"))
        assertTrue(ThemeColorUtils.isRepeatEnabledForKeyId(defaultSettings, "arrow_up"))
        assertTrue(ThemeColorUtils.isRepeatEnabledForKeyId(defaultSettings, "arrow_down"))
        assertTrue(ThemeColorUtils.isRepeatEnabledForKeyId(defaultSettings, "arrow_left"))
        assertTrue(ThemeColorUtils.isRepeatEnabledForKeyId(defaultSettings, "arrow_right"))
        assertFalse(ThemeColorUtils.isRepeatEnabledForKeyId(defaultSettings, "a"))
        assertFalse(ThemeColorUtils.isRepeatEnabledForKeyId(defaultSettings, "enter"))

        val disabledAll = defaultSettings.copy(keyRepeatEnabled = false)
        assertFalse(ThemeColorUtils.isRepeatEnabledForKeyId(disabledAll, "backspace"))

        val disabledSpaceOnly = defaultSettings.copy(repeatSpaceEnabled = false)
        assertFalse(ThemeColorUtils.isRepeatEnabledForKeyId(disabledSpaceOnly, "space"))
        assertTrue(ThemeColorUtils.isRepeatEnabledForKeyId(disabledSpaceOnly, "backspace"))

        assertEquals(150, ThemeColorUtils.clampRepeatInitialDelayMs(50))
        assertEquals(1000, ThemeColorUtils.clampRepeatInitialDelayMs(1500))
        assertEquals(20, ThemeColorUtils.clampRepeatIntervalMs(5))
        assertEquals(250, ThemeColorUtils.clampRepeatIntervalMs(500))
        assertEquals(SettingsUiThemeMode.SYSTEM, defaultSettings.settingsUiThemeMode)
    }

    @Test
    fun keyClickAudioSettingsClampVolumePitchAndHandleSilentAndSpecialKeys() {
        val defaults = KeyboardSettings()
        assertEquals(KeyClickSound.SOUND_1, defaults.keyClickSound)
        assertEquals(100, defaults.keyAudioVolumePercent)
        assertEquals(100, defaults.keyAudioPitchPercent)
        assertTrue(defaults.audioVaryPitchSlightly)
        assertTrue(defaults.audioDifferentSpecialKeys)
        assertFalse(defaults.audioOnKeyRepeat)
        assertTrue(defaults.respectSilentMode)

        assertEquals(0, ThemeColorUtils.clampAudioVolumePercent(-10))
        assertEquals(200, ThemeColorUtils.clampAudioVolumePercent(250))
        assertEquals(75, ThemeColorUtils.clampAudioPitchPercent(20))
        assertEquals(150, ThemeColorUtils.clampAudioPitchPercent(300))

        // Silent mode ("NONE") always yields 0 volume
        val silent = defaults.copy(keyClickSound = KeyClickSound.NONE)
        assertEquals(0f, KeySoundPlayer.computeEffectiveVolume(silent, isRepeat = false), 0.0001f)

        // Zero volume yields 0 volume
        val mutedVol = defaults.copy(keyAudioVolumePercent = 0)
        assertEquals(0f, KeySoundPlayer.computeEffectiveVolume(mutedVol, isRepeat = false), 0.0001f)

        // 200% volume boost yields 2.0f gain factor
        val boosted = defaults.copy(keyAudioVolumePercent = 200)
        assertEquals(2.0f, KeySoundPlayer.computeEffectiveVolume(boosted, isRepeat = false), 0.0001f)

        // Repeat sound obeys audioOnKeyRepeat toggle
        assertEquals(0f, KeySoundPlayer.computeEffectiveVolume(defaults, isRepeat = true), 0.0001f)
        val repeatOn = defaults.copy(audioOnKeyRepeat = true, keyAudioVolumePercent = 100)
        assertEquals(0.55f, KeySoundPlayer.computeEffectiveVolume(repeatOn, isRepeat = true), 0.0001f)

        // Distinct Space / Backspace / Enter pitch scaling
        val spaceKey = KeySpec("space", "Space", keyCode = 62, category = KeyCategory.SPACE)
        val bkspKey = KeySpec("backspace", "⌫", keyCode = 67, category = KeyCategory.ACTION)
        val enterKey = KeySpec("enter", "Enter", keyCode = 66, category = KeyCategory.ACTION)
        val aKey = KeySpec("a", "a", keyCode = 29, category = KeyCategory.ALPHA)

        val fixedPitch = defaults.copy(audioVaryPitchSlightly = false, audioDifferentSpecialKeys = true)
        assertEquals(0.86f, KeySoundPlayer.computeEffectivePitch(fixedPitch, spaceKey), 0.001f)
        assertEquals(0.92f, KeySoundPlayer.computeEffectivePitch(fixedPitch, bkspKey), 0.001f)
        assertEquals(1.08f, KeySoundPlayer.computeEffectivePitch(fixedPitch, enterKey), 0.001f)
        assertEquals(1.00f, KeySoundPlayer.computeEffectivePitch(fixedPitch, aKey), 0.001f)
    }

    @Test
    fun onboardingDefaultsAndUiThemeModeCycleWorkCorrectly() {
        val defaults = KeyboardSettings()
        assertFalse(defaults.hasCompletedOnboarding)
        assertEquals(SettingsUiThemeMode.DARK, SettingsUiThemeMode.LIGHT.nextMode())
        assertEquals(SettingsUiThemeMode.SYSTEM, SettingsUiThemeMode.DARK.nextMode())
        assertEquals(SettingsUiThemeMode.LIGHT, SettingsUiThemeMode.SYSTEM.nextMode())
    }
}
