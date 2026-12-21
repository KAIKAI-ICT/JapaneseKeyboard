package com.kazumaproject.markdownhelperkeyboard.custom_extensions.delete

import com.kazumaproject.markdownhelperkeyboard.custom_extensions.flick.DeleteKeyFlickStage

enum class DeleteHapticType {
    NONE,
    NORMAL,
    STRONG
}

data class BackspaceGestureOutcome(
    val clearComposingRequested: Boolean = false,
    val stepBackspaceComposingRequested: Boolean = false,
    val fallbackSingleDeleteRequested: Boolean = false,
    val hapticType: DeleteHapticType = DeleteHapticType.NONE,
    val deletedCount: Int = 0,
    val truncatedOrStalled: Boolean = false,
    val noticeMessage: String? = null
)

/**
 * Pure Kotlin coordinator defining the exact M1 behavior matrix across composing and committed states
 * for TAP, SHORT_LEFT, LONG_LEFT, SHORT_UP, LONG_UP, and SHORT_DOWN (Undo).
 */
class BackspaceGestureCoordinator(
    private val fullDeleteController: FullDeleteController = FullDeleteController()
) {
    fun hasUndoEntry(): Boolean = fullDeleteController.hasUndoEntry()

    fun clearUndoHistory() {
        fullDeleteController.clearEditHistory()
    }

    fun execute(
        stage: DeleteKeyFlickStage,
        hasComposingText: Boolean,
        composingCharCount: Int,
        connection: EditorTextConnection?,
        allowLeft: Boolean = true,
        allowUp: Boolean = true,
        allowDown: Boolean = true,
        recordUndo: Boolean = true
    ): BackspaceGestureOutcome {
        return when (stage) {
            DeleteKeyFlickStage.NONE,
            DeleteKeyFlickStage.SHORT_RIGHT -> BackspaceGestureOutcome()

            DeleteKeyFlickStage.TAP -> {
                if (hasComposingText) {
                    BackspaceGestureOutcome(
                        stepBackspaceComposingRequested = true,
                        hapticType = DeleteHapticType.NORMAL
                    )
                } else {
                    if (connection != null) {
                        val before = connection.getTextBeforeCursor(2)
                        if (before.isNotEmpty()) {
                            val charLen = Character.charCount(Character.codePointBefore(before, before.length))
                            connection.deleteSurroundingText(charLen, 0)
                            BackspaceGestureOutcome(
                                hapticType = DeleteHapticType.NORMAL,
                                deletedCount = charLen
                            )
                        } else {
                            BackspaceGestureOutcome(hapticType = DeleteHapticType.NORMAL)
                        }
                    } else {
                        BackspaceGestureOutcome(
                            fallbackSingleDeleteRequested = true,
                            hapticType = DeleteHapticType.NORMAL
                        )
                    }
                }
            }

            DeleteKeyFlickStage.SHORT_LEFT -> {
                if (!allowLeft) return BackspaceGestureOutcome()
                if (hasComposingText) {
                    // Preserve committed text; clear composing text only.
                    BackspaceGestureOutcome(
                        clearComposingRequested = true,
                        hapticType = DeleteHapticType.NORMAL,
                        deletedCount = composingCharCount
                    )
                } else {
                    val conn = connection ?: return BackspaceGestureOutcome(
                        fallbackSingleDeleteRequested = true,
                        hapticType = DeleteHapticType.NORMAL
                    )
                    val res = fullDeleteController.deleteShortBefore(conn, recordUndo = recordUndo)
                    BackspaceGestureOutcome(
                        hapticType = DeleteHapticType.NORMAL,
                        deletedCount = res.deletedCount
                    )
                }
            }

            DeleteKeyFlickStage.LONG_LEFT -> {
                if (!allowLeft) return BackspaceGestureOutcome()
                if (hasComposingText) {
                    // Long left during conversion removes ONLY composing text (keeps committed text untouched).
                    BackspaceGestureOutcome(
                        clearComposingRequested = true,
                        hapticType = if (composingCharCount > 0) DeleteHapticType.STRONG else DeleteHapticType.NONE,
                        deletedCount = composingCharCount
                    )
                } else {
                    val conn = connection ?: return BackspaceGestureOutcome()
                    val res = fullDeleteController.deleteAllBefore(conn, recordUndo = recordUndo)
                    BackspaceGestureOutcome(
                        hapticType = if (res.shouldStrongVibrate) DeleteHapticType.STRONG else DeleteHapticType.NONE,
                        deletedCount = res.deletedCount,
                        truncatedOrStalled = res.truncatedOrStalled,
                        noticeMessage = buildNoticeMessage(res, recordUndo = recordUndo)
                    )
                }
            }

            DeleteKeyFlickStage.SHORT_UP -> {
                if (!allowUp) return BackspaceGestureOutcome()
                if (hasComposingText) {
                    // Existing behavior during conversion: do nothing.
                    BackspaceGestureOutcome()
                } else {
                    val conn = connection ?: return BackspaceGestureOutcome()
                    val res = fullDeleteController.deleteShortAfter(conn, recordUndo = recordUndo)
                    BackspaceGestureOutcome(
                        hapticType = DeleteHapticType.NORMAL,
                        deletedCount = res.deletedCount
                    )
                }
            }

            DeleteKeyFlickStage.LONG_UP -> {
                if (!allowUp) return BackspaceGestureOutcome()
                if (hasComposingText) {
                    // Long up during conversion: do nothing (no vibration, no Undo).
                    BackspaceGestureOutcome(hapticType = DeleteHapticType.NONE)
                } else {
                    val conn = connection ?: return BackspaceGestureOutcome()
                    val res = fullDeleteController.deleteAllAfter(conn, recordUndo = recordUndo)
                    BackspaceGestureOutcome(
                        hapticType = if (res.shouldStrongVibrate) DeleteHapticType.STRONG else DeleteHapticType.NONE,
                        deletedCount = res.deletedCount,
                        truncatedOrStalled = res.truncatedOrStalled,
                        noticeMessage = buildNoticeMessage(res, recordUndo = recordUndo)
                    )
                }
            }

            DeleteKeyFlickStage.SHORT_DOWN -> {
                if (!allowDown) return BackspaceGestureOutcome()
                val conn = connection ?: return BackspaceGestureOutcome()
                val restored = fullDeleteController.undoLastDelete(conn)
                BackspaceGestureOutcome(
                    hapticType = DeleteHapticType.NORMAL,
                    deletedCount = restored?.text?.length ?: 0
                )
            }
        }
    }

    private fun buildNoticeMessage(res: DeleteExecutionResult, recordUndo: Boolean): String? = when {
        res.truncatedByLimit -> if (recordUndo) {
            "安全上限 (${res.deletedCount}文字) まで削除しました（下フリックで復元可能）"
        } else {
            "安全上限 (${res.deletedCount}文字) まで削除しました"
        }
        res.stalled && res.deletedCount > 0 -> if (recordUndo) {
            "一部の文字を削除できませんでした（${res.deletedCount}文字は下フリックで復元可能）"
        } else {
            "一部の文字を削除できませんでした"
        }
        res.stalled -> "この入力欄では全削除を実行できませんでした"
        else -> null
    }
}
