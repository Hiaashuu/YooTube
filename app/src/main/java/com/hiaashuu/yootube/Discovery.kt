package com.hiaashuu.yootube

import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import org.json.JSONArray
import org.json.JSONObject
import java.util.Base64
import java.util.Locale

internal data class ExploreMixCursor(val query: String, val token: String)

internal data class ExploreMixToken(val context: String, val cursors: List<ExploreMixCursor>)

internal object ExploreMix {
    const val QUERIES_PER_PAGE = 3
    const val TOKEN_PREFIX = "nbtube-mix-v1."

    val TOPICS = listOf(
        "news",
        "documentary",
        "science",
        "technology",
        "cooking",
        "travel",
        "sports",
        "comedy",
        "education",
        "nature",
        "history",
        "art",
        "gaming",
        "cars",
        "fitness",
    )

    fun queriesFor(gl: String, round: Int): List<String> {
        val start = Math.floorMod(gl.hashCode() + round * QUERIES_PER_PAGE, TOPICS.size)
        return List(QUERIES_PER_PAGE) { i -> TOPICS[(start + i) % TOPICS.size] }
    }

    fun encodeToken(context: String, cursors: List<ExploreMixCursor>): String {
        val arr = JSONArray()
        cursors.forEach { c ->
            arr.put(JSONObject().put("q", c.query).put("t", c.token))
        }
        val json = JSONObject()
            .put("v", 1)
            .put("ctx", context)
            .put("c", arr)
            .toString()
        return TOKEN_PREFIX + Base64.getUrlEncoder().withoutPadding().encodeToString(json.toByteArray(Charsets.UTF_8))
    }

    fun decodeToken(token: String?): ExploreMixToken? {
        if (token.isNullOrBlank() || !token.startsWith(TOKEN_PREFIX)) return null
        return runCatching {
            val bytes = Base64.getUrlDecoder().decode(token.removePrefix(TOKEN_PREFIX))
            val json = JSONObject(String(bytes, Charsets.UTF_8))
            if (json.optInt("v") != 1) return null
            val ctx = json.optString("ctx").ifBlank { return null }
            val arr = json.optJSONArray("c") ?: return null
            val cursors = ArrayList<ExploreMixCursor>()
            for (i in 0 until arr.length()) {
                val o = arr.optJSONObject(i) ?: continue
                val query = o.optString("q").trim()
                val next = o.optString("t").trim()
                if (query.isNotEmpty() && next.isNotEmpty()) cursors += ExploreMixCursor(query, next)
            }
            if (cursors.isEmpty()) null else ExploreMixToken(ctx, cursors)
        }.getOrNull()
    }

    fun mixPages(pages: List<SearchPage>, skip: Set<String> = emptySet()): List<VideoItem> {
        val lists = pages.map { page ->
            page.hits.mapNotNull { (it as? SearchHit.Video)?.video }.filter { it.id !in skip }
        }
        val out = LinkedHashMap<String, VideoItem>()
        var index = 0
        while (true) {
            var any = false
            for (list in lists) {
                if (index < list.size) {
                    any = true
                    val v = list[index]
                    out.putIfAbsent(v.id, v)
                }
            }
            if (!any) break
            index++
        }
        return out.values.toList()
    }

    fun candidates(
        videos: List<VideoItem>,
        hidden: (VideoItem) -> Boolean = ::defaultHidden,
    ): List<VideoItem> {
        val unique = LinkedHashMap<String, VideoItem>()
        videos.forEach { if (it.id !in unique) unique[it.id] = it }
        return diverseDiscoveryOrder(unique.values.filterNot(hidden))
    }

    private fun defaultHidden(v: VideoItem): Boolean =
        SafeFeedFilter.isBlocked(v) || Dismissed.hides(v) || FeedFilters.blocksChannel(v) || FeedFilters.hides(v)
}

internal fun likelyMusic(v: VideoItem): Boolean {
    val channel = v.channel.trim()
    return channel.endsWith(" - Topic", ignoreCase = true) || channel.endsWith("VEVO", ignoreCase = true)
}

internal fun likelyShortClip(v: VideoItem): Boolean = v.short || v.durationSec in 1..60

internal fun diverseDiscoveryOrder(videos: List<VideoItem>): List<VideoItem> {
    if (videos.size <= 1) return videos
    val preferred = ArrayList<VideoItem>(videos.size)
    val deferred = ArrayList<VideoItem>()
    val seenChannels = HashSet<String>()
    for (v in videos) {
        val channel = (v.channelId() ?: v.channel.trim().lowercase(Locale.ROOT)).ifBlank { "" }
        val repeatedChannel = channel.isNotEmpty() && channel in seenChannels
        if (likelyMusic(v) || likelyShortClip(v) || repeatedChannel) {
            deferred += v
        } else {
            preferred += v
            if (channel.isNotEmpty()) seenChannels += channel
        }
    }
    return preferred + deferred
}

@Stable
internal class RelatedFeed(
    private val scope: CoroutineScope,
    private val loader: suspend (videoId: String, gl: String) -> List<VideoItem> = { id, gl -> InnerTube.related(id, gl) },
    private val errorText: (Throwable) -> String = { YouTube.friendlyError(it) },
) {
    var items by mutableStateOf<List<VideoItem>>(emptyList())
        private set
    var loading by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set

    private var job: Job? = null
    private var op = 0
    private var videoId: String? = null
    private var context: String? = null
    private var loaded = false

    fun load(id: String, force: Boolean = false) {
        val ctx = CountryPreference.contextKey
        if (!force && videoId == id && context == ctx && (loading || loaded)) return
        job?.cancel()
        val myOp = ++op
        videoId = id
        context = ctx
        loaded = false
        items = emptyList()
        error = null
        loading = true
        val gl = CountryPreference.resolvedGl
        job = scope.launch {
            val result = runCatching { loader(id, gl) }
            if (!isActive || myOp != op) return@launch
            if (CountryPreference.contextKey != ctx) {

                items = emptyList()
                loaded = false
                error = null
                loading = false
                context = null
                return@launch
            }
            result.onSuccess { list ->
                items = list
                loaded = true
                error = null
            }.onFailure {
                if (it is CancellationException) throw it
                error = errorText(it)
                AppLog.w("MyTube", "related failed for $id", it)
            }
            loading = false
        }
    }

    fun retry() {
        val id = videoId ?: return
        load(id, force = true)
    }

    fun reset() {
        op++
        job?.cancel()
        job = null
        videoId = null
        context = null
        loaded = false
        items = emptyList()
        loading = false
        error = null
    }
}
