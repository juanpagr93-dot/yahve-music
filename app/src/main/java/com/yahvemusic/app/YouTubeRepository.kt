package com.yahvemusic.app

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class YouTubeVideo(
    val videoId: String,
    val title: String,
    val channelTitle: String,
    val thumbnailUrl: String,
    val publishedAt: String
)

class YouTubeRepository(private val apiKey: String) {
    suspend fun search(query: String, type: String): List<YouTubeVideo> = withContext(Dispatchers.IO) {
        require(apiKey.isNotBlank()) {
            "Falta configurar la clave de YouTube Data API. Agrega YOUTUBE_API_KEY en los secretos del repositorio."
        }
        val category = if (type == "podcast") " podcast cristiano" else " música cristiana"
        val fullQuery = query + category
        val encoded = URLEncoder.encode(fullQuery, Charsets.UTF_8.name())
        val endpoint = URL(
            "https://www.googleapis.com/youtube/v3/search?part=snippet&type=video&maxResults=15&safeSearch=strict&q=$encoded&key=$apiKey"
        )
        val connection = (endpoint.openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 15000
            readTimeout = 15000
        }
        try {
            val responseCode = connection.responseCode
            val stream = if (responseCode in 200..299) connection.inputStream else connection.errorStream
            val body = stream.bufferedReader().use { it.readText() }
            if (responseCode !in 200..299) {
                val message = runCatching {
                    JSONObject(body).getJSONObject("error").getString("message")
                }.getOrDefault("Error HTTP $responseCode")
                throw IllegalStateException("YouTube API: $message")
            }
            val items = JSONObject(body).optJSONArray("items") ?: return@withContext emptyList()
            buildList {
                for (index in 0 until items.length()) {
                    val item = items.optJSONObject(index) ?: continue
                    val id = item.optJSONObject("id")?.optString("videoId").orEmpty()
                    val snippet = item.optJSONObject("snippet") ?: continue
                    val thumbnails = snippet.optJSONObject("thumbnails")
                    val thumbnail = thumbnails?.optJSONObject("medium")?.optString("url")
                        ?: thumbnails?.optJSONObject("default")?.optString("url").orEmpty()
                    if (id.isNotBlank()) add(
                        YouTubeVideo(
                            videoId = id,
                            title = snippet.optString("title", "Sin título"),
                            channelTitle = snippet.optString("channelTitle", "Canal de YouTube"),
                            thumbnailUrl = thumbnail,
                            publishedAt = snippet.optString("publishedAt").take(10)
                        )
                    )
                }
            }
        } finally {
            connection.disconnect()
        }
    }
}
