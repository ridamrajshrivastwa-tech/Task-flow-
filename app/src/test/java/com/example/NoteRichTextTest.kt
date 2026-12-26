package com.example

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.TextFieldValue
import com.example.util.NoteRichText
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class NoteRichTextTest {

    @Test
    fun applyInlineFormat_wrapsAndUnwrapsSelectedText() {
        val initial = TextFieldValue("Hello world today", TextRange(6, 11))
        val bolded = NoteRichText.applyInlineFormat(initial, "**", "bold text")
        assertEquals("Hello **world** today", bolded.text)
        assertEquals(TextRange(8, 13), bolded.selection)

        val unbolded = NoteRichText.applyInlineFormat(bolded, "**", "bold text")
        assertEquals("Hello world today", unbolded.text)
        assertEquals(TextRange(6, 11), unbolded.selection)
    }

    @Test
    fun applyInlineFormat_wrapsAndUnwrapsWordAtCursor() {
        val initial = TextFieldValue("Make this italic now", TextRange(13))
        val italicized = NoteRichText.applyInlineFormat(initial, "_", "italic text")
        assertEquals("Make this _italic_ now", italicized.text)

        val toggledOff = NoteRichText.applyInlineFormat(italicized, "_", "italic text")
        assertEquals("Make this italic now", toggledOff.text)
    }

    @Test
    fun applyInlineFormat_insertsPlaceholderInEmptySpace() {
        val initial = TextFieldValue("", TextRange(0))
        val bolded = NoteRichText.applyInlineFormat(initial, "**", "bold text")
        assertEquals("**bold text**", bolded.text)
        assertEquals(TextRange(2, 11), bolded.selection)
    }

    @Test
    fun toggleLinePrefix_togglesHeadingBulletAndChecklistOnCurrentLine() {
        val initial = TextFieldValue("First line\nSecond line", TextRange(14))
        val heading = NoteRichText.toggleLinePrefix(initial, "# ")
        assertEquals("First line\n# Second line", heading.text)

        val bullet = NoteRichText.toggleLinePrefix(heading, "• ")
        assertEquals("First line\n• Second line", bullet.text)

        val checklist = NoteRichText.toggleLinePrefix(bullet, "☐ ")
        assertEquals("First line\n☐ Second line", checklist.text)

        val cleared = NoteRichText.toggleLinePrefix(checklist, "☐ ")
        assertEquals("First line\nSecond line", cleared.text)
    }

    @Test
    fun renderMarkdown_appliesHeadingBoldAndItalicSpansWithoutRawMarkers() {
        val md = "# Title\nHello **bold** and _italic_ snake_case_word"
        val rendered = NoteRichText.renderMarkdown(md, headingColor = Color.Blue)
        assertEquals("Title\nHello bold and italic snake_case_word", rendered.text)

        val hasHeadingBold = rendered.spanStyles.any {
            it.start == 0 && it.end == 5 && it.item.fontWeight == FontWeight.Bold
        }
        val hasInlineBold = rendered.spanStyles.any {
            rendered.text.substring(it.start, it.end) == "bold" && it.item.fontWeight == FontWeight.Bold
        }
        val hasInlineItalic = rendered.spanStyles.any {
            rendered.text.substring(it.start, it.end) == "italic" && it.item.fontStyle == FontStyle.Italic
        }
        assertTrue(hasHeadingBold)
        assertTrue(hasInlineBold)
        assertTrue(hasInlineItalic)
    }

    @Test
    fun stripMarkdown_removesFormattingMarkersCleanly() {
        val stripped = NoteRichText.stripMarkdown("# Meeting\nAction: **Call** _today_")
        assertEquals("Meeting\nAction: Call today", stripped)
    }
}
