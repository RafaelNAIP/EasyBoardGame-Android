package io.github.rafaelnaip.easyboardgame.chat

import io.github.rafaelnaip.easyboardgame.chat.Segment.Citation
import io.github.rafaelnaip.easyboardgame.chat.Segment.Text
import org.junit.Assert.assertEquals
import org.junit.Test

/** Same cases as tests/ui/citations.test.ts of the site: the badge must read the same on both. */
class CitationsTest {
    @Test
    fun `rótulo curto igual ao do site`() {
        val cases = listOf(
            "3. Turno, p. 3" to "§3 · p. 3",
            "3. Turno, 3.1 Comprar, p. 3" to "§3.1 · p. 3",
            "4. Fim de jogo, p. 4" to "§4 · p. 4",
            "2.1.3 Componentes, p. 12" to "§2.1.3 · p. 12",
            "3. Turno" to "§3",
            "p. 7" to "p. 7",
            "Turno, p. 3" to "p. 3",
            "5. Combate, pp. 8-9" to "§5 · p. 8-9",
            "5. Combate, p. 8–9" to "§5 · p. 8–9",
            "Glossário de símbolos" to "Glossário de símbolos",
            "  3. Turno ,  p.3 " to "§3 · p. 3",
            "3. Compre 2 cartas, p. 3" to "§3 · p. 3",
            // Not in the site's table: the last page wins when there are two.
            "3. Turno, p. 3, p. 5" to "§3 · p. 5",
        )
        assertEquals(cases.map { it.second }, cases.map { citationLabel(it.first) })
    }

    @Test
    fun `texto sem citação vira um trecho só`() {
        assertEquals(listOf(Text("Sim, pode.")), parseCitations("Sim, pode."))
    }

    @Test
    fun `texto vazio não gera trechos`() {
        assertEquals(emptyList<Segment>(), parseCitations(""))
    }

    @Test
    fun `separa texto antes e depois preservando espaços e pontuação`() {
        assertEquals(
            listOf(
                Text("Compre 2 cartas "),
                Citation("3. Turno, 3.1 Comprar, p. 3", "§3.1 · p. 3"),
                Text(". Depois passe."),
            ),
            parseCitations("Compre 2 cartas (Fonte: 3. Turno, 3.1 Comprar, p. 3). Depois passe."),
        )
    }

    @Test
    fun `várias citações na ordem`() {
        assertEquals(
            listOf(
                Text("A "), Citation("1. Objetivo, p. 2", "§1 · p. 2"),
                Text(" e B "), Citation("4. Fim, p. 4", "§4 · p. 4"),
            ),
            parseCitations("A (Fonte: 1. Objetivo, p. 2) e B (Fonte: 4. Fim, p. 4)"),
        )
    }

    @Test
    fun `citação sozinha não gera texto vazio`() {
        assertEquals(listOf(Citation("3. Turno, p. 3", "§3 · p. 3")), parseCitations("(Fonte: 3. Turno, p. 3)"))
    }

    @Test
    fun `aceita um nível de parênteses dentro da fonte`() {
        assertEquals(
            listOf(Text("Ok "), Citation("3. Turno (p. 3)", "§3 · p. 3"), Text(".")),
            parseCitations("Ok (Fonte: 3. Turno (p. 3))."),
        )
    }

    @Test
    fun `fontes separadas por ponto e vírgula viram selos separados`() {
        assertEquals(
            listOf(Text("X "), Citation("3. Turno, p. 3", "§3 · p. 3"), Citation("4. Fim, p. 4", "§4 · p. 4")),
            parseCitations("X (Fonte: 3. Turno, p. 3; 4. Fim, p. 4)"),
        )
    }

    @Test
    fun `aceita fonte minúsculo e sem espaço`() {
        assertEquals(listOf(Citation("3. Turno, p. 3", "§3 · p. 3")), parseCitations("(fonte:3. Turno, p. 3)"))
    }

    @Test
    fun `parênteses comuns, sem fechar ou vazios ficam como texto`() {
        for (t in listOf("Jogue 1 carta (pagando o custo).", "Veja (Fonte: 3. Turno", "a (Fonte: ) b")) {
            assertEquals(listOf(Text(t)), parseCitations(t))
        }
    }

    @Test
    fun `em inglês Source vira citação`() {
        assertEquals(
            listOf(Text("Yes. "), Citation("3. Turn, 3.1 Draw, p. 3", "§3.1 · p. 3")),
            parseCitations("Yes. (Source: 3. Turn, 3.1 Draw, p. 3)"),
        )
        assertEquals(
            listOf("p. 2", "§4 · p. 7"),
            parseCitations("(source: p. 2; 4. End, p. 7)").map { (it as Citation).label },
        )
    }

    @Test
    fun `palavras parecidas não são citação`() {
        for (t in listOf("(Sources: p. 2)", "(Resource: p. 2)", "(Fontes: p. 2)")) {
            assertEquals(listOf(Text(t)), parseCitations(t))
        }
    }
}
