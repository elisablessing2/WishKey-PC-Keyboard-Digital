package com.laptopkeyboard.ime.model

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class StickyModifierControllerTest {

    @Test
    fun defaultStickyDisabledPerformsImmediateStandardActivation() {
        val controller = StickyModifierController(doubleTapWindowMs = 350L)

        val result = controller.onModifierTap(ModifierKey.CTRL, nowMs = 1000L, stickyEnabled = false)
        assertTrue(result is ModifierTapResult.StandardActivation)
        assertEquals(StickyState.IDLE, controller.stateOf(ModifierKey.CTRL))
    }

    @Test
    fun singleTapArmsModifierWhenStickyEnabledAndReleasesAfterNextKey() {
        val controller = StickyModifierController(doubleTapWindowMs = 350L)

        val tapResult = controller.onModifierTap(ModifierKey.CTRL, nowMs = 1000L, stickyEnabled = true)
        assertTrue(tapResult is ModifierTapResult.Armed)
        assertEquals(StickyState.STICKY_ARMED, controller.stateOf(ModifierKey.CTRL))

        val consumed = controller.consumeForKeyPress()
        assertTrue(consumed.ctrl)
        assertFalse(consumed.alt)
        assertEquals(StickyState.IDLE, controller.stateOf(ModifierKey.CTRL))
    }

    @Test
    fun doubleTapWithinWindowPerformsStandardActivationWhenStickyEnabled() {
        val controller = StickyModifierController(doubleTapWindowMs = 350L)

        controller.onModifierTap(ModifierKey.ESC, nowMs = 1000L, stickyEnabled = true)
        val second = controller.onModifierTap(ModifierKey.ESC, nowMs = 1200L, stickyEnabled = true)

        assertTrue(second is ModifierTapResult.StandardActivation)
        assertEquals(ModifierKey.ESC, (second as ModifierTapResult.StandardActivation).modifier)
        assertEquals(StickyState.IDLE, controller.stateOf(ModifierKey.ESC))
    }

    @Test
    fun slowSecondTapDisarmsStickyHold() {
        val controller = StickyModifierController(doubleTapWindowMs = 350L)

        controller.onModifierTap(ModifierKey.ALT, nowMs = 1000L, stickyEnabled = true)
        val second = controller.onModifierTap(ModifierKey.ALT, nowMs = 1800L, stickyEnabled = true)

        assertTrue(second is ModifierTapResult.Disarmed)
        assertEquals(StickyState.IDLE, controller.stateOf(ModifierKey.ALT))
    }

    @Test
    fun multipleStickyModifiersCombineAndReleaseTogether() {
        val controller = StickyModifierController()

        controller.onModifierTap(ModifierKey.CTRL, nowMs = 100L, stickyEnabled = true)
        controller.onModifierTap(ModifierKey.SHIFT, nowMs = 200L, stickyEnabled = true)
        controller.onModifierTap(ModifierKey.ALT, nowMs = 300L, stickyEnabled = true)

        val snapshot = controller.consumeForKeyPress()
        assertTrue(snapshot.ctrl)
        assertTrue(snapshot.shift)
        assertTrue(snapshot.alt)

        assertEquals(StickyState.IDLE, controller.stateOf(ModifierKey.CTRL))
        assertEquals(StickyState.IDLE, controller.stateOf(ModifierKey.SHIFT))
        assertEquals(StickyState.IDLE, controller.stateOf(ModifierKey.ALT))
    }

    @Test
    fun longPressLocksAndStaysActiveAcrossMultipleKeysWhenStickyEnabled() {
        val controller = StickyModifierController()

        val lockResult = controller.onModifierLongPress(ModifierKey.WIN, stickyEnabled = true)
        assertTrue(lockResult is ModifierTapResult.Locked)
        assertEquals(StickyState.LOCKED, controller.stateOf(ModifierKey.WIN))

        val first = controller.consumeForKeyPress()
        val second = controller.consumeForKeyPress()
        assertTrue(first.win)
        assertTrue(second.win)
        assertEquals(StickyState.LOCKED, controller.stateOf(ModifierKey.WIN))

        val unlockResult = controller.onModifierTap(ModifierKey.WIN, nowMs = 500L, stickyEnabled = true)
        assertTrue(unlockResult is ModifierTapResult.Unlocked)
        assertEquals(StickyState.IDLE, controller.stateOf(ModifierKey.WIN))
    }

    @Test
    fun doubleTapCapsLockTogglesPersistentLockWhenStickyEnabled() {
        val controller = StickyModifierController(doubleTapWindowMs = 350L)

        controller.onModifierTap(ModifierKey.CAPS_LOCK, nowMs = 1000L, stickyEnabled = true)
        val second = controller.onModifierTap(ModifierKey.CAPS_LOCK, nowMs = 1200L, stickyEnabled = true)
        assertTrue(second is ModifierTapResult.StandardActivation)
        assertEquals(StickyState.LOCKED, controller.stateOf(ModifierKey.CAPS_LOCK))

        val unlock = controller.onModifierTap(ModifierKey.CAPS_LOCK, nowMs = 2000L, stickyEnabled = true)
        assertTrue(unlock is ModifierTapResult.Unlocked)
        assertEquals(StickyState.IDLE, controller.stateOf(ModifierKey.CAPS_LOCK))
    }

    @Test
    fun capsLockSingleClickTogglesLockAndUnlockWhenStickyIsOff() {
        val controller = StickyModifierController()
        val disabledSticky = ModifierKey.entries.associateWith { false }

        // First click locks Caps ON
        val lockTap = controller.onModifierTap(ModifierKey.CAPS_LOCK, nowMs = 100L, stickyEnabled = false)
        assertTrue(lockTap is ModifierTapResult.StandardActivation)
        assertEquals(StickyState.LOCKED, controller.stateOf(ModifierKey.CAPS_LOCK))

        // clearDisabledModifiers preserves non-sticky Caps Lock state, and key presses keep Caps locked
        controller.clearDisabledModifiers(disabledSticky)
        assertTrue(controller.consumeForKeyPress().capsLock)
        assertTrue(controller.consumeForKeyPress().capsLock)
        assertEquals(StickyState.LOCKED, controller.stateOf(ModifierKey.CAPS_LOCK))

        // Second click unlocks Caps OFF
        val unlockTap = controller.onModifierTap(ModifierKey.CAPS_LOCK, nowMs = 2000L, stickyEnabled = false)
        assertTrue(unlockTap is ModifierTapResult.StandardActivation)
        assertEquals(StickyState.IDLE, controller.stateOf(ModifierKey.CAPS_LOCK))
        assertFalse(controller.consumeForKeyPress().capsLock)
    }

    @Test
    fun mobileDoubleClickShiftLocksAndStaysActiveUntilNextTap() {
        val controller = StickyModifierController(doubleTapWindowMs = 350L)

        // 1st click -> Sticky Armed (one-shot)
        val first = controller.onModifierTap(
            modifier = ModifierKey.SHIFT,
            nowMs = 1000L,
            stickyEnabled = true,
            lockShiftOnDoubleTap = true
        )
        assertTrue(first is ModifierTapResult.Armed)
        assertEquals(StickyState.STICKY_ARMED, controller.stateOf(ModifierKey.SHIFT))

        // Quick 2nd click -> Shift Locked
        val second = controller.onModifierTap(
            modifier = ModifierKey.SHIFT,
            nowMs = 1200L,
            stickyEnabled = true,
            lockShiftOnDoubleTap = true
        )
        assertTrue(second is ModifierTapResult.Locked)
        assertEquals(StickyState.LOCKED, controller.stateOf(ModifierKey.SHIFT))

        // Remains locked across multiple character presses
        assertTrue(controller.consumeForKeyPress().shift)
        assertTrue(controller.consumeForKeyPress().shift)
        assertEquals(StickyState.LOCKED, controller.stateOf(ModifierKey.SHIFT))

        // Next tap unlocks back to IDLE
        val unlock = controller.onModifierTap(
            modifier = ModifierKey.SHIFT,
            nowMs = 2000L,
            stickyEnabled = true,
            lockShiftOnDoubleTap = true
        )
        assertTrue(unlock is ModifierTapResult.Unlocked)
        assertEquals(StickyState.IDLE, controller.stateOf(ModifierKey.SHIFT))
    }
}
