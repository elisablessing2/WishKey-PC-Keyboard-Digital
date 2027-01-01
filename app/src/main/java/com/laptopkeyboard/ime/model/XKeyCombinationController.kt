package com.laptopkeyboard.ime.model

enum class XKeyMode {
    IDLE,
    WAIT_NEXT_KEY,
    PAIR_ARMED,
    LOCKED_COLLECTING
}

sealed interface XKeyActionResult {
    data object StateChanged : XKeyActionResult
    data object Canceled : XKeyActionResult
    data class DispatchCombination(val keys: List<KeySpec>) : XKeyActionResult
}

/**
 * State machine for the "X+key" combination key (up to [maxKeys] = 5 keys):
 * - Tap X+key once (from IDLE): turns ON (WAIT_NEXT_KEY).
 * - Tap X+key again while WAIT_NEXT_KEY: turns OFF / cancels back to IDLE.
 * - 2-key pair: X+key -> first key -> second key (dispatches first + second).
 * - N-key combo (up to 5): X+key -> k1 -> X+key -> k2 -> ... -> kN (dispatches all together).
 * - Long-press Lock: enters LOCKED_COLLECTING; tap up to 5 keys directly, then tap X+key again to send.
 */
class XKeyCombinationController(
    private val maxKeys: Int = MAX_COMBO_KEYS
) {
    var mode: XKeyMode = XKeyMode.IDLE
        private set

    private val queue = mutableListOf<KeySpec>()

    val queuedKeys: List<KeySpec>
        get() = queue.toList()

    val isCapturingNextKey: Boolean
        get() = mode == XKeyMode.WAIT_NEXT_KEY || mode == XKeyMode.LOCKED_COLLECTING

    val isActive: Boolean
        get() = mode != XKeyMode.IDLE

    fun onXKeyTap(): XKeyActionResult {
        return when (mode) {
            XKeyMode.IDLE -> {
                queue.clear()
                mode = XKeyMode.WAIT_NEXT_KEY
                XKeyActionResult.StateChanged
            }

            XKeyMode.WAIT_NEXT_KEY -> {
                reset()
                XKeyActionResult.Canceled
            }

            XKeyMode.PAIR_ARMED -> {
                if (queue.size >= maxKeys) {
                    val toDispatch = queue.toList()
                    reset()
                    XKeyActionResult.DispatchCombination(toDispatch)
                } else {
                    mode = XKeyMode.WAIT_NEXT_KEY
                    XKeyActionResult.StateChanged
                }
            }

            XKeyMode.LOCKED_COLLECTING -> {
                if (queue.isEmpty()) {
                    reset()
                    XKeyActionResult.Canceled
                } else {
                    val toDispatch = queue.toList()
                    reset()
                    XKeyActionResult.DispatchCombination(toDispatch)
                }
            }
        }
    }

    fun onXKeyLongPress(): XKeyActionResult {
        if (mode == XKeyMode.LOCKED_COLLECTING) {
            if (queue.isEmpty()) {
                reset()
                return XKeyActionResult.Canceled
            }
            val toDispatch = queue.toList()
            reset()
            return XKeyActionResult.DispatchCombination(toDispatch)
        }
        mode = XKeyMode.LOCKED_COLLECTING
        return XKeyActionResult.StateChanged
    }

    /**
     * Handles any non-X+key press when [isActive] is true.
     * Returns null if X+key is IDLE and normal key processing should occur.
     */
    fun onKeyPressed(key: KeySpec): XKeyActionResult? {
        return when (mode) {
            XKeyMode.IDLE -> null

            XKeyMode.WAIT_NEXT_KEY -> {
                queue += key
                if (queue.size >= maxKeys) {
                    val toDispatch = queue.toList()
                    reset()
                    XKeyActionResult.DispatchCombination(toDispatch)
                } else {
                    mode = XKeyMode.PAIR_ARMED
                    XKeyActionResult.StateChanged
                }
            }

            XKeyMode.PAIR_ARMED -> {
                queue += key
                val toDispatch = queue.toList()
                reset()
                XKeyActionResult.DispatchCombination(toDispatch)
            }

            XKeyMode.LOCKED_COLLECTING -> {
                if (queue.size < maxKeys) {
                    queue += key
                }
                XKeyActionResult.StateChanged
            }
        }
    }

    fun reset() {
        queue.clear()
        mode = XKeyMode.IDLE
    }

    companion object {
        const val MAX_COMBO_KEYS = 5
    }
}
