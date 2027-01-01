package com.laptopkeyboard.ime.ui

import android.content.Context
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.provider.Settings
import android.view.inputmethod.InputMethodManager
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.darkColorScheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.DialogProperties
import androidx.core.view.WindowCompat
import com.laptopkeyboard.ime.R
import com.laptopkeyboard.ime.ime.KeySoundPlayer
import com.laptopkeyboard.ime.model.FnKeyAction
import com.laptopkeyboard.ime.model.KeyCategory
import com.laptopkeyboard.ime.model.KeyClickEffect
import com.laptopkeyboard.ime.model.KeyClickSound
import com.laptopkeyboard.ime.model.KeyboardArrangement
import com.laptopkeyboard.ime.model.MetaKeyStyle
import com.laptopkeyboard.ime.model.MobileKeyboardPage
import com.laptopkeyboard.ime.model.ModifierKey
import com.laptopkeyboard.ime.model.StickyModifierController
import com.laptopkeyboard.ime.model.StickyState
import com.laptopkeyboard.ime.model.XKeyActionResult
import com.laptopkeyboard.ime.model.XKeyCombinationController
import com.laptopkeyboard.ime.model.XKeyMode
import com.laptopkeyboard.ime.settings.KeyboardFont
import com.laptopkeyboard.ime.settings.KeyboardSettings
import com.laptopkeyboard.ime.settings.SavedDesignTheme
import com.laptopkeyboard.ime.settings.SettingsRepository
import com.laptopkeyboard.ime.settings.SettingsUiThemeMode
import com.laptopkeyboard.ime.settings.ThemeColorUtils
import com.laptopkeyboard.ime.settings.ThemePreset
import kotlin.math.roundToInt

private enum class SettingsPageRoute {
    MAIN,
    VISUAL_EXPERIENCE,
    FUNCTIONS_FEATURES,
    MODIFIER_STICKY,
    F_KEY_ASSIGNMENT,
    USER_GUIDE
}

private val AppDarkColorScheme = darkColorScheme(
    primary = Color(0xFF38BDF8),
    onPrimary = Color(0xFF082F49),
    background = Color(0xFF0B0F17),
    onBackground = Color(0xFFF8FAFC),
    surface = Color(0xFF131926),
    onSurface = Color(0xFFF8FAFC),
    surfaceVariant = Color(0xFF0E1420),
    onSurfaceVariant = Color(0xFF94A3B8),
    outline = Color(0xFF1E293B)
)

private val AppLightColorScheme = lightColorScheme(
    primary = Color(0xFF0284C7),
    onPrimary = Color.White,
    background = Color(0xFFF1F5F9),
    onBackground = Color(0xFF0F172A),
    surface = Color(0xFFFFFFFF),
    onSurface = Color(0xFF0F172A),
    surfaceVariant = Color(0xFFF8FAFC),
    onSurfaceVariant = Color(0xFF475569),
    outline = Color(0xFFCBD5E1)
)

class SettingsActivity : ComponentActivity() {

    private lateinit var settingsRepository: SettingsRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        settingsRepository = SettingsRepository(this)

        setContent {
            val settings by settingsRepository.settings.collectAsState()
            val systemDark = isSystemInDarkTheme()
            val isDarkUi = when (settings.settingsUiThemeMode) {
                SettingsUiThemeMode.SYSTEM -> systemDark
                SettingsUiThemeMode.LIGHT -> false
                SettingsUiThemeMode.DARK -> true
            }

            val colorScheme = if (isDarkUi) AppDarkColorScheme else AppLightColorScheme

            SideEffect {
                val controller = WindowCompat.getInsetsController(window, window.decorView)
                controller.isAppearanceLightStatusBars = !isDarkUi
                controller.isAppearanceLightNavigationBars = !isDarkUi
                @Suppress("DEPRECATION")
                window.navigationBarColor = colorScheme.background.toArgb()
            }

            MaterialTheme(colorScheme = colorScheme) {
                var currentRoute by remember { mutableStateOf(SettingsPageRoute.MAIN) }
                val context = LocalContext.current
                val previewSoundPlayer = remember(context) { KeySoundPlayer(context) }
                DisposableEffect(previewSoundPlayer) {
                    onDispose { previewSoundPlayer.release() }
                }

                BackHandler(enabled = currentRoute != SettingsPageRoute.MAIN) {
                    currentRoute = when (currentRoute) {
                        SettingsPageRoute.MODIFIER_STICKY,
                        SettingsPageRoute.F_KEY_ASSIGNMENT -> SettingsPageRoute.FUNCTIONS_FEATURES
                        else -> SettingsPageRoute.MAIN
                    }
                }

                val cycleUiTheme = {
                    settingsRepository.update { it.copy(settingsUiThemeMode = it.settingsUiThemeMode.nextMode()) }
                }

                when (currentRoute) {
                    SettingsPageRoute.MAIN -> {
                        SettingsScreen(
                            settings = settings,
                            previewSoundPlayer = previewSoundPlayer,
                            onUpdate = { transform -> settingsRepository.update(transform) },
                            onCycleUiTheme = cycleUiTheme,
                            onOpenVisualExperiencePage = { currentRoute = SettingsPageRoute.VISUAL_EXPERIENCE },
                            onOpenFunctionsFeaturesPage = { currentRoute = SettingsPageRoute.FUNCTIONS_FEATURES },
                            onOpenGuidePage = { currentRoute = SettingsPageRoute.USER_GUIDE },
                            onOpenImeSettings = {
                                startActivity(Intent(Settings.ACTION_INPUT_METHOD_SETTINGS))
                            },
                            onShowImePicker = {
                                val imm = getSystemService(Context.INPUT_METHOD_SERVICE) as InputMethodManager
                                imm.showInputMethodPicker()
                            },
                            onTestVibration = { durationMs ->
                                triggerVibration(this, durationMs)
                            }
                        )
                    }

                    SettingsPageRoute.VISUAL_EXPERIENCE -> {
                        VisualExperienceScreen(
                            settings = settings,
                            previewSoundPlayer = previewSoundPlayer,
                            onBack = { currentRoute = SettingsPageRoute.MAIN },
                            onCycleUiTheme = cycleUiTheme,
                            onUpdate = { transform -> settingsRepository.update(transform) },
                            onApplyPreset = { preset -> settingsRepository.applyPreset(preset) },
                            onApplyHex = { hex -> settingsRepository.applyHex(hex) },
                            onResetDesign = { settingsRepository.resetDesignToDefaults() },
                            onAddSavedTheme = { name -> settingsRepository.addSavedTheme(name) },
                            onApplySavedTheme = { id -> settingsRepository.applySavedTheme(id) },
                            onUpdateSavedTheme = { id, newName, overwrite ->
                                settingsRepository.updateSavedTheme(id, newName, overwrite)
                            },
                            onMoveSavedTheme = { from, to -> settingsRepository.moveSavedTheme(from, to) },
                            onRemoveSavedTheme = { id -> settingsRepository.removeSavedTheme(id) },
                            onTestVibration = { durationMs ->
                                triggerVibration(this, durationMs)
                            }
                        )
                    }

                    SettingsPageRoute.FUNCTIONS_FEATURES -> {
                        FunctionsFeaturesScreen(
                            settings = settings,
                            onBack = { currentRoute = SettingsPageRoute.MAIN },
                            onCycleUiTheme = cycleUiTheme,
                            onUpdate = { transform -> settingsRepository.update(transform) },
                            onOpenModifierStickyPage = { currentRoute = SettingsPageRoute.MODIFIER_STICKY },
                            onOpenFKeyPage = { currentRoute = SettingsPageRoute.F_KEY_ASSIGNMENT }
                        )
                    }

                    SettingsPageRoute.MODIFIER_STICKY -> {
                        ModifierStickySettingsScreen(
                            settings = settings,
                            onBack = { currentRoute = SettingsPageRoute.FUNCTIONS_FEATURES },
                            onCycleUiTheme = cycleUiTheme,
                            onToggleModifier = { mod, enabled ->
                                settingsRepository.setModifierStickyEnabled(mod, enabled)
                            },
                            onSetAll = { enabled ->
                                settingsRepository.setAllModifiersSticky(enabled)
                            },
                            onResetDefaults = {
                                settingsRepository.update {
                                    it.copy(modifierStickyEnabled = KeyboardSettings().modifierStickyEnabled)
                                }
                            }
                        )
                    }

                    SettingsPageRoute.F_KEY_ASSIGNMENT -> {
                        FKeySettingsScreen(
                            settings = settings,
                            onBack = { currentRoute = SettingsPageRoute.FUNCTIONS_FEATURES },
                            onCycleUiTheme = cycleUiTheme,
                            onToggleEnabled = { enabled ->
                                settingsRepository.update { it.copy(fKeyFunctionsEnabled = enabled) }
                            },
                            onAssignFKey = { fNum, action ->
                                settingsRepository.setFKeyAssignment(fNum, action)
                            },
                            onResetFKeys = { settingsRepository.resetFKeyAssignments() },
                            onDisableAllFKeys = { settingsRepository.disableAllFKeyAssignments() }
                        )
                    }

                    SettingsPageRoute.USER_GUIDE -> {
                        UserGuideScreen(
                            settings = settings,
                            onBack = { currentRoute = SettingsPageRoute.MAIN },
                            onCycleUiTheme = cycleUiTheme
                        )
                    }
                }

                if (!settings.hasCompletedOnboarding) {
                    ArrangementOnboardingDialog(
                        onSelectArrangement = { arrangement ->
                            settingsRepository.completeOnboarding(arrangement)
                        }
                    )
                }
            }
        }
    }

    private fun triggerVibration(context: Context, durationMs: Int) {
        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val manager = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            manager?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }
        vibrator?.vibrate(
            VibrationEffect.createOneShot(durationMs.toLong(), VibrationEffect.DEFAULT_AMPLITUDE)
        )
    }
}

