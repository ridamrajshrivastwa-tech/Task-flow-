package com.example.util

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.OffsetMapping
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.input.TransformedText
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.unit.sp

object NoteRichText {

    private val KNOWN_LINE_PREFIXES = listOf("# ", "## ", "### ", "• ", "☐ ", "☑ ", "- [ ] ", "- [x] ", "- ")
    private val BOLD_REGEX = Regex("""\*\*(.+?)\*\*""")
    private val ITALIC_REGEX = Regex("""(?<![A-Za-z0-9])_([^_\n]+?)_(?![A-Za-z0-9])""")
    private val HEADING_LINE_REGEX = Regex("""^(#{1,3})\s+(.*)$""")

    /**
     * Wraps or unwraps the active selection (or current word / placeholder) with an inline marker
     * such as "**" for bold or "_" for italic.
     */
    fun applyInlineFormat(
        value: TextFieldValue,
        marker: String,
        placeholder: String
    ): TextFieldValue {
        val text = value.text
        val rawStart = value.selection.start.coerceIn(0, text.length)
        val rawEnd = value.selection.end.coerceIn(0, text.length)
        val selStart = minOf(rawStart, rawEnd)
        val selEnd = maxOf(rawStart, rawEnd)
        val mLen = marker.length

        if (selStart < selEnd) {
            val selected = text.substring(selStart, selEnd)
            // Case 1: The selection itself starts and ends with marker
            if (selected.length >= mLen * 2 && selected.startsWith(marker) && selected.endsWith(marker)) {
                val inner = selected.substring(mLen, selected.length - mLen)
                val newText = text.replaceRange(selStart, selEnd, inner)
                return TextFieldValue(
                    text = newText,
                    selection = TextRange(selStart, selStart + inner.length)
                )
            }
            // Case 2: Outer characters immediately wrap the selection
            if (selStart >= mLen &&
                selEnd + mLen <= text.length &&
                text.substring(selStart - mLen, selStart) == marker &&
                text.substring(selEnd, selEnd + mLen) == marker
            ) {
                val newText = text.removeRange(selEnd, selEnd + mLen)
                    .removeRange(selStart - mLen, selStart)
                return TextFieldValue(
                    text = newText,
                    selection = TextRange(selStart - mLen, selEnd - mLen)
                )
            }
            // Case 3: Wrap selected text
            val wrapped = "$marker$selected$marker"
            val newText = text.replaceRange(selStart, selEnd, wrapped)
            return TextFieldValue(
                text = newText,
                selection = TextRange(selStart + mLen, selEnd + mLen)
            )
        }

        // Cursor-only case: check empty marker pair right around cursor
        if (selStart >= mLen &&
            selStart + mLen <= text.length &&
            text.substring(selStart - mLen, selStart) == marker &&
            text.substring(selStart, selStart + mLen) == marker
        ) {
            val newText = text.removeRange(selStart - mLen, selStart + mLen)
            return TextFieldValue(
                text = newText,
                selection = TextRange(selStart - mLen)
            )
        }

        // Check if cursor is inside or touching a word; toggle formatting on that word
        var wStart = selStart
        while (wStart > 0 && !text[wStart - 1].isWhitespace()) wStart--
        var wEnd = selStart
        while (wEnd < text.length && !text[wEnd].isWhitespace()) wEnd++

        if (wStart < wEnd) {
            val word = text.substring(wStart, wEnd)
            if (word.length > mLen * 2 && word.startsWith(marker) && word.endsWith(marker)) {
                val unwrapped = word.substring(mLen, word.length - mLen)
                val newText = text.replaceRange(wStart, wEnd, unwrapped)
                val newCursor = (selStart - mLen).coerceIn(wStart, wStart + unwrapped.length)
                return TextFieldValue(newText, TextRange(newCursor))
            }
            if (wStart >= mLen &&
                wEnd + mLen <= text.length &&
                text.substring(wStart - mLen, wStart) == marker &&
                text.substring(wEnd, wEnd + mLen) == marker
            ) {
                val newText = text.removeRange(wEnd, wEnd + mLen)
                    .removeRange(wStart - mLen, wStart)
                val newCursor = (selStart - mLen).coerceIn(wStart - mLen, wEnd - mLen)
                return TextFieldValue(newText, TextRange(newCursor))
            }
            val wrapped = "$marker$word$marker"
            val newText = text.replaceRange(wStart, wEnd, wrapped)
            return TextFieldValue(
                text = newText,
                selection = TextRange(selStart + mLen)
            )
        }

        // Blank area: insert placeholder wrapped in markers and select placeholder for quick overwrite
        val inserted = "$marker$placeholder$marker"
        val newText = text.replaceRange(selStart, selEnd, inserted)
        return TextFieldValue(
            text = newText,
            selection = TextRange(selStart + mLen, selStart + mLen + placeholder.length)
        )
    }

