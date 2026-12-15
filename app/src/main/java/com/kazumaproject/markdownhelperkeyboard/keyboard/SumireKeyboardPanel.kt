package com.kazumaproject.markdownhelperkeyboard.keyboard

import android.content.Context
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import android.view.HapticFeedbackConstants
import android.view.View
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.KeyboardReturn
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.KeyboardCapslock
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.SpaceBar
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.input.pointer.PointerId
import androidx.compose.ui.input.pointer.changedToDownIgnoreConsumed
import androidx.compose.ui.input.pointer.changedToUpIgnoreConsumed
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.LayoutCoordinates
import androidx.compose.ui.layout.layout
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.onClick
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.kazumaproject.markdownhelperkeyboard.converter.candidate.CANDIDATE_TYPE_CALCULATION
import com.kazumaproject.markdownhelperkeyboard.converter.candidate.CANDIDATE_TYPE_FORMULA_TEX
import com.kazumaproject.markdownhelperkeyboard.converter.candidate.CANDIDATE_TYPE_FORMULA_UNICODE
import com.kazumaproject.markdownhelperkeyboard.converter.candidate.CANDIDATE_TYPE_LEARNED_DICTIONARY
import com.kazumaproject.markdownhelperkeyboard.converter.candidate.CANDIDATE_TYPE_USER_DICTIONARY
import com.kazumaproject.markdownhelperkeyboard.converter.candidate.CANDIDATE_TYPE_USER_TEMPLATE
import com.kazumaproject.markdownhelperkeyboard.converter.candidate.Candidate
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.flick.DeleteKeyFlickStage
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.flick.DeleteKeyTwoStageDetector
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.mode.InputModeManager
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.numpad.NumberPadLayout
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.petal.PetalGestureResolver
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.petal.PetalGestureState
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.petal.PetalKeyMaps
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.petal.PetalKeySpec
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.petal.PetalZone
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.qwerty.QwertyBottomKeyKind
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.qwerty.QwertyLayoutSpec
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.qwerty.QwertySubMode
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.symbol.RecentSymbolEntry
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.symbol.SymbolCatalog
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.symbol.SymbolCategory
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.symbol.SymbolGenre
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.touch.KeyHitBounds
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.touch.TouchOffsetResolver
import com.kazumaproject.markdownhelperkeyboard.data.db.CustomKeySpec
import com.kazumaproject.markdownhelperkeyboard.data.prefs.KeyboardInputMode
import com.kazumaproject.markdownhelperkeyboard.data.prefs.SumireSettings
import com.kazumaproject.markdownhelperkeyboard.data.prefs.TenKeyInputStyle
import com.kazumaproject.markdownhelperkeyboard.data.prefs.TenKeyLeftKeyAction
import com.kazumaproject.markdownhelperkeyboard.ui.theme.KeyboardSkinPalette
import com.kazumaproject.markdownhelperkeyboard.ui.theme.SumireMonoFont
import com.kazumaproject.markdownhelperkeyboard.ui.theme.paletteForPreset
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.roundToInt
import kotlin.math.sin

enum class FlickDirection { CENTER, LEFT, UP, RIGHT, DOWN }

data class FlickKeyModel(
    val label: String,
    val center: String,
    val left: String = "",
    val up: String = "",
    val right: String = "",
    val down: String = "",
    val subHint: String = ""
) {
    fun charFor(dir: FlickDirection): String = when (dir) {
        FlickDirection.CENTER -> center
        FlickDirection.LEFT -> left.ifEmpty { center }
        FlickDirection.UP -> up.ifEmpty { center }
        FlickDirection.RIGHT -> right.ifEmpty { center }
        FlickDirection.DOWN -> down.ifEmpty { center }
    }
}

private val TENKEY_FLICK_ROWS = listOf(
    listOf(
        FlickKeyModel("あ", "あ", "い", "う", "え", "お", "いうえお"),
        FlickKeyModel("か", "か", "き", "く", "け", "こ", "きくけこ"),
        FlickKeyModel("さ", "さ", "し", "す", "せ", "そ", "しすせそ")
    ),
    listOf(
        FlickKeyModel("た", "た", "ち", "つ", "て", "と", "ちつてと"),
        FlickKeyModel("な", "な", "に", "ぬ", "ね", "の", "にぬねの"),
        FlickKeyModel("は", "は", "ひ", "ふ", "へ", "ほ", "ひふへほ")
    ),
    listOf(
        FlickKeyModel("ま", "ま", "み", "む", "め", "も", "みむめも"),
        FlickKeyModel("や", "や", "「", "ゆ", "」", "よ", "「ゆ」よ"),
        FlickKeyModel("ら", "ら", "り", "る", "れ", "ろ", "りるれろ")
    )
)

@Composable
fun SumireKeyboardPanel(
    state: KeyboardUiState,
    settings: SumireSettings,
    controller: KeyboardController,
    modifier: Modifier = Modifier
) {
    val palette = paletteForPreset(
        preset = settings.themePreset,
        isSystemDark = isSystemInDarkTheme(),
        customProfile = settings.customThemeProfile
    )
    val view = LocalView.current
    val context = LocalContext.current

    fun haptic() {
        if (settings.hapticFeedback) {
            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        }
    }

    fun hapticStageEntry() {
        if (settings.hapticFeedback) {
            view.performHapticFeedback(HapticFeedbackConstants.CLOCK_TICK)
        }
    }

    fun hapticStrongDelete() {
        if (settings.hapticFeedback) {
            performStrongDeleteHaptic(context, view)
        }
    }

    Column(
        modifier = modifier
            .fillMaxWidth()
            .background(palette.background)
            .padding(bottom = 6.dp)
            .testTag("sumire_keyboard_panel")
    ) {
        // 1. Candidate Strip OR Utility Toolbar
        CandidateStripBar(
            state = state,
            settings = settings,
            palette = palette,
            onCandidateTap = { cand ->
                haptic()
                controller.onCandidateSelected(cand)
            },
            onClearComposing = {
                haptic()
                controller.clearComposing()
            },
            onToggleDrawer = { tab ->
                haptic()
                controller.toggleDrawer(tab)
            },
            onCycleMode = {
                haptic()
                controller.cycleMode()
            },
            onQuickMarkdown = { md ->
                haptic()
                controller.commitDirectText(md)
            }
        )

        // 2. Optional Emoji / Kaomoji / Symbol / Recent / Clipboard / Markdown Drawer
        AnimatedVisibility(visible = state.isSymbolDrawerOpen) {
            KeyboardUtilityDrawer(
                state = state,
                palette = palette,
                onSelectTab = {
                    haptic()
                    controller.toggleDrawer(it)
                },
                onClose = {
                    haptic()
                    controller.toggleDrawer(null)
                },
                onCommitSymbol = { text, category ->
                    haptic()
                    controller.commitSymbolFromPicker(text, category)
                },
                onRemoveRecent = { text ->
                    haptic()
                    controller.removeRecentSymbol(text)
                },
                onClearRecent = {
                    haptic()
                    controller.clearRecentSymbols()
                },
                onCommitText = {
                    haptic()
                    controller.commitDirectText(it)
                },
                onCommitClipboard = {
                    haptic()
                    controller.commitClipboardItem(it)
                },
                onBackspace = {
                    haptic()
                    controller.onBackspace()
                },
                onEnter = {
                    haptic()
                    controller.onEnter()
                }
            )
        }

        // 3. Main Keyboard Grid (when drawer is closed)
        if (!state.isSymbolDrawerOpen) {
            Spacer(modifier = Modifier.height(4.dp))
            if (state.isNumberPadActive) {
                NumberPadGrid(
                    state = state,
                    settings = settings,
                    palette = palette,
                    controller = controller,
                    onHaptic = ::haptic,
                    onStageEntryHaptic = ::hapticStageEntry,
                    onStrongHaptic = ::hapticStrongDelete
                )
            } else {
                when (state.mode) {
                    KeyboardInputMode.TENKEY_FLICK -> TenKeyFlickGrid(
                        state = state,
                        settings = settings,
                        palette = palette,
                        controller = controller,
                        onHaptic = ::haptic,
                        onStageEntryHaptic = ::hapticStageEntry,
                        onStrongHaptic = ::hapticStrongDelete
                    )
                    KeyboardInputMode.QWERTY_ROMAJI,
                    KeyboardInputMode.QWERTY_ENGLISH -> QwertyKeyboardGrid(
                        state = state,
                        settings = settings,
                        palette = palette,
                        controller = controller,
                        onHaptic = ::haptic,
                        onStageEntryHaptic = ::hapticStageEntry,
                        onStrongHaptic = ::hapticStrongDelete
                    )
                    KeyboardInputMode.GOJUON -> GojuonKeyboardGrid(
                        state = state,
                        settings = settings,
                        palette = palette,
                        controller = controller,
                        onHaptic = ::haptic,
                        onStageEntryHaptic = ::hapticStageEntry,
                        onStrongHaptic = ::hapticStrongDelete
                    )
                    KeyboardInputMode.CUSTOM -> CustomFreeFlickGrid(
                        state = state,
                        settings = settings,
                        palette = palette,
                        controller = controller,
                        onHaptic = ::haptic,
                        onStageEntryHaptic = ::hapticStageEntry,
                        onStrongHaptic = ::hapticStrongDelete
                    )
                }
            }
        }
    }
}

