package io.github.rafaelnaip.easyboardgame.catalog

import java.io.IOException

/** Status and body of one HTTP answer. */
data class HttpResponse(val status: Int, val body: String)

/** Port for GET requests; throws java.io.IOException when the network fails. */
fun interface HttpGet {
    suspend fun get(url: String): HttpResponse
}

/** Why the catalog could not be shown. Each one has its own message on screen. */
enum class CatalogFailure { Network, Server, Format }

/** What the catalog screen shows. */
sealed interface CatalogState {
    data object Loading : CatalogState
    data class Loaded(val games: List<Game>) : CatalogState
    data class Failed(val reason: CatalogFailure) : CatalogState
}

/** Fetches GET /api/jogos from the EasyBoardGame server and turns every outcome into a state. */
class CatalogLoader(private val baseUrl: String, private val http: HttpGet) {
    suspend fun load(): CatalogState {
        val response = try {
            http.get(baseUrl.trimEnd('/') + "/api/jogos")
        } catch (e: IOException) {
            return CatalogState.Failed(CatalogFailure.Network)
        }
        if (response.status != 200) return CatalogState.Failed(CatalogFailure.Server)
        return try {
            CatalogState.Loaded(parseGames(response.body))
        } catch (e: CatalogFormatException) {
            CatalogState.Failed(CatalogFailure.Format)
        }
    }
}
