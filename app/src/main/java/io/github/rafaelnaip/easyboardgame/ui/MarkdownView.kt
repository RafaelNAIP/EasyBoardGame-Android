package io.github.rafaelnaip.easyboardgame.ui

import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import io.github.rafaelnaip.easyboardgame.chat.Block
import io.github.rafaelnaip.easyboardgame.chat.Inline
import io.github.rafaelnaip.easyboardgame.chat.parseMarkdown

/** Renders an answer: blocks from [parseMarkdown], citations as accent badges (like the site). */
@Composable
fun MarkdownView(text: String, modifier: Modifier = Modifier) {
    val badge = SpanStyle(
        color = MaterialTheme.colorScheme.onTertiary,
        background = MaterialTheme.colorScheme.tertiary,
        fontWeight = FontWeight.Medium,
    )
    Column(modifier, verticalArrangement = Arrangement.spacedBy(8.dp)) {
        for (block in parseMarkdown(text)) {
            when (block) {
                is Block.Paragraph -> Text(annotated(block.inlines, badge))
                is Block.Heading -> Text(
                    annotated(block.inlines, badge),
                    style = if (block.level <= 2) MaterialTheme.typography.titleMedium else MaterialTheme.typography.titleSmall,
                )
                is Block.Bullets -> Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    for (item in block.items) Text(annotated(listOf(Inline.Text("•  ")) + item, badge))
                }
                is Block.Numbered -> Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    block.items.forEachIndexed { n, item ->
                        Text(annotated(listOf(Inline.Text("${block.start + n}.  ")) + item, badge))
                    }
                }
                is Block.Table -> Table(block, badge)
            }
        }
    }
}

@Composable
private fun Table(table: Block.Table, badge: SpanStyle) {
    val line = MaterialTheme.colorScheme.outline
    Column(Modifier.border(1.dp, line)) {
        TableRow(table.header, badge, header = true, line = line)
        for (row in table.rows) TableRow(row, badge, header = false, line = line)
    }
}

@Composable
private fun TableRow(cells: List<List<Inline>>, badge: SpanStyle, header: Boolean, line: Color) {
    Row {
        for (cell in cells) {
            Text(
                annotated(cell, badge),
                modifier = Modifier.weight(1f).border(0.5.dp, line).padding(6.dp),
                fontWeight = if (header) FontWeight.SemiBold else null,
            )
        }
    }
}

private fun annotated(inlines: List<Inline>, badge: SpanStyle): AnnotatedString = buildAnnotatedString {
    for (inline in inlines) {
        when (inline) {
            is Inline.Text -> withStyle(
                SpanStyle(
                    fontWeight = if (inline.bold) FontWeight.Bold else null,
                    fontStyle = if (inline.italic) FontStyle.Italic else null,
                    fontFamily = if (inline.code) FontFamily.Monospace else null,
                ),
            ) { append(inline.text) }
            // Thin spaces keep the badge from touching the text around it.
            is Inline.Cite -> withStyle(badge) { append(" ${inline.label} ") }
        }
    }
}