    /**
     * Toggles a line-level prefix (e.g. "# ", "• ", "☐ ") on the current cursor line or all
     * lines intersecting the selection.
     */
    fun toggleLinePrefix(value: TextFieldValue, prefix: String): TextFieldValue {
        val text = value.text
        if (text.isEmpty()) {
            return TextFieldValue(
                text = prefix,
                selection = TextRange(prefix.length)
            )
        }
        val rawStart = value.selection.start.coerceIn(0, text.length)
        val rawEnd = value.selection.end.coerceIn(0, text.length)
        val selStart = minOf(rawStart, rawEnd)
        val selEnd = maxOf(rawStart, rawEnd)

        val lineStart = text.lastIndexOf('\n', (selStart - 1).coerceAtLeast(0))
            .let { if (selStart == 0 || it == -1) 0 else it + 1 }
        val lineEnd = text.indexOf('\n', selEnd).let { if (it == -1) text.length else it }

        val block = text.substring(lineStart, lineEnd)
        val lines = block.split('\n')

        val allHavePrefix = lines.all { line ->
            val trimmed = line.trimStart()
            when (prefix) {
                "# " -> trimmed.startsWith("# ") || trimmed.startsWith("## ") || trimmed.startsWith("### ")
                "☐ " -> trimmed.startsWith("☐ ") || trimmed.startsWith("☑ ") || trimmed.startsWith("- [ ] ") || trimmed.startsWith("- [x] ")
                else -> trimmed.startsWith(prefix)
            }
        }

        var firstDelta = 0
        var totalDelta = 0
        val updatedLines = lines.mapIndexed { idx, line ->
            val indentLen = line.indexOfFirst { !it.isWhitespace() }.let { if (it == -1) line.length else it }
            val indent = line.substring(0, indentLen)
            val rest = line.substring(indentLen)
            val matchedExisting = KNOWN_LINE_PREFIXES.firstOrNull { rest.startsWith(it) }

            val newLine = if (allHavePrefix) {
                if (matchedExisting != null) indent + rest.removePrefix(matchedExisting) else line
            } else {
                val stripped = if (matchedExisting != null) rest.removePrefix(matchedExisting) else rest
                indent + prefix + stripped
            }
            val delta = newLine.length - line.length
            if (idx == 0) firstDelta = delta
            totalDelta += delta
            newLine
        }

        val replaced = updatedLines.joinToString("\n")
        val newText = text.replaceRange(lineStart, lineEnd, replaced)
        val newSelStart = (selStart + firstDelta).coerceIn(lineStart, newText.length)
        val newSelEnd = (selEnd + totalDelta).coerceIn(newSelStart, newText.length)
        return TextFieldValue(
            text = newText,
            selection = TextRange(newSelStart, newSelEnd)
        )
    }

    /**
     * Parses lightweight markdown into a styled AnnotatedString with raw markers hidden for
     * display in note cards and preview mode.
     */
    fun renderMarkdown(
        text: String,
        headingColor: Color,
        baseColor: Color = Color.Unspecified
    ): AnnotatedString = buildAnnotatedString {
        val lines = text.split('\n')
        lines.forEachIndexed { lineIdx, rawLine ->
            val headingMatch = HEADING_LINE_REGEX.matchEntire(rawLine)
            if (headingMatch != null) {
                val level = headingMatch.groupValues[1].length
                val headingBody = headingMatch.groupValues[2]
                val sizeSp = when (level) {
                    1 -> 20.sp
                    2 -> 18.sp
                    else -> 16.sp
                }
                val start = length
                appendInlineMarkdown(headingBody, baseColor = headingColor, forceBold = true)
                addStyle(
                    SpanStyle(
                        fontWeight = FontWeight.Bold,
                        fontSize = sizeSp,
                        color = headingColor
                    ),
                    start = start,
                    end = length
                )
            } else {
                appendInlineMarkdown(rawLine, baseColor = baseColor, forceBold = false)
            }
            if (lineIdx < lines.lastIndex) {
                append('\n')
            }
        }
    }

    private fun AnnotatedString.Builder.appendInlineMarkdown(
        segment: String,
        baseColor: Color,
        forceBold: Boolean
    ) {
        var idx = 0
        while (idx < segment.length) {
            val boldMatch = BOLD_REGEX.find(segment, idx)
            val italicMatch = ITALIC_REGEX.find(segment, idx)
            val next = listOfNotNull(boldMatch, italicMatch).minByOrNull { it.range.first }
            if (next == null) {
                val s = length
                append(segment.substring(idx))
                if (baseColor != Color.Unspecified) {
                    addStyle(SpanStyle(color = baseColor), s, length)
                }
                break
            }
            if (next.range.first > idx) {
                val s = length
                append(segment.substring(idx, next.range.first))
                if (baseColor != Color.Unspecified) {
                    addStyle(SpanStyle(color = baseColor), s, length)
                }
            }
            val inner = next.groupValues[1]
            val start = length
            if (next === boldMatch) {
                // Support nested _italic_ inside **bold**
                appendNestedItalic(inner, baseColor, isBold = true)
                addStyle(
                    SpanStyle(
                        fontWeight = FontWeight.Bold,
                        color = if (baseColor != Color.Unspecified) baseColor else Color.Unspecified
                    ),
                    start = start,
                    end = length
                )
            } else {
                // Support nested **bold** inside _italic_
                appendNestedBold(inner, baseColor, forceBold = forceBold)
                addStyle(
                    SpanStyle(
                        fontStyle = FontStyle.Italic,
                        color = if (baseColor != Color.Unspecified) baseColor else Color.Unspecified
                    ),
                    start = start,
                    end = length
                )
            }
            idx = next.range.last + 1
        }
    }

