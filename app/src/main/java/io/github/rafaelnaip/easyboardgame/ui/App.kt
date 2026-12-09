package io.github.rafaelnaip.easyboardgame.ui

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import io.github.rafaelnaip.easyboardgame.AppDeps
import io.github.rafaelnaip.easyboardgame.catalog.CatalogViewModel
import io.github.rafaelnaip.easyboardgame.catalog.Game
import io.github.rafaelnaip.easyboardgame.chat.ChatViewModel
import io.github.rafaelnaip.easyboardgame.key.normalizeApiKey
import java.util.UUID

/** Catalog → chat of a game → key screen, with the system back button walking it back. */
@Composable
fun EasyBoardGameApp(deps: AppDeps, modifier: Modifier = Modifier) {
    var game by remember { mutableStateOf<Game?>(null) }
    var showKey by remember { mutableStateOf(false) }
    var savedKey by remember { mutableStateOf(deps.keys.load()) }

    BackHandler(enabled = game != null) {
        if (showKey) showKey = false else game = null
    }

    val current = game
    when {
        current != null && showKey -> KeyScreen(
            savedKey = savedKey,
            onSave = { input ->
                val key = normalizeApiKey(input)
                if (key != null) {
                    deps.keys.save(key)
                    savedKey = key
                }
                key != null
            },
            onForget = {
                deps.keys.clear()
                savedKey = null
            },
            onBack = { showKey = false },
            modifier = modifier,
        )
        current != null -> {
            // One conversation per game, kept while the app lives; a new anonymous session id each.
            val chat: ChatViewModel = viewModel(
                key = "chat-${current.id}",
                factory = viewModelFactory {
                    initializer {
                        ChatViewModel(
                            gameId = current.id,
                            locale = deps.locale,
                            sessionId = UUID.randomUUID().toString(),
                            apiKey = { deps.keys.load() },
                            send = deps.sendChat,
                            newId = { UUID.randomUUID().toString() },
                        )
                    }
                },
            )
            val state by chat.state.collectAsState()
            ChatScreen(
                gameName = current.name,
                state = state,
                onAsk = chat::ask,
                onOpenKey = { showKey = true },
                onBack = { game = null },
                modifier = modifier,
            )
        }
        else -> {
            val catalog: CatalogViewModel = viewModel(
                key = "catalog",
                factory = viewModelFactory { initializer { CatalogViewModel(deps.loadCatalog) } },
            )
            val state by catalog.state.collectAsState()
            CatalogScreen(state, onRetry = catalog::retry, modifier = modifier, onOpenGame = { game = it })
        }
    }
}
