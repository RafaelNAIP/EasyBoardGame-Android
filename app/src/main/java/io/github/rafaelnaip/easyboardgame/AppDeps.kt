package io.github.rafaelnaip.easyboardgame

import io.github.rafaelnaip.easyboardgame.catalog.CatalogState
import io.github.rafaelnaip.easyboardgame.chat.ChatRequest
import io.github.rafaelnaip.easyboardgame.chat.StreamEvent
import kotlinx.coroutines.flow.Flow
import java.util.Locale

/** Where the saved key lives (ApiKeyStore in the app, a fake in tests). */
interface KeyAccess {
    fun load(): String?
    fun save(key: String)
    fun clear()
}

/** Everything the screens need from outside: the server and the key. */
class AppDeps(
    val loadCatalog: suspend () -> CatalogState,
    val sendChat: (ChatRequest) -> Flow<StreamEvent>,
    val keys: KeyAccess,
    val locale: String,
)

/** The server's error messages exist in "pt-BR" and "en" only; anything else gets Portuguese. */
fun serverLocale(locale: Locale): String = if (locale.language == "en") "en" else "pt-BR"
