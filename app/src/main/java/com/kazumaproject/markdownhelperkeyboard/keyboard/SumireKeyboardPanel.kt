package com.kazumaproject.markdownhelperkeyboard.keyboard

import android.content.ClipboardManager
import android.content.Context
import android.media.AudioManager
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
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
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
import androidx.compose.foundation.lazy.grid.LazyHorizontalGrid
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.itemsIndexed as gridItemsIndexed
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.filled.KeyboardReturn
import androidx.compose.material.icons.automirrored.filled.Undo
import androidx.compose.material.icons.automirrored.filled.LastPage
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.AspectRatio
import androidx.compose.material.icons.filled.BookmarkBorder
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.ContentCut
import androidx.compose.material.icons.filled.ContentPaste
import androidx.compose.material.icons.filled.EmojiEmotions
import androidx.compose.material.icons.filled.FirstPage
import androidx.compose.material.icons.filled.Keyboard
import androidx.compose.material.icons.filled.KeyboardArrowDown
import androidx.compose.material.icons.filled.KeyboardArrowUp
import androidx.compose.material.icons.filled.KeyboardCapslock
import androidx.compose.material.icons.filled.Language
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.OpenInFull
import androidx.compose.material.icons.filled.OpenWith
import androidx.compose.material.icons.filled.SelectAll
import androidx.compose.material.icons.filled.SpaceBar
import androidx.compose.material.icons.filled.SwapHoriz
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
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
import androidx.compose.ui.input.nestedscroll.NestedScrollConnection
import androidx.compose.ui.input.nestedscroll.NestedScrollSource
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.input.pointer.PointerEventPass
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
import androidx.compose.ui.unit.Velocity
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.zIndex
import com.kazumaproject.markdownhelperkeyboard.clipboard_history.database.ClipboardHistoryItem
import com.kazumaproject.markdownhelperkeyboard.converter.candidate.CANDIDATE_TYPE_CALCULATION
import com.kazumaproject.markdownhelperkeyboard.converter.candidate.CANDIDATE_TYPE_FORMULA_TEX
import com.kazumaproject.markdownhelperkeyboard.converter.candidate.CANDIDATE_TYPE_FORMULA_UNICODE
import com.kazumaproject.markdownhelperkeyboard.converter.candidate.CANDIDATE_TYPE_LEARNED_DICTIONARY
import com.kazumaproject.markdownhelperkeyboard.converter.candidate.CANDIDATE_TYPE_PARTIAL
import com.kazumaproject.markdownhelperkeyboard.converter.candidate.CANDIDATE_TYPE_USER_DICTIONARY
import com.kazumaproject.markdownhelperkeyboard.converter.candidate.CANDIDATE_TYPE_USER_TEMPLATE
import com.kazumaproject.markdownhelperkeyboard.converter.candidate.Candidate
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.conversion.CandidateDisplaySpec
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.delete.KeyRepeatSpec
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.editing.SpaceSwipeCursorTracker
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.flick.DeleteKeyFlickStage
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.flick.DeleteKeyTwoStageDetector
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.flick.FlickDirection
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.flick.FlickGestureResolver
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.flick.QwertyUpFlickResolver
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.mode.InputModeManager
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.numpad.NumberPadLayout
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.petal.PetalGestureResolver
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.petal.PetalGestureState
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.petal.PetalKeyMaps
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.petal.PetalKeySpec
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.petal.PetalOverlayLayoutSpec
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.petal.PetalOverlayVisibilityController
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.petal.PetalZone
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.position.KeyboardPositionSpec
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.position.OneHandedMode
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.qwerty.QwertyBottomKeyKind
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.qwerty.QwertyFlickSpec
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.qwerty.QwertyFlickUpMode
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.qwerty.QwertyLayoutSpec
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.qwerty.QwertySubMode
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.snippet.QuickSnippetCategory
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.snippet.QuickSnippetSpec
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.symbol.RecentSymbolEntry
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.symbol.SymbolCatalog
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.symbol.SymbolCategory
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.symbol.SymbolGenre
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.tenkey.TenKeyToggleEngine
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.touch.KeyHitBounds
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.touch.TouchOffsetResolver
import com.kazumaproject.markdownhelperkeyboard.custom_extensions.touch.TouchRolloverResolver
import com.kazumaproject.markdownhelperkeyboard.data.db.CustomKeySpec
import com.kazumaproject.markdownhelperkeyboard.data.db.UserTemplateEntity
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

    val audioManager = remember(context) {
        context.getSystemService(Context.AUDIO_SERVICE) as? AudioManager
    }

    fun playSound(effectType: Int = AudioManager.FX_KEYPRESS_STANDARD) {
        if (settings.soundFeedback) {
            runCatching { audioManager?.playSoundEffect(effectType) }
        }
    }

    fun hapticOnly() {
        if (settings.hapticFeedback) {
            view.performHapticFeedback(HapticFeedbackConstants.KEYBOARD_TAP)
        }
    }

    fun haptic() {
        hapticOnly()
        playSound(AudioManager.FX_KEYPRESS_STANDARD)
    }

    fun hapticDelete() {
        hapticOnly()
        playSound(AudioManager.FX_KEYPRESS_DELETE)
    }

    fun hapticSpace() {
        hapticOnly()
        playSound(AudioManager.FX_KEYPRESS_SPACEBAR)
    }

    fun hapticReturn() {
        hapticOnly()
        playSound(AudioManager.FX_KEYPRESS_RETURN)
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
        playSound(AudioManager.FX_KEYPRESS_DELETE)
    }

    val resolvedPosition = KeyboardPositionSpec.resolveWithOneHanded(
        bottomOffsetDp = settings.keyboardBottomOffsetDp,
        sideMarginDp = settings.keyboardSideMarginDp,
        alignment = settings.keyboardHorizontalAlignment,
        oneHandedMode = state.oneHandedMode
    )

    var actionTargetCandidate by remember { mutableStateOf<Candidate?>(null) }
    var pendingLongPressDelete by remember { mutableStateOf<PendingLongPressDelete?>(null) }
    LaunchedEffect(state.candidates, state.fullComposingDisplay) {
        if (actionTargetCandidate != null && state.candidates.isEmpty() && state.fullComposingDisplay.isEmpty()) {
            actionTargetCandidate = null
        }
    }
    LaunchedEffect(state.isSymbolDrawerOpen) {
        if (!state.isSymbolDrawerOpen) {
            pendingLongPressDelete = null
        }
    }

    val keyboardColumn: @Composable (Modifier) -> Unit = { colModifier ->
        Column(modifier = colModifier) {
            val showExpandedCandidates = state.isCandidateExpanded &&
                !state.isSymbolDrawerOpen &&
                (state.candidates.isNotEmpty() || state.fullComposingDisplay.isNotEmpty())

            if (showExpandedCandidates) {
                ExpandedCandidatePanel(
                    state = state,
                    settings = settings,
                    palette = palette,
                    onCandidateTap = { cand ->
                        haptic()
                        controller.onCandidateSelected(cand)
                    },
                    onCandidateLongClick = { cand ->
                        hapticStageEntry()
                        actionTargetCandidate = cand
                    },
                    onCollapse = {
                        haptic()
                        controller.setCandidateExpanded(false)
                    },
                    onClearComposing = {
                        hapticDelete()
                        controller.clearComposing()
                    },
                    onConvertNext = {
                        hapticSpace()
                        controller.onSpaceOrConvert()
                    },
                    onEnter = {
                        hapticReturn()
                        controller.onEnter()
                    }
                )
            } else {
                if (state.snippetDraft.isActive && !state.isSymbolDrawerOpen) {
                    SnippetDraftBanner(
                        state = state,
                        palette = palette,
                        onSelectCategory = { cat ->
                            haptic()
                            controller.updateSnippetDraftCategory(cat)
                        },
                        onSave = {
                            hapticReturn()
                            controller.saveSnippetDraft()
                        },
                        onCancel = {
                            hapticDelete()
                            controller.cancelSnippetDraft()
                        }
                    )
                }

                // 1. Candidate Strip OR Utility Toolbar
                CandidateStripBar(
                    state = state,
                    settings = settings,
                    palette = palette,
                    onCandidateTap = { cand ->
                        haptic()
                        controller.onCandidateSelected(cand)
                    },
                    onCandidateLongClick = { cand ->
                        hapticStageEntry()
                        actionTargetCandidate = cand
                    },
                    onTailJumpHaptic = ::hapticStageEntry,
                    onExpandCandidates = {
                        haptic()
                        controller.setCandidateExpanded(true)
                    },
                    onClearComposing = {
                        hapticDelete()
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
                    onOpenAppSettings = {
                        hapticStageEntry()
                        controller.openAppSettings()
                    },
                    onCycleOneHanded = {
                        haptic()
                        controller.cycleOneHandedMode()
                    },
                    onQuickMarkdown = { md ->
                        haptic()
                        controller.commitDirectText(md)
                    },
                    onUndoDelete = {
                        controller.undoLastDelete(
                            onNormalHaptic = ::hapticDelete,
                            onStrongHaptic = ::hapticStrongDelete
                        )
                    },
                    onUndoCommit = {
                        haptic()
                        controller.undoLastCommit()
                    },
                    onSelectNextWord = { word ->
                        haptic()
                        controller.onNextWordSelected(word)
                    },
                    onDismissNextWords = {
                        controller.dismissNextWordSuggestions()
                    },
                    onRequestVoiceInput = {
                        haptic()
                        controller.requestVoiceInput()
                    }
                )

                // 2. Optional Emoji / Kaomoji / Symbol / Edit / Templates / Clipboard / Markdown Drawer
                if (state.isSymbolDrawerOpen) {
                    KeyboardUtilityDrawer(
                        state = state,
                        settings = settings,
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
                            hapticStageEntry()
                            controller.removeRecentSymbol(text)
                        },
                        onClearRecent = {
                            hapticDelete()
                            controller.clearRecentSymbols()
                        },
                        onCommitText = {
                            haptic()
                            controller.commitDirectText(it)
                        },
                        onCommitTemplate = { tpl ->
                            haptic()
                            controller.commitTemplateItem(tpl)
                        },
                        onCommitClipboard = {
                            haptic()
                            controller.commitClipboardItem(it)
                        },
                        onCaptureClipboardText = { clipText ->
                            haptic()
                            controller.addClipboardText(clipText)
                        },
                        onRegisterSnippet = { category, content ->
                            haptic()
                            controller.registerQuickSnippet(category = category, content = content)
                        },
                        onRegisterSnippetFromClipboardItem = { category, item ->
                            haptic()
                            controller.registerSnippetFromClipboardItem(category = category, item = item)
                        },
                        onStartSnippetDraft = { category ->
                            haptic()
                            controller.startSnippetDraft(category = category)
                        },
                        onDeleteTemplate = { id ->
                            hapticStageEntry()
                            controller.deleteUserTemplate(id)
                        },
                        onRequestDeleteConfirm = { request ->
                            hapticStageEntry()
                            pendingLongPressDelete = request
                        },
                        onEditMoveCursor = { dx, dy, toStart, toEnd ->
                            haptic()
                            controller.onEditMoveCursor(
                                deltaHorizontal = dx,
                                deltaLines = dy,
                                toStart = toStart,
                                toEnd = toEnd
                            )
                        },
                        onToggleEditSelection = {
                            haptic()
                            controller.toggleEditSelectionMode()
                        },
                        onEditSelectAll = {
                            haptic()
                            controller.onEditSelectAll()
                        },
                        onEditCopy = {
                            haptic()
                            controller.onEditCopy()
                        },
                        onEditCut = {
                            hapticDelete()
                            controller.onEditCut()
                        },
                        onEditPaste = {
                            haptic()
                            controller.onEditPaste()
                        },
                        onUndoCommit = {
                            haptic()
                            controller.undoLastCommit()
                        },
                        onUndoDelete = {
                            controller.undoLastDelete(
                                onNormalHaptic = ::hapticDelete,
                                onStrongHaptic = ::hapticStrongDelete
                            )
                        },
                        onBackspace = {
                            hapticDelete()
                            controller.onBackspace()
                        },
                        onEnter = {
                            hapticReturn()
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
                            onDeleteHaptic = ::hapticDelete,
                            onSpaceHaptic = ::hapticSpace,
                            onReturnHaptic = ::hapticReturn,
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
                                onDeleteHaptic = ::hapticDelete,
                                onSpaceHaptic = ::hapticSpace,
                                onReturnHaptic = ::hapticReturn,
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
                                onDeleteHaptic = ::hapticDelete,
                                onSpaceHaptic = ::hapticSpace,
                                onReturnHaptic = ::hapticReturn,
                                onStageEntryHaptic = ::hapticStageEntry,
                                onStrongHaptic = ::hapticStrongDelete
                            )
                            KeyboardInputMode.GOJUON -> GojuonKeyboardGrid(
                                state = state,
                                settings = settings,
                                palette = palette,
                                controller = controller,
                                onHaptic = ::haptic,
                                onDeleteHaptic = ::hapticDelete,
                                onSpaceHaptic = ::hapticSpace,
                                onReturnHaptic = ::hapticReturn,
                                onStageEntryHaptic = ::hapticStageEntry,
                                onStrongHaptic = ::hapticStrongDelete
                            )
                            KeyboardInputMode.CUSTOM -> CustomFreeFlickGrid(
                                state = state,
                                settings = settings,
                                palette = palette,
                                controller = controller,
                                onHaptic = ::haptic,
                                onDeleteHaptic = ::hapticDelete,
                                onSpaceHaptic = ::hapticSpace,
                                onReturnHaptic = ::hapticReturn,
                                onStageEntryHaptic = ::hapticStageEntry,
                                onStrongHaptic = ::hapticStrongDelete
                            )
                        }
                    }
                }
            }
        }
    }

    Box(
        modifier = modifier
            .fillMaxWidth()
            .background(palette.background)
            .padding(
                start = resolvedPosition.outerInsets.startDp.dp,
                end = resolvedPosition.outerInsets.endDp.dp,
                bottom = resolvedPosition.outerInsets.bottomDp.dp
            )
            .testTag("sumire_keyboard_panel")
    ) {
        if (resolvedPosition.isOneHanded) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.Bottom
            ) {
                if (state.oneHandedMode == OneHandedMode.RIGHT) {
                    OneHandedSideGutter(
                        widthDp = resolvedPosition.gutterWidthDp,
                        palette = palette,
                        onExitOneHanded = {
                            haptic()
                            controller.setOneHandedMode(OneHandedMode.OFF)
                        },
                        onFlipOneHanded = {
                            haptic()
                            controller.flipOneHandedMode()
                        }
                    )
                }
                keyboardColumn(Modifier.weight(1f))
                if (state.oneHandedMode == OneHandedMode.LEFT) {
                    OneHandedSideGutter(
                        widthDp = resolvedPosition.gutterWidthDp,
                        palette = palette,
                        onExitOneHanded = {
                            haptic()
                            controller.setOneHandedMode(OneHandedMode.OFF)
                        },
                        onFlipOneHanded = {
                            haptic()
                            controller.flipOneHandedMode()
                        }
                    )
                }
            }
        } else {
            keyboardColumn(Modifier.fillMaxWidth())
        }

        val targetCandidate = actionTargetCandidate
        if (targetCandidate != null) {
            CandidateLongPressActionOverlay(
                candidate = targetCandidate,
                palette = palette,
                onCommit = {
                    haptic()
                    controller.onCandidateSelected(targetCandidate)
                    actionTargetCandidate = null
                },
                onDeleteLearned = {
                    hapticStrongDelete()
                    controller.deleteLearnedCandidate(targetCandidate)
                    actionTargetCandidate = null
                },
                onPinCandidate = {
                    haptic()
                    controller.pinCandidateToTop(targetCandidate)
                    actionTargetCandidate = null
                },
                onDismiss = {
                    actionTargetCandidate = null
                }
            )
        }

        val deleteTarget = pendingLongPressDelete
        if (deleteTarget != null) {
            LongPressDeleteConfirmOverlay(
                target = deleteTarget,
                palette = palette,
                onToggleClipboardPin = if (deleteTarget is PendingLongPressDelete.Clipboard) {
                    {
                        haptic()
                        controller.toggleClipboardPin(deleteTarget.item)
                        pendingLongPressDelete = null
                    }
                } else {
                    null
                },
                onConfirm = {
                    hapticStrongDelete()
                    when (deleteTarget) {
                        is PendingLongPressDelete.Clipboard -> controller.deleteClipboardItem(deleteTarget.item)
                        is PendingLongPressDelete.Template -> controller.deleteUserTemplate(deleteTarget.id)
                        is PendingLongPressDelete.RecentSymbol -> controller.removeRecentSymbol(deleteTarget.text)
                    }
                    pendingLongPressDelete = null
                },
                onDismiss = {
                    pendingLongPressDelete = null
                }
            )
        }
    }
}

@Composable
private fun OneHandedSideGutter(
    widthDp: Float,
    palette: KeyboardSkinPalette,
    onExitOneHanded: () -> Unit,
    onFlipOneHanded: () -> Unit
) {
    Column(
        modifier = Modifier
            .width(widthDp.dp)
            .padding(vertical = 12.dp)
            .testTag("one_handed_side_gutter"),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Surface(
            color = palette.specialKeyBg,
            shape = CircleShape,
            border = androidx.compose.foundation.BorderStroke(0.8.dp, palette.border),
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .clickable(onClick = onExitOneHanded)
                .testTag("one_handed_full_width_button")
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Default.OpenInFull,
                    contentDescription = "全幅キーボードに戻す",
                    tint = palette.keyText,
                    modifier = Modifier.size(20.dp)
                )
            }
        }

        Surface(
            color = palette.specialKeyBg,
            shape = CircleShape,
            border = androidx.compose.foundation.BorderStroke(0.8.dp, palette.border),
            modifier = Modifier
                .size(48.dp)
                .clip(CircleShape)
                .clickable(onClick = onFlipOneHanded)
                .testTag("one_handed_flip_button")
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.Default.SwapHoriz,
                    contentDescription = "片手モードの左右を反転",
                    tint = palette.keyText,
                    modifier = Modifier.size(20.dp)
                )
            }
        }
    }
}

