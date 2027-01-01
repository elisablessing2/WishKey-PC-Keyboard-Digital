package com.laptopkeyboard.ime.ui

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.indication
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.displayCutout
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.mandatorySystemGestures
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.union
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.Font
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.laptopkeyboard.ime.R
import com.laptopkeyboard.ime.model.KeyCategory
import com.laptopkeyboard.ime.model.KeyClickEffect
import com.laptopkeyboard.ime.model.KeySpec
import com.laptopkeyboard.ime.model.KeyboardArrangement
import com.laptopkeyboard.ime.model.LaptopKeyboardLayout
import com.laptopkeyboard.ime.model.MetaKeyStyle
import com.laptopkeyboard.ime.model.MobileKeyboardPage
import com.laptopkeyboard.ime.model.ModifierKey
import com.laptopkeyboard.ime.model.StickyState
import com.laptopkeyboard.ime.model.XKeyMode
import com.laptopkeyboard.ime.settings.KeyboardFont
import com.laptopkeyboard.ime.settings.KeyboardSettings
import com.laptopkeyboard.ime.settings.ResolvedKeyboardPalette
import com.laptopkeyboard.ime.settings.ThemeColorUtils

fun resolveComposeFontFamily(font: KeyboardFont): FontFamily {
    val resId = font.fontResId
    if (resId != null) {
        return FontFamily(
            Font(resId, weight = FontWeight.Normal),
            Font(resId, weight = FontWeight.Medium),
            Font(resId, weight = FontWeight.SemiBold),
            Font(resId, weight = FontWeight.Bold)
        )
    }
    return when (font) {
        KeyboardFont.MONOSPACE -> FontFamily.Monospace
        else -> FontFamily.SansSerif
    }
}