    private fun AnnotatedString.Builder.appendNestedItalic(
        inner: String,
        baseColor: Color,
        isBold: Boolean
    ) {
        var i = 0
        while (i < inner.length) {
            val m = ITALIC_REGEX.find(inner, i) ?: run {
                append(inner.substring(i))
                break
            }
            if (m.range.first > i) append(inner.substring(i, m.range.first))
            val s = length
            append(m.groupValues[1])
            addStyle(
                SpanStyle(
                    fontWeight = if (isBold) FontWeight.Bold else FontWeight.Normal,
                    fontStyle = FontStyle.Italic,
                    color = baseColor
                ),
                s,
                length
            )
            i = m.range.last + 1
        }
    }

    private fun AnnotatedString.Builder.appendNestedBold(
        inner: String,
        baseColor: Color,
        forceBold: Boolean
    ) {
        var i = 0
        while (i < inner.length) {
            val m = BOLD_REGEX.find(inner, i) ?: run {
                append(inner.substring(i))
                break
            }
            if (m.range.first > i) append(inner.substring(i, m.range.first))
            val s = length
            append(m.groupValues[1])
            addStyle(
                SpanStyle(
                    fontWeight = if (forceBold) FontWeight.Bold else FontWeight.Bold,
                    fontStyle = FontStyle.Italic,
                    color = baseColor
                ),
                s,
                length
            )
            i = m.range.last + 1
        }
    }

    /**
     * Strips markdown markers cleanly for PDF exports and plain-text summaries.
     */
    fun stripMarkdown(text: String): String = text.lines().joinToString("\n") { line ->
        val heading = HEADING_LINE_REGEX.matchEntire(line)
        val base = heading?.groupValues?.get(2) ?: line
        base
            .replace(BOLD_REGEX) { it.groupValues[1] }
            .replace(ITALIC_REGEX) { it.groupValues[1] }
    }

    /**
     * Crash-free live editor VisualTransformation: preserves exact character offsets (Identity)
     * while visually styling headings, bold, and italic spans and dimming raw markers.
     */
    fun editorVisualTransformation(
        headingColor: Color,
        markerColor: Color
    ): VisualTransformation = VisualTransformation { input ->
        val raw = input.text
        val styled = buildAnnotatedString {
            append(raw)
            var lineOffset = 0
            val lines = raw.split('\n')
            lines.forEach { line ->
                val headingMatch = HEADING_LINE_REGEX.matchEntire(line)
                if (headingMatch != null) {
                    val hashesLen = headingMatch.groupValues[1].length
                    val level = hashesLen
                    val prefixEnd = (lineOffset + hashesLen + 1).coerceAtMost(raw.length)
                    addStyle(
                        SpanStyle(color = markerColor, fontWeight = FontWeight.Normal),
                        lineOffset,
                        prefixEnd
                    )
                    if (prefixEnd < lineOffset + line.length) {
                        addStyle(
                            SpanStyle(
                                color = headingColor,
                                fontWeight = FontWeight.Bold,
                                fontSize = when (level) {
                                    1 -> 19.sp
                                    2 -> 17.sp
                                    else -> 16.sp
                                }
                            ),
                            prefixEnd,
                            lineOffset + line.length
                        )
                    }
                }

                BOLD_REGEX.findAll(line).forEach { m ->
                    val absStart = lineOffset + m.range.first
                    val absEnd = lineOffset + m.range.last + 1
                    addStyle(SpanStyle(color = markerColor), absStart, absStart + 2)
                    addStyle(SpanStyle(fontWeight = FontWeight.Bold), absStart + 2, absEnd - 2)
                    addStyle(SpanStyle(color = markerColor), absEnd - 2, absEnd)
                }

                ITALIC_REGEX.findAll(line).forEach { m ->
                    val absStart = lineOffset + m.range.first
                    val absEnd = lineOffset + m.range.last + 1
                    addStyle(SpanStyle(color = markerColor), absStart, absStart + 1)
                    addStyle(SpanStyle(fontStyle = FontStyle.Italic), absStart + 1, absEnd - 1)
                    addStyle(SpanStyle(color = markerColor), absEnd - 1, absEnd)
                }

                lineOffset += line.length + 1
            }
        }
        TransformedText(styled, OffsetMapping.Identity)
    }
}
