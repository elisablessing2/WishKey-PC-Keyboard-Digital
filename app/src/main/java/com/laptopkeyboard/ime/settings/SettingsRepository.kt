package com.laptopkeyboard.ime.settings

import android.content.Context
import android.content.SharedPreferences
import com.laptopkeyboard.ime.model.FnKeyAction
import com.laptopkeyboard.ime.model.KeyClickEffect
import com.laptopkeyboard.ime.model.KeyClickSound
import com.laptopkeyboard.ime.model.KeyboardArrangement
import com.laptopkeyboard.ime.model.MetaKeyStyle
import com.laptopkeyboard.ime.model.ModifierKey
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class SettingsRepository(context: Context) {

    private val prefs: SharedPreferences = context.applicationContext
        .getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)

    private val _settings = MutableStateFlow(loadFromPrefs())
    val settings: StateFlow<KeyboardSettings> = _settings.asStateFlow()

    private val listener = SharedPreferences.OnSharedPreferenceChangeListener { _, _ ->
        _settings.value = loadFromPrefs()
    }

    init {
        prefs.registerOnSharedPreferenceChangeListener(listener)
    }

    fun update(transform: (KeyboardSettings) -> KeyboardSettings) {
        val next = transform(_settings.value)
        saveToPrefs(next)
        _settings.value = next
    }

    fun completeOnboarding(arrangement: KeyboardArrangement) {
        update { current ->
            current.copy(
                hasCompletedOnboarding = true,
                keyboardArrangement = arrangement
            )
        }
    }

    fun applyPreset(preset: ThemePreset) {
        update { current ->
            current.copy(
                themePreset = preset,
                red = preset.r,
                green = preset.g,
                blue = preset.b,
                brightness = preset.brightness
            )
        }
    }

    fun applyHex(hex: String): Boolean {
        val rgb = ThemeColorUtils.parseHex(hex) ?: return false
        update { current ->
            current.copy(
                themePreset = ThemePreset.CUSTOM,
                red = rgb.first,
                green = rgb.second,
                blue = rgb.third
            )
        }
        return true
    }

    fun setFKeyAssignment(fNumber: Int, action: FnKeyAction) {
        if (fNumber !in 1..12) return
        update { current ->
            val updated = current.fKeyAssignments.toMutableMap()
            updated[fNumber] = action
            current.copy(fKeyAssignments = updated)
        }
    }

    fun resetFKeyAssignments() {
        update { current ->
            current.copy(
                fKeyFunctionsEnabled = true,
                fKeyAssignments = FnKeyAction.defaultMap()
            )
        }
    }

    fun disableAllFKeyAssignments() {
        update { current ->
            current.copy(
                fKeyFunctionsEnabled = false
            )
        }
    }

    fun setModifierStickyEnabled(modifier: ModifierKey, enabled: Boolean) {
        update { current ->
            val updated = current.modifierStickyEnabled.toMutableMap()
            updated[modifier] = enabled
            current.copy(modifierStickyEnabled = updated)
        }
    }

    fun setAllModifiersSticky(enabled: Boolean) {
        update { current ->
            current.copy(
                modifierStickyEnabled = ModifierKey.entries.associateWith { enabled }
            )
        }
    }

    fun resetDesignToDefaults() {
        val defaults = KeyboardSettings()
        update { current ->
            current.copy(
                keyboardHeightPercent = defaults.keyboardHeightPercent,
                keyFontSizeSp = defaults.keyFontSizeSp,
                keyFont = defaults.keyFont,
                keyCornerRadiusDp = defaults.keyCornerRadiusDp,
                themePreset = defaults.themePreset,
                red = defaults.red,
                green = defaults.green,
                blue = defaults.blue,
                brightness = defaults.brightness,
                metaKeyStyle = defaults.metaKeyStyle,
                customMetaLabel = defaults.customMetaLabel,
                keyClickEffect = defaults.keyClickEffect,
                numRowEnabled = defaults.numRowEnabled,
                pcFKeyRowEnabled = defaults.pcFKeyRowEnabled,
                modifierStickyEnabled = defaults.modifierStickyEnabled
            )
        }
    }

    fun addSavedTheme(name: String): Boolean {
        val current = _settings.value
        if (current.savedThemes.size >= KeyboardSettings.MAX_SAVED_THEMES) return false
        val id = "theme_${System.currentTimeMillis()}_${current.savedThemes.size}"
        val cleanName = name.trim().ifEmpty { "Saved Theme ${current.savedThemes.size + 1}" }
        val newTheme = SavedThemeCodec.fromSettings(id, cleanName, current)
        update { it.copy(savedThemes = it.savedThemes + newTheme) }
        return true
    }

    fun applySavedTheme(themeId: String) {
        update { current ->
            val target = current.savedThemes.firstOrNull { it.id == themeId } ?: return@update current
            current.copy(
                themePreset = target.themePreset,
                red = target.red,
                green = target.green,
                blue = target.blue,
                brightness = target.brightness,
                keyFont = target.keyFont,
                keyFontSizeSp = target.keyFontSizeSp,
                keyCornerRadiusDp = target.keyCornerRadiusDp,
                keyboardHeightPercent = target.keyboardHeightPercent,
                numRowEnabled = target.numRowEnabled,
                modifierStickyEnabled = target.modifierStickyEnabled,
                metaKeyStyle = target.metaKeyStyle,
                customMetaLabel = target.customMetaLabel,
                keyClickEffect = target.keyClickEffect,
                pcFKeyRowEnabled = target.pcFKeyRowEnabled
            )
        }
    }

    fun updateSavedTheme(themeId: String, newName: String, overwriteWithCurrent: Boolean) {
        update { current ->
            val updated = current.savedThemes.map { existing ->
                if (existing.id != themeId) existing
                else if (overwriteWithCurrent) {
                    SavedThemeCodec.fromSettings(
                        id = existing.id,
                        name = newName.trim().ifEmpty { existing.name },
                        settings = current
                    )
                } else {
                    existing.copy(name = newName.trim().ifEmpty { existing.name })
                }
            }
            current.copy(savedThemes = updated)
        }
    }

    fun moveSavedTheme(fromIndex: Int, toIndex: Int) {
        update { current ->
            val list = current.savedThemes.toMutableList()
            if (fromIndex !in list.indices || toIndex !in list.indices || fromIndex == toIndex) {
                return@update current
            }
            val item = list.removeAt(fromIndex)
            list.add(toIndex, item)
            current.copy(savedThemes = list)
        }
    }

    fun removeSavedTheme(themeId: String) {
        update { current ->
            current.copy(savedThemes = current.savedThemes.filterNot { it.id == themeId })
        }
    }

    private fun loadFromPrefs(): KeyboardSettings {
        val uiModeName = prefs.getString(KEY_SETTINGS_UI_THEME_MODE, SettingsUiThemeMode.SYSTEM.name)
        val uiMode = SettingsUiThemeMode.entries.firstOrNull { it.name == uiModeName }
            ?: SettingsUiThemeMode.SYSTEM
        val arrangementName = prefs.getString(KEY_ARRANGEMENT, KeyboardArrangement.PC_QWERTY.name)
        val arrangement = KeyboardArrangement.entries.firstOrNull { it.name == arrangementName }
            ?: KeyboardArrangement.PC_QWERTY
        val presetName = prefs.getString(KEY_PRESET, ThemePreset.EMERALD_PINE.name)
        val preset = ThemePreset.entries.firstOrNull { it.name == presetName }
            ?: ThemePreset.EMERALD_PINE
        val fontName = prefs.getString(KEY_FONT_FAMILY, KeyboardFont.LEMON_MILK.name)
        val font = KeyboardFont.entries.firstOrNull { it.name == fontName }
            ?: KeyboardFont.LEMON_MILK
        val metaStyleName = prefs.getString(KEY_META_KEY_STYLE, MetaKeyStyle.WIN_WORD.name)
        val metaStyle = MetaKeyStyle.entries.firstOrNull { it.name == metaStyleName }
            ?: MetaKeyStyle.WIN_WORD
        val customMetaLabel = ThemeColorUtils.sanitizeMetaCustomLabel(
            prefs.getString(KEY_META_CUSTOM_LABEL, "Win").orEmpty()
        )
        val clickEffectName = prefs.getString(KEY_CLICK_EFFECT, KeyClickEffect.PRESS_DARKEN.name)
        val clickEffect = KeyClickEffect.entries.firstOrNull { it.name == clickEffectName }
            ?: KeyClickEffect.PRESS_DARKEN
        val clickSoundName = prefs.getString(KEY_CLICK_SOUND, KeyClickSound.SOUND_1.name)
        val clickSound = KeyClickSound.entries.firstOrNull { it.name == clickSoundName }
            ?: KeyClickSound.SOUND_1
        val fAssignments = (1..12).associateWith { num ->
            val stored = prefs.getString("$KEY_FKEY_PREFIX$num", null)
            FnKeyAction.entries.firstOrNull { it.name == stored }
                ?: FnKeyAction.defaultForFKey(num)
        }
        val stickyMap = ModifierKey.entries.associateWith { mod ->
            prefs.getBoolean("$KEY_STICKY_MOD_PREFIX${mod.name}", KeyboardSettings.defaultStickyFor(mod))
        }
        val savedThemes = SavedThemeCodec.decodeList(prefs.getString(KEY_SAVED_THEMES, null))
        return KeyboardSettings(
            hasCompletedOnboarding = prefs.getBoolean(KEY_HAS_COMPLETED_ONBOARDING, false),
            settingsUiThemeMode = uiMode,
            keyboardArrangement = arrangement,
            keyboardHeightPercent = ThemeColorUtils.clampHeightPercent(
                prefs.getFloat(KEY_HEIGHT_PERCENT, 40f)
            ),
            keyFontSizeSp = ThemeColorUtils.clampFontSizeSp(
                prefs.getInt(KEY_FONT_SIZE_SP, 14)
            ),
            keyFont = font,
            keyCornerRadiusDp = ThemeColorUtils.clampCornerRadiusDp(
                prefs.getFloat(KEY_CORNER_RADIUS_DP, 18f)
            ),
            themePreset = preset,
            red = ThemeColorUtils.clampChannel(prefs.getInt(KEY_RED, preset.r)),
            green = ThemeColorUtils.clampChannel(prefs.getInt(KEY_GREEN, preset.g)),
            blue = ThemeColorUtils.clampChannel(prefs.getInt(KEY_BLUE, preset.b)),
            brightness = ThemeColorUtils.clampBrightness(prefs.getFloat(KEY_BRIGHTNESS, preset.brightness)),
            metaKeyStyle = metaStyle,
            customMetaLabel = customMetaLabel,
            keyClickEffect = clickEffect,
            numRowEnabled = prefs.getBoolean(KEY_NUM_ROW, true),
            pcFKeyRowEnabled = prefs.getBoolean(KEY_PC_FKEY_ROW, true),
            vibrationEnabled = prefs.getBoolean(KEY_VIBRATION, true),
            vibrationDurationMs = prefs.getInt(KEY_VIBRATION_MS, 25).coerceIn(10, 80),
            keyRepeatEnabled = prefs.getBoolean(KEY_REPEAT_ENABLED, true),
            repeatBackspaceEnabled = prefs.getBoolean(KEY_REPEAT_BACKSPACE, true),
            repeatArrowsEnabled = prefs.getBoolean(KEY_REPEAT_ARROWS, true),
            repeatSpaceEnabled = prefs.getBoolean(KEY_REPEAT_SPACE, true),
            repeatInitialDelayMs = ThemeColorUtils.clampRepeatInitialDelayMs(
                prefs.getInt(KEY_REPEAT_INITIAL_DELAY_MS, 350)
            ),
            repeatIntervalMs = ThemeColorUtils.clampRepeatIntervalMs(
                prefs.getInt(KEY_REPEAT_INTERVAL_MS, 55)
            ),
            keyClickSound = clickSound,
            keyAudioVolumePercent = ThemeColorUtils.clampAudioVolumePercent(
                prefs.getInt(KEY_AUDIO_VOLUME_PERCENT, 100)
            ),
            keyAudioPitchPercent = ThemeColorUtils.clampAudioPitchPercent(
                prefs.getInt(KEY_AUDIO_PITCH_PERCENT, 100)
            ),
            audioVaryPitchSlightly = prefs.getBoolean(KEY_AUDIO_VARY_PITCH, true),
            audioDifferentSpecialKeys = prefs.getBoolean(KEY_AUDIO_SPECIAL_KEYS, true),
            audioOnKeyRepeat = prefs.getBoolean(KEY_AUDIO_ON_REPEAT, false),
            respectSilentMode = prefs.getBoolean(KEY_AUDIO_RESPECT_SILENT, true),
            fKeyFunctionsEnabled = prefs.getBoolean(KEY_FKEY_FUNCTIONS_ENABLED, true),
            fKeyAssignments = fAssignments,
            modifierStickyEnabled = stickyMap,
            savedThemes = savedThemes
        )
    }

    private fun saveToPrefs(settings: KeyboardSettings) {
        val editor = prefs.edit()
            .putBoolean(KEY_HAS_COMPLETED_ONBOARDING, settings.hasCompletedOnboarding)
            .putString(KEY_SETTINGS_UI_THEME_MODE, settings.settingsUiThemeMode.name)
            .putString(KEY_ARRANGEMENT, settings.keyboardArrangement.name)
            .putFloat(KEY_HEIGHT_PERCENT, ThemeColorUtils.clampHeightPercent(settings.keyboardHeightPercent))
            .putInt(KEY_FONT_SIZE_SP, ThemeColorUtils.clampFontSizeSp(settings.keyFontSizeSp))
            .putString(KEY_FONT_FAMILY, settings.keyFont.name)
            .putFloat(KEY_CORNER_RADIUS_DP, ThemeColorUtils.clampCornerRadiusDp(settings.keyCornerRadiusDp))
            .putString(KEY_PRESET, settings.themePreset.name)
            .putInt(KEY_RED, ThemeColorUtils.clampChannel(settings.red))
            .putInt(KEY_GREEN, ThemeColorUtils.clampChannel(settings.green))
            .putInt(KEY_BLUE, ThemeColorUtils.clampChannel(settings.blue))
            .putFloat(KEY_BRIGHTNESS, ThemeColorUtils.clampBrightness(settings.brightness))
            .putString(KEY_META_KEY_STYLE, settings.metaKeyStyle.name)
            .putString(KEY_META_CUSTOM_LABEL, ThemeColorUtils.sanitizeMetaCustomLabel(settings.customMetaLabel))
            .putString(KEY_CLICK_EFFECT, settings.keyClickEffect.name)
            .putBoolean(KEY_NUM_ROW, settings.numRowEnabled)
            .putBoolean(KEY_PC_FKEY_ROW, settings.pcFKeyRowEnabled)
            .putBoolean(KEY_VIBRATION, settings.vibrationEnabled)
            .putInt(KEY_VIBRATION_MS, settings.vibrationDurationMs.coerceIn(10, 80))
            .putBoolean(KEY_REPEAT_ENABLED, settings.keyRepeatEnabled)
            .putBoolean(KEY_REPEAT_BACKSPACE, settings.repeatBackspaceEnabled)
            .putBoolean(KEY_REPEAT_ARROWS, settings.repeatArrowsEnabled)
            .putBoolean(KEY_REPEAT_SPACE, settings.repeatSpaceEnabled)
            .putInt(KEY_REPEAT_INITIAL_DELAY_MS, ThemeColorUtils.clampRepeatInitialDelayMs(settings.repeatInitialDelayMs))
            .putInt(KEY_REPEAT_INTERVAL_MS, ThemeColorUtils.clampRepeatIntervalMs(settings.repeatIntervalMs))
            .putString(KEY_CLICK_SOUND, settings.keyClickSound.name)
            .putInt(KEY_AUDIO_VOLUME_PERCENT, ThemeColorUtils.clampAudioVolumePercent(settings.keyAudioVolumePercent))
            .putInt(KEY_AUDIO_PITCH_PERCENT, ThemeColorUtils.clampAudioPitchPercent(settings.keyAudioPitchPercent))
            .putBoolean(KEY_AUDIO_VARY_PITCH, settings.audioVaryPitchSlightly)
            .putBoolean(KEY_AUDIO_SPECIAL_KEYS, settings.audioDifferentSpecialKeys)
            .putBoolean(KEY_AUDIO_ON_REPEAT, settings.audioOnKeyRepeat)
            .putBoolean(KEY_AUDIO_RESPECT_SILENT, settings.respectSilentMode)
            .putBoolean(KEY_FKEY_FUNCTIONS_ENABLED, settings.fKeyFunctionsEnabled)
            .putString(KEY_SAVED_THEMES, SavedThemeCodec.encodeList(settings.savedThemes))
        (1..12).forEach { num ->
            val action = settings.fKeyAssignments[num] ?: FnKeyAction.defaultForFKey(num)
            editor.putString("$KEY_FKEY_PREFIX$num", action.name)
        }
        ModifierKey.entries.forEach { mod ->
            editor.putBoolean(
                "$KEY_STICKY_MOD_PREFIX${mod.name}",
                settings.modifierStickyEnabled[mod] == true
            )
        }
        editor.apply()
    }

    companion object {
        private const val PREFS_NAME = "laptop_keyboard_settings"
        private const val KEY_HAS_COMPLETED_ONBOARDING = "has_completed_onboarding"
        private const val KEY_SETTINGS_UI_THEME_MODE = "settings_ui_theme_mode"
        private const val KEY_ARRANGEMENT = "keyboard_arrangement"
        private const val KEY_META_KEY_STYLE = "meta_key_style"
        private const val KEY_META_CUSTOM_LABEL = "meta_custom_label"
        private const val KEY_CLICK_EFFECT = "key_click_effect"
        private const val KEY_HEIGHT_PERCENT = "keyboard_height_percent"
        private const val KEY_FONT_SIZE_SP = "key_font_size_sp"
        private const val KEY_FONT_FAMILY = "key_font_family"
        private const val KEY_CORNER_RADIUS_DP = "key_corner_radius_dp"
        private const val KEY_PRESET = "theme_preset"
        private const val KEY_RED = "rgb_red"
        private const val KEY_GREEN = "rgb_green"
        private const val KEY_BLUE = "rgb_blue"
        private const val KEY_BRIGHTNESS = "brightness"
        private const val KEY_NUM_ROW = "num_row_enabled"
        private const val KEY_PC_FKEY_ROW = "pc_fkey_row_enabled"
        private const val KEY_VIBRATION = "vibration_enabled"
        private const val KEY_VIBRATION_MS = "vibration_duration_ms"
        private const val KEY_REPEAT_ENABLED = "key_repeat_enabled"
        private const val KEY_REPEAT_BACKSPACE = "repeat_backspace_enabled"
        private const val KEY_REPEAT_ARROWS = "repeat_arrows_enabled"
        private const val KEY_REPEAT_SPACE = "repeat_space_enabled"
        private const val KEY_REPEAT_INITIAL_DELAY_MS = "repeat_initial_delay_ms"
        private const val KEY_REPEAT_INTERVAL_MS = "repeat_interval_ms"
        private const val KEY_CLICK_SOUND = "key_click_sound"
        private const val KEY_AUDIO_VOLUME_PERCENT = "key_audio_volume_percent"
        private const val KEY_AUDIO_PITCH_PERCENT = "key_audio_pitch_percent"
        private const val KEY_AUDIO_VARY_PITCH = "key_audio_vary_pitch"
        private const val KEY_AUDIO_SPECIAL_KEYS = "key_audio_special_keys"
        private const val KEY_AUDIO_ON_REPEAT = "key_audio_on_repeat"
        private const val KEY_AUDIO_RESPECT_SILENT = "key_audio_respect_silent"
        private const val KEY_FKEY_FUNCTIONS_ENABLED = "f_key_functions_enabled"
        private const val KEY_FKEY_PREFIX = "f_key_assign_"
        private const val KEY_STICKY_MOD_PREFIX = "sticky_mod_"
        private const val KEY_SAVED_THEMES = "saved_design_themes"
    }
}
