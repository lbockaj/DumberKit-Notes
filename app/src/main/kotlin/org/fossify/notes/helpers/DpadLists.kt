package org.fossify.notes.helpers

import android.text.Editable

/**
 * Bullets and numbered lists in text notes (the bottom bar while typing): plain text at the start of a line, "• " and
 * "1. ", so they stay readable when the note is shared or exported. A new line goes on with the list.
 */
object DpadLists {
    private const val BULLET = "• "
    private val NUMBER = Regex("^(\\d+)\\. ")

    /** The cursor's line gets a bullet or loses it; a number becomes a bullet. */
    fun toggleBullet(text: Editable, cursor: Int) {
        val start = lineStart(text, cursor)
        val prefix = prefixAt(text, start)
        text.replace(start, start + (prefix?.length ?: 0), if (prefix == BULLET) "" else BULLET)
    }

    /** The cursor's line gets the number after the line above (or 1) or loses its number; a bullet becomes a number. */
    fun toggleNumber(text: Editable, cursor: Int) {
        val start = lineStart(text, cursor)
        val prefix = prefixAt(text, start)
        val number = if (prefix == null || prefix == BULLET) "${numberAbove(text, start) + 1}. " else ""
        text.replace(start, start + (prefix?.length ?: 0), number)
    }

    /**
     * A new line was typed at [newlineAt]: after a bullet or number the list goes on with the next one; after a line
     * with only a bullet or number the list ends, that line loses it and no new line is added.
     */
    fun continueList(text: Editable, newlineAt: Int) {
        val start = lineStart(text, newlineAt)
        val prefix = prefixAt(text, start) ?: return
        if (newlineAt - start == prefix.length) {
            text.replace(start, newlineAt + 1, "")
            return
        }

        val next = if (prefix == BULLET) BULLET else "${numberOf(prefix) + 1}. "
        text.insert(newlineAt + 1, next)
    }

    /** A line without its bullet or number (the note's name from its first line). */
    fun withoutPrefix(line: String) = line.removePrefix(BULLET).replaceFirst(NUMBER, "")

    private fun lineStart(text: CharSequence, offset: Int) = text.lastIndexOf('\n', offset - 1) + 1

    private fun lineEnd(text: CharSequence, lineStart: Int) = text.indexOf('\n', lineStart).let { if (it == -1) text.length else it }

    private fun prefixAt(text: CharSequence, lineStart: Int): String? {
        val line = text.subSequence(lineStart, lineEnd(text, lineStart)).toString()
        return if (line.startsWith(BULLET)) BULLET else NUMBER.find(line)?.value
    }

    private fun numberAbove(text: CharSequence, lineStart: Int): Int {
        if (lineStart == 0) {
            return 0
        }
        val prefix = prefixAt(text, lineStart(text, lineStart - 1))
        return if (prefix == null || prefix == BULLET) 0 else numberOf(prefix)
    }

    private fun numberOf(prefix: String) = NUMBER.find(prefix)?.groupValues?.get(1)?.toIntOrNull() ?: 0
}
