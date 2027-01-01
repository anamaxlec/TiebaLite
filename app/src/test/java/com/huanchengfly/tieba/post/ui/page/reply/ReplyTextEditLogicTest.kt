package com.huanchengfly.tieba.post.ui.page.reply

import org.junit.Assert.assertEquals
import org.junit.Test

class ReplyTextEditLogicTest {

    private val emoticon = "#(滑稽)"

    @Test
    fun insertsAtCollapsedCursorInMiddle() {
        val result = ReplyTextEditLogic.insertEmoticon(
            text = "你好世界",
            selectionStart = 2,
            selectionEnd = 2,
            emoticonCode = emoticon,
        )
        assertEquals("你好${emoticon}世界", result.text)
        assertEquals(2 + emoticon.length, result.selectionStart)
        assertEquals(result.selectionStart, result.selectionEnd)
    }

    @Test
    fun insertsAtStartAndEndOfText() {
        val atStart = ReplyTextEditLogic.insertEmoticon("abc", 0, 0, emoticon)
        assertEquals("${emoticon}abc", atStart.text)
        assertEquals(emoticon.length, atStart.selectionStart)

        val atEnd = ReplyTextEditLogic.insertEmoticon("abc", 3, 3, emoticon)
        assertEquals("abc$emoticon", atEnd.text)
        assertEquals(3 + emoticon.length, atEnd.selectionStart)
    }

    @Test
    fun replacesSelectedTextAndPlacesCursorAfterInsert() {
        val result = ReplyTextEditLogic.insertEmoticon(
            text = "前面[替换]后面",
            selectionStart = 2,
            selectionEnd = 6,
            emoticonCode = emoticon,
        )
        assertEquals("前面${emoticon}后面", result.text)
        assertEquals(2 + emoticon.length, result.selectionStart)
        assertEquals(result.selectionStart, result.selectionEnd)
    }

    @Test
    fun handlesReversedSelection() {
        val result = ReplyTextEditLogic.insertEmoticon(
            text = "abcdef",
            selectionStart = 4,
            selectionEnd = 1,
            emoticonCode = "X",
        )
        assertEquals("aXef", result.text)
        assertEquals(2, result.selectionStart)
        assertEquals(2, result.selectionEnd)
    }

    @Test
    fun clampsOutOfBoundsSelection() {
        val beyondEnd = ReplyTextEditLogic.insertEmoticon("abc", 99, 99, "!")
        assertEquals("abc!", beyondEnd.text)
        assertEquals(4, beyondEnd.selectionStart)

        val negative = ReplyTextEditLogic.insertEmoticon("abc", -5, -2, "!")
        assertEquals("!abc", negative.text)
        assertEquals(1, negative.selectionStart)

        val mixed = ReplyTextEditLogic.insertEmoticon("abc", -3, 99, "!")
        assertEquals("!", mixed.text)
        assertEquals(1, mixed.selectionStart)
    }

    @Test
    fun insertsIntoEmptyText() {
        val result = ReplyTextEditLogic.insertEmoticon("", 0, 0, emoticon)
        assertEquals(emoticon, result.text)
        assertEquals(emoticon.length, result.selectionStart)
    }

    @Test
    fun supportsMultipleSequentialInsertionsWithSurrogatePairs() {
        val first = ReplyTextEditLogic.insertEmoticon("😀哈哈", 2, 2, emoticon)
        assertEquals("😀${emoticon}哈哈", first.text)

        val second = ReplyTextEditLogic.insertAtSelection(
            text = first.text,
            selectionStart = first.selectionStart,
            selectionEnd = first.selectionEnd,
            insert = "😀",
        )
        assertEquals("😀${emoticon}😀哈哈", second.text)
        assertEquals(first.selectionStart + 2, second.selectionStart)
    }
}
