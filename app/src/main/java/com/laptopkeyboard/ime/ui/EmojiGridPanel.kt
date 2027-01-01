package com.laptopkeyboard.ime.ui

import android.content.Context
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.util.TypedValue
import android.view.Gravity
import android.view.ViewGroup
import android.widget.TextView
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.PressInteraction
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.compose.ui.zIndex
import androidx.recyclerview.widget.GridLayoutManager
import androidx.recyclerview.widget.RecyclerView
import com.laptopkeyboard.ime.settings.ResolvedKeyboardPalette
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

data class EmojiCategory(
    val title: String,
    val icon: String,
    val emojis: List<String>
)

object StandardEmojiCatalog {
    val categories: List<EmojiCategory> = listOf(
        EmojiCategory(
            title = "Smileys",
            icon = "😀",
            emojis = listOf(
                "😀", "😃", "😄", "😁", "😆", "😅", "😂", "🤣",
                "🥲", "🥹", "😊", "😇", "🙂", "🙃", "😉", "😌",
                "😍", "🥰", "😘", "😗", "😙", "😚", "😋", "😛",
                "😝", "😜", "🤪", "🤨", "🧐", "🤓", "😎", "🥸",
                "🤩", "🥳", "😏", "😒", "😞", "😔", "😟", "😕",
                "🙁", "☹️", "😣", "😖", "😫", "😩", "🥺", "😢",
                "😭", "😤", "😠", "😡", "🤬", "🤯", "😳", "🥵",
                "🥶", "😶‍🌫️", "😱", "😨", "😰", "😥", "😓", "🫣",
                "🤗", "🫡", "🤔", "🫢", "🤭", "🤫", "🤥", "😶",
                "🫥", "😐", "😑", "🫤", "😬", "🫠", "🙄", "😯",
                "😦", "😧", "😮", "😲", "🥱", "😴", "🤤", "😪",
                "😮‍💨", "😵", "😵‍💫", "🤐", "🥴", "🤢", "🤮", "🤧",
                "😷", "🤒", "🤕", "🤑", "🤠", "😈", "👿", "👹",
                "👺", "🤡", "💩", "👻", "💀", "☠️", "👽", "👾",
                "🤖", "🎃", "😺", "😸", "😹", "😻", "😼", "😽"
            )
        ),
        EmojiCategory(
            title = "Hands & People",
            icon = "👍",
            emojis = listOf(
                "👋", "🤚", "🖐️", "✋", "🖖", "🫱", "🫲", "🫳",
                "🫴", "👌", "🤌", "🤏", "✌️", "🤞", "🫰", "🤟",
                "🤘", "🤙", "👈", "👉", "👆", "🖕", "👇", "☝️",
                "🫵", "👍", "👎", "✊", "👊", "🤛", "🤜", "👏",
                "🙌", "🫶", "👐", "🤲", "🤝", "🙏", "✍️", "💅",
                "🤳", "💪", "🦾", "🦵", "🦶", "👂", "👃", "🧠",
                "👀", "👁️", "👅", "👄", "🫦", "💋", "👶", "🧒",
                "👦", "👧", "🧑", "👨", "👩", "🧓", "👴", "👵",
                "🙋", "🙇", "🤦", "🤷", "🧑‍💻", "👩‍💻", "👨‍💻", "🧑‍🚀"
            )
        ),
        EmojiCategory(
            title = "Hearts & Vibes",
            icon = "❤️",
            emojis = listOf(
                "❤️", "🧡", "💛", "💚", "💙", "💜", "🖤", "🤍",
                "🤎", "🩷", "🩵", "🩶", "💔", "❤️‍🔥", "❤️‍🩹", "❣️",
                "💕", "💞", "💓", "💗", "💖", "💘", "💝", "💟",
                "✨", "🌟", "⭐", "🌠", "💫", "⚡", "🔥", "💥",
                "💢", "💦", "💨", "💤", "💯", "🎉", "🎊", "🎈",
                "🎁", "🎀", "🎗️", "🎟️", "🎫", "🏆", "🥇", "🥈",
                "🥉", "🏅", "🎖️", "🎵", "🎶", "📣", "💬", "💭"
            )
        ),
        EmojiCategory(
            title = "Animals & Nature",
            icon = "🌿",
            emojis = listOf(
                "🐶", "🐱", "🐭", "🐹", "🐰", "🦊", "🐻", "🐼",
                "🐻‍❄️", "🐨", "🐯", "🦁", "🐮", "🐷", "🐸", "🐵",
                "🙈", "🙉", "🙊", "🐔", "🐧", "🐦", "🐤", "🦅",
                "🦉", "🦆", "🐺", "🐗", "🐴", "🦄", "🐝", "🐛",
                "🦋", "🐌", "🐞", "🐢", "🐍", "🦖", "🦕", "🐙",
                "🐬", "🐳", "🦈", "🐊", "🐘", "🦒", "🦘", "🌵",
                "🎄", "🌲", "🌳", "🌴", "🌱", "🌿", "☘️", "🍀",
                "🍁", "🍂", "🌸", "🌺", "🌻", "🌹", "🌷", "🌼",
                "🌞", "🌝", "🌛", "🌙", "⭐", "🌍", "🌎", "🌏",
                "☁️", "⛅", "⛈️", "🌧️", "❄️", "☃️", "🌈", "🌊"
            )
        ),
        EmojiCategory(
            title = "Food & Drink",
            icon = "🍕",
            emojis = listOf(
                "🍏", "🍎", "🍐", "🍊", "🍋", "🍌", "🍉", "🍇",
                "🍓", "🫐", "🍈", "🍒", "🍑", "🥭", "🍍", "🥥",
                "🥝", "🍅", "🥑", "🥦", "🥬", "🌶️", "🌽", "🥕",
                "🧄", "🧅", "🥔", "🍞", "🥐", "🥖", "🧀", "🥚",
                "🍳", "🥞", "🧇", "🥓", "🥩", "🍗", "🍖", "🌭",
                "🍔", "🍟", "🍕", "🥪", "🌮", "🌯", "🥙", "🍜",
                "🍝", "🍣", "🍤", "🍙", "🍚", "🍛", "🥟", "🍦",
                "🍧", "🍨", "🍩", "🍪", "🎂", "🍰", "🧁", "🍫",
                "🍬", "🍭", "☕", "🍵", "🧋", "🥤", "🍺", "🍻"
            )
        ),
        EmojiCategory(
            title = "Tech & Objects",
            icon = "💻",
            emojis = listOf(
                "💻", "🖥️", "⌨️", "🖱️", "🖨️", "📱", "📲", "☎️",
                "🔋", "🪫", "🔌", "💡", "🔦", "📷", "📸", "📹",
                "🎥", "🎧", "🎤", "🎮", "🕹️", "📡", "🛰️", "🚀",
                "✈️", "🚗", "🚕", "🚌", "🚆", "🚲", "🛵", "🏠",
                "🏢", "🏫", "🏥", "⏰", "⏱️", "⌛", "📅", "📆",
                "📌", "📍", "📎", "✂️", "✏️", "✒️", "📝", "📖",
                "📚", "📁", "📂", "📊", "📈", "📉", "✉️", "📧",
                "📦", "🔍", "🔎", "🔑", "🗝️", "🔒", "🔓", "🔔",
                "⚙️", "🛠️", "🔧", "🔨", "🧰", "🧲", "🧪", "🧬"
            )
        ),
        EmojiCategory(
            title = "Symbols",
            icon = "✅",
            emojis = listOf(
                "✅", "☑️", "✔️", "❌", "❎", "➕", "➖", "✖️",
                "➗", "🟰", "❓", "❔", "❕", "❗", "‼️", "⁉️",
                "🔴", "🟠", "🟡", "🟢", "🔵", "🟣", "⚫", "⚪",
                "🔺", "🔻", "🔶", "🔷", "🔸", "🔹", "⬆️", "⬇️",
                "⬅️", "➡️", "↗️", "↘️", "↙️", "↖️", "↕️", "↔️",
                "🔄", "🔁", "🔂", "▶️", "⏸️", "⏹️", "⏺️", "⏭️",
                "⏮️", "🔊", "🔇", "©️", "®️", "™️", "♾️", "🆗"
            )
        )
    )
}

