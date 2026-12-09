package io.github.rafaelnaip.easyboardgame.chat

import androidx.lifecycle.ViewModel
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.transformWhile
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import androidx.lifecycle.viewModelScope

/** Why the last question did not get a full answer. */
sealed interface ChatError {
    /** No key saved yet: the screen asks for it. */
    data object NeedsKey : ChatError
    /** Friendly text written by the server, already in the user's language. */
    data class Server(val message: String) : ChatError
    data object Network : ChatError
    data class Http(val status: Int) : ChatError
}

data class ChatUiState(
    val messages: List<ChatMessage> = emptyList(),
    val sending: Boolean = false,
    val error: ChatError? = null,
)

/**
 * One conversation about one game. The answer grows as the stream arrives; a failure keeps what
 * already came and says why. The session id is fixed for the conversation (feature flags).
 */
class ChatViewModel(
    private val gameId: String,
    private val locale: String,
    private val sessionId: String,
    private val apiKey: () -> String?,
    private val send: (ChatRequest) -> Flow<StreamEvent>,
    private val newId: () -> String,
    private val model: () -> String? = { null },
) : ViewModel() {
    private val _state = MutableStateFlow(ChatUiState())
    val state: StateFlow<ChatUiState> = _state

    fun ask(question: String) {
        val text = question.trim()
        if (text.isEmpty() || _state.value.sending) return
        val key = apiKey()
        if (key == null) {
            _state.update { it.copy(error = ChatError.NeedsKey) }
            return
        }
        val conversation = _state.value.messages + ChatMessage(newId(), ChatMessage.Role.User, text)
        val answerId = newId()
        _state.value = ChatUiState(
            messages = conversation + ChatMessage(answerId, ChatMessage.Role.Assistant, ""),
            sending = true,
        )
        val request = ChatRequest(gameId, locale, sessionId, conversation, key, model())
        viewModelScope.launch {
            var error: ChatError? = null
            // The end or the first failure closes the answer, even if the stream stays open.
            send(request).transformWhile { emit(it); it is StreamEvent.TextDelta }.collect { event ->
                when (event) {
                    is StreamEvent.TextDelta -> _state.update { s ->
                        s.copy(messages = s.messages.map { if (it.id == answerId) it.copy(text = it.text + event.text) else it })
                    }
                    is StreamEvent.Failure -> error = ChatError.Server(event.message)
                    StreamEvent.NetworkError -> error = ChatError.Network
                    is StreamEvent.HttpError -> error = ChatError.Http(event.status)
                    StreamEvent.Finished -> Unit
                }
            }
            _state.update { s ->
                // An answer that never got a word is not shown as an empty bubble.
                val kept = s.messages.filterNot { it.id == answerId && it.text.isEmpty() && error != null }
                s.copy(messages = kept, sending = false, error = error)
            }
        }
    }
}
