package com.haider.tv.ui

import android.content.Context
import android.net.Uri
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.HttpURLConnection
import java.net.URL
import java.security.MessageDigest

data class MediaEntry(
    val id: String,
    val title: String,
    val url: String,
    val group: String,
    val isSeries: Boolean = false,
    val episodeLabel: String? = null
)

class HaiderPrefsStore(context: Context) {
    private val prefs = context.getSharedPreferences("haider_tv_25_prefs", Context.MODE_PRIVATE)

    fun isPinConfigured(): Boolean = prefs.getString("m3u_pin_hash", null) != null

    fun setPin(pin: String) {
        prefs.edit().putString("m3u_pin_hash", sha256(pin.trim())).apply()
    }

    fun verifyPin(pin: String): Boolean {
        val stored = prefs.getString("m3u_pin_hash", null) ?: return true
        return stored == sha256(pin.trim())
    }

    fun saveSession(userId: String, email: String) {
        prefs.edit()
            .putString("session_user_id", userId.trim())
            .putString("session_email", email.trim())
            .apply()
    }

    fun getSessionUserId(): String = prefs.getString("session_user_id", "INVITADO-25") ?: "INVITADO-25"
    fun getSessionEmail(): String = prefs.getString("session_email", "") ?: ""

    fun clearSession() {
        prefs.edit().remove("session_user_id").remove("session_email").apply()
    }

    fun saveM3uSources(sources: List<String>) {
        prefs.edit().putString("m3u_sources", sources.joinToString("\n")).apply()
    }

    fun loadM3uSources(): List<String> {
        val raw = prefs.getString("m3u_sources", "") ?: ""
        return raw.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.distinct().toList()
    }

    fun saveFavorites(ids: Set<String>) {
        prefs.edit().putStringSet("favorites_ids", ids).apply()
    }

    fun loadFavorites(): Set<String> = prefs.getStringSet("favorites_ids", emptySet()) ?: emptySet()

    fun saveHistory(items: List<String>) {
        prefs.edit().putString("history_json", items.joinToString("||")).apply()
    }

    fun loadHistory(): List<String> {
        val raw = prefs.getString("history_json", "") ?: ""
        if (raw.isBlank()) return emptyList()
        return raw.split("||").filter { it.isNotBlank() }
    }

    fun savePlaybackPrefs(
        aspectMode: String,
        audioLang: String,
        subtitlesEnabled: Boolean,
        subtitleLang: String,
        subtitleSize: String,
        subtitleStyle: String
    ) {
        prefs.edit()
            .putString("aspect_mode", aspectMode)
            .putString("audio_lang", audioLang)
            .putBoolean("subtitles_enabled", subtitlesEnabled)
            .putString("subtitle_lang", subtitleLang)
            .putString("subtitle_size", subtitleSize)
            .putString("subtitle_style", subtitleStyle)
            .apply()
    }

    fun getAspectMode(): String = prefs.getString("aspect_mode", "Pantalla completa") ?: "Pantalla completa"
    fun getAudioLang(): String = prefs.getString("audio_lang", "Español") ?: "Español"
    fun getSubtitlesEnabled(): Boolean = prefs.getBoolean("subtitles_enabled", true)
    fun getSubtitleLang(): String = prefs.getString("subtitle_lang", "Español") ?: "Español"
    fun getSubtitleSize(): String = prefs.getString("subtitle_size", "Normal") ?: "Normal"
    fun getSubtitleStyle(): String = prefs.getString("subtitle_style", "Aa") ?: "Aa"

    private fun sha256(input: String): String {
        val bytes = MessageDigest.getInstance("SHA-256").digest(input.toByteArray(Charsets.UTF_8))
        return bytes.joinToString("") { "%02x".format(it) }
    }
}

object M3uParser {
    fun fetchAndParse(source: String): List<MediaEntry> {
        val content = if (source.startsWith("http://", true) || source.startsWith("https://", true)) {
            downloadText(source)
        } else {
            source
        }
        return parseM3u(content)
    }

    private fun downloadText(urlString: String): String {
        val conn = (URL(urlString).openConnection() as HttpURLConnection).apply {
            connectTimeout = 12000
            readTimeout = 15000
            requestMethod = "GET"
            setRequestProperty("User-Agent", "HAIDER-TV-25-OFICIAL/25.0")
        }
        conn.inputStream.use { input ->
            BufferedReader(InputStreamReader(input)).use { reader ->
                return reader.readText()
            }
        }
    }

    fun parseM3u(raw: String): List<MediaEntry> {
        val lines = raw.lineSequence().map { it.trim() }.filter { it.isNotEmpty() }.toList()
        val result = mutableListOf<MediaEntry>()
        var pendingTitle = ""
        var pendingGroup = "General"

        for (line in lines) {
            if (line.startsWith("#EXTINF:", true)) {
                val groupMatch = Regex("""group-title="([^"]*)"""").find(line)
                pendingGroup = groupMatch?.groupValues?.get(1)?.ifBlank { "General" } ?: "General"
                pendingTitle = line.substringAfterLast(",", "Canal").trim()
            } else if (!line.startsWith("#")) {
                val safeTitle = pendingTitle.ifBlank { Uri.parse(line).lastPathSegment ?: "Stream" }
                val lowerGroup = pendingGroup.lowercase()
                val isSeries = lowerGroup.contains("serie") ||
                    lowerGroup.contains("película") ||
                    lowerGroup.contains("pelicula") ||
                    lowerGroup.contains("excursión") ||
                    lowerGroup.contains("excursion")
                val id = (pendingGroup + "|" + safeTitle + "|" + line).hashCode().toString()
                result.add(
                    MediaEntry(
                        id = id,
                        title = safeTitle,
                        url = line,
                        group = pendingGroup,
                        isSeries = isSeries,
                        episodeLabel = if (isSeries) "Desde el inicio" else null
                    )
                )
                pendingTitle = ""
                pendingGroup = "General"
            }
        }
        return result
    }
}
