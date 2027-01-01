package com.laptopkeyboard.ime.model

import android.view.KeyEvent

object LaptopKeyboardLayout {

    fun buildRows(
        numRowEnabled: Boolean,
        fnActive: Boolean,
        symOverlayActive: Boolean,
        fKeyFunctionsEnabled: Boolean = true,
        fKeyAssignments: Map<Int, FnKeyAction> = FnKeyAction.defaultMap(),
        arrangement: KeyboardArrangement = KeyboardArrangement.PC_QWERTY,
        mobilePage: MobileKeyboardPage = MobileKeyboardPage.LETTERS,
        pcFKeyRowEnabled: Boolean = true
    ): List<List<KeySpec>> {
        if (arrangement == KeyboardArrangement.MOBILE_QWERTY) {
            return buildMobileRows(
                numRowEnabled = numRowEnabled,
                page = mobilePage,
                fKeyFunctionsEnabled = fKeyFunctionsEnabled,
                fKeyAssignments = fKeyAssignments
            )
        }
        // PC QWERTY Keyboard always keeps the Number Row visible (Number Row toggle is Mobile-only).
        return buildMainLaptopRows(
            fnActive = fnActive,
            fKeyFunctionsEnabled = fKeyFunctionsEnabled,
            fKeyAssignments = fKeyAssignments,
            pcFKeyRowEnabled = pcFKeyRowEnabled
        )
    }

    private fun buildMobileRows(
        numRowEnabled: Boolean,
        page: MobileKeyboardPage,
        fKeyFunctionsEnabled: Boolean,
        fKeyAssignments: Map<Int, FnKeyAction>
    ): List<List<KeySpec>> {
        return when (page) {
            MobileKeyboardPage.LETTERS -> buildMobileLetterRows(numRowEnabled)
            MobileKeyboardPage.SYMBOLS_1 -> buildMobileSymbols1Rows()
            MobileKeyboardPage.SYMBOLS_2 -> buildMobileSymbols2Rows()
            MobileKeyboardPage.MOD -> buildMobileModRows(fKeyFunctionsEnabled, fKeyAssignments)
            MobileKeyboardPage.NUMBER_PAD -> buildMobileNumberPadRows()
        }
    }

    private fun buildMobileNumberPadRows(): List<List<KeySpec>> {
        return listOf(
            listOf(
                charKey("numpad_plus", "+", "+", KeyEvent.KEYCODE_PLUS, KeyCategory.SYMBOL, weight = 0.85f),
                charKey("numpad_1", "1", "1", KeyEvent.KEYCODE_1, KeyCategory.NUMBER, weight = 1.2f),
                charKey("numpad_2", "2", "2", KeyEvent.KEYCODE_2, KeyCategory.NUMBER, weight = 1.2f),
                charKey("numpad_3", "3", "3", KeyEvent.KEYCODE_3, KeyCategory.NUMBER, weight = 1.2f),
                KeySpec("backspace", "⌫", keyCode = KeyEvent.KEYCODE_DEL, weight = 1.15f, category = KeyCategory.ACTION)
            ),
            listOf(
                charKey("numpad_minus", "-", "-", KeyEvent.KEYCODE_MINUS, KeyCategory.SYMBOL, weight = 0.85f),
                charKey("numpad_4", "4", "4", KeyEvent.KEYCODE_4, KeyCategory.NUMBER, weight = 1.2f),
                charKey("numpad_5", "5", "5", KeyEvent.KEYCODE_5, KeyCategory.NUMBER, weight = 1.2f),
                charKey("numpad_6", "6", "6", KeyEvent.KEYCODE_6, KeyCategory.NUMBER, weight = 1.2f),
                KeySpec("space", "␣", keyCode = KeyEvent.KEYCODE_SPACE, normalChar = " ", shiftChar = " ", weight = 1.15f, category = KeyCategory.SPACE)
            ),
            listOf(
                charKey("numpad_star", "*", "*", KeyEvent.KEYCODE_STAR, KeyCategory.SYMBOL, weight = 0.85f),
                charKey("numpad_7", "7", "7", KeyEvent.KEYCODE_7, KeyCategory.NUMBER, weight = 1.2f),
                charKey("numpad_8", "8", "8", KeyEvent.KEYCODE_8, KeyCategory.NUMBER, weight = 1.2f),
                charKey("numpad_9", "9", "9", KeyEvent.KEYCODE_9, KeyCategory.NUMBER, weight = 1.2f),
                charKey("numpad_slash", "/", "/", KeyEvent.KEYCODE_SLASH, KeyCategory.SYMBOL, weight = 1.15f)
            ),
            listOf(
                charKey("numpad_hash", "#", "#", KeyEvent.KEYCODE_POUND, KeyCategory.SYMBOL, weight = 0.85f),
                charKey("numpad_comma", ",", ",", KeyEvent.KEYCODE_COMMA, KeyCategory.SYMBOL, weight = 1.2f),
                charKey("numpad_0", "0", "0", KeyEvent.KEYCODE_0, KeyCategory.NUMBER, weight = 1.2f),
                charKey("numpad_dot", ".", ".", KeyEvent.KEYCODE_PERIOD, KeyCategory.SYMBOL, weight = 1.2f),
                KeySpec("enter", "⏎", keyCode = KeyEvent.KEYCODE_ENTER, weight = 1.15f, category = KeyCategory.ACTION)
            )
        )
    }

