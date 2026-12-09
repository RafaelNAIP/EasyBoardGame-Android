package io.github.rafaelnaip.easyboardgame.chat

/** Inline piece of a Markdown block. */
sealed interface Inline {
    data class Text(val text: String, val bold: Boolean = false, val italic: Boolean = false, val code: Boolean = false) : Inline
    /** "(Fonte: …)" badge: short label on screen, full source for screen readers. */
    data class Cite(val label: String, val source: String) : Inline
}

/** Block of an answer, as the site renders it (react-markdown): no raw HTML, no images. */
sealed interface Block {
    data class Paragraph(val inlines: List<Inline>) : Block
    data class Heading(val level: Int, val inlines: List<Inline>) : Block
    data class Bullets(val items: List<List<Inline>>) : Block
    data class Numbered(val start: Int, val items: List<List<Inline>>) : Block
    data class Table(val header: List<List<Inline>>, val rows: List<List<List<Inline>>>) : Block
}

private val HEADING = Regex("""^(#{1,6})\s+(.+)$""")
private val BULLET = Regex("""^\s*[-*]\s+(.+)$""")
private val NUMBERED = Regex("""^\s*(\d+)[.)]\s+(.+)$""")
private val TABLE_SEPARATOR = Regex("""^\|?(\s*:?-+:?\s*\|)+\s*:?-*:?\s*$""")

/** Small Markdown subset the bot uses: paragraphs, headings, lists, tables, bold, italic, code. */
fun parseMarkdown(text: String): List<Block> {
    val blocks = mutableListOf<Block>()
    val paragraph = mutableListOf<String>()
    val lines = text.lines()

    fun flushParagraph() {
        if (paragraph.isNotEmpty()) blocks += Block.Paragraph(parseInlines(paragraph.joinToString(" ")))
        paragraph.clear()
    }

    var i = 0
    while (i < lines.size) {
        val line = lines[i]
        val trimmed = line.trim()
        val heading = HEADING.find(trimmed)
        val bullet = BULLET.find(line)
        val numbered = NUMBERED.find(line)
        // Like CommonMark, a blank line between items keeps one list; any other block ends it.
        val last = blocks.lastOrNull()
        when {
            trimmed.isEmpty() -> flushParagraph()
            heading != null -> {
                flushParagraph()
                blocks += Block.Heading(heading.groupValues[1].length, parseInlines(heading.groupValues[2].trim()))
            }
            bullet != null -> {
                val item = parseInlines(bullet.groupValues[1].trim())
                if (paragraph.isEmpty() && last is Block.Bullets) blocks[blocks.lastIndex] = last.copy(items = last.items + listOf(item))
                else {
                    flushParagraph()
                    blocks += Block.Bullets(listOf(item))
                }
            }
            numbered != null -> {
                val item = parseInlines(numbered.groupValues[2].trim())
                if (paragraph.isEmpty() && last is Block.Numbered) blocks[blocks.lastIndex] = last.copy(items = last.items + listOf(item))
                else {
                    flushParagraph()
                    blocks += Block.Numbered(numbered.groupValues[1].toInt(), listOf(item))
                }
            }
            trimmed.startsWith("|") && i + 1 < lines.size && TABLE_SEPARATOR.matches(lines[i + 1].trim()) -> {
                flushParagraph()
                val header = cells(trimmed)
                i += 2
                val rows = mutableListOf<List<List<Inline>>>()
                while (i < lines.size && lines[i].trim().startsWith("|")) {
                    rows += cells(lines[i].trim())
                    i++
                }
                blocks += Block.Table(header, rows)
                continue
            }
            else -> paragraph += trimmed
        }
        i++
    }
    flushParagraph()
    return blocks
}

private fun cells(row: String): List<List<Inline>> =
    row.trim().removePrefix("|").removeSuffix("|").split("|").map { parseInlines(it.trim()) }

/** Bold, italic and code spans, plus citation badges inside plain text. */
fun parseInlines(text: String): List<Inline> = inlines(text, bold = false, italic = false)

private fun inlines(text: String, bold: Boolean, italic: Boolean): List<Inline> {
    val out = mutableListOf<Inline>()
    val buffer = StringBuilder()

    fun flush() {
        if (buffer.isEmpty()) return
        for (segment in parseCitations(buffer.toString())) {
            out += when (segment) {
                is Segment.Text -> Inline.Text(segment.text, bold = bold, italic = italic)
                is Segment.Citation -> Inline.Cite(segment.label, segment.source)
            }
        }
        buffer.clear()
    }

    var i = 0
    while (i < text.length) {
        val c = text[i]
        if (c == '`') {
            val end = text.indexOf('`', i + 1)
            if (end > i + 1) {
                flush()
                out += Inline.Text(text.substring(i + 1, end), bold = bold, italic = italic, code = true)
                i = end + 1
                continue
            }
        }
        if (text.startsWith("**", i)) {
            val end = closingBold(text, i + 2)
            if (end != null) {
                flush()
                out += inlines(text.substring(i + 2, end), bold = true, italic = italic)
                i = end + 2
                continue
            }
        }
        if ((c == '*' || c == '_') && opensEmphasis(text, i)) {
            val end = closingEmphasis(text, i + 1, c)
            if (end != null) {
                flush()
                out += inlines(text.substring(i + 1, end), bold = bold, italic = true)
                i = end + 1
                continue
            }
        }
        buffer.append(c)
        i++
    }
    flush()
    return out
}

/** Emphasis opens only right before a non-space; "_" also only at a word start (not snake_case). */
private fun opensEmphasis(text: String, i: Int): Boolean {
    val next = text.getOrNull(i + 1) ?: return false
    if (next.isWhitespace() || next == text[i]) return false
    return text[i] != '_' || i == 0 || !text[i - 1].isLetterOrDigit()
}

/** First "**" whose inside has balanced single "*" (so "**a *b***" closes at the last pair). */
private fun closingBold(text: String, from: Int): Int? {
    var j = text.indexOf("**", from)
    while (j > from) {
        val inner = text.substring(from, j)
        if (!inner.last().isWhitespace() && inner.replace("**", "").count { it == '*' } % 2 == 0) return j
        j = text.indexOf("**", j + 1)
    }
    return null
}

/** The mark that closes an emphasis, skipping a whole "**bold**" inside it ("*a **b***"). */
private fun closingEmphasis(text: String, from: Int, mark: Char): Int? {
    var j = from
    while (j < text.length) {
        if (mark == '*' && text.startsWith("**", j)) {
            val end = closingBold(text, j + 2)
            if (end != null) {
                j = end + 2
                continue
            }
        }
        if (text[j] == mark && j > from && !text[j - 1].isWhitespace()) return j
        j++
    }
    return null
}
