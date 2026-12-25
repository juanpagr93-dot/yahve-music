package com.yahvemusic.app

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class MusicPlaylist(
    val id: String,
    val name: String,
    val episodes: List<PodcastEpisode>
)

class PlaylistsStore(context: Context) {
    private val prefs = context.getSharedPreferences("yahve_music_playlists", Context.MODE_PRIVATE)

    fun getAll(): List<MusicPlaylist> {
        val raw = prefs.getString("playlists", "[]") ?: "[]"
        val array = JSONArray(raw)
        return buildList {
            for (i in 0 until array.length()) {
                val item = array.optJSONObject(i) ?: continue
                val episodesJson = item.optJSONArray("episodes") ?: JSONArray()
                val episodes = buildList {
                    for (j in 0 until episodesJson.length()) {
                        val episode = episodesJson.optJSONObject(j) ?: continue
                        add(
                            PodcastEpisode(
                                title = episode.optString("title"),
                                description = episode.optString("description"),
                                publishedAt = episode.optString("publishedAt"),
                                audioUrl = episode.optString("audioUrl")
                            )
                        )
                    }
                }
                add(MusicPlaylist(item.optString("id"), item.optString("name"), episodes))
            }
        }
    }

    fun create(name: String): List<MusicPlaylist> {
        val cleanName = name.trim()
        if (cleanName.isBlank()) return getAll()
        val current = getAll()
        if (current.any { it.name.equals(cleanName, ignoreCase = true) }) return current
        return (current + MusicPlaylist(java.util.UUID.randomUUID().toString(), cleanName, emptyList())).also(::save)
    }

    fun addEpisodes(playlistId: String, episodes: List<PodcastEpisode>): List<MusicPlaylist> {
        val updated = getAll().map { playlist ->
            if (playlist.id != playlistId) playlist
            else playlist.copy(episodes = (playlist.episodes + episodes).distinctBy { it.audioUrl })
        }
        save(updated)
        return updated
    }

    fun delete(playlistId: String): List<MusicPlaylist> {
        return getAll().filterNot { it.id == playlistId }.also(::save)
    }

    private fun save(playlists: List<MusicPlaylist>) {
        val array = JSONArray()
        playlists.forEach { playlist ->
            val episodes = JSONArray()
            playlist.episodes.forEach { episode ->
                episodes.put(
                    JSONObject()
                        .put("title", episode.title)
                        .put("description", episode.description)
                        .put("publishedAt", episode.publishedAt)
                        .put("audioUrl", episode.audioUrl)
                )
            }
            array.put(
                JSONObject()
                    .put("id", playlist.id)
                    .put("name", playlist.name)
                    .put("episodes", episodes)
            )
        }
        prefs.edit().putString("playlists", array.toString()).apply()
    }
}
