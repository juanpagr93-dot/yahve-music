package com.yahvemusic.app

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

class FavoritesStore(context: Context) {
    private val preferences = context.getSharedPreferences("yahve_music_library", Context.MODE_PRIVATE)

    fun getAll(): List<PodcastEpisode> {
        val raw = preferences.getString("favorite_episodes", "[]") ?: "[]"
        return try {
            val array = JSONArray(raw)
            buildList {
                for (index in 0 until array.length()) {
                    val item = array.getJSONObject(index)
                    add(
                        PodcastEpisode(
                            title = item.optString("title"),
                            description = item.optString("description"),
                            audioUrl = item.optString("audioUrl"),
                            publishedAt = item.optString("publishedAt")
                        )
                    )
                }
            }
        } catch (_: Exception) {
            emptyList()
        }
    }

    fun contains(episode: PodcastEpisode): Boolean =
        getAll().any { it.audioUrl == episode.audioUrl }

    fun toggle(episode: PodcastEpisode): List<PodcastEpisode> {
        val current = getAll().toMutableList()
        val existingIndex = current.indexOfFirst { it.audioUrl == episode.audioUrl }
        if (existingIndex >= 0) current.removeAt(existingIndex) else current.add(episode)
        val array = JSONArray()
        current.forEach { favorite ->
            array.put(
                JSONObject()
                    .put("title", favorite.title)
                    .put("description", favorite.description)
                    .put("audioUrl", favorite.audioUrl)
                    .put("publishedAt", favorite.publishedAt)
            )
        }
        preferences.edit().putString("favorite_episodes", array.toString()).apply()
        return current
    }
}