    private fun buildMobileLetterRows(numRowEnabled: Boolean): List<List<KeySpec>> {
        val rows = mutableListOf<List<KeySpec>>()
        if (numRowEnabled) {
            rows += listOf(
                charKey("1", "1", "1", KeyEvent.KEYCODE_1, KeyCategory.NUMBER),
                charKey("2", "2", "2", KeyEvent.KEYCODE_2, KeyCategory.NUMBER),
                charKey("3", "3", "3", KeyEvent.KEYCODE_3, KeyCategory.NUMBER),
                charKey("4", "4", "4", KeyEvent.KEYCODE_4, KeyCategory.NUMBER),
                charKey("5", "5", "5", KeyEvent.KEYCODE_5, KeyCategory.NUMBER),
                charKey("6", "6", "6", KeyEvent.KEYCODE_6, KeyCategory.NUMBER),
                charKey("7", "7", "7", KeyEvent.KEYCODE_7, KeyCategory.NUMBER),
                charKey("8", "8", "8", KeyEvent.KEYCODE_8, KeyCategory.NUMBER),
                charKey("9", "9", "9", KeyEvent.KEYCODE_9, KeyCategory.NUMBER),
                charKey("0", "0", "0", KeyEvent.KEYCODE_0, KeyCategory.NUMBER)
            )
        }
        rows += listOf(
            alphaKey("q", "q", KeyEvent.KEYCODE_Q, longPressChar = if (!numRowEnabled) "1" else null),
            alphaKey("w", "w", KeyEvent.KEYCODE_W, longPressChar = if (!numRowEnabled) "2" else null),
            alphaKey("e", "e", KeyEvent.KEYCODE_E, longPressChar = if (!numRowEnabled) "3" else null),
            alphaKey("r", "r", KeyEvent.KEYCODE_R, longPressChar = if (!numRowEnabled) "4" else null),
            alphaKey("t", "t", KeyEvent.KEYCODE_T, longPressChar = if (!numRowEnabled) "5" else null),
            alphaKey("y", "y", KeyEvent.KEYCODE_Y, longPressChar = if (!numRowEnabled) "6" else null),
            alphaKey("u", "u", KeyEvent.KEYCODE_U, longPressChar = if (!numRowEnabled) "7" else null),
            alphaKey("i", "i", KeyEvent.KEYCODE_I, longPressChar = if (!numRowEnabled) "8" else null),
            alphaKey("o", "o", KeyEvent.KEYCODE_O, longPressChar = if (!numRowEnabled) "9" else null),
            alphaKey("p", "p", KeyEvent.KEYCODE_P, longPressChar = if (!numRowEnabled) "0" else null)
        )
        rows += listOf(
            alphaKey("a", "a", KeyEvent.KEYCODE_A),
            alphaKey("s", "s", KeyEvent.KEYCODE_S),
            alphaKey("d", "d", KeyEvent.KEYCODE_D),
            alphaKey("f", "f", KeyEvent.KEYCODE_F),
            alphaKey("g", "g", KeyEvent.KEYCODE_G),
            alphaKey("h", "h", KeyEvent.KEYCODE_H),
            alphaKey("j", "j", KeyEvent.KEYCODE_J),
            alphaKey("k", "k", KeyEvent.KEYCODE_K),
            alphaKey("l", "l", KeyEvent.KEYCODE_L)
        )
        rows += listOf(
            KeySpec(
                id = "lshift",
                primaryLabel = "⇧",
                keyCode = KeyEvent.KEYCODE_SHIFT_LEFT,
                weight = 1.45f,
                category = KeyCategory.MODIFIER,
                modifierKey = ModifierKey.SHIFT
            ),
            alphaKey("z", "z", KeyEvent.KEYCODE_Z),
            alphaKey("x", "x", KeyEvent.KEYCODE_X),
            alphaKey("c", "c", KeyEvent.KEYCODE_C),
            alphaKey("v", "v", KeyEvent.KEYCODE_V),
            alphaKey("b", "b", KeyEvent.KEYCODE_B),
            alphaKey("n", "n", KeyEvent.KEYCODE_N),
            alphaKey("m", "m", KeyEvent.KEYCODE_M),
            KeySpec(
                id = "backspace",
                primaryLabel = "⌫",
                keyCode = KeyEvent.KEYCODE_DEL,
                weight = 1.45f,
                category = KeyCategory.ACTION
            )
        )
        rows += buildMobileBottomRow(symLabel = "?123", leftChar = ",", rightChar = ".")
        return rows
    }

