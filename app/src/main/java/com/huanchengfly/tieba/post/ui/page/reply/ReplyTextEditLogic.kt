package com.huanchengfly.tieba.post.ui.page.reply

/**
 * Result of a text edit: the new text plus the cursor/selection range to apply afterwards.
 */
data class ReplyTextEditResult(
    val text: String,
    val selectionStart: Int,
    val selectionEnd: Int,
)

/**
 * Pure text-editing helpers for the Compose reply input (emoticon insertion at the current
 * cursor or over the current selection). Kept free of Android/Compose dependencies so the
 * cursor/selection clamping rules can be unit-tested.
 */
object ReplyTextEditLogic {

    /**
     * Inserts [insert] at the current selection, replacing it when non-empty. An out-of-range
     * or reversed selection is clamped to `[0, text.length]` and normalised, and the cursor is
     * placed right after the inserted text.
     */
    fun insertAtSelection(
        text: String,
        selectionStart: Int,
        selectionEnd: Int,
        insert: String,
    ): ReplyTextEditResult {
        val start = selectionStart.coerceIn(0, text.length)
        val end = selectionEnd.coerceIn(0, text.length)
        val from = minOf(start, end)
        val to = maxOf(start, end)
        val updated = buildString(text.length - (to - from) + insert.length) {
            append(text, 0, from)
            append(insert)
            append(text, to, text.length)
        }
        val cursor = from + insert.length
        return ReplyTextEditResult(
            text = updated,
            selectionStart = cursor,
            selectionEnd = cursor,
        )
    }

    fun insertEmoticon(
        text: String,
        selectionStart: Int,
        selectionEnd: Int,
        emoticonCode: String,
    ): ReplyTextEditResult = insertAtSelection(text, selectionStart, selectionEnd, emoticonCode)
}
