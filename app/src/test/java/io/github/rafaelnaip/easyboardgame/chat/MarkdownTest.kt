package io.github.rafaelnaip.easyboardgame.chat

import io.github.rafaelnaip.easyboardgame.chat.Inline.Cite
import io.github.rafaelnaip.easyboardgame.chat.Inline.Text
import org.junit.Assert.assertEquals
import org.junit.Test

class MarkdownTest {
    private fun t(s: String) = Text(s)

    @Test
    fun `parágrafos separados por linha em branco e quebra simples vira espaço`() {
        assertEquals(
            listOf(Block.Paragraph(listOf(t("Linha um linha dois"))), Block.Paragraph(listOf(t("Outro.")))),
            parseMarkdown("Linha um\nlinha dois\n\n\nOutro."),
        )
    }

    @Test
    fun `negrito, itálico e código`() {
        assertEquals(
            listOf(
                t("Compre "), Text("2 cartas", bold = true), t(" e "), Text("descarte", italic = true),
                t(" ou "), Text("passe", italic = true), t(" com "), Text("x+1", code = true), t("."),
            ),
            parseInlines("Compre **2 cartas** e *descarte* ou _passe_ com `x+1`."),
        )
    }

    @Test
    fun `negrito com itálico dentro`() {
        assertEquals(
            listOf(Text("Não ", bold = true), Text("nunca", bold = true, italic = true)),
            parseInlines("**Não *nunca***"),
        )
    }

    @Test
    fun `itálico com negrito dentro`() {
        assertEquals(
            listOf(Text("muito ", italic = true), Text("forte", bold = true, italic = true)),
            parseInlines("*muito **forte***"),
        )
    }

    @Test
    fun `itens separados por linha em branco são a mesma lista`() {
        assertEquals(
            listOf(Block.Bullets(listOf(listOf(t("a")), listOf(t("b"))))),
            parseMarkdown("- a\n\n- b"),
        )
    }

    @Test
    fun `texto logo depois da lista vira parágrafo e a próxima lista é outra`() {
        // Simpler than CommonMark (which would glue the line to the item): the bot rarely does this.
        assertEquals(
            listOf(
                Block.Bullets(listOf(listOf(t("a")))),
                Block.Paragraph(listOf(t("texto"))),
                Block.Bullets(listOf(listOf(t("b")))),
            ),
            parseMarkdown("- a\ntexto\n- b"),
        )
    }

    @Test
    fun `sublinhado no meio da palavra não é itálico`() {
        assertEquals(listOf(t("use nome_do_jogo_aqui")), parseInlines("use nome_do_jogo_aqui"))
    }

    @Test
    fun `asterisco solto fica como texto`() {
        assertEquals(listOf(t("2 * 3 = 6 e **sem fim")), parseInlines("2 * 3 = 6 e **sem fim"))
    }

    @Test
    fun `citação vira selo dentro do texto`() {
        assertEquals(
            listOf(t("Não. "), Cite("§3.1 · p. 3", "3. Turno, 3.1 Comprar, p. 3"), t(" Depois.")),
            parseInlines("Não. (Fonte: 3. Turno, 3.1 Comprar, p. 3) Depois."),
        )
    }

    @Test
    fun `citação dentro do negrito continua selo`() {
        assertEquals(
            listOf(Text("Sim ", bold = true), Cite("p. 2", "p. 2")),
            parseInlines("**Sim (Fonte: p. 2)**"),
        )
    }

    @Test
    fun `títulos de nível 1 a 3`() {
        assertEquals(
            listOf(
                Block.Heading(1, listOf(t("Objetivo"))),
                Block.Heading(3, listOf(t("Turno"))),
                Block.Paragraph(listOf(t("#hashtag não é título"))),
            ),
            parseMarkdown("# Objetivo\n### Turno\n#hashtag não é título"),
        )
    }

    @Test
    fun `listas com hífen ou asterisco e numeradas`() {
        assertEquals(
            listOf(
                Block.Bullets(listOf(listOf(t("um")), listOf(Text("dois", bold = true)))),
                Block.Numbered(3, listOf(listOf(t("três")), listOf(t("quatro")))),
            ),
            parseMarkdown("- um\n* **dois**\n\n3. três\n4. quatro"),
        )
    }

    @Test
    fun `lista logo depois de um parágrafo`() {
        assertEquals(
            listOf(Block.Paragraph(listOf(t("Você pode:"))), Block.Bullets(listOf(listOf(t("comprar")), listOf(t("passar"))))),
            parseMarkdown("Você pode:\n- comprar\n- passar"),
        )
    }

    @Test
    fun `tabela com cabeçalho e linhas`() {
        assertEquals(
            listOf(
                Block.Table(
                    header = listOf(listOf(t("Ícone")), listOf(t("Efeito"))),
                    rows = listOf(
                        listOf(listOf(t("[moeda]")), listOf(Text("+1", bold = true))),
                        listOf(listOf(t("[dado]")), listOf(t("rola"))),
                    ),
                ),
            ),
            parseMarkdown("| Ícone | Efeito |\n|---|:---:|\n| [moeda] | **+1** |\n| [dado] | rola |"),
        )
    }

    @Test
    fun `texto vazio não gera blocos`() {
        assertEquals(emptyList<Block>(), parseMarkdown("  \n\n "))
    }
}