    private fun buildMobileSymbols1Rows(): List<List<KeySpec>> {
        return listOf(
            listOf(
                charKey("1", "1", "1", KeyEvent.KEYCODE_1, KeyCategory.NUMBER),
                charKey("2", "2", "2", KeyEvent.KEYCODE_2, KeyCategory.NUMBER),
                charKey("3", "3", "3", KeyEvent.KEYCODE_3, KeyCategory.NUMBER),
                charKey("4", "4", "4", KeyEvent.KEYCODE_4, KeyCategory.NUMBER),
                charKey("5", "5", "5", KeyEvent.KEYCODE_5, KeyCategory.NUMBER),
                charKey("6", "6", "6", KeyEvent.KEYCODE_6, KeyCategory.NUMBER),
                charKey("7", "7", "7", KeyEvent.KEYCODE_7, KeyCategory.NUMBER),
                charKey("8", "8", "8", KeyEvent.KEYCODE_8, KeyCategory.NUMBER),
                charKey("9", "9", "9", KeyEvent.KEYCODE_9, KeyCategory.NUMBER),
                charKey("0", "0", "0", KeyEvent.KEYCODE_0, KeyCategory.NUMBER)
            ),
            listOf(
                charKey("sym_at", "@", "@", KeyEvent.KEYCODE_AT, KeyCategory.SYMBOL),
                charKey("sym_hash", "#", "#", KeyEvent.KEYCODE_POUND, KeyCategory.SYMBOL),
                charKey("sym_dollar", "$", "$", KeyEvent.KEYCODE_UNKNOWN, KeyCategory.SYMBOL),
                charKey("sym_under", "_", "_", KeyEvent.KEYCODE_MINUS, KeyCategory.SYMBOL),
                charKey("sym_amp", "&", "&", KeyEvent.KEYCODE_UNKNOWN, KeyCategory.SYMBOL),
                charKey("sym_minus", "-", "-", KeyEvent.KEYCODE_MINUS, KeyCategory.SYMBOL),
                charKey("sym_plus", "+", "+", KeyEvent.KEYCODE_PLUS, KeyCategory.SYMBOL),
                charKey("sym_lparen", "(", "(", KeyEvent.KEYCODE_NUMPAD_LEFT_PAREN, KeyCategory.SYMBOL),
                charKey("sym_rparen", ")", ")", KeyEvent.KEYCODE_NUMPAD_RIGHT_PAREN, KeyCategory.SYMBOL),
                charKey("sym_slash", "/", "/", KeyEvent.KEYCODE_SLASH, KeyCategory.SYMBOL)
            ),
            listOf(
                KeySpec(
                    id = "mobile_sym_more",
                    primaryLabel = "=\\<",
                    keyCode = KeyEvent.KEYCODE_UNKNOWN,
                    weight = 1.45f,
                    category = KeyCategory.ACTION,
                    isNavigationOnly = true
                ),
                charKey("sym_star", "*", "*", KeyEvent.KEYCODE_STAR, KeyCategory.SYMBOL),
                charKey("sym_dquote", "\"", "\"", KeyEvent.KEYCODE_APOSTROPHE, KeyCategory.SYMBOL),
                charKey("sym_squote", "'", "'", KeyEvent.KEYCODE_APOSTROPHE, KeyCategory.SYMBOL),
                charKey("sym_colon", ":", ":", KeyEvent.KEYCODE_SEMICOLON, KeyCategory.SYMBOL),
                charKey("sym_semi", ";", ";", KeyEvent.KEYCODE_SEMICOLON, KeyCategory.SYMBOL),
                charKey("sym_excl", "!", "!", KeyEvent.KEYCODE_UNKNOWN, KeyCategory.SYMBOL),
                charKey("sym_qmark", "?", "?", KeyEvent.KEYCODE_SLASH, KeyCategory.SYMBOL),
                KeySpec(
                    id = "backspace",
                    primaryLabel = "⌫",
                    keyCode = KeyEvent.KEYCODE_DEL,
                    weight = 1.45f,
                    category = KeyCategory.ACTION
                )
            ),
            buildMobileBottomRow(symLabel = "ABC", leftChar = ",", rightChar = ".")
        )
    }

    private fun buildMobileSymbols2Rows(): List<List<KeySpec>> {
        return listOf(
            listOf(
                charKey("sym_tilde", "~", "~", KeyEvent.KEYCODE_GRAVE, KeyCategory.SYMBOL),
                charKey("sym_grave", "`", "`", KeyEvent.KEYCODE_GRAVE, KeyCategory.SYMBOL),
                charKey("sym_pipe", "|", "|", KeyEvent.KEYCODE_BACKSLASH, KeyCategory.SYMBOL),
                charKey("sym_bullet", "•", "•", KeyEvent.KEYCODE_UNKNOWN, KeyCategory.SYMBOL),
                charKey("sym_sqrt", "√", "√", KeyEvent.KEYCODE_UNKNOWN, KeyCategory.SYMBOL),
                charKey("sym_pi", "π", "π", KeyEvent.KEYCODE_UNKNOWN, KeyCategory.SYMBOL),
                charKey("sym_div", "÷", "÷", KeyEvent.KEYCODE_UNKNOWN, KeyCategory.SYMBOL),
                charKey("sym_mul", "×", "×", KeyEvent.KEYCODE_UNKNOWN, KeyCategory.SYMBOL),
                charKey("sym_sec", "§", "§", KeyEvent.KEYCODE_UNKNOWN, KeyCategory.SYMBOL),
                charKey("sym_delta", "Δ", "Δ", KeyEvent.KEYCODE_UNKNOWN, KeyCategory.SYMBOL)
            ),
            listOf(
                charKey("sym_pound", "£", "£", KeyEvent.KEYCODE_UNKNOWN, KeyCategory.SYMBOL),
                charKey("sym_cent", "¢", "¢", KeyEvent.KEYCODE_UNKNOWN, KeyCategory.SYMBOL),
                charKey("sym_euro", "€", "€", KeyEvent.KEYCODE_UNKNOWN, KeyCategory.SYMBOL),
                charKey("sym_yen", "¥", "¥", KeyEvent.KEYCODE_UNKNOWN, KeyCategory.SYMBOL),
                charKey("sym_caret", "^", "^", KeyEvent.KEYCODE_UNKNOWN, KeyCategory.SYMBOL),
                charKey("sym_deg", "°", "°", KeyEvent.KEYCODE_UNKNOWN, KeyCategory.SYMBOL),
                charKey("sym_eq", "=", "=", KeyEvent.KEYCODE_EQUALS, KeyCategory.SYMBOL),
                charKey("sym_lbrace", "{", "{", KeyEvent.KEYCODE_LEFT_BRACKET, KeyCategory.SYMBOL),
                charKey("sym_rbrace", "}", "}", KeyEvent.KEYCODE_RIGHT_BRACKET, KeyCategory.SYMBOL),
                charKey("sym_backslash", "\\", "\\", KeyEvent.KEYCODE_BACKSLASH, KeyCategory.SYMBOL)
            ),
            listOf(
                KeySpec(
                    id = "mobile_sym_more",
                    primaryLabel = "?123",
                    keyCode = KeyEvent.KEYCODE_UNKNOWN,
                    weight = 1.45f,
                    category = KeyCategory.ACTION,
                    isNavigationOnly = true
                ),
                charKey("sym_pct", "%", "%", KeyEvent.KEYCODE_UNKNOWN, KeyCategory.SYMBOL),
                charKey("sym_copy", "©", "©", KeyEvent.KEYCODE_UNKNOWN, KeyCategory.SYMBOL),
                charKey("sym_reg", "®", "®", KeyEvent.KEYCODE_UNKNOWN, KeyCategory.SYMBOL),
                charKey("sym_tm", "™", "™", KeyEvent.KEYCODE_UNKNOWN, KeyCategory.SYMBOL),
                charKey("sym_check", "✓", "✓", KeyEvent.KEYCODE_UNKNOWN, KeyCategory.SYMBOL),
                charKey("sym_lbrack", "[", "[", KeyEvent.KEYCODE_LEFT_BRACKET, KeyCategory.SYMBOL),
                charKey("sym_rbrack", "]", "]", KeyEvent.KEYCODE_RIGHT_BRACKET, KeyCategory.SYMBOL),
                KeySpec(
                    id = "backspace",
                    primaryLabel = "⌫",
                    keyCode = KeyEvent.KEYCODE_DEL,
                    weight = 1.45f,
                    category = KeyCategory.ACTION
                )
            ),
            buildMobileBottomRow(symLabel = "ABC", leftChar = "<", rightChar = ">")
        )
    }

