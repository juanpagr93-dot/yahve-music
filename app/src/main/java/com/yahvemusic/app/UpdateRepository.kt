package com.yahvemusic.app

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.net.HttpURLConnection
import java.net.URL

data class AppRelease(val version: String, val apkUrl: String)

class UpdateRepository {
    suspend fun latestRelease(): AppRelease = withContext(Dispatchers.IO) {
        val connection = (URL("https://api.github.com/repos/juanpagr93-dot/yahve-music/releases/tags/android-latest")
            .openConnection() as HttpURLConnection).apply {
            requestMethod = "GET"
            connectTimeout = 10000
            readTimeout = 15000
            setRequestProperty("Accept", "application/vnd.github+json")
            setRequestProperty("User-Agent", "YahveMusic-Android")
        }
        try {
            val code = connection.responseCode
            if (code !in 200..299) throw IllegalStateException("No se pudo consultar el servidor de versiones (HTTP $code).")
            val json = JSONObject(connection.inputStream.bufferedReader().use { it.readText() })
            val body = json.optString("body")
            val version = Regex("versionName\\s*:\\s*([0-9]+(?:\\.[0-9]+){1,2})")
                .find(body)?.groupValues?.get(1)
                ?: throw IllegalStateException("La publicación todavía no contiene el número de versión. Intenta más tarde.")
            val assets = json.optJSONArray("assets") ?: throw IllegalStateException("La publicación no contiene archivos.")
            var apkUrl: String? = null
            for (i in 0 until assets.length()) {
                val asset = assets.optJSONObject(i) ?: continue
                if (asset.optString("name") == "app-debug.apk") {
                    apkUrl = asset.optString("browser_download_url")
                    break
                }
            }
            AppRelease(version, apkUrl?.takeIf { it.startsWith("https://") }
                ?: throw IllegalStateException("No se encontró el APK de Android."))
        } finally {
            connection.disconnect()
        }
    }
}
