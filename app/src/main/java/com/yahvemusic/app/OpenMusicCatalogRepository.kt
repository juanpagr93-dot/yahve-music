package com.yahvemusic.app

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

class OpenMusicCatalogRepository {
    suspend fun search(query: String): List<PodcastEpisode> = withContext(Dispatchers.IO) {
        val cleanQuery = query.trim()
        require(cleanQuery.length >= 2) { "Escribe al menos dos caracteres para buscar." }
        val encoded = URLEncoder.encode("(mediatype:audio) AND (\"$cleanQuery\")", "UTF-8")
        val searchUrl = URL(
            "https://archive.org/advancedsearch.php?q=$encoded&fl[]=identifier&fl[]=title&fl[]=creator&fl[]=licenseurl&rows=25&page=1&output=json"
        )
        val searchJson = requestJson(searchUrl)
        val docs = searchJson.optJSONObject("response")?.optJSONArray("docs")
            ?: return@withContext emptyList()

        val tracks = mutableListOf<PodcastEpisode>()
        for (i in 0 until docs.length()) {
            val doc = docs.optJSONObject(i) ?: continue
            val identifier = doc.optString("identifier")
            val license = doc.optString("licenseurl")
            if (identifier.isBlank() || !isOpenLicense(license)) continue

            try {
                val metadata = requestJson(URL("https://archive.org/metadata/$identifier"))
                val files = metadata.optJSONArray("files") ?: continue
                val audioFile = (0 until files.length())
                    .mapNotNull { files.optJSONObject(it) }
                    .firstOrNull { file ->
                        val name = file.optString("name").lowercase()
                        val format = file.optString("format").lowercase()
                        !file.has("private") && (
                            name.endsWith(".mp3") || name.endsWith(".ogg") ||
                            name.endsWith(".m4a") || format.contains("mp3") ||
                            format.contains("ogg") || format.contains("mpeg")
                        )
                    } ?: continue

                val fileName = audioFile.optString("name")
                if (fileName.isBlank()) continue
                val audioUrl = "https://archive.org/download/$identifier/" +
                    fileName.split("/").joinToString("/") { segment ->
                        URLEncoder.encode(segment, "UTF-8").replace("+", "%20")
                    }
                tracks += PodcastEpisode(
                    title = doc.optString("title").ifBlank { fileName },
                    description = "Autor: ${doc.optString("creator").ifBlank { "No indicado" }} · Fuente: Internet Archive",
                    audioUrl = audioUrl,
                    publishedAt = "Licencia: $license"
                )
            } catch (_: Exception) {
                // Un registro sin metadatos de audio válidos se omite.
            }
        }
        tracks.distinctBy { it.audioUrl }
    }

    private fun isOpenLicense(value: String): Boolean {
        val license = value.lowercase()
        return license.contains("creativecommons.org/publicdomain") ||
            license.contains("creativecommons.org/licenses/by/") ||
            license.contains("creativecommons.org/licenses/by-sa/")
    }

    private fun requestJson(url: URL): JSONObject {
        val connection = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 12_000
            readTimeout = 18_000
            setRequestProperty("User-Agent", "YahveMusic/0.6 (Android; open-audio-catalog)")
            setRequestProperty("Accept", "application/json")
        }
        try {
            val code = connection.responseCode
            if (code !in 200..299) throw IllegalStateException("La fuente respondió con HTTP $code.")
            return connection.inputStream.bufferedReader().use { JSONObject(it.readText()) }
        } finally {
            connection.disconnect()
        }
    }
}