@Composable
private fun SettingsScreen(
    settings: KeyboardSettings,
    previewSoundPlayer: KeySoundPlayer,
    onUpdate: ((KeyboardSettings) -> KeyboardSettings) -> Unit,
    onCycleUiTheme: () -> Unit,
    onOpenVisualExperiencePage: () -> Unit,
    onOpenFunctionsFeaturesPage: () -> Unit,
    onOpenGuidePage: () -> Unit,
    onOpenImeSettings: () -> Unit,
    onShowImePicker: () -> Unit,
    onTestVibration: (Int) -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    var testText by remember { mutableStateOf("") }

    val previewSticky = remember { StickyModifierController() }
    val previewXKey = remember { XKeyCombinationController() }
    var previewModStates by remember { mutableStateOf(previewSticky.snapshotStates()) }
    var previewXKeyMode by remember { mutableStateOf(XKeyMode.IDLE) }
    var previewXKeyLabels by remember { mutableStateOf<List<String>>(emptyList()) }
    var previewSymOverlay by remember { mutableStateOf(false) }
    var previewMobilePage by remember { mutableStateOf(MobileKeyboardPage.LETTERS) }
    var previewEmojiActive by remember { mutableStateOf(false) }
    var previewStrictNumericField by remember { mutableStateOf(false) }
    var lastPreviewAction by remember { mutableStateOf("Tap Space or any key for click animation · Hold Backspace/Arrows/Space to repeat") }

    val screenHeightDp = LocalConfiguration.current.screenHeightDp
    val previewHeightDp = ((screenHeightDp * (settings.keyboardHeightPercent / 100f)) * 0.65f)
        .coerceIn(190f, 440f).dp

    val isMobileArrangement = settings.keyboardArrangement == KeyboardArrangement.MOBILE_QWERTY
    val effectivePreviewStickyMap = remember(settings.modifierStickyEnabled) {
        settings.modifierStickyEnabled
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(scheme.background)
            .systemBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.wishkey_logo),
                    contentDescription = "WishKey Logo",
                    modifier = Modifier
                        .size(52.dp)
                        .clip(RoundedCornerShape(14.dp))
                )
                Column {
                    Text(
                        text = "WishKey",
                        fontSize = 24.sp,
                        fontWeight = FontWeight.Bold,
                        color = scheme.onBackground
                    )
                    Text(
                        text = "Keyboard Settings",
                        fontSize = 13.sp,
                        color = scheme.primary,
                        fontWeight = FontWeight.Medium
                    )
                }
            }
            SettingsUiThemeCircleButton(
                currentMode = settings.settingsUiThemeMode,
                onCycle = onCycleUiTheme
            )
        }
        Text(
            text = "Set up WishKey, test live typing below, switch keyboard arrangement, or open Visual & Experience and Functions & Features.",
            fontSize = 12.sp,
            color = scheme.onSurfaceVariant
        )

        // 1. System Keyboard Setup (Top)
        SectionCard(title = "1. System Keyboard Setup") {
            Text(
                text = "Enable WishKey in Android Language & Input settings, then select it as your active keyboard.",
                fontSize = 11.sp,
                color = scheme.onSurfaceVariant
            )
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = onOpenImeSettings,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Enable IME", fontSize = 12.sp)
                }
                OutlinedButton(
                    onClick = onShowImePicker,
                    modifier = Modifier.weight(1f)
                ) {
                    Text("Select IME", fontSize = 12.sp)
                }
            }
        }

        // 2. Live Keyboard Preview (Second, with TextField above keyboard)
        SectionCard(title = "2. Live Keyboard Preview") {
            if (isMobileArrangement) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = !previewStrictNumericField,
                        onClick = {
                            previewStrictNumericField = false
                            lastPreviewAction = "Preview field: Standard Text"
                        },
                        label = { Text("Text Field", fontSize = 11.sp) }
                    )
                    FilterChip(
                        selected = previewStrictNumericField,
                        onClick = {
                            previewStrictNumericField = true
                            previewEmojiActive = false
                            lastPreviewAction = "Preview field: Strict Number (Mobile Number Pad)"
                        },
                        label = { Text("Number Field (0–9)", fontSize = 11.sp) }
                    )
                }
            }
            OutlinedTextField(
                value = testText,
                onValueChange = { testText = it },
                label = {
                    Text(
                        if (isMobileArrangement && previewStrictNumericField) {
                            "Tap here to test strict numeric IME input"
                        } else {
                            "Tap here to test system IME typing"
                        }
                    )
                },
                keyboardOptions = KeyboardOptions(
                    keyboardType = if (isMobileArrangement && previewStrictNumericField) {
                        KeyboardType.Number
                    } else {
                        KeyboardType.Text
                    }
                ),
                modifier = Modifier.fillMaxWidth(),
                singleLine = false,
                minLines = 2
            )
            Text(
                text = lastPreviewAction,
                fontSize = 11.sp,
                color = scheme.primary,
                fontFamily = FontFamily.Monospace
            )
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .border(1.dp, scheme.outline, RoundedCornerShape(10.dp))
            ) {
                LaptopKeyboardPanel(
                    settings = settings,
                    modifierStates = previewModStates,
                    xKeyMode = previewXKeyMode,
                    xKeyQueuedLabels = previewXKeyLabels,
                    symOverlayActive = previewSymOverlay,
                    mobilePage = if (previewStrictNumericField) MobileKeyboardPage.NUMBER_PAD else previewMobilePage,
                    emojiPickerActive = previewEmojiActive && !previewStrictNumericField,
                    overrideHeightDp = previewHeightDp,
                    onKeyPress = { key ->
                        if (settings.vibrationEnabled) {
                            onTestVibration(settings.vibrationDurationMs)
                        }
                        previewSoundPlayer.playKeyClick(settings, key)
                        if (key.id == "emoji_toggle") {
                            previewEmojiActive = !previewEmojiActive
                            lastPreviewAction = if (previewEmojiActive) "Opened Emoji RecyclerView grid" else "Closed Emoji grid"
                            return@LaptopKeyboardPanel
                        }
                        if (key.id == "mobile_sym_toggle") {
                            previewEmojiActive = false
                            previewMobilePage = if (previewMobilePage == MobileKeyboardPage.LETTERS) {
                                MobileKeyboardPage.SYMBOLS_1
                            } else {
                                MobileKeyboardPage.LETTERS
                            }
                            lastPreviewAction = "Mobile page: $previewMobilePage"
                            return@LaptopKeyboardPanel
                        }
                        if (key.id == "mobile_nav_symbols") {
                            previewEmojiActive = false
                            previewMobilePage = MobileKeyboardPage.SYMBOLS_1
                            lastPreviewAction = "Mobile page: $previewMobilePage"
                            return@LaptopKeyboardPanel
                        }
                        if (key.id == "mobile_sym_more") {
                            previewEmojiActive = false
                            previewMobilePage = if (previewMobilePage == MobileKeyboardPage.SYMBOLS_1) {
                                MobileKeyboardPage.SYMBOLS_2
                            } else {
                                MobileKeyboardPage.SYMBOLS_1
                            }
                            lastPreviewAction = "Mobile page: $previewMobilePage"
                            return@LaptopKeyboardPanel
                        }
                        if (key.id == "mobile_mod_toggle") {
                            previewEmojiActive = false
                            previewMobilePage = MobileKeyboardPage.MOD
                            lastPreviewAction = "Mobile page: MOD (Specials, F1–F12 & X+key)"
                            return@LaptopKeyboardPanel
                        }
                        if (key.id == "sym_toggle") {
                            previewSymOverlay = !previewSymOverlay
                            lastPreviewAction = "Toggled compact 123/Sym overlay: $previewSymOverlay"
                            return@LaptopKeyboardPanel
                        }
                        // Strict navigation-only keys never participate in X+key or sticky combos.
                        if (key.isNavigationKey) {
                            return@LaptopKeyboardPanel
                        }
                        if (key.category == KeyCategory.COMBO_TRIGGER) {
                            val res = previewXKey.onXKeyTap()
                            previewXKeyMode = previewXKey.mode
                            previewXKeyLabels = previewXKey.queuedKeys.map { it.primaryLabel }
                            lastPreviewAction = when (res) {
                                is XKeyActionResult.DispatchCombination ->
                                    "Combo Sent: ${res.keys.joinToString("+") { it.primaryLabel }}"
                                is XKeyActionResult.Canceled -> "X+key turned OFF"
                                is XKeyActionResult.StateChanged -> "X+key ON: ${previewXKey.mode}"
                            }
                            return@LaptopKeyboardPanel
                        }
                        if (previewXKey.isActive) {
                            val res = previewXKey.onKeyPressed(key)
                            previewXKeyMode = previewXKey.mode
                            previewXKeyLabels = previewXKey.queuedKeys.map { it.primaryLabel }
                            lastPreviewAction = if (res is XKeyActionResult.DispatchCombination) {
                                "Combo Sent: ${res.keys.joinToString("+") { it.primaryLabel }}"
                            } else {
                                "Queued in X+key: ${previewXKeyLabels.joinToString("+")}"
                            }
                            return@LaptopKeyboardPanel
                        }
                        if (key.modifierKey != null) {
                            val stickyEnabled = effectivePreviewStickyMap[key.modifierKey] == true
                            val res = previewSticky.onModifierTap(
                                key.modifierKey,
                                SystemClock.uptimeMillis(),
                                stickyEnabled = stickyEnabled,
                                lockShiftOnDoubleTap = isMobileArrangement
                            )
                            previewModStates = previewSticky.snapshotStates()
                            lastPreviewAction = if (key.modifierKey == ModifierKey.CAPS_LOCK && !stickyEnabled) {
                                val capsOn = previewModStates[ModifierKey.CAPS_LOCK] == StickyState.LOCKED
                                "Caps Lock toggled ${if (capsOn) "ON (Locked)" else "OFF (Unlocked)"}"
                            } else if (!isMobileArrangement &&
                                key.modifierKey == ModifierKey.SHIFT &&
                                previewModStates[ModifierKey.SHIFT] == StickyState.LOCKED
                            ) {
                                "Shift Locked: holding Shift until unlocked (Windows-style selection)"
                            } else if (isMobileArrangement &&
                                key.modifierKey == ModifierKey.SHIFT &&
                                previewModStates[ModifierKey.SHIFT] == StickyState.LOCKED
                            ) {
                                "Mobile Shift Locked (Double-click / Long-press)"
                            } else {
                                "${key.primaryLabel} (sticky=$stickyEnabled): $res"
                            }
                        } else {
                            val mods = previewSticky.consumeForKeyPress()
                            previewModStates = previewSticky.snapshotStates()
                            lastPreviewAction = "Key ${key.primaryLabel} | mods=${formatMods(mods)}"
                        }
                    },
                    onKeyRepeat = { key ->
                        previewSoundPlayer.playKeyClick(settings, key, isRepeat = true)
                        lastPreviewAction = "Repeating ${key.primaryLabel} (${settings.repeatIntervalMs}ms)"
                    },
                    onKeyLongPress = { key ->
                        if (key.isNavigationKey) {
                            return@LaptopKeyboardPanel
                        }
                        if (key.category == KeyCategory.COMBO_TRIGGER) {
                            previewSoundPlayer.playKeyClick(settings, key)
                            val res = previewXKey.onXKeyLongPress()
                            previewXKeyMode = previewXKey.mode
                            previewXKeyLabels = previewXKey.queuedKeys.map { it.primaryLabel }
                            lastPreviewAction = if (res is XKeyActionResult.DispatchCombination) {
                                "Combo Sent: ${res.keys.joinToString("+") { it.primaryLabel }}"
                            } else {
                                "X+key Lock: ${previewXKey.mode}"
                            }
                            return@LaptopKeyboardPanel
                        }
                        key.longPressChar?.let { lpChar ->
                            if (settings.vibrationEnabled) {
                                onTestVibration(settings.vibrationDurationMs)
                            }
                            previewSoundPlayer.playKeyClick(settings, key)
                            previewSticky.consumeForKeyPress()
                            previewModStates = previewSticky.snapshotStates()
                            testText += lpChar
                            lastPreviewAction = "Long-press ${key.primaryLabel} -> '$lpChar'"
                            return@LaptopKeyboardPanel
                        }
                        key.modifierKey?.let { mod ->
                            if (effectivePreviewStickyMap[mod] == true) {
                                previewSoundPlayer.playKeyClick(settings, key)
                                previewSticky.onModifierLongPress(mod, stickyEnabled = true)
                                previewModStates = previewSticky.snapshotStates()
                                lastPreviewAction = if (!isMobileArrangement &&
                                    mod == ModifierKey.SHIFT &&
                                    previewModStates[ModifierKey.SHIFT] == StickyState.LOCKED
                                ) {
                                    "Shift Locked: holding Shift until unlocked"
                                } else {
                                    "Long-pressed ${mod.displayName}: ${previewModStates[mod]}"
                                }
                            }
                        }
                    },
                    onEmojiSelected = { emoji ->
                        if (settings.vibrationEnabled) {
                            onTestVibration(settings.vibrationDurationMs)
                        }
                        previewSoundPlayer.playKeyClick(settings)
                        testText += emoji
                        lastPreviewAction = "Emoji selected: $emoji"
                    },
                    onEmojiBackspace = {
                        if (settings.vibrationEnabled) {
                            onTestVibration(settings.vibrationDurationMs)
                        }
                        previewSoundPlayer.playKeyClick(settings)
                        if (testText.isNotEmpty()) testText = testText.dropLast(1)
                        lastPreviewAction = "Emoji backspace"
                    },
                    onEmojiBackspaceRepeat = {
                        previewSoundPlayer.playKeyClick(settings, isRepeat = true)
                        if (testText.isNotEmpty()) testText = testText.dropLast(1)
                        lastPreviewAction = "Repeating emoji backspace (${settings.repeatIntervalMs}ms)"
                    },
                    onCloseEmojiPicker = {
                        previewEmojiActive = false
                        lastPreviewAction = "Returned to Mobile QWERTY letters"
                    },
                    onClearModifiers = {
                        previewSticky.clearAll()
                        previewXKey.reset()
                        previewModStates = previewSticky.snapshotStates()
                        previewXKeyMode = previewXKey.mode
                        previewXKeyLabels = emptyList()
                        lastPreviewAction = "Cleared active combination & modifiers"
                    },
                    onOpenSettings = {
                        lastPreviewAction = "Already on Settings page"
                    },
                    onSwitchKeyboard = onShowImePicker
                )
            }
        }

        // 3. Keyboard Arrangement (Dropdown Card)
        SectionCard(title = "3. Keyboard Arrangement") {
            KeyboardArrangementDropdownRow(
                currentArrangement = settings.keyboardArrangement,
                onSelect = { arrangement ->
                    previewEmojiActive = false
                    previewMobilePage = MobileKeyboardPage.LETTERS
                    previewSticky.clearDisabledModifiers(settings.modifierStickyEnabled)
                    previewModStates = previewSticky.snapshotStates()
                    onUpdate { it.copy(keyboardArrangement = arrangement) }
                }
            )
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(scheme.surfaceVariant)
                    .padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(3.dp)
            ) {
                Text(
                    text = if (isMobileArrangement) {
                        "Tip · Mobile QWERTY Keyboard:"
                    } else {
                        "Tip · PC QWERTY Keyboard:"
                    },
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = scheme.primary
                )
                Text(
                    text = if (isMobileArrangement) {
                        "Best for daily phone portrait typing · Tap ?123 for Symbols, ☺ for Emojis, or MOD for Shift, Ctrl, Win, Alt, Tab, Esc, Fn, Del/PgUp/PgDn/End, F1–F12 & X+key."
                    } else {
                        "Best for Android tablets · Horizontal/landscape phones · Pairing with KDE Connect (mobile-to-PC remote input)."
                    },
                    fontSize = 11.sp,
                    color = scheme.onSurfaceVariant
                )
            }
        }

        // 4. Visual & Experience (Clickable Card -> Sub-Page)
        val visualSummary = remember(settings) {
            "${settings.themePreset.title} · ${settings.keyFont.title} (${settings.keyFontSizeSp}sp) · ${settings.keyClickEffect.title} · ${settings.keyClickSound.title}"
        }
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .clickable(onClick = onOpenVisualExperiencePage),
            colors = CardDefaults.cardColors(containerColor = scheme.surface),
            shape = RoundedCornerShape(14.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "4. Visual & Experience",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = scheme.onSurface
                    )
                    Text(
                        text = "Animations, sound, vibration, size, fonts, corner roundness, colors & saved themes",
                        fontSize = 11.sp,
                        color = scheme.onSurfaceVariant
                    )
                    Text(
                        text = visualSummary,
                        fontSize = 12.sp,
                        color = scheme.primary,
                        fontWeight = FontWeight.Medium
                    )
                }
                Text(
                    text = "Open →",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = scheme.primary
                )
            }
        }

        // 5. Functions & Features (Clickable Card -> Sub-Page)
        val visibleModifiers = ModifierKey.entries
        val enabledStickyMods = visibleModifiers.filter { settings.modifierStickyEnabled[it] == true }
        val functionsSummary = buildString {
            append(
                if (isMobileArrangement) {
                    "Number Row ${if (settings.numRowEnabled) "ON" else "OFF"}"
                } else {
                    "F1–F12 ${if (settings.pcFKeyRowEnabled) "ON" else "OFF"}"
                }
            )
            append(" · ")
            append(
                if (enabledStickyMods.isEmpty()) "Sticky OFF"
                else "Sticky: ${enabledStickyMods.joinToString(", ") { it.displayName }}"
            )
            append(" · Hold-Repeat ${if (settings.keyRepeatEnabled) "${settings.repeatInitialDelayMs}ms" else "OFF"}")
        }
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .clickable(onClick = onOpenFunctionsFeaturesPage),
            colors = CardDefaults.cardColors(containerColor = scheme.surface),
            shape = RoundedCornerShape(14.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "5. Functions & Features",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = scheme.onSurface
                    )
                    Text(
                        text = "Top rows, Meta key logo, sticky modifiers, F1–F12 actions & long-press repeat",
                        fontSize = 11.sp,
                        color = scheme.onSurfaceVariant
                    )
                    Text(
                        text = functionsSummary,
                        fontSize = 12.sp,
                        color = scheme.primary,
                        fontWeight = FontWeight.Medium
                    )
                }
                Text(
                    text = "Open →",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = scheme.primary
                )
            }
        }

        // 6. User Guide & Privacy (Last Card -> Sub-Page)
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .clickable(onClick = onOpenGuidePage),
            colors = CardDefaults.cardColors(containerColor = scheme.surface),
            shape = RoundedCornerShape(14.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(
                    modifier = Modifier.weight(1f),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = "6. User Guide & Privacy",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = scheme.onSurface
                    )
                    Text(
                        text = "PC vs. Mobile layouts, Visual & Functions guides, X+key combos, tips & offline privacy",
                        fontSize = 11.sp,
                        color = scheme.onSurfaceVariant
                    )
                    Text(
                        text = "Learn how every WishKey feature works · 100% offline",
                        fontSize = 12.sp,
                        color = scheme.primary,
                        fontWeight = FontWeight.Medium
                    )
                }
                Text(
                    text = "Open →",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = scheme.primary
                )
            }
        }
    }
}

