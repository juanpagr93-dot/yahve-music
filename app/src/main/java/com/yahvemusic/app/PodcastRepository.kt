package com.yahvemusic.app

import android.util.Xml
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser
import java.net.HttpURLConnection
import java.net.URL

data class PodcastEpisode(
    val title: String,
    val description: String,
    val audioUrl: String,
    val publishedAt: String
)

data class PodcastFeed(
    val title: String,
    val episodes: List<PodcastEpisode>
)

class PodcastRepository {
    suspend fun load(feedUrl: String): PodcastFeed = withContext(Dispatchers.IO) {
        val parsed = URL(feedUrl.trim())
        require(parsed.protocol == "https" || parsed.protocol == "http") {
            "La dirección debe comenzar con https:// o http://."
        }

        val connection = (parsed.openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 12_000
            readTimeout = 15_000
            setRequestProperty("User-Agent", "YahveMusic/0.3 Android")
            setRequestProperty("Accept", "application/rss+xml, application/xml, text/xml, */*")
        }

        try {
            val code = connection.responseCode
            if (code !in 200..299) {
                throw IllegalStateException("El servidor respondió con HTTP $code.")
            }

            connection.inputStream.use { stream ->
                val parser = Xml.newPullParser().apply {
                    setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
                    setInput(stream, null)
                }

                var feedTitle = "Podcast"
                val episodes = mutableListOf<PodcastEpisode>()
                var insideItem = false
                var itemTitle = ""
                var itemDescription = ""
                var itemDate = ""
                var audioUrl = ""
                var currentTag = ""

                var event = parser.eventType
                while (event != XmlPullParser.END_DOCUMENT) {
                    when (event) {
                        XmlPullParser.START_TAG -> {
                            currentTag = parser.name.lowercase()
                            if (currentTag == "item") {
                                insideItem = true
                                itemTitle = ""
                                itemDescription = ""
                                itemDate = ""
                                audioUrl = ""
                            } else if (insideItem && currentTag == "enclosure") {
                                val candidate = parser.getAttributeValue(null, "url").orEmpty()
                                if (candidate.startsWith("https://") || candidate.startsWith("http://")) {
                                    audioUrl = candidate
                                }
                            } else if (insideItem && currentTag == "link" && audioUrl.isBlank()) {
                                val href = parser.getAttributeValue(null, "href")
                                val type = parser.getAttributeValue(null, "type").orEmpty()
                                val relation = parser.getAttributeValue(null, "rel").orEmpty()
                                val candidate = href ?: parser.nextText().trim()
                                val isAudioLink = type.startsWith("audio/") ||
                                    relation.equals("enclosure", ignoreCase = true)
                                if (isAudioLink && (candidate.startsWith("https://") || candidate.startsWith("http://"))) {
                                    audioUrl = candidate
                                }
                            }
                        }
                        XmlPullParser.TEXT -> {
                            val value = parser.text.orEmpty().trim()
                            if (value.isNotEmpty()) {
                                if (insideItem) {
                                    when (currentTag) {
                                        "title" -> if (itemTitle.isBlank()) itemTitle = value
                                        "description", "summary", "encoded" ->
                                            if (itemDescription.isBlank()) itemDescription = value
                                        "pubdate", "published", "updated" ->
                                            if (itemDate.isBlank()) itemDate = value
                                    }
                                } else if (currentTag == "title" && feedTitle == "Podcast") {
                                    feedTitle = value
                                }
                            }
                        }
                        XmlPullParser.END_TAG -> {
                            if (parser.name.equals("item", ignoreCase = true)) {
                                if (audioUrl.isNotBlank()) {
                                    episodes += PodcastEpisode(
                                        title = itemTitle.ifBlank { "Episodio sin título" },
                                        description = itemDescription,
                                        audioUrl = audioUrl,
                                        publishedAt = itemDate
                                    )
                                }
                                insideItem = false
                            }
                            currentTag = ""
                        }
                    }
                    event = parser.next()
                }

                PodcastFeed(feedTitle, episodes)
            }
        } finally {
            connection.disconnect()
        }
    }
}
