package com.laptopkeyboard.ime.model

import android.view.KeyEvent

enum class ModifierKey(val displayName: String) {
    CTRL("Ctrl"),
    ALT("Alt"),
    ESC("Esc"),
    SHIFT("Shift"),
    FN("Fn"),
    WIN("Win"),
    TAB("Tab"),
    CAPS_LOCK("Caps")
}

enum class KeyboardArrangement(
    val title: String,
    val adviceSummary: String
) {
    PC_QWERTY(
        title = "PC QWERTY Keyboard",
        adviceSummary = "Best for Android tablets, landscape phones & KDE Connect remote PC input"
    ),
    MOBILE_QWERTY(
        title = "Mobile QWERTY Keyboard",
        adviceSummary = "Phone layout (Gboard style) · Symbols, MOD & Unicode Emoji grid"
    )
}

enum class MobileKeyboardPage {
    LETTERS,
    SYMBOLS_1,
    SYMBOLS_2,
    MOD,
    NUMBER_PAD
}

enum class MetaKeyStyle(val title: String) {
    WIN_WORD("Win (Default Word)"),
    WINDOWS_LOGO("Windows Logo"),
    COMMAND_LOGO("Command (⌘) Logo"),
    DIAMOND_LOGO("Diamond (◆) Logo"),
    CUSTOM_WORD("Custom Word")
}

enum class KeyClickEffect(
    val title: String,
    val description: String,
    val hasHighlight: Boolean
) {
    PRESS_DARKEN(
        title = "Mechanical Press (Darken)",
        description = "Press down movement + darker shade, no highlight",
        hasHighlight = false
    ),
    SOFT_SINK_DARKEN(
        title = "Soft Sink (Darken)",
        description = "Smooth depth sink + deeper dark shade, no highlight",
        hasHighlight = false
    ),
    LIFT_DARKEN(
        title = "Keycap Pop (Darken)",
        description = "Upward pop lift + darker shade, no highlight",
        hasHighlight = false
    ),
    SHADE_DARK_ONLY(
        title = "Dark Shade Only",
        description = "Shades pressed key darker with no bounce movement or highlight",
        hasHighlight = false
    ),
    BOUNCE_GLOW(
        title = "Bounce & Highlight",
        description = "Animated scale bounce + bright accent glow & ripple",
        hasHighlight = true
    ),
    RIPPLE_ONLY(
        title = "Ripple Highlight",
        description = "Material accent ripple + press tint highlight",
        hasHighlight = true
    ),
    NONE(
        title = "Off (None)",
        description = "No visual button click animation",
        hasHighlight = false
    )
}

enum class KeyClickSound(
    val title: String,
    val description: String,
    val soundResId: Int?
) {
    NONE(
        title = "None (Silent)",
        description = "Keyboard click audio turned off",
        soundResId = null
    ),
    SOUND_1(
        title = "Classic Click (Audio 1)",
        description = "Crisp mechanical keystroke sound (uploaded audio 1)",
        soundResId = com.laptopkeyboard.ime.R.raw.key_click_sound_1
    ),
    SOUND_2(
        title = "Soft Tactile (Audio 2)",
        description = "Light damped key press sound (uploaded audio 2)",
        soundResId = com.laptopkeyboard.ime.R.raw.key_click_sound_2
    ),
    SYSTEM_DEFAULT(
        title = "System Key Click",
        description = "Uses Android's built-in system keyboard click sound",
        soundResId = null
    )
}

enum class StickyState {
    IDLE,
    STICKY_ARMED,
    LOCKED
}

enum class KeyCategory {
    ALPHA,
    NUMBER,
    SYMBOL,
    FUNCTION,
    MODIFIER,
    ACTION,
    ARROW,
    SPACE,
    COMBO_TRIGGER
}

data class KeySpec(
    val id: String,
    val primaryLabel: String,
    val shiftLabel: String? = null,
    val fnLabel: String? = null,
    val keyCode: Int,
    val fnKeyCode: Int? = null,
    val normalChar: String? = null,
    val shiftChar: String? = null,
    val fnChar: String? = null,
    val longPressChar: String? = null,
    val weight: Float = 1f,
    val category: KeyCategory,
    val modifierKey: ModifierKey? = null,
    val isNavigationOnly: Boolean = false
) {
    val isNavigationKey: Boolean
        get() = isNavigationOnly || id in NAVIGATION_KEY_IDS

    companion object {
        private val NAVIGATION_KEY_IDS = setOf(
            "mobile_sym_toggle",
            "mobile_sym_more",
            "mobile_mod_toggle",
            "mobile_nav_symbols",
            "emoji_toggle",
            "sym_toggle"
        )
    }
}

data class ActiveModifiers(
    val ctrl: Boolean = false,
    val alt: Boolean = false,
    val shift: Boolean = false,
    val win: Boolean = false,
    val fn: Boolean = false,
    val capsLock: Boolean = false,
    val esc: Boolean = false,
    val tab: Boolean = false
) {
    val hasHardwareModifiers: Boolean
        get() = ctrl || alt || win
}

enum class FnKeyAction(
    val title: String,
    val shortLabel: String?,
    val keyCode: Int?
) {
    NONE("Disabled (Regular F-Key)", null, null),
    PRT_SC("Print Screen (PrtSc)", "PrtSc", KeyEvent.KEYCODE_SYSRQ),
    SCR_LK("Scroll Lock (ScrLk)", "ScrLk", KeyEvent.KEYCODE_SCROLL_LOCK),
    PAUSE("Pause / Break", "Pause", KeyEvent.KEYCODE_BREAK),
    INS("Insert (Ins)", "Ins", KeyEvent.KEYCODE_INSERT),
    HOME("Home", "Home", KeyEvent.KEYCODE_MOVE_HOME),
    END("End", "End", KeyEvent.KEYCODE_MOVE_END),
    PG_UP("Page Up (PgUp)", "PgUp", KeyEvent.KEYCODE_PAGE_UP),
    PG_DN("Page Down (PgDn)", "PgDn", KeyEvent.KEYCODE_PAGE_DOWN),
    MUTE("Volume Mute", "Mute", KeyEvent.KEYCODE_VOLUME_MUTE),
    VOL_DOWN("Volume Down (Vol-)", "Vol-", KeyEvent.KEYCODE_VOLUME_DOWN),
    VOL_UP("Volume Up (Vol+)", "Vol+", KeyEvent.KEYCODE_VOLUME_UP),
    MENU("Context Menu", "Menu", KeyEvent.KEYCODE_MENU);

    companion object {
        fun defaultForFKey(fNumber: Int): FnKeyAction = when (fNumber) {
            1 -> PRT_SC
            2 -> SCR_LK
            3 -> PAUSE
            4 -> INS
            5 -> HOME
            6 -> END
            7 -> PG_UP
            8 -> PG_DN
            9 -> MUTE
            10 -> VOL_DOWN
            11 -> VOL_UP
            12 -> MENU
            else -> NONE
        }

        fun defaultMap(): Map<Int, FnKeyAction> = (1..12).associateWith(::defaultForFKey)
    }
}
