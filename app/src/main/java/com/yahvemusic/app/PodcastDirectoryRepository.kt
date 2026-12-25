package com.yahvemusic.app

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

data class PodcastDirectoryEntry(
    val title: String,
    val author: String,
    val artworkUrl: String,
    val feedUrl: String,
    val storeUrl: String
)

class PodcastDirectoryRepository {
    suspend fun search(query: String): List<PodcastDirectoryEntry> = withContext(Dispatchers.IO) {
        val clean = query.trim()
        require(clean.length >= 2) { "Escribe al menos dos caracteres para buscar podcasts." }
        val encoded = URLEncoder.encode(clean, "UTF-8")
        val url = URL(
            "https://itunes.apple.com/search?term=$encoded&media=podcast&entity=podcast" +
                "&country=mx&limit=25&explicit=No"
        )
        val connection = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 10_000
            readTimeout = 15_000
            setRequestProperty("User-Agent", "YahveMusic/1.0 Android")
            setRequestProperty("Accept", "application/json")
        }
        try {
            val code = connection.responseCode
            if (code !in 200..299) throw IllegalStateException("El directorio respondió con HTTP $code.")
            val json = JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
            val results = json.optJSONArray("results") ?: return@withContext emptyList()
            (0 until results.length()).mapNotNull { index ->
                val item = results.optJSONObject(index) ?: return@mapNotNull null
                val title = item.optString("collectionName").ifBlank {
                    item.optString("trackName")
                }
                if (title.isBlank()) return@mapNotNull null
                PodcastDirectoryEntry(
                    title = title,
                    author = item.optString("artistName").ifBlank { "Autor no indicado" },
                    artworkUrl = item.optString("artworkUrl600").ifBlank {
                        item.optString("artworkUrl100")
                    },
                    feedUrl = item.optString("feedUrl"),
                    storeUrl = item.optString("collectionViewUrl")
                )
            }.distinctBy { it.feedUrl.ifBlank { it.storeUrl } }
        } finally {
            connection.disconnect()
        }
    }
}
