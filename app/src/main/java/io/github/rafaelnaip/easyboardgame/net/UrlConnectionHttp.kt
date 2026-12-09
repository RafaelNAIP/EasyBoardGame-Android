package io.github.rafaelnaip.easyboardgame.net

import io.github.rafaelnaip.easyboardgame.catalog.HttpGet
import io.github.rafaelnaip.easyboardgame.catalog.HttpResponse
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.net.HttpURLConnection
import java.net.URL

/** HttpGet over HttpURLConnection (no extra library), off the main thread. */
class UrlConnectionHttp(private val timeoutMs: Int = 15_000) : HttpGet {
    override suspend fun get(url: String): HttpResponse = withContext(Dispatchers.IO) {
        val conn = URL(url).openConnection() as HttpURLConnection
        try {
            conn.connectTimeout = timeoutMs
            conn.readTimeout = timeoutMs
            conn.setRequestProperty("accept", "application/json")
            val status = conn.responseCode
            // Error statuses come on the error stream; it may be absent when there is no body.
            val stream = if (status >= 400) conn.errorStream else conn.inputStream
            val body = stream?.use { it.readBytes().toString(Charsets.UTF_8) } ?: ""
            HttpResponse(status, body)
        } finally {
            conn.disconnect()
        }
    }
}
