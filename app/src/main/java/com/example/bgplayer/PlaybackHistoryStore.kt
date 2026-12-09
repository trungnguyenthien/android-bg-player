package com.example.bgplayer

import android.content.Context
import org.json.JSONArray
import org.json.JSONObject

data class HistoryEntry(
    val uriString: String,
    val title: String,
    val positionMs: Long,
    val durationMs: Long,
    val lastPlayedAt: Long
)

class PlaybackHistoryStore(context: Context) {

    private val prefs = context.getSharedPreferences("bg_player_history", Context.MODE_PRIVATE)

    fun getHistory(): List<HistoryEntry> {
        val raw = prefs.getString(KEY_HISTORY, null) ?: return emptyList()
        return runCatching {
            val array = JSONArray(raw)
            buildList {
                for (i in 0 until array.length()) {
                    val obj = array.getJSONObject(i)
                    add(
                        HistoryEntry(
                            uriString = obj.getString("uri"),
                            title = obj.getString("title"),
                            positionMs = obj.optLong("positionMs", 0L),
                            durationMs = obj.optLong("durationMs", 0L),
                            lastPlayedAt = obj.optLong("lastPlayedAt", 0L)
                        )
                    )
                }
            }.sortedByDescending { it.lastPlayedAt }
        }.getOrDefault(emptyList())
    }

    fun saveProgress(uriString: String, title: String, positionMs: Long, durationMs: Long) {
        if (uriString.isBlank()) return
        val current = getHistory().toMutableList()
        current.removeAll { it.uriString == uriString }
        current.add(
            0,
            HistoryEntry(
                uriString = uriString,
                title = title,
                positionMs = positionMs.coerceAtLeast(0L),
                durationMs = durationMs.coerceAtLeast(0L),
                lastPlayedAt = System.currentTimeMillis()
            )
        )
        val trimmed = current.take(MAX_ENTRIES)
        saveList(trimmed)
    }

    fun removeEntry(uriString: String) {
        val updated = getHistory().filterNot { it.uriString == uriString }
        saveList(updated)
    }

    fun clearHistory() {
        prefs.edit().remove(KEY_HISTORY).apply()
    }

    private fun saveList(entries: List<HistoryEntry>) {
        val array = JSONArray()
        entries.forEach { entry ->
            array.put(
                JSONObject().apply {
                    put("uri", entry.uriString)
                    put("title", entry.title)
                    put("positionMs", entry.positionMs)
                    put("durationMs", entry.durationMs)
                    put("lastPlayedAt", entry.lastPlayedAt)
                }
            )
        }
        prefs.edit().putString(KEY_HISTORY, array.toString()).apply()
    }

    companion object {
        private const val KEY_HISTORY = "history_entries"
        private const val MAX_ENTRIES = 50
    }
}
