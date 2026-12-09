package io.github.rafaelnaip.easyboardgame.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import io.github.rafaelnaip.easyboardgame.R
import io.github.rafaelnaip.easyboardgame.chat.ChatError
import io.github.rafaelnaip.easyboardgame.chat.ChatMessage
import io.github.rafaelnaip.easyboardgame.chat.ChatUiState

/** One game's conversation: header, messages (Markdown + citation badges), errors and the input. */
@Composable
fun ChatScreen(
    gameName: String,
    state: ChatUiState,
    onAsk: (String) -> Unit,
    onOpenKey: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Column(modifier.fillMaxSize()) {
        Header(gameName, onBack, onOpenKey)
        val list = rememberLazyListState()
        val lastText = state.messages.lastOrNull()?.text
        // Follows the answer as it grows.
        LaunchedEffect(state.messages.size, lastText?.length, state.error) {
            val count = list.layoutInfo.totalItemsCount
            if (count > 0) list.scrollToItem(count - 1)
        }
        LazyColumn(
            state = list,
            modifier = Modifier.weight(1f).fillMaxWidth(),
            contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            if (state.messages.isEmpty() && state.error == null) {
                item { EmptyChat(gameName, onAsk) }
            }
            items(state.messages, key = { it.id }) { Bubble(it, pending = state.sending) }
            state.error?.let { error -> item { ErrorCard(error, onOpenKey) } }
        }
        Input(enabled = !state.sending, onAsk = onAsk)
    }
}

@Composable
private fun Header(gameName: String, onBack: () -> Unit, onOpenKey: () -> Unit) {
    val back = stringResource(R.string.chat_back)
    val key = stringResource(R.string.chat_key)
    Row(Modifier.fillMaxWidth().padding(horizontal = 4.dp), verticalAlignment = Alignment.CenterVertically) {
        IconButton(onClick = onBack, modifier = Modifier.semantics { contentDescription = back }) { Text("←") }
        Text(gameName, style = MaterialTheme.typography.titleMedium, modifier = Modifier.weight(1f))
        TextButton(onClick = onOpenKey, modifier = Modifier.semantics { contentDescription = key }) { Text(key) }
    }
}

@Composable
private fun EmptyChat(gameName: String, onAsk: (String) -> Unit) {
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Text(stringResource(R.string.chat_empty_title, gameName), style = MaterialTheme.typography.titleMedium)
        Text(
            stringResource(R.string.chat_empty_description),
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
        for (suggestion in listOf(R.string.chat_suggestion_learn, R.string.chat_suggestion_turn, R.string.chat_suggestion_win)) {
            val text = stringResource(suggestion)
            OutlinedButton(onClick = { onAsk(text) }) { Text(text) }
        }
    }
}

@Composable
private fun Bubble(message: ChatMessage, pending: Boolean) {
    val user = message.role == ChatMessage.Role.User
    Row(Modifier.fillMaxWidth(), horizontalArrangement = if (user) Arrangement.End else Arrangement.Start) {
        Card(
            modifier = Modifier.widthIn(max = 560.dp),
            colors = if (user) {
                CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.secondary,
                    contentColor = MaterialTheme.colorScheme.onSecondary,
                )
            } else {
                CardDefaults.cardColors()
            },
        ) {
            Column(Modifier.padding(12.dp)) {
                when {
                    user -> Text(message.text)
                    message.text.isEmpty() && pending -> Text(
                        stringResource(R.string.chat_pending),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                    )
                    else -> MarkdownView(message.text)
                }
            }
        }
    }
}

@Composable
private fun ErrorCard(error: ChatError, onOpenKey: () -> Unit) {
    val message = when (error) {
        ChatError.NeedsKey -> stringResource(R.string.chat_error_needs_key)
        is ChatError.Server -> error.message
        ChatError.Network -> stringResource(R.string.chat_error_network)
        is ChatError.Http -> stringResource(R.string.chat_error_http, error.status)
    }
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        Text(
            stringResource(R.string.chat_error_title),
            color = MaterialTheme.colorScheme.error,
            fontWeight = FontWeight.SemiBold,
        )
        Text(message)
        if (error == ChatError.NeedsKey) {
            Button(onClick = onOpenKey) { Text(stringResource(R.string.chat_error_open_key)) }
        }
    }
}

@Composable
private fun Input(enabled: Boolean, onAsk: (String) -> Unit) {
    var text by rememberSaveable { mutableStateOf("") }
    val send = stringResource(R.string.chat_send)
    Row(Modifier.fillMaxWidth().padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
        OutlinedTextField(
            value = text,
            onValueChange = { text = it },
            label = { Text(stringResource(R.string.chat_input_label)) },
            placeholder = { Text(stringResource(R.string.chat_placeholder)) },
            modifier = Modifier.weight(1f),
            maxLines = 4,
        )
        IconButton(
            onClick = {
                onAsk(text)
                text = ""
            },
            enabled = enabled && text.isNotBlank(),
            modifier = Modifier.semantics { contentDescription = send },
        ) { Text("➤") }
    }
}