@Composable
private fun CandidateStripBar(
    state: KeyboardUiState,
    settings: SumireSettings,
    palette: KeyboardSkinPalette,
    onCandidateTap: (Candidate) -> Unit,
    onClearComposing: () -> Unit,
    onToggleDrawer: (DrawerTab) -> Unit,
    onCycleMode: () -> Unit,
    onQuickMarkdown: (String) -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(palette.candidateBarBg)
            .border(0.5.dp, palette.border)
    ) {
        if (state.candidates.isNotEmpty() || state.fullComposingDisplay.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                LazyRow(
                    modifier = Modifier.weight(1f),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    contentPadding = PaddingValues(horizontal = 4.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    itemsIndexed(state.candidates) { idx, cand ->
                        val selected = idx == state.selectedCandidateIndex
                        val badge = candidateBadgeLabel(cand)
                        Surface(
                            color = if (selected) palette.accentBg else palette.keyBg,
                            shape = RoundedCornerShape(10.dp),
                            border = androidx.compose.foundation.BorderStroke(
                                1.dp,
                                if (selected) palette.accentBg else palette.border
                            ),
                            modifier = Modifier
                                .height(36.dp)
                                .clickable { onCandidateTap(cand) }
                                .testTag("candidate_chip_$idx")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 10.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(4.dp)
                            ) {
                                if (badge != null) {
                                    Text(
                                        text = badge,
                                        fontSize = 10.sp,
                                        fontFamily = SumireMonoFont,
                                        color = if (selected) palette.accentText.copy(alpha = 0.85f) else palette.accentBg,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                                Text(
                                    text = cand.string,
                                    fontSize = 15.sp,
                                    fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                                    color = if (selected) palette.accentText else palette.keyText,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
                IconButton(
                    onClick = onClearComposing,
                    modifier = Modifier.size(40.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = "Clear composing",
                        tint = palette.subText,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        } else {
            // Toolbar when idle: Mode badge + Markdown quick chips + Drawer buttons
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(44.dp)
                    .padding(horizontal = 8.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (settings.showToolbarModeChip) {
                    Surface(
                        color = palette.accentBg.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .clickable { onCycleMode() }
                            .testTag("toolbar_mode_chip")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(4.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Language,
                                contentDescription = "Switch keyboard mode",
                                tint = palette.accentBg,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = state.mode.shortLabel,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.accentBg
                            )
                        }
                    }
                }

                if (settings.showMarkdownToolbar) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        listOf(
                            "**B**" to "**text**",
                            "`</>`" to "`code`",
                            "# H1" to "# ",
                            "- [ ]" to "- [ ] ",
                            "[]( )" to "[text](url)"
                        ).forEach { (label, insert) ->
                            Surface(
                                color = palette.keyBg,
                                shape = RoundedCornerShape(8.dp),
                                border = androidx.compose.foundation.BorderStroke(0.8.dp, palette.border),
                                modifier = Modifier.clickable { onQuickMarkdown(insert) }
                            ) {
                                Text(
                                    text = label,
                                    fontFamily = SumireMonoFont,
                                    fontSize = 11.sp,
                                    color = palette.subText,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp)
                                )
                            }
                        }
                    }
                } else {
                    Spacer(modifier = Modifier.weight(1f))
                }

                IconButton(
                    onClick = { onToggleDrawer(DrawerTab.EMOJI) },
                    modifier = Modifier.size(38.dp).testTag("toolbar_emoji_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.EmojiEmotions,
                        contentDescription = "Emoji and symbols",
                        tint = palette.keyText,
                        modifier = Modifier.size(20.dp)
                    )
                }
                IconButton(
                    onClick = { onToggleDrawer(DrawerTab.CLIPBOARD) },
                    modifier = Modifier.size(38.dp).testTag("toolbar_clipboard_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.ContentPaste,
                        contentDescription = "Clipboard history",
                        tint = palette.keyText,
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }
}

private fun candidateBadgeLabel(cand: Candidate): String? = when (cand.type) {
    CANDIDATE_TYPE_FORMULA_UNICODE -> "[文字]"
    CANDIDATE_TYPE_FORMULA_TEX -> "[TeX]"
    CANDIDATE_TYPE_CALCULATION -> "="
    CANDIDATE_TYPE_USER_TEMPLATE -> "定型"
    CANDIDATE_TYPE_USER_DICTIONARY -> "辞書"
    CANDIDATE_TYPE_LEARNED_DICTIONARY -> "学習"
    else -> cand.presentation?.label
}

private class SurfaceKeyHandler(
    var onDown: () -> Unit = {},
    var onMove: (dx: Float, dy: Float) -> Unit = { _, _ -> },
    var onUp: (dx: Float, dy: Float) -> Unit = { _, _ -> },
    var onCancel: () -> Unit = {}
)

private class KeyboardSurfaceRegistry {
    val coordsMap = HashMap<String, LayoutCoordinates>()
    val handlers = HashMap<String, SurfaceKeyHandler>()

    fun registerHandler(keyId: String): SurfaceKeyHandler =
        handlers.getOrPut(keyId) { SurfaceKeyHandler() }

    fun unregister(keyId: String) {
        coordsMap.remove(keyId)
        handlers.remove(keyId)
    }

    fun snapshotKeyBounds(surfaceCoords: LayoutCoordinates?): List<KeyHitBounds<String>> {
        val root = surfaceCoords ?: return emptyList()
        if (!root.isAttached) return emptyList()
        val list = ArrayList<KeyHitBounds<String>>(coordsMap.size)
        for ((keyId, child) in coordsMap) {
            if (!child.isAttached) continue
            val rect = root.localBoundingBoxOf(child, clipBounds = false)
            list.add(
                KeyHitBounds(
                    key = keyId,
                    left = rect.left,
                    top = rect.top,
                    right = rect.right,
                    bottom = rect.bottom
                )
            )
        }
        return list
    }
}

private data class ActivePointerSession(
    val pointerId: PointerId,
    val keyId: String,
    val rawDown: Offset,
    var lastPos: Offset
)

@Composable
private fun KeyboardTouchSurface(
    settings: SumireSettings,
    modifier: Modifier = Modifier,
    content: @Composable (KeyboardSurfaceRegistry) -> Unit
) {
    val density = LocalDensity.current
    val registry = remember { KeyboardSurfaceRegistry() }
    var surfaceCoords by remember { mutableStateOf<LayoutCoordinates?>(null) }
    var surfaceSize by remember { mutableStateOf(IntSize.Zero) }

    val offsetXPx by rememberUpdatedState(
        TouchOffsetResolver.dpToPx(settings.touchOffsetXDp, density.density)
    )
    val offsetYPx by rememberUpdatedState(
        TouchOffsetResolver.dpToPx(settings.touchOffsetYDp, density.density)
    )
    val maxFallbackPx = remember(density.density) {
        with(density) { 20.dp.toPx() }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .onGloballyPositioned { surfaceCoords = it }
            .onSizeChanged { surfaceSize = it }
            .pointerInput(registry, maxFallbackPx) {
                awaitPointerEventScope {
                    val activePointers = LinkedHashMap<PointerId, ActivePointerSession>()
                    try {
                        while (true) {
                            val event = awaitPointerEvent()
                            val keyBounds by lazy(LazyThreadSafetyMode.NONE) {
                                registry.snapshotKeyBounds(surfaceCoords)
                            }
                            for (change in event.changes) {
                                if (change.changedToDownIgnoreConsumed()) {
                                    if (!activePointers.containsKey(change.id)) {
                                        val hitKeyId = TouchOffsetResolver.resolveKeyHit(
                                            rawDownX = change.position.x,
                                            rawDownY = change.position.y,
                                            offsetXPx = offsetXPx,
                                            offsetYPx = offsetYPx,
                                            surfaceWidth = surfaceSize.width.toFloat(),
                                            surfaceHeight = surfaceSize.height.toFloat(),
                                            keys = keyBounds,
                                            maxFallbackDistancePx = maxFallbackPx
                                        )
                                        if (hitKeyId != null) {
                                            activePointers[change.id] = ActivePointerSession(
                                                pointerId = change.id,
                                                keyId = hitKeyId,
                                                rawDown = change.position,
                                                lastPos = change.position
                                            )
                                            registry.handlers[hitKeyId]?.onDown?.invoke()
                                        }
                                    }
                                    change.consume()
                                } else {
                                    val session = activePointers[change.id] ?: continue
                                    if (change.changedToUpIgnoreConsumed()) {
                                        val delta = TouchOffsetResolver.computeFlickDelta(
                                            rawDownX = session.rawDown.x,
                                            rawDownY = session.rawDown.y,
                                            rawCurrentX = change.position.x,
                                            rawCurrentY = change.position.y
                                        )
                                        activePointers.remove(change.id)
                                        registry.handlers[session.keyId]?.onUp?.invoke(delta.x, delta.y)
                                        change.consume()
                                    } else if (!change.pressed) {
                                        activePointers.remove(change.id)
                                        registry.handlers[session.keyId]?.onCancel?.invoke()
                                        change.consume()
                                    } else if (change.position != session.lastPos) {
                                        session.lastPos = change.position
                                        val delta = TouchOffsetResolver.computeFlickDelta(
                                            rawDownX = session.rawDown.x,
                                            rawDownY = session.rawDown.y,
                                            rawCurrentX = change.position.x,
                                            rawCurrentY = change.position.y
                                        )
                                        registry.handlers[session.keyId]?.onMove?.invoke(delta.x, delta.y)
                                        change.consume()
                                    }
                                }
                            }
                        }
                    } finally {
                        activePointers.values.forEach { session ->
                            registry.handlers[session.keyId]?.onCancel?.invoke()
                        }
                        activePointers.clear()
                    }
                }
            }
    ) {
        content(registry)
    }
}

@Composable
private fun Modifier.registerSurfaceKey(
    registry: KeyboardSurfaceRegistry,
    keyId: String,
    onDown: () -> Unit,
    onMove: (dx: Float, dy: Float) -> Unit = { _, _ -> },
    onUp: (dx: Float, dy: Float) -> Unit,
    onCancel: () -> Unit
): Modifier {
    val handler = remember(registry, keyId) { registry.registerHandler(keyId) }
    handler.onDown = onDown
    handler.onMove = onMove
    handler.onUp = onUp
    handler.onCancel = onCancel

    DisposableEffect(registry, keyId) {
        onDispose {
            registry.unregister(keyId)
        }
    }

    return this.onGloballyPositioned { coords ->
        registry.coordsMap[keyId] = coords
    }
}

@Composable
private fun TenKeyFlickGrid(
    state: KeyboardUiState,
    settings: SumireSettings,
    palette: KeyboardSkinPalette,
    controller: KeyboardController,
    onHaptic: () -> Unit,
    onStageEntryHaptic: () -> Unit,
    onStrongHaptic: () -> Unit
) {
    val rowH = settings.keyHeightDp.dp
    val isPetalMode = settings.tenKeyInputStyle == TenKeyInputStyle.PETAL_RADIAL
    val activePetalKeys = remember { mutableStateMapOf<String, Int>() }

    KeyboardTouchSurface(settings = settings) { registry ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 5.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            // Rows 1..3
            TENKEY_FLICK_ROWS.forEachIndexed { rowIdx, rowKeys ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .zIndex(if (activePetalKeys.containsValue(rowIdx)) 30f else 0f),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    // Left Utility Key
                    when (rowIdx) {
                        0 -> ActionKey(
                            keyId = "tenkey_left_0",
                            registry = registry,
                            label = "←",
                            palette = palette,
                            height = rowH,
                            modifier = Modifier.weight(0.85f),
                            icon = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            contentDesc = "Move cursor left"
                        ) { onHaptic(); controller.moveCursor(-1) }
                        1 -> if (settings.tenKeyLeftKeyAction == TenKeyLeftKeyAction.NUMBER_PAD) {
                            ActionKey(
                                keyId = "tenkey_left_1",
                                registry = registry,
                                label = "123",
                                palette = palette,
                                height = rowH,
                                modifier = Modifier
                                    .weight(0.85f)
                                    .testTag("tenkey_numpad_button"),
                                contentDesc = "Open number pad"
                            ) { onHaptic(); controller.toggleNumberPad() }
                        } else {
                            val nextModeLabel = InputModeManager.modeSwitchLabel(state.mode, state.enabledModes)
                            ActionKey(
                                keyId = "tenkey_left_1",
                                registry = registry,
                                label = nextModeLabel,
                                palette = palette,
                                height = rowH,
                                modifier = Modifier
                                    .weight(0.85f)
                                    .testTag("tenkey_mode_button"),
                                contentDesc = "Cycle keyboard mode to $nextModeLabel"
                            ) { onHaptic(); controller.cycleMode() }
                        }
                        else -> ActionKey(
                            keyId = "tenkey_left_2",
                            registry = registry,
                            label = "記・絵",
                            palette = palette,
                            height = rowH,
                            modifier = Modifier.weight(0.85f),
                            contentDesc = "Open symbol drawer"
                        ) { onHaptic(); controller.toggleDrawer(DrawerTab.EMOJI) }
                    }

                    // 3 Character Keys (Standard 5-way Flick OR Radial Petal)
                    rowKeys.forEachIndexed { colIdx, keyModel ->
                        if (isPetalMode) {
                            val petalId = "tenkey_petal_${rowIdx}_$colIdx"
                            PetalKeyButton(
                                keyId = petalId,
                                registry = registry,
                                spec = PetalKeyMaps.ROW_KEYS[rowIdx][colIdx],
                                settings = settings,
                                palette = palette,
                                height = rowH,
                                modifier = Modifier.weight(1f),
                                onActiveChanged = { active ->
                                    if (active) activePetalKeys[petalId] = rowIdx
                                    else activePetalKeys.remove(petalId)
                                },
                                onStageEntryHaptic = onStageEntryHaptic,
                                onCommitChar = { ch ->
                                    onHaptic()
                                    controller.onTenKeyCharacter(ch)
                                }
                            )
                        } else {
                            FlickKeyButton(
                                keyId = "tenkey_flick_${rowIdx}_$colIdx",
                                registry = registry,
                                model = keyModel,
                                settings = settings,
                                palette = palette,
                                height = rowH,
                                modifier = Modifier.weight(1f),
                                onCommitChar = { ch ->
                                    onHaptic()
                                    controller.onTenKeyCharacter(ch)
                                }
                            )
                        }
                    }

                    // Right Utility Key
                    when (rowIdx) {
                        0 -> DeleteActionKey(
                            keyId = "tenkey_right_0",
                            registry = registry,
                            hasComposingText = state.fullComposingDisplay.isNotEmpty(),
                            settings = settings,
                            palette = palette,
                            height = rowH,
                            modifier = Modifier.weight(0.95f),
                            controller = controller,
                            onNormalHaptic = onHaptic,
                            onStageEntryHaptic = onStageEntryHaptic,
                            onStrongHaptic = onStrongHaptic
                        )
                        1 -> ActionKey(
                            keyId = "tenkey_right_1",
                            registry = registry,
                            label = "→",
                            palette = palette,
                            height = rowH,
                            modifier = Modifier.weight(0.95f),
                            icon = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDesc = "Move cursor right"
                        ) { onHaptic(); controller.moveCursor(1) }
                        else -> ActionKey(
                            keyId = "tenkey_right_2",
                            registry = registry,
                            label = if (state.fullComposingDisplay.isNotEmpty()) "変換" else "空白",
                            palette = palette,
                            height = rowH,
                            modifier = Modifier.weight(0.95f),
                            icon = if (state.fullComposingDisplay.isEmpty()) Icons.Default.SpaceBar else null,
                            contentDesc = "Convert or Space"
                        ) { onHaptic(); controller.onSpaceOrConvert() }
                    }
                }
            }

            // Row 4: Mode | ゛゜小 | わをん | 、。?! | Enter
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .zIndex(if (activePetalKeys.containsValue(3)) 30f else 0f),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                val englishEnabled = KeyboardInputMode.QWERTY_ENGLISH in state.enabledModes
                val abcOrNextLabel = if (englishEnabled) {
                    "ABC"
                } else {
                    InputModeManager.modeSwitchLabel(state.mode, state.enabledModes)
                }
                ActionKey(
                    keyId = "tenkey_r3_abc",
                    registry = registry,
                    label = abcOrNextLabel,
                    palette = palette,
                    height = rowH,
                    modifier = Modifier.weight(0.85f),
                    contentDesc = if (englishEnabled) "Switch to English QWERTY" else "Switch to $abcOrNextLabel"
                ) {
                    onHaptic()
                    if (englishEnabled) {
                        controller.setMode(KeyboardInputMode.QWERTY_ENGLISH)
                    } else {
                        controller.cycleMode()
                    }
                }

                ActionKey(
                    keyId = "tenkey_r3_dakuten",
                    registry = registry,
                    label = "゛゜小",
                    palette = palette,
                    height = rowH,
                    modifier = Modifier.weight(1f),
                    isSpecial = false,
                    contentDesc = "Dakuten or small kana"
                ) { onHaptic(); controller.onDakutenCycle() }

                if (isPetalMode) {
                    PetalKeyButton(
                        keyId = "tenkey_r3_wa_petal",
                        registry = registry,
                        spec = PetalKeyMaps.WA_KEY,
                        settings = settings,
                        palette = palette,
                        height = rowH,
                        modifier = Modifier.weight(1f),
                        onActiveChanged = { active ->
                            if (active) activePetalKeys["tenkey_r3_wa_petal"] = 3
                            else activePetalKeys.remove("tenkey_r3_wa_petal")
                        },
                        onStageEntryHaptic = onStageEntryHaptic,
                        onCommitChar = { ch ->
                            onHaptic()
                            controller.onTenKeyCharacter(ch)
                        }
                    )

                    PetalKeyButton(
                        keyId = "tenkey_r3_punct_petal",
                        registry = registry,
                        spec = PetalKeyMaps.PUNCT_KEY,
                        settings = settings,
                        palette = palette,
                        height = rowH,
                        modifier = Modifier.weight(1f),
                        onActiveChanged = { active ->
                            if (active) activePetalKeys["tenkey_r3_punct_petal"] = 3
                            else activePetalKeys.remove("tenkey_r3_punct_petal")
                        },
                        onStageEntryHaptic = onStageEntryHaptic,
                        onCommitChar = { ch ->
                            onHaptic()
                            controller.onTenKeyCharacter(ch)
                        }
                    )
                } else {
                    FlickKeyButton(
                        keyId = "tenkey_r3_wa",
                        registry = registry,
                        model = FlickKeyModel("わ", "わ", "を", "ん", "ー", "〜", "をんー"),
                        settings = settings,
                        palette = palette,
                        height = rowH,
                        modifier = Modifier.weight(1f),
                        onCommitChar = { ch ->
                            onHaptic()
                            controller.onTenKeyCharacter(ch)
                        }
                    )

                    FlickKeyButton(
                        keyId = "tenkey_r3_punct",
                        registry = registry,
                        model = FlickKeyModel("、。", "、", "。", "？", "！", "・", "。?!"),
                        settings = settings,
                        palette = palette,
                        height = rowH,
                        modifier = Modifier.weight(1f),
                        onCommitChar = { ch ->
                            onHaptic()
                            controller.onTenKeyCharacter(ch)
                        }
                    )
                }

                ActionKey(
                    keyId = "tenkey_r3_enter",
                    registry = registry,
                    label = if (state.fullComposingDisplay.isNotEmpty()) "確定" else "改行",
                    palette = palette,
                    height = rowH,
                    modifier = Modifier.weight(0.95f),
                    isAccent = true,
                    icon = Icons.AutoMirrored.Filled.KeyboardReturn,
                    contentDesc = "Commit or Enter"
                ) { onHaptic(); controller.onEnter() }
            }
        }
    }
}

@Composable
private fun NumberPadGrid(
    state: KeyboardUiState,
    settings: SumireSettings,
    palette: KeyboardSkinPalette,
    controller: KeyboardController,
    onHaptic: () -> Unit,
    onStageEntryHaptic: () -> Unit,
    onStrongHaptic: () -> Unit
) {
    val rowH = settings.keyHeightDp.dp
    val fullWidth = state.numberPadFullWidthDigits

    KeyboardTouchSurface(settings = settings) { registry ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 5.dp)
                .testTag("number_pad_grid"),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            NumberPadLayout.ROWS.forEachIndexed { rowIdx, rowSpecs ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    // Left utility column
                    when (rowIdx) {
                        0 -> ActionKey(
                            keyId = "numpad_left_0",
                            registry = registry,
                            label = "←",
                            palette = palette,
                            height = rowH,
                            modifier = Modifier.weight(0.85f),
                            icon = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            contentDesc = "Move cursor left"
                        ) { onHaptic(); controller.moveCursor(-1) }
                        1 -> ActionKey(
                            keyId = "numpad_left_1",
                            registry = registry,
                            label = state.mode.shortLabel,
                            palette = palette,
                            height = rowH,
                            modifier = Modifier
                                .weight(0.85f)
                                .testTag("numpad_return_button"),
                            contentDesc = "Return to ${state.mode.label}"
                        ) { onHaptic(); controller.setNumberPadActive(false) }
                        2 -> ActionKey(
                            keyId = "numpad_left_2",
                            registry = registry,
                            label = "記・絵",
                            palette = palette,
                            height = rowH,
                            modifier = Modifier.weight(0.85f),
                            contentDesc = "Open symbol drawer"
                        ) { onHaptic(); controller.toggleDrawer(DrawerTab.SYMBOL) }
                        else -> ActionKey(
                            keyId = "numpad_left_3",
                            registry = registry,
                            label = if (fullWidth) "全角" else "半角",
                            palette = palette,
                            height = rowH,
                            modifier = Modifier
                                .weight(0.85f)
                                .testTag("numpad_width_toggle"),
                            isAccent = fullWidth,
                            contentDesc = "Toggle full-width or half-width digits"
                        ) { onHaptic(); controller.toggleNumberPadFullWidth() }
                    }

                    // Center 3 numeric flick keys
                    rowSpecs.forEach { spec ->
                        val model = FlickKeyModel(
                            label = NumberPadLayout.formatOutput(spec.label, fullWidth),
                            center = NumberPadLayout.formatOutput(spec.center, fullWidth),
                            left = NumberPadLayout.formatOutput(spec.left, fullWidth),
                            up = NumberPadLayout.formatOutput(spec.up, fullWidth),
                            right = NumberPadLayout.formatOutput(spec.right, fullWidth),
                            down = NumberPadLayout.formatOutput(spec.down, fullWidth),
                            subHint = spec.subHint
                        )
                        FlickKeyButton(
                            keyId = "numpad_key_${spec.id}",
                            registry = registry,
                            model = model,
                            settings = settings,
                            palette = palette,
                            height = rowH,
                            modifier = Modifier.weight(1f),
                            onCommitChar = { ch ->
                                onHaptic()
                                controller.commitDirectText(ch)
                            }
                        )
                    }

                    // Right utility column (reuses M1 DeleteActionKey + cursor/space/enter)
                    when (rowIdx) {
                        0 -> DeleteActionKey(
                            keyId = "numpad_right_0",
                            registry = registry,
                            hasComposingText = state.fullComposingDisplay.isNotEmpty(),
                            settings = settings,
                            palette = palette,
                            height = rowH,
                            modifier = Modifier.weight(0.95f),
                            controller = controller,
                            onNormalHaptic = onHaptic,
                            onStageEntryHaptic = onStageEntryHaptic,
                            onStrongHaptic = onStrongHaptic
                        )
                        1 -> ActionKey(
                            keyId = "numpad_right_1",
                            registry = registry,
                            label = "→",
                            palette = palette,
                            height = rowH,
                            modifier = Modifier.weight(0.95f),
                            icon = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDesc = "Move cursor right"
                        ) { onHaptic(); controller.moveCursor(1) }
                        2 -> ActionKey(
                            keyId = "numpad_right_2",
                            registry = registry,
                            label = "空白",
                            palette = palette,
                            height = rowH,
                            modifier = Modifier.weight(0.95f),
                            icon = Icons.Default.SpaceBar,
                            contentDesc = "Space"
                        ) { onHaptic(); controller.onSpaceOrConvert() }
                        else -> ActionKey(
                            keyId = "numpad_right_3",
                            registry = registry,
                            label = "改行",
                            palette = palette,
                            height = rowH,
                            modifier = Modifier.weight(0.95f),
                            isAccent = true,
                            icon = Icons.AutoMirrored.Filled.KeyboardReturn,
                            contentDesc = "Enter"
                        ) { onHaptic(); controller.onEnter() }
                    }
                }
            }
        }
    }
}

@Composable
private fun PetalKeyButton(
    keyId: String,
    registry: KeyboardSurfaceRegistry,
    spec: PetalKeySpec,
    settings: SumireSettings,
    palette: KeyboardSkinPalette,
    height: androidx.compose.ui.unit.Dp,
    modifier: Modifier = Modifier,
    onActiveChanged: (Boolean) -> Unit,
    onStageEntryHaptic: () -> Unit,
    onCommitChar: (String) -> Unit
) {
    val density = LocalDensity.current
    val centerRadiusPx = remember(settings.flickSensitivityDp, density.density) {
        PetalGestureResolver.defaultCenterRadiusPx(settings.flickSensitivityDp, density.density)
    }
    val resolver = remember(centerRadiusPx) {
        PetalGestureResolver(centerRadiusPx = centerRadiusPx)
    }
    var petalState by remember(keyId) { mutableStateOf<PetalGestureState?>(null) }

    Box(
        modifier = modifier
            .height(height)
            .zIndex(if (petalState != null) 30f else 0f)
    ) {
        val isPressed = petalState != null
        Box(
            modifier = Modifier
                .matchParentSize()
                .clip(RoundedCornerShape(10.dp))
                .background(if (isPressed) palette.keyPressedBg else palette.keyBg)
                .border(0.8.dp, palette.border, RoundedCornerShape(10.dp))
                .registerSurfaceKey(
                    registry = registry,
                    keyId = keyId,
                    onDown = {
                        petalState = resolver.onDown()
                        onActiveChanged(true)
                    },
                    onMove = { dx, dy ->
                        val moveRes = resolver.onMove(dx, dy, spec)
                        petalState = moveRes.state
                        if (moveRes.stageChanged) {
                            onStageEntryHaptic()
                        }
                    },
                    onUp = { dx, dy ->
                        val committed = resolver.onUp(dx, dy, spec)
                        petalState = null
                        onActiveChanged(false)
                        if (committed != null) {
                            onCommitChar(committed)
                        }
                    },
                    onCancel = {
                        petalState = null
                        onActiveChanged(false)
                        resolver.reset()
                    }
                )
                .semantics(mergeDescendants = true) {
                    contentDescription = spec.label
                    onClick {
                        onCommitChar(spec.layoutForStage(0).center)
                        true
                    }
                }
                .testTag("petal_key_${spec.id}"),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopEnd)
                    .padding(top = 4.dp, end = 5.dp)
                    .size(5.dp)
                    .clip(CircleShape)
                    .background(
                        if (spec.supportsModifierCycle) palette.accentBg.copy(alpha = 0.7f)
                        else palette.subText.copy(alpha = 0.45f)
                    )
            )
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = spec.label,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Medium,
                    color = palette.keyText
                )
                if (spec.subHint.isNotEmpty()) {
                    Text(
                        text = spec.subHint,
                        fontSize = 9.sp,
                        color = palette.subText,
                        maxLines = 1
                    )
                }
            }
        }

        val activeState = petalState
        if (activeState != null) {
            PetalRadialOverlay(
                spec = spec,
                gestureState = activeState,
                palette = palette,
                modifier = Modifier.align(Alignment.Center)
            )
        }
    }
}