private data class GuideTopic(
    val number: String,
    val title: String,
    val summary: String,
    val points: List<Pair<String, String>>
)

private val WISHKEY_GUIDE_TOPICS = listOf(
    GuideTopic(
        number = "1",
        title = "PC QWERTY vs. Mobile QWERTY",
        summary = "Two switchable keyboard layouts tailored for hardware-style control or one-handed mobile typing.",
        points = listOf(
            "PC QWERTY Keyboard (Default)" to "Full laptop arrangement featuring the F1–F12 + Esc row, permanent 0–9/symbol row, Ctrl, Alt, Win/Meta, Fn, Tab, Caps Lock, navigation arrows (← ↓ ↑ →), and X+key. Best for Android tablets, landscape phones, and pairing with KDE Connect for remote PC input.",
            "Mobile QWERTY Keyboard" to "Compact Gboard-style phone layout across 3 pages: 1st QWERTY (with upward outline Shift icon: 1x = uppercase, 2x/long-press = Shift Lock), 2nd Symbols (?123 & =\\< pages), and 3rd MOD (Shift, Ctrl, Win, Alt, Tab, Esc, Fn, Del, PgUp, PgDn, End, F1–F12, X+key substituting Space, plus ABC & ?123). Also includes an automatic 0–9 Number Pad for numeric fields and a scrollable Emoji Picker (☺). ABC, ?123, =\\<, and MOD are navigation-only and never combine with X+key or consume sticky keys."
        )
    ),
    GuideTopic(
        number = "2",
        title = "Visual & Experience Customization",
        summary = "Personalize WishKey's look, feel, animations, click audio, and up to 3 saved theme presets.",
        points = listOf(
            "Key Click Animations" to "Pick highlight-free motion + darker shade animations (Press Darken default, Soft Sink Dark, Micro-Lift Dark, Pure Shade Dark), highlight styles (Bounce & Highlight, Highlight Flash), or Off. Animations apply evenly across Spacebar and every key.",
            "Sound & Haptics" to "Choose uploaded mechanical click sounds (Audio 1 or Audio 2), System Key Click, or None. Fine-tune Audio Volume & Boost (0–200%), Tone/Pitch Speed (75–150%), Natural Key Variation, Distinct Space/Backspace/Enter pitch, Sound on Hold-Repeat, Follow Silent Mode, and Vibration duration (10–80 ms).",
            "Height, Fonts & Key Corners" to "Resize coverage from 20% to 95% of screen height, change universal font size (8–28 sp) and corner roundness (0–20 dp), and switch between System Sans, Monospace, or 6 bundled OTF fonts (LEMON MILK default, Carentro, BluuNext Titling, Coolvetica, KOLAK, Game Of Squids).",
            "Universal Color, Contrast & Saved Themes" to "Select curated presets (Emerald Pine default, Deep Coral #D83721, Midnight Slate, etc.) or dial custom RGB/Brightness/Hex. Text contrast and the bottom Android bar automatically match your color while separating Character keys (A–Z, 0–9, Symbols, Space) from Functional keys. Save, edit, reorder, or delete up to 3 Saved Themes, or reset to default."
        )
    ),
    GuideTopic(
        number = "3",
        title = "Functions & Features Customization",
        summary = "Control top rows, Meta key branding, modifier stickiness, F1–F12 actions, and hold-to-repeat timing.",
        points = listOf(
            "Top Rows & Meta Key Style" to "In PC mode, toggle the F1–F12 top row (Esc automatically moves into Row 1 when hidden). In Mobile mode, toggle the top 0–9 Number Row (when off, long-press Q–P for 1–0). In both PC and Mobile MOD modes, set Meta/Win to 'Win', Windows/Command/Diamond icons, or a custom word (up to 8 characters).",
            "Modifier & System Keys" to "Toggle Sticky Mode individually per modifier (defaults: Ctrl, Alt, Shift, and Fn ON) across PC QWERTY and Mobile's MOD/QWERTY pages. When Sticky is ON: 1x click arms for the next key (even across ABC/?123/MOD page switches), 2x triggers standard key behavior, and long-press locks it (PC Shift Lock holds Shift continuously for Windows-style selection). When Sticky is OFF, keys fire in 1 click and Caps Lock toggles ON/OFF with 1 tap.",
            "F1–F12 Functions & Hold-Repeat" to "Customize F1–F12 secondary Fn actions (PrtSc, ScrLk, Pause, Ins, Home, End, PgUp, PgDn, Mute, Vol-, Vol+, Menu) or switch to regular F1–F12 for both PC QWERTY and Mobile MOD pages. Enable Hold-to-Repeat independently for Backspace, Arrows, and Spacebar with tunable Hold Delay (150–1000 ms) and Repeat Interval (20–250 ms)."
        )
    ),
    GuideTopic(
        number = "4",
        title = "Using the \"X+key\" Combo System",
        summary = "Trigger 2-key shortcuts or chain up to 5 keys simultaneously on a touchscreen keyboard.",
        points = listOf(
            "2-Key Shortcuts" to "Tap X+key → tap Key 1 → tap Key 2 (for example: X+key → Ctrl → C or Alt → Tab) to send them together.",
            "3–5 Key Chains" to "Continue chaining by tapping X+key between keys (X+key → Ctrl → X+key → Shift → Esc) for up to 5 keys in a single chord.",
            "Quick ON/OFF Cancel" to "Tapped X+key by mistake? Tap X+key a second time before choosing another key (or tap Clear on the status bar) to cancel immediately.",
            "Long-Press X+key Lock" to "Press and hold X+key to enter X+LOCK mode, tap up to 5 keys sequentially without tapping X+key again, then tap X+key once to send the entire combination."
        )
    ),
    GuideTopic(
        number = "5",
        title = "Extra Details & Helpful Tips",
        summary = "Small quality-of-life touches built into WishKey.",
        points = listOf(
            "Typewriting Icon on Sliders" to "Every non-color horizontal slider (height, corner roundness, vibration, volume, pitch, hold delay, repeat speed) has a keyboard icon at its right — tap it to type an exact number instead of dragging.",
            "Top-Right UI Theme Button" to "Tap the circular icon in the top-right corner of any Settings screen to cycle Light Mode (Sun) → Dark Mode (Moon) → Follow System (Phone) without altering your keyboard colors.",
            "Navigation-Bar Clearance" to "WishKey always renders above Android's bottom navigation/gesture bar and syncs the lower bar tint to your board background so bottom-row keys stay easy to tap.",
            "Live Keyboard Preview Playground" to "Use Card 2 (Live Keyboard Preview) right on the main Settings page — including the Mobile Text vs. Number (0–9) field toggle — to test animations, sounds, modifiers, and X+key before switching apps."
        )
    ),
    GuideTopic(
        number = "6",
        title = "Privacy & User Safety",
        summary = "Built to type safely with zero data collection and zero network access.",
        points = listOf(
            "No Internet Permission (100% Offline)" to "WishKey only requests the system VIBRATE permission for optional haptic feedback. It has no INTERNET or background network permissions, so nothing can ever leave your device.",
            "No Keystroke Logging or Analytics" to "Typed characters, shortcuts, and emojis pass directly to your active app through Android's standard InputConnection API — WishKey does not record history, log keystrokes, or run analytics/ads.",
            "Local On-Device Settings Only" to "Your colors, 3 Saved Themes, layout mode, and sound choices are stored solely in private on-device SharedPreferences and are erased automatically if you clear app data or uninstall.",
            "Safe for Passwords & Sensitive Fields" to "Because WishKey runs entirely offline with no prediction database or cloud sync, passwords, PINs, and OTP codes stay strictly between you and the app you are typing into."
        )
    )
)