    private fun buildMobileModRows(
        fKeyFunctionsEnabled: Boolean,
        fKeyAssignments: Map<Int, FnKeyAction>
    ): List<List<KeySpec>> {
        val fKeys = buildFKeySpecs(
            fKeyFunctionsEnabled = fKeyFunctionsEnabled,
            fKeyAssignments = fKeyAssignments
        )
        return listOf(
            listOf(
                escKeySpec(weight = 1.15f),
                KeySpec(
                    id = "del",
                    primaryLabel = "Del",
                    fnLabel = "Ins",
                    keyCode = KeyEvent.KEYCODE_FORWARD_DEL,
                    fnKeyCode = KeyEvent.KEYCODE_INSERT,
                    weight = 1.15f,
                    category = KeyCategory.ACTION
                ),
                KeySpec(
                    id = "pgup",
                    primaryLabel = "PgUp",
                    keyCode = KeyEvent.KEYCODE_PAGE_UP,
                    weight = 1.2f,
                    category = KeyCategory.ACTION
                ),
                KeySpec(
                    id = "pgdn",
                    primaryLabel = "PgDn",
                    keyCode = KeyEvent.KEYCODE_PAGE_DOWN,
                    weight = 1.2f,
                    category = KeyCategory.ACTION
                ),
                KeySpec(
                    id = "end",
                    primaryLabel = "End",
                    keyCode = KeyEvent.KEYCODE_MOVE_END,
                    weight = 1.15f,
                    category = KeyCategory.ACTION
                ),
                KeySpec(
                    id = "backspace",
                    primaryLabel = "⌫",
                    keyCode = KeyEvent.KEYCODE_DEL,
                    weight = 1.35f,
                    category = KeyCategory.ACTION
                )
            ),
            fKeys.subList(0, 6),
            fKeys.subList(6, 12),
            listOf(
                KeySpec(
                    id = "lshift",
                    primaryLabel = "Shift",
                    keyCode = KeyEvent.KEYCODE_SHIFT_LEFT,
                    weight = 1.35f,
                    category = KeyCategory.MODIFIER,
                    modifierKey = ModifierKey.SHIFT
                ),
                KeySpec(
                    id = "lctrl",
                    primaryLabel = "Ctrl",
                    keyCode = KeyEvent.KEYCODE_CTRL_LEFT,
                    weight = 1.15f,
                    category = KeyCategory.MODIFIER,
                    modifierKey = ModifierKey.CTRL
                ),
                KeySpec(
                    id = "win",
                    primaryLabel = "Win",
                    keyCode = KeyEvent.KEYCODE_META_LEFT,
                    weight = 1.15f,
                    category = KeyCategory.MODIFIER,
                    modifierKey = ModifierKey.WIN
                ),
                KeySpec(
                    id = "lalt",
                    primaryLabel = "Alt",
                    keyCode = KeyEvent.KEYCODE_ALT_LEFT,
                    weight = 1.15f,
                    category = KeyCategory.MODIFIER,
                    modifierKey = ModifierKey.ALT
                ),
                KeySpec(
                    id = "tab",
                    primaryLabel = "Tab",
                    keyCode = KeyEvent.KEYCODE_TAB,
                    weight = 1.15f,
                    category = KeyCategory.MODIFIER,
                    modifierKey = ModifierKey.TAB
                ),
                KeySpec(
                    id = "fn",
                    primaryLabel = "Fn",
                    keyCode = KeyEvent.KEYCODE_FUNCTION,
                    weight = 1.1f,
                    category = KeyCategory.MODIFIER,
                    modifierKey = ModifierKey.FN
                )
            ),
            listOf(
                KeySpec(
                    id = "mobile_sym_toggle",
                    primaryLabel = "ABC",
                    keyCode = KeyEvent.KEYCODE_SYM,
                    weight = 1.4f,
                    category = KeyCategory.ACTION,
                    isNavigationOnly = true
                ),
                KeySpec(
                    id = "mobile_nav_symbols",
                    primaryLabel = "?123",
                    keyCode = KeyEvent.KEYCODE_UNKNOWN,
                    weight = 1.25f,
                    category = KeyCategory.ACTION,
                    isNavigationOnly = true
                ),
                KeySpec(
                    id = "x_plus_key",
                    primaryLabel = "X+key",
                    keyCode = KeyEvent.KEYCODE_UNKNOWN,
                    weight = 4.25f,
                    category = KeyCategory.COMBO_TRIGGER
                ),
                KeySpec(
                    id = "enter",
                    primaryLabel = "⏎",
                    keyCode = KeyEvent.KEYCODE_ENTER,
                    weight = 1.45f,
                    category = KeyCategory.ACTION
                )
            )
        )
    }