@Composable
private fun PetalRadialOverlay(
    spec: PetalKeySpec,
    gestureState: PetalGestureState,
    palette: KeyboardSkinPalette,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val overlaySizeDp = 196.dp
    val overlaySizePx = with(density) { overlaySizeDp.roundToPx() }
    val petalRadiusPx = with(density) { 62.dp.toPx() }
    val layout = spec.layoutForStage(gestureState.stageIndex)

    val petalAngles = listOf(
        PetalZone.PETAL_LEFT to 182f,
        PetalZone.PETAL_UP_LEFT to 226f,
        PetalZone.PETAL_UP to 270f,
        PetalZone.PETAL_UP_RIGHT to 314f,
        PetalZone.PETAL_RIGHT to 358f
    )

    // Measure as zero-layout-footprint centered overlay so row/key dimensions never shift
    Box(
        modifier = modifier.layout { measurable, _ ->
            val placeable = measurable.measure(Constraints.fixed(overlaySizePx, overlaySizePx))
            layout(0, 0) {
                placeable.place(-overlaySizePx / 2, -overlaySizePx / 2)
            }
        }
    ) {
        Box(
            modifier = Modifier
                .size(overlaySizeDp)
                .testTag("petal_overlay_${spec.id}")
        ) {
            Canvas(modifier = Modifier.fillMaxSize()) {
                val center = Offset(size.width / 2f, size.height / 2f)
                val outerR = size.minDimension * 0.46f
                val sectorStroke = 1.5.dp.toPx()

                // Soft circular radial flower backdrop
                drawCircle(
                    color = palette.candidateBarBg.copy(alpha = 0.96f),
                    radius = outerR,
                    center = center
                )
                drawCircle(
                    color = palette.border,
                    radius = outerR,
                    center = center,
                    style = Stroke(width = sectorStroke)
                )

                // Highlight bottom modifier sector arc [20°, 160°]
                val arcTopLeft = Offset(center.x - outerR, center.y - outerR)
                val arcSize = Size(outerR * 2f, outerR * 2f)
                drawArc(
                    color = if (gestureState.activeZone == PetalZone.MODIFIER_SECTOR) {
                        palette.accentBg.copy(alpha = 0.35f)
                    } else {
                        palette.specialKeyBg.copy(alpha = 0.32f)
                    },
                    startAngle = PetalGestureResolver.MODIFIER_MIN_DEG,
                    sweepAngle = PetalGestureResolver.MODIFIER_MAX_DEG - PetalGestureResolver.MODIFIER_MIN_DEG,
                    useCenter = true,
                    topLeft = arcTopLeft,
                    size = arcSize
                )

                // Radial sector separator lines for 5 upper petals & bottom modifier zone
                val boundaries = listOf(20f, 160f, 204f, 248f, 292f, 336f)
                boundaries.forEach { deg ->
                    val rad = deg * PI / 180.0
                    val end = Offset(
                        x = center.x + (outerR * cos(rad)).toFloat(),
                        y = center.y + (outerR * sin(rad)).toFloat()
                    )
                    drawLine(
                        color = palette.border.copy(alpha = 0.45f),
                        start = center,
                        end = end,
                        strokeWidth = 1.dp.toPx()
                    )
                }
            }

            // 5 upper radial petals
            petalAngles.forEach { (zone, deg) ->
                val rad = deg * PI / 180.0
                val dx = (petalRadiusPx * cos(rad)).roundToInt()
                val dy = (petalRadiusPx * sin(rad)).roundToInt()
                val selected = gestureState.activeZone == zone
                val ch = layout.charFor(zone).orEmpty()

                Surface(
                    color = if (selected) palette.accentBg else palette.keyBg,
                    shape = CircleShape,
                    shadowElevation = if (selected) 6.dp else 2.dp,
                    border = androidx.compose.foundation.BorderStroke(
                        width = if (selected) 1.5.dp else 0.8.dp,
                        color = if (selected) palette.accentBg else palette.border
                    ),
                    modifier = Modifier
                        .align(Alignment.Center)
                        .offset { IntOffset(dx, dy) }
                        .size(if (selected) 44.dp else 38.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = ch,
                            fontSize = if (selected) 20.sp else 16.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) palette.accentText else palette.keyText
                        )
                    }
                }
            }

            // Center circle (updates dynamically per modifier stage, e.g. た -> っ)
            val centerSelected = gestureState.activeZone == PetalZone.CENTER
            Surface(
                color = if (centerSelected) palette.accentBg else palette.keyBg,
                shape = CircleShape,
                shadowElevation = 4.dp,
                border = androidx.compose.foundation.BorderStroke(
                    width = 1.2.dp,
                    color = if (centerSelected) palette.accentBg else palette.border
                ),
                modifier = Modifier
                    .align(Alignment.Center)
                    .size(46.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = layout.center,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (centerSelected) palette.accentText else palette.keyText
                    )
                }
            }

            // Bottom wide modifier sector pill (゛゜小)
            val modSelected = gestureState.activeZone == PetalZone.MODIFIER_SECTOR
            val modOffsetY = with(density) { 54.dp.roundToPx() }
            Surface(
                color = if (modSelected) palette.accentBg else palette.specialKeyBg,
                shape = RoundedCornerShape(16.dp),
                shadowElevation = if (modSelected) 6.dp else 2.dp,
                border = androidx.compose.foundation.BorderStroke(
                    width = if (modSelected) 1.5.dp else 0.8.dp,
                    color = if (modSelected) palette.accentBg else palette.border
                ),
                modifier = Modifier
                    .align(Alignment.Center)
                    .offset { IntOffset(0, modOffsetY) }
                    .widthIn(min = 84.dp)
                    .height(32.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Text(
                        text = if (spec.supportsModifierCycle) "゛゜小" else "取消",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = when {
                            modSelected -> palette.accentText
                            spec.supportsModifierCycle -> palette.keyText
                            else -> palette.subText
                        }
                    )
                    if (spec.supportsModifierCycle) {
                        Row(horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                            for (i in 0 until spec.stageCount) {
                                Box(
                                    modifier = Modifier
                                        .size(6.dp)
                                        .clip(CircleShape)
                                        .background(
                                            if (i == gestureState.stageIndex) {
                                                if (modSelected) palette.accentText else palette.accentBg
                                            } else {
                                                (if (modSelected) palette.accentText else palette.subText).copy(alpha = 0.35f)
                                            }
                                        )
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun FlickKeyButton(
    keyId: String,
    registry: KeyboardSurfaceRegistry,
    model: FlickKeyModel,
    settings: SumireSettings,
    palette: KeyboardSkinPalette,
    height: androidx.compose.ui.unit.Dp,
    modifier: Modifier = Modifier,
    onCommitChar: (String) -> Unit
) {
    val density = LocalDensity.current
    val thresholdPx = with(density) { settings.flickSensitivityDp.dp.toPx() }
    var activeDir by remember { mutableStateOf<FlickDirection?>(null) }

    Box(
        modifier = modifier
            .height(height)
            .zIndex(if (activeDir != null) 10f else 0f)
    ) {
        val isPressed = activeDir != null
        Box(
            modifier = Modifier
                .matchParentSize()
                .clip(RoundedCornerShape(10.dp))
                .background(if (isPressed) palette.keyPressedBg else palette.keyBg)
                .border(0.8.dp, palette.border, RoundedCornerShape(10.dp))
                .registerSurfaceKey(
                    registry = registry,
                    keyId = keyId,
                    onDown = { activeDir = FlickDirection.CENTER },
                    onMove = { dx, dy -> activeDir = resolveFlickDir(dx, dy, thresholdPx) },
                    onUp = { dx, dy ->
                        val dir = resolveFlickDir(dx, dy, thresholdPx)
                        activeDir = null
                        onCommitChar(model.charFor(dir))
                    },
                    onCancel = { activeDir = null }
                )
                .semantics(mergeDescendants = true) {
                    contentDescription = model.label
                    onClick {
                        onCommitChar(model.center)
                        true
                    }
                }
                .testTag("flick_key_${model.label}"),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(
                    text = model.label,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Medium,
                    color = palette.keyText
                )
                if (model.subHint.isNotEmpty()) {
                    Text(
                        text = model.subHint,
                        fontSize = 9.sp,
                        color = palette.subText,
                        maxLines = 1
                    )
                }
            }
        }

        // Floating flick preview bubble
        if (settings.showKeyPopup && activeDir != null) {
            val previewChar = model.charFor(activeDir!!)
            val offsetDp = when (activeDir!!) {
                FlickDirection.CENTER -> IntOffset(0, -135)
                FlickDirection.LEFT -> IntOffset(-90, -110)
                FlickDirection.UP -> IntOffset(0, -170)
                FlickDirection.RIGHT -> IntOffset(90, -110)
                FlickDirection.DOWN -> IntOffset(0, -40)
            }
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset { offsetDp }
                    .size(48.dp)
                    .shadow(8.dp, RoundedCornerShape(12.dp))
                    .clip(RoundedCornerShape(12.dp))
                    .background(palette.popupBg),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = previewChar,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.popupText
                )
            }
        }
    }
}

private fun resolveFlickDir(dx: Float, dy: Float, thresholdPx: Float): FlickDirection {
    if (abs(dx) < thresholdPx && abs(dy) < thresholdPx) return FlickDirection.CENTER
    return if (abs(dx) > abs(dy)) {
        if (dx < 0) FlickDirection.LEFT else FlickDirection.RIGHT
    } else {
        if (dy < 0) FlickDirection.UP else FlickDirection.DOWN
    }
}

@Composable
private fun QwertyKeyboardGrid(
    state: KeyboardUiState,
    settings: SumireSettings,
    palette: KeyboardSkinPalette,
    controller: KeyboardController,
    onHaptic: () -> Unit,
    onStageEntryHaptic: () -> Unit,
    onStrongHaptic: () -> Unit
) {
    val subMode = state.qwertySubMode
    val isSymbolMode = subMode != QwertySubMode.LETTERS
    val showNumberRow = settings.showQwertyNumberRow || isSymbolMode
    val rowH = if (showNumberRow) {
        (settings.keyHeightDp * 0.80f).coerceAtLeast(38f).dp
    } else {
        (settings.keyHeightDp * 0.88f).coerceAtLeast(40f).dp
    }
    val numRowH = (settings.keyHeightDp * 0.72f).coerceAtLeast(34f).dp
    val upper = state.isShift || state.isCapsLock

    KeyboardTouchSurface(settings = settings) { registry ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            verticalArrangement = Arrangement.spacedBy(if (showNumberRow) 4.dp else 5.dp)
        ) {
            // Optional Row 0: 1..0 Number Row (always shown in symbol mode or when enabled in settings)
            if (showNumberRow) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("qwerty_number_row"),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    QwertyLayoutSpec.NUMBER_ROW.forEach { digit ->
                        QwertyCharKey(
                            keyId = "qwerty_num_$digit",
                            registry = registry,
                            label = digit.toString(),
                            palette = palette,
                            height = numRowH,
                            modifier = Modifier.weight(1f)
                        ) {
                            onHaptic()
                            controller.onQwertyDigitChar(digit)
                        }
                    }
                }
            }

            if (!isSymbolMode) {
                // Row 1 (q..p)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    QwertyLayoutSpec.LETTER_ROW_1.forEach { ch ->
                        val display = if (upper && state.mode == KeyboardInputMode.QWERTY_ENGLISH) ch.uppercaseChar() else ch
                        QwertyCharKey("qwerty_r1_$ch", registry, display.toString(), palette, rowH, Modifier.weight(1f)) {
                            onHaptic()
                            controller.onRomajiChar(display)
                        }
                    }
                }
                // Row 2 (a..l)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    QwertyLayoutSpec.LETTER_ROW_2.forEach { ch ->
                        val display = if (upper && state.mode == KeyboardInputMode.QWERTY_ENGLISH) ch.uppercaseChar() else ch
                        QwertyCharKey("qwerty_r2_$ch", registry, display.toString(), palette, rowH, Modifier.weight(1f)) {
                            onHaptic()
                            controller.onRomajiChar(display)
                        }
                    }
                }
                // Row 3 (Shift + z..m + , + . + Delete)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    ActionKey(
                        keyId = "qwerty_shift",
                        registry = registry,
                        label = if (state.isCapsLock) "CAPS" else "⇧",
                        palette = palette,
                        height = rowH,
                        modifier = Modifier.weight(1.15f),
                        isAccent = state.isShift || state.isCapsLock,
                        icon = Icons.Default.KeyboardCapslock,
                        contentDesc = "Shift"
                    ) { onHaptic(); controller.toggleShift() }

                    QwertyLayoutSpec.LETTER_ROW_3.forEach { ch ->
                        val display = if (upper && state.mode == KeyboardInputMode.QWERTY_ENGLISH) ch.uppercaseChar() else ch
                        QwertyCharKey("qwerty_r3_$ch", registry, display.toString(), palette, rowH, Modifier.weight(1f)) {
                            onHaptic()
                            controller.onRomajiChar(display)
                        }
                    }

                    val commaOut = QwertyLayoutSpec.resolvePunctuationOutput(state.mode, subMode, ",")
                    QwertyCharKey(
                        keyId = "qwerty_comma",
                        registry = registry,
                        label = commaOut,
                        palette = palette,
                        height = rowH,
                        modifier = Modifier.weight(1f)
                    ) {
                        onHaptic()
                        if (state.mode == KeyboardInputMode.QWERTY_ROMAJI) {
                            controller.onRomajiChar(',')
                        } else {
                            controller.onQwertySymbolChar(",")
                        }
                    }

                    val periodOut = QwertyLayoutSpec.resolvePunctuationOutput(state.mode, subMode, ".")
                    QwertyCharKey(
                        keyId = "qwerty_period",
                        registry = registry,
                        label = periodOut,
                        palette = palette,
                        height = rowH,
                        modifier = Modifier.weight(1f)
                    ) {
                        onHaptic()
                        if (state.mode == KeyboardInputMode.QWERTY_ROMAJI) {
                            controller.onRomajiChar('.')
                        } else {
                            controller.onQwertySymbolChar(".")
                        }
                    }

                    DeleteActionKey(
                        keyId = "qwerty_delete",
                        registry = registry,
                        hasComposingText = state.fullComposingDisplay.isNotEmpty(),
                        settings = settings,
                        palette = palette,
                        height = rowH,
                        modifier = Modifier.weight(1.25f),
                        controller = controller,
                        onNormalHaptic = onHaptic,
                        onStageEntryHaptic = onStageEntryHaptic,
                        onStrongHaptic = onStrongHaptic
                    )
                }
            } else {
                val symRows = QwertyLayoutSpec.symbolRowsFor(subMode)
                val pageTag = if (subMode == QwertySubMode.SYMBOLS_PAGE_1) "p1" else "p2"
                // Symbol Row 1 (10 keys)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .testTag("qwerty_symbol_grid"),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    symRows[0].forEachIndexed { colIdx, sym ->
                        QwertyCharKey(
                            keyId = "qwerty_sym_${pageTag}_0_$colIdx",
                            registry = registry,
                            label = sym,
                            palette = palette,
                            height = rowH,
                            modifier = Modifier.weight(1f)
                        ) {
                            onHaptic()
                            controller.onQwertySymbolChar(sym)
                        }
                    }
                }
                // Symbol Row 2 (9 keys)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    symRows[1].forEachIndexed { colIdx, sym ->
                        QwertyCharKey(
                            keyId = "qwerty_sym_${pageTag}_1_$colIdx",
                            registry = registry,
                            label = sym,
                            palette = palette,
                            height = rowH,
                            modifier = Modifier.weight(1f)
                        ) {
                            onHaptic()
                            controller.onQwertySymbolChar(sym)
                        }
                    }
                }
                // Symbol Row 3 (Page 1/2 toggle + 9 keys incl. , and . + Delete)
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    val pageLabel = QwertyLayoutSpec.symbolPageBadge(subMode)
                    ActionKey(
                        keyId = "qwerty_sym_page_toggle",
                        registry = registry,
                        label = pageLabel,
                        palette = palette,
                        height = rowH,
                        modifier = Modifier
                            .weight(1.15f)
                            .testTag("qwerty_symbol_page_button"),
                        isAccent = subMode == QwertySubMode.SYMBOLS_PAGE_2,
                        fontSize = 11.sp,
                        contentDesc = "Switch symbol page ($pageLabel)"
                    ) { onHaptic(); controller.toggleQwertySymbolPage() }

                    symRows[2].forEachIndexed { colIdx, sym ->
                        QwertyCharKey(
                            keyId = "qwerty_sym_${pageTag}_2_$colIdx",
                            registry = registry,
                            label = sym,
                            palette = palette,
                            height = rowH,
                            modifier = Modifier.weight(1f)
                        ) {
                            onHaptic()
                            controller.onQwertySymbolChar(sym)
                        }
                    }

                    DeleteActionKey(
                        keyId = "qwerty_sym_delete",
                        registry = registry,
                        hasComposingText = state.fullComposingDisplay.isNotEmpty(),
                        settings = settings,
                        palette = palette,
                        height = rowH,
                        modifier = Modifier.weight(1.25f),
                        controller = controller,
                        onNormalHaptic = onHaptic,
                        onStageEntryHaptic = onStageEntryHaptic,
                        onStrongHaptic = onStrongHaptic
                    )
                }
            }

            // Row 4 (Bottom Utility Row: Layout | Romaji/ABC | Space | Convert | Symbol | <- | -> | Enter)
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                QwertyLayoutSpec.bottomUtilityRowKeys(
                    currentMode = state.mode,
                    enabledModes = state.enabledModes,
                    abcOffRomajiBehavior = settings.qwertyAbcOffRomajiBehavior
                ).forEach { keyKind ->
                    when (keyKind) {
                        QwertyBottomKeyKind.LAYOUT_SWITCH -> {
                            val nextModeLabel = InputModeManager.modeSwitchLabel(state.mode, state.enabledModes)
                            ActionKey(
                                keyId = "qwerty_mode",
                                registry = registry,
                                label = nextModeLabel,
                                palette = palette,
                                height = rowH,
                                modifier = Modifier
                                    .weight(1.0f)
                                    .testTag("qwerty_mode_button"),
                                fontSize = if (nextModeLabel.length >= 4) 10.sp else 11.5.sp,
                                contentDesc = "Switch mode to $nextModeLabel"
                            ) { onHaptic(); controller.cycleMode() }
                        }

                        QwertyBottomKeyKind.ROMAJI_ABC_TOGGLE -> {
                            val toggleLabel = QwertyLayoutSpec.romajiEnglishToggleLabel(
                                currentMode = state.mode,
                                enabledModes = state.enabledModes,
                                abcOffRomajiBehavior = settings.qwertyAbcOffRomajiBehavior
                            )
                            ActionKey(
                                keyId = "qwerty_romaji_abc",
                                registry = registry,
                                label = toggleLabel,
                                palette = palette,
                                height = rowH,
                                modifier = Modifier
                                    .weight(1.0f)
                                    .testTag("qwerty_romaji_abc_button"),
                                fontSize = if (toggleLabel.length >= 4) 10.sp else 11.5.sp,
                                contentDesc = "Switch from ${state.mode.shortLabel} to $toggleLabel"
                            ) { onHaptic(); controller.toggleQwertyRomajiEnglish() }
                        }

                        QwertyBottomKeyKind.SPACE -> {
                            ActionKey(
                                keyId = "qwerty_space",
                                registry = registry,
                                label = "空白",
                                palette = palette,
                                height = rowH,
                                modifier = Modifier
                                    .weight(1.35f)
                                    .testTag("qwerty_space_button"),
                                isSpecial = false,
                                fontSize = 12.sp,
                                contentDesc = "Space"
                            ) { onHaptic(); controller.onQwertySpace() }
                        }

                        QwertyBottomKeyKind.CONVERT -> {
                            val hasComposing = state.fullComposingDisplay.isNotEmpty()
                            ActionKey(
                                keyId = "qwerty_convert",
                                registry = registry,
                                label = "変換",
                                palette = palette,
                                height = rowH,
                                modifier = Modifier
                                    .weight(1.05f)
                                    .testTag("qwerty_convert_button"),
                                isAccent = hasComposing,
                                fontSize = 12.sp,
                                contentDesc = "Convert composing text"
                            ) { onHaptic(); controller.onQwertyConvert() }
                        }

                        QwertyBottomKeyKind.SYMBOL_TOGGLE -> {
                            val returnLabel = QwertyLayoutSpec.returnToLettersLabel(state.mode)
                            ActionKey(
                                keyId = "qwerty_symbol_toggle",
                                registry = registry,
                                label = if (isSymbolMode) returnLabel else "!#1",
                                palette = palette,
                                height = rowH,
                                modifier = Modifier
                                    .weight(1.0f)
                                    .testTag("qwerty_symbol_toggle_button"),
                                isAccent = isSymbolMode,
                                fontSize = 11.5.sp,
                                contentDesc = if (isSymbolMode) "Return to $returnLabel letters" else "Switch to QWERTY symbols"
                            ) { onHaptic(); controller.toggleQwertySymbolMode() }
                        }

                        QwertyBottomKeyKind.CURSOR_LEFT -> {
                            ActionKey(
                                keyId = "qwerty_cursor_left",
                                registry = registry,
                                label = "←",
                                palette = palette,
                                height = rowH,
                                modifier = Modifier
                                    .weight(0.78f)
                                    .testTag("qwerty_cursor_left_button"),
                                icon = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                                iconSize = 18.dp,
                                contentDesc = "Move cursor left"
                            ) { onHaptic(); controller.moveCursor(-1) }
                        }

                        QwertyBottomKeyKind.CURSOR_RIGHT -> {
                            ActionKey(
                                keyId = "qwerty_cursor_right",
                                registry = registry,
                                label = "→",
                                palette = palette,
                                height = rowH,
                                modifier = Modifier
                                    .weight(0.78f)
                                    .testTag("qwerty_cursor_right_button"),
                                icon = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                                iconSize = 18.dp,
                                contentDesc = "Move cursor right"
                            ) { onHaptic(); controller.moveCursor(1) }
                        }

                        QwertyBottomKeyKind.ENTER -> {
                            ActionKey(
                                keyId = "qwerty_enter",
                                registry = registry,
                                label = "↵",
                                palette = palette,
                                height = rowH,
                                modifier = Modifier
                                    .weight(1.14f)
                                    .testTag("qwerty_enter_button"),
                                isAccent = true,
                                icon = Icons.AutoMirrored.Filled.KeyboardReturn,
                                contentDesc = "Enter"
                            ) { onHaptic(); controller.onEnter() }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QwertyCharKey(
    keyId: String,
    registry: KeyboardSurfaceRegistry,
    label: String,
    palette: KeyboardSkinPalette,
    height: androidx.compose.ui.unit.Dp,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    var pressCount by remember(keyId) { mutableIntStateOf(0) }
    val isPressed = pressCount > 0
    Box(
        modifier = modifier
            .height(height)
            .clip(RoundedCornerShape(8.dp))
            .background(if (isPressed) palette.keyPressedBg else palette.keyBg)
            .border(0.7.dp, palette.border, RoundedCornerShape(8.dp))
            .registerSurfaceKey(
                registry = registry,
                keyId = keyId,
                onDown = { pressCount++ },
                onUp = { _, _ ->
                    pressCount = (pressCount - 1).coerceAtLeast(0)
                    onClick()
                },
                onCancel = {
                    pressCount = (pressCount - 1).coerceAtLeast(0)
                }
            )
            .semantics(mergeDescendants = true) {
                contentDescription = label
                onClick {
                    onClick()
                    true
                }
            }
            .testTag("qwerty_key_$label"),
        contentAlignment = Alignment.Center
    ) {
        Text(
            text = label,
            fontSize = 18.sp,
            fontWeight = FontWeight.Medium,
            color = palette.keyText
        )
    }
}

@Composable
private fun GojuonKeyboardGrid(
    state: KeyboardUiState,
    settings: SumireSettings,
    palette: KeyboardSkinPalette,
    controller: KeyboardController,
    onHaptic: () -> Unit,
    onStageEntryHaptic: () -> Unit,
    onStrongHaptic: () -> Unit
) {
    val rows = listOf(
        listOf("わ", "ら", "や", "ま", "は", "な", "た", "さ", "か", "あ"),
        listOf("を", "り", "ー", "み", "ひ", "に", "ち", "し", "き", "い"),
        listOf("ん", "る", "ゆ", "む", "ふ", "ぬ", "つ", "す", "く", "う"),
        listOf("、", "れ", "゛", "め", "へ", "ね", "て", "せ", "け", "え"),
        listOf("。", "ろ", "よ", "も", "ほ", "の", "と", "そ", "こ", "お")
    )
    val rowH = (settings.keyHeightDp * 0.78f).coerceAtLeast(36f).dp
    KeyboardTouchSurface(settings = settings) { registry ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            rows.forEachIndexed { rowIdx, row ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(3.dp)) {
                    row.forEachIndexed { colIdx, ch ->
                        QwertyCharKey("gojuon_${rowIdx}_$colIdx", registry, ch, palette, rowH, Modifier.weight(1f)) {
                            onHaptic()
                            if (ch == "゛") controller.onDakutenCycle() else controller.onTenKeyCharacter(ch)
                        }
                    }
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                val nextModeLabel = InputModeManager.modeSwitchLabel(state.mode, state.enabledModes)
                ActionKey(
                    keyId = "gojuon_mode",
                    registry = registry,
                    label = nextModeLabel,
                    palette = palette,
                    height = rowH,
                    modifier = Modifier
                        .weight(1.3f)
                        .testTag("gojuon_mode_button"),
                    contentDesc = "Switch mode to $nextModeLabel"
                ) {
                    onHaptic(); controller.cycleMode()
                }
                ActionKey("gojuon_space", registry, "変換 / 空白", palette, rowH, Modifier.weight(2.6f), isSpecial = false, contentDesc = "Space") {
                    onHaptic(); controller.onSpaceOrConvert()
                }
                DeleteActionKey(
                    keyId = "gojuon_delete",
                    registry = registry,
                    hasComposingText = state.fullComposingDisplay.isNotEmpty(),
                    settings = settings,
                    palette = palette,
                    height = rowH,
                    modifier = Modifier.weight(1.2f),
                    controller = controller,
                    onNormalHaptic = onHaptic,
                    onStageEntryHaptic = onStageEntryHaptic,
                    onStrongHaptic = onStrongHaptic
                )
                ActionKey("gojuon_enter", registry, "改行", palette, rowH, Modifier.weight(1.3f), isAccent = true, icon = Icons.AutoMirrored.Filled.KeyboardReturn, contentDesc = "Enter") {
                    onHaptic(); controller.onEnter()
                }
            }
        }
    }
}

@Composable
private fun CustomFreeFlickGrid(
    state: KeyboardUiState,
    settings: SumireSettings,
    palette: KeyboardSkinPalette,
    controller: KeyboardController,
    onHaptic: () -> Unit,
    onStageEntryHaptic: () -> Unit,
    onStrongHaptic: () -> Unit
) {
    val active = state.activeCustomKeyboard
    val cols = active?.columns?.coerceIn(2, 6) ?: 3
    val keys = state.customKeys.ifEmpty { defaultCustomTemplateKeys() }
    val rowH = settings.keyHeightDp.dp

    KeyboardTouchSurface(settings = settings) { registry ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 5.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            keys.chunked(cols).forEachIndexed { rowIdx, rowKeys ->
                Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                    rowKeys.forEachIndexed { colIdx, spec ->
                        val model = FlickKeyModel(
                            label = spec.label,
                            center = spec.tapOutput,
                            left = spec.flickLeft,
                            up = spec.flickUp,
                            right = spec.flickRight,
                            down = spec.flickDown,
                            subHint = listOf(spec.flickLeft, spec.flickUp, spec.flickRight, spec.flickDown)
                                .filter { it.isNotBlank() }
                                .joinToString("")
                        )
                        FlickKeyButton(
                            keyId = "custom_key_${rowIdx}_$colIdx",
                            registry = registry,
                            model = model,
                            settings = settings,
                            palette = palette,
                            height = rowH,
                            modifier = Modifier.weight(1f),
                            onCommitChar = { ch ->
                                onHaptic()
                                controller.onTenKeyCharacter(ch)
                            }
                        )
                    }
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(5.dp)) {
                val nextModeLabel = InputModeManager.modeSwitchLabel(state.mode, state.enabledModes)
                ActionKey(
                    keyId = "custom_mode",
                    registry = registry,
                    label = nextModeLabel,
                    palette = palette,
                    height = rowH,
                    modifier = Modifier
                        .weight(1f)
                        .testTag("custom_mode_button"),
                    contentDesc = "Switch mode to $nextModeLabel"
                ) {
                    onHaptic(); controller.cycleMode()
                }
                ActionKey("custom_space", registry, "変換 / 空白", palette, rowH, Modifier.weight(2f), isSpecial = false, contentDesc = "Space") {
                    onHaptic(); controller.onSpaceOrConvert()
                }
                DeleteActionKey(
                    keyId = "custom_delete",
                    registry = registry,
                    hasComposingText = state.fullComposingDisplay.isNotEmpty(),
                    settings = settings,
                    palette = palette,
                    height = rowH,
                    modifier = Modifier.weight(1f),
                    controller = controller,
                    onNormalHaptic = onHaptic,
                    onStageEntryHaptic = onStageEntryHaptic,
                    onStrongHaptic = onStrongHaptic
                )
                ActionKey("custom_enter", registry, "確定", palette, rowH, Modifier.weight(1f), isAccent = true, icon = Icons.AutoMirrored.Filled.KeyboardReturn, contentDesc = "Enter") {
                    onHaptic(); controller.onEnter()
                }
            }
        }
    }
}

fun defaultCustomTemplateKeys(): List<CustomKeySpec> = listOf(
    CustomKeySpec(0, "あ", "あ", "い", "う", "え", "お"),
    CustomKeySpec(1, "か", "か", "き", "く", "け", "こ"),
    CustomKeySpec(2, "さ", "さ", "し", "す", "せ", "そ"),
    CustomKeySpec(3, "た", "た", "ち", "つ", "て", "と"),
    CustomKeySpec(4, "な", "な", "に", "ぬ", "ね", "の"),
    CustomKeySpec(5, "は", "は", "ひ", "ふ", "へ", "ほ"),
    CustomKeySpec(6, "ま", "ま", "み", "む", "め", "も"),
    CustomKeySpec(7, "や", "や", "「", "ゆ", "」", "よ"),
    CustomKeySpec(8, "ら", "ら", "り", "る", "れ", "ろ")
)

@Composable
private fun DeleteActionKey(
    keyId: String,
    registry: KeyboardSurfaceRegistry,
    hasComposingText: Boolean,
    settings: SumireSettings,
    palette: KeyboardSkinPalette,
    height: androidx.compose.ui.unit.Dp,
    modifier: Modifier = Modifier,
    controller: KeyboardController,
    onNormalHaptic: () -> Unit,
    onStageEntryHaptic: () -> Unit,
    onStrongHaptic: () -> Unit
) {
    val density = LocalDensity.current
    val (shortThresholdPx, longThresholdPx) = remember(
        settings.flickSensitivityDp,
        settings.deleteKeyLongFlickExtraDp,
        density.density
    ) {
        DeleteKeyTwoStageDetector.computeThresholdsPx(
            flickSensitivityDp = settings.flickSensitivityDp,
            extraDp = settings.deleteKeyLongFlickExtraDp,
            density = density.density
        )
    }
    val detector = remember(density.density) {
        DeleteKeyTwoStageDetector(exitHysteresisPx = with(density) { 12.dp.toPx() })
    }
    var activeStage by remember { mutableStateOf<DeleteKeyFlickStage?>(null) }

    Box(
        modifier = modifier
            .height(height)
            .zIndex(if (activeStage != null) 20f else 0f)
    ) {
        val isPressed = activeStage != null
        val isLong = activeStage?.isLongStage == true
        val bg = when {
            isLong -> palette.accentBg
            isPressed -> palette.keyPressedBg
            else -> palette.specialKeyBg
        }
        val fg = if (isLong) palette.accentText else palette.keyText

        Box(
            modifier = Modifier
                .matchParentSize()
                .clip(RoundedCornerShape(10.dp))
                .background(bg)
                .border(0.8.dp, palette.border, RoundedCornerShape(10.dp))
                .registerSurfaceKey(
                    registry = registry,
                    keyId = keyId,
                    onDown = {
                        detector.onDown()
                        activeStage = DeleteKeyFlickStage.TAP
                    },
                    onMove = { dx, dy ->
                        val moveRes = detector.onMove(
                            deltaX = dx,
                            deltaY = dy,
                            shortThresholdPx = shortThresholdPx,
                            longThresholdPx = longThresholdPx,
                            allowLeft = settings.deleteKeyFlickLeft,
                            allowUp = settings.deleteKeyFlickUp,
                            allowDown = settings.deleteKeyFlickDown
                        )
                        activeStage = moveRes.stage
                        if (moveRes.enteredLongStage) {
                            onStageEntryHaptic()
                        }
                    },
                    onUp = { dx, dy ->
                        val finalStage = detector.onUp(
                            deltaX = dx,
                            deltaY = dy,
                            shortThresholdPx = shortThresholdPx,
                            longThresholdPx = longThresholdPx,
                            allowLeft = settings.deleteKeyFlickLeft,
                            allowUp = settings.deleteKeyFlickUp,
                            allowDown = settings.deleteKeyFlickDown
                        )
                        activeStage = null
                        controller.onDeleteGesture(
                            stage = finalStage,
                            onNormalHaptic = onNormalHaptic,
                            onStrongHaptic = onStrongHaptic
                        )
                    },
                    onCancel = {
                        activeStage = null
                        detector.onDown()
                    }
                )
                .semantics(mergeDescendants = true) {
                    contentDescription = "Backspace"
                    onClick {
                        controller.onDeleteGesture(
                            stage = DeleteKeyFlickStage.TAP,
                            onNormalHaptic = onNormalHaptic,
                            onStrongHaptic = onStrongHaptic
                        )
                        true
                    }
                }
                .testTag("delete_action_key"),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = Icons.AutoMirrored.Filled.Backspace,
                contentDescription = "Backspace",
                tint = fg,
                modifier = Modifier.size(20.dp)
            )
        }

        val popupLabel = if (settings.showKeyPopup) {
            deleteStagePopupLabel(activeStage, hasComposingText)
        } else null
        if (popupLabel != null) {
            val offsetPx = when (activeStage) {
                DeleteKeyFlickStage.SHORT_LEFT -> IntOffset(-72, -110)
                DeleteKeyFlickStage.LONG_LEFT -> IntOffset(-110, -116)
                DeleteKeyFlickStage.SHORT_UP -> IntOffset(0, -155)
                DeleteKeyFlickStage.LONG_UP -> IntOffset(-16, -180)
                DeleteKeyFlickStage.SHORT_DOWN -> IntOffset(0, -48)
                else -> IntOffset(0, -120)
            }
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset { offsetPx }
                    .widthIn(min = 68.dp)
                    .height(42.dp)
                    .shadow(8.dp, RoundedCornerShape(12.dp))
                    .clip(RoundedCornerShape(12.dp))
                    .background(if (isLong) palette.accentBg else palette.popupBg)
                    .padding(horizontal = 10.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = popupLabel,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.popupText,
                    maxLines = 1
                )
            }
        }
    }
}