@Composable
private fun UserGuideScreen(
    settings: KeyboardSettings,
    onBack: () -> Unit,
    onCycleUiTheme: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(scheme.background)
            .systemBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            OutlinedButton(onClick = onBack) {
                Text("← Back", fontSize = 12.sp)
            }
            Text(
                text = "User Guide & Privacy",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = scheme.onBackground
            )
            SettingsUiThemeCircleButton(
                currentMode = settings.settingsUiThemeMode,
                onCycle = onCycleUiTheme
            )
        }

        WISHKEY_GUIDE_TOPICS.forEach { topic ->
            GuideTopicCard(topic = topic)
        }
    }
}

@Composable
private fun GuideTopicCard(topic: GuideTopic) {
    val scheme = MaterialTheme.colorScheme
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = scheme.surface),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(
            modifier = Modifier.padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(26.dp)
                        .clip(CircleShape)
                        .background(scheme.primary),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = topic.number,
                        color = scheme.onPrimary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = topic.title,
                        color = scheme.onSurface,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = topic.summary,
                        color = scheme.onSurfaceVariant,
                        fontSize = 11.sp
                    )
                }
            }

            topic.points.forEach { (heading, body) ->
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(10.dp))
                        .background(scheme.surfaceVariant)
                        .padding(10.dp),
                    verticalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    Text(
                        text = heading,
                        color = scheme.primary,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                    Text(
                        text = body,
                        color = scheme.onSurface,
                        fontSize = 11.sp,
                        lineHeight = 16.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun VisualExperienceScreen(
    settings: KeyboardSettings,
    previewSoundPlayer: KeySoundPlayer,
    onBack: () -> Unit,
    onCycleUiTheme: () -> Unit,
    onUpdate: ((KeyboardSettings) -> KeyboardSettings) -> Unit,
    onApplyPreset: (ThemePreset) -> Unit,
    onApplyHex: (String) -> Boolean,
    onResetDesign: () -> Unit,
    onAddSavedTheme: (String) -> Boolean,
    onApplySavedTheme: (String) -> Unit,
    onUpdateSavedTheme: (String, String, Boolean) -> Unit,
    onMoveSavedTheme: (Int, Int) -> Unit,
    onRemoveSavedTheme: (String) -> Unit,
    onTestVibration: (Int) -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val screenHeightDp = LocalConfiguration.current.screenHeightDp
    var hexDraft by remember(settings.red, settings.green, settings.blue) {
        mutableStateOf(settings.hexCode)
    }
    var hexError by remember { mutableStateOf(false) }
    var newThemeName by remember { mutableStateOf("") }
    var editingTheme by remember { mutableStateOf<SavedDesignTheme?>(null) }
    var editThemeNameDraft by remember { mutableStateOf("") }
    var editThemeOverwriteDesign by remember { mutableStateOf(true) }

    val activeColor = remember(settings.red, settings.green, settings.blue, settings.brightness) {
        ThemeColorUtils.applyBrightness(settings.red, settings.green, settings.blue, settings.brightness)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(scheme.background)
            .systemBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            OutlinedButton(onClick = onBack) {
                Text("← Back", fontSize = 12.sp)
            }
            Text(
                text = "Visual & Experience",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = scheme.onBackground
            )
            SettingsUiThemeCircleButton(
                currentMode = settings.settingsUiThemeMode,
                onCycle = onCycleUiTheme
            )
        }

        // Appearance & Tactile Feedback (without UI theme dropdown)
        SectionCard(title = "Appearance & Tactile Feedback") {
            ClickEffectDropdownRow(
                currentEffect = settings.keyClickEffect,
                onSelect = { effect -> onUpdate { it.copy(keyClickEffect = effect) } }
            )
            Text(
                text = settings.keyClickEffect.description,
                color = scheme.onSurfaceVariant,
                fontSize = 11.sp
            )

            Spacer(modifier = Modifier.height(2.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Key Press Vibration", color = scheme.onSurface, fontSize = 14.sp)
                    Text(
                        "Haptic pulse duration: ${settings.vibrationDurationMs} ms",
                        color = scheme.onSurfaceVariant,
                        fontSize = 11.sp
                    )
                }
                Switch(
                    checked = settings.vibrationEnabled,
                    onCheckedChange = { enabled ->
                        onUpdate { it.copy(vibrationEnabled = enabled) }
                    }
                )
            }

            if (settings.vibrationEnabled) {
                SliderWithTypeInputRow(
                    value = settings.vibrationDurationMs.toFloat(),
                    valueRange = 10f..80f,
                    currentIntValue = settings.vibrationDurationMs,
                    minInt = 10,
                    maxInt = 80,
                    dialogTitle = "Vibration Duration",
                    unitSuffix = "ms",
                    onValueChange = { ms ->
                        onUpdate { it.copy(vibrationDurationMs = ms.roundToInt().coerceIn(10, 80)) }
                    }
                )
                OutlinedButton(
                    onClick = { onTestVibration(settings.vibrationDurationMs) },
                    modifier = Modifier.align(Alignment.End)
                ) {
                    Text("Test Vibration", fontSize = 12.sp)
                }
            }
        }

        // Key Click Audio & Sound Settings
        SectionCard(title = "Key Click Audio & Sound") {
            KeyClickSoundDropdownRow(
                currentSound = settings.keyClickSound,
                onSelect = { sound -> onUpdate { it.copy(keyClickSound = sound) } }
            )
            Text(
                text = settings.keyClickSound.description,
                color = scheme.onSurfaceVariant,
                fontSize = 11.sp
            )

            if (settings.keyClickSound != KeyClickSound.NONE) {
                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text("Audio Volume & Boost", color = scheme.onSurface, fontSize = 14.sp)
                    Text(
                        text = if (settings.keyAudioVolumePercent > 100) {
                            "${settings.keyAudioVolumePercent}% (Boost)"
                        } else {
                            "${settings.keyAudioVolumePercent}%"
                        },
                        color = scheme.primary,
                        fontSize = 13.sp,
                        fontFamily = FontFamily.Monospace,
                        fontWeight = FontWeight.Bold
                    )
                }
                SliderWithTypeInputRow(
                    value = settings.keyAudioVolumePercent.toFloat(),
                    valueRange = 0f..200f,
                    currentIntValue = settings.keyAudioVolumePercent,
                    minInt = 0,
                    maxInt = 200,
                    dialogTitle = "Audio Volume & Boost",
                    unitSuffix = "%",
                    onValueChange = { pct ->
                        onUpdate { it.copy(keyAudioVolumePercent = ThemeColorUtils.clampAudioVolumePercent(pct.roundToInt())) }
                    }
                )

                if (settings.keyClickSound != KeyClickSound.SYSTEM_DEFAULT) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text("Tone / Pitch Speed", color = scheme.onSurface, fontSize = 14.sp)
                        Text(
                            text = "${settings.keyAudioPitchPercent}%",
                            color = scheme.primary,
                            fontSize = 13.sp,
                            fontFamily = FontFamily.Monospace,
                            fontWeight = FontWeight.Bold
                        )
                    }
                    SliderWithTypeInputRow(
                        value = settings.keyAudioPitchPercent.toFloat(),
                        valueRange = 75f..150f,
                        currentIntValue = settings.keyAudioPitchPercent,
                        minInt = 75,
                        maxInt = 150,
                        dialogTitle = "Tone / Pitch Speed",
                        unitSuffix = "%",
                        onValueChange = { pct ->
                            onUpdate { it.copy(keyAudioPitchPercent = ThemeColorUtils.clampAudioPitchPercent(pct.roundToInt())) }
                        }
                    )
                }

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (settings.keyClickSound != KeyClickSound.SYSTEM_DEFAULT) {
                        FilterChip(
                            selected = settings.audioVaryPitchSlightly,
                            onClick = { onUpdate { it.copy(audioVaryPitchSlightly = !it.audioVaryPitchSlightly) } },
                            label = { Text("Natural Key Variation", fontSize = 11.sp) }
                        )
                    }
                    FilterChip(
                        selected = settings.audioDifferentSpecialKeys,
                        onClick = { onUpdate { it.copy(audioDifferentSpecialKeys = !it.audioDifferentSpecialKeys) } },
                        label = { Text("Distinct Space/⌫/⏎", fontSize = 11.sp) }
                    )
                    FilterChip(
                        selected = settings.audioOnKeyRepeat,
                        onClick = { onUpdate { it.copy(audioOnKeyRepeat = !it.audioOnKeyRepeat) } },
                        label = { Text("Sound on Hold-Repeat", fontSize = 11.sp) }
                    )
                    FilterChip(
                        selected = settings.respectSilentMode,
                        onClick = { onUpdate { it.copy(respectSilentMode = !it.respectSilentMode) } },
                        label = { Text("Follow Silent Mode", fontSize = 11.sp) }
                    )
                }

                OutlinedButton(
                    onClick = { previewSoundPlayer.playKeyClick(settings) },
                    modifier = Modifier.align(Alignment.End)
                ) {
                    Text("Test Click Sound", fontSize = 12.sp)
                }
            }
        }

        // Size, Font & Key Corner Shape
        SectionCard(title = "Size, Font & Key Corner Shape") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Screen Height Coverage", color = scheme.onSurface, fontSize = 14.sp)
                Text(
                    text = "${settings.keyboardHeightPercent.roundToInt()}% (~${(screenHeightDp * settings.keyboardHeightPercent / 100f).roundToInt()} dp)",
                    color = scheme.primary,
                    fontSize = 13.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold
                )
            }
            SliderWithTypeInputRow(
                value = settings.keyboardHeightPercent,
                valueRange = 20f..95f,
                currentIntValue = settings.keyboardHeightPercent.roundToInt(),
                minInt = 20,
                maxInt = 95,
                dialogTitle = "Screen Height Coverage",
                unitSuffix = "%",
                onValueChange = { value ->
                    onUpdate { it.copy(keyboardHeightPercent = ThemeColorUtils.clampHeightPercent(value)) }
                }
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    "30%" to 30f,
                    "40%" to 40f,
                    "60%" to 60f,
                    "80%" to 80f,
                    "95% Max" to 95f
                ).forEach { (label, pct) ->
                    FilterChip(
                        selected = kotlin.math.abs(settings.keyboardHeightPercent - pct) < 1.5f,
                        onClick = { onUpdate { it.copy(keyboardHeightPercent = pct) } },
                        label = { Text(label, fontSize = 11.sp) }
                    )
                }
            }

            Spacer(modifier = Modifier.height(6.dp))
            FontFamilyDropdownRow(
                currentFont = settings.keyFont,
                onSelect = { font ->
                    onUpdate { it.copy(keyFont = font) }
                }
            )

            Spacer(modifier = Modifier.height(6.dp))
            FontSizeDropdownRow(
                currentSp = settings.keyFontSizeSp,
                onSelect = { sp ->
                    onUpdate { it.copy(keyFontSizeSp = ThemeColorUtils.clampFontSizeSp(sp)) }
                }
            )

            Spacer(modifier = Modifier.height(8.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Key Corner Roundness", color = scheme.onSurface, fontSize = 14.sp)
                Text(
                    text = "${settings.keyCornerRadiusDp.roundToInt()} dp",
                    color = scheme.primary,
                    fontSize = 13.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold
                )
            }
            SliderWithTypeInputRow(
                value = settings.keyCornerRadiusDp,
                valueRange = 0f..20f,
                currentIntValue = settings.keyCornerRadiusDp.roundToInt(),
                minInt = 0,
                maxInt = 20,
                dialogTitle = "Key Corner Roundness",
                unitSuffix = "dp",
                onValueChange = { r ->
                    onUpdate { it.copy(keyCornerRadiusDp = ThemeColorUtils.clampCornerRadiusDp(r)) }
                }
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                listOf(
                    "Square 0dp" to 0f,
                    "Soft 6dp" to 6f,
                    "Round 12dp" to 12f,
                    "Pill 18dp" to 18f
                ).forEach { (label, rad) ->
                    FilterChip(
                        selected = kotlin.math.abs(settings.keyCornerRadiusDp - rad) < 1f,
                        onClick = { onUpdate { it.copy(keyCornerRadiusDp = rad) } },
                        label = { Text(label, fontSize = 11.sp) }
                    )
                }
            }
        }

        // Universal Keyboard Color (RGB + Brightness + Hex) & Auto Contrast
        val resolvedPalette = remember(settings) { ThemeColorUtils.resolvePalette(settings) }
        SectionCard(title = "Universal Keyboard Color & Contrast") {
            Text(
                text = "Matches device navigation bar color below the keyboard, auto-adjusts font contrast, and separates Character keys from Functional keys.",
                fontSize = 11.sp,
                color = scheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ThemePreset.entries.filter { it != ThemePreset.CUSTOM }.forEach { preset ->
                    FilterChip(
                        selected = settings.themePreset == preset,
                        onClick = { onApplyPreset(preset) },
                        label = { Text(preset.title, fontSize = 11.sp) }
                    )
                }
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clip(RoundedCornerShape(10.dp))
                    .background(resolvedPalette.boardBackground)
                    .padding(8.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(settings.keyCornerRadiusDp.dp))
                        .background(resolvedPalette.characterKeySurface)
                        .border(1.dp, resolvedPalette.keyBorder, RoundedCornerShape(settings.keyCornerRadiusDp.dp))
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Char (A, 1, Space)",
                        color = resolvedPalette.characterTextPrimary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(settings.keyCornerRadiusDp.dp))
                        .background(resolvedPalette.functionalKeySurface)
                        .border(1.dp, resolvedPalette.keyBorder, RoundedCornerShape(settings.keyCornerRadiusDp.dp))
                        .padding(vertical = 8.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "Func (Ctrl, F1, ⏎)",
                        color = resolvedPalette.functionalTextPrimary,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold
                    )
                }
            }

            Spacer(modifier = Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(activeColor)
                        .border(2.dp, scheme.outline, CircleShape)
                )
                OutlinedTextField(
                    value = hexDraft,
                    onValueChange = { input ->
                        hexDraft = input.uppercase()
                        val valid = onApplyHex(input)
                        hexError = input.isNotBlank() && !valid
                    },
                    label = { Text("Universal Hex Color (#RRGGBB)") },
                    isError = hexError,
                    singleLine = true,
                    modifier = Modifier.weight(1f)
                )
            }

            RgbSliderRow(
                label = "R",
                value = settings.red,
                trackColor = Color(0xFFEF4444),
                onChange = { r ->
                    onUpdate { it.copy(themePreset = ThemePreset.CUSTOM, red = r) }
                }
            )
            RgbSliderRow(
                label = "G",
                value = settings.green,
                trackColor = Color(0xFF22C55E),
                onChange = { g ->
                    onUpdate { it.copy(themePreset = ThemePreset.CUSTOM, green = g) }
                }
            )
            RgbSliderRow(
                label = "B",
                value = settings.blue,
                trackColor = Color(0xFF3B82F6),
                onChange = { b ->
                    onUpdate { it.copy(themePreset = ThemePreset.CUSTOM, blue = b) }
                }
            )

            Text(
                text = "Brightness (${(settings.brightness * 100).roundToInt()}%)",
                color = scheme.onSurface,
                fontSize = 13.sp
            )
            Slider(
                value = settings.brightness,
                onValueChange = { b ->
                    onUpdate { it.copy(brightness = ThemeColorUtils.clampBrightness(b)) }
                },
                valueRange = 0.15f..1.0f,
                colors = SliderDefaults.colors(thumbColor = scheme.primary, activeTrackColor = scheme.primary)
            )
            Spacer(modifier = Modifier.height(6.dp))
            OutlinedButton(
                onClick = onResetDesign,
                modifier = Modifier.fillMaxWidth()
            ) {
                Text(
                    "Reset Design to Default (Emerald Pine · Lemon Milk · Press Darken)",
                    fontSize = 11.sp
                )
            }
        }

        // Saved Themes (Up to 3)
        SectionCard(title = "Saved Themes (${settings.savedThemes.size}/${KeyboardSettings.MAX_SAVED_THEMES})") {
            Text(
                text = "Save up to 3 custom design setups (color, font, size, height, corner, animation, and sticky rules). Add, apply, edit, rearrange, or remove anytime.",
                fontSize = 11.sp,
                color = scheme.onSurfaceVariant
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = newThemeName,
                    onValueChange = { newThemeName = it },
                    label = { Text("Theme name (e.g. Coral Work)") },
                    singleLine = true,
                    enabled = settings.savedThemes.size < KeyboardSettings.MAX_SAVED_THEMES,
                    modifier = Modifier.weight(1f)
                )
                Button(
                    onClick = {
                        val fallback = if (settings.themePreset != ThemePreset.CUSTOM) {
                            settings.themePreset.title
                        } else {
                            "Theme ${settings.savedThemes.size + 1}"
                        }
                        val saved = onAddSavedTheme(newThemeName.ifBlank { fallback })
                        if (saved) {
                            newThemeName = ""
                        }
                    },
                    enabled = settings.savedThemes.size < KeyboardSettings.MAX_SAVED_THEMES
                ) {
                    Text(
                        if (settings.savedThemes.size >= KeyboardSettings.MAX_SAVED_THEMES) "Full (3/3)" else "Save",
                        fontSize = 12.sp
                    )
                }
            }

            if (settings.savedThemes.isEmpty()) {
                Text(
                    text = "No saved themes yet. Customize your keyboard and tap Save to keep up to 3 presets.",
                    fontSize = 12.sp,
                    color = scheme.onSurfaceVariant
                )
            } else {
                settings.savedThemes.forEachIndexed { index, theme ->
                    val themeColor = ThemeColorUtils.applyBrightness(
                        theme.red,
                        theme.green,
                        theme.blue,
                        theme.brightness
                    )
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(scheme.surfaceVariant)
                            .border(1.dp, scheme.outline, RoundedCornerShape(10.dp))
                            .padding(10.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .background(themeColor)
                                    .border(1.dp, scheme.outline, CircleShape)
                            )
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = "${index + 1}. ${theme.name}",
                                    color = scheme.onSurface,
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 13.sp
                                )
                                Text(
                                    text = "${ThemeColorUtils.toHex(theme.red, theme.green, theme.blue)} · ${theme.keyFont.title} · ${theme.keyFontSizeSp}sp · ${theme.keyboardHeightPercent.roundToInt()}% · ${theme.keyCornerRadiusDp.roundToInt()}dp",
                                    color = scheme.onSurfaceVariant,
                                    fontSize = 11.sp
                                )
                            }
                            Button(
                                onClick = { onApplySavedTheme(theme.id) }
                            ) {
                                Text("Apply", fontSize = 11.sp)
                            }
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            OutlinedButton(
                                onClick = {
                                    editingTheme = theme
                                    editThemeNameDraft = theme.name
                                    editThemeOverwriteDesign = true
                                },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Edit", fontSize = 11.sp)
                            }
                            OutlinedButton(
                                onClick = { onMoveSavedTheme(index, index - 1) },
                                enabled = index > 0
                            ) {
                                Text("↑", fontSize = 12.sp)
                            }
                            OutlinedButton(
                                onClick = { onMoveSavedTheme(index, index + 1) },
                                enabled = index < settings.savedThemes.lastIndex
                            ) {
                                Text("↓", fontSize = 12.sp)
                            }
                            OutlinedButton(
                                onClick = { onRemoveSavedTheme(theme.id) }
                            ) {
                                Text("Remove", fontSize = 11.sp)
                            }
                        }
                    }
                }
            }
        }
    }

    editingTheme?.let { target ->
        AlertDialog(
            onDismissRequest = { editingTheme = null },
            title = { Text("Edit Saved Theme") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    OutlinedTextField(
                        value = editThemeNameDraft,
                        onValueChange = { editThemeNameDraft = it },
                        label = { Text("Theme name") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { editThemeOverwriteDesign = !editThemeOverwriteDesign },
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Checkbox(
                            checked = editThemeOverwriteDesign,
                            onCheckedChange = { editThemeOverwriteDesign = it }
                        )
                        Text(
                            text = "Update saved colors, font, size, height, corner & sticky settings with current design",
                            fontSize = 12.sp,
                            color = scheme.onSurface
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onUpdateSavedTheme(
                            target.id,
                            editThemeNameDraft.ifBlank { target.name },
                            editThemeOverwriteDesign
                        )
                        editingTheme = null
                    }
                ) {
                    Text("Save Changes")
                }
            },
            dismissButton = {
                TextButton(onClick = { editingTheme = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun FunctionsFeaturesScreen(
    settings: KeyboardSettings,
    onBack: () -> Unit,
    onCycleUiTheme: () -> Unit,
    onUpdate: ((KeyboardSettings) -> KeyboardSettings) -> Unit,
    onOpenModifierStickyPage: () -> Unit,
    onOpenFKeyPage: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val isMobileArrangement = settings.keyboardArrangement == KeyboardArrangement.MOBILE_QWERTY
    val visibleModifiers = ModifierKey.entries
    val enabledStickyMods = visibleModifiers.filter { settings.modifierStickyEnabled[it] == true }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(scheme.background)
            .systemBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            OutlinedButton(onClick = onBack) {
                Text("← Back", fontSize = 12.sp)
            }
            Text(
                text = "Functions & Features",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = scheme.onBackground
            )
            SettingsUiThemeCircleButton(
                currentMode = settings.settingsUiThemeMode,
                onCycle = onCycleUiTheme
            )
        }

        // Top Rows & Meta Key Options
        SectionCard(title = "Top Rows & Meta Key Style") {
            // F1–F12 Row toggle (PC QWERTY only; keeps Esc on row 1 when disabled)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .alpha(if (isMobileArrangement) 0.48f else 1f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isMobileArrangement) {
                            "F1–F12 Top Row (PC QWERTY only)"
                        } else {
                            "Show F1–F12 Top Row"
                        },
                        color = scheme.onSurface,
                        fontSize = 14.sp
                    )
                    Text(
                        text = if (isMobileArrangement) {
                            "Inactive in Mobile QWERTY Keyboard mode"
                        } else if (settings.pcFKeyRowEnabled) {
                            "F1–F12 & Esc displayed on top row"
                        } else {
                            "F1–F12 hidden · Esc kept on top-left of Number Row"
                        },
                        color = scheme.onSurfaceVariant,
                        fontSize = 11.sp
                    )
                }
                Switch(
                    checked = !isMobileArrangement && settings.pcFKeyRowEnabled,
                    enabled = !isMobileArrangement,
                    onCheckedChange = { enabled ->
                        onUpdate { it.copy(pcFKeyRowEnabled = enabled) }
                    }
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Number Row toggle (Mobile QWERTY only; locked ON in PC QWERTY)
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .alpha(if (isMobileArrangement) 1f else 0.52f),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = if (isMobileArrangement) {
                            "Number Row (0–9)"
                        } else {
                            "Number Row (Always ON in PC QWERTY)"
                        },
                        color = scheme.onSurface,
                        fontSize = 14.sp
                    )
                    Text(
                        text = if (isMobileArrangement) {
                            "When off, long-press Q–P for 1–0 (or tap ?123)"
                        } else {
                            "Number row toggle applies to Mobile QWERTY Keyboard only"
                        },
                        color = scheme.onSurfaceVariant,
                        fontSize = 11.sp
                    )
                }
                Switch(
                    checked = if (isMobileArrangement) settings.numRowEnabled else true,
                    enabled = isMobileArrangement,
                    onCheckedChange = { enabled ->
                        if (isMobileArrangement) {
                            onUpdate { it.copy(numRowEnabled = enabled) }
                        }
                    }
                )
            }

            Spacer(modifier = Modifier.height(6.dp))

            // Meta / Win Key Customization (applies to PC QWERTY and Mobile MOD page)
            Column(
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Text(
                    text = "Meta / Win Key Appearance (Logo or Custom Word)",
                    color = scheme.onSurface,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Medium
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    MetaKeyStyle.entries.forEach { style ->
                        val iconRes = when (style) {
                            MetaKeyStyle.WINDOWS_LOGO -> R.drawable.ic_meta_windows
                            MetaKeyStyle.COMMAND_LOGO -> R.drawable.ic_meta_command
                            MetaKeyStyle.DIAMOND_LOGO -> R.drawable.ic_meta_diamond
                            else -> null
                        }
                        FilterChip(
                            selected = settings.metaKeyStyle == style,
                            onClick = { onUpdate { it.copy(metaKeyStyle = style) } },
                            leadingIcon = if (iconRes != null) {
                                {
                                    Image(
                                        painter = painterResource(id = iconRes),
                                        contentDescription = style.title,
                                        colorFilter = ColorFilter.tint(
                                            if (settings.metaKeyStyle == style) scheme.primary else scheme.onSurfaceVariant
                                        ),
                                        modifier = Modifier.size(16.dp)
                                    )
                                }
                            } else {
                                null
                            },
                            label = { Text(style.title, fontSize = 11.sp) }
                        )
                    }
                }
                if (settings.metaKeyStyle == MetaKeyStyle.CUSTOM_WORD) {
                    var metaDraft by remember(settings.customMetaLabel) {
                        mutableStateOf(settings.customMetaLabel)
                    }
                    OutlinedTextField(
                        value = metaDraft,
                        onValueChange = { raw ->
                            val clean = raw.take(8)
                            metaDraft = clean
                            onUpdate {
                                it.copy(customMetaLabel = ThemeColorUtils.sanitizeMetaCustomLabel(clean))
                            }
                        },
                        label = { Text("Custom Meta Key Word (default: Win)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        }

        // 2C. Modifier & System Keys Sub-Page Card
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .clickable(onClick = onOpenModifierStickyPage),
            colors = CardDefaults.cardColors(containerColor = scheme.surface),
            shape = RoundedCornerShape(14.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "Modifier & System Keys (Sticky & Shift Lock)",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = scheme.onSurface
                    )
                    Text(
                        text = if (enabledStickyMods.isEmpty()) {
                            "All sticky toggles OFF (1-click standard) · Tap to configure"
                        } else {
                            "Sticky: ${enabledStickyMods.joinToString(", ") { it.displayName }} · PC & Mobile MOD"
                        },
                        fontSize = 12.sp,
                        color = scheme.primary
                    )
                }
                Text(
                    text = "Open →",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = scheme.primary
                )
            }
        }

        // 2D. F1–F12 Function Assignment Sub-Page Card (active in Mobile MOD mode, or PC when F-key row is enabled)
        val fKeyCardInactive = !isMobileArrangement && !settings.pcFKeyRowEnabled
        val fKeySummary = if (!isMobileArrangement && !settings.pcFKeyRowEnabled) {
            "F1–F12 row is disabled above (Esc kept on row 1)"
        } else if (!settings.fKeyFunctionsEnabled) {
            "Disabled: Regular F1–F12 keys · Tap to configure"
        } else {
            val activeCount = (1..12).count { num ->
                (settings.fKeyAssignments[num] ?: FnKeyAction.defaultForFKey(num)) != FnKeyAction.NONE
            }
            val customCount = (1..12).count { num ->
                (settings.fKeyAssignments[num] ?: FnKeyAction.defaultForFKey(num)) != FnKeyAction.defaultForFKey(num)
            }
            val scopeLabel = if (isMobileArrangement) "Mobile MOD page · " else ""
            if (customCount == 0) {
                "${scopeLabel}Default Fn actions active (12/12) · Tap to reassign or disable"
            } else {
                "${scopeLabel}Custom: $activeCount/12 Fn functions active ($customCount changed)"
            }
        }
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(14.dp))
                .alpha(if (fKeyCardInactive) 0.45f else 1f)
                .then(if (!fKeyCardInactive) Modifier.clickable(onClick = onOpenFKeyPage) else Modifier),
            colors = CardDefaults.cardColors(
                containerColor = if (fKeyCardInactive) scheme.surfaceVariant else scheme.surface
            ),
            shape = RoundedCornerShape(14.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text(
                        text = "F1–F12 Function Assignment",
                        fontSize = 15.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = if (fKeyCardInactive) scheme.onSurfaceVariant else scheme.onSurface
                    )
                    Text(
                        text = fKeySummary,
                        fontSize = 12.sp,
                        color = if (fKeyCardInactive) scheme.onSurfaceVariant else scheme.primary
                    )
                }
                Text(
                    text = if (fKeyCardInactive) "Inactive" else "Open →",
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = if (fKeyCardInactive) scheme.onSurfaceVariant else scheme.primary
                )
            }
        }

        // 2E. Long-Press Key Repeat (Backspace, Arrows, Spacebar)
        SectionCard(title = "Long-Press Repeat (Backspace, Arrows, Space)") {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("Enable Hold-to-Repeat", color = scheme.onSurface, fontSize = 14.sp)
                    Text(
                        "Press & hold Backspace, Arrow keys, or Spacebar to repeat",
                        color = scheme.onSurfaceVariant,
                        fontSize = 11.sp
                    )
                }
                Switch(
                    checked = settings.keyRepeatEnabled,
                    onCheckedChange = { enabled ->
                        onUpdate { it.copy(keyRepeatEnabled = enabled) }
                    }
                )
            }

            if (settings.keyRepeatEnabled) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterChip(
                        selected = settings.repeatBackspaceEnabled,
                        onClick = { onUpdate { it.copy(repeatBackspaceEnabled = !it.repeatBackspaceEnabled) } },
                        label = { Text("Backspace", fontSize = 11.sp) }
                    )
                    FilterChip(
                        selected = settings.repeatArrowsEnabled,
                        onClick = { onUpdate { it.copy(repeatArrowsEnabled = !it.repeatArrowsEnabled) } },
                        label = { Text("Arrows (↑↓←→)", fontSize = 11.sp) }
                    )
                    FilterChip(
                        selected = settings.repeatSpaceEnabled,
                        onClick = { onUpdate { it.copy(repeatSpaceEnabled = !it.repeatSpaceEnabled) } },
                        label = { Text("Spacebar", fontSize = 11.sp) }
                    )
                }

                Spacer(modifier = Modifier.height(4.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Hold Delay (Input)", color = scheme.onSurface, fontSize = 13.sp)
                    Text(
                        text = "${settings.repeatInitialDelayMs} ms",
                        color = scheme.primary,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                SliderWithTypeInputRow(
                    value = settings.repeatInitialDelayMs.toFloat(),
                    valueRange = 150f..1000f,
                    currentIntValue = settings.repeatInitialDelayMs,
                    minInt = 150,
                    maxInt = 1000,
                    dialogTitle = "Hold Delay (Input)",
                    unitSuffix = "ms",
                    onValueChange = { ms ->
                        onUpdate { it.copy(repeatInitialDelayMs = ThemeColorUtils.clampRepeatInitialDelayMs(ms.roundToInt())) }
                    }
                )

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text("Repeat Interval (Output)", color = scheme.onSurface, fontSize = 13.sp)
                    Text(
                        text = "${settings.repeatIntervalMs} ms",
                        color = scheme.primary,
                        fontFamily = FontFamily.Monospace,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
                SliderWithTypeInputRow(
                    value = settings.repeatIntervalMs.toFloat(),
                    valueRange = 20f..250f,
                    currentIntValue = settings.repeatIntervalMs,
                    minInt = 20,
                    maxInt = 250,
                    dialogTitle = "Repeat Interval (Output)",
                    unitSuffix = "ms",
                    onValueChange = { ms ->
                        onUpdate { it.copy(repeatIntervalMs = ThemeColorUtils.clampRepeatIntervalMs(ms.roundToInt())) }
                    }
                )
            }
        }
    }
}