    private fun buildMobileBottomRow(
        symLabel: String,
        leftChar: String,
        rightChar: String
    ): List<KeySpec> = listOf(
        KeySpec(
            id = "mobile_sym_toggle",
            primaryLabel = symLabel,
            keyCode = KeyEvent.KEYCODE_SYM,
            weight = 1.3f,
            category = KeyCategory.ACTION,
            isNavigationOnly = true
        ),
        KeySpec(
            id = "mobile_mod_toggle",
            primaryLabel = "MOD",
            keyCode = KeyEvent.KEYCODE_UNKNOWN,
            weight = 1.15f,
            category = KeyCategory.ACTION,
            isNavigationOnly = true
        ),
        KeySpec(
            id = "emoji_toggle",
            primaryLabel = "☺",
            keyCode = KeyEvent.KEYCODE_UNKNOWN,
            weight = 0.95f,
            category = KeyCategory.ACTION,
            isNavigationOnly = true
        ),
        KeySpec(
            id = "space",
            primaryLabel = "Space",
            keyCode = KeyEvent.KEYCODE_SPACE,
            normalChar = " ",
            shiftChar = " ",
            weight = 3.4f,
            category = KeyCategory.SPACE
        ),
        charKey("mob_left_$leftChar", leftChar, leftChar, KeyEvent.KEYCODE_COMMA, KeyCategory.SYMBOL, weight = 0.85f),
        charKey("mob_right_$rightChar", rightChar, rightChar, KeyEvent.KEYCODE_PERIOD, KeyCategory.SYMBOL, weight = 0.85f),
        KeySpec(
            id = "enter",
            primaryLabel = "⏎",
            keyCode = KeyEvent.KEYCODE_ENTER,
            weight = 1.4f,
            category = KeyCategory.ACTION
        )
    )

    private fun escKeySpec(weight: Float = 1.15f) = KeySpec(
        id = "esc",
        primaryLabel = "Esc",
        keyCode = KeyEvent.KEYCODE_ESCAPE,
        weight = weight,
        category = KeyCategory.MODIFIER,
        modifierKey = ModifierKey.ESC
    )

    private fun buildFKeySpecs(
        fKeyFunctionsEnabled: Boolean,
        fKeyAssignments: Map<Int, FnKeyAction>
    ): List<KeySpec> {
        val fKeyCodes = listOf(
            KeyEvent.KEYCODE_F1, KeyEvent.KEYCODE_F2, KeyEvent.KEYCODE_F3,
            KeyEvent.KEYCODE_F4, KeyEvent.KEYCODE_F5, KeyEvent.KEYCODE_F6,
            KeyEvent.KEYCODE_F7, KeyEvent.KEYCODE_F8, KeyEvent.KEYCODE_F9,
            KeyEvent.KEYCODE_F10, KeyEvent.KEYCODE_F11, KeyEvent.KEYCODE_F12
        )
        return fKeyCodes.mapIndexed { index, fKeyCode ->
            val num = index + 1
            val action = if (fKeyFunctionsEnabled) {
                fKeyAssignments[num] ?: FnKeyAction.defaultForFKey(num)
            } else {
                FnKeyAction.NONE
            }
            fnKey(
                num = num,
                keyCode = fKeyCode,
                fnLabel = action.shortLabel,
                fnKeyCode = action.keyCode
            )
        }
    }

    private fun buildFunctionRow(
        fKeyFunctionsEnabled: Boolean,
        fKeyAssignments: Map<Int, FnKeyAction>
    ): List<KeySpec> {
        val fKeys = buildFKeySpecs(fKeyFunctionsEnabled, fKeyAssignments)
        val delKey = KeySpec(
            id = "del",
            primaryLabel = "Del",
            fnLabel = "Ins",
            keyCode = KeyEvent.KEYCODE_FORWARD_DEL,
            fnKeyCode = KeyEvent.KEYCODE_INSERT,
            weight = 1.15f,
            category = KeyCategory.ACTION
        )
        return listOf(escKeySpec()) + fKeys + delKey
    }

