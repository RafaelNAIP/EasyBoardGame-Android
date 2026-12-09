package io.github.rafaelnaip.easyboardgame.catalog

import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

/** One game as GET /api/jogos sends it: public fields of meta.json only, never the manual. */
@Serializable
data class Game(
    val id: String,
    val name: String,
    val manualVersion: String,
    val language: String,
    val description: String? = null,
    val minPlayers: Int? = null,
    val maxPlayers: Int? = null,
    val playTimeMinutes: Int? = null,
    val publisher: String? = null,
    val license: String? = null,
)

/** The server answered something that is not the catalog. */
class CatalogFormatException(message: String, cause: Throwable? = null) : Exception(message, cause)

@Serializable
private class GamesResponse(val games: List<Game>)

// A field the server adds later must not break an installed app.
private val json = Json { ignoreUnknownKeys = true }

/** Reads the body of GET /api/jogos, keeping the site's order. */
fun parseGames(body: String): List<Game> =
    try {
        json.decodeFromString<GamesResponse>(body).games
    } catch (e: IllegalArgumentException) {
        // SerializationException (bad JSON, missing field) is an IllegalArgumentException.
        throw CatalogFormatException("Resposta do catálogo fora do formato esperado", e)
    }