@Composable
private fun FKeySettingsScreen(
    settings: KeyboardSettings,
    onBack: () -> Unit,
    onCycleUiTheme: () -> Unit,
    onToggleEnabled: (Boolean) -> Unit,
    onAssignFKey: (Int, FnKeyAction) -> Unit,
    onResetFKeys: () -> Unit,
    onDisableAllFKeys: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(scheme.background)
            .systemBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            OutlinedButton(onClick = onBack) {
                Text("← Back", fontSize = 12.sp)
            }
            Text(
                text = "F1–F12 Functions",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = scheme.onBackground
            )
            SettingsUiThemeCircleButton(
                currentMode = settings.settingsUiThemeMode,
                onCycle = onCycleUiTheme
            )
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = scheme.surface),
            shape = RoundedCornerShape(14.dp)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text("Enable F1–F12 Secondary Functions", color = scheme.onSurface, fontSize = 14.sp)
                        Text(
                            if (settings.fKeyFunctionsEnabled) {
                                "Reassign Fn actions below or set individual keys to Disabled"
                            } else {
                                "Disabled: F1–F12 act strictly as regular F-keys"
                            },
                            color = scheme.onSurfaceVariant,
                            fontSize = 11.sp
                        )
                    }
                    Switch(
                        checked = settings.fKeyFunctionsEnabled,
                        onCheckedChange = onToggleEnabled
                    )
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onResetFKeys,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Reset Defaults", fontSize = 11.sp)
                    }
                    OutlinedButton(
                        onClick = onDisableAllFKeys,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Regular F1–F12", fontSize = 11.sp)
                    }
                }
            }
        }

        if (settings.fKeyFunctionsEnabled) {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = scheme.surface),
                shape = RoundedCornerShape(14.dp)
            ) {
                Column(
                    modifier = Modifier.padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    (1..12).forEach { fNum ->
                        val currentAction = settings.fKeyAssignments[fNum] ?: FnKeyAction.defaultForFKey(fNum)
                        FKeyAssignmentRow(
                            fNumber = fNum,
                            currentAction = currentAction,
                            onSelect = { action -> onAssignFKey(fNum, action) }
                        )
                    }
                }
            }
        }
    }

}