    private fun buildMainLaptopRows(
        fnActive: Boolean,
        fKeyFunctionsEnabled: Boolean,
        fKeyAssignments: Map<Int, FnKeyAction>,
        pcFKeyRowEnabled: Boolean
    ): List<List<KeySpec>> {
        val rows = mutableListOf<List<KeySpec>>()

        // Row 0: System Esc + F1..F12 + Del when F-row is active
        if (pcFKeyRowEnabled) {
            rows += buildFunctionRow(fKeyFunctionsEnabled, fKeyAssignments)
        }

        // Number & top symbol row (always visible in PC QWERTY Keyboard; carries Esc on left when F1-F12 row is disabled)
        val numberRow = buildList {
            if (!pcFKeyRowEnabled) {
                add(escKeySpec(weight = 1.1f))
            }
            add(charKey("grave", "`", "~", KeyEvent.KEYCODE_GRAVE, KeyCategory.SYMBOL, weight = if (pcFKeyRowEnabled) 1f else 0.9f))
            add(charKey("1", "1", "!", KeyEvent.KEYCODE_1, KeyCategory.NUMBER))
            add(charKey("2", "2", "@", KeyEvent.KEYCODE_2, KeyCategory.NUMBER))
            add(charKey("3", "3", "#", KeyEvent.KEYCODE_3, KeyCategory.NUMBER))
            add(charKey("4", "4", "$", KeyEvent.KEYCODE_4, KeyCategory.NUMBER))
            add(charKey("5", "5", "%", KeyEvent.KEYCODE_5, KeyCategory.NUMBER))
            add(charKey("6", "6", "^", KeyEvent.KEYCODE_6, KeyCategory.NUMBER))
            add(charKey("7", "7", "&", KeyEvent.KEYCODE_7, KeyCategory.NUMBER))
            add(charKey("8", "8", "*", KeyEvent.KEYCODE_8, KeyCategory.NUMBER))
            add(charKey("9", "9", "(", KeyEvent.KEYCODE_9, KeyCategory.NUMBER))
            add(charKey("0", "0", ")", KeyEvent.KEYCODE_0, KeyCategory.NUMBER))
            add(charKey("minus", "-", "_", KeyEvent.KEYCODE_MINUS, KeyCategory.SYMBOL, weight = if (pcFKeyRowEnabled) 1f else 0.9f))
            add(charKey("equals", "=", "+", KeyEvent.KEYCODE_EQUALS, KeyCategory.SYMBOL, weight = if (pcFKeyRowEnabled) 1f else 0.9f))
            add(
                KeySpec(
                    id = "backspace",
                    primaryLabel = "⌫",
                    keyCode = KeyEvent.KEYCODE_DEL,
                    weight = if (pcFKeyRowEnabled) 1.65f else 1.45f,
                    category = KeyCategory.ACTION
                )
            )
        }
        rows += numberRow

        // Next Row: Tab + QWERTY + [ ] \
        val row2Tail = listOf(
            charKey("lbracket", "[", "{", KeyEvent.KEYCODE_LEFT_BRACKET, KeyCategory.SYMBOL),
            charKey("rbracket", "]", "}", KeyEvent.KEYCODE_RIGHT_BRACKET, KeyCategory.SYMBOL),
            charKey("backslash", "\\", "|", KeyEvent.KEYCODE_BACKSLASH, KeyCategory.SYMBOL, weight = 1.25f)
        )

        rows += listOf(
            KeySpec(
                id = "tab",
                primaryLabel = "Tab",
                keyCode = KeyEvent.KEYCODE_TAB,
                weight = 1.4f,
                category = KeyCategory.MODIFIER,
                modifierKey = ModifierKey.TAB
            ),
            alphaKey("q", "q", KeyEvent.KEYCODE_Q),
            alphaKey("w", "w", KeyEvent.KEYCODE_W),
            alphaKey("e", "e", KeyEvent.KEYCODE_E),
            alphaKey("r", "r", KeyEvent.KEYCODE_R),
            alphaKey("t", "t", KeyEvent.KEYCODE_T),
            alphaKey("y", "y", KeyEvent.KEYCODE_Y),
            alphaKey("u", "u", KeyEvent.KEYCODE_U),
            alphaKey("i", "i", KeyEvent.KEYCODE_I),
            alphaKey("o", "o", KeyEvent.KEYCODE_O),
            alphaKey("p", "p", KeyEvent.KEYCODE_P)
        ) + row2Tail

        // Row 3: Caps Lock + ASDFGHJKL + ; ' + Enter
        rows += listOf(
            KeySpec(
                id = "caps_lock",
                primaryLabel = "Caps",
                keyCode = KeyEvent.KEYCODE_CAPS_LOCK,
                weight = 1.65f,
                category = KeyCategory.MODIFIER,
                modifierKey = ModifierKey.CAPS_LOCK
            ),
            alphaKey("a", "a", KeyEvent.KEYCODE_A),
            alphaKey("s", "s", KeyEvent.KEYCODE_S),
            alphaKey("d", "d", KeyEvent.KEYCODE_D),
            alphaKey("f", "f", KeyEvent.KEYCODE_F),
            alphaKey("g", "g", KeyEvent.KEYCODE_G),
            alphaKey("h", "h", KeyEvent.KEYCODE_H),
            alphaKey("j", "j", KeyEvent.KEYCODE_J),
            alphaKey("k", "k", KeyEvent.KEYCODE_K),
            alphaKey("l", "l", KeyEvent.KEYCODE_L),
            charKey("semicolon", ";", ":", KeyEvent.KEYCODE_SEMICOLON, KeyCategory.SYMBOL),
            charKey("apostrophe", "'", "\"", KeyEvent.KEYCODE_APOSTROPHE, KeyCategory.SYMBOL),
            KeySpec(
                id = "enter",
                primaryLabel = "Enter ⏎",
                keyCode = KeyEvent.KEYCODE_ENTER,
                weight = 2.0f,
                category = KeyCategory.ACTION
            )
        )

        // Row 4: Shift + ZXCVBNM + , . / + Up Arrow + Right Shift
        rows += listOf(
            KeySpec(
                id = "lshift",
                primaryLabel = "Shift",
                keyCode = KeyEvent.KEYCODE_SHIFT_LEFT,
                weight = 1.85f,
                category = KeyCategory.MODIFIER,
                modifierKey = ModifierKey.SHIFT
            ),
            alphaKey("z", "z", KeyEvent.KEYCODE_Z),
            alphaKey("x", "x", KeyEvent.KEYCODE_X),
            alphaKey("c", "c", KeyEvent.KEYCODE_C),
            alphaKey("v", "v", KeyEvent.KEYCODE_V),
            alphaKey("b", "b", KeyEvent.KEYCODE_B),
            alphaKey("n", "n", KeyEvent.KEYCODE_N),
            alphaKey("m", "m", KeyEvent.KEYCODE_M),
            charKey("comma", ",", "<", KeyEvent.KEYCODE_COMMA, KeyCategory.SYMBOL),
            charKey("period", ".", ">", KeyEvent.KEYCODE_PERIOD, KeyCategory.SYMBOL),
            charKey("slash", "/", "?", KeyEvent.KEYCODE_SLASH, KeyCategory.SYMBOL),
            KeySpec(
                id = "arrow_up",
                primaryLabel = "↑",
                fnLabel = "PgUp",
                keyCode = KeyEvent.KEYCODE_DPAD_UP,
                fnKeyCode = KeyEvent.KEYCODE_PAGE_UP,
                weight = 1.0f,
                category = KeyCategory.ARROW
            ),
            KeySpec(
                id = "rshift",
                primaryLabel = "Shift",
                keyCode = KeyEvent.KEYCODE_SHIFT_RIGHT,
                weight = 1.8f,
                category = KeyCategory.MODIFIER,
                modifierKey = ModifierKey.SHIFT
            )
        )

        // Row 5: Ctrl + Fn + Win + Alt + Space + X+key + Left/Down/Right Arrows
        val rightSideKeys = buildList {
            add(
                KeySpec(
                    id = "x_plus_key",
                    primaryLabel = "X+key",
                    keyCode = KeyEvent.KEYCODE_UNKNOWN,
                    weight = 1.8f,
                    category = KeyCategory.COMBO_TRIGGER
                )
            )
            add(
                KeySpec(
                    id = "arrow_left",
                    primaryLabel = "←",
                    fnLabel = "Home",
                    keyCode = KeyEvent.KEYCODE_DPAD_LEFT,
                    fnKeyCode = KeyEvent.KEYCODE_MOVE_HOME,
                    weight = 1.0f,
                    category = KeyCategory.ARROW
                )
            )
            add(
                KeySpec(
                    id = "arrow_down",
                    primaryLabel = "↓",
                    fnLabel = "PgDn",
                    keyCode = KeyEvent.KEYCODE_DPAD_DOWN,
                    fnKeyCode = KeyEvent.KEYCODE_PAGE_DOWN,
                    weight = 1.0f,
                    category = KeyCategory.ARROW
                )
            )
            add(
                KeySpec(
                    id = "arrow_right",
                    primaryLabel = "→",
                    fnLabel = "End",
                    keyCode = KeyEvent.KEYCODE_DPAD_RIGHT,
                    fnKeyCode = KeyEvent.KEYCODE_MOVE_END,
                    weight = 1.0f,
                    category = KeyCategory.ARROW
                )
            )
        }

        rows += listOf(
            KeySpec(
                id = "lctrl",
                primaryLabel = "Ctrl",
                keyCode = KeyEvent.KEYCODE_CTRL_LEFT,
                weight = 1.25f,
                category = KeyCategory.MODIFIER,
                modifierKey = ModifierKey.CTRL
            ),
            KeySpec(
                id = "fn",
                primaryLabel = "Fn",
                keyCode = KeyEvent.KEYCODE_FUNCTION,
                weight = 1.05f,
                category = KeyCategory.MODIFIER,
                modifierKey = ModifierKey.FN
            ),
            KeySpec(
                id = "win",
                primaryLabel = "Win",
                keyCode = KeyEvent.KEYCODE_META_LEFT,
                weight = 1.05f,
                category = KeyCategory.MODIFIER,
                modifierKey = ModifierKey.WIN
            ),
            KeySpec(
                id = "lalt",
                primaryLabel = "Alt",
                keyCode = KeyEvent.KEYCODE_ALT_LEFT,
                weight = 1.05f,
                category = KeyCategory.MODIFIER,
                modifierKey = ModifierKey.ALT
            ),
            KeySpec(
                id = "space",
                primaryLabel = if (fnActive) "Space (Fn)" else "Space",
                keyCode = KeyEvent.KEYCODE_SPACE,
                normalChar = " ",
                shiftChar = " ",
                weight = 5.4f,
                category = KeyCategory.SPACE
            )
        ) + rightSideKeys

        return rows
    }

