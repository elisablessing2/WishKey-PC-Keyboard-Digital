package com.laptopkeyboard.ime.model

import android.view.KeyEvent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class XKeyCombinationControllerTest {

    private fun dummyKey(id: String, mod: ModifierKey? = null) = KeySpec(
        id = id,
        primaryLabel = id,
        keyCode = KeyEvent.KEYCODE_A,
        category = if (mod != null) KeyCategory.MODIFIER else KeyCategory.ALPHA,
        modifierKey = mod
    )

    @Test
    fun twoKeyPairFlowDispatchesFirstAndSecondKey() {
        val controller = XKeyCombinationController()
        val ctrl = dummyKey("Ctrl", ModifierKey.CTRL)
        val c = dummyKey("c")

        assertTrue(controller.onXKeyTap() is XKeyActionResult.StateChanged)
        assertEquals(XKeyMode.WAIT_NEXT_KEY, controller.mode)

        assertTrue(controller.onKeyPressed(ctrl) is XKeyActionResult.StateChanged)
        assertEquals(XKeyMode.PAIR_ARMED, controller.mode)

        val result = controller.onKeyPressed(c)
        assertTrue(result is XKeyActionResult.DispatchCombination)
        assertEquals(listOf("Ctrl", "c"), (result as XKeyActionResult.DispatchCombination).keys.map { it.id })
        assertEquals(XKeyMode.IDLE, controller.mode)
        assertFalse(controller.isActive)
    }

    @Test
    fun threeAndFiveKeyChainedCombinationsWorkUpToMaxFive() {
        val controller = XKeyCombinationController()
        val keys = listOf(
            dummyKey("Ctrl", ModifierKey.CTRL),
            dummyKey("Shift", ModifierKey.SHIFT),
            dummyKey("Alt", ModifierKey.ALT),
            dummyKey("Win", ModifierKey.WIN),
            dummyKey("r")
        )

        controller.onXKeyTap()
        controller.onKeyPressed(keys[0])
        controller.onXKeyTap()
        controller.onKeyPressed(keys[1])
        controller.onXKeyTap()
        controller.onKeyPressed(keys[2])
        controller.onXKeyTap()
        controller.onKeyPressed(keys[3])

        assertEquals(XKeyMode.PAIR_ARMED, controller.mode)
        assertEquals(4, controller.queuedKeys.size)

        val result = controller.onKeyPressed(keys[4])
        assertTrue(result is XKeyActionResult.DispatchCombination)
        assertEquals(
            listOf("Ctrl", "Shift", "Alt", "Win", "r"),
            (result as XKeyActionResult.DispatchCombination).keys.map { it.id }
        )
        assertEquals(XKeyMode.IDLE, controller.mode)
    }

    @Test
    fun singleClickTurnsXKeyOffAfterTurningItOn() {
        val controller = XKeyCombinationController()

        // Turn ON, then one click turns OFF
        controller.onXKeyTap()
        assertEquals(XKeyMode.WAIT_NEXT_KEY, controller.mode)
        val cancelImmediate = controller.onXKeyTap()
        assertTrue(cancelImmediate is XKeyActionResult.Canceled)
        assertEquals(XKeyMode.IDLE, controller.mode)

        // Mid-chain: X+key -> Ctrl -> X+key (chain mode) -> X+key again cancels
        controller.onXKeyTap()
        controller.onKeyPressed(dummyKey("Ctrl", ModifierKey.CTRL))
        controller.onXKeyTap()
        assertEquals(XKeyMode.WAIT_NEXT_KEY, controller.mode)
        val cancelMid = controller.onXKeyTap()
        assertTrue(cancelMid is XKeyActionResult.Canceled)
        assertEquals(XKeyMode.IDLE, controller.mode)
        assertTrue(controller.queuedKeys.isEmpty())
    }

    @Test
    fun longPressLockCollectsUpToFiveKeysAndSendsOnNextTap() {
        val controller = XKeyCombinationController()

        assertTrue(controller.onXKeyLongPress() is XKeyActionResult.StateChanged)
        assertEquals(XKeyMode.LOCKED_COLLECTING, controller.mode)

        controller.onKeyPressed(dummyKey("Ctrl", ModifierKey.CTRL))
        controller.onKeyPressed(dummyKey("Alt", ModifierKey.ALT))
        controller.onKeyPressed(dummyKey("Shift", ModifierKey.SHIFT))
        controller.onKeyPressed(dummyKey("a"))
        controller.onKeyPressed(dummyKey("b"))
        controller.onKeyPressed(dummyKey("c"))

        assertEquals(5, controller.queuedKeys.size)
        assertEquals(XKeyMode.LOCKED_COLLECTING, controller.mode)

        val sent = controller.onXKeyTap()
        assertTrue(sent is XKeyActionResult.DispatchCombination)
        assertEquals(
            listOf("Ctrl", "Alt", "Shift", "a", "b"),
            (sent as XKeyActionResult.DispatchCombination).keys.map { it.id }
        )
        assertEquals(XKeyMode.IDLE, controller.mode)
    }
}