@Composable
private fun ModifierStickySettingsScreen(
    settings: KeyboardSettings,
    onBack: () -> Unit,
    onCycleUiTheme: () -> Unit,
    onToggleModifier: (ModifierKey, Boolean) -> Unit,
    onSetAll: (Boolean) -> Unit,
    onResetDefaults: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val isMobileMode = settings.keyboardArrangement == KeyboardArrangement.MOBILE_QWERTY
    val modifiersToShow = ModifierKey.entries

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(scheme.background)
            .systemBarsPadding()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            OutlinedButton(onClick = onBack) {
                Text("← Back", fontSize = 12.sp)
            }
            Text(
                text = "Modifier & System Keys",
                fontSize = 18.sp,
                fontWeight = FontWeight.Bold,
                color = scheme.onBackground
            )
            SettingsUiThemeCircleButton(
                currentMode = settings.settingsUiThemeMode,
                onCycle = onCycleUiTheme
            )
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = scheme.surface),
            shape = RoundedCornerShape(14.dp)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = if (isMobileMode) {
                        "Configure sticky behavior for all Mobile keys across QWERTY (upward outline Shift) and the MOD page (Shift, Ctrl, Win, Alt, Tab, Esc, Fn). Sticky keys stay armed across ABC / ?123 / MOD navigation."
                    } else {
                        "Default arrangement keeps Sticky ON for Ctrl, Alt, Shift, and Fn. Caps Lock toggles ON/OFF with 1 click when Sticky is OFF. Locking Shift in PC QWERTY holds Shift continuously until unlocked (like holding Shift on Windows to select objects)."
                    },
                    fontSize = 12.sp,
                    color = scheme.onSurfaceVariant
                )
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onResetDefaults,
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Default (Ctrl/Alt/Shift/Fn)", fontSize = 10.sp)
                    }
                    OutlinedButton(
                        onClick = { onSetAll(false) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Disable All", fontSize = 11.sp)
                    }
                    OutlinedButton(
                        onClick = { onSetAll(true) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Text("Enable All", fontSize = 11.sp)
                    }
                }
            }
        }

        Card(
            modifier = Modifier.fillMaxWidth(),
            colors = CardDefaults.cardColors(containerColor = scheme.surface),
            shape = RoundedCornerShape(14.dp)
        ) {
            Column(
                modifier = Modifier.padding(14.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                modifiersToShow.forEach { mod ->
                    val enabled = settings.modifierStickyEnabled[mod] == true
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(10.dp))
                            .background(scheme.surfaceVariant)
                            .border(
                                1.dp,
                                if (enabled) scheme.primary.copy(alpha = 0.65f) else scheme.outline,
                                RoundedCornerShape(10.dp)
                            )
                            .padding(horizontal = 12.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(
                            modifier = Modifier.weight(1f),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            if (mod == ModifierKey.SHIFT) {
                                Image(
                                    painter = painterResource(id = R.drawable.ic_shift_outline),
                                    contentDescription = "Shift",
                                    colorFilter = ColorFilter.tint(
                                        if (enabled) scheme.primary else scheme.onSurface
                                    ),
                                    modifier = Modifier.size(22.dp)
                                )
                            }
                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = if (isMobileMode && mod == ModifierKey.SHIFT) "Shift (Upward Arrow & MOD)" else mod.displayName,
                                    color = scheme.onSurface,
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.SemiBold
                                )
                                Text(
                                    text = when {
                                        enabled -> "Sticky ON: 1x click holds · 2x click activates function"
                                        mod == ModifierKey.CAPS_LOCK -> "Sticky OFF: 1-click toggles Caps Lock ON/OFF"
                                        else -> "Sticky OFF: Functions immediately after 1 click"
                                    },
                                    color = if (enabled) scheme.primary else scheme.onSurfaceVariant,
                                    fontSize = 11.sp
                                )
                            }
                        }
                        Switch(
                            checked = enabled,
                            onCheckedChange = { checked -> onToggleModifier(mod, checked) }
                        )
                    }
                }
            }
        }
    }

}