    /**
     * Compact Numbers + Symbols view shown when Num Row is disabled and user taps "123".
     */
    private fun buildCompactSymbolRows(
        fnActive: Boolean,
        fKeyFunctionsEnabled: Boolean,
        fKeyAssignments: Map<Int, FnKeyAction>
    ): List<List<KeySpec>> {
        return listOf(
            buildFunctionRow(fKeyFunctionsEnabled, fKeyAssignments),
            listOf(
                charKey("1", "1", "!", KeyEvent.KEYCODE_1, KeyCategory.NUMBER),
                charKey("2", "2", "@", KeyEvent.KEYCODE_2, KeyCategory.NUMBER),
                charKey("3", "3", "#", KeyEvent.KEYCODE_3, KeyCategory.NUMBER),
                charKey("4", "4", "$", KeyEvent.KEYCODE_4, KeyCategory.NUMBER),
                charKey("5", "5", "%", KeyEvent.KEYCODE_5, KeyCategory.NUMBER),
                charKey("6", "6", "^", KeyEvent.KEYCODE_6, KeyCategory.NUMBER),
                charKey("7", "7", "&", KeyEvent.KEYCODE_7, KeyCategory.NUMBER),
                charKey("8", "8", "*", KeyEvent.KEYCODE_8, KeyCategory.NUMBER),
                charKey("9", "9", "(", KeyEvent.KEYCODE_9, KeyCategory.NUMBER),
                charKey("0", "0", ")", KeyEvent.KEYCODE_0, KeyCategory.NUMBER),
                KeySpec("backspace", "⌫", keyCode = KeyEvent.KEYCODE_DEL, weight = 1.5f, category = KeyCategory.ACTION)
            ),
            listOf(
                charKey("grave", "`", "~", KeyEvent.KEYCODE_GRAVE, KeyCategory.SYMBOL),
                charKey("minus", "-", "_", KeyEvent.KEYCODE_MINUS, KeyCategory.SYMBOL),
                charKey("equals", "=", "+", KeyEvent.KEYCODE_EQUALS, KeyCategory.SYMBOL),
                charKey("lbracket", "[", "{", KeyEvent.KEYCODE_LEFT_BRACKET, KeyCategory.SYMBOL),
                charKey("rbracket", "]", "}", KeyEvent.KEYCODE_RIGHT_BRACKET, KeyCategory.SYMBOL),
                charKey("backslash", "\\", "|", KeyEvent.KEYCODE_BACKSLASH, KeyCategory.SYMBOL),
                charKey("semicolon", ";", ":", KeyEvent.KEYCODE_SEMICOLON, KeyCategory.SYMBOL),
                charKey("apostrophe", "'", "\"", KeyEvent.KEYCODE_APOSTROPHE, KeyCategory.SYMBOL),
                charKey("comma", ",", "<", KeyEvent.KEYCODE_COMMA, KeyCategory.SYMBOL),
                charKey("period", ".", ">", KeyEvent.KEYCODE_PERIOD, KeyCategory.SYMBOL),
                charKey("slash", "/", "?", KeyEvent.KEYCODE_SLASH, KeyCategory.SYMBOL)
            ),
            listOf(
                KeySpec("lshift", "Shift", keyCode = KeyEvent.KEYCODE_SHIFT_LEFT, weight = 1.6f, category = KeyCategory.MODIFIER, modifierKey = ModifierKey.SHIFT),
                charKey("tilde", "~", "~", KeyEvent.KEYCODE_GRAVE, KeyCategory.SYMBOL),
                charKey("excl", "!", "!", KeyEvent.KEYCODE_1, KeyCategory.SYMBOL),
                charKey("at", "@", "@", KeyEvent.KEYCODE_2, KeyCategory.SYMBOL),
                charKey("hash", "#", "#", KeyEvent.KEYCODE_3, KeyCategory.SYMBOL),
                charKey("dollar", "$", "$", KeyEvent.KEYCODE_4, KeyCategory.SYMBOL),
                charKey("percent", "%", "%", KeyEvent.KEYCODE_5, KeyCategory.SYMBOL),
                charKey("caret", "^", "^", KeyEvent.KEYCODE_6, KeyCategory.SYMBOL),
                charKey("amp", "&", "&", KeyEvent.KEYCODE_7, KeyCategory.SYMBOL),
                charKey("star", "*", "*", KeyEvent.KEYCODE_8, KeyCategory.SYMBOL),
                KeySpec("arrow_up", "↑", keyCode = KeyEvent.KEYCODE_DPAD_UP, weight = 1.0f, category = KeyCategory.ARROW),
                KeySpec("enter", "Enter ⏎", keyCode = KeyEvent.KEYCODE_ENTER, weight = 1.8f, category = KeyCategory.ACTION)
            ),
            listOf(
                KeySpec("lctrl", "Ctrl", keyCode = KeyEvent.KEYCODE_CTRL_LEFT, weight = 1.2f, category = KeyCategory.MODIFIER, modifierKey = ModifierKey.CTRL),
                KeySpec("fn", "Fn", keyCode = KeyEvent.KEYCODE_FUNCTION, weight = 1.0f, category = KeyCategory.MODIFIER, modifierKey = ModifierKey.FN),
                KeySpec("win", "Win", keyCode = KeyEvent.KEYCODE_META_LEFT, weight = 1.0f, category = KeyCategory.MODIFIER, modifierKey = ModifierKey.WIN),
                KeySpec("lalt", "Alt", keyCode = KeyEvent.KEYCODE_ALT_LEFT, weight = 1.0f, category = KeyCategory.MODIFIER, modifierKey = ModifierKey.ALT),
                KeySpec("space", if (fnActive) "Space (Fn)" else "Space", keyCode = KeyEvent.KEYCODE_SPACE, normalChar = " ", shiftChar = " ", weight = 4.1f, category = KeyCategory.SPACE),
                KeySpec("sym_toggle", "ABC", keyCode = KeyEvent.KEYCODE_SYM, weight = 1.1f, category = KeyCategory.ACTION),
                KeySpec("x_plus_key", "X+key", keyCode = KeyEvent.KEYCODE_UNKNOWN, weight = 1.6f, category = KeyCategory.COMBO_TRIGGER),
                KeySpec("arrow_left", "←", keyCode = KeyEvent.KEYCODE_DPAD_LEFT, weight = 1.0f, category = KeyCategory.ARROW),
                KeySpec("arrow_down", "↓", keyCode = KeyEvent.KEYCODE_DPAD_DOWN, weight = 1.0f, category = KeyCategory.ARROW),
                KeySpec("arrow_right", "→", keyCode = KeyEvent.KEYCODE_DPAD_RIGHT, weight = 1.0f, category = KeyCategory.ARROW)
            )
        )
    }

