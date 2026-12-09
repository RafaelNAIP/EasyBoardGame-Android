package io.github.rafaelnaip.easyboardgame.catalog

import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test

class GamesTest {
    private val siege = """
        {"id":"rainbow-six-siege","name":"6: Siege","manualVersion":"1ª edição","language":"pt-BR",
         "description":"Tático","minPlayers":1,"maxPlayers":4,"playTimeMinutes":90,
         "publisher":"Editora","license":"local"}
    """.trimIndent()

    @Test
    fun `lê todos os campos de um jogo`() {
        val games = parseGames("""{"games":[$siege]}""")
        assertEquals(
            listOf(
                Game(
                    id = "rainbow-six-siege", name = "6: Siege", manualVersion = "1ª edição",
                    language = "pt-BR", description = "Tático", minPlayers = 1, maxPlayers = 4,
                    playTimeMinutes = 90, publisher = "Editora", license = "local",
                ),
            ),
            games,
        )
    }

    @Test
    fun `campos opcionais ausentes viram null`() {
        val games = parseGames("""{"games":[{"id":"exemplo","name":"Exemplo","manualVersion":"1","language":"pt-BR"}]}""")
        val g = games.single()
        assertEquals(
            listOf(null, null, null, null, null, null),
            listOf(g.description, g.minPlayers, g.maxPlayers, g.playTimeMinutes, g.publisher, g.license),
        )
        assertEquals(Game("exemplo", "Exemplo", "1", "pt-BR"), g)
    }

    @Test
    fun `mantém a ordem do site`() {
        val body = """{"games":[
            {"id":"b","name":"B","manualVersion":"1","language":"pt-BR"},
            {"id":"a","name":"A","manualVersion":"1","language":"en"}]}"""
        assertEquals(listOf("b", "a"), parseGames(body).map { it.id })
    }

    @Test
    fun `campo novo do servidor não quebra o app`() {
        val body = """{"games":[{"id":"a","name":"A","manualVersion":"1","language":"en","coverImage":"x.png"}],"next":1}"""
        assertEquals(listOf(Game("a", "A", "1", "en")), parseGames(body))
    }

    @Test
    fun `catálogo vazio vira lista vazia`() {
        assertEquals(emptyList<Game>(), parseGames("""{"games":[]}"""))
    }

    @Test
    fun `JSON quebrado é erro de formato`() {
        assertThrows(CatalogFormatException::class.java) { parseGames("<html>erro</html>") }
    }

    @Test
    fun `sem a lista de jogos é erro de formato`() {
        assertThrows(CatalogFormatException::class.java) { parseGames("""{"error":"x"}""") }
    }

    @Test
    fun `jogo sem campo obrigatório é erro de formato`() {
        assertThrows(CatalogFormatException::class.java) {
            parseGames("""{"games":[{"id":"a","manualVersion":"1","language":"en"}]}""")
        }
    }
}