@Composable
private fun SettingsSectionHeader(
    number: String,
    title: String,
    subtitle: String
) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(top = 6.dp, bottom = 2.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Box(
            modifier = Modifier
                .size(28.dp)
                .clip(CircleShape)
                .background(scheme.primary),
            contentAlignment = Alignment.Center
        ) {
            Text(
                text = number,
                color = scheme.onPrimary,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold
            )
        }
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = title,
                fontSize = 17.sp,
                fontWeight = FontWeight.Bold,
                color = scheme.onBackground
            )
            Text(
                text = subtitle,
                fontSize = 11.sp,
                color = scheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun SettingsUiThemeCircleButton(
    currentMode: SettingsUiThemeMode,
    onCycle: () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    val iconRes = when (currentMode) {
        SettingsUiThemeMode.LIGHT -> R.drawable.ic_theme_sun
        SettingsUiThemeMode.DARK -> R.drawable.ic_theme_moon
        SettingsUiThemeMode.SYSTEM -> R.drawable.ic_theme_phone
    }
    Box(
        modifier = Modifier
            .size(42.dp)
            .clip(CircleShape)
            .background(scheme.surfaceVariant)
            .border(1.dp, scheme.outline, CircleShape)
            .clickable(onClick = onCycle),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painter = painterResource(id = iconRes),
            contentDescription = "${currentMode.title} · Tap to switch",
            colorFilter = ColorFilter.tint(scheme.onSurface),
            modifier = Modifier.size(22.dp)
        )
    }
}

@Composable
private fun KeyboardArrangementDropdownRow(
    currentArrangement: KeyboardArrangement,
    onSelect: (KeyboardArrangement) -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    var expanded by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(scheme.surfaceVariant)
            .border(1.dp, scheme.outline, RoundedCornerShape(10.dp))
            .clickable { expanded = true }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Layout Mode",
                color = scheme.onSurface,
                fontSize = 14.sp
            )
            Text(
                text = if (currentArrangement == KeyboardArrangement.PC_QWERTY) {
                    "Full laptop keys + F1–F12 + X+key"
                } else {
                    "Gboard phone layout + Emoji grid"
                },
                color = scheme.onSurfaceVariant,
                fontSize = 11.sp
            )
        }

        Box {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(scheme.primary.copy(alpha = 0.14f))
                    .border(1.dp, scheme.primary.copy(alpha = 0.55f), RoundedCornerShape(8.dp))
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text(
                    text = "${currentArrangement.title} ▾",
                    color = scheme.onSurface,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false }
            ) {
                KeyboardArrangement.entries.forEach { arrangement ->
                    DropdownMenuItem(
                        text = {
                            Column {
                                Text(
                                    text = arrangement.title,
                                    fontSize = 13.sp,
                                    fontWeight = if (arrangement == currentArrangement) FontWeight.Bold else FontWeight.Normal
                                )
                                Text(
                                    text = if (arrangement == KeyboardArrangement.PC_QWERTY) {
                                        "Full laptop keys + F1–F12 + X+key"
                                    } else {
                                        "Gboard phone layout + Emoji grid"
                                    },
                                    fontSize = 10.sp,
                                    color = scheme.onSurfaceVariant
                                )
                            }
                        },
                        onClick = {
                            expanded = false
                            onSelect(arrangement)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun SliderWithTypeInputRow(
    value: Float,
    valueRange: ClosedFloatingPointRange<Float>,
    currentIntValue: Int,
    minInt: Int,
    maxInt: Int,
    dialogTitle: String,
    unitSuffix: String,
    onValueChange: (Float) -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    var showDialog by remember { mutableStateOf(false) }
    var draft by remember { mutableStateOf("") }

    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Slider(
            value = value,
            onValueChange = onValueChange,
            valueRange = valueRange,
            modifier = Modifier.weight(1f),
            colors = SliderDefaults.colors(thumbColor = scheme.primary, activeTrackColor = scheme.primary)
        )
        Box(
            modifier = Modifier
                .size(36.dp)
                .clip(RoundedCornerShape(8.dp))
                .background(scheme.surfaceVariant)
                .border(1.dp, scheme.outline, RoundedCornerShape(8.dp))
                .clickable {
                    draft = currentIntValue.toString()
                    showDialog = true
                },
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(id = R.drawable.ic_slider_typewrite),
                contentDescription = "Type exact $dialogTitle value",
                colorFilter = ColorFilter.tint(scheme.onSurface),
                modifier = Modifier.size(20.dp)
            )
        }
    }

    if (showDialog) {
        AlertDialog(
            onDismissRequest = { showDialog = false },
            title = { Text(dialogTitle) },
            text = {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { raw ->
                        draft = raw.filter { it.isDigit() }.take(5)
                    },
                    label = { Text("Enter value ($minInt–$maxInt $unitSuffix)") },
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        val parsed = draft.toIntOrNull()
                        if (parsed != null) {
                            onValueChange(parsed.coerceIn(minInt, maxInt).toFloat())
                        }
                        showDialog = false
                    }
                ) {
                    Text("Apply")
                }
            },
            dismissButton = {
                TextButton(onClick = { showDialog = false }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun ArrangementOnboardingDialog(
    onSelectArrangement: (KeyboardArrangement) -> Unit
) {
    val scheme = MaterialTheme.colorScheme

    AlertDialog(
        onDismissRequest = {},
        properties = DialogProperties(
            dismissOnBackPress = false,
            dismissOnClickOutside = false
        ),
        title = {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Image(
                    painter = painterResource(id = R.drawable.wishkey_logo),
                    contentDescription = "WishKey Logo",
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(10.dp))
                )
                Column {
                    Text(
                        text = "Welcome to WishKey",
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Choose your starting keyboard",
                        fontSize = 12.sp,
                        color = scheme.onSurfaceVariant
                    )
                }
            }
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                KeyboardArrangement.entries.forEach { arrangement ->
                    val isPc = arrangement == KeyboardArrangement.PC_QWERTY
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(scheme.surfaceVariant)
                            .border(1.5.dp, scheme.primary.copy(alpha = 0.65f), RoundedCornerShape(12.dp))
                            .clickable { onSelectArrangement(arrangement) }
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = arrangement.title,
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = scheme.onSurface
                            )
                            Text(
                                text = "Choose →",
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = scheme.primary
                            )
                        }
                        Text(
                            text = if (isPc) {
                                "Full laptop keys (F1–F12, Ctrl, Alt, Win, X+key). Best for tablets, horizontal phones & KDE Connect."
                            } else {
                                "Compact phone layout with sticky Shift arrow, number pad & Unicode emoji grid. Best for daily portrait typing."
                            },
                            fontSize = 11.sp,
                            color = scheme.onSurfaceVariant
                        )
                    }
                }
                Text(
                    text = "You can switch anytime in Settings → 3. Keyboard Arrangement.",
                    fontSize = 11.sp,
                    color = scheme.onSurfaceVariant
                )
            }
        },
        confirmButton = {}
    )
}