@Composable
fun LaptopKeyboardPanel(
    settings: KeyboardSettings,
    modifierStates: Map<ModifierKey, StickyState>,
    xKeyMode: XKeyMode = XKeyMode.IDLE,
    xKeyQueuedLabels: List<String> = emptyList(),
    symOverlayActive: Boolean,
    mobilePage: MobileKeyboardPage = MobileKeyboardPage.LETTERS,
    emojiPickerActive: Boolean = false,
    onKeyPress: (KeySpec) -> Unit,
    onKeyRepeat: (KeySpec) -> Unit = onKeyPress,
    onKeyLongPress: (KeySpec) -> Unit,
    onEmojiSelected: (String) -> Unit = {},
    onEmojiBackspace: () -> Unit = {},
    onEmojiBackspaceRepeat: () -> Unit = onEmojiBackspace,
    onCloseEmojiPicker: () -> Unit = {},
    onClearModifiers: () -> Unit,
    onOpenSettings: () -> Unit,
    onSwitchKeyboard: () -> Unit,
    modifier: Modifier = Modifier,
    overrideHeightDp: Dp? = null,
    applySystemNavigationBarInset: Boolean = false
) {
    val palette = remember(settings) { ThemeColorUtils.resolvePalette(settings) }
    val heightPercent = ThemeColorUtils.clampHeightPercent(settings.keyboardHeightPercent)
    val screenHeightDp = LocalConfiguration.current.screenHeightDp
    val targetBoardHeight = overrideHeightDp ?: (screenHeightDp * (heightPercent / 100f)).dp
    val fontSizeSp = ThemeColorUtils.clampFontSizeSp(settings.keyFontSizeSp)
    val cornerRadiusDp = ThemeColorUtils.clampCornerRadiusDp(settings.keyCornerRadiusDp).dp
    val keyFontFamily = remember(settings.keyFont) { resolveComposeFontFamily(settings.keyFont) }
    val isMobileMode = settings.keyboardArrangement == KeyboardArrangement.MOBILE_QWERTY

    val shiftActive = isActive(modifierStates[ModifierKey.SHIFT]) ||
        xKeyQueuedLabels.any { it.equals("Shift", ignoreCase = true) }
    val capsActive = !isMobileMode && (isActive(modifierStates[ModifierKey.CAPS_LOCK]) ||
        xKeyQueuedLabels.any { it.equals("Caps", ignoreCase = true) })
    val fnActive = isActive(modifierStates[ModifierKey.FN]) ||
        xKeyQueuedLabels.any { it.equals("Fn", ignoreCase = true) }

    val rows = remember(
        settings.numRowEnabled,
        settings.pcFKeyRowEnabled,
        fnActive,
        symOverlayActive,
        settings.fKeyFunctionsEnabled,
        settings.fKeyAssignments,
        settings.keyboardArrangement,
        mobilePage
    ) {
        LaptopKeyboardLayout.buildRows(
            numRowEnabled = settings.numRowEnabled,
            fnActive = fnActive,
            symOverlayActive = symOverlayActive,
            fKeyFunctionsEnabled = settings.fKeyFunctionsEnabled,
            fKeyAssignments = settings.fKeyAssignments,
            arrangement = settings.keyboardArrangement,
            mobilePage = mobilePage,
            pcFKeyRowEnabled = settings.pcFKeyRowEnabled
        )
    }

    val outerModifier = modifier
        .fillMaxWidth()
        .background(palette.boardBackground)
        .then(
            if (applySystemNavigationBarInset) {
                Modifier
                    .windowInsetsPadding(
                        WindowInsets.navigationBars
                            .union(WindowInsets.mandatorySystemGestures)
                            .union(WindowInsets.displayCutout)
                            .only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal)
                    )
                    .padding(bottom = 6.dp)
            } else {
                Modifier
            }
        )

    Column(modifier = outerModifier) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .height(targetBoardHeight)
                .padding(horizontal = 4.dp, vertical = 4.dp),
            verticalArrangement = Arrangement.spacedBy(if (isMobileMode) 5.dp else 3.dp)
        ) {
            TopStatusStrip(
                arrangement = settings.keyboardArrangement,
                mobilePage = mobilePage,
                palette = palette,
                cornerRadiusDp = cornerRadiusDp,
                modifierStates = modifierStates,
                xKeyMode = xKeyMode,
                xKeyQueuedLabels = xKeyQueuedLabels,
                onClearModifiers = onClearModifiers,
                onSwitchKeyboard = onSwitchKeyboard,
                onOpenSettings = onOpenSettings
            )

            if (isMobileMode && emojiPickerActive) {
                MobileEmojiKeyboardPanel(
                    palette = palette,
                    cornerRadiusDp = cornerRadiusDp,
                    fontSizeSp = fontSizeSp,
                    repeatEnabled = ThemeColorUtils.isRepeatEnabledForKeyId(settings, "backspace"),
                    repeatInitialDelayMs = settings.repeatInitialDelayMs,
                    repeatIntervalMs = settings.repeatIntervalMs,
                    onEmojiSelected = onEmojiSelected,
                    onBackspace = onEmojiBackspace,
                    onBackspaceRepeat = onEmojiBackspaceRepeat,
                    onBackToLetters = onCloseEmojiPicker,
                    modifier = Modifier.weight(1f)
                )
            } else {
                rows.forEachIndexed { rowIndex, rowKeys ->
                    val rowWeight = if (!isMobileMode && settings.pcFKeyRowEnabled && rowIndex == 0) 0.75f else 1f
                    val centerMobileAsdf = isMobileMode &&
                        mobilePage == MobileKeyboardPage.LETTERS &&
                        rowKeys.size == 9 &&
                        rowKeys.firstOrNull()?.id == "a"

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .weight(rowWeight),
                        horizontalArrangement = Arrangement.spacedBy(if (isMobileMode) 4.dp else 3.dp)
                    ) {
                        if (centerMobileAsdf) {
                            Spacer(modifier = Modifier.weight(0.5f))
                        }
                        rowKeys.forEach { key ->
                            val stickyState = when {
                                key.category == KeyCategory.COMBO_TRIGGER -> when (xKeyMode) {
                                    XKeyMode.IDLE -> StickyState.IDLE
                                    XKeyMode.WAIT_NEXT_KEY, XKeyMode.PAIR_ARMED -> StickyState.STICKY_ARMED
                                    XKeyMode.LOCKED_COLLECTING -> StickyState.LOCKED
                                }
                                key.modifierKey != null -> modifierStates[key.modifierKey] ?: StickyState.IDLE
                                else -> StickyState.IDLE
                            }

                            KeyboardKeyButton(
                                key = key,
                                arrangement = settings.keyboardArrangement,
                                metaKeyStyle = settings.metaKeyStyle,
                                customMetaLabel = settings.customMetaLabel,
                                keyClickEffect = settings.keyClickEffect,
                                palette = palette,
                                stickyState = stickyState,
                                xKeyMode = xKeyMode,
                                xKeyCount = xKeyQueuedLabels.size,
                                shiftActive = shiftActive,
                                capsActive = capsActive,
                                fnActive = fnActive,
                                universalFontSizeSp = fontSizeSp,
                                keyFontFamily = keyFontFamily,
                                cornerRadiusDp = cornerRadiusDp,
                                repeatEnabled = ThemeColorUtils.isRepeatEnabledForKeyId(settings, key.id),
                                repeatInitialDelayMs = settings.repeatInitialDelayMs,
                                repeatIntervalMs = settings.repeatIntervalMs,
                                modifier = Modifier
                                    .weight(key.weight)
                                    .fillMaxHeight(),
                                onClick = { onKeyPress(key) },
                                onRepeat = { onKeyRepeat(key) },
                                onLongClick = { onKeyLongPress(key) }
                            )
                        }
                        if (centerMobileAsdf) {
                            Spacer(modifier = Modifier.weight(0.5f))
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun TopStatusStrip(
    arrangement: KeyboardArrangement,
    mobilePage: MobileKeyboardPage,
    palette: ResolvedKeyboardPalette,
    cornerRadiusDp: Dp,
    modifierStates: Map<ModifierKey, StickyState>,
    xKeyMode: XKeyMode,
    xKeyQueuedLabels: List<String>,
    onClearModifiers: () -> Unit,
    onSwitchKeyboard: () -> Unit,
    onOpenSettings: () -> Unit
) {
    val isMobileMode = arrangement == KeyboardArrangement.MOBILE_QWERTY
    val activeMods = modifierStates.entries.filter {
        it.value != StickyState.IDLE
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 2.dp, vertical = 1.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            if (xKeyMode != XKeyMode.IDLE) {
                val comboText = when (xKeyMode) {
                    XKeyMode.WAIT_NEXT_KEY -> if (xKeyQueuedLabels.isEmpty()) {
                        "X+key ON: Pick key 1 (Tap X+key = Off)"
                    } else {
                        "X+key (${xKeyQueuedLabels.size}/5): ${qLabelsOrPlaceholder(xKeyQueuedLabels)} (Tap X+key = Off)"
                    }
                    XKeyMode.PAIR_ARMED ->
                        "STICKY (${xKeyQueuedLabels.size}/5): ${xKeyQueuedLabels.joinToString("+")} + next"
                    XKeyMode.LOCKED_COLLECTING ->
                        "X+LOCK (${xKeyQueuedLabels.size}/5): ${xKeyQueuedLabels.joinToString("+").ifEmpty { "tap keys" }} · tap X+key to send"
                    XKeyMode.IDLE -> ""
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(
                            if (xKeyMode == XKeyMode.LOCKED_COLLECTING) palette.lockedSurface else palette.stickyArmedSurface
                        )
                        .border(
                            1.dp,
                            if (xKeyMode == XKeyMode.LOCKED_COLLECTING) palette.lockedBorder else palette.stickyArmedBorder,
                            RoundedCornerShape(4.dp)
                        )
                        .clickable(onClick = onClearModifiers)
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = comboText,
                        color = if (xKeyMode == XKeyMode.LOCKED_COLLECTING) palette.lockedText else palette.stickyArmedText,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
            } else if (activeMods.isEmpty()) {
                Text(
                    text = if (isMobileMode) {
                        when (mobilePage) {
                            MobileKeyboardPage.NUMBER_PAD ->
                                "Mobile Number Pad · Strict Numeric Input (0–9)"
                            MobileKeyboardPage.MOD ->
                                "Mobile MOD · Shift/Ctrl/Win/Alt/Tab/Esc/Fn · F1–F12 · X+key"
                            else ->
                                "Mobile QWERTY · 2x Shift = Lock · ☺ Emoji · ?123 · MOD"
                        }
                    } else {
                        "X+key: Click = On/Off · Pair up to 5 · Long = Lock"
                    },
                    color = palette.stripText.copy(alpha = 0.78f),
                    fontSize = 9.5.sp,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            activeMods.forEach { (mod, state) ->
                val label = if (state == StickyState.LOCKED) {
                    if (!isMobileMode && mod == ModifierKey.SHIFT) "SHIFT HOLD (Select)" else "${mod.displayName} LOCK"
                } else {
                    "${mod.displayName} 1x"
                }
                Box(
                    modifier = Modifier
                        .clip(RoundedCornerShape(4.dp))
                        .background(
                            if (state == StickyState.LOCKED) palette.lockedSurface else palette.stickyArmedSurface
                        )
                        .border(
                            1.dp,
                            if (state == StickyState.LOCKED) palette.lockedBorder else palette.stickyArmedBorder,
                            RoundedCornerShape(4.dp)
                        )
                        .clickable(onClick = onClearModifiers)
                        .padding(horizontal = 6.dp, vertical = 2.dp)
                ) {
                    Text(
                        text = label,
                        color = if (state == StickyState.LOCKED) palette.lockedText else palette.stickyArmedText,
                        fontSize = 9.sp,
                        fontWeight = FontWeight.Bold
                    )
                }
            }
        }

        Row(
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            StripButton(
                label = "IME",
                palette = palette,
                cornerRadiusDp = cornerRadiusDp,
                onClick = onSwitchKeyboard
            )
            StripButton(
                label = "⚙ Settings",
                palette = palette,
                cornerRadiusDp = cornerRadiusDp,
                onClick = onOpenSettings
            )
        }
    }
}

@Composable
private fun StripButton(
    label: String,
    palette: ResolvedKeyboardPalette,
    cornerRadiusDp: Dp,
    onClick: () -> Unit
) {
    val pillShape = RoundedCornerShape(cornerRadiusDp.coerceAtMost(8.dp))
    Box(
        modifier = Modifier
            .clip(pillShape)
            .background(palette.functionalKeySurface)
            .border(1.dp, palette.keyBorder, pillShape)
            .clickable(onClick = onClick)
            .padding(horizontal = 8.dp, vertical = 3.dp)
    ) {
        Text(
            text = label,
            color = palette.functionalTextPrimary,
            fontSize = 10.sp,
            fontWeight = FontWeight.Medium
        )
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun KeyboardKeyButton(
    key: KeySpec,
    arrangement: KeyboardArrangement,
    metaKeyStyle: MetaKeyStyle,
    customMetaLabel: String,
    keyClickEffect: KeyClickEffect,
    palette: ResolvedKeyboardPalette,
    stickyState: StickyState,
    xKeyMode: XKeyMode,
    xKeyCount: Int,
    shiftActive: Boolean,
    capsActive: Boolean,
    fnActive: Boolean,
    universalFontSizeSp: Int,
    keyFontFamily: FontFamily,
    cornerRadiusDp: Dp,
    repeatEnabled: Boolean,
    repeatInitialDelayMs: Int,
    repeatIntervalMs: Int,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    onRepeat: () -> Unit,
    onLongClick: () -> Unit
) {
    val isCharKey = ThemeColorUtils.isCharacterKey(key.category)
    val interactionSource = remember { MutableInteractionSource() }
    var isPressed by remember { mutableStateOf(false) }

    LaunchedEffect(interactionSource) {
        var minHoldUntilMs = 0L
        var releaseJob: kotlinx.coroutines.Job? = null
        interactionSource.interactions.collect { interaction ->
            when (interaction) {
                is PressInteraction.Press -> {
                    releaseJob?.cancel()
                    isPressed = true
                    minHoldUntilMs = System.currentTimeMillis() + 130L
                }
                is PressInteraction.Release, is PressInteraction.Cancel -> {
                    val remaining = (minHoldUntilMs - System.currentTimeMillis()).coerceAtLeast(0L)
                    releaseJob?.cancel()
                    releaseJob = launch {
                        if (remaining > 0L) delay(remaining)
                        isPressed = false
                    }
                }
            }
        }
    }

    val baseContainerColor = when (stickyState) {
        StickyState.STICKY_ARMED -> palette.stickyArmedSurface
        StickyState.LOCKED -> palette.lockedSurface
        StickyState.IDLE -> if (isCharKey) palette.characterKeySurface else palette.functionalKeySurface
    }

    val targetContainerColor = if (isPressed && keyClickEffect != KeyClickEffect.NONE) {
        when (keyClickEffect) {
            KeyClickEffect.PRESS_DARKEN -> lerp(baseContainerColor, Color.Black, 0.26f)
            KeyClickEffect.SOFT_SINK_DARKEN -> lerp(baseContainerColor, Color.Black, 0.36f)
            KeyClickEffect.LIFT_DARKEN -> lerp(baseContainerColor, Color.Black, 0.22f)
            KeyClickEffect.SHADE_DARK_ONLY -> lerp(baseContainerColor, Color.Black, 0.32f)
            KeyClickEffect.BOUNCE_GLOW -> lerp(baseContainerColor, palette.accent, 0.48f)
            KeyClickEffect.RIPPLE_ONLY -> lerp(baseContainerColor, palette.accent, 0.24f)
            KeyClickEffect.NONE -> baseContainerColor
        }
    } else {
        baseContainerColor
    }

    val containerColor by animateColorAsState(
        targetValue = targetContainerColor,
        animationSpec = tween(durationMillis = 90),
        label = "keyBgColor"
    )

    val targetScale = if (isPressed) {
        when (keyClickEffect) {
            KeyClickEffect.PRESS_DARKEN -> 0.92f
            KeyClickEffect.SOFT_SINK_DARKEN -> 0.94f
            KeyClickEffect.BOUNCE_GLOW -> 0.90f
            KeyClickEffect.LIFT_DARKEN,
            KeyClickEffect.SHADE_DARK_ONLY,
            KeyClickEffect.RIPPLE_ONLY,
            KeyClickEffect.NONE -> 1f
        }
    } else {
        1f
    }

    val targetOffsetY = if (isPressed) {
        when (keyClickEffect) {
            KeyClickEffect.PRESS_DARKEN -> 2.5f
            KeyClickEffect.SOFT_SINK_DARKEN -> 3.5f
            KeyClickEffect.LIFT_DARKEN -> -4.5f
            KeyClickEffect.SHADE_DARK_ONLY,
            KeyClickEffect.BOUNCE_GLOW,
            KeyClickEffect.RIPPLE_ONLY,
            KeyClickEffect.NONE -> 0f
        }
    } else {
        0f
    }

    val animatedScale by animateFloatAsState(
        targetValue = targetScale,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessHigh
        ),
        label = "keyScale"
    )
    val animatedLiftDp by animateFloatAsState(
        targetValue = targetOffsetY,
        animationSpec = spring(
            dampingRatio = Spring.DampingRatioMediumBouncy,
            stiffness = Spring.StiffnessHigh
        ),
        label = "keyLift"
    )

    val borderColor = when {
        isPressed && keyClickEffect.hasHighlight -> palette.accent
        stickyState == StickyState.STICKY_ARMED -> palette.stickyArmedBorder
        stickyState == StickyState.LOCKED -> palette.lockedBorder
        key.category == KeyCategory.COMBO_TRIGGER -> palette.accent.copy(alpha = 0.72f)
        else -> palette.keyBorder
    }

    val borderWidth = if (stickyState != StickyState.IDLE || (isPressed && keyClickEffect.hasHighlight)) {
        1.8.dp
    } else {
        0.8.dp
    }
    val shape = RoundedCornerShape(cornerRadiusDp)

    val displayText = when {
        key.category == KeyCategory.COMBO_TRIGGER -> when (xKeyMode) {
            XKeyMode.IDLE -> "X+key"
            XKeyMode.WAIT_NEXT_KEY -> if (xKeyCount == 0) "X+?" else "X+$xKeyCount+?"
            XKeyMode.PAIR_ARMED -> "X+$xKeyCount"
            XKeyMode.LOCKED_COLLECTING -> "Send($xKeyCount)"
        }
        key.modifierKey == ModifierKey.WIN -> when (metaKeyStyle) {
            MetaKeyStyle.CUSTOM_WORD -> ThemeColorUtils.sanitizeMetaCustomLabel(customMetaLabel)
            else -> "Win"
        }
        else -> resolvePrimaryDisplay(
            key = key,
            shiftActive = shiftActive,
            capsActive = capsActive,
            fnActive = fnActive
        )
    }

    val subLegend = if (key.category == KeyCategory.COMBO_TRIGGER) {
        when (xKeyMode) {
            XKeyMode.LOCKED_COLLECTING -> "LOCK"
            XKeyMode.IDLE -> null
            else -> "$xKeyCount/5"
        }
    } else {
        resolveSubLegend(key = key, shiftActive = shiftActive, fnActive = fnActive)
    }

    val mainFontSize = universalFontSizeSp.sp
    val subFontSize = (universalFontSizeSp * 0.54f).coerceAtLeast(7f).sp
    val iconSizeDp = (universalFontSizeSp + 4).coerceIn(13, 26).dp

    val contentColor = when (stickyState) {
        StickyState.LOCKED -> palette.lockedText
        StickyState.STICKY_ARMED -> palette.stickyArmedText
        StickyState.IDLE -> if (isCharKey) palette.characterTextPrimary else palette.functionalTextPrimary
    }

    val subContentColor = when (stickyState) {
        StickyState.LOCKED -> palette.lockedText.copy(alpha = 0.85f)
        StickyState.STICKY_ARMED -> palette.stickyArmedText.copy(alpha = 0.85f)
        StickyState.IDLE -> if (isCharKey) palette.characterTextSecondary else palette.functionalTextSecondary
    }

    val clickIndication = if (keyClickEffect.hasHighlight) {
        ripple(bounded = true, color = palette.accent)
    } else {
        null
    }

    val coroutineScope = rememberCoroutineScope()
    val currentOnClick by rememberUpdatedState(onClick)
    val currentOnRepeat by rememberUpdatedState(onRepeat)

    val effectModifier = modifier
        .offset(y = animatedLiftDp.dp)
        .scale(animatedScale)
        .clip(shape)

    val interactionModifier = if (repeatEnabled) {
        effectModifier
            .pointerInput(key.id, repeatEnabled, repeatInitialDelayMs, repeatIntervalMs) {
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val press = PressInteraction.Press(down.position)
                    interactionSource.tryEmit(press)
                    currentOnClick()
                    val repeatJob = coroutineScope.launch {
                        delay(repeatInitialDelayMs.toLong())
                        while (true) {
                            currentOnRepeat()
                            delay(repeatIntervalMs.toLong())
                        }
                    }
                    val up = waitForUpOrCancellation()
                    repeatJob.cancel()
                    if (up != null) {
                        interactionSource.tryEmit(PressInteraction.Release(press))
                    } else {
                        interactionSource.tryEmit(PressInteraction.Cancel(press))
                    }
                }
            }
    } else {
        effectModifier
            .combinedClickable(
                interactionSource = interactionSource,
                indication = null,
                onClick = onClick,
                onLongClick = if (
                    key.modifierKey != null ||
                    key.category == KeyCategory.COMBO_TRIGGER ||
                    key.longPressChar != null
                ) onLongClick else null
            )
    }

    Surface(
        modifier = interactionModifier,
        shape = shape,
        color = containerColor,
        border = BorderStroke(borderWidth, borderColor),
        shadowElevation = if (isPressed && keyClickEffect == KeyClickEffect.LIFT_DARKEN) 5.dp else 0.dp
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .indication(interactionSource = interactionSource, indication = clickIndication)
                .padding(horizontal = 2.dp, vertical = 2.dp)
        ) {
            if (stickyState != StickyState.IDLE) {
                Box(
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(2.dp)
                        .size(5.dp)
                        .clip(CircleShape)
                        .background(
                            if (stickyState == StickyState.LOCKED) palette.lockedText else palette.accent
                        )
                )
            }

            if (subLegend != null) {
                Text(
                    text = subLegend,
                    color = subContentColor,
                    fontSize = subFontSize,
                    fontFamily = keyFontFamily,
                    maxLines = 1,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(end = 2.dp)
                )
            }

            val isMobileShiftArrow = arrangement == KeyboardArrangement.MOBILE_QWERTY &&
                key.modifierKey == ModifierKey.SHIFT &&
                key.primaryLabel == "⇧"
            val metaDrawableRes = if (key.modifierKey == ModifierKey.WIN) {
                when (metaKeyStyle) {
                    MetaKeyStyle.WINDOWS_LOGO -> R.drawable.ic_meta_windows
                    MetaKeyStyle.COMMAND_LOGO -> R.drawable.ic_meta_command
                    MetaKeyStyle.DIAMOND_LOGO -> R.drawable.ic_meta_diamond
                    MetaKeyStyle.WIN_WORD, MetaKeyStyle.CUSTOM_WORD -> null
                }
            } else {
                null
            }

            when {
                isMobileShiftArrow -> {
                    Column(
                        modifier = Modifier.align(Alignment.Center),
                        horizontalAlignment = Alignment.CenterHorizontally,
                        verticalArrangement = Arrangement.spacedBy(1.dp)
                    ) {
                        Image(
                            painter = painterResource(id = R.drawable.ic_shift_outline),
                            contentDescription = "Shift",
                            colorFilter = ColorFilter.tint(contentColor),
                            modifier = Modifier.size(iconSizeDp)
                        )
                        if (stickyState == StickyState.LOCKED) {
                            Box(
                                modifier = Modifier
                                    .width(iconSizeDp * 0.72f)
                                    .height(2.dp)
                                    .clip(RoundedCornerShape(1.dp))
                                    .background(contentColor)
                            )
                        }
                    }
                }
                metaDrawableRes != null -> {
                    Image(
                        painter = painterResource(id = metaDrawableRes),
                        contentDescription = metaKeyStyle.title,
                        colorFilter = ColorFilter.tint(contentColor),
                        modifier = Modifier
                            .align(Alignment.Center)
                            .size(iconSizeDp)
                    )
                }
                else -> {
                    Text(
                        text = displayText,
                        color = contentColor,
                        fontSize = mainFontSize,
                        fontFamily = keyFontFamily,
                        fontWeight = if (!isCharKey || stickyState != StickyState.IDLE) {
                            FontWeight.SemiBold
                        } else {
                            FontWeight.Medium
                        },
                        maxLines = 1,
                        softWrap = false,
                        overflow = TextOverflow.Clip,
                        modifier = Modifier
                            .align(Alignment.Center)
                            .padding(top = if (subLegend != null && key.category == KeyCategory.FUNCTION) 5.dp else 0.dp)
                    )
                }
            }
        }
    }
}

private fun resolvePrimaryDisplay(
    key: KeySpec,
    shiftActive: Boolean,
    capsActive: Boolean,
    fnActive: Boolean
): String {
    if (fnActive && key.fnLabel != null) {
        return key.fnLabel
    }
    return when (key.category) {
        KeyCategory.ALPHA -> {
            if (shiftActive xor capsActive) key.shiftLabel ?: key.primaryLabel.uppercase()
            else key.primaryLabel
        }
        KeyCategory.NUMBER, KeyCategory.SYMBOL -> {
            if (shiftActive && key.shiftLabel != null) key.shiftLabel else key.primaryLabel
        }
        else -> key.primaryLabel
    }
}

private fun resolveSubLegend(
    key: KeySpec,
    shiftActive: Boolean,
    fnActive: Boolean
): String? {
    if (fnActive && key.fnLabel != null) {
        return key.primaryLabel
    }
    if (key.longPressChar != null) {
        return key.longPressChar
    }
    if (key.category == KeyCategory.NUMBER || key.category == KeyCategory.SYMBOL) {
        val primary = if (shiftActive && key.shiftLabel != null) key.shiftLabel else key.primaryLabel
        val secondary = if (shiftActive) key.primaryLabel else key.shiftLabel
        return secondary?.takeIf { it != primary }
    }
    if (key.fnLabel != null) {
        return key.fnLabel
    }
    return null
}

private fun qLabelsOrPlaceholder(labels: List<String>): String =
    "${labels.joinToString("+")}+?"

private fun isActive(state: StickyState?): Boolean {
    return state == StickyState.STICKY_ARMED || state == StickyState.LOCKED
}
