package com.laptopkeyboard.ime.ime

import android.os.SystemClock
import android.view.KeyEvent
import android.view.inputmethod.InputConnection
import com.laptopkeyboard.ime.model.ActiveModifiers
import com.laptopkeyboard.ime.model.KeyCategory
import com.laptopkeyboard.ime.model.KeySpec
import com.laptopkeyboard.ime.model.ModifierKey

class KeyDispatcher {

    private var hardwareShiftDownTimeMs: Long? = null

    /**
     * Holds or releases physical KEYCODE_SHIFT_LEFT for PC QWERTY Shift Lock,
     * allowing Windows-style range/object selection (Shift+Click, Shift+Arrow, etc.)
     * continuously until Shift Lock opens.
     */
    fun syncHardwareShiftHold(
        inputConnection: InputConnection?,
        shouldHold: Boolean
    ) {
        if (inputConnection == null) {
            if (!shouldHold) {
                hardwareShiftDownTimeMs = null
            }
            return
        }
        val currentDownTime = hardwareShiftDownTimeMs
        if (shouldHold && currentDownTime == null) {
            val now = SystemClock.uptimeMillis()
            hardwareShiftDownTimeMs = now
            inputConnection.sendKeyEvent(
                KeyEvent(
                    now,
                    now,
                    KeyEvent.ACTION_DOWN,
                    KeyEvent.KEYCODE_SHIFT_LEFT,
                    0,
                    KeyEvent.META_SHIFT_ON or KeyEvent.META_SHIFT_LEFT_ON
                )
            )
        } else if (!shouldHold && currentDownTime != null) {
            val now = SystemClock.uptimeMillis()
            hardwareShiftDownTimeMs = null
            inputConnection.sendKeyEvent(
                KeyEvent(
                    currentDownTime,
                    now,
                    KeyEvent.ACTION_UP,
                    KeyEvent.KEYCODE_SHIFT_LEFT,
                    0,
                    0
                )
            )
        }
    }

    fun dispatchKey(
        inputConnection: InputConnection?,
        key: KeySpec,
        modifiers: ActiveModifiers
    ) {
        if (inputConnection == null) return

        // If Esc or Tab was single-tap armed before this key, send it first.
        if (modifiers.esc) {
            sendKeyCode(inputConnection, KeyEvent.KEYCODE_ESCAPE, metaState = 0)
        }
        if (modifiers.tab) {
            val tabMeta = buildMetaState(modifiers.copy(tab = false, esc = false))
            sendKeyCode(inputConnection, KeyEvent.KEYCODE_TAB, metaState = tabMeta)
        }

        val effectiveKeyCode = if (modifiers.fn && key.fnKeyCode != null) {
            key.fnKeyCode
        } else {
            key.keyCode
        }

        val shouldUppercaseAlpha = modifiers.shift xor modifiers.capsLock

        // Hardware/shortcut combinations (Ctrl, Alt, Win) or non-text keys use KeyEvent
        if (modifiers.hasHardwareModifiers ||
            key.category == KeyCategory.FUNCTION ||
            key.category == KeyCategory.ARROW ||
            key.category == KeyCategory.ACTION ||
            (modifiers.fn && key.fnKeyCode != null)
        ) {
            val meta = buildMetaState(modifiers)
            sendKeyCode(inputConnection, effectiveKeyCode, meta)
            return
        }

        // Fn-mapped character (e.g., compact mode Q..P -> 1..0)
        if (modifiers.fn && key.fnChar != null) {
            inputConnection.commitText(key.fnChar, 1)
            return
        }

        // Printable character with Shift / CapsLock handling
        val textToCommit = when (key.category) {
            KeyCategory.ALPHA -> if (shouldUppercaseAlpha) key.shiftChar else key.normalChar
            KeyCategory.NUMBER,
            KeyCategory.SYMBOL,
            KeyCategory.SPACE -> if (modifiers.shift) key.shiftChar else key.normalChar
            else -> null
        }

        if (textToCommit != null) {
            inputConnection.commitText(textToCommit, 1)
        } else {
            sendKeyCode(inputConnection, effectiveKeyCode, buildMetaState(modifiers))
        }
    }

    fun dispatchStandardModifierActivation(
        inputConnection: InputConnection?,
        modifier: ModifierKey,
        activeModifiers: ActiveModifiers
    ) {
        if (inputConnection == null) return
        val keyCode = when (modifier) {
            ModifierKey.CTRL -> KeyEvent.KEYCODE_CTRL_LEFT
            ModifierKey.ALT -> KeyEvent.KEYCODE_ALT_LEFT
            ModifierKey.ESC -> KeyEvent.KEYCODE_ESCAPE
            ModifierKey.SHIFT -> KeyEvent.KEYCODE_SHIFT_LEFT
            ModifierKey.FN -> KeyEvent.KEYCODE_FUNCTION
            ModifierKey.WIN -> KeyEvent.KEYCODE_META_LEFT
            ModifierKey.TAB -> KeyEvent.KEYCODE_TAB
            ModifierKey.CAPS_LOCK -> KeyEvent.KEYCODE_CAPS_LOCK
        }

        val otherMeta = buildMetaState(
            when (modifier) {
                ModifierKey.CTRL -> activeModifiers.copy(ctrl = false)
                ModifierKey.ALT -> activeModifiers.copy(alt = false)
                ModifierKey.ESC -> activeModifiers.copy(esc = false)
                ModifierKey.SHIFT -> activeModifiers.copy(shift = false)
                ModifierKey.FN -> activeModifiers.copy(fn = false)
                ModifierKey.WIN -> activeModifiers.copy(win = false)
                ModifierKey.TAB -> activeModifiers.copy(tab = false)
                ModifierKey.CAPS_LOCK -> activeModifiers.copy(capsLock = false)
            }
        )
        sendKeyCode(inputConnection, keyCode, otherMeta)
    }