private fun deleteStagePopupLabel(
    stage: DeleteKeyFlickStage?,
    hasComposingText: Boolean
): String? = when (stage) {
    DeleteKeyFlickStage.SHORT_LEFT -> if (hasComposingText) "変換消去" else "単語消去"
    DeleteKeyFlickStage.LONG_LEFT -> if (hasComposingText) "未確定全消去" else "全消去"
    DeleteKeyFlickStage.SHORT_UP -> if (hasComposingText) null else "後方単語消去"
    DeleteKeyFlickStage.LONG_UP -> if (hasComposingText) null else "以降全消去"
    DeleteKeyFlickStage.SHORT_DOWN -> "元に戻す"
    else -> null
}

private fun performStrongDeleteHaptic(context: Context, view: View) {
    val handled = runCatching {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            val vm = context.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
            val vibrator = vm?.defaultVibrator
            if (vibrator != null && vibrator.hasVibrator()) {
                vibrator.vibrate(VibrationEffect.createOneShot(28L, VibrationEffect.DEFAULT_AMPLITUDE))
                true
            } else false
        } else if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            @Suppress("DEPRECATION")
            val vibrator = context.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
            if (vibrator != null && vibrator.hasVibrator()) {
                vibrator.vibrate(VibrationEffect.createOneShot(28L, VibrationEffect.DEFAULT_AMPLITUDE))
                true
            } else false
        } else false
    }.getOrDefault(false)
    if (!handled) {
        view.performHapticFeedback(HapticFeedbackConstants.LONG_PRESS)
    }
}