private sealed interface EmojiGridItem {
    val categoryIndex: Int

    data class Header(
        override val categoryIndex: Int,
        val title: String,
        val icon: String
    ) : EmojiGridItem

    data class EmojiCell(
        override val categoryIndex: Int,
        val emoji: String
    ) : EmojiGridItem
}

private data class SectionedEmojiCatalogData(
    val items: List<EmojiGridItem>,
    val sectionStartPositions: List<Int>
)

private fun buildSectionedCatalogData(): SectionedEmojiCatalogData {
    val flat = mutableListOf<EmojiGridItem>()
    val starts = mutableListOf<Int>()
    StandardEmojiCatalog.categories.forEachIndexed { catIdx, category ->
        starts += flat.size
        flat += EmojiGridItem.Header(
            categoryIndex = catIdx,
            title = category.title,
            icon = category.icon
        )
        category.emojis.forEach { emoji ->
            flat += EmojiGridItem.EmojiCell(
                categoryIndex = catIdx,
                emoji = emoji
            )
        }
    }
    return SectionedEmojiCatalogData(items = flat, sectionStartPositions = starts)
}

@Composable
fun MobileEmojiKeyboardPanel(
    palette: ResolvedKeyboardPalette,
    cornerRadiusDp: Dp,
    fontSizeSp: Int,
    repeatEnabled: Boolean = true,
    repeatInitialDelayMs: Int = 350,
    repeatIntervalMs: Int = 55,
    onEmojiSelected: (String) -> Unit,
    onBackspace: () -> Unit,
    onBackspaceRepeat: () -> Unit = onBackspace,
    onBackToLetters: () -> Unit,
    modifier: Modifier = Modifier
) {
    val sectionedData = remember { buildSectionedCatalogData() }
    var selectedCategoryIdx by remember { mutableIntStateOf(0) }
    var recyclerViewRef by remember { mutableStateOf<RecyclerView?>(null) }
    var suppressScrollSyncUntilMs by remember { mutableStateOf(0L) }
    val tabScrollState = rememberScrollState()
    val pillShape = RoundedCornerShape(cornerRadiusDp.coerceAtMost(10.dp))
    val currentOnEmojiSelected by rememberUpdatedState(onEmojiSelected)
    val currentOnBackspace by rememberUpdatedState(onBackspace)
    val currentOnBackspaceRepeat by rememberUpdatedState(onBackspaceRepeat)
    val coroutineScope = rememberCoroutineScope()
    var backspacePressed by remember { mutableStateOf(false) }

    LaunchedEffect(selectedCategoryIdx) {
        val lastIdx = (StandardEmojiCatalog.categories.size - 1).coerceAtLeast(1)
        val targetX = (tabScrollState.maxValue * selectedCategoryIdx) / lastIdx
        tabScrollState.animateScrollTo(targetX)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .clipToBounds(),
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        // Navigation Bar: ABC + Section Tabs + Backspace (pinned above scrolled emoji layer)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .zIndex(2f)
                .background(palette.boardBackground)
                .padding(horizontal = 2.dp, vertical = 2.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Box(
                modifier = Modifier
                    .clip(pillShape)
                    .background(palette.functionalKeySurface)
                    .border(1.dp, palette.keyBorder, pillShape)
                    .clickable(onClick = onBackToLetters)
                    .padding(horizontal = 10.dp, vertical = 5.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "ABC",
                    color = palette.functionalTextPrimary,
                    fontSize = 11.sp,
                    fontWeight = FontWeight.Bold
                )
            }

            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(tabScrollState),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                StandardEmojiCatalog.categories.forEachIndexed { idx, cat ->
                    val selected = idx == selectedCategoryIdx
                    Box(
                        modifier = Modifier
                            .clip(pillShape)
                            .background(if (selected) palette.accent.copy(alpha = 0.25f) else palette.functionalKeySurface)
                            .border(
                                1.dp,
                                if (selected) palette.accent else palette.keyBorder,
                                pillShape
                            )
                            .clickable {
                                selectedCategoryIdx = idx
                                suppressScrollSyncUntilMs = System.currentTimeMillis() + 350L
                                val targetPos = sectionedData.sectionStartPositions.getOrNull(idx) ?: 0
                                (recyclerViewRef?.layoutManager as? GridLayoutManager)
                                    ?.scrollToPositionWithOffset(targetPos, 0)
                            }
                            .padding(horizontal = 9.dp, vertical = 4.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = "${cat.icon} ${cat.title}",
                            color = if (selected) palette.accent else palette.functionalTextPrimary,
                            fontSize = 11.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            maxLines = 1
                        )
                    }
                }
            }

            val bkspBg = if (backspacePressed) {
                lerp(palette.functionalKeySurface, Color.Black, 0.28f)
            } else {
                palette.functionalKeySurface
            }
            Box(
                modifier = Modifier
                    .clip(pillShape)
                    .background(bkspBg)
                    .border(1.dp, palette.keyBorder, pillShape)
                    .pointerInput(repeatEnabled, repeatInitialDelayMs, repeatIntervalMs) {
                        awaitEachGesture {
                            awaitFirstDown(requireUnconsumed = false)
                            backspacePressed = true
                            currentOnBackspace()
                            val repeatJob = if (repeatEnabled) {
                                coroutineScope.launch {
                                    delay(repeatInitialDelayMs.toLong())
                                    while (true) {
                                        currentOnBackspaceRepeat()
                                        delay(repeatIntervalMs.toLong())
                                    }
                                }
                            } else {
                                null
                            }
                            waitForUpOrCancellation()
                            repeatJob?.cancel()
                            backspacePressed = false
                        }
                    }
                    .padding(horizontal = 12.dp, vertical = 5.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "⌫",
                    color = palette.functionalTextPrimary,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.SemiBold
                )
            }
        }

        // Single continuous scrollable RecyclerView grid grouped into clear section headers
        val cellBgArgb = palette.characterKeySurface.toArgb()
        val cellBorderArgb = palette.keyBorder.toArgb()
        val textArgb = palette.characterTextPrimary.toArgb()
        val headerBgArgb = lerp(palette.functionalKeySurface, palette.accent, 0.16f).toArgb()
        val headerTextArgb = palette.accent.toArgb()
        val emojiSizeSp = (fontSizeSp + 7).coerceIn(18, 28).toFloat()

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .zIndex(0f)
                .clipToBounds()
        ) {
            AndroidView(
                modifier = Modifier.fillMaxSize(),
                factory = { context ->
                    val gridAdapter = EmojiGridAdapter(
                        onEmojiClick = { emoji -> currentOnEmojiSelected(emoji) }
                    )
                    val gridLayout = GridLayoutManager(context, EMOJI_SPAN_COUNT).apply {
                        spanSizeLookup = object : GridLayoutManager.SpanSizeLookup() {
                            override fun getSpanSize(position: Int): Int {
                                return if (gridAdapter.isHeader(position)) EMOJI_SPAN_COUNT else 1
                            }
                        }
                    }
                    RecyclerView(context).apply {
                        layoutManager = gridLayout
                        clipToPadding = true
                        clipChildren = true
                        setHasFixedSize(true)
                        overScrollMode = RecyclerView.OVER_SCROLL_IF_CONTENT_SCROLLS
                        adapter = gridAdapter
                        addOnScrollListener(object : RecyclerView.OnScrollListener() {
                            override fun onScrolled(rv: RecyclerView, dx: Int, dy: Int) {
                                if (System.currentTimeMillis() < suppressScrollSyncUntilMs) return
                                val firstPos = gridLayout.findFirstVisibleItemPosition()
                                if (firstPos != RecyclerView.NO_POSITION) {
                                    val visibleCategory = sectionedData.items.getOrNull(firstPos)?.categoryIndex
                                    if (visibleCategory != null && visibleCategory != selectedCategoryIdx) {
                                        selectedCategoryIdx = visibleCategory
                                    }
                                }
                            }
                        })
                        recyclerViewRef = this
                    }
                },
                update = { recyclerView ->
                    recyclerViewRef = recyclerView
                    val gridAdapter = recyclerView.adapter as? EmojiGridAdapter
                    gridAdapter?.updateData(
                        items = sectionedData.items,
                        cellBgArgb = cellBgArgb,
                        cellBorderArgb = cellBorderArgb,
                        textArgb = textArgb,
                        headerBgArgb = headerBgArgb,
                        headerTextArgb = headerTextArgb,
                        textSizeSp = emojiSizeSp,
                        cornerPx = dpToPx(recyclerView.context, cornerRadiusDp.value.coerceAtMost(12f))
                    )
                }
            )
        }
    }
}

