package com.hiaashuu.yootube

import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.schabi.newpipe.extractor.ServiceList

@Immutable
sealed interface SearchHit {
    val key: String

    @Immutable
    data class Video(val video: VideoItem) : SearchHit {
        override val key get() = "v-" + video.id
    }

    @Immutable

    data class Channel(val channel: ChannelRef, val handle: String?, val subscribers: Long) : SearchHit {
        override val key get() = "c-" + channel.id
    }

    @Immutable
    data class Playlist(val playlist: PlaylistRef, val channel: String?) : SearchHit {
        override val key get() = "p-" + playlist.id
    }
}

@Immutable
data class SearchPage(val hits: List<SearchHit>, val next: String?)

enum class SearchType(val code: Int, @StringRes val labelRes: Int) {
    All(0, R.string.search_type_all),
    Videos(1, R.string.search_type_videos),
    Channels(2, R.string.search_type_channels),
    Playlists(3, R.string.search_type_playlists),
}

enum class SearchDate(val code: Int, @StringRes val labelRes: Int) {
    Any(0, R.string.search_date_any),
    Today(2, R.string.search_date_today),
    Week(3, R.string.search_date_week),
    Month(4, R.string.search_date_month),
    Year(5, R.string.search_date_year),
}

enum class SearchLength(val code: Int, @StringRes val labelRes: Int) {
    Any(0, R.string.search_length_any),
    Short(4, R.string.search_length_short),
    Medium(5, R.string.search_length_medium),
    Long(2, R.string.search_length_long),
}

enum class SearchSort(val code: Int, @StringRes val labelRes: Int) {
    Relevance(0, R.string.search_sort_relevance),
    Popularity(3, R.string.search_sort_popularity),
}

@Immutable
data class SearchFilters(
    val type: SearchType = SearchType.All,
    val date: SearchDate = SearchDate.Any,
    val length: SearchLength = SearchLength.Any,
    val sort: SearchSort = SearchSort.Relevance,
) {

    val effective: SearchFilters
        get() = if (type == SearchType.Channels || type == SearchType.Playlists) copy(date = SearchDate.Any, length = SearchLength.Any, sort = SearchSort.Relevance) else this

    val refinements: Int get() = effective.let { f -> listOf(f.date != SearchDate.Any, f.length != SearchLength.Any, f.sort != SearchSort.Relevance).count { it } }

    fun params(): String? {
        val f = effective
        val inner = ArrayList<Byte>()
        if (f.date.code != 0) { inner += 0x08; inner += f.date.code.toByte() }
        if (f.type.code != 0) { inner += 0x10; inner += f.type.code.toByte() }
        if (f.length.code != 0) { inner += 0x18; inner += f.length.code.toByte() }
        val out = ArrayList<Byte>()
        if (f.sort.code != 0) { out += 0x08; out += f.sort.code.toByte() }
        if (inner.isNotEmpty()) { out += 0x12; out += inner.size.toByte(); out += inner }
        if (out.isEmpty()) return null
        return java.util.Base64.getEncoder().encodeToString(out.toByteArray())
    }
}

object SearchSuggestions {

    suspend fun forQuery(query: String): List<String> = withContext(Dispatchers.IO) {
        val q = query.trim()
        if (q.isEmpty()) return@withContext emptyList()
        ServiceList.YouTube.suggestionExtractor.suggestionList(q).map { it.trim() }.filter { it.isNotEmpty() }.distinct().take(MAX)
    }

    private const val MAX = 8
}
