package io.github.rafaelnaip.easyboardgame.chat

/** A piece of an answer: plain text or a "(Fonte: …)" citation with its short badge label. */
sealed interface Segment {
    data class Text(val text: String) : Segment
    data class Citation(val source: String, val label: String) : Segment
}

/**
 * `(Fonte: …)` (Portuguese answers) or `(Source: …)` (English and others), with up to one level of
 * nested parentheses (e.g. "3. Turno (p. 3)").
 */
private val CITATION = Regex("""\(\s*(?:fonte|source):\s*((?:[^()]|\([^()]*\))*)\)""", RegexOption.IGNORE_CASE)
private val PAGE = Regex("""\bpp?\.\s*(\d+(?:\s*[-–]\s*\d+)?)""", RegexOption.IGNORE_CASE)
private val SECTION = Regex("""^§?\s*(\d+(?:\.\d+)*)\.?(?=\s|\(|$)""")
private val PAGE_PART = Regex("""^pp?\.""", RegexOption.IGNORE_CASE)
private val SPACES = Regex("""\s+""")

/**
 * Port of the site's lib/ui/citations.ts: same rules, same tests. Splits an answer into text and
 * citations, in order. Several sources split by ";" become separate citations; an empty or unclosed
 * "(Fonte:" stays as text. Never yields an empty text segment.
 */
fun parseCitations(text: String): List<Segment> {
    val out = mutableListOf<Segment>()
    val buffer = StringBuilder()
    var last = 0
    for (m in CITATION.findAll(text)) {
        val sources = m.groupValues[1].split(";").map { it.trim() }.filter { it.isNotEmpty() }
        buffer.append(text, last, m.range.first)
        last = m.range.last + 1
        if (sources.isEmpty()) {
            buffer.append(m.value) // empty "(Fonte: )": stays as text
            continue
        }
        if (buffer.isNotEmpty()) out += Segment.Text(buffer.toString())
        buffer.clear()
        for (source in sources) out += Segment.Citation(source, citationLabel(source))
    }
    buffer.append(text, last, text.length)
    if (buffer.isNotEmpty()) out += Segment.Text(buffer.toString())
    return out
}

/**
 * Short badge label: "3. Turno, 3.1 Comprar, p. 3" → "§3.1 · p. 3". The most specific numbered
 * section (the last one) and the last cited page; with no number at all, the source itself.
 */
fun citationLabel(source: String): String {
    val s = source.trim()
    val page = PAGE.findAll(s).lastOrNull()?.groupValues?.get(1)?.replace(SPACES, "")
    var section: String? = null
    for (part in s.split(",")) {
        val p = part.trim()
        if (PAGE_PART.containsMatchIn(p)) continue
        SECTION.find(p)?.let { section = it.groupValues[1] }
    }
    val parts = listOfNotNull(section?.let { "§$it" }, page?.let { "p. $it" })
    return if (parts.isEmpty()) s else parts.joinToString(" · ")
}