@Composable
private fun ClickEffectDropdownRow(
    currentEffect: KeyClickEffect,
    onSelect: (KeyClickEffect) -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    var expanded by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(scheme.surfaceVariant)
            .border(1.dp, scheme.outline, RoundedCornerShape(10.dp))
            .clickable { expanded = true }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Key Click Animation",
                color = scheme.onSurface,
                fontSize = 14.sp
            )
            Text(
                text = "Applies to Spacebar & all keys · Darken-only or highlight modes",
                color = scheme.onSurfaceVariant,
                fontSize = 11.sp
            )
        }

        Box {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(scheme.primary.copy(alpha = 0.14f))
                    .border(1.dp, scheme.primary.copy(alpha = 0.55f), RoundedCornerShape(8.dp))
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text(
                    text = "${currentEffect.title} ▾",
                    color = scheme.onSurface,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false }
            ) {
                KeyClickEffect.entries.forEach { effect ->
                    val tag = when {
                        effect == KeyClickEffect.NONE -> "Off"
                        effect.hasHighlight -> "Highlight"
                        else -> "No Highlight"
                    }
                    DropdownMenuItem(
                        text = {
                            Column {
                                Text(
                                    text = "${effect.title} ($tag)",
                                    fontSize = 13.sp,
                                    fontWeight = if (effect == currentEffect) FontWeight.Bold else FontWeight.Normal
                                )
                                Text(
                                    text = effect.description,
                                    fontSize = 10.sp,
                                    color = scheme.onSurfaceVariant
                                )
                            }
                        },
                        onClick = {
                            expanded = false
                            onSelect(effect)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun KeyClickSoundDropdownRow(
    currentSound: KeyClickSound,
    onSelect: (KeyClickSound) -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    var expanded by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(scheme.surfaceVariant)
            .border(1.dp, scheme.outline, RoundedCornerShape(10.dp))
            .clickable { expanded = true }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Key Click Sound",
                color = scheme.onSurface,
                fontSize = 14.sp
            )
            Text(
                text = "Choose uploaded audio, system sound, or None",
                color = scheme.onSurfaceVariant,
                fontSize = 11.sp
            )
        }

        Box {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(scheme.primary.copy(alpha = 0.14f))
                    .border(1.dp, scheme.primary.copy(alpha = 0.55f), RoundedCornerShape(8.dp))
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text(
                    text = "${currentSound.title} ▾",
                    color = scheme.onSurface,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false }
            ) {
                KeyClickSound.entries.forEach { sound ->
                    DropdownMenuItem(
                        text = {
                            Column {
                                Text(
                                    text = sound.title,
                                    fontSize = 13.sp,
                                    fontWeight = if (sound == currentSound) FontWeight.Bold else FontWeight.Normal
                                )
                                Text(
                                    text = sound.description,
                                    fontSize = 10.sp,
                                    color = scheme.onSurfaceVariant
                                )
                            }
                        },
                        onClick = {
                            expanded = false
                            onSelect(sound)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun FontFamilyDropdownRow(
    currentFont: KeyboardFont,
    onSelect: (KeyboardFont) -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    var expanded by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(scheme.surfaceVariant)
            .border(1.dp, scheme.outline, RoundedCornerShape(10.dp))
            .clickable { expanded = true }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Key Font Style",
                color = scheme.onSurface,
                fontSize = 14.sp
            )
            Text(
                text = "8 typefaces including custom OTF fonts",
                color = scheme.onSurfaceVariant,
                fontSize = 11.sp
            )
        }

        Box {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(scheme.primary.copy(alpha = 0.14f))
                    .border(1.dp, scheme.primary.copy(alpha = 0.55f), RoundedCornerShape(8.dp))
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text(
                    text = "${currentFont.title} ▾",
                    color = scheme.onSurface,
                    fontSize = 12.sp,
                    fontFamily = resolveComposeFontFamily(currentFont),
                    fontWeight = FontWeight.SemiBold
                )
            }
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false }
            ) {
                KeyboardFont.entries.forEach { font ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = font.title,
                                fontFamily = resolveComposeFontFamily(font),
                                fontSize = 14.sp
                            )
                        },
                        onClick = {
                            expanded = false
                            onSelect(font)
                        }
                    )
                }
            }
        }
    }

}

@Composable
private fun FontSizeDropdownRow(
    currentSp: Int,
    onSelect: (Int) -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    var expanded by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(10.dp))
            .background(scheme.surfaceVariant)
            .border(1.dp, scheme.outline, RoundedCornerShape(10.dp))
            .clickable { expanded = true }
            .padding(horizontal = 12.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column {
            Text(
                text = "Key Font Size (Universal)",
                color = scheme.onSurface,
                fontSize = 14.sp
            )
            Text(
                text = "Applies to all keycap labels across the keyboard",
                color = scheme.onSurfaceVariant,
                fontSize = 11.sp
            )
        }

        Box {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .background(scheme.primary.copy(alpha = 0.14f))
                    .border(1.dp, scheme.primary.copy(alpha = 0.55f), RoundedCornerShape(8.dp))
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text(
                    text = "$currentSp sp ▾",
                    color = scheme.onSurface,
                    fontSize = 13.sp,
                    fontFamily = FontFamily.Monospace,
                    fontWeight = FontWeight.Bold
                )
            }
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false }
            ) {
                KeyboardSettings.FONT_SIZE_OPTIONS.forEach { size ->
                    DropdownMenuItem(
                        text = {
                            Text(
                                text = if (size == 14) "$size (Default)" else "$size",
                                fontFamily = FontFamily.Monospace,
                                fontSize = 13.sp
                            )
                        },
                        onClick = {
                            expanded = false
                            onSelect(size)
                        }
                    )
                }
            }
        }
    }

}

@Composable
private fun FKeyAssignmentRow(
    fNumber: Int,
    currentAction: FnKeyAction,
    onSelect: (FnKeyAction) -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    var expanded by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(8.dp))
            .background(scheme.surfaceVariant)
            .border(1.dp, scheme.outline, RoundedCornerShape(8.dp))
            .clickable { expanded = true }
            .padding(horizontal = 10.dp, vertical = 8.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Box(
                modifier = Modifier
                    .width(42.dp)
                    .clip(RoundedCornerShape(6.dp))
                    .background(scheme.primary.copy(alpha = 0.14f))
                    .border(1.dp, scheme.primary.copy(alpha = 0.45f), RoundedCornerShape(6.dp))
                    .padding(vertical = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "F$fNumber",
                    color = scheme.onSurface,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Bold,
                    fontFamily = FontFamily.Monospace
                )
            }
            Text(
                text = currentAction.title,
                color = if (currentAction == FnKeyAction.NONE) scheme.onSurfaceVariant else scheme.onSurface,
                fontSize = 13.sp
            )
        }

        Box {
            Text(
                text = "Change ▾",
                color = scheme.primary,
                fontSize = 11.sp,
                fontWeight = FontWeight.Medium
            )
            DropdownMenu(
                expanded = expanded,
                onDismissRequest = { expanded = false }
            ) {
                FnKeyAction.entries.forEach { action ->
                    DropdownMenuItem(
                        text = { Text(action.title, fontSize = 13.sp) },
                        onClick = {
                            expanded = false
                            onSelect(action)
                        }
                    )
                }
            }
        }
    }

}

@Composable
private fun SectionCard(
    title: String,
    content: @Composable () -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = scheme.surface),
        shape = RoundedCornerShape(14.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(14.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Text(
                text = title,
                fontSize = 15.sp,
                fontWeight = FontWeight.SemiBold,
                color = scheme.onSurface
            )
            content()
        }
    }
}

@Composable
private fun RgbSliderRow(
    label: String,
    value: Int,
    trackColor: Color,
    onChange: (Int) -> Unit
) {
    val scheme = MaterialTheme.colorScheme
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Text(
            text = label,
            color = trackColor,
            fontWeight = FontWeight.Bold,
            fontFamily = FontFamily.Monospace,
            modifier = Modifier.size(16.dp)
        )
        Slider(
            value = value.toFloat(),
            onValueChange = { onChange(it.roundToInt().coerceIn(0, 255)) },
            valueRange = 0f..255f,
            modifier = Modifier.weight(1f),
            colors = SliderDefaults.colors(thumbColor = trackColor, activeTrackColor = trackColor)
        )
        Text(
            text = value.toString().padStart(3, ' '),
            color = scheme.onSurfaceVariant,
            fontFamily = FontFamily.Monospace,
            fontSize = 12.sp
        )
    }
}

private fun formatMods(mods: com.laptopkeyboard.ime.model.ActiveModifiers): String {
    val active = buildList {
        if (mods.ctrl) add("Ctrl")
        if (mods.alt) add("Alt")
        if (mods.shift) add("Shift")
        if (mods.win) add("Win")
        if (mods.fn) add("Fn")
        if (mods.capsLock) add("Caps")
        if (mods.esc) add("Esc")
        if (mods.tab) add("Tab")
    }
    return if (active.isEmpty()) "none" else active.joinToString("+")
}
