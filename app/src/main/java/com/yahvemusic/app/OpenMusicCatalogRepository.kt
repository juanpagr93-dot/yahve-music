package com.yahvemusic.app

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder

/**
 * Open audio discovery across genres, eras and languages.
 * Only streams records with an explicit public-domain or CC BY / BY-SA / BY-ND license.
 */
class OpenMusicCatalogRepository {
    suspend fun search(query: String): List<PodcastEpisode> = withContext(Dispatchers.IO) {
        val cleanQuery = query.trim()
        require(cleanQuery.length >= 2) { "Escribe al menos dos caracteres para buscar." }

        val safeTerm = cleanQuery.replace("\\", " ").replace("\"", " ")
        val luceneQuery = """mediatype:audio AND (title:"$safeTerm" OR creator:"$safeTerm" OR subject:"$safeTerm" OR description:"$safeTerm")"""
        val encoded = URLEncoder.encode(luceneQuery, "UTF-8")
        val searchUrl = URL(
            "https://archive.org/advancedsearch.php?q=$encoded" +
                "&fl[]=identifier&fl[]=title&fl[]=creator&fl[]=licenseurl&fl[]=year&fl[]=language" +
                "&rows=30&page=1&output=json"
        )
        val searchJson = requestJson(searchUrl)
        val docs = searchJson.optJSONObject("response")?.optJSONArray("docs")
            ?: return@withContext emptyList()

        val tracks = mutableListOf<PodcastEpisode>()
        for (i in 0 until docs.length()) {
            val doc = docs.optJSONObject(i) ?: continue
            val identifier = doc.optString("identifier")
            val license = doc.optString("licenseurl")
            if (identifier.isBlank() || !isCompatibleLicense(license)) continue

            try {
                val metadata = requestJson(URL("https://archive.org/metadata/$identifier"))
                val files = metadata.optJSONArray("files") ?: continue
                val audioFile = (0 until files.length())
                    .mapNotNull { files.optJSONObject(it) }
                    .filter { file ->
                        val name = file.optString("name").lowercase()
                        val format = file.optString("format").lowercase()
                        !file.has("private") && (
                            name.endsWith(".mp3") || name.endsWith(".ogg") ||
                            name.endsWith(".m4a") || name.endsWith(".flac") ||
                            name.endsWith(".wav") || format.contains("mp3") ||
                            format.contains("ogg") || format.contains("mpeg") ||
                            format.contains("flac") || format.contains("wave")
                        )
                    }
                    .minByOrNull { file ->
                        val name = file.optString("name").lowercase()
                        when {
                            name.endsWith(".mp3") -> 0
                            name.endsWith(".ogg") -> 1
                            name.endsWith(".m4a") -> 2
                            name.endsWith(".flac") -> 3
                            name.endsWith(".wav") -> 4
                            else -> 5
                        }
                    } ?: continue

                val fileName = audioFile.optString("name")
                if (fileName.isBlank()) continue
                val audioUrl = "https://archive.org/download/$identifier/" +
                    fileName.split("/").joinToString("/") { segment ->
                        URLEncoder.encode(segment, "UTF-8").replace("+", "%20")
                    }
                val creator = doc.optString("creator").ifBlank { "Artista no indicado" }
                val title = doc.optString("title").ifBlank { fileName }
                val year = doc.optString("year").takeIf { it.isNotBlank() && it != "null" }
                val language = doc.optString("language").takeIf { it.isNotBlank() && it != "null" }
                val licenseName = license.substringAfterLast("/").ifBlank { "Licencia abierta" }
                val details = listOfNotNull(
                    year?.let { "Año: $it" },
                    language?.let { "Idioma: $it" }
                ).joinToString(" · ")
                tracks += PodcastEpisode(
                    title = title,
                    description = "Artista: $creator · $details · Ficha: https://archive.org/details/$identifier",
                    audioUrl = audioUrl,
                    publishedAt = "Licencia: $licenseName"
                )
            } catch (_: Exception) {
                // Skip incomplete records and continue loading the remaining catalog.
            }
        }
        tracks.distinctBy { it.audioUrl }
    }

    private fun isCompatibleLicense(value: String): Boolean {
        val license = value.lowercase()
        return license.contains("creativecommons.org/publicdomain") ||
            license.contains("creativecommons.org/licenses/zero/") ||
            license.contains("creativecommons.org/licenses/by/") ||
            license.contains("creativecommons.org/licenses/by-sa/") ||
            license.contains("creativecommons.org/licenses/by-nd/")
    }

    private fun requestJson(url: URL): JSONObject {
        val connection = (url.openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 12_000
            readTimeout = 18_000
            setRequestProperty("User-Agent", "YahveMusic/1.0 (Android; open-audio-catalog)")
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
