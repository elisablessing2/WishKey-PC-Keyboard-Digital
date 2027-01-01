package com.laptopkeyboard.ime.ime

import android.content.Context
import android.content.Intent
import android.inputmethodservice.InputMethodService
import android.os.Build
import android.os.SystemClock
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.text.InputType
import android.view.KeyEvent
import android.view.View
import android.view.inputmethod.EditorInfo
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.core.view.ViewCompat
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.laptopkeyboard.ime.model.ActiveModifiers
import com.laptopkeyboard.ime.model.KeyCategory
import com.laptopkeyboard.ime.model.KeySpec
import com.laptopkeyboard.ime.model.KeyboardArrangement
import com.laptopkeyboard.ime.model.MobileKeyboardPage
import com.laptopkeyboard.ime.model.ModifierKey
import com.laptopkeyboard.ime.model.ModifierTapResult
import com.laptopkeyboard.ime.model.StickyModifierController
import com.laptopkeyboard.ime.model.StickyState
import com.laptopkeyboard.ime.model.XKeyActionResult
import com.laptopkeyboard.ime.model.XKeyCombinationController
import com.laptopkeyboard.ime.model.XKeyMode
import com.laptopkeyboard.ime.settings.SettingsRepository
import com.laptopkeyboard.ime.settings.ThemeColorUtils
import com.laptopkeyboard.ime.ui.LaptopKeyboardPanel
import com.laptopkeyboard.ime.ui.SettingsActivity

class LaptopKeyboardImeService : InputMethodService() {

    private lateinit var settingsRepository: SettingsRepository
    private val stickyController = StickyModifierController()
    private val xKeyController = XKeyCombinationController()
    private val keyDispatcher = KeyDispatcher()
    private lateinit var keySoundPlayer: KeySoundPlayer
    private val lifecycleOwner = ImeLifecycleOwner()

    private var modifierStates by mutableStateOf<Map<ModifierKey, StickyState>>(
        stickyController.snapshotStates()
    )
    private var xKeyMode by mutableStateOf(XKeyMode.IDLE)
    private var xKeyQueuedLabels by mutableStateOf<List<String>>(emptyList())
    private var symOverlayActive by mutableStateOf(false)
    private var mobilePage by mutableStateOf(MobileKeyboardPage.LETTERS)
    private var emojiPickerActive by mutableStateOf(false)
    private var strictNumericField by mutableStateOf(false)

    override fun onCreate() {
        super.onCreate()
        settingsRepository = SettingsRepository(this)
        keySoundPlayer = KeySoundPlayer(this)
        lifecycleOwner.performRestore()
        lifecycleOwner.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
    }

    override fun onCreateInputView(): View {
        lifecycleOwner.handleLifecycleEvent(Lifecycle.Event.ON_START)
        lifecycleOwner.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)

        window?.window?.decorView?.let { decor ->
            decor.setViewTreeLifecycleOwner(lifecycleOwner)
            decor.setViewTreeViewModelStoreOwner(lifecycleOwner)
            decor.setViewTreeSavedStateRegistryOwner(lifecycleOwner)
        }