private const val EMOJI_SPAN_COUNT = 8
private const val VIEW_TYPE_HEADER = 0
private const val VIEW_TYPE_EMOJI = 1

private class EmojiGridAdapter(
    private val onEmojiClick: (String) -> Unit
) : RecyclerView.Adapter<RecyclerView.ViewHolder>() {

    private var items: List<EmojiGridItem> = emptyList()
    private var cellBgArgb: Int = 0
    private var cellBorderArgb: Int = 0
    private var textArgb: Int = 0
    private var headerBgArgb: Int = 0
    private var headerTextArgb: Int = 0
    private var textSizeSp: Float = 22f
    private var cornerPx: Float = 16f

    fun isHeader(position: Int): Boolean = items.getOrNull(position) is EmojiGridItem.Header

    fun updateData(
        items: List<EmojiGridItem>,
        cellBgArgb: Int,
        cellBorderArgb: Int,
        textArgb: Int,
        headerBgArgb: Int,
        headerTextArgb: Int,
        textSizeSp: Float,
        cornerPx: Float
    ) {
        val changed = this.items !== items ||
            this.cellBgArgb != cellBgArgb ||
            this.cellBorderArgb != cellBorderArgb ||
            this.textArgb != textArgb ||
            this.headerBgArgb != headerBgArgb ||
            this.headerTextArgb != headerTextArgb ||
            this.textSizeSp != textSizeSp ||
            this.cornerPx != cornerPx
        this.items = items
        this.cellBgArgb = cellBgArgb
        this.cellBorderArgb = cellBorderArgb
        this.textArgb = textArgb
        this.headerBgArgb = headerBgArgb
        this.headerTextArgb = headerTextArgb
        this.textSizeSp = textSizeSp
        this.cornerPx = cornerPx
        if (changed) {
            notifyDataSetChanged()
        }
    }

    override fun getItemViewType(position: Int): Int =
        if (items[position] is EmojiGridItem.Header) VIEW_TYPE_HEADER else VIEW_TYPE_EMOJI

    override fun onCreateViewHolder(parent: ViewGroup, viewType: Int): RecyclerView.ViewHolder {
        val padPx = dpToPx(parent.context, 3f).toInt()
        if (viewType == VIEW_TYPE_HEADER) {
            val hPad = dpToPx(parent.context, 10f).toInt()
            val vPad = dpToPx(parent.context, 5f).toInt()
            val topMargin = dpToPx(parent.context, 6f).toInt()
            val tv = TextView(parent.context).apply {
                gravity = Gravity.CENTER_VERTICAL or Gravity.START
                typeface = Typeface.DEFAULT_BOLD
                includeFontPadding = false
                setPadding(hPad, vPad, hPad, vPad)
                layoutParams = ViewGroup.MarginLayoutParams(
                    ViewGroup.LayoutParams.MATCH_PARENT,
                    ViewGroup.LayoutParams.WRAP_CONTENT
                ).apply {
                    setMargins(padPx, topMargin, padPx, padPx)
                }
            }
            return SectionHeaderViewHolder(tv)
        }

        val tv = TextView(parent.context).apply {
            gravity = Gravity.CENTER
            includeFontPadding = false
            setPadding(padPx, padPx * 2, padPx, padPx * 2)
            layoutParams = ViewGroup.MarginLayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.WRAP_CONTENT
            ).apply {
                setMargins(padPx, padPx, padPx, padPx)
            }
        }
        return EmojiViewHolder(tv)
    }

    override fun onBindViewHolder(holder: RecyclerView.ViewHolder, position: Int) {
        when (val item = items[position]) {
            is EmojiGridItem.Header -> (holder as SectionHeaderViewHolder).bind(
                header = item,
                bgArgb = headerBgArgb,
                borderArgb = cellBorderArgb,
                textArgb = headerTextArgb,
                cornerPx = (cornerPx * 0.75f).coerceAtLeast(8f)
            )
            is EmojiGridItem.EmojiCell -> (holder as EmojiViewHolder).bind(
                emoji = item.emoji,
                bgArgb = cellBgArgb,
                borderArgb = cellBorderArgb,
                textArgb = textArgb,
                sizeSp = textSizeSp,
                cornerPx = cornerPx,
                onClick = onEmojiClick
            )
        }
    }

    override fun getItemCount(): Int = items.size

    class SectionHeaderViewHolder(private val textView: TextView) : RecyclerView.ViewHolder(textView) {
        fun bind(
            header: EmojiGridItem.Header,
            bgArgb: Int,
            borderArgb: Int,
            textArgb: Int,
            cornerPx: Float
        ) {
            textView.text = "${header.icon}  ${header.title.uppercase()}"
            textView.setTextColor(textArgb)
            textView.setTextSize(TypedValue.COMPLEX_UNIT_SP, 11.5f)
            textView.background = GradientDrawable().apply {
                setColor(bgArgb)
                cornerRadius = cornerPx
                setStroke(1, borderArgb)
            }
        }
    }

    class EmojiViewHolder(private val textView: TextView) : RecyclerView.ViewHolder(textView) {
        fun bind(
            emoji: String,
            bgArgb: Int,
            borderArgb: Int,
            textArgb: Int,
            sizeSp: Float,
            cornerPx: Float,
            onClick: (String) -> Unit
        ) {
            textView.text = emoji
            textView.setTextColor(textArgb)
            textView.setTextSize(TypedValue.COMPLEX_UNIT_SP, sizeSp)
            textView.background = GradientDrawable().apply {
                setColor(bgArgb)
                cornerRadius = cornerPx
                setStroke(1, borderArgb)
            }
            textView.setOnClickListener { onClick(emoji) }
        }
    }
}

private fun dpToPx(context: Context, dp: Float): Float =
    dp * context.resources.displayMetrics.density
