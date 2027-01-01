package com.laptopkeyboard.ime.model

import android.view.KeyEvent
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class KeyboardLayoutTest {

    @Test
    fun fullLayoutContainsAllRequiredLaptopKeys() {
        val keys = LaptopKeyboardLayout.buildRows(
            numRowEnabled = true,
            fnActive = false,
            symOverlayActive = false
        ).flatten()

        val ids = keys.map { it.id }.toSet()

        // 1. QWERTY (A-Z)
        ('a'..'z').forEach { ch ->
            assertTrue("Missing letter $ch", ids.contains(ch.toString()))
        }

        // 2. All standard US symbols (primary + shifted)
        val allNormalAndShiftedChars = keys.flatMap {
            listOfNotNull(it.normalChar, it.shiftChar)
        }.toSet()
        val requiredSymbols = listOf(
            "`", "~", "!", "@", "#", "$", "%", "^", "&", "*", "(", ")",
            "-", "_", "=", "+", "[", "{", "]", "}", "\\", "|", ";", ":",
            "'", "\"", ",", "<", ".", ">", "/", "?"
        )
        requiredSymbols.forEach { sym ->
            assertTrue("Missing symbol $sym", allNormalAndShiftedChars.contains(sym))
        }

        // 3. Numbers (0-9)
        ('0'..'9').forEach { digit ->
            assertTrue("Missing digit $digit", ids.contains(digit.toString()))
        }

        // 4. Modifier and system keys
        val presentMods = keys.mapNotNull { it.modifierKey }.toSet()
        ModifierKey.entries.forEach { mod ->
            assertTrue("Missing modifier $mod", presentMods.contains(mod))
        }

        // 5. F1 - F12
        (1..12).forEach { n ->
            assertTrue("Missing F$n", ids.contains("f$n"))
        }

        // 6. Backspace, Enter, 4 Arrows
        listOf("backspace", "enter", "arrow_up", "arrow_down", "arrow_left", "arrow_right").forEach {
            assertTrue("Missing key $it", ids.contains(it))
        }

        // 7. Spacebar & X+key combo trigger
        assertTrue("Missing spacebar", ids.contains("space"))
        assertTrue("Missing X+key combo trigger", ids.contains("x_plus_key"))
    }

    @Test
    fun pcKeyboardAlwaysKeepsNumberRowEvenWhenNumberToggleIsOff() {
        val rows = LaptopKeyboardLayout.buildRows(
            numRowEnabled = false,
            fnActive = false,
            symOverlayActive = false,
            arrangement = KeyboardArrangement.PC_QWERTY
        )
        val ids = rows.flatten().map { it.id }.toSet()

        assertTrue(ids.contains("backspace"))
        assertFalse(ids.contains("sym_toggle"))
        ('0'..'9').forEach { digit ->
            assertTrue("PC layout should keep digit $digit", ids.contains(digit.toString()))
        }
    }

    @Test
    fun disablingPcFKeyRowRemovesF1ThroughF12AndKeepsEscOnFirstRow() {
        val rows = LaptopKeyboardLayout.buildRows(
            numRowEnabled = true,
            fnActive = false,
            symOverlayActive = false,
            arrangement = KeyboardArrangement.PC_QWERTY,
            pcFKeyRowEnabled = false
        )
        assertEquals(5, rows.size)
        val firstRowIds = rows.first().map { it.id }
        val allIds = rows.flatten().map { it.id }.toSet()

        assertEquals("esc", firstRowIds.first())
        assertTrue(firstRowIds.contains("1"))
        assertTrue(firstRowIds.contains("0"))
        assertTrue(firstRowIds.contains("backspace"))
        (1..12).forEach { n ->
            assertFalse("F$n should be omitted when F-key row is disabled", allIds.contains("f$n"))
        }
    }

    @Test
    fun mobileNumberRowToggleControlsTopDigitsWhileKeepingBackspaceAndSymbolToggle() {
        val withNumbers = LaptopKeyboardLayout.buildRows(
            numRowEnabled = true,
            fnActive = false,
            symOverlayActive = false,
            arrangement = KeyboardArrangement.MOBILE_QWERTY,
            mobilePage = MobileKeyboardPage.LETTERS
        )
        val withoutNumbers = LaptopKeyboardLayout.buildRows(
            numRowEnabled = false,
            fnActive = false,
            symOverlayActive = false,
            arrangement = KeyboardArrangement.MOBILE_QWERTY,
            mobilePage = MobileKeyboardPage.LETTERS
        )

        assertEquals(5, withNumbers.size)
        assertEquals(4, withoutNumbers.size)
        val noNumMap = withoutNumbers.flatten().associateBy { it.id }
        assertFalse(noNumMap.containsKey("1"))
        assertTrue(noNumMap.containsKey("backspace"))
        assertTrue(noNumMap.containsKey("mobile_sym_toggle"))

        // When number row is disabled on Mobile QWERTY, Q..P carry 1..0 on long press
        val expectedDigits = mapOf(
            "q" to "1", "w" to "2", "e" to "3", "r" to "4", "t" to "5",
            "y" to "6", "u" to "7", "i" to "8", "o" to "9", "p" to "0"
        )
        expectedDigits.forEach { (letter, digit) ->
            assertEquals(digit, noNumMap.getValue(letter).longPressChar)
        }

        // When number row is enabled on Mobile QWERTY, Q..P do not show merged long-press digits
        val withNumMap = withNumbers.flatten().associateBy { it.id }
        expectedDigits.keys.forEach { letter ->
            assertNull(withNumMap.getValue(letter).longPressChar)
        }
    }

    @Test
    fun mobileNumberPadProvidesDigitsAndNumericSymbolsOnly() {
        val numPadIds = LaptopKeyboardLayout.buildRows(
            numRowEnabled = true,
            fnActive = false,
            symOverlayActive = false,
            arrangement = KeyboardArrangement.MOBILE_QWERTY,
            mobilePage = MobileKeyboardPage.NUMBER_PAD
        ).flatten().map { it.id }.toSet()

        ('0'..'9').forEach { digit ->
            assertTrue("Number pad should contain $digit", numPadIds.contains("numpad_$digit"))
        }
        listOf(
            "numpad_plus", "numpad_minus", "numpad_star", "numpad_slash",
            "numpad_hash", "numpad_comma", "numpad_dot", "backspace", "space", "enter"
        ).forEach { id ->
            assertTrue("Number pad missing $id", numPadIds.contains(id))
        }
        assertFalse(numPadIds.contains("q"))
        assertFalse(numPadIds.contains("a"))
        assertFalse(numPadIds.contains("emoji_toggle"))

        // Single-character mobile keys (digits, numpad, mobile symbols) must not duplicate primaryLabel in shiftLabel
        val mobileLettersWithNumbers = LaptopKeyboardLayout.buildRows(
            numRowEnabled = true,
            fnActive = false,
            symOverlayActive = false,
            arrangement = KeyboardArrangement.MOBILE_QWERTY,
            mobilePage = MobileKeyboardPage.LETTERS
        ).flatten()
        val mobileNumPadKeys = LaptopKeyboardLayout.buildRows(
            numRowEnabled = true,
            fnActive = false,
            symOverlayActive = false,
            arrangement = KeyboardArrangement.MOBILE_QWERTY,
            mobilePage = MobileKeyboardPage.NUMBER_PAD
        ).flatten()
        (mobileLettersWithNumbers + mobileNumPadKeys).forEach { key ->
            assertFalse(
                "Key ${key.id} should not duplicate primaryLabel '${key.primaryLabel}' in shiftLabel",
                key.shiftLabel == key.primaryLabel
            )
        }
    }

    @Test
    fun reassigningAndDisablingIndividualFKeyFunctionsWorks() {
        val customMap = FnKeyAction.defaultMap().toMutableMap().apply {
            this[1] = FnKeyAction.HOME
            this[5] = FnKeyAction.NONE
        }
        val row0 = LaptopKeyboardLayout.buildRows(
            numRowEnabled = true,
            fnActive = false,
            symOverlayActive = false,
            fKeyFunctionsEnabled = true,
            fKeyAssignments = customMap
        ).first().associateBy { it.id }

        val f1 = row0.getValue("f1")
        assertEquals("Home", f1.fnLabel)
        assertEquals(KeyEvent.KEYCODE_MOVE_HOME, f1.fnKeyCode)

        val f5 = row0.getValue("f5")
        assertNull(f5.fnLabel)
        assertNull(f5.fnKeyCode)
        assertEquals(KeyEvent.KEYCODE_F5, f5.keyCode)
    }

    @Test
    fun disablingAllFKeyFunctionsMakesF1ThroughF12RegularKeys() {
        val row0 = LaptopKeyboardLayout.buildRows(
            numRowEnabled = true,
            fnActive = true,
            symOverlayActive = false,
            fKeyFunctionsEnabled = false
        ).first().associateBy { it.id }

        (1..12).forEach { n ->
            val key = row0.getValue("f$n")
            assertEquals("F$n", key.primaryLabel)
            assertNull(key.fnLabel)
            assertNull(key.fnKeyCode)
        }
    }

    @Test
    fun mobileQwertyArrangementProvidesGboardStyleRowsEmojiAndSymbolsWithoutFKeys() {
        val letterIds = LaptopKeyboardLayout.buildRows(
            numRowEnabled = false,
            fnActive = false,
            symOverlayActive = false,
            arrangement = KeyboardArrangement.MOBILE_QWERTY,
            mobilePage = MobileKeyboardPage.LETTERS
        ).flatten().map { it.id }.toSet()

        ('a'..'z').forEach { ch ->
            assertTrue("Missing mobile letter $ch", letterIds.contains(ch.toString()))
        }
        assertTrue(letterIds.contains("lshift"))
        assertTrue(letterIds.contains("backspace"))
        assertTrue(letterIds.contains("mobile_sym_toggle"))
        assertTrue(letterIds.contains("mobile_mod_toggle"))
        assertTrue(letterIds.contains("emoji_toggle"))
        assertTrue(letterIds.contains("space"))
        assertTrue(letterIds.contains("enter"))
        assertFalse(letterIds.contains("f1"))
        assertFalse(letterIds.contains("lctrl"))
        assertFalse(letterIds.contains("win"))

        val sym1Rows = LaptopKeyboardLayout.buildRows(
            numRowEnabled = true,
            fnActive = false,
            symOverlayActive = false,
            arrangement = KeyboardArrangement.MOBILE_QWERTY,
            mobilePage = MobileKeyboardPage.SYMBOLS_1
        ).flatten()
        val sym1Map = sym1Rows.associateBy { it.id }
        assertTrue(sym1Map.containsKey("1"))
        assertTrue(sym1Map.containsKey("sym_at"))
        assertTrue(sym1Map.containsKey("mobile_sym_more"))
        assertTrue(sym1Map.containsKey("mobile_mod_toggle"))
        assertTrue(sym1Map.getValue("mobile_sym_toggle").isNavigationKey)
        assertTrue(sym1Map.getValue("mobile_sym_more").isNavigationKey)
        assertTrue(sym1Map.getValue("mobile_mod_toggle").isNavigationKey)
        assertFalse(sym1Map.getValue("1").isNavigationKey)

        val sym2Rows = LaptopKeyboardLayout.buildRows(
            numRowEnabled = true,
            fnActive = false,
            symOverlayActive = false,
            arrangement = KeyboardArrangement.MOBILE_QWERTY,
            mobilePage = MobileKeyboardPage.SYMBOLS_2
        ).flatten()
        val sym2Map = sym2Rows.associateBy { it.id }
        assertTrue(sym2Map.containsKey("sym_euro"))
        assertTrue(sym2Map.containsKey("mobile_sym_more"))
        assertTrue(sym2Map.getValue("mobile_sym_more").isNavigationKey)
        assertTrue(sym2Map.getValue("mobile_sym_toggle").isNavigationKey)
    }

    @Test
    fun mobileModPageProvidesSpecialKeysFKeysXKeyInsteadOfSpaceAndNavigationOnlyControls() {
        val customFKeys = FnKeyAction.defaultMap().toMutableMap().apply {
            this[2] = FnKeyAction.MUTE
            this[4] = FnKeyAction.NONE
        }
        val modKeys = LaptopKeyboardLayout.buildRows(
            numRowEnabled = true,
            fnActive = false,
            symOverlayActive = false,
            fKeyFunctionsEnabled = true,
            fKeyAssignments = customFKeys,
            arrangement = KeyboardArrangement.MOBILE_QWERTY,
            mobilePage = MobileKeyboardPage.MOD
        ).flatten()
        val modMap = modKeys.associateBy { it.id }

        // Required modifiers & special editing keys
        listOf(
            "lshift", "lctrl", "win", "lalt", "tab", "esc", "fn",
            "del", "pgup", "pgdn", "end", "backspace", "enter"
        ).forEach { id ->
            assertTrue("Missing MOD key $id", modMap.containsKey(id))
        }
        (1..12).forEach { n ->
            assertTrue("Missing MOD F$n", modMap.containsKey("f$n"))
        }
        assertEquals("Mute", modMap.getValue("f2").fnLabel)
        assertNull(modMap.getValue("f4").fnLabel)

        // X+key substitutes Space on the MOD page
        assertTrue(modMap.containsKey("x_plus_key"))
        assertEquals(KeyCategory.COMBO_TRIGGER, modMap.getValue("x_plus_key").category)
        assertFalse(modMap.containsKey("space"))

        // Navigation keys exist and are strictly navigation-only (no modifierKey, no X+key eligibility)
        val abcKey = modMap.getValue("mobile_sym_toggle")
        val symKey = modMap.getValue("mobile_nav_symbols")
        assertEquals("ABC", abcKey.primaryLabel)
        assertEquals("?123", symKey.primaryLabel)
        assertTrue(abcKey.isNavigationKey)
        assertTrue(symKey.isNavigationKey)
        assertNull(abcKey.modifierKey)
        assertNull(symKey.modifierKey)
    }
}
