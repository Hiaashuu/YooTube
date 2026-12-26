package com.hiaashuu.yootube

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONArray
import org.json.JSONObject

data class Moment(val ms: Long, val note: String)

object Moments {
    private var prefs: SharedPreferences? = null
    var byVideo by mutableStateOf(emptyMap<String, List<Moment>>())
        private set

    fun init(context: Context) {
        StartupIo.loadPrefs("moments", context, "moments", { p -> momentsFromJson(p.getString("marks", null)) }) { p, loaded ->
            prefs = p
            byVideo = loaded
        }
    }

    fun marks(id: String?): List<Long> = if (GuestMode.active) emptyList() else id?.let { byVideo[it].orEmpty().map { m -> m.ms } }.orEmpty()

    fun add(id: String?, ms: Long, note: String) {
        if (GuestMode.active || id.isNullOrBlank() || ms < 0) return
        val list = byVideo[id].orEmpty().filterNot { it.ms == ms } + Moment(ms, note.trim())
        write(id to list.sortedBy { it.ms })
    }

    fun update(id: String?, oldMs: Long, newMs: Long, note: String) {
        if (GuestMode.active || id.isNullOrBlank() || newMs < 0) return
        val list = byVideo[id].orEmpty().filterNot { it.ms == oldMs || it.ms == newMs } + Moment(newMs, note.trim())
        write(id to list.sortedBy { it.ms })
    }

    fun remove(id: String?, ms: Long) {
        if (GuestMode.active || id.isNullOrBlank()) return
        write(id to byVideo[id].orEmpty().filterNot { it.ms == ms })
    }

    fun removeVideo(id: String?) {
        if (GuestMode.active || id.isNullOrBlank()) return
        write(id to emptyList())
    }

    fun clear() {
        if (GuestMode.active) return
        byVideo = emptyMap()
        prefs?.edit()?.putString("marks", "{}")?.apply()
    }

    private fun write(entry: Pair<String, List<Moment>>) {
        val next = byVideo.toMutableMap().apply {
            if (entry.second.isEmpty()) remove(entry.first) else put(entry.first, entry.second)
        }
        byVideo = next
        prefs?.edit()?.putString("marks", momentsToJson(next))?.apply()
    }
}

internal fun momentsToJson(byVideo: Map<String, List<Moment>>): String {
    val o = JSONObject()
    byVideo.toSortedMap().forEach { (id, list) ->
        val a = JSONArray()
        list.sortedBy { it.ms }.forEach { a.put(JSONObject().put("ms", it.ms).put("note", it.note)) }
        o.put(id, a)
    }
    return o.toString()
}

internal fun momentsFromJson(text: String?): Map<String, List<Moment>> {
    if (text.isNullOrBlank()) return emptyMap()
    return runCatching {
        val o = JSONObject(text)
        o.keys().asSequence().associate { id ->
            val a = o.getJSONArray(id)
            id to List(a.length()) { i ->
                val m = a.getJSONObject(i)
                Moment(m.getLong("ms").coerceAtLeast(0L), m.optString("note"))
            }.sortedBy { it.ms }
        }
    }.getOrDefault(emptyMap())
}

internal fun momentClock(ms: Long): String {
    val total = (ms.coerceAtLeast(0L)) / 1000L
    val h = total / 3600L
    val m = (total % 3600L) / 60L
    val s = total % 60L
    return if (h > 0) "%d:%02d:%02d".format(h, m, s) else "%d:%02d".format(m, s)
}

internal fun momentsExportText(
    byVideo: Map<String, List<Moment>>,
    titleOf: (String) -> String? = { null },
): String {
    val lines = ArrayList<String>()
    byVideo.toSortedMap().forEach { (id, list) ->
        if (list.isEmpty()) return@forEach
        val title = titleOf(id)?.takeIf { it.isNotBlank() } ?: id
        lines += "# $title"
        list.sortedBy { it.ms }.forEach { m ->
            val note = m.note.ifBlank { "(no note)" }
            val seconds = m.ms / 1000L
            lines += "- [${momentClock(m.ms)}] $note — https://youtu.be/$id?t=$seconds"
        }
        lines += ""
    }
    return lines.joinToString("\n").trim()
}

internal fun rememberedVideo(id: String): VideoItem? {
    RecentVideos.items.firstOrNull { it.id == id }?.let { return it }
    Downloads.entries[id]?.item?.let { return it }
    LocalPlaylists.lists.forEach { pl -> pl.videos.firstOrNull { it.id == id }?.let { return it } }
    return null
}