@Composable
private fun BoxScope.CandidateLongPressActionOverlay(
    candidate: Candidate,
    palette: KeyboardSkinPalette,
    onCommit: () -> Unit,
    onDeleteLearned: () -> Unit,
    onPinCandidate: () -> Unit,
    onDismiss: () -> Unit
) {
    val isLearned = candidate.type == CANDIDATE_TYPE_LEARNED_DICTIONARY
    val canPin = !isLearned && candidate.type != CANDIDATE_TYPE_PARTIAL
    var confirmingDelete by remember(candidate) { mutableStateOf(false) }
    Box(
        modifier = Modifier
            .matchParentSize()
            .zIndex(50f)
            .background(Color.Black.copy(alpha = 0.45f))
            .clickable(onClick = onDismiss)
            .testTag("candidate_action_overlay"),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = palette.candidateBarBg,
            shape = RoundedCornerShape(16.dp),
            shadowElevation = 10.dp,
            border = androidx.compose.foundation.BorderStroke(1.dp, palette.border),
            modifier = Modifier
                .padding(horizontal = 24.dp)
                .widthIn(min = 240.dp, max = 340.dp)
                .clickable(enabled = false, onClick = {})
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = candidate.string,
                    fontSize = 18.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.keyText,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
                val subtitle = if (confirmingDelete) {
                    "学習履歴から削除しますか？"
                } else {
                    buildString {
                        candidate.yomi?.takeIf { it.isNotBlank() }?.let { append("よみ: $it") }
                        if (isLearned) {
                            if (isNotEmpty()) append(" ・ ")
                            append("学習済み候補")
                        }
                    }
                }
                if (subtitle.isNotEmpty()) {
                    Text(
                        text = subtitle,
                        fontSize = 12.sp,
                        color = if (confirmingDelete) Color(0xFFD32F2F) else palette.subText,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis,
                        textAlign = TextAlign.Center
                    )
                }

                Column(
                    modifier = Modifier.fillMaxWidth(),
                    verticalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    if (confirmingDelete) {
                        Surface(
                            color = Color(0xFFD32F2F),
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .clickable(onClick = onDeleteLearned)
                                .testTag("candidate_action_delete_learned_confirm")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "削除する",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White
                                )
                            }
                        }

                        Surface(
                            color = palette.keyBg,
                            shape = RoundedCornerShape(10.dp),
                            border = androidx.compose.foundation.BorderStroke(0.8.dp, palette.border),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .clickable { confirmingDelete = false }
                                .testTag("candidate_action_delete_learned_cancel")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "キャンセル",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = palette.subText
                                )
                            }
                        }
                    } else {
                        Surface(
                            color = palette.accentBg,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .clickable(onClick = onCommit)
                                .testTag("candidate_action_commit")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "確定",
                                    fontSize = 14.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = palette.accentText
                                )
                            }
                        }

                        if (isLearned) {
                            Surface(
                                color = palette.specialKeyBg,
                                shape = RoundedCornerShape(10.dp),
                                border = androidx.compose.foundation.BorderStroke(1.dp, Color(0xFFD32F2F).copy(alpha = 0.65f)),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .clickable { confirmingDelete = true }
                                    .testTag("candidate_action_delete_learned")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "学習から削除",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = Color(0xFFD32F2F)
                                    )
                                }
                            }
                        } else if (canPin) {
                            Surface(
                                color = palette.specialKeyBg,
                                shape = RoundedCornerShape(10.dp),
                                border = androidx.compose.foundation.BorderStroke(1.dp, palette.border),
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(48.dp)
                                    .clickable(onClick = onPinCandidate)
                                    .testTag("candidate_action_pin")
                            ) {
                                Box(contentAlignment = Alignment.Center) {
                                    Text(
                                        text = "先頭に固定",
                                        fontSize = 14.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = palette.keyText
                                    )
                                }
                            }
                        }

                        Surface(
                            color = palette.keyBg,
                            shape = RoundedCornerShape(10.dp),
                            border = androidx.compose.foundation.BorderStroke(0.8.dp, palette.border),
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(48.dp)
                                .clickable(onClick = onDismiss)
                                .testTag("candidate_action_cancel")
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = "閉じる",
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = palette.subText
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

private sealed interface PendingLongPressDelete {
    data class Clipboard(val item: ClipboardHistoryItem) : PendingLongPressDelete
    data class Template(val id: Long, val label: String, val preview: String) : PendingLongPressDelete
    data class RecentSymbol(val text: String) : PendingLongPressDelete
}

@Composable
private fun BoxScope.LongPressDeleteConfirmOverlay(
    target: PendingLongPressDelete,
    palette: KeyboardSkinPalette,
    onToggleClipboardPin: (() -> Unit)? = null,
    onConfirm: () -> Unit,
    onDismiss: () -> Unit
) {
    val (title, preview) = when (target) {
        is PendingLongPressDelete.Clipboard ->
            "クリップボード履歴の操作" to target.item.preview
        is PendingLongPressDelete.Template ->
            "定型文を削除しますか？" to "${target.label}: ${target.preview}"
        is PendingLongPressDelete.RecentSymbol ->
            "最近の履歴から削除しますか？" to target.text
    }
    Box(
        modifier = Modifier
            .matchParentSize()
            .zIndex(50f)
            .background(Color.Black.copy(alpha = 0.45f))
            .clickable(onClick = onDismiss)
            .testTag("long_press_delete_confirm_overlay"),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = palette.candidateBarBg,
            shape = RoundedCornerShape(16.dp),
            shadowElevation = 10.dp,
            border = androidx.compose.foundation.BorderStroke(1.dp, palette.border),
            modifier = Modifier
                .padding(horizontal = 24.dp)
                .widthIn(min = 240.dp, max = 340.dp)
                .clickable(enabled = false, onClick = {})
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                Text(
                    text = title,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = palette.keyText,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = preview,
                    fontSize = 13.sp,
                    color = palette.subText,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    textAlign = TextAlign.Center
                )
                if (target is PendingLongPressDelete.Clipboard && onToggleClipboardPin != null) {
                    Surface(
                        color = if (target.item.isPinned) palette.specialKeyBg else palette.accentBg,
                        shape = RoundedCornerShape(10.dp),
                        border = androidx.compose.foundation.BorderStroke(
                            0.8.dp,
                            if (target.item.isPinned) palette.border else palette.accentBg
                        ),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(48.dp)
                            .clickable(onClick = onToggleClipboardPin)
                            .testTag("long_press_clipboard_pin_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = if (target.item.isPinned) "ピン止めを解除" else "📌 ピン止め固定",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = if (target.item.isPinned) palette.keyText else palette.accentText
                            )
                        }
                    }
                }
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Surface(
                        color = palette.keyBg,
                        shape = RoundedCornerShape(10.dp),
                        border = androidx.compose.foundation.BorderStroke(0.8.dp, palette.border),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clickable(onClick = onDismiss)
                            .testTag("long_press_delete_cancel_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "キャンセル",
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Medium,
                                color = palette.subText
                            )
                        }
                    }
                    Surface(
                        color = Color(0xFFD32F2F),
                        shape = RoundedCornerShape(10.dp),
                        modifier = Modifier
                            .weight(1f)
                            .height(48.dp)
                            .clickable(onClick = onConfirm)
                            .testTag("long_press_delete_confirm_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = "削除する",
                                fontSize = 14.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                        }
                    }
                }
            }
        }
    }
}

private enum class CandidateEdgeJumpTarget {
    HEAD,
    TAIL
}

private class CandidateEdgeJumpGestureState {
    var rightPullPx: Float = 0f
    var leftPullPx: Float = 0f
    var triggeredTarget: CandidateEdgeJumpTarget? = null

    fun reset() {
        rightPullPx = 0f
        leftPullPx = 0f
        triggeredTarget = null
    }
}

@Composable
private fun rememberCandidateEdgeJumpModifier(
    stateKey: Any,
    thresholdPx: Float,
    minFlingVelocityPx: Float,
    candidateCount: Int,
    onEdgeJumpHaptic: () -> Unit,
    isAtStart: () -> Boolean,
    isAtEnd: () -> Boolean,
    canScrollForward: () -> Boolean,
    canScrollBackward: () -> Boolean,
    scrollToHead: suspend () -> Unit,
    scrollToTail: suspend (lastIdx: Int) -> Unit
): Modifier {
    val latestCount by rememberUpdatedState(candidateCount)
    val latestOnHaptic by rememberUpdatedState(onEdgeJumpHaptic)
    val latestIsAtStart by rememberUpdatedState(isAtStart)
    val latestIsAtEnd by rememberUpdatedState(isAtEnd)
    val latestCanScrollForward by rememberUpdatedState(canScrollForward)
    val latestCanScrollBackward by rememberUpdatedState(canScrollBackward)
    val latestScrollToHead by rememberUpdatedState(scrollToHead)
    val latestScrollToTail by rememberUpdatedState(scrollToTail)
    val scope = rememberCoroutineScope()
    var jumpNonce by remember(stateKey) { mutableIntStateOf(0) }
    var jumpTarget by remember(stateKey) { mutableStateOf<CandidateEdgeJumpTarget?>(null) }
    val gestureState = remember(stateKey) { CandidateEdgeJumpGestureState() }

    val connection = remember(stateKey, thresholdPx, minFlingVelocityPx) {
        object : NestedScrollConnection {
            override fun onPreScroll(
                available: Offset,
                source: NestedScrollSource
            ): Offset {
                if (source != NestedScrollSource.UserInput) return Offset.Zero
                val count = latestCount
                if (gestureState.triggeredTarget == CandidateEdgeJumpTarget.TAIL && available.x > 0f) {
                    return Offset(available.x, 0f)
                }
                if (gestureState.triggeredTarget == CandidateEdgeJumpTarget.HEAD && available.x < 0f) {
                    return Offset(available.x, 0f)
                }

                val canJumpToTail = count > 1 && latestIsAtStart() && latestCanScrollForward()
                val canJumpToHead = count > 1 && latestIsAtEnd() && latestCanScrollBackward()

                if (available.x > 0f && canJumpToTail) {
                    gestureState.rightPullPx += available.x
                    gestureState.leftPullPx = 0f
                    if (CandidateDisplaySpec.shouldJumpToTailOnRightSwipe(
                            unconsumedRightPx = gestureState.rightPullPx,
                            thresholdPx = thresholdPx,
                            isAtStart = true,
                            candidateCount = count,
                            alreadyTriggered = gestureState.triggeredTarget != null
                        )
                    ) {
                        gestureState.triggeredTarget = CandidateEdgeJumpTarget.TAIL
                        latestOnHaptic()
                        val lastIdx = (count - 1).coerceAtLeast(0)
                        scope.launch { latestScrollToTail(lastIdx) }
                    }
                    return Offset(available.x, 0f)
                } else if (available.x < 0f && canJumpToHead) {
                    gestureState.leftPullPx += available.x
                    gestureState.rightPullPx = 0f
                    if (CandidateDisplaySpec.shouldJumpToHeadOnLeftSwipe(
                            unconsumedLeftPx = gestureState.leftPullPx,
                            thresholdPx = thresholdPx,
                            isAtEnd = true,
                            candidateCount = count,
                            alreadyTriggered = gestureState.triggeredTarget != null
                        )
                    ) {
                        gestureState.triggeredTarget = CandidateEdgeJumpTarget.HEAD
                        latestOnHaptic()
                        scope.launch { latestScrollToHead() }
                    }
                    return Offset(available.x, 0f)
                } else {
                    if (available.x < 0f || !latestIsAtStart()) {
                        gestureState.rightPullPx = 0f
                    }
                    if (available.x > 0f || !latestIsAtEnd()) {
                        gestureState.leftPullPx = 0f
                    }
                }
                return Offset.Zero
            }

            override suspend fun onPreFling(available: Velocity): Velocity {
                val alreadyTarget = gestureState.triggeredTarget
                val count = latestCount
                val resolvedTarget = alreadyTarget ?: when {
                    CandidateDisplaySpec.shouldJumpToTailOnRightFling(
                        velocityX = available.x,
                        minVelocityPx = minFlingVelocityPx,
                        isAtStart = latestIsAtStart() && latestCanScrollForward(),
                        candidateCount = count,
                        alreadyTriggered = false
                    ) -> CandidateEdgeJumpTarget.TAIL

                    CandidateDisplaySpec.shouldJumpToHeadOnLeftFling(
                        velocityX = available.x,
                        minVelocityPx = minFlingVelocityPx,
                        isAtEnd = latestIsAtEnd() && latestCanScrollBackward(),
                        candidateCount = count,
                        alreadyTriggered = false
                    ) -> CandidateEdgeJumpTarget.HEAD

                    else -> null
                }
                gestureState.reset()
                if (resolvedTarget != null) {
                    val needsJump = when (resolvedTarget) {
                        CandidateEdgeJumpTarget.TAIL -> latestCanScrollForward()
                        CandidateEdgeJumpTarget.HEAD -> latestCanScrollBackward()
                    }
                    if (alreadyTarget == null) {
                        latestOnHaptic()
                    }
                    if (needsJump) {
                        jumpTarget = resolvedTarget
                        jumpNonce++
                    }
                }
                if (resolvedTarget != null &&
                    ((resolvedTarget == CandidateEdgeJumpTarget.TAIL && available.x > 0f) ||
                        (resolvedTarget == CandidateEdgeJumpTarget.HEAD && available.x < 0f))
                ) {
                    return Velocity(available.x, 0f)
                }
                return Velocity.Zero
            }
        }
    }

    LaunchedEffect(jumpNonce) {
        if (jumpNonce > 0) {
            when (jumpTarget) {
                CandidateEdgeJumpTarget.TAIL -> {
                    val lastIdx = (latestCount - 1).coerceAtLeast(0)
                    if (lastIdx > 0 && latestCanScrollForward()) {
                        latestScrollToTail(lastIdx)
                    }
                }

                CandidateEdgeJumpTarget.HEAD -> {
                    if (latestCanScrollBackward()) {
                        latestScrollToHead()
                    }
                }

                null -> Unit
            }
        }
    }

    return Modifier
        .pointerInput(gestureState) {
            awaitEachGesture {
                awaitFirstDown(
                    requireUnconsumed = false,
                    pass = PointerEventPass.Initial
                )
                gestureState.reset()
            }
        }
        .nestedScroll(connection)
}