    /**
     * Dispatches an arbitrary X+key combination (up to 5 keys).
     * Modifier keys in [keys] are held down via KeyEvent + metaState around all non-modifier keys;
     * multiple non-modifier keys are dispatched together in sequence/chording.
     */
    fun dispatchKeyCombination(
        inputConnection: InputConnection?,
        keys: List<KeySpec>,
        baseModifiers: ActiveModifiers = ActiveModifiers()
    ) {
        if (inputConnection == null || keys.isEmpty()) return

        var comboModifiers = baseModifiers
        val heldModifierKeys = mutableListOf<KeySpec>()
        val targetKeys = mutableListOf<KeySpec>()

        keys.forEach { key ->
            when (key.modifierKey) {
                ModifierKey.CTRL -> {
                    comboModifiers = comboModifiers.copy(ctrl = true)
                    heldModifierKeys += key
                }
                ModifierKey.ALT -> {
                    comboModifiers = comboModifiers.copy(alt = true)
                    heldModifierKeys += key
                }
                ModifierKey.SHIFT -> {
                    comboModifiers = comboModifiers.copy(shift = true)
                    heldModifierKeys += key
                }
                ModifierKey.WIN -> {
                    comboModifiers = comboModifiers.copy(win = true)
                    heldModifierKeys += key
                }
                ModifierKey.FN -> {
                    comboModifiers = comboModifiers.copy(fn = true)
                }
                ModifierKey.CAPS_LOCK -> {
                    comboModifiers = comboModifiers.copy(capsLock = true)
                }
                ModifierKey.ESC, ModifierKey.TAB, null -> {
                    targetKeys += key
                }
            }
        }

        val now = SystemClock.uptimeMillis()
        val metaState = buildMetaState(comboModifiers)

        if (targetKeys.isEmpty()) {
            // Modifier-only combination
            heldModifierKeys.forEach { mod ->
                inputConnection.sendKeyEvent(
                    KeyEvent(now, now, KeyEvent.ACTION_DOWN, mod.keyCode, 0, metaState)
                )
            }
            heldModifierKeys.asReversed().forEach { mod ->
                inputConnection.sendKeyEvent(
                    KeyEvent(now, now, KeyEvent.ACTION_UP, mod.keyCode, 0, metaState)
                )
            }
            return
        }

        heldModifierKeys.forEach { mod ->
            inputConnection.sendKeyEvent(
                KeyEvent(now, now, KeyEvent.ACTION_DOWN, mod.keyCode, 0, metaState)
            )
        }

        targetKeys.forEach { target ->
            val effectiveCode = if (comboModifiers.fn && target.fnKeyCode != null) {
                target.fnKeyCode
            } else {
                target.keyCode
            }

            if (!comboModifiers.hasHardwareModifiers &&
                (target.category == KeyCategory.ALPHA ||
                    target.category == KeyCategory.NUMBER ||
                    target.category == KeyCategory.SYMBOL ||
                    target.category == KeyCategory.SPACE)
            ) {
                val text = when {
                    comboModifiers.fn && target.fnChar != null -> target.fnChar
                    target.category == KeyCategory.ALPHA && (comboModifiers.shift xor comboModifiers.capsLock) -> target.shiftChar
                    comboModifiers.shift && target.shiftChar != null -> target.shiftChar
                    else -> target.normalChar
                }
                if (text != null) {
                    inputConnection.commitText(text, 1)
                } else {
                    sendKeyCode(inputConnection, effectiveCode, metaState)
                }
            } else {
                sendKeyCode(inputConnection, effectiveCode, metaState)
            }
        }

        heldModifierKeys.asReversed().forEach { mod ->
            inputConnection.sendKeyEvent(
                KeyEvent(now, now, KeyEvent.ACTION_UP, mod.keyCode, 0, metaState)
            )
        }
    }

    private fun buildMetaState(modifiers: ActiveModifiers): Int {
        var meta = 0
        if (modifiers.ctrl) meta = meta or KeyEvent.META_CTRL_ON or KeyEvent.META_CTRL_LEFT_ON
        if (modifiers.alt) meta = meta or KeyEvent.META_ALT_ON or KeyEvent.META_ALT_LEFT_ON
        if (modifiers.shift) meta = meta or KeyEvent.META_SHIFT_ON or KeyEvent.META_SHIFT_LEFT_ON
        if (modifiers.win) meta = meta or KeyEvent.META_META_ON or KeyEvent.META_META_LEFT_ON
        if (modifiers.capsLock) meta = meta or KeyEvent.META_CAPS_LOCK_ON
        if (modifiers.fn) meta = meta or KeyEvent.META_FUNCTION_ON
        return meta
    }

    private fun sendKeyCode(
        inputConnection: InputConnection,
        keyCode: Int,
        metaState: Int
    ) {
        val now = SystemClock.uptimeMillis()
        inputConnection.sendKeyEvent(
            KeyEvent(now, now, KeyEvent.ACTION_DOWN, keyCode, 0, metaState)
        )
        inputConnection.sendKeyEvent(
            KeyEvent(now, now, KeyEvent.ACTION_UP, keyCode, 0, metaState)
        )
    }
}
