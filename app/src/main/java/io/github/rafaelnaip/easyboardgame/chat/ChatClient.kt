package io.github.rafaelnaip.easyboardgame.chat

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/** What one question needs besides the conversation. */
data class ChatRequest(
    val gameId: String,
    val locale: String,
    val sessionId: String,
    val messages: List<ChatMessage>,
    val apiKey: String,
    val model: String? = null,
)

/** POST /api/chat with the key in the x-llm-key header; the answer arrives as stream events. */
class ChatClient(private val baseUrl: String, private val timeoutMs: Int = 60_000) {
    fun send(request: ChatRequest): Flow<StreamEvent> = flow {
        val body = chatRequestJson(request.gameId, request.locale, request.sessionId, request.messages, request.model)
        val conn = try {
            (URL(baseUrl.trimEnd('/') + "/api/chat").openConnection() as HttpURLConnection).apply {
                requestMethod = "POST"
                doOutput = true
                connectTimeout = timeoutMs
                readTimeout = timeoutMs
                setRequestProperty("content-type", "application/json; charset=utf-8")
                setRequestProperty("accept", "text/event-stream")
                // The key goes only in this header, never in the body or the URL (same as the site).
                setRequestProperty("x-llm-key", request.apiKey)
                outputStream.use { it.write(body.toByteArray(Charsets.UTF_8)) }
            }
        } catch (e: IOException) {
            emit(StreamEvent.NetworkError)
            return@flow
        }
        try {
            val status = try {
                conn.responseCode
            } catch (e: IOException) {
                emit(StreamEvent.NetworkError)
                return@flow
            }
            if (status != 200) {
                val text = conn.errorStream?.use { it.readBytes().toString(Charsets.UTF_8) }.orEmpty()
                emit(errorMessageOf(text)?.let { StreamEvent.Failure(it) } ?: StreamEvent.HttpError(status))
                return@flow
            }
            try {
                conn.inputStream.bufferedReader(Charsets.UTF_8).use { reader ->
                    while (true) {
                        val line = reader.readLine() ?: break
                        val event = parseStreamLine(line) ?: continue
                        emit(event)
                        // An error part or the end closes the answer; [DONE] after it adds nothing.
                        if (event is StreamEvent.Finished || event is StreamEvent.Failure) return@flow
                    }
                }
            } catch (e: IOException) {
                // Falls through: the answer was cut.
            }
            emit(StreamEvent.NetworkError)
        } finally {
            conn.disconnect()
        }
    }.flowOn(Dispatchers.IO)
}