@Composable
private fun CandidateStripBar(
    state: KeyboardUiState,
    settings: SumireSettings,
    palette: KeyboardSkinPalette,
    onCandidateTap: (Candidate) -> Unit,
    onCandidateLongClick: (Candidate) -> Unit,
    onTailJumpHaptic: () -> Unit,
    onExpandCandidates: () -> Unit,
    onClearComposing: () -> Unit,
    onToggleDrawer: (DrawerTab) -> Unit,
    onCycleMode: () -> Unit,
    onOpenAppSettings: () -> Unit,
    onCycleOneHanded: () -> Unit,
    onQuickMarkdown: (String) -> Unit,
    onUndoDelete: () -> Unit,
    onUndoCommit: () -> Unit,
    onSelectNextWord: (String) -> Unit,
    onDismissNextWords: () -> Unit,
    onRequestVoiceInput: () -> Unit
) {
    val hasComposingContent = state.candidates.isNotEmpty() || state.fullComposingDisplay.isNotEmpty()
    val density = LocalDensity.current
    val expandThresholdPx = with(density) { CandidateDisplaySpec.EXPAND_FLICK_THRESHOLD_DP.dp.toPx() }
    val tailJumpThresholdPx = with(density) { CandidateDisplaySpec.TAIL_JUMP_SWIPE_THRESHOLD_DP.dp.toPx() }
    val tailJumpFlingVelocityPx = with(density) { CandidateDisplaySpec.TAIL_JUMP_FLING_VELOCITY_DP.dp.toPx() }
    val latestHasContent by rememberUpdatedState(hasComposingContent)
    val latestIsExpanded by rememberUpdatedState(state.isCandidateExpanded)
    val latestOnExpand by rememberUpdatedState(onExpandCandidates)
    val latestCandidateCount by rememberUpdatedState(state.candidates.size)
    val latestOnTailJumpHaptic by rememberUpdatedState(onTailJumpHaptic)

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(palette.candidateBarBg)
            .border(0.5.dp, palette.border)
            .then(
                if (hasComposingContent) {
                    Modifier.pointerInput(Unit) {
                        var cumulativeDy = 0f
                        var triggered = false
                        detectVerticalDragGestures(
                            onDragStart = {
                                cumulativeDy = 0f
                                triggered = false
                            },
                            onVerticalDrag = { _, dragAmount ->
                                cumulativeDy += dragAmount
                                if (!triggered && CandidateDisplaySpec.shouldExpandOnDrag(
                                        cumulativeDragY = cumulativeDy,
                                        thresholdPx = expandThresholdPx,
                                        hasCandidatesOrComposing = latestHasContent,
                                        isAlreadyExpanded = latestIsExpanded
                                    )
                                ) {
                                    triggered = true
                                    latestOnExpand()
                                }
                            }
                        )
                    }
                } else {
                    Modifier
                }
            )
    ) {
        if (hasComposingContent) {
            val barHeight = CandidateDisplaySpec.barHeightDp(settings.candidateBarTwoRows).dp
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(barHeight)
                    .padding(horizontal = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (state.isSegmentAdjusted) {
                    Surface(
                        color = palette.specialKeyBg,
                        shape = RoundedCornerShape(8.dp),
                        border = androidx.compose.foundation.BorderStroke(1.dp, palette.accentBg),
                        modifier = Modifier
                            .padding(end = 4.dp)
                            .height(34.dp)
                            .testTag("conversion_segment_indicator")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = state.activeConversionReading,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = palette.accentBg,
                                maxLines = 1
                            )
                            Text(
                                text = "｜${state.remainingConversionReading}",
                                fontSize = 12.sp,
                                color = palette.subText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.widthIn(max = 56.dp)
                            )
                        }
                    }
                }

                if (settings.candidateBarTwoRows) {
                    val candidateGridState = rememberLazyGridState()
                    val twoRowEdgeJumpModifier = rememberCandidateEdgeJumpModifier(
                        stateKey = candidateGridState,
                        thresholdPx = tailJumpThresholdPx,
                        minFlingVelocityPx = tailJumpFlingVelocityPx,
                        candidateCount = latestCandidateCount,
                        onEdgeJumpHaptic = latestOnTailJumpHaptic,
                        isAtStart = {
                            candidateGridState.firstVisibleItemIndex == 0 &&
                                candidateGridState.firstVisibleItemScrollOffset <= 4
                        },
                        isAtEnd = {
                            !candidateGridState.canScrollForward &&
                                candidateGridState.canScrollBackward
                        },
                        canScrollForward = { candidateGridState.canScrollForward },
                        canScrollBackward = { candidateGridState.canScrollBackward },
                        scrollToHead = {
                            if (candidateGridState.firstVisibleItemIndex > 12) {
                                candidateGridState.scrollToItem(0)
                            } else {
                                candidateGridState.animateScrollToItem(0)
                                if (candidateGridState.canScrollBackward) {
                                    candidateGridState.scrollToItem(0)
                                }
                            }
                        },
                        scrollToTail = { lastIdx ->
                            if (lastIdx - candidateGridState.firstVisibleItemIndex > 12) {
                                candidateGridState.scrollToItem(lastIdx)
                            } else {
                                candidateGridState.animateScrollToItem(lastIdx)
                                if (candidateGridState.canScrollForward) {
                                    candidateGridState.scrollToItem(lastIdx)
                                }
                            }
                        }
                    )
                    LaunchedEffect(state.selectedCandidateIndex, state.isConverting, state.candidates) {
                        val idx = state.selectedCandidateIndex
                        if (state.candidates.isNotEmpty() && idx in state.candidates.indices) {
                            val layoutInfo = candidateGridState.layoutInfo
                            val targetItem = layoutInfo.visibleItemsInfo.firstOrNull { it.index == idx }
                            val outOfView = targetItem == null ||
                                targetItem.offset.x < layoutInfo.viewportStartOffset ||
                                targetItem.offset.x + targetItem.size.width > layoutInfo.viewportEndOffset
                            if (outOfView || (idx == 0 && candidateGridState.firstVisibleItemIndex > 0)) {
                                candidateGridState.animateScrollToItem(idx)
                            }
                        }
                    }
                    LazyHorizontalGrid(
                        rows = GridCells.Fixed(2),
                        state = candidateGridState,
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize()
                            .then(twoRowEdgeJumpModifier)
                            .testTag("candidate_two_row_grid"),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalArrangement = Arrangement.spacedBy(4.dp),
                        contentPadding = PaddingValues(horizontal = 4.dp, vertical = 4.dp)
                    ) {
                        gridItemsIndexed(state.candidates) { idx, cand ->
                            Box(contentAlignment = Alignment.CenterStart) {
                                CandidateChip(
                                    candidate = cand,
                                    index = idx,
                                    selected = idx == state.selectedCandidateIndex,
                                    palette = palette,
                                    onClick = { onCandidateTap(cand) },
                                    onLongClick = { onCandidateLongClick(cand) }
                                )
                            }
                        }
                    }
                } else {
                    val candidateListState = rememberLazyListState()
                    val singleRowEdgeJumpModifier = rememberCandidateEdgeJumpModifier(
                        stateKey = candidateListState,
                        thresholdPx = tailJumpThresholdPx,
                        minFlingVelocityPx = tailJumpFlingVelocityPx,
                        candidateCount = latestCandidateCount,
                        onEdgeJumpHaptic = latestOnTailJumpHaptic,
                        isAtStart = {
                            candidateListState.firstVisibleItemIndex == 0 &&
                                candidateListState.firstVisibleItemScrollOffset <= 4
                        },
                        isAtEnd = {
                            !candidateListState.canScrollForward &&
                                candidateListState.canScrollBackward
                        },
                        canScrollForward = { candidateListState.canScrollForward },
                        canScrollBackward = { candidateListState.canScrollBackward },
                        scrollToHead = {
                            if (candidateListState.firstVisibleItemIndex > 12) {
                                candidateListState.scrollToItem(0)
                            } else {
                                candidateListState.animateScrollToItem(0)
                                if (candidateListState.canScrollBackward) {
                                    candidateListState.scrollToItem(0)
                                }
                            }
                        },
                        scrollToTail = { lastIdx ->
                            if (lastIdx - candidateListState.firstVisibleItemIndex > 12) {
                                candidateListState.scrollToItem(lastIdx)
                            } else {
                                candidateListState.animateScrollToItem(lastIdx)
                                if (candidateListState.canScrollForward) {
                                    candidateListState.scrollToItem(lastIdx)
                                }
                            }
                        }
                    )
                    LaunchedEffect(state.selectedCandidateIndex, state.isConverting, state.candidates) {
                        val idx = state.selectedCandidateIndex
                        if (state.candidates.isNotEmpty() && idx in state.candidates.indices) {
                            val layoutInfo = candidateListState.layoutInfo
                            val targetItem = layoutInfo.visibleItemsInfo.firstOrNull { it.index == idx }
                            val outOfView = targetItem == null ||
                                targetItem.offset < layoutInfo.viewportStartOffset ||
                                targetItem.offset + targetItem.size > layoutInfo.viewportEndOffset
                            if (outOfView || (idx == 0 && candidateListState.firstVisibleItemIndex > 0)) {
                                candidateListState.animateScrollToItem(idx)
                            }
                        }
                    }
                    LazyRow(
                        state = candidateListState,
                        modifier = Modifier
                            .weight(1f)
                            .then(singleRowEdgeJumpModifier)
                            .testTag("candidate_single_row_list"),
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        contentPadding = PaddingValues(horizontal = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        itemsIndexed(state.candidates) { idx, cand ->
                            CandidateChip(
                                candidate = cand,
                                index = idx,
                                selected = idx == state.selectedCandidateIndex,
                                palette = palette,
                                onClick = { onCandidateTap(cand) },
                                onLongClick = { onCandidateLongClick(cand) }
                            )
                        }
                    }
                }

                if (settings.candidateBarTwoRows) {
                    Column(
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        IconButton(
                            onClick = onExpandCandidates,
                            modifier = Modifier
                                .size(36.dp)
                                .testTag("candidate_expand_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.KeyboardArrowDown,
                                contentDescription = "Expand candidates",
                                tint = palette.subText,
                                modifier = Modifier.size(18.dp)
                            )
                        }
                        IconButton(
                            onClick = onClearComposing,
                            modifier = Modifier
                                .size(36.dp)
                                .testTag("candidate_clear_button")
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Clear composing",
                                tint = palette.subText,
                                modifier = Modifier.size(17.dp)
                            )
                        }
                    }
                } else {
                    IconButton(
                        onClick = onExpandCandidates,
                        modifier = Modifier
                            .size(36.dp)
                            .testTag("candidate_expand_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.KeyboardArrowDown,
                            contentDescription = "Expand candidates",
                            tint = palette.subText,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                    IconButton(
                        onClick = onClearComposing,
                        modifier = Modifier
                            .size(36.dp)
                            .testTag("candidate_clear_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Close,
                            contentDescription = "Clear composing",
                            tint = palette.subText,
                            modifier = Modifier.size(18.dp)
                        )
                    }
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
                    @OptIn(ExperimentalFoundationApi::class)
                    Surface(
                        color = palette.accentBg.copy(alpha = 0.14f),
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier
                            .minimumInteractiveComponentSize()
                            .combinedClickable(
                                onClick = { onCycleMode() },
                                onLongClick = { onOpenAppSettings() }
                            )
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

                if (state.isIncognitoInput) {
                    Surface(
                        color = palette.specialKeyBg,
                        shape = RoundedCornerShape(8.dp),
                        border = androidx.compose.foundation.BorderStroke(0.8.dp, palette.accentBg.copy(alpha = 0.65f)),
                        modifier = Modifier.testTag("toolbar_incognito_badge")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Default.Lock,
                                contentDescription = if (state.isPasswordField) "パスワード入力モード（非学習）" else "非学習モード",
                                tint = palette.accentBg,
                                modifier = Modifier.size(12.dp)
                            )
                            Text(
                                text = if (state.isPasswordField) "保護" else "非学習",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.Bold,
                                color = palette.accentBg,
                                maxLines = 1
                            )
                        }
                    }
                }

                if (state.nextWordSuggestions.isNotEmpty()) {
                    Row(
                        modifier = Modifier
                            .weight(1f)
                            .horizontalScroll(rememberScrollState())
                            .testTag("next_word_prediction_bar"),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = "予測:",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.accentBg
                        )
                        state.nextWordSuggestions.forEachIndexed { idx, nextWord ->
                            Surface(
                                color = palette.keyBg,
                                shape = RoundedCornerShape(8.dp),
                                border = androidx.compose.foundation.BorderStroke(0.8.dp, palette.accentBg.copy(alpha = 0.5f)),
                                modifier = Modifier
                                    .clickable { onSelectNextWord(nextWord) }
                                    .testTag("next_word_chip_$idx")
                            ) {
                                Text(
                                    text = nextWord,
                                    fontSize = 13.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = palette.keyText,
                                    maxLines = 1,
                                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 5.dp)
                                )
                            }
                        }
                        Box(
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .size(28.dp)
                                .clip(CircleShape)
                                .clickable(onClick = onDismissNextWords)
                                .testTag("next_word_dismiss_button"),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "次単語予測を閉じる",
                                tint = palette.subText,
                                modifier = Modifier.size(14.dp)
                            )
                        }
                    }
                } else if (settings.showMarkdownToolbar) {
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

                if (state.canUndoCommit) {
                    Surface(
                        color = palette.accentBg.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(8.dp),
                        border = androidx.compose.foundation.BorderStroke(0.8.dp, palette.accentBg.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .clickable(onClick = onUndoCommit)
                            .testTag("toolbar_undo_commit_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Undo,
                                contentDescription = "変換確定を取り消す",
                                tint = palette.accentBg,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "確定戻す",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = palette.accentBg
                            )
                        }
                    }
                } else if (state.canUndoDelete) {
                    Surface(
                        color = palette.accentBg.copy(alpha = 0.16f),
                        shape = RoundedCornerShape(8.dp),
                        border = androidx.compose.foundation.BorderStroke(0.8.dp, palette.accentBg.copy(alpha = 0.6f)),
                        modifier = Modifier
                            .clickable(onClick = onUndoDelete)
                            .testTag("toolbar_undo_button")
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 5.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(3.dp)
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Undo,
                                contentDescription = "Undo delete",
                                tint = palette.accentBg,
                                modifier = Modifier.size(14.dp)
                            )
                            Text(
                                text = "戻す",
                                fontSize = 11.sp,
                                fontWeight = FontWeight.Bold,
                                color = palette.accentBg
                            )
                        }
                    }
                }

                val oneHandedActive = state.oneHandedMode != OneHandedMode.OFF
                Box(
                    modifier = Modifier
                        .minimumInteractiveComponentSize()
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(if (oneHandedActive) palette.accentBg.copy(alpha = 0.16f) else Color.Transparent)
                        .clickable { onCycleOneHanded() }
                        .testTag("toolbar_one_handed_button"),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.AspectRatio,
                        contentDescription = "片手モード切替",
                        tint = if (oneHandedActive) palette.accentBg else palette.keyText,
                        modifier = Modifier.size(18.dp)
                    )
                }

                IconButton(
                    onClick = { onToggleDrawer(DrawerTab.EDIT) },
                    modifier = Modifier.minimumInteractiveComponentSize().size(36.dp).testTag("toolbar_edit_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.OpenWith,
                        contentDescription = "カーソル・編集パネル",
                        tint = if (state.isSymbolDrawerOpen && state.activeDrawerTab == DrawerTab.EDIT) palette.accentBg else palette.keyText,
                        modifier = Modifier.size(18.dp)
                    )
                }
                IconButton(
                    onClick = { onToggleDrawer(DrawerTab.TEMPLATES) },
                    modifier = Modifier.minimumInteractiveComponentSize().size(36.dp).testTag("toolbar_templates_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.BookmarkBorder,
                        contentDescription = "Quick templates",
                        tint = palette.keyText,
                        modifier = Modifier.size(19.dp)
                    )
                }
                IconButton(
                    onClick = { onToggleDrawer(DrawerTab.EMOJI) },
                    modifier = Modifier.minimumInteractiveComponentSize().size(36.dp).testTag("toolbar_emoji_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.EmojiEmotions,
                        contentDescription = "Emoji and symbols",
                        tint = palette.keyText,
                        modifier = Modifier.size(19.dp)
                    )
                }
                if (settings.showVoiceInputButton) {
                    IconButton(
                        onClick = onRequestVoiceInput,
                        modifier = Modifier.minimumInteractiveComponentSize().size(36.dp).testTag("toolbar_voice_input_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Mic,
                            contentDescription = "音声入力に切替",
                            tint = palette.keyText,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
                IconButton(
                    onClick = { onToggleDrawer(DrawerTab.CLIPBOARD) },
                    modifier = Modifier.minimumInteractiveComponentSize().size(36.dp).testTag("toolbar_clipboard_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.ContentPaste,
                        contentDescription = "Clipboard history",
                        tint = palette.keyText,
                        modifier = Modifier.size(19.dp)
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun CandidateChip(
    candidate: Candidate,
    index: Int,
    selected: Boolean,
    palette: KeyboardSkinPalette,
    modifier: Modifier = Modifier,
    onClick: () -> Unit,
    onLongClick: () -> Unit = {}
) {
    val badge = candidateBadgeLabel(candidate)
    Surface(
        color = if (selected) palette.accentBg else palette.keyBg,
        shape = RoundedCornerShape(10.dp),
        border = androidx.compose.foundation.BorderStroke(
            1.dp,
            if (selected) palette.accentBg else palette.border
        ),
        modifier = modifier
            .height(36.dp)
            .clip(RoundedCornerShape(10.dp))
            .combinedClickable(
                onClick = onClick,
                onLongClick = onLongClick
            )
            .testTag("candidate_chip_$index")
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
                text = candidate.string,
                fontSize = 15.sp,
                fontWeight = if (selected) FontWeight.SemiBold else FontWeight.Normal,
                color = if (selected) palette.accentText else palette.keyText,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ExpandedCandidatePanel(
    state: KeyboardUiState,
    settings: SumireSettings,
    palette: KeyboardSkinPalette,
    onCandidateTap: (Candidate) -> Unit,
    onCandidateLongClick: (Candidate) -> Unit,
    onCollapse: () -> Unit,
    onClearComposing: () -> Unit,
    onConvertNext: () -> Unit,
    onEnter: () -> Unit
) {
    val totalHeight = CandidateDisplaySpec.expandedPanelHeightDp(
        keyHeightDp = settings.keyHeightDp,
        twoRowEnabled = settings.candidateBarTwoRows
    ).dp
    val density = LocalDensity.current
    val collapseThresholdPx = with(density) { CandidateDisplaySpec.COLLAPSE_FLICK_THRESHOLD_DP.dp.toPx() }
    val latestOnCollapse by rememberUpdatedState(onCollapse)

    val gridState = rememberLazyGridState()
    LaunchedEffect(state.selectedCandidateIndex, state.isConverting, state.candidates) {
        val idx = state.selectedCandidateIndex
        if (state.candidates.isNotEmpty() && idx in state.candidates.indices) {
            val layoutInfo = gridState.layoutInfo
            val targetItem = layoutInfo.visibleItemsInfo.firstOrNull { it.index == idx }
            val outOfView = targetItem == null ||
                targetItem.offset.y < layoutInfo.viewportStartOffset ||
                targetItem.offset.y + targetItem.size.height > layoutInfo.viewportEndOffset
            if (outOfView || (idx == 0 && gridState.firstVisibleItemIndex > 0)) {
                gridState.animateScrollToItem(idx)
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(totalHeight)
            .background(palette.candidateBarBg)
            .testTag("expanded_candidate_panel")
    ) {
        // Header: composing reading + count + up-flick / tap to collapse
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(42.dp)
                .background(palette.background.copy(alpha = 0.6f))
                .border(0.5.dp, palette.border)
                .pointerInput(Unit) {
                    var cumulativeDy = 0f
                    var triggered = false
                    detectVerticalDragGestures(
                        onDragStart = {
                            cumulativeDy = 0f
                            triggered = false
                        },
                        onVerticalDrag = { _, dragAmount ->
                            cumulativeDy += dragAmount
                            if (!triggered && CandidateDisplaySpec.shouldCollapseOnDrag(
                                    cumulativeDragY = cumulativeDy,
                                    thresholdPx = collapseThresholdPx,
                                    isExpanded = true
                                )
                            ) {
                                triggered = true
                                latestOnCollapse()
                            }
                        }
                    )
                }
                .padding(horizontal = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            if (state.isSegmentAdjusted) {
                Surface(
                    color = palette.specialKeyBg,
                    shape = RoundedCornerShape(8.dp),
                    border = androidx.compose.foundation.BorderStroke(1.dp, palette.accentBg)
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Text(
                            text = state.activeConversionReading,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.Bold,
                            color = palette.accentBg,
                            maxLines = 1
                        )
                        Text(
                            text = "｜${state.remainingConversionReading}",
                            fontSize = 12.sp,
                            color = palette.subText,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                }
            } else {
                Text(
                    text = state.fullComposingDisplay,
                    fontSize = 14.sp,
                    fontWeight = FontWeight.SemiBold,
                    color = palette.keyText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f, fill = false)
                )
            }
            Text(
                text = "${state.candidates.size}件",
                fontSize = 11.sp,
                color = palette.subText,
                modifier = Modifier.weight(1f)
            )
            IconButton(
                onClick = onCollapse,
                modifier = Modifier
                    .size(36.dp)
                    .testTag("candidate_collapse_button")
            ) {
                Icon(
                    imageVector = Icons.Default.KeyboardArrowUp,
                    contentDescription = "Collapse candidates",
                    tint = palette.keyText,
                    modifier = Modifier.size(20.dp)
                )
            }
            IconButton(
                onClick = onClearComposing,
                modifier = Modifier
                    .size(36.dp)
                    .testTag("expanded_candidate_clear_button")
            ) {
                Icon(
                    imageVector = Icons.Default.Close,
                    contentDescription = "Clear composing",
                    tint = palette.subText,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        // Scrollable multi-column candidate grid over keyboard area
        LazyVerticalGrid(
            columns = GridCells.Fixed(CandidateDisplaySpec.EXPANDED_GRID_COLUMNS),
            state = gridState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .padding(horizontal = 6.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
            contentPadding = PaddingValues(vertical = 8.dp)
        ) {
            gridItemsIndexed(
                items = state.candidates,
                span = { _, cand ->
                    GridItemSpan(
                        CandidateDisplaySpec.gridSpanForText(
                            cand.string,
                            CandidateDisplaySpec.EXPANDED_GRID_COLUMNS
                        )
                    )
                }
            ) { idx, cand ->
                CandidateChip(
                    candidate = cand,
                    index = idx,
                    selected = idx == state.selectedCandidateIndex,
                    palette = palette,
                    modifier = Modifier.fillMaxWidth(),
                    onClick = { onCandidateTap(cand) },
                    onLongClick = { onCandidateLongClick(cand) }
                )
            }
        }

        // Bottom quick bar to return, cycle, or commit
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(44.dp)
                .background(palette.background)
                .border(0.5.dp, palette.border)
                .padding(horizontal = 8.dp, vertical = 4.dp),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Surface(
                color = palette.specialKeyBg,
                shape = RoundedCornerShape(10.dp),
                border = androidx.compose.foundation.BorderStroke(0.8.dp, palette.border),
                modifier = Modifier
                    .weight(1f)
                    .height(36.dp)
                    .clickable(onClick = onCollapse)
                    .testTag("expanded_candidate_back_button")
            ) {
                Row(
                    modifier = Modifier.fillMaxSize(),
                    horizontalArrangement = Arrangement.Center,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(
                        imageVector = Icons.Default.KeyboardArrowUp,
                        contentDescription = null,
                        tint = palette.keyText,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(Modifier.width(4.dp))
                    Text(
                        text = "キーボード",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = palette.keyText
                    )
                }
            }
            Surface(
                color = palette.specialKeyBg,
                shape = RoundedCornerShape(10.dp),
                border = androidx.compose.foundation.BorderStroke(0.8.dp, palette.border),
                modifier = Modifier
                    .weight(0.9f)
                    .height(36.dp)
                    .clickable(onClick = onConvertNext)
                    .testTag("expanded_candidate_convert_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "変換",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium,
                        color = palette.keyText
                    )
                }
            }
            Surface(
                color = palette.accentBg,
                shape = RoundedCornerShape(10.dp),
                modifier = Modifier
                    .weight(0.9f)
                    .height(36.dp)
                    .clickable(onClick = onEnter)
                    .testTag("expanded_candidate_enter_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = "確定",
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.accentText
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
    CANDIDATE_TYPE_PARTIAL -> "一部"
    else -> cand.presentation?.label
}

private class SurfaceKeyHandler(
    var onDown: () -> Unit = {},
    var onMove: (dx: Float, dy: Float) -> Unit = { _, _ -> },
    var onUp: (dx: Float, dy: Float) -> Unit = { _, _ -> },
    var onCancel: () -> Unit = {},
    var isCharacterKey: Boolean = false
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
                            // Pass 1: process existing pointer moves/lifts/cancels so rollover sees latest positions
                            for (change in event.changes) {
                                if (change.changedToDownIgnoreConsumed()) continue
                                val session = activePointers[change.id] ?: continue
                                val handler = registry.handlers[session.keyId]
                                if (change.changedToUpIgnoreConsumed()) {
                                    for (hist in change.historical) {
                                        if (hist.position != session.lastPos) {
                                            session.lastPos = hist.position
                                            val histDelta = TouchOffsetResolver.computeFlickDelta(
                                                rawDownX = session.rawDown.x,
                                                rawDownY = session.rawDown.y,
                                                rawCurrentX = hist.position.x,
                                                rawCurrentY = hist.position.y
                                            )
                                            handler?.onMove?.invoke(histDelta.x, histDelta.y)
                                        }
                                    }
                                    val delta = TouchOffsetResolver.computeFlickDelta(
                                        rawDownX = session.rawDown.x,
                                        rawDownY = session.rawDown.y,
                                        rawCurrentX = change.position.x,
                                        rawCurrentY = change.position.y
                                    )
                                    activePointers.remove(change.id)
                                    handler?.onUp?.invoke(delta.x, delta.y)
                                    change.consume()
                                } else if (!change.pressed) {
                                    activePointers.remove(change.id)
                                    handler?.onCancel?.invoke()
                                    change.consume()
                                } else {
                                    for (hist in change.historical) {
                                        if (hist.position != session.lastPos) {
                                            session.lastPos = hist.position
                                            val histDelta = TouchOffsetResolver.computeFlickDelta(
                                                rawDownX = session.rawDown.x,
                                                rawDownY = session.rawDown.y,
                                                rawCurrentX = hist.position.x,
                                                rawCurrentY = hist.position.y
                                            )
                                            handler?.onMove?.invoke(histDelta.x, histDelta.y)
                                        }
                                    }
                                    if (change.position != session.lastPos) {
                                        session.lastPos = change.position
                                        val delta = TouchOffsetResolver.computeFlickDelta(
                                            rawDownX = session.rawDown.x,
                                            rawDownY = session.rawDown.y,
                                            rawCurrentX = change.position.x,
                                            rawCurrentY = change.position.y
                                        )
                                        handler?.onMove?.invoke(delta.x, delta.y)
                                    }
                                    change.consume()
                                }
                            }
                            // Pass 2: process new downs, rolling over any held character keys first
                            for (change in event.changes) {
                                if (!change.changedToDownIgnoreConsumed()) continue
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
                                        val toRollover = TouchRolloverResolver.pointerIdsToCommitOnNewKeyDown(
                                            activePointers = activePointers.values.map { s ->
                                                TouchRolloverResolver.PointerEntry(
                                                    pointerId = s.pointerId,
                                                    isCharacterKey = registry.handlers[s.keyId]?.isCharacterKey == true
                                                )
                                            },
                                            newHitKeyPresent = true
                                        )
                                        for (oldPointerId in toRollover) {
                                            val oldSession = activePointers.remove(oldPointerId) ?: continue
                                            val oldHandler = registry.handlers[oldSession.keyId]
                                            val oldDelta = TouchOffsetResolver.computeFlickDelta(
                                                rawDownX = oldSession.rawDown.x,
                                                rawDownY = oldSession.rawDown.y,
                                                rawCurrentX = oldSession.lastPos.x,
                                                rawCurrentY = oldSession.lastPos.y
                                            )
                                            oldHandler?.onUp?.invoke(oldDelta.x, oldDelta.y)
                                        }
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
    isCharacterKey: Boolean = false,
    onDown: () -> Unit,
    onMove: (dx: Float, dy: Float) -> Unit = { _, _ -> },
    onUp: (dx: Float, dy: Float) -> Unit,
    onCancel: () -> Unit
): Modifier {
    val handler = remember(registry, keyId) { registry.registerHandler(keyId) }
    handler.isCharacterKey = isCharacterKey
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
    onDeleteHaptic: () -> Unit,
    onSpaceHaptic: () -> Unit,
    onReturnHaptic: () -> Unit,
    onStageEntryHaptic: () -> Unit,
    onStrongHaptic: () -> Unit
) {
    val rowH = settings.keyHeightDp.dp
    val sideWeight = settings.tenKeySideColumnWeight.coerceIn(0.65f, 1.30f)
    val isPetalMode = settings.tenKeyInputStyle == TenKeyInputStyle.PETAL_RADIAL
    val activePopupKeys = remember { mutableStateMapOf<String, Int>() }

    val topBarHeightDp = CandidateDisplaySpec.barHeightDp(settings.candidateBarTwoRows) + 4f

    KeyboardTouchSurface(
        settings = settings,
        modifier = Modifier.zIndex(if (activePopupKeys.isNotEmpty()) 30f else 0f)
    ) { registry ->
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
                        .zIndex(if (activePopupKeys.containsValue(rowIdx)) 30f else 0f),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    // Left Utility Key
                    when (rowIdx) {
                        0 -> if (settings.tenKeyLeftKeyAction == TenKeyLeftKeyAction.NUMBER_PAD) {
                            ActionKey(
                                keyId = "tenkey_left_0",
                                registry = registry,
                                label = "123",
                                palette = palette,
                                height = rowH,
                                modifier = Modifier
                                    .weight(sideWeight)
                                    .testTag("tenkey_numpad_button"),
                                contentDesc = "Open number pad"
                            ) { onHaptic(); controller.toggleNumberPad() }
                        } else {
                            val isKatakanaConvert = state.mode != KeyboardInputMode.QWERTY_ENGLISH &&
                                state.composingReading.isNotEmpty()
                            val nextModeLabel = InputModeManager.modeSwitchLabel(state.mode, state.enabledModes)
                            val keyLabel = if (isKatakanaConvert) {
                                KeyboardController.katakanaSwitchActionLabel(
                                    current = state.katakanaOverride,
                                    switchMode = settings.kanaKatakanaSwitchMode
                                )
                            } else {
                                nextModeLabel
                            }
                            ActionKey(
                                keyId = "tenkey_left_0",
                                registry = registry,
                                label = keyLabel,
                                palette = palette,
                                height = rowH,
                                modifier = Modifier
                                    .weight(sideWeight)
                                    .testTag("tenkey_mode_button"),
                                isAccent = isKatakanaConvert && state.katakanaOverride != ComposingKatakanaOverride.NONE,
                                contentDesc = if (isKatakanaConvert) {
                                    "カタカナ変換 ($keyLabel) ・ 長押しでアプリ設定"
                                } else {
                                    "キーボード切替 ($nextModeLabel) ・ 長押しでアプリ設定"
                                },
                                onLongPress = { onStageEntryHaptic(); controller.openAppSettings() }
                            ) {
                                onHaptic()
                                if (isKatakanaConvert) {
                                    controller.onConvertComposingToKatakana()
                                } else {
                                    controller.cycleMode()
                                }
                            }
                        }
                        1 -> ActionKey(
                            keyId = "tenkey_left_1",
                            registry = registry,
                            label = "←",
                            palette = palette,
                            height = rowH,
                            modifier = Modifier.weight(sideWeight),
                            icon = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            contentDesc = "Move cursor left",
                            repeatOnHold = true
                        ) { onHaptic(); controller.moveCursor(-1) }
                        else -> ActionKey(
                            keyId = "tenkey_left_2",
                            registry = registry,
                            label = "記・絵",
                            palette = palette,
                            height = rowH,
                            modifier = Modifier.weight(sideWeight),
                            contentDesc = "Open symbol drawer"
                        ) { onHaptic(); controller.toggleDrawer(DrawerTab.EMOJI) }
                    }

                    // 3 Character Keys (Standard 5-way Flick, Toggle+Flick, OR Radial Petal)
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
                                centerFromKeyboardTopDp = topBarHeightDp + rowIdx * (settings.keyHeightDp + 5f) + settings.keyHeightDp / 2f,
                                modifier = Modifier.weight(1f),
                                onActiveChanged = { active ->
                                    if (active) activePopupKeys[petalId] = rowIdx
                                    else activePopupKeys.remove(petalId)
                                },
                                onStageEntryHaptic = onStageEntryHaptic,
                                onCommitChar = { ch ->
                                    onHaptic()
                                    controller.onTenKeyCharacter(ch)
                                }
                            )
                        } else {
                            val flickId = "tenkey_flick_${rowIdx}_$colIdx"
                            val toggleSeq = remember(keyModel) {
                                TenKeyToggleEngine.buildCycleSequence(
                                    center = keyModel.center,
                                    left = keyModel.left,
                                    up = keyModel.up,
                                    right = keyModel.right,
                                    down = keyModel.down
                                )
                            }
                            FlickKeyButton(
                                keyId = flickId,
                                registry = registry,
                                model = keyModel,
                                settings = settings,
                                palette = palette,
                                height = rowH,
                                modifier = Modifier.weight(1f),
                                onActiveChanged = { active ->
                                    if (active) activePopupKeys[flickId] = rowIdx
                                    else activePopupKeys.remove(flickId)
                                },
                                onInputResult = { ch, isFlick ->
                                    onHaptic()
                                    controller.onTenKeyInput(
                                        keyId = flickId,
                                        toggleSequence = toggleSeq,
                                        flickChar = ch,
                                        isFlick = isFlick
                                    )
                                },
                                onCommitChar = {}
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
                            modifier = Modifier.weight(sideWeight),
                            controller = controller,
                            onNormalHaptic = onDeleteHaptic,
                            onStageEntryHaptic = onStageEntryHaptic,
                            onStrongHaptic = onStrongHaptic
                        )
                        1 -> ActionKey(
                            keyId = "tenkey_right_1",
                            registry = registry,
                            label = "→",
                            palette = palette,
                            height = rowH,
                            modifier = Modifier.weight(sideWeight),
                            icon = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDesc = "Move cursor right",
                            repeatOnHold = true
                        ) { onHaptic(); controller.moveCursor(1) }
                        else -> ActionKey(
                            keyId = "tenkey_right_2",
                            registry = registry,
                            label = if (state.fullComposingDisplay.isNotEmpty()) "変換" else "空白",
                            palette = palette,
                            height = rowH,
                            modifier = Modifier.weight(sideWeight),
                            icon = if (state.fullComposingDisplay.isEmpty()) Icons.Default.SpaceBar else null,
                            contentDesc = "Convert or Space",
                            spaceSwipeCursor = settings.spaceSwipeCursorEnabled,
                            spaceSwipeComposingEmpty = state.fullComposingDisplay.isEmpty(),
                            spaceSwipeStepDp = settings.spaceSwipeStepDp,
                            onSwipeCursorStep = { delta ->
                                onStageEntryHaptic()
                                controller.moveCursor(delta)
                            }
                        ) { onSpaceHaptic(); controller.onSpaceOrConvert() }
                    }
                }
            }

            // Row 4: Mode | ゛゜小 | わをん | 、。?! | Enter
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .zIndex(if (activePopupKeys.containsValue(3)) 30f else 0f),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                val englishEnabled = KeyboardInputMode.QWERTY_ENGLISH in state.enabledModes
                val isKatakanaConvert = state.mode != KeyboardInputMode.QWERTY_ENGLISH &&
                    state.composingReading.isNotEmpty()
                val abcOrNextLabel = if (englishEnabled) {
                    "ABC"
                } else {
                    InputModeManager.modeSwitchLabel(state.mode, state.enabledModes)
                }
                val r3SwitchLabel = if (isKatakanaConvert) {
                    KeyboardController.katakanaSwitchActionLabel(
                        current = state.katakanaOverride,
                        switchMode = settings.kanaKatakanaSwitchMode
                    )
                } else {
                    abcOrNextLabel
                }
                ActionKey(
                    keyId = "tenkey_r3_abc",
                    registry = registry,
                    label = r3SwitchLabel,
                    palette = palette,
                    height = rowH,
                    modifier = Modifier
                        .weight(sideWeight)
                        .testTag("tenkey_r3_abc"),
                    isAccent = isKatakanaConvert && state.katakanaOverride != ComposingKatakanaOverride.NONE,
                    contentDesc = when {
                        isKatakanaConvert -> "カタカナ変換 ($r3SwitchLabel) ・ 長押しでアプリ設定"
                        englishEnabled -> "英語QWERTYに切替 ・ 長押しでアプリ設定"
                        else -> "$abcOrNextLabel に切替 ・ 長押しでアプリ設定"
                    },
                    onLongPress = { onStageEntryHaptic(); controller.openAppSettings() }
                ) {
                    onHaptic()
                    when {
                        isKatakanaConvert -> controller.onConvertComposingToKatakana()
                        englishEnabled -> controller.setMode(KeyboardInputMode.QWERTY_ENGLISH)
                        else -> controller.cycleMode()
                    }
                }

                val showUndoCommitOnDakuten = state.composingReading.isEmpty() && state.canUndoCommit
                ActionKey(
                    keyId = "tenkey_r3_dakuten",
                    registry = registry,
                    label = if (showUndoCommitOnDakuten) "戻す" else "゛゜小",
                    palette = palette,
                    height = rowH,
                    modifier = Modifier.weight(1f),
                    isSpecial = showUndoCommitOnDakuten,
                    isAccent = false,
                    fontSize = if (showUndoCommitOnDakuten) 13.sp else 13.sp,
                    contentDesc = if (showUndoCommitOnDakuten) "変換確定を取り消す" else "Dakuten or small kana"
                ) { onHaptic(); controller.onDakutenCycle() }

                if (isPetalMode) {
                    val row3CenterDp = topBarHeightDp + 3 * (settings.keyHeightDp + 5f) + settings.keyHeightDp / 2f
                    PetalKeyButton(
                        keyId = "tenkey_r3_wa_petal",
                        registry = registry,
                        spec = PetalKeyMaps.WA_KEY,
                        settings = settings,
                        palette = palette,
                        height = rowH,
                        centerFromKeyboardTopDp = row3CenterDp,
                        modifier = Modifier.weight(1f),
                        onActiveChanged = { active ->
                            if (active) activePopupKeys["tenkey_r3_wa_petal"] = 3
                            else activePopupKeys.remove("tenkey_r3_wa_petal")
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
                        centerFromKeyboardTopDp = row3CenterDp,
                        modifier = Modifier.weight(1f),
                        onActiveChanged = { active ->
                            if (active) activePopupKeys["tenkey_r3_punct_petal"] = 3
                            else activePopupKeys.remove("tenkey_r3_punct_petal")
                        },
                        onStageEntryHaptic = onStageEntryHaptic,
                        onCommitChar = { ch ->
                            onHaptic()
                            controller.onTenKeyCharacter(ch)
                        }
                    )
                } else {
                    val waModel = remember { FlickKeyModel("わ", "わ", "を", "ん", "ー", "〜", "をんー") }
                    val waSeq = remember { TenKeyToggleEngine.buildCycleSequence("わ", "を", "ん", "ー", "〜") }
                    FlickKeyButton(
                        keyId = "tenkey_r3_wa",
                        registry = registry,
                        model = waModel,
                        settings = settings,
                        palette = palette,
                        height = rowH,
                        modifier = Modifier.weight(1f),
                        onActiveChanged = { active ->
                            if (active) activePopupKeys["tenkey_r3_wa"] = 3
                            else activePopupKeys.remove("tenkey_r3_wa")
                        },
                        onInputResult = { ch, isFlick ->
                            onHaptic()
                            controller.onTenKeyInput(
                                keyId = "tenkey_r3_wa",
                                toggleSequence = waSeq,
                                flickChar = ch,
                                isFlick = isFlick
                            )
                        },
                        onCommitChar = {}
                    )

                    val punctModel = remember { FlickKeyModel("、。", "、", "。", "？", "！", "・", "。?!") }
                    val punctSeq = remember { TenKeyToggleEngine.buildCycleSequence("、", "。", "？", "！", "・") }
                    FlickKeyButton(
                        keyId = "tenkey_r3_punct",
                        registry = registry,
                        model = punctModel,
                        settings = settings,
                        palette = palette,
                        height = rowH,
                        modifier = Modifier.weight(1f),
                        onActiveChanged = { active ->
                            if (active) activePopupKeys["tenkey_r3_punct"] = 3
                            else activePopupKeys.remove("tenkey_r3_punct")
                        },
                        onInputResult = { ch, isFlick ->
                            onHaptic()
                            controller.onTenKeyInput(
                                keyId = "tenkey_r3_punct",
                                toggleSequence = punctSeq,
                                flickChar = ch,
                                isFlick = isFlick
                            )
                        },
                        onCommitChar = {}
                    )
                }

                ActionKey(
                    keyId = "tenkey_r3_enter",
                    registry = registry,
                    label = if (state.fullComposingDisplay.isNotEmpty()) "確定" else "改行",
                    palette = palette,
                    height = rowH,
                    modifier = Modifier.weight(sideWeight),
                    isAccent = true,
                    icon = Icons.AutoMirrored.Filled.KeyboardReturn,
                    contentDesc = "Commit or Enter"
                ) { onReturnHaptic(); controller.onEnter() }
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
    onDeleteHaptic: () -> Unit,
    onSpaceHaptic: () -> Unit,
    onReturnHaptic: () -> Unit,
    onStageEntryHaptic: () -> Unit,
    onStrongHaptic: () -> Unit
) {
    val rowH = settings.keyHeightDp.dp
    val sideWeight = settings.tenKeySideColumnWeight.coerceIn(0.65f, 1.30f)
    val fullWidth = state.numberPadFullWidthDigits
    val activeFlickKeys = remember { mutableStateMapOf<String, Int>() }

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
                    modifier = Modifier
                        .fillMaxWidth()
                        .zIndex(if (activeFlickKeys.containsValue(rowIdx)) 30f else 0f),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    // Left utility column
                    when (rowIdx) {
                        0 -> ActionKey(
                            keyId = "numpad_left_0",
                            registry = registry,
                            label = state.mode.shortLabel,
                            palette = palette,
                            height = rowH,
                            modifier = Modifier
                                .weight(sideWeight)
                                .testTag("numpad_return_button"),
                            contentDesc = "${state.mode.label} に戻る ・ 長押しでアプリ設定",
                            onLongPress = { onStageEntryHaptic(); controller.openAppSettings() }
                        ) { onHaptic(); controller.setNumberPadActive(false) }
                        1 -> ActionKey(
                            keyId = "numpad_left_1",
                            registry = registry,
                            label = "←",
                            palette = palette,
                            height = rowH,
                            modifier = Modifier.weight(sideWeight),
                            icon = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                            contentDesc = "Move cursor left",
                            repeatOnHold = true
                        ) { onHaptic(); controller.moveCursor(-1) }
                        2 -> ActionKey(
                            keyId = "numpad_left_2",
                            registry = registry,
                            label = "記・絵",
                            palette = palette,
                            height = rowH,
                            modifier = Modifier.weight(sideWeight),
                            contentDesc = "Open symbol drawer"
                        ) { onHaptic(); controller.toggleDrawer(DrawerTab.SYMBOL) }
                        else -> ActionKey(
                            keyId = "numpad_left_3",
                            registry = registry,
                            label = if (fullWidth) "全角" else "半角",
                            palette = palette,
                            height = rowH,
                            modifier = Modifier
                                .weight(sideWeight)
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
                        val keyId = "numpad_key_${spec.id}"
                        FlickKeyButton(
                            keyId = keyId,
                            registry = registry,
                            model = model,
                            settings = settings,
                            palette = palette,
                            height = rowH,
                            modifier = Modifier.weight(1f),
                            onActiveChanged = { active ->
                                if (active) activeFlickKeys[keyId] = rowIdx
                                else activeFlickKeys.remove(keyId)
                            },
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
                            modifier = Modifier.weight(sideWeight),
                            controller = controller,
                            onNormalHaptic = onDeleteHaptic,
                            onStageEntryHaptic = onStageEntryHaptic,
                            onStrongHaptic = onStrongHaptic
                        )
                        1 -> ActionKey(
                            keyId = "numpad_right_1",
                            registry = registry,
                            label = "→",
                            palette = palette,
                            height = rowH,
                            modifier = Modifier.weight(sideWeight),
                            icon = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                            contentDesc = "Move cursor right",
                            repeatOnHold = true
                        ) { onHaptic(); controller.moveCursor(1) }
                        2 -> ActionKey(
                            keyId = "numpad_right_2",
                            registry = registry,
                            label = "空白",
                            palette = palette,
                            height = rowH,
                            modifier = Modifier.weight(sideWeight),
                            icon = Icons.Default.SpaceBar,
                            contentDesc = "Space",
                            spaceSwipeCursor = settings.spaceSwipeCursorEnabled,
                            spaceSwipeComposingEmpty = state.fullComposingDisplay.isEmpty(),
                            spaceSwipeStepDp = settings.spaceSwipeStepDp,
                            onSwipeCursorStep = { delta ->
                                onStageEntryHaptic()
                                controller.moveCursor(delta)
                            }
                        ) { onSpaceHaptic(); controller.onSpaceOrConvert() }
                        else -> ActionKey(
                            keyId = "numpad_right_3",
                            registry = registry,
                            label = "改行",
                            palette = palette,
                            height = rowH,
                            modifier = Modifier.weight(sideWeight),
                            isAccent = true,
                            icon = Icons.AutoMirrored.Filled.KeyboardReturn,
                            contentDesc = "Enter"
                        ) { onReturnHaptic(); controller.onEnter() }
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
    centerFromKeyboardTopDp: Float,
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
    val visibilityController = remember(keyId) { PetalOverlayVisibilityController() }
    var petalState by remember(keyId) { mutableStateOf<PetalGestureState?>(null) }
    var showOverlay by remember(keyId) { mutableStateOf(false) }
    var pressToken by remember(keyId) { mutableStateOf(0) }

    LaunchedEffect(pressToken) {
        if (pressToken > 0) {
            delay(PetalOverlayVisibilityController.SHOW_DELAY_MS)
            if (visibilityController.onDelayElapsed(pressToken)) {
                showOverlay = true
            }
        }
    }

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
                    isCharacterKey = true,
                    onDown = {
                        petalState = resolver.onDown()
                        showOverlay = false
                        pressToken = visibilityController.onDown()
                        onActiveChanged(true)
                    },
                    onMove = { dx, dy ->
                        val moveRes = resolver.onMove(dx, dy, spec)
                        petalState = moveRes.state
                        if (visibilityController.onMove(moveRes.state.activeZone)) {
                            showOverlay = true
                        }
                        if (moveRes.stageChanged) {
                            onStageEntryHaptic()
                        }
                    },
                    onUp = { dx, dy ->
                        val committed = resolver.onUp(dx, dy, spec)
                        visibilityController.onReleaseOrCancel()
                        pressToken = 0
                        showOverlay = false
                        petalState = null
                        onActiveChanged(false)
                        if (committed != null) {
                            onCommitChar(committed)
                        }
                    },
                    onCancel = {
                        visibilityController.onReleaseOrCancel()
                        pressToken = 0
                        showOverlay = false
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
            if (spec.digitHint.isNotEmpty()) {
                Text(
                    text = spec.digitHint,
                    fontSize = 9.sp,
                    fontWeight = FontWeight.SemiBold,
                    fontFamily = SumireMonoFont,
                    color = palette.subText.copy(alpha = 0.85f),
                    maxLines = 1,
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(top = 3.dp, start = 5.dp)
                )
            }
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
        if (activeState != null && showOverlay) {
            PetalRadialOverlay(
                spec = spec,
                gestureState = activeState,
                palette = palette,
                centerFromKeyboardTopDp = centerFromKeyboardTopDp,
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
    centerFromKeyboardTopDp: Float,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val overlaySizeDp = PetalOverlayLayoutSpec.OVERLAY_SIZE_DP.dp
    val overlaySizePx = with(density) { overlaySizeDp.roundToPx() }
    val petalRadiusPx = with(density) { PetalOverlayLayoutSpec.PETAL_RADIUS_DP.dp.toPx() }
    val topClampShiftPx = with(density) {
        PetalOverlayLayoutSpec.computeTopClampShiftDp(centerFromKeyboardTopDp).dp.roundToPx()
    }
    val layout = spec.layoutForStage(gestureState.stageIndex)

    val petalAngles = listOf(
        PetalZone.PETAL_LEFT to (PetalGestureResolver.MODIFIER_MAX_DEG + PetalGestureResolver.LEFT_MAX_DEG) / 2f,
        PetalZone.PETAL_UP_LEFT to (PetalGestureResolver.LEFT_MAX_DEG + PetalGestureResolver.UP_LEFT_MAX_DEG) / 2f,
        PetalZone.PETAL_UP to (PetalGestureResolver.UP_LEFT_MAX_DEG + PetalGestureResolver.UP_MAX_DEG) / 2f,
        PetalZone.PETAL_UP_RIGHT to (PetalGestureResolver.UP_MAX_DEG + PetalGestureResolver.UP_RIGHT_MAX_DEG) / 2f,
        PetalZone.PETAL_RIGHT to PetalGestureResolver.normalizeAngleDeg(
            ((PetalGestureResolver.UP_RIGHT_MAX_DEG + (360f + PetalGestureResolver.MODIFIER_MIN_DEG)) / 2f).toDouble()
        )
    )

    // Measure as zero-layout-footprint centered overlay so row/key dimensions never shift
    Box(
        modifier = modifier.layout { measurable, _ ->
            val placeable = measurable.measure(Constraints.fixed(overlaySizePx, overlaySizePx))
            layout(0, 0) {
                placeable.place(-overlaySizePx / 2, -overlaySizePx / 2 + topClampShiftPx)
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
                val outerR = size.minDimension * PetalOverlayLayoutSpec.OUTER_RADIUS_RATIO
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

                // Highlight bottom modifier sector arc [40°, 140°]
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
                val boundaries = listOf(
                    PetalGestureResolver.MODIFIER_MIN_DEG,
                    PetalGestureResolver.MODIFIER_MAX_DEG,
                    PetalGestureResolver.LEFT_MAX_DEG,
                    PetalGestureResolver.UP_LEFT_MAX_DEG,
                    PetalGestureResolver.UP_MAX_DEG,
                    PetalGestureResolver.UP_RIGHT_MAX_DEG
                )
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
                        .size(if (selected) 40.dp else 36.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Text(
                            text = ch,
                            fontSize = if (selected) 18.sp else 15.sp,
                            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                            color = if (selected) palette.accentText else palette.keyText
                        )
                    }
                }
            }

            // Center circle (base center on stage 0; next-stage char for active vowel on modifier stages, e.g. ぱ / ぷ / っ / ゔ)
            val centerSelected = gestureState.activeZone == PetalZone.CENTER
            val centerLabel = spec.centerCharFor(gestureState.stageIndex, gestureState.selectedVowelIndex)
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
                    .size(42.dp)
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Text(
                        text = centerLabel,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (centerSelected) palette.accentText else palette.keyText
                    )
                }
            }

            // Bottom wide modifier sector pill (゛゜小)
            val modSelected = gestureState.activeZone == PetalZone.MODIFIER_SECTOR
            val modPreview = spec.modifierPreviewChar(gestureState.stageIndex, gestureState.selectedVowelIndex)
            val modOffsetY = with(density) { 47.dp.roundToPx() }
            Surface(
                color = if (modSelected) palette.accentBg else palette.specialKeyBg,
                shape = RoundedCornerShape(15.dp),
                shadowElevation = if (modSelected) 6.dp else 2.dp,
                border = androidx.compose.foundation.BorderStroke(
                    width = if (modSelected) 1.5.dp else 0.8.dp,
                    color = if (modSelected) palette.accentBg else palette.border
                ),
                modifier = Modifier
                    .align(Alignment.Center)
                    .offset { IntOffset(0, modOffsetY) }
                    .widthIn(min = 76.dp)
                    .height(30.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Text(
                        text = if (spec.supportsModifierCycle && modPreview != null) "$modPreview ゛゜小" else "取消",
                        fontSize = 11.sp,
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
                                        .size(5.dp)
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
    onActiveChanged: (Boolean) -> Unit = {},
    onInputResult: ((char: String, isFlick: Boolean) -> Unit)? = null,
    onCommitChar: (String) -> Unit
) {
    val density = LocalDensity.current
    val enterRadiusPx = remember(settings.flickSensitivityDp, density.density) {
        FlickGestureResolver.effectiveEnterRadiusPx(settings.flickSensitivityDp, density.density)
    }
    val resolver = remember(enterRadiusPx) {
        FlickGestureResolver(enterRadiusPx = enterRadiusPx)
    }
    var activeDir by remember(keyId) { mutableStateOf<FlickDirection?>(null) }
    val hasDirections = model.left.isNotEmpty() || model.up.isNotEmpty() ||
        model.right.isNotEmpty() || model.down.isNotEmpty()

    Box(
        modifier = modifier
            .height(height)
            .zIndex(if (activeDir != null) 30f else 0f)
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
                    isCharacterKey = true,
                    onDown = {
                        activeDir = resolver.onDown()
                        onActiveChanged(true)
                    },
                    onMove = { dx, dy -> activeDir = resolver.onMove(dx, dy) },
                    onUp = { dx, dy ->
                        val dir = resolver.onUp(dx, dy)
                        activeDir = null
                        onActiveChanged(false)
                        val ch = model.charFor(dir)
                        val isFlick = dir != FlickDirection.CENTER
                        if (onInputResult != null) {
                            onInputResult(ch, isFlick)
                        } else {
                            onCommitChar(ch)
                        }
                    },
                    onCancel = {
                        resolver.reset()
                        activeDir = null
                        onActiveChanged(false)
                    }
                )
                .semantics(mergeDescendants = true) {
                    contentDescription = model.label
                    onClick {
                        if (onInputResult != null) {
                            onInputResult(model.center, false)
                        } else {
                            onCommitChar(model.center)
                        }
                        true
                    }
                }
                .testTag("flick_key_${model.label}"),
            contentAlignment = Alignment.Center
        ) {
            if (settings.showFlickCrossGuide && hasDirections) {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 4.dp, vertical = 2.dp)
                ) {
                    if (model.up.isNotEmpty()) {
                        Text(
                            text = model.up,
                            fontSize = 8.sp,
                            lineHeight = 9.sp,
                            color = palette.subText.copy(alpha = 0.72f),
                            maxLines = 1,
                            modifier = Modifier.align(Alignment.TopCenter)
                        )
                    }
                    if (model.left.isNotEmpty()) {
                        Text(
                            text = model.left,
                            fontSize = 8.sp,
                            lineHeight = 9.sp,
                            color = palette.subText.copy(alpha = 0.72f),
                            maxLines = 1,
                            modifier = Modifier.align(Alignment.CenterStart)
                        )
                    }
                    Text(
                        text = model.label,
                        fontSize = if (height < 46.dp || model.label.length >= 2) 15.sp else 18.sp,
                        fontWeight = FontWeight.Medium,
                        color = palette.keyText,
                        maxLines = 1,
                        modifier = Modifier.align(Alignment.Center)
                    )
                    if (model.right.isNotEmpty()) {
                        Text(
                            text = model.right,
                            fontSize = 8.sp,
                            lineHeight = 9.sp,
                            color = palette.subText.copy(alpha = 0.72f),
                            maxLines = 1,
                            modifier = Modifier.align(Alignment.CenterEnd)
                        )
                    }
                    if (model.down.isNotEmpty()) {
                        Text(
                            text = model.down,
                            fontSize = 8.sp,
                            lineHeight = 9.sp,
                            color = palette.subText.copy(alpha = 0.72f),
                            maxLines = 1,
                            modifier = Modifier.align(Alignment.BottomCenter)
                        )
                    }
                }
            } else {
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
        }

        // Floating flick preview: 5-way cross overlay OR single preview bubble
        val dir = activeDir
        if (settings.showKeyPopup && dir != null) {
            if (settings.showFlickCrossGuide && hasDirections) {
                FlickCrossGuidePopup(
                    model = model,
                    activeDir = dir,
                    palette = palette,
                    modifier = Modifier.align(Alignment.Center)
                )
            } else {
                val previewChar = model.charFor(dir)
                val offsetDp = when (dir) {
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
}

@Composable
private fun FlickCrossGuidePopup(
    model: FlickKeyModel,
    activeDir: FlickDirection,
    palette: KeyboardSkinPalette,
    modifier: Modifier = Modifier
) {
    val density = LocalDensity.current
    val overlayDp = 128.dp
    val overlayPx = with(density) { overlayDp.roundToPx() }
    val stepPx = with(density) { 40.dp.roundToPx() }
    val liftPx = with(density) { 18.dp.roundToPx() }

    Box(
        modifier = modifier.layout { measurable, _ ->
            val placeable = measurable.measure(Constraints.fixed(overlayPx, overlayPx))
            layout(0, 0) {
                placeable.place(-overlayPx / 2, -overlayPx / 2 - liftPx)
            }
        }
    ) {
        Box(modifier = Modifier.size(overlayDp)) {
            val cells = listOf(
                Triple(FlickDirection.UP, IntOffset(0, -stepPx), model.up),
                Triple(FlickDirection.LEFT, IntOffset(-stepPx, 0), model.left),
                Triple(FlickDirection.CENTER, IntOffset(0, 0), model.center),
                Triple(FlickDirection.RIGHT, IntOffset(stepPx, 0), model.right),
                Triple(FlickDirection.DOWN, IntOffset(0, stepPx), model.down)
            )
            cells.forEach { (dir, off, text) ->
                if (text.isNotEmpty()) {
                    val selected = activeDir == dir
                    Surface(
                        color = if (selected) palette.accentBg else palette.popupBg.copy(alpha = 0.94f),
                        shape = RoundedCornerShape(10.dp),
                        shadowElevation = if (selected) 8.dp else 3.dp,
                        border = androidx.compose.foundation.BorderStroke(
                            width = if (selected) 1.5.dp else 0.8.dp,
                            color = if (selected) palette.accentBg else palette.border
                        ),
                        modifier = Modifier
                            .align(Alignment.Center)
                            .offset { off }
                            .size(if (selected) 42.dp else 36.dp)
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Text(
                                text = text,
                                fontSize = if (selected) 20.sp else 15.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) palette.accentText else palette.popupText,
                                maxLines = 1
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun QwertyKeyboardGrid(
    state: KeyboardUiState,
    settings: SumireSettings,
    palette: KeyboardSkinPalette,
    controller: KeyboardController,
    onHaptic: () -> Unit,
    onDeleteHaptic: () -> Unit,
    onSpaceHaptic: () -> Unit,
    onReturnHaptic: () -> Unit,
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
    val showPopup = settings.showKeyPopup
    val activePopupKeys = remember { mutableStateMapOf<String, Int>() }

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
                        .zIndex(if (activePopupKeys.containsValue(0)) 25f else 0f)
                        .testTag("qwerty_number_row"),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    QwertyLayoutSpec.NUMBER_ROW.forEach { digit ->
                        val keyId = "qwerty_num_$digit"
                        QwertyCharKey(
                            keyId = keyId,
                            registry = registry,
                            label = digit.toString(),
                            palette = palette,
                            height = numRowH,
                            modifier = Modifier.weight(1f),
                            showPopup = showPopup,
                            onPressChanged = { p -> if (p) activePopupKeys[keyId] = 0 else activePopupKeys.remove(keyId) }
                        ) {
                            onHaptic()
                            controller.onQwertyDigitChar(digit)
                        }
                    }
                }
            }

            if (!isSymbolMode) {
                // Row 1 (q..p)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .zIndex(if (activePopupKeys.containsValue(1)) 25f else 0f),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    QwertyLayoutSpec.LETTER_ROW_1.forEach { ch ->
                        val display = if (upper && state.mode == KeyboardInputMode.QWERTY_ENGLISH) ch.uppercaseChar() else ch
                        val flickUpOut = QwertyFlickSpec.flickUpOutputFor(ch, settings.qwertyFlickUpMode)
                        val flickHint = QwertyFlickSpec.cornerHintFor(ch, settings.qwertyFlickUpMode)
                        val keyId = "qwerty_r1_$ch"
                        QwertyCharKey(
                            keyId = keyId,
                            registry = registry,
                            label = display.toString(),
                            palette = palette,
                            height = rowH,
                            modifier = Modifier.weight(1f),
                            showPopup = showPopup,
                            flickUpText = flickUpOut,
                            flickUpHint = flickHint,
                            flickSensitivityDp = settings.flickSensitivityDp,
                            onPressChanged = { p -> if (p) activePopupKeys[keyId] = 1 else activePopupKeys.remove(keyId) },
                            onFlickUp = if (flickUpOut != null) {
                                {
                                    onHaptic()
                                    controller.onQwertyFlickOutput(flickUpOut)
                                }
                            } else null
                        ) {
                            onHaptic()
                            controller.onRomajiChar(display)
                        }
                    }
                }
                // Row 2 (a..l)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .zIndex(if (activePopupKeys.containsValue(2)) 25f else 0f)
                        .padding(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    QwertyLayoutSpec.LETTER_ROW_2.forEach { ch ->
                        val display = if (upper && state.mode == KeyboardInputMode.QWERTY_ENGLISH) ch.uppercaseChar() else ch
                        val flickUpOut = QwertyFlickSpec.flickUpOutputFor(ch, settings.qwertyFlickUpMode)
                        val flickHint = QwertyFlickSpec.cornerHintFor(ch, settings.qwertyFlickUpMode)
                        val keyId = "qwerty_r2_$ch"
                        QwertyCharKey(
                            keyId = keyId,
                            registry = registry,
                            label = display.toString(),
                            palette = palette,
                            height = rowH,
                            modifier = Modifier.weight(1f),
                            showPopup = showPopup,
                            flickUpText = flickUpOut,
                            flickUpHint = flickHint,
                            flickSensitivityDp = settings.flickSensitivityDp,
                            onPressChanged = { p -> if (p) activePopupKeys[keyId] = 2 else activePopupKeys.remove(keyId) },
                            onFlickUp = if (flickUpOut != null) {
                                {
                                    onHaptic()
                                    controller.onQwertyFlickOutput(flickUpOut)
                                }
                            } else null
                        ) {
                            onHaptic()
                            controller.onRomajiChar(display)
                        }
                    }
                }
                // Row 3 (Shift + z..m + , + . + Delete)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .zIndex(if (activePopupKeys.containsValue(3)) 25f else 0f),
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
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
                        val flickUpOut = QwertyFlickSpec.flickUpOutputFor(ch, settings.qwertyFlickUpMode)
                        val flickHint = QwertyFlickSpec.cornerHintFor(ch, settings.qwertyFlickUpMode)
                        val keyId = "qwerty_r3_$ch"
                        QwertyCharKey(
                            keyId = keyId,
                            registry = registry,
                            label = display.toString(),
                            palette = palette,
                            height = rowH,
                            modifier = Modifier.weight(1f),
                            showPopup = showPopup,
                            flickUpText = flickUpOut,
                            flickUpHint = flickHint,
                            flickSensitivityDp = settings.flickSensitivityDp,
                            onPressChanged = { p -> if (p) activePopupKeys[keyId] = 3 else activePopupKeys.remove(keyId) },
                            onFlickUp = if (flickUpOut != null) {
                                {
                                    onHaptic()
                                    controller.onQwertyFlickOutput(flickUpOut)
                                }
                            } else null
                        ) {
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
                        modifier = Modifier.weight(1f),
                        showPopup = showPopup,
                        onPressChanged = { p -> if (p) activePopupKeys["qwerty_comma"] = 3 else activePopupKeys.remove("qwerty_comma") }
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
                        modifier = Modifier.weight(1f),
                        showPopup = showPopup,
                        onPressChanged = { p -> if (p) activePopupKeys["qwerty_period"] = 3 else activePopupKeys.remove("qwerty_period") }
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
                        onNormalHaptic = onDeleteHaptic,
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
                        .zIndex(if (activePopupKeys.containsValue(1)) 25f else 0f)
                        .testTag("qwerty_symbol_grid"),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    symRows[0].forEachIndexed { colIdx, sym ->
                        val keyId = "qwerty_sym_${pageTag}_0_$colIdx"
                        QwertyCharKey(
                            keyId = keyId,
                            registry = registry,
                            label = sym,
                            palette = palette,
                            height = rowH,
                            modifier = Modifier.weight(1f),
                            showPopup = showPopup,
                            onPressChanged = { p -> if (p) activePopupKeys[keyId] = 1 else activePopupKeys.remove(keyId) }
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
                        .zIndex(if (activePopupKeys.containsValue(2)) 25f else 0f)
                        .padding(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    symRows[1].forEachIndexed { colIdx, sym ->
                        val keyId = "qwerty_sym_${pageTag}_1_$colIdx"
                        QwertyCharKey(
                            keyId = keyId,
                            registry = registry,
                            label = sym,
                            palette = palette,
                            height = rowH,
                            modifier = Modifier.weight(1f),
                            showPopup = showPopup,
                            onPressChanged = { p -> if (p) activePopupKeys[keyId] = 2 else activePopupKeys.remove(keyId) }
                        ) {
                            onHaptic()
                            controller.onQwertySymbolChar(sym)
                        }
                    }
                }
                // Symbol Row 3 (Page 1/2 toggle + 9 keys incl. , and . + Delete)
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .zIndex(if (activePopupKeys.containsValue(3)) 25f else 0f),
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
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
                        val keyId = "qwerty_sym_${pageTag}_2_$colIdx"
                        QwertyCharKey(
                            keyId = keyId,
                            registry = registry,
                            label = sym,
                            palette = palette,
                            height = rowH,
                            modifier = Modifier.weight(1f),
                            showPopup = showPopup,
                            onPressChanged = { p -> if (p) activePopupKeys[keyId] = 3 else activePopupKeys.remove(keyId) }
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
                        onNormalHaptic = onDeleteHaptic,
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
                            val isKatakanaConvert = state.mode == KeyboardInputMode.QWERTY_ROMAJI &&
                                state.composingReading.isNotEmpty()
                            val nextModeLabel = InputModeManager.modeSwitchLabel(state.mode, state.enabledModes)
                            val keyLabel = if (isKatakanaConvert) {
                                KeyboardController.katakanaSwitchActionLabel(
                                    current = state.katakanaOverride,
                                    switchMode = settings.kanaKatakanaSwitchMode
                                )
                            } else {
                                nextModeLabel
                            }
                            ActionKey(
                                keyId = "qwerty_mode",
                                registry = registry,
                                label = keyLabel,
                                palette = palette,
                                height = rowH,
                                modifier = Modifier
                                    .weight(1.0f)
                                    .testTag("qwerty_mode_button"),
                                isAccent = isKatakanaConvert && state.katakanaOverride != ComposingKatakanaOverride.NONE,
                                fontSize = if (keyLabel.length >= 4) 10.sp else 11.5.sp,
                                contentDesc = if (isKatakanaConvert) {
                                    "カタカナ変換 ($keyLabel) ・ 長押しでアプリ設定"
                                } else {
                                    "モード切替 ($nextModeLabel) ・ 長押しでアプリ設定"
                                },
                                onLongPress = { onStageEntryHaptic(); controller.openAppSettings() }
                            ) {
                                onHaptic()
                                if (isKatakanaConvert) {
                                    controller.onConvertComposingToKatakana()
                                } else {
                                    controller.cycleMode()
                                }
                            }
                        }

                        QwertyBottomKeyKind.ROMAJI_ABC_TOGGLE -> {
                            val isKatakanaConvert = state.mode == KeyboardInputMode.QWERTY_ROMAJI &&
                                state.composingReading.isNotEmpty()
                            val toggleLabel = QwertyLayoutSpec.romajiEnglishToggleLabel(
                                currentMode = state.mode,
                                enabledModes = state.enabledModes,
                                abcOffRomajiBehavior = settings.qwertyAbcOffRomajiBehavior
                            )
                            val keyLabel = if (isKatakanaConvert) {
                                KeyboardController.katakanaSwitchActionLabel(
                                    current = state.katakanaOverride,
                                    switchMode = settings.kanaKatakanaSwitchMode
                                )
                            } else {
                                toggleLabel
                            }
                            ActionKey(
                                keyId = "qwerty_romaji_abc",
                                registry = registry,
                                label = keyLabel,
                                palette = palette,
                                height = rowH,
                                modifier = Modifier
                                    .weight(1.0f)
                                    .testTag("qwerty_romaji_abc_button"),
                                isAccent = isKatakanaConvert && state.katakanaOverride != ComposingKatakanaOverride.NONE,
                                fontSize = if (keyLabel.length >= 4) 10.sp else 11.5.sp,
                                contentDesc = if (isKatakanaConvert) {
                                    "カタカナ変換 ($keyLabel) ・ 長押しでアプリ設定"
                                } else {
                                    "${state.mode.shortLabel} から $toggleLabel に切替 ・ 長押しでアプリ設定"
                                },
                                onLongPress = { onStageEntryHaptic(); controller.openAppSettings() }
                            ) {
                                onHaptic()
                                if (isKatakanaConvert) {
                                    controller.onConvertComposingToKatakana()
                                } else {
                                    controller.toggleQwertyRomajiEnglish()
                                }
                            }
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
                                contentDesc = "Space",
                                spaceSwipeCursor = settings.spaceSwipeCursorEnabled,
                                spaceSwipeComposingEmpty = state.fullComposingDisplay.isEmpty(),
                                spaceSwipeStepDp = settings.spaceSwipeStepDp,
                                onSwipeCursorStep = { delta ->
                                    onStageEntryHaptic()
                                    controller.moveCursor(delta)
                                }
                            ) { onSpaceHaptic(); controller.onQwertySpace() }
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
                            ) { onSpaceHaptic(); controller.onQwertyConvert() }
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
                                contentDesc = "Move cursor left",
                                repeatOnHold = true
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
                                contentDesc = "Move cursor right",
                                repeatOnHold = true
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
                            ) { onReturnHaptic(); controller.onEnter() }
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
    showPopup: Boolean = false,
    flickUpText: String? = null,
    flickUpHint: String? = null,
    flickSensitivityDp: Float = 30f,
    onPressChanged: (Boolean) -> Unit = {},
    onFlickUp: (() -> Unit)? = null,
    onClick: () -> Unit
) {
    var pressCount by remember(keyId) { mutableIntStateOf(0) }
    var isFlickUpActive by remember(keyId) { mutableStateOf(false) }
    val isPressed = pressCount > 0
    val density = LocalDensity.current
    val flickThresholdPx = remember(flickSensitivityDp, density.density) {
        FlickGestureResolver.effectiveEnterRadiusPx(flickSensitivityDp, density.density)
    }
    val upFlickResolver = remember(flickThresholdPx) {
        QwertyUpFlickResolver(enterRadiusPx = flickThresholdPx)
    }
    val canFlickUp = !flickUpText.isNullOrEmpty() && onFlickUp != null
    val popupOffsetY = -with(density) { (height + 8.dp).roundToPx() }
    val previewLabel = if (isFlickUpActive && !flickUpText.isNullOrEmpty()) flickUpText else label

    LaunchedEffect(isPressed) {
        onPressChanged(isPressed)
    }

    Box(
        modifier = modifier
            .height(height)
            .zIndex(if (isPressed) 25f else 0f)
    ) {
        Box(
            modifier = Modifier
                .matchParentSize()
                .clip(RoundedCornerShape(8.dp))
                .background(if (isPressed) palette.keyPressedBg else palette.keyBg)
                .border(0.7.dp, palette.border, RoundedCornerShape(8.dp))
                .registerSurfaceKey(
                    registry = registry,
                    keyId = keyId,
                    isCharacterKey = true,
                    onDown = {
                        pressCount++
                        upFlickResolver.onDown()
                        isFlickUpActive = false
                    },
                    onMove = { dx, dy ->
                        isFlickUpActive = canFlickUp && upFlickResolver.onMove(dx, dy)
                    },
                    onUp = { dx, dy ->
                        val triggeredFlickUp = canFlickUp && upFlickResolver.onUp(dx, dy)
                        isFlickUpActive = false
                        pressCount = (pressCount - 1).coerceAtLeast(0)
                        val flickUpHandler = if (triggeredFlickUp) onFlickUp else null
                        if (flickUpHandler != null) {
                            flickUpHandler()
                        } else {
                            onClick()
                        }
                    },
                    onCancel = {
                        upFlickResolver.reset()
                        isFlickUpActive = false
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
            if (!flickUpHint.isNullOrEmpty()) {
                Text(
                    text = flickUpHint,
                    fontSize = 8.sp,
                    lineHeight = 9.sp,
                    color = palette.subText.copy(alpha = 0.72f),
                    maxLines = 1,
                    modifier = Modifier
                        .align(Alignment.TopEnd)
                        .padding(top = 2.dp, end = 3.dp)
                )
            }
            Text(
                text = label,
                fontSize = 18.sp,
                fontWeight = FontWeight.Medium,
                color = palette.keyText
            )
        }

        if (showPopup && isPressed) {
            Box(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .offset { IntOffset(0, popupOffsetY) }
                    .size(width = 40.dp, height = 46.dp)
                    .shadow(8.dp, RoundedCornerShape(10.dp))
                    .clip(RoundedCornerShape(10.dp))
                    .background(if (isFlickUpActive) palette.accentBg else palette.popupBg),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = previewLabel,
                    fontSize = 22.sp,
                    fontWeight = FontWeight.Bold,
                    color = if (isFlickUpActive) palette.accentText else palette.popupText
                )
            }
        }
    }
}

@Composable
private fun GojuonKeyboardGrid(
    state: KeyboardUiState,
    settings: SumireSettings,
    palette: KeyboardSkinPalette,
    controller: KeyboardController,
    onHaptic: () -> Unit,
    onDeleteHaptic: () -> Unit,
    onSpaceHaptic: () -> Unit,
    onReturnHaptic: () -> Unit,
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
    val showPopup = settings.showKeyPopup
    val activePopupKeys = remember { mutableStateMapOf<String, Int>() }

    KeyboardTouchSurface(settings = settings) { registry ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 4.dp),
            verticalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            rows.forEachIndexed { rowIdx, row ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .zIndex(if (activePopupKeys.containsValue(rowIdx)) 25f else 0f),
                    horizontalArrangement = Arrangement.spacedBy(3.dp)
                ) {
                    row.forEachIndexed { colIdx, ch ->
                        val keyId = "gojuon_${rowIdx}_$colIdx"
                        QwertyCharKey(
                            keyId = keyId,
                            registry = registry,
                            label = ch,
                            palette = palette,
                            height = rowH,
                            modifier = Modifier.weight(1f),
                            showPopup = showPopup,
                            onPressChanged = { p -> if (p) activePopupKeys[keyId] = rowIdx else activePopupKeys.remove(keyId) }
                        ) {
                            onHaptic()
                            if (ch == "゛") controller.onDakutenCycle() else controller.onTenKeyCharacter(ch)
                        }
                    }
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                val isKatakanaConvert = state.composingReading.isNotEmpty()
                val nextModeLabel = InputModeManager.modeSwitchLabel(state.mode, state.enabledModes)
                val keyLabel = if (isKatakanaConvert) {
                    KeyboardController.katakanaSwitchActionLabel(
                        current = state.katakanaOverride,
                        switchMode = settings.kanaKatakanaSwitchMode
                    )
                } else {
                    nextModeLabel
                }
                ActionKey(
                    keyId = "gojuon_mode",
                    registry = registry,
                    label = keyLabel,
                    palette = palette,
                    height = rowH,
                    modifier = Modifier
                        .weight(1.3f)
                        .testTag("gojuon_mode_button"),
                    isAccent = isKatakanaConvert && state.katakanaOverride != ComposingKatakanaOverride.NONE,
                    contentDesc = if (isKatakanaConvert) {
                        "カタカナ変換 ($keyLabel) ・ 長押しでアプリ設定"
                    } else {
                        "モード切替 ($nextModeLabel) ・ 長押しでアプリ設定"
                    },
                    onLongPress = { onStageEntryHaptic(); controller.openAppSettings() }
                ) {
                    onHaptic()
                    if (isKatakanaConvert) {
                        controller.onConvertComposingToKatakana()
                    } else {
                        controller.cycleMode()
                    }
                }
                ActionKey(
                    keyId = "gojuon_space",
                    registry = registry,
                    label = "変換 / 空白",
                    palette = palette,
                    height = rowH,
                    modifier = Modifier.weight(2.6f),
                    isSpecial = false,
                    contentDesc = "Space",
                    spaceSwipeCursor = settings.spaceSwipeCursorEnabled,
                    spaceSwipeComposingEmpty = state.fullComposingDisplay.isEmpty(),
                    spaceSwipeStepDp = settings.spaceSwipeStepDp,
                    onSwipeCursorStep = { delta ->
                        onStageEntryHaptic()
                        controller.moveCursor(delta)
                    }
                ) {
                    onSpaceHaptic(); controller.onSpaceOrConvert()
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
                    onNormalHaptic = onDeleteHaptic,
                    onStageEntryHaptic = onStageEntryHaptic,
                    onStrongHaptic = onStrongHaptic
                )
                ActionKey("gojuon_enter", registry, "改行", palette, rowH, Modifier.weight(1.3f), isAccent = true, icon = Icons.AutoMirrored.Filled.KeyboardReturn, contentDesc = "Enter") {
                    onReturnHaptic(); controller.onEnter()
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
    onDeleteHaptic: () -> Unit,
    onSpaceHaptic: () -> Unit,
    onReturnHaptic: () -> Unit,
    onStageEntryHaptic: () -> Unit,
    onStrongHaptic: () -> Unit
) {
    val active = state.activeCustomKeyboard
    val cols = active?.columns?.coerceIn(2, 6) ?: 3
    val keys = state.customKeys.ifEmpty { defaultCustomTemplateKeys() }
    val rowH = settings.keyHeightDp.dp
    val activeFlickKeys = remember { mutableStateMapOf<String, Int>() }

    KeyboardTouchSurface(settings = settings) { registry ->
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 5.dp),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            keys.chunked(cols).forEachIndexed { rowIdx, rowKeys ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .zIndex(if (activeFlickKeys.containsValue(rowIdx)) 30f else 0f),
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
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
                        val keyId = "custom_key_${rowIdx}_$colIdx"
                        FlickKeyButton(
                            keyId = keyId,
                            registry = registry,
                            model = model,
                            settings = settings,
                            palette = palette,
                            height = rowH,
                            modifier = Modifier.weight(1f),
                            onActiveChanged = { activeFlag ->
                                if (activeFlag) activeFlickKeys[keyId] = rowIdx
                                else activeFlickKeys.remove(keyId)
                            },
                            onCommitChar = { ch ->
                                onHaptic()
                                controller.onTenKeyCharacter(ch)
                            }
                        )
                    }
                }
            }
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                val isKatakanaConvert = state.composingReading.isNotEmpty()
                val nextModeLabel = InputModeManager.modeSwitchLabel(state.mode, state.enabledModes)
                val keyLabel = if (isKatakanaConvert) {
                    KeyboardController.katakanaSwitchActionLabel(
                        current = state.katakanaOverride,
                        switchMode = settings.kanaKatakanaSwitchMode
                    )
                } else {
                    nextModeLabel
                }
                ActionKey(
                    keyId = "custom_mode",
                    registry = registry,
                    label = keyLabel,
                    palette = palette,
                    height = rowH,
                    modifier = Modifier
                        .weight(0.95f)
                        .testTag("custom_mode_button"),
                    isAccent = isKatakanaConvert && state.katakanaOverride != ComposingKatakanaOverride.NONE,
                    fontSize = 11.5.sp,
                    contentDesc = if (isKatakanaConvert) {
                        "カタカナ変換 ($keyLabel) ・ 長押しでアプリ設定"
                    } else {
                        "モード切替 ($nextModeLabel) ・ 長押しでアプリ設定"
                    },
                    onLongPress = { onStageEntryHaptic(); controller.openAppSettings() }
                ) {
                    onHaptic()
                    if (isKatakanaConvert) {
                        controller.onConvertComposingToKatakana()
                    } else {
                        controller.cycleMode()
                    }
                }
                ActionKey(
                    keyId = "custom_cursor_left",
                    registry = registry,
                    label = "←",
                    palette = palette,
                    height = rowH,
                    modifier = Modifier.weight(0.75f),
                    icon = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    iconSize = 18.dp,
                    contentDesc = "Move cursor left",
                    repeatOnHold = true
                ) { onHaptic(); controller.moveCursor(-1) }
                ActionKey(
                    keyId = "custom_space",
                    registry = registry,
                    label = if (state.fullComposingDisplay.isNotEmpty()) "変換" else "空白",
                    palette = palette,
                    height = rowH,
                    modifier = Modifier.weight(1.45f),
                    isSpecial = false,
                    fontSize = 12.sp,
                    contentDesc = "Space or Convert",
                    spaceSwipeCursor = settings.spaceSwipeCursorEnabled,
                    spaceSwipeComposingEmpty = state.fullComposingDisplay.isEmpty(),
                    spaceSwipeStepDp = settings.spaceSwipeStepDp,
                    onSwipeCursorStep = { delta ->
                        onStageEntryHaptic()
                        controller.moveCursor(delta)
                    }
                ) {
                    onSpaceHaptic(); controller.onSpaceOrConvert()
                }
                ActionKey(
                    keyId = "custom_cursor_right",
                    registry = registry,
                    label = "→",
                    palette = palette,
                    height = rowH,
                    modifier = Modifier.weight(0.75f),
                    icon = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    iconSize = 18.dp,
                    contentDesc = "Move cursor right",
                    repeatOnHold = true
                ) { onHaptic(); controller.moveCursor(1) }
                ActionKey(
                    keyId = "custom_emoji",
                    registry = registry,
                    label = "記・絵",
                    palette = palette,
                    height = rowH,
                    modifier = Modifier.weight(0.85f),
                    fontSize = 11.sp,
                    contentDesc = "Open symbol drawer"
                ) { onHaptic(); controller.toggleDrawer(DrawerTab.EMOJI) }
                DeleteActionKey(
                    keyId = "custom_delete",
                    registry = registry,
                    hasComposingText = state.fullComposingDisplay.isNotEmpty(),
                    settings = settings,
                    palette = palette,
                    height = rowH,
                    modifier = Modifier.weight(0.95f),
                    controller = controller,
                    onNormalHaptic = onDeleteHaptic,
                    onStageEntryHaptic = onStageEntryHaptic,
                    onStrongHaptic = onStrongHaptic
                )
                ActionKey(
                    keyId = "custom_enter",
                    registry = registry,
                    label = if (state.fullComposingDisplay.isNotEmpty()) "確定" else "改行",
                    palette = palette,
                    height = rowH,
                    modifier = Modifier.weight(1.0f),
                    isAccent = true,
                    icon = Icons.AutoMirrored.Filled.KeyboardReturn,
                    contentDesc = "Enter"
                ) {
                    onReturnHaptic(); controller.onEnter()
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
    val repeatScope = rememberCoroutineScope()
    val repeatTracker = remember(keyId) { DeleteRepeatTracker() }
    val latestController by rememberUpdatedState(controller)
    val latestOnNormalHaptic by rememberUpdatedState(onNormalHaptic)
    val latestOnStrongHaptic by rememberUpdatedState(onStrongHaptic)
    var activeStage by remember { mutableStateOf<DeleteKeyFlickStage?>(null) }

    DisposableEffect(repeatTracker) {
        onDispose {
            repeatTracker.cancel()
        }
    }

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
                        repeatTracker.start(
                            scope = repeatScope,
                            initialStage = DeleteKeyFlickStage.TAP,
                            onTick = {
                                latestController.onBackspace()
                                latestOnNormalHaptic()
                            }
                        )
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
                        repeatTracker.updateStage(moveRes.stage)
                        if (moveRes.enteredLongStage) {
                            onStageEntryHaptic()
                        }
                    },
                    onUp = { dx, dy ->
                        val repeated = repeatTracker.didRepeat
                        repeatTracker.cancel()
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
                        if (KeyRepeatSpec.shouldTriggerDeleteOnRelease(finalStage, repeated)) {
                            latestController.onDeleteGesture(
                                stage = finalStage,
                                onNormalHaptic = latestOnNormalHaptic,
                                onStrongHaptic = latestOnStrongHaptic
                            )
                        }
                    },
                    onCancel = {
                        repeatTracker.cancel()
                        activeStage = null
                        detector.onDown()
                    }
                )
                .semantics(mergeDescendants = true) {
                    contentDescription = "Backspace"
                    onClick {
                        latestController.onDeleteGesture(
                            stage = DeleteKeyFlickStage.TAP,
                            onNormalHaptic = latestOnNormalHaptic,
                            onStrongHaptic = latestOnStrongHaptic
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

private class DeleteRepeatTracker {
    var pressed: Boolean = false
    var stage: DeleteKeyFlickStage? = null
    var didRepeat: Boolean = false
    var job: Job? = null

    fun start(
        scope: kotlinx.coroutines.CoroutineScope,
        initialStage: DeleteKeyFlickStage,
        onTick: () -> Unit
    ) {
        cancel()
        pressed = true
        stage = initialStage
        didRepeat = false
        job = scope.launch {
            delay(KeyRepeatSpec.DELETE_INITIAL_DELAY_MS)
            while (KeyRepeatSpec.shouldContinueDeleteRepeat(pressed, stage)) {
                didRepeat = true
                onTick()
                delay(KeyRepeatSpec.DELETE_REPEAT_INTERVAL_MS)
            }
        }
    }

    fun updateStage(nextStage: DeleteKeyFlickStage) {
        stage = nextStage
        if (nextStage != DeleteKeyFlickStage.TAP) {
            job?.cancel()
            job = null
        }
    }

    fun cancel() {
        pressed = false
        stage = null
        didRepeat = false
        job?.cancel()
        job = null
    }
}

private class ActionRepeatTracker {
    var pressed: Boolean = false
    var didRepeat: Boolean = false
    var job: Job? = null

    fun start(
        scope: kotlinx.coroutines.CoroutineScope,
        initialDelayMs: Long,
        intervalMs: Long,
        onTick: () -> Unit
    ) {
        cancel()
        pressed = true
        didRepeat = false
        job = scope.launch {
            delay(initialDelayMs)
            while (pressed) {
                didRepeat = true
                onTick()
                delay(intervalMs)
            }
        }
    }

    fun cancel() {
        pressed = false
        didRepeat = false
        job?.cancel()
        job = null
    }
}

private class ActionLongPressTracker {
    var didFire: Boolean = false
        private set
    private var job: Job? = null

    fun start(
        scope: kotlinx.coroutines.CoroutineScope,
        delayMs: Long,
        onTriggered: () -> Unit
    ) {
        cancel()
        didFire = false
        job = scope.launch {
            delay(delayMs)
            didFire = true
            onTriggered()
        }
    }

    fun cancel() {
        didFire = false
        job?.cancel()
        job = null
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
    repeatOnHold: Boolean = false,
    repeatInitialDelayMs: Long = KeyRepeatSpec.CURSOR_INITIAL_DELAY_MS,
    repeatIntervalMs: Long = KeyRepeatSpec.CURSOR_REPEAT_INTERVAL_MS,
    spaceSwipeCursor: Boolean = false,
    spaceSwipeComposingEmpty: Boolean = true,
    spaceSwipeStepDp: Float = 14f,
    onSwipeCursorStep: ((Int) -> Unit)? = null,
    onLongPress: (() -> Unit)? = null,
    longPressDelayMs: Long = 450L,
    onClick: () -> Unit
) {
    var pressCount by remember(keyId) { mutableIntStateOf(0) }
    var isSwipingCursor by remember(keyId) { mutableStateOf(false) }
    val density = LocalDensity.current
    val swipeStepPx = with(density) { spaceSwipeStepDp.dp.toPx() }
    val longPressCancelPx = with(density) { 24.dp.toPx() }
    val swipeTracker = remember(keyId, swipeStepPx) { SpaceSwipeCursorTracker(stepThresholdPx = swipeStepPx) }
    val repeatScope = rememberCoroutineScope()
    val repeatTracker = remember(keyId) { ActionRepeatTracker() }
    val longPressTracker = remember(keyId) { ActionLongPressTracker() }
    val latestOnClick by rememberUpdatedState(onClick)
    val latestRepeatOnHold by rememberUpdatedState(repeatOnHold)
    val latestSpaceSwipeEnabled by rememberUpdatedState(spaceSwipeCursor)
    val latestComposingEmpty by rememberUpdatedState(spaceSwipeComposingEmpty)
    val latestOnSwipeCursorStep by rememberUpdatedState(onSwipeCursorStep)
    val latestOnLongPress by rememberUpdatedState(onLongPress)

    DisposableEffect(repeatTracker, longPressTracker) {
        onDispose {
            repeatTracker.cancel()
            longPressTracker.cancel()
        }
    }

    val isPressed = pressCount > 0
    val bg = when {
        isSwipingCursor -> palette.accentBg.copy(alpha = 0.24f)
        isAccent -> palette.accentBg
        isPressed -> palette.keyPressedBg
        isSpecial -> palette.specialKeyBg
        else -> palette.keyBg
    }
    val fg = when {
        isSwipingCursor -> palette.accentBg
        isAccent -> palette.accentText
        else -> palette.keyText
    }
    Box(
        modifier = modifier
            .height(height)
            .clip(RoundedCornerShape(10.dp))
            .background(bg)
            .border(
                width = if (isSwipingCursor) 1.2.dp else 0.8.dp,
                color = if (isSwipingCursor) palette.accentBg else palette.border,
                shape = RoundedCornerShape(10.dp)
            )
            .registerSurfaceKey(
                registry = registry,
                keyId = keyId,
                onDown = {
                    pressCount++
                    swipeTracker.onDown()
                    isSwipingCursor = false
                    if (latestRepeatOnHold) {
                        repeatTracker.start(
                            scope = repeatScope,
                            initialDelayMs = repeatInitialDelayMs,
                            intervalMs = repeatIntervalMs,
                            onTick = { latestOnClick() }
                        )
                    } else {
                        val lpHandler = latestOnLongPress
                        if (lpHandler != null) {
                            longPressTracker.start(
                                scope = repeatScope,
                                delayMs = longPressDelayMs,
                                onTriggered = lpHandler
                            )
                        }
                    }
                },
                onMove = { dx, dy ->
                    if (kotlin.math.hypot(dx.toDouble(), dy.toDouble()) > longPressCancelPx) {
                        longPressTracker.cancel()
                    }
                    val swipeHandler = latestOnSwipeCursorStep
                    if (swipeHandler != null) {
                        val delta = swipeTracker.onMove(
                            dx = dx,
                            dy = dy,
                            enabled = latestSpaceSwipeEnabled,
                            composingEmpty = latestComposingEmpty
                        )
                        isSwipingCursor = swipeTracker.isActive
                        if (swipeTracker.isActive) {
                            longPressTracker.cancel()
                        }
                        if (delta != 0) {
                            swipeHandler(delta)
                        }
                    }
                },
                onUp = { _, _ ->
                    val didSwipe = swipeTracker.onUp()
                    isSwipingCursor = false
                    val didRepeat = repeatTracker.didRepeat
                    repeatTracker.cancel()
                    val didLongPress = longPressTracker.didFire
                    longPressTracker.cancel()
                    pressCount = (pressCount - 1).coerceAtLeast(0)
                    if (!didSwipe &&
                        !didLongPress &&
                        (!latestRepeatOnHold || KeyRepeatSpec.shouldTriggerActionOnRelease(didRepeat))
                    ) {
                        latestOnClick()
                    }
                },
                onCancel = {
                    swipeTracker.onCancel()
                    isSwipingCursor = false
                    repeatTracker.cancel()
                    longPressTracker.cancel()
                    pressCount = (pressCount - 1).coerceAtLeast(0)
                }
            )
            .semantics(mergeDescendants = true) {
                contentDescription = contentDesc
                onClick {
                    latestOnClick()
                    true
                }
            },
        contentAlignment = Alignment.Center
    ) {
        if (isSwipingCursor) {
            Text(
                text = "◀ 移動 ▶",
                fontSize = 11.sp,
                fontWeight = FontWeight.Bold,
                color = fg,
                textAlign = TextAlign.Center,
                maxLines = 1,
                softWrap = false,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(horizontal = 2.dp)
            )
        } else if (icon != null) {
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

@Composable
private fun SnippetDraftBanner(
    state: KeyboardUiState,
    palette: KeyboardSkinPalette,
    onSelectCategory: (QuickSnippetCategory) -> Unit,
    onSave: () -> Unit,
    onCancel: () -> Unit
) {
    val draft = state.snippetDraft
    val previewText = draft.text + state.fullComposingDisplay
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .background(palette.specialKeyBg)
            .border(0.8.dp, palette.accentBg)
            .padding(horizontal = 8.dp, vertical = 6.dp)
            .testTag("snippet_draft_banner"),
        verticalArrangement = Arrangement.spacedBy(5.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                QuickSnippetCategory.entries.forEach { cat ->
                    val selected = draft.category == cat
                    Surface(
                        color = if (selected) palette.accentBg else palette.keyBg,
                        shape = RoundedCornerShape(12.dp),
                        border = androidx.compose.foundation.BorderStroke(
                            0.7.dp,
                            if (selected) palette.accentBg else palette.border
                        ),
                        modifier = Modifier
                            .height(26.dp)
                            .clickable { onSelectCategory(cat) }
                            .testTag("snippet_draft_cat_${cat.id}")
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 8.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = cat.label,
                                fontSize = 11.sp,
                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                color = if (selected) palette.accentText else palette.keyText,
                                maxLines = 1
                            )
                        }
                    }
                }
            }

            Surface(
                color = palette.keyBg,
                shape = RoundedCornerShape(8.dp),
                border = androidx.compose.foundation.BorderStroke(0.7.dp, palette.border),
                modifier = Modifier
                    .height(28.dp)
                    .clickable { onCancel() }
                    .testTag("snippet_draft_cancel_button")
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = 9.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "取消",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Medium,
                        color = palette.keyText
                    )
                }
            }

            Surface(
                color = if (previewText.isNotBlank()) palette.accentBg else palette.keyBg.copy(alpha = 0.6f),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .height(28.dp)
                    .clickable(enabled = previewText.isNotBlank()) { onSave() }
                    .testTag("snippet_draft_save_button")
            ) {
                Box(
                    modifier = Modifier.padding(horizontal = 11.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "登録",
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (previewText.isNotBlank()) palette.accentText else palette.subText
                    )
                }
            }
        }

        Surface(
            color = palette.keyBg,
            shape = RoundedCornerShape(8.dp),
            border = androidx.compose.foundation.BorderStroke(0.7.dp, palette.border),
            modifier = Modifier.fillMaxWidth()
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Surface(
                    color = palette.accentBg.copy(alpha = 0.16f),
                    shape = RoundedCornerShape(6.dp)
                ) {
                    Text(
                        text = draft.category.label,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        color = palette.accentBg,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
                Text(
                    text = if (previewText.isEmpty()) {
                        "下のキーボードで登録する文を入力..."
                    } else {
                        previewText.replace('\n', '↵')
                    },
                    fontSize = 13.sp,
                    color = if (previewText.isEmpty()) palette.subText else palette.keyText,
                    maxLines = 2,
                    overflow = TextOverflow.Ellipsis,
                    modifier = Modifier.weight(1f)
                )
            }
        }
    }
}

private fun readSystemClipboardPlainText(context: Context): String {
    val cm = context.getSystemService(Context.CLIPBOARD_SERVICE) as? ClipboardManager ?: return ""
    val clip = cm.primaryClip ?: return ""
    if (clip.itemCount <= 0) return ""
    return clip.getItemAt(0)?.coerceToText(context)?.toString()?.trimEnd('\r').orEmpty()
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
private fun KeyboardUtilityDrawer(
    state: KeyboardUiState,
    settings: SumireSettings,
    palette: KeyboardSkinPalette,
    onSelectTab: (DrawerTab) -> Unit,
    onClose: () -> Unit,
    onCommitSymbol: (String, SymbolCategory) -> Unit,
    onRemoveRecent: (String) -> Unit,
    onClearRecent: () -> Unit,
    onCommitText: (String) -> Unit,
    onCommitTemplate: (UserTemplateEntity) -> Unit,
    onCommitClipboard: (ClipboardHistoryItem) -> Unit,
    onCaptureClipboardText: (String) -> Unit,
    onRegisterSnippet: (QuickSnippetCategory, String) -> Boolean,
    onRegisterSnippetFromClipboardItem: (QuickSnippetCategory, ClipboardHistoryItem) -> Unit,
    onStartSnippetDraft: (QuickSnippetCategory) -> Unit,
    onDeleteTemplate: (Long) -> Unit,
    onRequestDeleteConfirm: (PendingLongPressDelete) -> Unit,
    onEditMoveCursor: (dx: Int, dy: Int, toStart: Boolean, toEnd: Boolean) -> Unit,
    onToggleEditSelection: () -> Unit,
    onEditSelectAll: () -> Unit,
    onEditCopy: () -> Unit,
    onEditCut: () -> Unit,
    onEditPaste: () -> Unit,
    onUndoCommit: () -> Unit,
    onUndoDelete: () -> Unit,
    onBackspace: () -> Unit,
    onEnter: () -> Unit
) {
    val context = LocalContext.current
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
    var isEditingTemplates by remember { mutableStateOf(false) }
    var isAddingTemplate by remember { mutableStateOf(false) }
    var selectedSnippetCategory by remember { mutableStateOf(QuickSnippetCategory.EMAIL) }
    var selectedTemplateCategory by remember { mutableStateOf<QuickSnippetCategory?>(null) }
    var templateVisibilityOverrides by remember(settings.showTemplatePasswordsByDefault) {
        mutableStateOf<Map<Long, Boolean>>(emptyMap())
    }
    var drawerFeedback by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(state.isSymbolDrawerOpen) {
        if (!state.isSymbolDrawerOpen) {
            selectedTemplateCategory = null
            isEditingTemplates = false
            isAddingTemplate = false
        }
    }

    val isTemplatesTab = state.activeDrawerTab == DrawerTab.TEMPLATES
    val sortedTemplates = remember(state.userTemplates, isTemplatesTab) {
        if (!isTemplatesTab) {
            emptyList()
        } else {
            QuickSnippetSpec.sortByRecentUsage(
                items = state.userTemplates,
                lastUsedAt = { it.lastUsedAt },
                createdAt = { it.createdAt },
                id = { it.id }
            )
        }
    }
    val templateCategories = remember(sortedTemplates, isTemplatesTab) {
        if (!isTemplatesTab) {
            emptyList()
        } else {
            QuickSnippetSpec.availableCategories(
                items = sortedTemplates,
                label = { it.label },
                reading = { it.reading }
            )
        }
    }
    val activeTemplateCategory = selectedTemplateCategory?.takeIf { it in templateCategories }
    val displayedTemplates = remember(sortedTemplates, activeTemplateCategory, isTemplatesTab) {
        if (!isTemplatesTab) {
            emptyList()
        } else if (activeTemplateCategory == null) {
            sortedTemplates
        } else {
            sortedTemplates.filter {
                QuickSnippetSpec.resolveCategory(it.label, it.reading) == activeTemplateCategory
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .height(278.dp)
            .background(palette.background)
            .padding(horizontal = 6.dp, vertical = 4.dp)
            .testTag("keyboard_utility_drawer")
    ) {
        // 1. Top Big Tabs: 最近 / 絵文字 / 顔文字 / 記号 / 定型文 / クリップボード / Markdown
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
                                    isEditingTemplates = false
                                    isAddingTemplate = false
                                    if (tab == DrawerTab.TEMPLATES) {
                                        selectedTemplateCategory = null
                                    }
                                    drawerFeedback = null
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

        // 2. Contextual Sub-bar: Genre Chips or Management Controls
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

            DrawerTab.TEMPLATES -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(28.dp)
                        .padding(horizontal = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = when {
                            drawerFeedback != null -> drawerFeedback!!
                            isAddingTemplate -> "種別を選んで定型文を登録"
                            sortedTemplates.isEmpty() -> "メール・PWなどよく使う文を保存"
                            activeTemplateCategory == null -> "最近使った順 (${displayedTemplates.size}件)"
                            else -> "${activeTemplateCategory.label} (${displayedTemplates.size}件)"
                        },
                        fontSize = 11.sp,
                        color = if (drawerFeedback != null) palette.accentBg else palette.subText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        if (!isAddingTemplate && sortedTemplates.isNotEmpty()) {
                            Surface(
                                color = if (isEditingTemplates) palette.accentBg else palette.specialKeyBg,
                                shape = RoundedCornerShape(12.dp),
                                border = androidx.compose.foundation.BorderStroke(0.7.dp, palette.border),
                                modifier = Modifier
                                    .height(24.dp)
                                    .clickable { isEditingTemplates = !isEditingTemplates }
                                    .testTag("drawer_templates_edit_toggle")
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 9.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = if (isEditingTemplates) "完了" else "削除",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = if (isEditingTemplates) palette.accentText else palette.keyText
                                    )
                                }
                            }
                        }
                        Surface(
                            color = if (isAddingTemplate) palette.specialKeyBg else palette.accentBg,
                            shape = RoundedCornerShape(12.dp),
                            border = androidx.compose.foundation.BorderStroke(
                                0.7.dp,
                                if (isAddingTemplate) palette.border else palette.accentBg
                            ),
                            modifier = Modifier
                                .height(24.dp)
                                .clickable {
                                    isEditingTemplates = false
                                    drawerFeedback = null
                                    isAddingTemplate = !isAddingTemplate
                                }
                                .testTag("drawer_templates_add_toggle")
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 9.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(3.dp)
                            ) {
                                if (!isAddingTemplate) {
                                    Icon(
                                        imageVector = Icons.Default.Add,
                                        contentDescription = "Add template",
                                        tint = palette.accentText,
                                        modifier = Modifier.size(12.dp)
                                    )
                                }
                                Text(
                                    text = if (isAddingTemplate) "一覧に戻る" else "登録",
                                    fontSize = 10.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = if (isAddingTemplate) palette.keyText else palette.accentText
                                )
                            }
                        }
                    }
                }
                if (!isAddingTemplate && sortedTemplates.isNotEmpty()) {
                    Spacer(modifier = Modifier.height(4.dp))
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(26.dp)
                            .horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(5.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        val recentSelected = activeTemplateCategory == null
                        Surface(
                            color = if (recentSelected) palette.accentBg.copy(alpha = 0.20f) else palette.specialKeyBg,
                            shape = RoundedCornerShape(14.dp),
                            border = androidx.compose.foundation.BorderStroke(
                                0.8.dp,
                                if (recentSelected) palette.accentBg else palette.border
                            ),
                            modifier = Modifier
                                .height(24.dp)
                                .clickable { selectedTemplateCategory = null }
                                .testTag("drawer_template_tab_recent")
                        ) {
                            Box(
                                modifier = Modifier.padding(horizontal = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = "最近使った",
                                    fontSize = 11.sp,
                                    fontWeight = if (recentSelected) FontWeight.Bold else FontWeight.Normal,
                                    color = if (recentSelected) palette.accentBg else palette.keyText,
                                    maxLines = 1
                                )
                            }
                        }
                        templateCategories.forEach { category ->
                            val selected = activeTemplateCategory == category
                            Surface(
                                color = if (selected) palette.accentBg.copy(alpha = 0.20f) else palette.specialKeyBg,
                                shape = RoundedCornerShape(14.dp),
                                border = androidx.compose.foundation.BorderStroke(
                                    0.8.dp,
                                    if (selected) palette.accentBg else palette.border
                                ),
                                modifier = Modifier
                                    .height(24.dp)
                                    .clickable { selectedTemplateCategory = category }
                                    .testTag("drawer_template_tab_${category.id}")
                            ) {
                                Box(
                                    modifier = Modifier.padding(horizontal = 10.dp),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = category.label,
                                        fontSize = 11.sp,
                                        fontWeight = if (selected) FontWeight.Bold else FontWeight.Normal,
                                        color = if (selected) palette.accentBg else palette.keyText,
                                        maxLines = 1
                                    )
                                }
                            }
                        }
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
            }

            DrawerTab.CLIPBOARD -> {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(28.dp)
                        .padding(horizontal = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = drawerFeedback ?: if (state.clipboardItems.isEmpty()) {
                            "コピーしたテキストの履歴"
                        } else {
                            "クリップボード履歴 (${state.clipboardItems.size}件)"
                        },
                        fontSize = 11.sp,
                        color = if (drawerFeedback != null) palette.accentBg else palette.subText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Surface(
                        color = palette.specialKeyBg,
                        shape = RoundedCornerShape(12.dp),
                        border = androidx.compose.foundation.BorderStroke(0.7.dp, palette.border),
                        modifier = Modifier
                            .height(24.dp)
                            .clickable {
                                val clip = readSystemClipboardPlainText(context)
                                if (clip.isBlank()) {
                                    drawerFeedback = "端末クリップボードは空です"
                                } else {
                                    drawerFeedback = null
                                    onCaptureClipboardText(clip)
                                }
                            }
                            .testTag("drawer_clipboard_capture_button")
                    ) {
                        Box(
                            modifier = Modifier.padding(horizontal = 9.dp),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = "端末から取込",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = palette.keyText
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(4.dp))
            }

            DrawerTab.MARKDOWN, DrawerTab.EDIT -> Unit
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
                        onRemoveRecent = onRemoveRecent,
                        onRequestLongRemoveRecent = { text ->
                            onRequestDeleteConfirm(PendingLongPressDelete.RecentSymbol(text))
                        }
                    )
                }

                DrawerTab.EMOJI -> {
                    val selectedId = selectedGenreByCategory[SymbolCategory.EMOJI]
                    val genre = state.emojiGenres.firstOrNull { it.id == selectedId }
                        ?: state.emojiGenres.firstOrNull()
                    EmojiOrSymbolGrid(
                        items = genre?.items.orEmpty(),
                        category = SymbolCategory.EMOJI,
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
                        category = SymbolCategory.SYMBOL,
                        minCellWidth = 48.dp,
                        fontSizeSp = 18,
                        palette = palette,
                        onItemClick = { onCommitSymbol(it, SymbolCategory.SYMBOL) }
                    )
                }

                DrawerTab.TEMPLATES -> {
                    if (isAddingTemplate) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(horizontal = 2.dp, vertical = 2.dp)
                                .testTag("drawer_templates_add_panel"),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(5.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                QuickSnippetCategory.entries.forEach { category ->
                                    val selected = selectedSnippetCategory == category
                                    Surface(
                                        color = if (selected) palette.accentBg else palette.keyBg,
                                        shape = RoundedCornerShape(14.dp),
                                        border = androidx.compose.foundation.BorderStroke(
                                            0.8.dp,
                                            if (selected) palette.accentBg else palette.border
                                        ),
                                        modifier = Modifier
                                            .height(28.dp)
                                            .clickable { selectedSnippetCategory = category }
                                            .testTag("drawer_template_cat_${category.id}")
                                    ) {
                                        Box(
                                            modifier = Modifier.padding(horizontal = 10.dp),
                                            contentAlignment = Alignment.Center
                                        ) {
                                            Text(
                                                text = category.label,
                                                fontSize = 11.sp,
                                                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
                                                color = if (selected) palette.accentText else palette.keyText,
                                                maxLines = 1
                                            )
                                        }
                                    }
                                }
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                Surface(
                                    color = palette.accentBg,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(42.dp)
                                        .clickable {
                                            isAddingTemplate = false
                                            drawerFeedback = null
                                            onStartSnippetDraft(selectedSnippetCategory)
                                        }
                                        .testTag("drawer_template_start_draft_button")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Keyboard,
                                            contentDescription = "Type snippet with keyboard",
                                            tint = palette.accentText,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text(
                                            text = "文字を入力して登録",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.Bold,
                                            color = palette.accentText,
                                            maxLines = 1
                                        )
                                    }
                                }

                                Surface(
                                    color = palette.keyBg,
                                    shape = RoundedCornerShape(10.dp),
                                    border = androidx.compose.foundation.BorderStroke(0.9.dp, palette.border),
                                    modifier = Modifier
                                        .weight(1f)
                                        .height(42.dp)
                                        .clickable {
                                            val clip = readSystemClipboardPlainText(context)
                                            if (clip.isBlank()) {
                                                drawerFeedback = "クリップボードに文字がありません"
                                            } else if (onRegisterSnippet(selectedSnippetCategory, clip)) {
                                                drawerFeedback = null
                                                isAddingTemplate = false
                                            }
                                        }
                                        .testTag("drawer_template_from_clipboard_button")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 10.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.Center
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.ContentPaste,
                                            contentDescription = "Register from clipboard",
                                            tint = palette.keyText,
                                            modifier = Modifier.size(16.dp)
                                        )
                                        Spacer(modifier = Modifier.width(5.dp))
                                        Text(
                                            text = "クリップボードから登録",
                                            fontSize = 12.sp,
                                            fontWeight = FontWeight.SemiBold,
                                            color = palette.keyText,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }

                            if (state.clipboardItems.isNotEmpty()) {
                                Text(
                                    text = "またはクリップボード履歴をタップして「${selectedSnippetCategory.label}」に登録:",
                                    fontSize = 10.sp,
                                    color = palette.subText
                                )
                                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                    state.clipboardItems.take(4).forEach { clipItem ->
                                        Surface(
                                            color = palette.keyBg,
                                            shape = RoundedCornerShape(8.dp),
                                            border = androidx.compose.foundation.BorderStroke(0.7.dp, palette.border),
                                            modifier = Modifier
                                                .fillMaxWidth()
                                                .clickable {
                                                    onRegisterSnippetFromClipboardItem(selectedSnippetCategory, clipItem)
                                                    drawerFeedback = null
                                                    isAddingTemplate = false
                                                }
                                                .testTag("drawer_template_pick_clip_${clipItem.id}")
                                        ) {
                                            Text(
                                                text = clipItem.preview,
                                                fontSize = 11.sp,
                                                color = palette.keyText,
                                                maxLines = 1,
                                                overflow = TextOverflow.Ellipsis,
                                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    } else if (sortedTemplates.isEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 12.dp),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "メールアドレス・パスワード・住所などよく使う文を登録できます",
                                color = palette.subText,
                                fontSize = 12.sp,
                                textAlign = TextAlign.Center
                            )
                            Spacer(modifier = Modifier.height(10.dp))
                            Surface(
                                color = palette.accentBg,
                                shape = RoundedCornerShape(10.dp),
                                modifier = Modifier
                                    .height(36.dp)
                                    .clickable {
                                        drawerFeedback = null
                                        isAddingTemplate = true
                                    }
                                    .testTag("drawer_templates_empty_add_button")
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 14.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Default.Add,
                                        contentDescription = "Add snippet",
                                        tint = palette.accentText,
                                        modifier = Modifier.size(16.dp)
                                    )
                                    Text(
                                        text = "よく使う文を登録する",
                                        fontSize = 12.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = palette.accentText
                                    )
                                }
                            }
                        }
                    } else {
                        LazyVerticalGrid(
                            columns = GridCells.Fixed(2),
                            verticalArrangement = Arrangement.spacedBy(5.dp),
                            horizontalArrangement = Arrangement.spacedBy(5.dp),
                            modifier = Modifier.fillMaxSize()
                        ) {
                            items(displayedTemplates, key = { it.id }) { tpl ->
                                val sensitive = QuickSnippetSpec.isSensitiveSnippet(tpl.label, tpl.reading)
                                val revealed = QuickSnippetSpec.isSensitiveRevealed(
                                    defaultShowPasswords = settings.showTemplatePasswordsByDefault,
                                    perItemOverride = templateVisibilityOverrides[tpl.id]
                                )
                                val badgeText = QuickSnippetSpec.displayBadge(tpl.label, tpl.reading)
                                val preview = QuickSnippetSpec.previewContent(
                                    content = tpl.content,
                                    sensitive = sensitive,
                                    revealed = revealed
                                )
                                Box(
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .background(palette.keyBg)
                                        .border(
                                            0.8.dp,
                                            if (isEditingTemplates) palette.accentBg.copy(alpha = 0.7f) else palette.border,
                                            RoundedCornerShape(8.dp)
                                        )
                                        .combinedClickable(
                                            onClick = {
                                                if (isEditingTemplates) {
                                                    onDeleteTemplate(tpl.id)
                                                } else {
                                                    onCommitTemplate(tpl)
                                                }
                                            },
                                            onLongClick = {
                                                onRequestDeleteConfirm(
                                                    PendingLongPressDelete.Template(
                                                        id = tpl.id,
                                                        label = badgeText,
                                                        preview = preview
                                                    )
                                                )
                                            }
                                        )
                                        .padding(horizontal = 8.dp, vertical = 6.dp)
                                        .testTag("drawer_template_item_${tpl.id}")
                                ) {
                                    Column(
                                        modifier = Modifier.fillMaxWidth(),
                                        verticalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Row(
                                            modifier = Modifier.fillMaxWidth(),
                                            verticalAlignment = Alignment.CenterVertically,
                                            horizontalArrangement = Arrangement.SpaceBetween
                                        ) {
                                            Row(
                                                verticalAlignment = Alignment.CenterVertically,
                                                horizontalArrangement = Arrangement.spacedBy(4.dp),
                                                modifier = Modifier.weight(1f)
                                            ) {
                                                Surface(
                                                    color = palette.accentBg.copy(alpha = 0.16f),
                                                    shape = RoundedCornerShape(5.dp)
                                                ) {
                                                    Text(
                                                        text = badgeText,
                                                        fontSize = 10.sp,
                                                        fontWeight = FontWeight.Bold,
                                                        color = palette.accentBg,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis,
                                                        modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp)
                                                    )
                                                }
                                                if (tpl.reading.isNotBlank() && tpl.reading != badgeText) {
                                                    Text(
                                                        text = tpl.reading,
                                                        fontSize = 9.sp,
                                                        color = palette.subText,
                                                        maxLines = 1,
                                                        overflow = TextOverflow.Ellipsis
                                                    )
                                                }
                                            }
                                            if (isEditingTemplates) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(16.dp)
                                                        .clip(CircleShape)
                                                        .background(palette.accentBg),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = Icons.Default.Close,
                                                        contentDescription = "Delete template",
                                                        tint = palette.accentText,
                                                        modifier = Modifier.size(11.dp)
                                                    )
                                                }
                                            } else if (sensitive) {
                                                Box(
                                                    modifier = Modifier
                                                        .size(22.dp)
                                                        .clip(CircleShape)
                                                        .clickable {
                                                            templateVisibilityOverrides =
                                                                templateVisibilityOverrides + (tpl.id to !revealed)
                                                        }
                                                        .testTag("drawer_template_reveal_${tpl.id}"),
                                                    contentAlignment = Alignment.Center
                                                ) {
                                                    Icon(
                                                        imageVector = if (revealed) Icons.Default.VisibilityOff else Icons.Default.Visibility,
                                                        contentDescription = if (revealed) "Hide secret" else "Reveal secret",
                                                        tint = palette.subText,
                                                        modifier = Modifier.size(14.dp)
                                                    )
                                                }
                                            }
                                        }
                                        Text(
                                            text = preview,
                                            fontSize = 12.sp,
                                            color = palette.keyText,
                                            maxLines = 2,
                                            overflow = TextOverflow.Ellipsis
                                        )
                                    }
                                }
                            }
                        }
                    }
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
                            items(state.clipboardItems, key = { it.id }) { item ->
                                Surface(
                                    color = if (item.isPinned) {
                                        palette.accentBg.copy(alpha = 0.14f)
                                    } else {
                                        palette.keyBg
                                    },
                                    shape = RoundedCornerShape(8.dp),
                                    border = androidx.compose.foundation.BorderStroke(
                                        if (item.isPinned) 1.2.dp else 0.8.dp,
                                        if (item.isPinned) palette.accentBg else palette.border
                                    ),
                                    modifier = Modifier
                                        .clip(RoundedCornerShape(8.dp))
                                        .combinedClickable(
                                            onClick = { onCommitClipboard(item) },
                                            onLongClick = {
                                                onRequestDeleteConfirm(PendingLongPressDelete.Clipboard(item))
                                            }
                                        )
                                        .testTag("drawer_clipboard_item_${item.id}")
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

                DrawerTab.EDIT -> {
                    CursorEditingPad(
                        state = state,
                        palette = palette,
                        onMoveCursor = onEditMoveCursor,
                        onToggleSelection = onToggleEditSelection,
                        onSelectAll = onEditSelectAll,
                        onCopy = onEditCopy,
                        onCut = onEditCut,
                        onPaste = onEditPaste,
                        onUndoCommit = onUndoCommit,
                        onUndoDelete = onUndoDelete
                    )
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
                    state.activeDrawerTab == DrawerTab.CLIPBOARD -> "タップで貼り付け・長押しで1件削除"
                    state.activeDrawerTab == DrawerTab.TEMPLATES && isAddingTemplate -> "種別を選んで登録"
                    state.activeDrawerTab == DrawerTab.TEMPLATES && isEditingTemplates -> "削除する項目をタップ"
                    state.activeDrawerTab == DrawerTab.TEMPLATES -> "タップで挿入・長押しで1件削除"
                    state.activeDrawerTab == DrawerTab.EDIT -> if (state.isEditSelectionMode) "選択モード中：矢印で範囲拡大" else "カーソル移動・範囲選択・コピペ"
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

            val drawerBackspaceScope = rememberCoroutineScope()
            val latestDrawerBackspace by rememberUpdatedState(onBackspace)
            var isDrawerBackspacePressed by remember { mutableStateOf(false) }
            Surface(
                color = if (isDrawerBackspacePressed) palette.keyPressedBg else palette.specialKeyBg,
                shape = RoundedCornerShape(8.dp),
                border = androidx.compose.foundation.BorderStroke(0.8.dp, palette.border),
                modifier = Modifier
                    .widthIn(min = 48.dp)
                    .height(34.dp)
                    .pointerInput(Unit) {
                        awaitEachGesture {
                            awaitFirstDown(requireUnconsumed = false)
                            isDrawerBackspacePressed = true
                            var repeated = false
                            val repeatJob = drawerBackspaceScope.launch {
                                delay(KeyRepeatSpec.DELETE_INITIAL_DELAY_MS)
                                while (true) {
                                    repeated = true
                                    latestDrawerBackspace()
                                    delay(KeyRepeatSpec.DELETE_REPEAT_INTERVAL_MS)
                                }
                            }
                            val up = waitForUpOrCancellation()
                            repeatJob.cancel()
                            isDrawerBackspacePressed = false
                            if (up != null && KeyRepeatSpec.shouldTriggerActionOnRelease(repeated)) {
                                latestDrawerBackspace()
                            }
                        }
                    }
                    .semantics {
                        contentDescription = "Backspace"
                        onClick {
                            latestDrawerBackspace()
                            true
                        }
                    }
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
    onRemoveRecent: (String) -> Unit,
    onRequestLongRemoveRecent: (String) -> Unit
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
                        onLongClick = { onRequestLongRemoveRecent(entry.text) }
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
    category: SymbolCategory,
    minCellWidth: androidx.compose.ui.unit.Dp,
    fontSizeSp: Int,
    palette: KeyboardSkinPalette,
    onItemClick: (String) -> Unit
) {
    val cellShape = remember { RoundedCornerShape(8.dp) }
    val isEmoji = category == SymbolCategory.EMOJI
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = minCellWidth),
        verticalArrangement = Arrangement.spacedBy(4.dp),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        items(
            count = items.size,
            key = { index -> index },
            contentType = { "symbol_cell" }
        ) { index ->
            val item = items[index]
            val isWide = !isEmoji && SymbolCatalog.isWideDisplayText(item, category)
            Box(
                modifier = Modifier
                    .height(40.dp)
                    .clip(cellShape)
                    .background(palette.keyBg)
                    .border(0.6.dp, palette.border, cellShape)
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
    val cellShape = remember { RoundedCornerShape(8.dp) }
    LazyVerticalGrid(
        columns = GridCells.Adaptive(minSize = 112.dp),
        verticalArrangement = Arrangement.spacedBy(5.dp),
        horizontalArrangement = Arrangement.spacedBy(5.dp),
        modifier = Modifier.fillMaxSize()
    ) {
        items(
            count = items.size,
            key = { index -> index },
            contentType = { "kaomoji_cell" }
        ) { index ->
            val kaomoji = items[index]
            Box(
                modifier = Modifier
                    .height(40.dp)
                    .clip(cellShape)
                    .background(palette.keyBg)
                    .border(0.6.dp, palette.border, cellShape)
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

@Composable
private fun CursorEditingPad(
    state: KeyboardUiState,
    palette: KeyboardSkinPalette,
    onMoveCursor: (dx: Int, dy: Int, toStart: Boolean, toEnd: Boolean) -> Unit,
    onToggleSelection: () -> Unit,
    onSelectAll: () -> Unit,
    onCopy: () -> Unit,
    onCut: () -> Unit,
    onPaste: () -> Unit,
    onUndoCommit: () -> Unit,
    onUndoDelete: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxSize()
            .padding(vertical = 2.dp)
            .testTag("cursor_editing_pad"),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        // Left side: Clipboard, selection & undo utilities
        Column(
            modifier = Modifier
                .weight(0.95f)
                .fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                EditPadActionChip(
                    label = "全選択",
                    icon = Icons.Default.SelectAll,
                    palette = palette,
                    testTag = "edit_pad_select_all",
                    contentDesc = "Select all text",
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize(),
                    onClick = onSelectAll
                )
                EditPadActionChip(
                    label = "コピー",
                    icon = Icons.Default.ContentCopy,
                    palette = palette,
                    testTag = "edit_pad_copy",
                    contentDesc = "Copy selected text",
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize(),
                    onClick = onCopy
                )
            }
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                EditPadActionChip(
                    label = "切り取り",
                    icon = Icons.Default.ContentCut,
                    palette = palette,
                    testTag = "edit_pad_cut",
                    contentDesc = "Cut selected text",
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize(),
                    onClick = onCut
                )
                EditPadActionChip(
                    label = "貼り付け",
                    icon = Icons.Default.ContentPaste,
                    palette = palette,
                    testTag = "edit_pad_paste",
                    contentDesc = "Paste from clipboard",
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize(),
                    onClick = onPaste
                )
            }
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                EditPadActionChip(
                    label = "確定戻す",
                    icon = Icons.AutoMirrored.Filled.Undo,
                    palette = palette,
                    enabled = state.canUndoCommit,
                    testTag = "edit_pad_undo_commit",
                    contentDesc = "Undo last conversion commit",
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize(),
                    onClick = onUndoCommit
                )
                EditPadActionChip(
                    label = "削除戻す",
                    icon = Icons.AutoMirrored.Filled.Undo,
                    palette = palette,
                    enabled = state.canUndoDelete,
                    testTag = "edit_pad_undo_delete",
                    contentDesc = "Undo last deletion",
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize(),
                    onClick = onUndoDelete
                )
            }
        }

        // Right side: D-pad cursor movement + selection toggle + home/end
        Column(
            modifier = Modifier
                .weight(1.05f)
                .fillMaxSize(),
            verticalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            // Top row: Home | Up | End
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                EditPadActionChip(
                    label = "先頭",
                    icon = Icons.Default.FirstPage,
                    palette = palette,
                    testTag = "edit_pad_home",
                    contentDesc = "Move cursor to start",
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize(),
                    onClick = { onMoveCursor(0, 0, true, false) }
                )
                EditPadDirectionButton(
                    icon = Icons.Default.KeyboardArrowUp,
                    palette = palette,
                    testTag = "edit_pad_up",
                    contentDesc = "Move cursor up",
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize(),
                    onStep = { onMoveCursor(0, -1, false, false) }
                )
                EditPadActionChip(
                    label = "末尾",
                    icon = Icons.AutoMirrored.Filled.LastPage,
                    palette = palette,
                    testTag = "edit_pad_end",
                    contentDesc = "Move cursor to end",
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize(),
                    onClick = { onMoveCursor(0, 0, false, true) }
                )
            }

            // Middle row: Left | Select Toggle | Right
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                EditPadDirectionButton(
                    icon = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    palette = palette,
                    testTag = "edit_pad_left",
                    contentDesc = "Move cursor left",
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize(),
                    onStep = { onMoveCursor(-1, 0, false, false) }
                )
                EditPadActionChip(
                    label = if (state.isEditSelectionMode) "選択中" else "選択",
                    icon = null,
                    palette = palette,
                    isActive = state.isEditSelectionMode,
                    testTag = "edit_pad_select_toggle",
                    contentDesc = "Toggle text selection mode",
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize(),
                    onClick = onToggleSelection
                )
                EditPadDirectionButton(
                    icon = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    palette = palette,
                    testTag = "edit_pad_right",
                    contentDesc = "Move cursor right",
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize(),
                    onStep = { onMoveCursor(1, 0, false, false) }
                )
            }

            // Bottom row: centered Down key flanked by spacers
            Row(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(5.dp)
            ) {
                Spacer(modifier = Modifier.weight(1f))
                EditPadDirectionButton(
                    icon = Icons.Default.KeyboardArrowDown,
                    palette = palette,
                    testTag = "edit_pad_down",
                    contentDesc = "Move cursor down",
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxSize(),
                    onStep = { onMoveCursor(0, 1, false, false) }
                )
                Spacer(modifier = Modifier.weight(1f))
            }
        }
    }
}

@Composable
private fun EditPadActionChip(
    label: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector?,
    palette: KeyboardSkinPalette,
    modifier: Modifier = Modifier,
    isActive: Boolean = false,
    enabled: Boolean = true,
    testTag: String,
    contentDesc: String,
    onClick: () -> Unit
) {
    val bg = when {
        isActive -> palette.accentBg
        enabled -> palette.keyBg
        else -> palette.specialKeyBg.copy(alpha = 0.5f)
    }
    val fg = when {
        isActive -> palette.accentText
        enabled -> palette.keyText
        else -> palette.subText.copy(alpha = 0.55f)
    }
    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(8.dp))
            .background(bg)
            .border(
                0.8.dp,
                if (isActive) palette.accentBg else palette.border,
                RoundedCornerShape(8.dp)
            )
            .clickable(enabled = enabled, onClick = onClick)
            .semantics { contentDescription = contentDesc }
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(3.dp)
        ) {
            if (icon != null) {
                Icon(
                    imageVector = icon,
                    contentDescription = null,
                    tint = fg,
                    modifier = Modifier.size(14.dp)
                )
            }
            Text(
                text = label,
                fontSize = 11.sp,
                fontWeight = if (isActive) FontWeight.Bold else FontWeight.Medium,
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun EditPadDirectionButton(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    palette: KeyboardSkinPalette,
    testTag: String,
    contentDesc: String,
    modifier: Modifier = Modifier,
    onStep: () -> Unit
) {
    val repeatScope = rememberCoroutineScope()
    val repeatTracker = remember(testTag) { ActionRepeatTracker() }
    val latestOnStep by rememberUpdatedState(onStep)
    var isPressed by remember { mutableStateOf(false) }

    DisposableEffect(repeatTracker) {
        onDispose { repeatTracker.cancel() }
    }

    Box(
        modifier = modifier
            .minimumInteractiveComponentSize()
            .clip(RoundedCornerShape(8.dp))
            .background(if (isPressed) palette.keyPressedBg else palette.specialKeyBg)
            .border(0.8.dp, palette.border, RoundedCornerShape(8.dp))
            .pointerInput(testTag) {
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    isPressed = true
                    repeatTracker.start(
                        scope = repeatScope,
                        initialDelayMs = KeyRepeatSpec.CURSOR_INITIAL_DELAY_MS,
                        intervalMs = KeyRepeatSpec.CURSOR_REPEAT_INTERVAL_MS,
                        onTick = { latestOnStep() }
                    )
                    val up = waitForUpOrCancellation()
                    val didRepeat = repeatTracker.didRepeat
                    repeatTracker.cancel()
                    isPressed = false
                    if (up != null && KeyRepeatSpec.shouldTriggerActionOnRelease(didRepeat)) {
                        latestOnStep()
                    }
                }
            }
            .semantics {
                contentDescription = contentDesc
                onClick {
                    latestOnStep()
                    true
                }
            }
            .testTag(testTag),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = contentDesc,
            tint = palette.keyText,
            modifier = Modifier.size(20.dp)
        )
    }
}