@Composable
private fun ActionKey(
    keyId: String,
    registry: KeyboardSurfaceRegistry,
    label: String,
    palette: KeyboardSkinPalette,
    height: androidx.compose.ui.unit.Dp,
    modifier: Modifier = Modifier,
    isSpecial: Boolean = true,
    isAccent: Boolean = false,
    icon: androidx.compose.ui.graphics.vector.ImageVector? = null,
    contentDesc: String,
    fontSize: androidx.compose.ui.unit.TextUnit = 13.sp,
    iconSize: androidx.compose.ui.unit.Dp = 20.dp,
    onClick: () -> Unit
) {
    var pressCount by remember(keyId) { mutableIntStateOf(0) }
    val isPressed = pressCount > 0
    val bg = when {
        isAccent -> palette.accentBg
        isPressed -> palette.keyPressedBg
        isSpecial -> palette.specialKeyBg
        else -> palette.keyBg
    }
    val fg = if (isAccent) palette.accentText else palette.keyText
    Box(
        modifier = modifier
            .height(height)
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .border(0.8.dp, palette.border, RoundedCornerShape(10.dp))
            .registerSurfaceKey(
                registry = registry,
                keyId = keyId,
                onDown = { pressCount++ },
                onUp = { _, _ ->
                    pressCount = (pressCount - 1).coerceAtLeast(0)
                    onClick()
                },
                onCancel = {
                    pressCount = (pressCount - 1).coerceAtLeast(0)
                }
            )
            .semantics(mergeDescendants = true) {
                contentDescription = contentDesc
                onClick {
                    onClick()
                    true
                }
            },
        contentAlignment = Alignment.Center
    ) {
        if (icon != null) {
            Icon(
                imageVector = icon,
                contentDescription = contentDesc,
                tint = fg,
                modifier = Modifier.size(iconSize)
            )
        } else {
            Text(
                text = label,
                fontSize = fontSize,
                fontWeight = FontWeight.Medium,
                color = fg,
                textAlign = TextAlign.Center,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 2.dp)
            )
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun KeyboardUtilityDrawer(
    state: KeyboardUiState,
    palette: KeyboardSkinPalette,
    onSelectTab: (DrawerTab) -> Unit,
    onClose: () -> Unit,
    onCommitSymbol: (String, SymbolCategory) -> Unit,
    onRemoveRecent: (String) -> Unit,
    onClearRecent: () -> Unit,
    onCommitText: (String) -> Unit,
    onCommitClipboard: (com.kazumaproject.markdownhelperkeyboard.clipboard_history.database.ClipboardHistoryItem) -> Unit,
    onBackspace: () -> Unit,
    onEnter: () -> Unit
) {
    var selectedGenreByCategory by remember {
        mutableStateOf(
            mapOf(
                SymbolCategory.EMOJI to SymbolCatalog.EMOJI_GENRES.first().id,
                SymbolCategory.KAOMOJI to SymbolCatalog.KAOMOJI_GENRES.first().id,
                SymbolCategory.SYMBOL to SymbolCatalog.SYMBOL_GENRES.first().id
            )
        )
    }
    var isEditingRecent by remember { mutableStateOf(false) }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(278.dp)
            .background(palette.background)
            .padding(horizontal = 6.dp, vertical = 4.dp)
            .testTag("keyboard_utility_drawer")
    ) {
        // 1. Top Big Tabs: 最近 / 絵文字 / 顔文字 / 記号 / クリップボード / Markdown
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(30.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(5.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                DrawerTab.entries.forEach { tab ->
                    val active = state.activeDrawerTab == tab
                    Surface(
                        color = if (active) palette.accentBg else palette.keyBg,
                        shape = RoundedCornerShape(8.dp),
                        border = androidx.compose.foundation.BorderStroke(
                            0.7.dp,
                            if (active) palette.accentBg else palette.border
                        ),
                        modifier = Modifier
                            .height(28.dp)
                            .clickable {
                                if (!active) {
                                    isEditingRecent = false
                                    onSelectTab(tab)
                                }
                            }
                            .testTag("drawer_tab_${tab.name}")
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 10.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = tab.label,
                                fontSize = 12.sp,
                                fontWeight = if (active) FontWeight.Bold else FontWeight.Medium,
                                color = if (active) palette.accentText else palette.keyText,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
            IconButton(
                onClick = onClose,
                modifier = Modifier
                    .size(30.dp)
                    .testTag("drawer_top_close_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Close picker",
                    tint = palette.subText,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        // 2. Contextual Sub-bar: Genre Chips or Recent Management Controls
        when (state.activeDrawerTab) {
            DrawerTab.EMOJI, DrawerTab.KAOMOJI, DrawerTab.SYMBOL -> {
                val (category, genres) = when (state.activeDrawerTab) {
                    DrawerTab.EMOJI -> SymbolCategory.EMOJI to state.emojiGenres
                    DrawerTab.KAOMOJI -> SymbolCategory.KAOMOJI to state.kaomojiGenres
                    else -> SymbolCategory.SYMBOL to state.symbolGenres
                }
                val selectedId = selectedGenreByCategory[category]
                val activeGenre = genres.firstOrNull { it.id == selectedId } ?: genres.firstOrNull()

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(28.dp)
                        .horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(5.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    genres.forEach { genre ->
                        val selected = activeGenre?.id == genre.id
                        Surface(
                            color = if (selected) palette.accentBg.copy(alpha = 0.20f) else palette.specialKeyBg,
                            shape = RoundedCornerShape(14.dp),
                            border = androidx.compose.foundation.BorderStroke(
                                0.8.dp,
                                if (selected) palette.accentBg else palette.border
                            ),
                            modifier = Modifier
                                .height(26.dp)
                                .clickable {
                                    selectedGenreByCategory = selectedGenreByCategory + (category to genre.id)
                                }
                                .testTag("drawer_genre_${genre.id}")
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = genre.label,
                                    fontSize = 11.sp,
                                    fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                    color = if (selected) palette.accentBg else palette.keyText,
                                    maxLines = 1
                                )
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
            }

            DrawerTab.RECENT -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(28.dp)
                        .padding(horizontal = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = if (state.recentSymbols.isEmpty()) {
                            "よく使う絵文字・顔文字・記号の履歴"
                        } else {
                            "最近使った項目 (${state.recentSymbols.size}件)"
                        },
                        fontSize = 11.sp,
                        color = palette.subText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    if (state.recentSymbols.isNotEmpty()) {
                        Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                            Surface(
                                color = if (isEditingRecent) palette.accentBg else palette.specialKeyBg,
                                shape = RoundedCornerShape(12.dp),
                                border = androidx.compose.foundation.BorderStroke(0.7.dp, palette.border),
                                modifier = Modifier
                                    .height(24.dp)
                                    .clickable { isEditingRecent = !isEditingRecent }
                                    .testTag("drawer_recent_edit_toggle")
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 9.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (isEditingRecent) "完了" else "1件削除",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (isEditingRecent) palette.accentText else palette.keyText
                                    )
                                }
                            }
                            Surface(
                                color = palette.specialKeyBg,
                                shape = RoundedCornerShape(12.dp),
                                border = androidx.compose.foundation.BorderStroke(0.7.dp, palette.border),
                                modifier = Modifier
                                    .height(24.dp)
                                    .clickable {
                                        isEditingRecent = false
                                        onClearRecent()
                                    }
                                    .testTag("drawer_recent_clear_all")
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 9.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = "履歴クリア",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = palette.keyText
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
            }

            DrawerTab.CLIPBOARD, DrawerTab.MARKDOWN -> Unit
        }

        // 3. Scrollable Picker Content Area
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
        ) {
            when (state.activeDrawerTab) {
                DrawerTab.RECENT -> {
                    RecentSymbolGrid(
                        items = state.recentSymbols,
                        isEditing = isEditingRecent,
                        palette = palette,
                        onCommitSymbol = onCommitSymbol,
                        onRemoveRecent = onRemoveRecent
                    )
                }

                DrawerTab.EMOJI -> {
                    val selectedId = selectedGenreByCategory[SymbolCategory.EMOJI]
                    val genre = state.emojiGenres.firstOrNull { it.id == selectedId }
                        ?: state.emojiGenres.firstOrNull()
                    EmojiOrSymbolGrid(
                        items = genre?.items.orEmpty(),
                        minCellWidth = 44.dp,
                        fontSizeSp = 21,
                        palette = palette,
                        onItemClick = { onCommitSymbol(it, SymbolCategory.EMOJI) }
                    )
                }

                DrawerTab.KAOMOJI -> {
                    val selectedId = selectedGenreByCategory[SymbolCategory.KAOMOJI]
                    val genre = state.kaomojiGenres.firstOrNull { it.id == selectedId }
                        ?: state.kaomojiGenres.firstOrNull()
                    KaomojiGrid(
                        items = genre?.items.orEmpty(),
                        palette = palette,
                        onItemClick = { onCommitSymbol(it, SymbolCategory.KAOMOJI) }
                    )
                }

                DrawerTab.SYMBOL -> {
                    val selectedId = selectedGenreByCategory[SymbolCategory.SYMBOL]
                    val genre = state.symbolGenres.firstOrNull { it.id == selectedId }
                        ?: state.symbolGenres.firstOrNull()
                    EmojiOrSymbolGrid(
                        items = genre?.items.orEmpty(),
                        minCellWidth = 48.dp,
                        fontSizeSp = 18,
                        palette = palette,
                        onItemClick = { onCommitSymbol(it, SymbolCategory.SYMBOL) }
                    )
                }

                DrawerTab.CLIPBOARD -> {
                    if (state.clipboardItems.isEmpty()) {
                        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                            Text(
                                text = "クリップボード履歴はまだありません",
                                color = palette.subText,
                                fontSize = 13.sp
                            )
                        }
                    } else {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(2),
                            verticalArrangement = Arrangement.spacedBy(5.dp),
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(state.clipboardItems) { item ->
                                Surface(
                                    color = palette.keyBg,
                                    shape = RoundedCornerShape(8.dp),
                                    border = androidx.compose.foundation.BorderStroke(
                                        0.8.dp,
                                        if (item.isPinned) palette.accentBg else palette.border
                                    ),
                                    modifier = Modifier.clickable { onCommitClipboard(item) }
                                ) {
                                    Text(
                                        text = (if (item.isPinned) "📌 " else "") + item.preview,
                                        fontSize = 12.sp,
                                        color = palette.keyText,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis,
                                        modifier = Modifier.padding(8.dp)
                                    )
                                }
                            }
                        }
                    }
                }

                DrawerTab.MARKDOWN -> {
                    LazyVerticalGrid(
                        columns = GridCells.Fixed(2),
                        verticalArrangement = Arrangement.spacedBy(5.dp),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        modifier = Modifier.fillMaxSize()
                    ) {
                        items(KeyboardController.MARKDOWN_SNIPPETS) { (label, snippet) ->
                            Surface(
                                color = palette.keyBg,
                                shape = RoundedCornerShape(8.dp),
                                border = androidx.compose.foundation.BorderStroke(0.8.dp, palette.border),
                                modifier = Modifier.clickable { onCommitText(snippet) }
                            ) {
                                Column(modifier = Modifier.padding(8.dp)) {
                                    Text(
                                        text = label,
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = palette.keyText
                                    )
                                    Text(
                                        text = snippet.replace('\n', ' '),
                                        fontSize = 10.sp,
                                        fontFamily = SumireMonoFont,
                                        color = palette.subText,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        // 4. Bottom Persistent Footer Bar: Return to Keyboard (Left) / Hint / Backspace / Enter (Right)
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(36.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Surface(
                color = palette.specialKeyBg,
                shape = RoundedCornerShape(8.dp),
                border = androidx.compose.foundation.BorderStroke(0.8.dp, palette.border),
                modifier = Modifier
                    .widthIn(min = 56.dp)
                    .height(34.dp)
                    .clickable { onClose() }
                    .testTag("drawer_return_keyboard_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.Default.Keyboard,
                        contentDescription = "Return to keyboard",
                        tint = palette.keyText,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = state.mode.shortLabel,
                        fontSize = 12.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = palette.keyText,
                        maxLines = 1
                    )
                }
            }

            Text(
                text = when {
                    state.activeDrawerTab == DrawerTab.RECENT && isEditingRecent -> "削除する項目をタップ"
                    state.activeDrawerTab == DrawerTab.RECENT -> "長押しで1件削除・連続入力可"
                    else -> "タップで連続入力"
                },
                fontSize = 11.sp,
                color = palette.subText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier
                    .weight(1f)
                    .padding(horizontal = 2.dp)
            )

            Surface(
                color = palette.specialKeyBg,
                shape = RoundedCornerShape(8.dp),
                border = androidx.compose.foundation.BorderStroke(0.8.dp, palette.border),
                modifier = Modifier
                    .widthIn(min = 48.dp)
                    .height(34.dp)
                    .clickable { onBackspace() }
                    .semantics { contentDescription = "Backspace" }
                    .testTag("drawer_backspace_button")
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = 12.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Backspace,
                        contentDescription = "Backspace",
                        tint = palette.keyText,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }

            Surface(
                color = palette.accentBg,
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .widthIn(min = 60.dp)
                    .height(34.dp)
                    .clickable { onEnter() }
                    .semantics { contentDescription = "Enter" }
                    .testTag("drawer_enter_button")
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.KeyboardReturn,
                        contentDescription = "Enter",
                        tint = palette.accentText,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (state.fullComposingDisplay.isNotEmpty()) "確定" else "改行",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.accentText,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun RecentSymbolGrid(
    items: List<RecentSymbolEntry>,
    isEditing: Boolean,
    palette: KeyboardSkinPalette,
    onCommitSymbol: (String, SymbolCategory) -> Unit,
    onRemoveRecent: (String) -> Unit
) {
    if (items.isEmpty()) {
        Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text(
                text = "絵文字・顔文字・記号を使うとここに履歴が並びます",
                color = palette.subText,
                fontSize = 12.sp,
                textAlign = TextAlign.Center
            )
        }
        return
    }

    LazyVerticalGrid(
        columns = GridCells.Fixed(6),
        verticalArrangement = Arrangement.spacedBy(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        items(
            items = items,
            key = { it.text },
            span = { entry ->
                GridItemSpan(if (SymbolCatalog.isWideDisplayText(entry.text, entry.category)) 3 else 1)
            }
        ) { entry ->
            val isWide = SymbolCatalog.isWideDisplayText(entry.text, entry.category)
            Box(
                modifier = Modifier
                    .height(40.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(palette.keyBg)
                    .border(
                        0.7.dp,
                        if (isEditing) palette.accentBg.copy(alpha = 0.65f) else palette.border,
                        RoundedCornerShape(8.dp)
                    )
                    .combinedClickable(
                        onClick = {
                            if (isEditing) onRemoveRecent(entry.text)
                            else onCommitSymbol(entry.text, entry.category)
                        },
                        onLongClick = { onRemoveRecent(entry.text) }
                    )
                    .padding(horizontal = if (isWide) 8.dp else 2.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = entry.text,
                    fontSize = when {
                        entry.category == SymbolCategory.EMOJI -> 20.sp
                        isWide -> 13.sp
                        else -> 17.sp
                    },
                    color = palette.keyText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                if (isEditing) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(2.dp)
                            .size(14.dp)
                            .clip(CircleShape)
                            .background(palette.accentBg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Remove recent item",
                            tint = palette.accentText,
                            modifier = Modifier.size(10.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun EmojiOrSymbolGrid(
    items: List<String>,
    minCellWidth: androidx.compose.ui.unit.Dp,
    fontSizeSp: Int,
    palette: KeyboardSkinPalette,
    onItemClick: (String) -> Unit
) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = minCellWidth),
        verticalArrangement = Arrangement.spacedBy(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        items(items) { item ->
            val isWide = SymbolCatalog.isWideDisplayText(item, null)
            Box(
                modifier = Modifier
                    .height(40.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(palette.keyBg)
                    .border(0.6.dp, palette.border, RoundedCornerShape(8.dp))
                    .clickable { onItemClick(item) }
                    .padding(horizontal = 4.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = item,
                    fontSize = if (isWide) 13.sp else fontSizeSp.sp,
                    color = palette.keyText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}

@Composable
private fun KaomojiGrid(
    items: List<String>,
    palette: KeyboardSkinPalette,
    onItemClick: (String) -> Unit
) {
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 112.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        items(items) { kaomoji ->
            Box(
                modifier = Modifier
                    .height(40.dp)
                    .clip(RoundedCornerShape(8.dp))
                    .background(palette.keyBg)
                    .border(0.6.dp, palette.border, RoundedCornerShape(8.dp))
                    .clickable { onItemClick(kaomoji) }
                    .padding(horizontal = 8.dp),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = kaomoji,
                    fontSize = 13.sp,
                    color = palette.keyText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }
    }
}
