package io.github.rafaelnaip.easyboardgame.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.pluralStringResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import io.github.rafaelnaip.easyboardgame.R
import io.github.rafaelnaip.easyboardgame.catalog.CatalogFailure
import io.github.rafaelnaip.easyboardgame.catalog.CatalogState
import io.github.rafaelnaip.easyboardgame.catalog.Game

/** The catalog: loading, the list of games, or a failure with a retry button. */
@Composable
fun CatalogScreen(
    state: CatalogState,
    onRetry: () -> Unit,
    modifier: Modifier = Modifier,
    onOpenGame: (Game) -> Unit = {},
) {
    Box(modifier) { CatalogContent(state, onRetry, onOpenGame) }
}

@Composable
private fun CatalogContent(state: CatalogState, onRetry: () -> Unit, onOpenGame: (Game) -> Unit) {
    when (state) {
        CatalogState.Loading -> Centered { Text(stringResource(R.string.catalog_loading)) }
        is CatalogState.Failed -> Centered {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(16.dp)) {
                Text(stringResource(failureMessage(state.reason)), textAlign = TextAlign.Center)
                Button(onClick = onRetry) { Text(stringResource(R.string.catalog_retry)) }
            }
        }
        is CatalogState.Loaded ->
            if (state.games.isEmpty()) {
                Centered { Text(stringResource(R.string.catalog_empty)) }
            } else {
                LazyColumn(
                    contentPadding = PaddingValues(16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    items(state.games, key = { it.id }) { GameCard(it, onClick = { onOpenGame(it) }) }
                }
            }
    }
}

@Composable
private fun GameCard(game: Game, onClick: () -> Unit) {
    Card(onClick = onClick, modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Text(game.name, style = MaterialTheme.typography.titleMedium)
            game.description?.let { Text(it, style = MaterialTheme.typography.bodyMedium) }
            gameFacts(game)?.let { Text(it, style = MaterialTheme.typography.labelMedium) }
        }
    }
}

/** "2 a 4 jogadores · 60 min": only the parts the game's meta.json has. */
@Composable
private fun gameFacts(game: Game): String? {
    val min = game.minPlayers
    val max = game.maxPlayers
    val players = when {
        min == null || max == null -> null
        min == max -> pluralStringResource(R.plurals.catalog_players_exact, min, min)
        else -> stringResource(R.string.catalog_players_range, min, max)
    }
    val time = game.playTimeMinutes?.let { stringResource(R.string.catalog_minutes, it) }
    return listOfNotNull(players, time).joinToString(" · ").ifEmpty { null }
}

private fun failureMessage(reason: CatalogFailure): Int = when (reason) {
    CatalogFailure.Network -> R.string.catalog_error_network
    CatalogFailure.Server -> R.string.catalog_error_server
    CatalogFailure.Format -> R.string.catalog_error_format
}

@Composable
private fun Centered(content: @Composable () -> Unit) {
    Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) { content() }
}
