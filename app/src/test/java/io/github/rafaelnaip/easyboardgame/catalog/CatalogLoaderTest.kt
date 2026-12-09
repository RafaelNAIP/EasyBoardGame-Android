package io.github.rafaelnaip.easyboardgame.catalog

import kotlinx.coroutines.test.runTest
import org.junit.Assert.assertEquals
import org.junit.Test
import java.io.IOException

class CatalogLoaderTest {
    private val oneGame = """{"games":[{"id":"a","name":"A","manualVersion":"1","language":"pt-BR"}]}"""

    private class FakeHttp(private val answer: () -> HttpResponse) : HttpGet {
        val urls = mutableListOf<String>()
        override suspend fun get(url: String): HttpResponse {
            urls += url
            return answer()
        }
    }

    @Test
    fun `busca o catálogo em api jogos do servidor`() = runTest {
        val http = FakeHttp { HttpResponse(200, oneGame) }
        CatalogLoader("https://exemplo.app", http).load()
        assertEquals(listOf("https://exemplo.app/api/jogos"), http.urls)
    }

    @Test
    fun `barra no fim do endereço não duplica`() = runTest {
        val http = FakeHttp { HttpResponse(200, oneGame) }
        CatalogLoader("https://exemplo.app/", http).load()
        assertEquals(listOf("https://exemplo.app/api/jogos"), http.urls)
    }

    @Test
    fun `resposta 200 vira a lista de jogos`() = runTest {
        val state = CatalogLoader("https://exemplo.app", FakeHttp { HttpResponse(200, oneGame) }).load()
        assertEquals(CatalogState.Loaded(listOf(Game("a", "A", "1", "pt-BR"))), state)
    }

    @Test
    fun `erro 500 do servidor vira falha do servidor`() = runTest {
        val state = CatalogLoader("https://exemplo.app", FakeHttp { HttpResponse(500, "") }).load()
        assertEquals(CatalogState.Failed(CatalogFailure.Server), state)
    }

    @Test
    fun `erro 404 também é falha do servidor`() = runTest {
        val state = CatalogLoader("https://exemplo.app", FakeHttp { HttpResponse(404, oneGame) }).load()
        assertEquals(CatalogState.Failed(CatalogFailure.Server), state)
    }

    @Test
    fun `200 com corpo que não é o catálogo vira falha de formato`() = runTest {
        val state = CatalogLoader("https://exemplo.app", FakeHttp { HttpResponse(200, "<html>") }).load()
        assertEquals(CatalogState.Failed(CatalogFailure.Format), state)
    }

    @Test
    fun `sem rede vira falha de rede`() = runTest {
        val state = CatalogLoader("https://exemplo.app", FakeHttp { throw IOException("offline") }).load()
        assertEquals(CatalogState.Failed(CatalogFailure.Network), state)
    }
}
