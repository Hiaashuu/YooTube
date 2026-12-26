package com.hiaashuu.yootube

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONArray

object SearchHistory {
    private const val KEY = "queries"
    private const val MAX = 50
    private var prefs: SharedPreferences? = null

    var entries by mutableStateOf<List<String>>(emptyList())
        private set

    fun init(context: Context) {
        StartupIo.loadPrefs("search history", context, "search", { p ->
            val json = p.getString(KEY, null) ?: return@loadPrefs emptyList()
            runCatching {
                val array = JSONArray(json)
                List(array.length()) { array.getString(it) }
            }.getOrElse { emptyList() }
        }) { p, loaded ->
            prefs = p
            entries = loaded
        }
    }

    fun add(query: String) {
        val q = query.trim()
        if (q.isEmpty()) return
        save(listOf(q) + entries.filterNot { it.equals(q, ignoreCase = true) })
    }

    fun remove(query: String) = save(entries - query)

    fun clear() = save(emptyList())

    fun matching(query: String): List<String> {
        val q = query.trim()
        return if (q.isEmpty()) entries else entries.filter { it.contains(q, ignoreCase = true) }
    }

    private fun save(list: List<String>) {
        entries = list.take(MAX)
        prefs?.edit()?.putString(KEY, JSONArray(entries).toString())?.apply()
    }
}
