package com.laptopkeyboard.ime.model

import java.util.EnumMap

sealed interface ModifierTapResult {
    data class Armed(val modifier: ModifierKey) : ModifierTapResult
    data class StandardActivation(
        val modifier: ModifierKey,
        val activeModifiers: ActiveModifiers
    ) : ModifierTapResult

    data class Disarmed(val modifier: ModifierKey) : ModifierTapResult
    data class Locked(val modifier: ModifierKey) : ModifierTapResult
    data class Unlocked(val modifier: ModifierKey) : ModifierTapResult
}

/**
 * Sticky modifier and system-key state machine:
 * - Tap once: highlights and holds the key in STICKY_ARMED for the next key press.
 * - Double-tap (within [doubleTapWindowMs]): performs standard key activation and clears sticky hold
 *   (or toggles persistent lock for Caps Lock / Fn).
 * - Second slow tap (after [doubleTapWindowMs]): cancels the sticky hold back to IDLE.
 * - Long press: locks/unlocks the modifier continuously until tapped again.
 */
class StickyModifierController(
    private val doubleTapWindowMs: Long = 350L
) {
    private val states = EnumMap<ModifierKey, StickyState>(ModifierKey::class.java).apply {
        ModifierKey.entries.forEach { put(it, StickyState.IDLE) }
    }
    private val lastTapTimes = EnumMap<ModifierKey, Long>(ModifierKey::class.java)

    fun stateOf(modifier: ModifierKey): StickyState = states[modifier] ?: StickyState.IDLE

    fun snapshotStates(): Map<ModifierKey, StickyState> = EnumMap(states)

    fun activeModifiers(): ActiveModifiers = ActiveModifiers(
        ctrl = isActive(ModifierKey.CTRL),
        alt = isActive(ModifierKey.ALT),
        shift = isActive(ModifierKey.SHIFT),
        win = isActive(ModifierKey.WIN),
        fn = isActive(ModifierKey.FN),
        capsLock = isActive(ModifierKey.CAPS_LOCK),
        esc = isActive(ModifierKey.ESC),
        tab = isActive(ModifierKey.TAB)
    )

    fun onModifierTap(
        modifier: ModifierKey,
        nowMs: Long,
        stickyEnabled: Boolean = false,
        lockShiftOnDoubleTap: Boolean = false
    ): ModifierTapResult {
        if (!stickyEnabled) {
            if (modifier == ModifierKey.CAPS_LOCK) {
                val nextState = if (stateOf(ModifierKey.CAPS_LOCK) == StickyState.LOCKED) {
                    StickyState.IDLE
                } else {
                    StickyState.LOCKED
                }
                states[ModifierKey.CAPS_LOCK] = nextState
                lastTapTimes.remove(ModifierKey.CAPS_LOCK)
                val activeSnapshot = consumeArmedExcept(ModifierKey.CAPS_LOCK)
                return ModifierTapResult.StandardActivation(ModifierKey.CAPS_LOCK, activeSnapshot)
            }
            states[modifier] = StickyState.IDLE
            lastTapTimes.remove(modifier)
            val activeSnapshot = consumeArmedExcept(modifier)
            return ModifierTapResult.StandardActivation(modifier, activeSnapshot)
        }

        val current = stateOf(modifier)
        val previousTap = lastTapTimes[modifier] ?: Long.MIN_VALUE
        lastTapTimes[modifier] = nowMs

        return when (current) {
            StickyState.IDLE -> {
                states[modifier] = StickyState.STICKY_ARMED
                ModifierTapResult.Armed(modifier)
            }

            StickyState.STICKY_ARMED -> {
                if (nowMs - previousTap <= doubleTapWindowMs) {
                    if (modifier == ModifierKey.SHIFT && lockShiftOnDoubleTap) {
                        states[ModifierKey.SHIFT] = StickyState.LOCKED
                        ModifierTapResult.Locked(ModifierKey.SHIFT)
                    } else {
                        if (modifier == ModifierKey.CAPS_LOCK || modifier == ModifierKey.FN) {
                            states[modifier] = StickyState.LOCKED
                        } else {
                            states[modifier] = StickyState.IDLE
                        }
                        val activeSnapshot = consumeArmedExcept(modifier)
                        ModifierTapResult.StandardActivation(modifier, activeSnapshot)
                    }
                } else {
                    states[modifier] = StickyState.IDLE
                    ModifierTapResult.Disarmed(modifier)
                }
            }

            StickyState.LOCKED -> {
                states[modifier] = StickyState.IDLE
                ModifierTapResult.Unlocked(modifier)
            }
        }
    }

    fun onModifierLongPress(
        modifier: ModifierKey,
        stickyEnabled: Boolean = false
    ): ModifierTapResult {
        if (!stickyEnabled) {
            if (modifier == ModifierKey.CAPS_LOCK) {
                return onModifierTap(modifier, nowMs = 0L, stickyEnabled = false)
            }
            states[modifier] = StickyState.IDLE
            return ModifierTapResult.StandardActivation(modifier, consumeArmedExcept(modifier))
        }
        val current = stateOf(modifier)
        return if (current == StickyState.LOCKED) {
            states[modifier] = StickyState.IDLE
            ModifierTapResult.Unlocked(modifier)
        } else {
            states[modifier] = StickyState.LOCKED
            ModifierTapResult.Locked(modifier)
        }
    }

    fun clearDisabledModifiers(enabledMap: Map<ModifierKey, Boolean>) {
        ModifierKey.entries.forEach { key ->
            if (enabledMap[key] != true) {
                if (key == ModifierKey.CAPS_LOCK) {
                    if (states[key] == StickyState.STICKY_ARMED) {
                        states[key] = StickyState.IDLE
                    }
                } else if (states[key] != StickyState.IDLE) {
                    states[key] = StickyState.IDLE
                }
            }
        }
    }

    /**
     * Captures all active modifiers for an outgoing non-modifier key press and clears
     * single-tap STICKY_ARMED modifiers back to IDLE while keeping LOCKED keys active.
     */
    fun consumeForKeyPress(): ActiveModifiers {
        val snapshot = activeModifiers()
        ModifierKey.entries.forEach { key ->
            if (states[key] == StickyState.STICKY_ARMED) {
                states[key] = StickyState.IDLE
            }
        }
        return snapshot
    }

    fun clearAll() {
        ModifierKey.entries.forEach { states[it] = StickyState.IDLE }
        lastTapTimes.clear()
    }

    private fun consumeArmedExcept(executedModifier: ModifierKey): ActiveModifiers {
        val snapshot = activeModifiers()
        ModifierKey.entries.forEach { key ->
            if (key != executedModifier && states[key] == StickyState.STICKY_ARMED) {
                states[key] = StickyState.IDLE
            }
        }
        return snapshot
    }

    private fun isActive(modifier: ModifierKey): Boolean {
        val state = stateOf(modifier)
        return state == StickyState.STICKY_ARMED || state == StickyState.LOCKED
    }
}
