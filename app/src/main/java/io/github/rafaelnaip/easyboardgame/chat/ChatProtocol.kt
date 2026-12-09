package io.github.rafaelnaip.easyboardgame.chat

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.addJsonObject
import kotlinx.serialization.json.buildJsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.put
import kotlinx.serialization.json.putJsonArray

/** One message of the conversation as the app keeps it. */
data class ChatMessage(val id: String, val role: Role, val text: String) {
    enum class Role { User, Assistant }
}

/** What one line of the server's answer stream means for the app. */
sealed interface StreamEvent {
    data class TextDelta(val text: String) : StreamEvent
    /** Friendly message already in the user's language (the server writes it). */
    data class Failure(val message: String) : StreamEvent
    data object Finished : StreamEvent
    /** No connection, or it dropped before the answer ended. */
    data object NetworkError : StreamEvent
    /** An error status without a friendly message (proxy page, 502…). */
    data class HttpError(val status: Int) : StreamEvent
}

/**
 * Body of POST /api/chat, the same shape the site's useChat sends: the game, the language for error
 * messages, the anonymous session id (feature flags) and the conversation as UI messages.
 */
fun chatRequestJson(
    gameId: String,
    locale: String,
    sessionId: String,
    messages: List<ChatMessage>,
    model: String? = null,
): String = buildJsonObject {
    put("gameId", gameId)
    put("locale", locale)
    put("sessionId", sessionId)
    putJsonArray("messages") {
        for (m in messages) {
            addJsonObject {
                put("id", m.id)
                put("role", if (m.role == ChatMessage.Role.User) "user" else "assistant")
                putJsonArray("parts") {
                    addJsonObject {
                        put("type", "text")
                        put("text", m.text)
                    }
                }
            }
        }
    }
    if (model != null) put("model", model)
}.toString()

/** Parses a JSON object, or null for anything else (broken JSON, an array, a string). */
private fun objectOrNull(text: String): JsonObject? =
    try {
        Json.parseToJsonElement(text) as? JsonObject
    } catch (e: IllegalArgumentException) {
        null
    }

private fun JsonObject.string(name: String): String? = (this[name] as? JsonPrimitive)?.takeIf { it.isString }?.contentOrNull

/** One SSE line of the AI SDK UI message stream; null for lines the app does not need. */
fun parseStreamLine(line: String): StreamEvent? {
    if (!line.startsWith("data: ")) return null
    val data = line.removePrefix("data: ")
    if (data == "[DONE]") return StreamEvent.Finished
    val part = objectOrNull(data) ?: return null
    return when (part.string("type")) {
        "text-delta" -> part.string("delta")?.let { StreamEvent.TextDelta(it) }
        "error" -> part.string("errorText")?.let { StreamEvent.Failure(it) }
        "finish" -> StreamEvent.Finished
        // start, steps, reasoning, metadata: the screen only shows the answer text.
        else -> null
    }
}

/** The friendly `error` of a JSON error answer (401, 400, 429…), or null when there is none. */
fun errorMessageOf(body: String): String? = objectOrNull(body)?.string("error")