        return ComposeView(this).apply {
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)
            setViewTreeLifecycleOwner(lifecycleOwner)
            setViewTreeViewModelStoreOwner(lifecycleOwner)
            setViewTreeSavedStateRegistryOwner(lifecycleOwner)
            setContent {
                val settings by settingsRepository.settings.collectAsState()
                val palette = remember(settings) { ThemeColorUtils.resolvePalette(settings) }
                SideEffect {
                    syncNavigationBarColor(palette.boardBackground)
                }
                val effectiveSticky = effectiveStickyMap(settings)
                stickyController.clearDisabledModifiers(effectiveSticky)
                val activeMobilePage = if (strictNumericField) MobileKeyboardPage.NUMBER_PAD else mobilePage
                LaptopKeyboardPanel(
                    settings = settings,
                    modifierStates = modifierStates,
                    xKeyMode = xKeyMode,
                    xKeyQueuedLabels = xKeyQueuedLabels,
                    symOverlayActive = symOverlayActive,
                    mobilePage = activeMobilePage,
                    emojiPickerActive = emojiPickerActive && !strictNumericField,
                    applySystemNavigationBarInset = true,
                    onKeyPress = ::handleKeyPress,
                    onKeyRepeat = ::handleKeyRepeat,
                    onKeyLongPress = ::handleKeyLongPress,
                    onEmojiSelected = { emoji ->
                        performHapticFeedback()
                        keySoundPlayer.playKeyClick(settings)
                        currentInputConnection?.commitText(emoji, 1)
                    },
                    onEmojiBackspace = {
                        performHapticFeedback()
                        val bkspKey = emojiBackspaceKeySpec()
                        keySoundPlayer.playKeyClick(settings, bkspKey)
                        dispatchEmojiBackspace(bkspKey)
                    },
                    onEmojiBackspaceRepeat = {
                        val bkspKey = emojiBackspaceKeySpec()
                        keySoundPlayer.playKeyClick(settings, bkspKey, isRepeat = true)
                        dispatchEmojiBackspace(bkspKey)
                    },
                    onCloseEmojiPicker = {
                        emojiPickerActive = false
                    },
                    onClearModifiers = {
                        stickyController.clearAll()
                        xKeyController.reset()
                        syncStates()
                    },
                    onOpenSettings = ::openSettingsPage,
                    onSwitchKeyboard = {
                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                            switchToNextInputMethod(false)
                        }
                    }
                )
            }
        }
    }

    override fun onEvaluateFullscreenMode(): Boolean = false

    override fun onWindowShown() {
        super.onWindowShown()
        val palette = ThemeColorUtils.resolvePalette(settingsRepository.settings.value)
        syncNavigationBarColor(palette.boardBackground)
    }

    override fun onStartInputView(info: EditorInfo?, restarting: Boolean) {
        super.onStartInputView(info, restarting)
        lifecycleOwner.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
        val palette = ThemeColorUtils.resolvePalette(settingsRepository.settings.value)
        syncNavigationBarColor(palette.boardBackground)
        val numericRequired = isStrictNumericInput(info)
        strictNumericField = numericRequired
        if (!restarting || numericRequired) {
            symOverlayActive = false
            emojiPickerActive = false
            mobilePage = if (numericRequired) MobileKeyboardPage.NUMBER_PAD else MobileKeyboardPage.LETTERS
        } else if (mobilePage == MobileKeyboardPage.NUMBER_PAD) {
            mobilePage = MobileKeyboardPage.LETTERS
        }
    }

    override fun onFinishInputView(finishingInput: Boolean) {
        super.onFinishInputView(finishingInput)
        stickyController.clearAll()
        xKeyController.reset()
        emojiPickerActive = false
        strictNumericField = false
        keyDispatcher.syncHardwareShiftHold(currentInputConnection, false)
        syncStates()
    }

    override fun onDestroy() {
        super.onDestroy()
        if (::keySoundPlayer.isInitialized) {
            keySoundPlayer.release()
        }
        lifecycleOwner.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        lifecycleOwner.viewModelStore.clear()
    }

    private fun effectiveStickyMap(settings: com.laptopkeyboard.ime.settings.KeyboardSettings): Map<ModifierKey, Boolean> {
        return settings.modifierStickyEnabled
    }

    private fun handleKeyPress(key: KeySpec) {
        val currentSettings = settingsRepository.settings.value
        performHapticFeedback()
        keySoundPlayer.playKeyClick(currentSettings, key)

        if (key.id == "emoji_toggle") {
            emojiPickerActive = !emojiPickerActive
            return
        }

        if (key.id == "mobile_sym_toggle") {
            emojiPickerActive = false
            mobilePage = if (mobilePage == MobileKeyboardPage.LETTERS) {
                MobileKeyboardPage.SYMBOLS_1
            } else {
                MobileKeyboardPage.LETTERS
            }
            return
        }

        if (key.id == "mobile_nav_symbols") {
            emojiPickerActive = false
            mobilePage = MobileKeyboardPage.SYMBOLS_1
            return
        }

        if (key.id == "mobile_sym_more") {
            emojiPickerActive = false
            mobilePage = if (mobilePage == MobileKeyboardPage.SYMBOLS_1) {
                MobileKeyboardPage.SYMBOLS_2
            } else {
                MobileKeyboardPage.SYMBOLS_1
            }
            return
        }

        if (key.id == "mobile_mod_toggle") {
            emojiPickerActive = false
            mobilePage = MobileKeyboardPage.MOD
            return
        }

        if (key.keyCode == KeyEvent.KEYCODE_SYM) {
            symOverlayActive = !symOverlayActive
            return
        }

        // Strict navigation-only keys never participate in X+key combinations or consume sticky modifiers.
        if (key.isNavigationKey) {
            return
        }

        if (key.category == KeyCategory.COMBO_TRIGGER) {
            val result = xKeyController.onXKeyTap()
            if (result is XKeyActionResult.DispatchCombination) {
                val baseMods = stickyController.consumeForKeyPress()
                keyDispatcher.dispatchKeyCombination(currentInputConnection, result.keys, baseMods)
            }
            syncStates()
            return
        }

        if (xKeyController.isActive) {
            val result = xKeyController.onKeyPressed(key)
            if (result is XKeyActionResult.DispatchCombination) {
                val baseMods = stickyController.consumeForKeyPress()
                keyDispatcher.dispatchKeyCombination(currentInputConnection, result.keys, baseMods)
            }
            syncStates()
            return
        }

        val modifier = key.modifierKey
        if (modifier != null) {
            val stickyEnabled = effectiveStickyMap(currentSettings)[modifier] == true
            val result = stickyController.onModifierTap(
                modifier = modifier,
                nowMs = SystemClock.uptimeMillis(),
                stickyEnabled = stickyEnabled,
                lockShiftOnDoubleTap = currentSettings.keyboardArrangement == KeyboardArrangement.MOBILE_QWERTY
            )
            syncStates()
            if (result is ModifierTapResult.StandardActivation) {
                keyDispatcher.dispatchStandardModifierActivation(
                    inputConnection = currentInputConnection,
                    modifier = result.modifier,
                    activeModifiers = result.activeModifiers
                )
                syncStates()
            }
            return
        }

        val activeModifiers = stickyController.consumeForKeyPress()
        syncStates()
        keyDispatcher.dispatchKey(
            inputConnection = currentInputConnection,
            key = key,
            modifiers = activeModifiers
        )
    }

    private fun handleKeyRepeat(key: KeySpec) {
        if (xKeyController.isActive) return
        keySoundPlayer.playKeyClick(settingsRepository.settings.value, key, isRepeat = true)
        keyDispatcher.dispatchKey(
            inputConnection = currentInputConnection,
            key = key,
            modifiers = stickyController.activeModifiers()
        )
    }

    private fun syncNavigationBarColor(boardColor: Color) {
        val argb = boardColor.toArgb()
        val isLightNav = ThemeColorUtils.relativeLuminance(boardColor) >= 0.36f
        window?.window?.let { win ->
            WindowCompat.setDecorFitsSystemWindows(win, false)
            @Suppress("DEPRECATION")
            win.navigationBarColor = argb
            win.decorView.setBackgroundColor(argb)
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                win.isNavigationBarContrastEnforced = false
            }
            WindowCompat.getInsetsController(win, win.decorView)
                .isAppearanceLightNavigationBars = isLightNav
            ViewCompat.requestApplyInsets(win.decorView)
        }
    }

    private fun isStrictNumericInput(info: EditorInfo?): Boolean {
        val inputType = info?.inputType ?: return false
        val typeClass = inputType and InputType.TYPE_MASK_CLASS
        return typeClass == InputType.TYPE_CLASS_NUMBER ||
            typeClass == InputType.TYPE_CLASS_PHONE ||
            typeClass == InputType.TYPE_CLASS_DATETIME
    }

    private fun emojiBackspaceKeySpec() = KeySpec(
        id = "backspace",
        primaryLabel = "⌫",
        keyCode = KeyEvent.KEYCODE_DEL,
        category = KeyCategory.ACTION
    )

    private fun dispatchEmojiBackspace(key: KeySpec = emojiBackspaceKeySpec()) {
        keyDispatcher.dispatchKey(
            inputConnection = currentInputConnection,
            key = key,
            modifiers = ActiveModifiers()
        )
    }

    private fun handleKeyLongPress(key: KeySpec) {
        val currentSettings = settingsRepository.settings.value
        if (key.category == KeyCategory.COMBO_TRIGGER) {
            performHapticFeedback()
            keySoundPlayer.playKeyClick(currentSettings, key)
            val result = xKeyController.onXKeyLongPress()
            if (result is XKeyActionResult.DispatchCombination) {
                val baseMods = stickyController.consumeForKeyPress()
                keyDispatcher.dispatchKeyCombination(currentInputConnection, result.keys, baseMods)
            }
            syncStates()
            return
        }

        if (key.isNavigationKey) {
            return
        }

        val lpChar = key.longPressChar
        if (lpChar != null) {
            performHapticFeedback()
            keySoundPlayer.playKeyClick(currentSettings, key)
            stickyController.consumeForKeyPress()
            syncStates()
            currentInputConnection?.commitText(lpChar, 1)
            return
        }

        val modifier = key.modifierKey ?: return
        val stickyEnabled = effectiveStickyMap(currentSettings)[modifier] == true
        if (!stickyEnabled) return
        performHapticFeedback()
        keySoundPlayer.playKeyClick(currentSettings, key)
        stickyController.onModifierLongPress(modifier, stickyEnabled = true)
        syncStates()
    }

    private fun syncStates() {
        val currentSettings = settingsRepository.settings.value
        val shiftLockedPc = currentSettings.keyboardArrangement == KeyboardArrangement.PC_QWERTY &&
            stickyController.stateOf(ModifierKey.SHIFT) == StickyState.LOCKED
        keyDispatcher.syncHardwareShiftHold(currentInputConnection, shiftLockedPc)
        modifierStates = stickyController.snapshotStates()
        xKeyMode = xKeyController.mode
        xKeyQueuedLabels = xKeyController.queuedKeys.map { it.primaryLabel }
    }

    private fun openSettingsPage() {
        val intent = Intent(this, SettingsActivity::class.java).apply {
            addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        }
        startActivity(intent)
    }

    private fun performHapticFeedback() {
        val settings = settingsRepository.settings.value
        if (!settings.vibrationEnabled) return

        val duration = settings.vibrationDurationMs.toLong()
        val vibrator = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val manager = getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            manager?.defaultVibrator
        } else {
            @Suppress("DEPRECATION")
            getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
        }

        vibrator?.vibrate(
            VibrationEffect.createOneShot(duration, VibrationEffect.DEFAULT_AMPLITUDE)
        )
    }

    private class ImeLifecycleOwner :
        LifecycleOwner,
        ViewModelStoreOwner,
        SavedStateRegistryOwner {

        private val lifecycleRegistry = LifecycleRegistry(this)
        private val store = ViewModelStore()
        private val savedStateController = SavedStateRegistryController.create(this)

        override val lifecycle: Lifecycle
            get() = lifecycleRegistry

        override val viewModelStore: ViewModelStore
            get() = store

        override val savedStateRegistry: SavedStateRegistry
            get() = savedStateController.savedStateRegistry

        fun performRestore() {
            savedStateController.performRestore(null)
        }

        fun handleLifecycleEvent(event: Lifecycle.Event) {
            lifecycleRegistry.handleLifecycleEvent(event)
        }
    }
}