    private fun alphaKey(
        id: String,
        lower: String,
        keyCode: Int,
        fnChar: String? = null,
        longPressChar: String? = null
    ) = KeySpec(
        id = id,
        primaryLabel = lower,
        shiftLabel = lower.uppercase(),
        fnLabel = fnChar,
        keyCode = keyCode,
        normalChar = lower,
        shiftChar = lower.uppercase(),
        fnChar = fnChar,
        longPressChar = longPressChar,
        weight = 1f,
        category = KeyCategory.ALPHA
    )

    private fun charKey(
        id: String,
        normal: String,
        shifted: String,
        keyCode: Int,
        category: KeyCategory,
        weight: Float = 1f
    ) = KeySpec(
        id = id,
        primaryLabel = normal,
        shiftLabel = shifted.takeIf { it != normal },
        keyCode = keyCode,
        normalChar = normal,
        shiftChar = shifted,
        weight = weight,
        category = category
    )

    private fun fnKey(
        num: Int,
        keyCode: Int,
        fnLabel: String?,
        fnKeyCode: Int?
    ) = KeySpec(
        id = "f$num",
        primaryLabel = "F$num",
        fnLabel = fnLabel,
        keyCode = keyCode,
        fnKeyCode = fnKeyCode,
        weight = 1f,
        category = KeyCategory.FUNCTION
    )
}
