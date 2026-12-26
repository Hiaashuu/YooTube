package com.hiaashuu.yootube

import androidx.annotation.StringRes
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.snapshotFlow
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import org.json.JSONArray
import org.json.JSONObject
import kotlinx.coroutines.Job
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

private const val DryLoadsMax = 3

@Stable
class FeedState(
    private val scope: CoroutineScope,

    private val prefetchTop: Int = 0,

    private val freshOnRefresh: Boolean = false,

    private val onFirstPage: (List<VideoItem>) -> Unit = {},

    private val contextKey: () -> String = { "" },
    private val loader: suspend (next: String?) -> FeedPage,
) {
    var videos by mutableStateOf<List<VideoItem>>(emptyList())
        private set
    var loading by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set

    var generation by mutableStateOf(0)
        private set

    var refreshing by mutableStateOf(false)
        private set

    var chips by mutableStateOf<List<FeedChip>>(emptyList())
        private set

    var shorts by mutableStateOf<List<VideoItem>>(emptyList())
        private set

    var fallback by mutableStateOf(false)
        private set

    var searchFallback by mutableStateOf(false)
        private set

    var chip by mutableStateOf<FeedChip?>(null)
        private set
    private var next: String? = null

    private var tokenContext: String? = null

    private var chipsContext: String? = null
    private var loaded = false

    private var landedAt = 0L

    private val shown = HashSet<String>()
    private var job: Job? = null

    private var op = 0
    val hasMore get() = next != null

    val nextToken get() = next

    val waiting get() = !loaded

    val fetched get() = landedAt != 0L

    val loadedEmpty get() = loaded && !loading && error == null && videos.isEmpty()

    fun ensureLoaded() { if (!loaded && !loading) refresh() }

    fun seed(items: List<VideoItem>) {
        if (videos.isNotEmpty() || items.isEmpty()) return
        videos = items
        loaded = true
    }

    fun removeLocally(id: String): Int {
        val i = videos.indexOfFirst { it.id == id }
        if (i >= 0) videos = videos.toMutableList().also { it.removeAt(i) }
        return i
    }

    fun putBack(index: Int, video: VideoItem) {
        if (videos.any { it.id == video.id }) return
        videos = videos.toMutableList().also { it.add(index.coerceIn(0, it.size), video) }
    }

    fun olderThan(ms: Long) = landedAt != 0L && android.os.SystemClock.elapsedRealtime() - landedAt > ms

    fun refresh() = load(fresh = true)

    fun selectChip(pick: FeedChip) {

        val staleToken = pick.token != null && !tokenMatchesContext(chipsContext, contextKey())
        if (staleToken) return
        chip = if (pick.token == null || pick.title == chip?.title) null else pick
        videos = emptyList(); next = null; tokenContext = null
        load(fresh = false)
    }

    private fun load(fresh: Boolean) {
        loaded = true
        loading = true
        loadingAll = false
        refreshing = videos.isNotEmpty()
        error = null
        job?.cancel()
        val myOp = ++op
        val pick = chip
        val ctx = contextKey()
        job = scope.launch {
            if (contextKey() != ctx) {

                if (myOp == op) { loading = false; refreshing = false }
                return@launch
            }
            val result = runCatching {
                when {
                    pick?.token != null -> loader(pick.token)
                    fresh && freshOnRefresh && shown.isNotEmpty() -> loadFresh(ctx)
                    else -> loader(null)
                }
            }
            if (!isActive || myOp != op) return@launch
            if (contextKey() != ctx) {

                loading = false; refreshing = false
                return@launch
            }
            result
                .onSuccess {
                    videos = it.videos; next = it.next
                    tokenContext = if (it.next != null) ctx else null
                    generation++
                    if (BuildConfig.DEBUG) AppLog.d(
                        "Discovery",
                        "feed first ctx=$ctx gen=$generation results=${it.videos.size} more=${it.next != null} fallback=${it.fallback}/${it.searchFallback}",
                    )
                    landedAt = android.os.SystemClock.elapsedRealtime()
                    if (pick == null) {
                        chips = it.chips
                        chipsContext = if (it.chips.isNotEmpty()) ctx else null
                        shorts = it.shorts
                        fallback = it.fallback
                        searchFallback = it.searchFallback
                        if (freshOnRefresh) it.videos.forEach { v -> shown += v.id }
                        onFirstPage(it.videos)
                    }
                    it.videos.take(prefetchTop).forEach { v -> StreamCache.prefetch(v.id) }
                }
                .onFailure { error = friendly(it) }
            loading = false
            refreshing = false
        }
    }

    fun loadMore() {
        val token = next ?: return
        if (loading || loadingAll) return
        val ctx = contextKey()
        if (!tokenMatchesContext(tokenContext, ctx)) {

            next = null; tokenContext = null
            return
        }
        loading = true
        error = null
        val myOp = ++op
        val pick = chip
        job = scope.launch {
            if (contextKey() != ctx) {
                if (myOp == op) { loading = false; next = null; tokenContext = null }
                return@launch
            }
            val result = runCatching { loader(token) }
            if (!isActive || myOp != op) return@launch
            if (contextKey() != ctx) {
                loading = false
                return@launch
            }
            result
                .onSuccess { page ->
                    val seen = videos.mapTo(HashSet()) { it.id }
                    val added = page.videos.filter { seen.add(it.id) }
                    videos = videos + added
                    if (freshOnRefresh && pick == null) added.forEach { v -> shown += v.id }
                    next = page.next
                    tokenContext = if (page.next != null) ctx else null
                    if (pick == null) {
                        fallback = fallback || page.fallback
                        searchFallback = searchFallback || page.searchFallback
                    }
                    if (BuildConfig.DEBUG) AppLog.d(
                        "Discovery",
                        "feed more ctx=$ctx gen=$generation added=${added.size} results=${videos.size} more=${page.next != null} fallback=${page.fallback}/${page.searchFallback}",
                    )
                }
                .onFailure { error = friendly(it) }
            loading = false
        }
    }

    var loadingAll by mutableStateOf(false)
        private set

    fun loadAll(onPage: ((List<VideoItem>) -> Unit)? = null) {
        if (next == null || loadingAll) return
        loadingAll = true
        error = null
        val previous = job
        job = scope.launch {
            var ownedOp = -1
            try {

                previous?.join()
                if (!isActive) return@launch
                ownedOp = ++op
                loading = true
                error = null
                while (isActive && ownedOp == op) {
                    val token = next ?: break
                    val ctx = contextKey()
                    if (!tokenMatchesContext(tokenContext, ctx)) { next = null; tokenContext = null; break }
                    val result = runCatching { loader(token) }
                    if (!isActive || ownedOp != op) return@launch
                    if (contextKey() != ctx) { next = null; tokenContext = null; break }
                    val page = result.getOrElse { error = friendly(it); break }
                    val seen = videos.mapTo(HashSet()) { it.id }
                    val added = page.videos.filter { seen.add(it.id) }
                    videos = videos + added
                    next = page.next
                    tokenContext = if (page.next != null) ctx else null
                    if (added.isNotEmpty()) onPage?.invoke(added)
                }
            } finally {

                if (ownedOp != -1 && ownedOp == op) {
                    loading = false
                    loadingAll = false
                }
            }
        }
    }

    private suspend fun loadFresh(ctx: String): FeedPage {
        if (contextKey() != ctx) throw kotlinx.coroutines.CancellationException("Country changed")
        val first = loader(null)
        val fresh = LinkedHashMap<String, VideoItem>()
        var token = first.next
        first.videos.filter { it.id !in shown }.forEach { fresh[it.id] = it }
        var pages = 1
        while (fresh.size < FRESH_TARGET && token != null && pages < FRESH_PAGES) {

            if (contextKey() != ctx) throw kotlinx.coroutines.CancellationException("Country changed")
            val page = loader(token)
            page.videos.filter { it.id !in shown }.forEach { fresh.putIfAbsent(it.id, it) }
            token = page.next
            pages++
        }
        if (fresh.isEmpty()) return first
        return FeedPage(fresh.values.toList(), token, first.chips, fallback = first.fallback, searchFallback = first.searchFallback)
    }

    fun reset() {
        op++
        job?.cancel()
        job = null
        shown.clear()
        videos = emptyList(); next = null; tokenContext = null; loaded = false; loading = false; loadingAll = false; refreshing = false; error = null
        chips = emptyList(); chip = null; chipsContext = null; landedAt = 0L; shorts = emptyList(); fallback = false; searchFallback = false
    }

    private companion object {
        const val FRESH_TARGET = 16
        const val FRESH_PAGES = 5
    }

    private fun friendly(t: Throwable) = when (t) {
        is NotSignedInException -> str(R.string.ui_signed_out_error)
        is YouTubeRefusedException -> t.localizedMessage
        else -> t.message?.takeIf { it.startsWith("YouTube") } ?: YouTube.friendlyError(t)
    }
}

internal fun homeCacheJson(videos: List<VideoItem>): String {
    val arr = JSONArray()
    videos.forEach { v ->
        arr.put(
            JSONObject()
                .put("id", v.id).put("title", v.title).put("channel", v.channel)
                .put("channelUrl", v.channelUrl ?: "").put("thumbnail", v.thumbnail ?: "").put("avatar", v.avatar ?: "")
                .put("durationSec", v.durationSec).put("views", v.views).put("uploaded", v.uploaded ?: ""),
        )
    }
    return arr.toString()
}

internal fun homeCacheFromJson(text: String?): List<VideoItem> {
    if (text.isNullOrBlank()) return emptyList()
    return runCatching {
        val arr = JSONArray(text)
        List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            VideoItem(
                id = o.getString("id"), title = o.optString("title"), channel = o.optString("channel"),
                channelUrl = o.optString("channelUrl").ifBlank { null },
                thumbnail = o.optString("thumbnail").ifBlank { null },
                avatar = o.optString("avatar").ifBlank { null },
                durationSec = o.optLong("durationSec"), views = o.optLong("views", -1),
                uploaded = o.optString("uploaded").ifBlank { null },
            )
        }
    }.getOrDefault(emptyList())
}

internal fun homeDiscoveryAllowed(signedIn: Boolean, guestMode: Boolean): Boolean = true

internal fun personalizationAllowed(signedIn: Boolean, guestMode: Boolean): Boolean = signedIn && !guestMode

enum class DiscoveryMode(val storageKey: String, @StringRes val labelRes: Int) {
    Explore("explore", R.string.home_mode_explore),
    ForYou("for_you", R.string.home_mode_for_you),
}

@Stable
class LibraryData internal constructor(
    private val scope: CoroutineScope,
    initialPrefs: SharedPreferences?,
    private val sources: Sources = Sources(),

    private val homeAllowed: () -> Boolean = { homeDiscoveryAllowed(Account.signedIn, GuestMode.active) },

    private val canPersonalize: () -> Boolean = { personalizationAllowed(Account.signedIn, GuestMode.active) },

    private val asyncCache: Boolean = false,
    private val prefsContext: Context? = null,
) {
    private var prefs: SharedPreferences? = initialPrefs

    constructor(scope: CoroutineScope, context: Context) : this(
        scope,
        null,
        homeAllowed = { Account.ready && homeDiscoveryAllowed(Account.signedIn, GuestMode.active) },
        canPersonalize = { Account.ready && personalizationAllowed(Account.signedIn, GuestMode.active) },
        asyncCache = true,
        prefsContext = context.applicationContext,
    )

    class Sources(
        val home: suspend (String?) -> FeedPage = { InnerTube.home(it) },
        val subscriptions: suspend (String?) -> FeedPage = { InnerTube.subscriptionsFeed(it) },
        val history: suspend (String?) -> FeedPage = { InnerTube.history(it) },
        val notifications: suspend (String?) -> FeedPage = { InnerTube.notifications(it) },
        val channels: suspend () -> List<ChannelRef> = { InnerTube.channels() },
        val playlists: suspend () -> List<PlaylistRef> = { InnerTube.playlists() },
        val playlist: (String) -> suspend (String?) -> FeedPage = { id -> { next -> InnerTube.playlist(id, next) } },

        val explore: suspend (String?) -> FeedPage = { InnerTube.explore(it) },

        val exploreSearch: suspend (String?) -> FeedPage = { InnerTube.exploreSearch(it) },
    )

    private var selectedDiscoveryMode by mutableStateOf(
        if (asyncCache) DiscoveryMode.Explore
        else DiscoveryMode.entries.firstOrNull { it.storageKey == prefs?.getString(KEY_HOME_MODE, null) } ?: DiscoveryMode.Explore,
    )
    val discoveryMode: DiscoveryMode get() = selectedDiscoveryMode
    val effectiveDiscoveryMode: DiscoveryMode get() = if (canPersonalize()) discoveryMode else DiscoveryMode.Explore

    private fun homeContext(): String = CountryPreference.contextKey + ";" + effectiveDiscoveryMode.storageKey

    private var homeUsesPublicContinuation = false

    private var homeUsesSearchFallback = false

    val home = FeedState(
        scope,
        prefetchTop = 0,
        freshOnRefresh = true,
        onFirstPage = { videos ->
            val context = homeContext()
            if (asyncCache) {
                StartupIo.write("home cache") {
                    val arr = homeCacheJson(videos)
                    prefs?.edit()?.putString(KEY_HOME, arr)?.putString(KEY_HOME_CONTEXT, context)?.apply()
                }
            } else {
                prefs?.edit()
                    ?.putString(KEY_HOME, homeCacheJson(videos))
                    ?.putString(KEY_HOME_CONTEXT, context)
                    ?.apply()
            }
        },
        contextKey = { homeContext() },
    ) { next ->
        val ctx = homeContext()
        if (effectiveDiscoveryMode == DiscoveryMode.Explore) {
            if (next != null && homeUsesSearchFallback) {
                sources.exploreSearch(next)
            } else {
                val page = sources.explore(next)

                if (next == null && homeContext() == ctx) homeUsesSearchFallback = page.searchFallback
                page
            }
        } else if (next != null && homeUsesPublicContinuation) {
            if (homeUsesSearchFallback) sources.exploreSearch(next) else sources.explore(next)
        } else {
            val page = sources.home(next)

            if (next == null && homeContext() == ctx) {
                homeUsesPublicContinuation = page.fallback
                homeUsesSearchFallback = page.searchFallback
            }
            page
        }
    }
    val subscriptions = FeedState(scope, prefetchTop = 0) { sources.subscriptions(it) }
    val history = FeedState(scope) { sources.history(it) }
    val notifications = FeedState(scope) { sources.notifications(it) }
    var channels by mutableStateOf(if (asyncCache) emptyList() else readChannels(prefs))
        private set

    private class CachedLibrary(
        val prefs: SharedPreferences,
        val mode: DiscoveryMode,
        val channels: List<ChannelRef>,
        val home: List<VideoItem>,
        val homeContext: String?,
    )

    init {
        if (asyncCache) {

            scope.launch {
                val loaded = withContext(Dispatchers.IO) {
                    val store = prefsContext?.getSharedPreferences(CHANNELS_PREFS, Context.MODE_PRIVATE) ?: return@withContext null
                    val savedMode = DiscoveryMode.entries.firstOrNull { it.storageKey == store.getString(KEY_HOME_MODE, null) }
                    CachedLibrary(
                        prefs = store,
                        mode = savedMode ?: DiscoveryMode.ForYou,
                        channels = readChannels(store),
                        home = homeCacheFromJson(store.getString(KEY_HOME, null)),
                        homeContext = store.getString(KEY_HOME_CONTEXT, null),
                    )
                } ?: return@launch
                this@LibraryData.prefs = loaded.prefs
                selectedDiscoveryMode = loaded.mode
                channels = loaded.channels
                if (loaded.home.isNotEmpty() && (loaded.homeContext == null || loaded.homeContext == homeContext())) {
                    home.seed(loaded.home)
                    if (homeAllowed() && !home.loading && !home.fetched) home.refresh()
                } else if (loaded.home.isNotEmpty()) {

                    loaded.prefs.edit().remove(KEY_HOME).remove(KEY_HOME_CONTEXT).apply()
                    if (homeAllowed() && !home.loading && !home.fetched) home.refresh()
                }
            }
        } else {

            val cached = homeCacheFromJson(prefs?.getString(KEY_HOME, null))
            val cachedContext = prefs?.getString(KEY_HOME_CONTEXT, null)
            if (cached.isNotEmpty() && (cachedContext == null || cachedContext == homeContext())) {
                home.seed(cached)
                if (homeAllowed()) home.refresh()
            } else if (cached.isNotEmpty()) {

                prefs?.edit()?.remove(KEY_HOME)?.remove(KEY_HOME_CONTEXT)?.apply()
                if (homeAllowed()) home.refresh()
            }
        }
    }
    var playlists by mutableStateOf<List<PlaylistRef>>(emptyList())
        private set
    private var playlistsLoadedAt = 0L
    private var channelsJob: Job? = null

    private var subscriptionsShown = false

    fun ensureChannels() {
        if (channelsJob != null) return
        channelsJob = scope.launch {
            runCatching { sources.channels() }
                .onSuccess { channels = it; writeChannels(it); PersonalFeed.syncSubscribedChannels(it) }
                .onFailure { channelsJob = null }
        }
    }

    fun loadPlaylists(force: Boolean = false) {
        val now = android.os.SystemClock.elapsedRealtime()
        if (!force && playlistsLoadedAt != 0L && now - playlistsLoadedAt < PLAYLISTS_STALE_MS) return
        playlistsLoadedAt = now
        scope.launch {
            runCatching { sources.playlists() }
                .onSuccess { playlists = it }
                .onFailure { playlistsLoadedAt = 0L }
        }
    }

    suspend fun warmUp() {
        withTimeoutOrNull(WARM_UP_WAIT_MS) { snapshotFlow { home.waiting || home.loading }.first { !it } }
        if (!Account.signedIn) return
        subscriptions.ensureLoaded()
        ensureChannels()
    }

    fun showSubscriptions() {
        val failedAhead = subscriptions.error != null && subscriptions.videos.isEmpty() && !subscriptions.loading
        if (!subscriptionsShown && (failedAhead || subscriptions.olderThan(STALE_AHEAD_MS))) subscriptions.refresh()
        else subscriptions.ensureLoaded()
        subscriptionsShown = true
        ensureChannels()
    }

    fun subscriptionsForHome() {
        if (subscriptions.loading) return
        if (subscriptions.olderThan(STALE_AHEAD_MS)) subscriptions.refresh() else subscriptions.ensureLoaded()
    }

    fun playlistFeed(id: String) =
        if (LocalPlaylists.isLocal(id)) FeedState(scope) { FeedPage(LocalPlaylists.videos(id), null) }
        else FeedState(scope) { sources.playlist(id)(it) }

    fun onCountryChanged() {
        homeUsesPublicContinuation = false
        homeUsesSearchFallback = false
        home.reset()
        prefs?.edit()?.remove(KEY_HOME)?.remove(KEY_HOME_CONTEXT)?.apply()
        if (homeAllowed()) home.refresh()
    }

    fun setDiscoveryMode(mode: DiscoveryMode) {
        if (mode == DiscoveryMode.ForYou && !canPersonalize()) return
        if (mode == discoveryMode) return
        selectedDiscoveryMode = mode
        homeUsesPublicContinuation = false
        homeUsesSearchFallback = false
        prefs?.edit()?.putString(KEY_HOME_MODE, mode.storageKey)?.apply()
        home.reset()
        prefs?.edit()?.remove(KEY_HOME)?.remove(KEY_HOME_CONTEXT)?.apply()
        if (homeAllowed()) home.refresh()
    }

    fun onSignedIn() {
        selectedDiscoveryMode = DiscoveryMode.ForYou
        homeUsesPublicContinuation = false
        homeUsesSearchFallback = false
        prefs?.edit()?.putString(KEY_HOME_MODE, DiscoveryMode.ForYou.storageKey)
            ?.remove(KEY_HOME)?.remove(KEY_HOME_CONTEXT)?.apply()
        home.reset()
        subscriptions.reset()
        history.reset()
        notifications.reset()
        channelsJob?.cancel(); channelsJob = null; subscriptionsShown = false
        channels = emptyList(); playlists = emptyList(); playlistsLoadedAt = 0L
        if (homeAllowed()) home.refresh()
        if (canPersonalize()) {
            subscriptions.ensureLoaded()
            ensureChannels()
            loadPlaylists(force = true)
        }
    }

    fun reset() {
        homeUsesPublicContinuation = false
        homeUsesSearchFallback = false
        home.reset(); subscriptions.reset(); history.reset(); notifications.reset()
        channelsJob?.cancel(); channelsJob = null; subscriptionsShown = false
        channels = emptyList(); playlists = emptyList(); playlistsLoadedAt = 0L
        prefs?.edit()?.remove(KEY_CHANNELS)?.remove(KEY_HOME)?.remove(KEY_HOME_CONTEXT)?.apply()
    }

    private fun readChannels(store: SharedPreferences? = prefs): List<ChannelRef> = runCatching {
        val raw = store?.getString(KEY_CHANNELS, null) ?: return emptyList()
        val arr = JSONArray(raw)
        List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            ChannelRef(o.getString("id"), o.optString("name"), o.optString("avatar").ifBlank { null })
        }
    }.getOrElse { store?.edit()?.remove(KEY_CHANNELS)?.apply(); emptyList() }

    private fun writeChannels(list: List<ChannelRef>) {
        fun serialize(): String {
            val arr = JSONArray()
            list.forEach { arr.put(JSONObject().put("id", it.id).put("name", it.name).put("avatar", it.avatar ?: "")) }
            return arr.toString()
        }
        if (asyncCache) StartupIo.write("channels") { prefs?.edit()?.putString(KEY_CHANNELS, serialize())?.apply() }
        else prefs?.edit()?.putString(KEY_CHANNELS, serialize())?.apply()
    }

    private companion object {
        const val CHANNELS_PREFS = "library"
        const val KEY_CHANNELS = "channels"
        const val KEY_HOME = "home"
        const val KEY_HOME_CONTEXT = "home_context"
        const val KEY_HOME_MODE = "home_mode"
        const val WARM_UP_WAIT_MS = 6_000L

        const val STALE_AHEAD_MS = 10 * 60_000L

        const val PLAYLISTS_STALE_MS = 5 * 60_000L
    }
}

@Composable
fun rememberScrollToTop(signal: Int, state: LazyListState = rememberLazyListState()): LazyListState {
    val initial = remember { signal }
    LaunchedEffect(signal) { if (signal != initial) state.animateScrollToItem(0) }
    return state
}

private val GridCardMin = 280.dp

@Composable
fun gridColumns(): Int {
    val window = LocalWindowLayout.current
    val width = LocalConfiguration.current.screenWidthDp.dp - if (window.wide) RailWidth else 0.dp

    return (width / if (window.tv) TvCardMin else GridCardMin).toInt().coerceIn(if (window.wide) 2 else 1, 4)
}

private val TvCardMin = 200.dp

fun LazyListScope.videoCards(
    videos: List<VideoItem>,
    columns: Int,
    onOpen: (VideoItem) -> Unit,

    extra: (@Composable (Modifier) -> Unit)? = null,

    firstFocus: FocusRequester? = null,

    onSwipeAway: ((VideoItem) -> Unit)? = null,
) {
    val videos = videos.filterNot(Dismissed::hides)
    fun Modifier.first(video: VideoItem) = if (firstFocus != null && video === videos.firstOrNull()) focusRequester(firstFocus) else this

    @Composable
    fun Card(video: VideoItem, modifier: Modifier) = SwipeVideo(
        video,
        modifier = modifier,
        inset = VideoCardInset,
        corner = VideoCardCorner,
        onSwipeLeft = onSwipeAway?.let { remove -> { remove(video) } },
    ) {
        VideoCard(video, onClick = { onOpen(video) }, modifier = Modifier.first(video))
    }
    if (columns <= 1) {
        items(videos, key = { it.id }, contentType = { "videoCard" }) { video ->
            Card(video, if (onSwipeAway != null) Modifier.animateItem() else Modifier)
        }
        return
    }
    val cells: List<Any> = if (extra != null && videos.isNotEmpty()) videos.take(1) + ExtraCell + videos.drop(1) else videos

    items(cells.chunked(columns), key = { row -> "row-" + (row.first() as VideoItem).id }, contentType = { "videoRow" }) { row ->
        Row(Modifier.fillMaxWidth().padding(horizontal = 5.dp)) {
            row.forEach { cell ->
                if (cell is VideoItem) Card(cell, Modifier.weight(1f))
                else extra?.invoke(Modifier.weight(1f))
            }
            repeat(columns - row.size) { Spacer(Modifier.weight(1f)) }
        }
    }
}

fun removeFromPlaylist(scope: CoroutineScope, feed: FeedState, playlist: PlaylistRef, video: VideoItem, player: PlayerState) {
    val at = feed.removeLocally(video.id)
    if (at < 0) return
    val name = if (playlist.id == "WL") str(R.string.ui_watch_later) else playlist.title
    if (LocalPlaylists.isLocal(playlist.id)) {
        LocalPlaylists.remove(playlist.id, video.id)
        val message = str(R.string.ui_removed_from, name)
        player.actionMessage = message
        player.actionUndo = message to {
            feed.putBack(at, video)
            LocalPlaylists.put(playlist.id, at, video)
        }
        return
    }
    val job = scope.launch {
        kotlinx.coroutines.delay(UndoWindowMs)
        runCatching { InnerTube.setInPlaylist(playlist.id, video.id, add = false) }
            .onSuccess { Account.contentChanged() }
            .onFailure {
                AppLog.w("MyTube", "remove ${video.id} from ${playlist.id}", it)
                feed.putBack(at, video)
                player.actionMessage = str(R.string.ui_remove_failed, name)
            }
    }
    val message = str(R.string.ui_removed_from, name)
    player.actionMessage = message
    player.actionUndo = message to { job.cancel(); feed.putBack(at, video) }
}

const val UndoWindowMs = 4_000L

private object ExtraCell

object Dismissed {
    private const val MAX_VIDEOS = 1_000
    private const val MAX_CHANNELS = 500
    private var prefs: SharedPreferences? = null
    private val videos = mutableStateMapOf<String, Unit>()
    private val channels = mutableStateMapOf<String, Unit>()

    fun init(context: Context) {
        StartupIo.loadPrefs("dismissed", context, "dismissed", { p ->
            p.getString("videos", null)?.split(',')?.filter { it.isNotBlank() }?.distinct().orEmpty() to
                p.getString("channels", null)?.split(',')?.filter { it.isNotBlank() }?.distinct().orEmpty()
        }) { p, (savedVideos, savedChannels) ->
            prefs = p
            savedVideos.forEach { if (it !in videos) videos[it] = Unit }
            savedChannels.forEach { if (it !in channels) channels[it] = Unit }
        }
    }

    private fun channelKey(video: VideoItem) = video.channelId() ?: video.channelUrl

    fun hides(video: VideoItem) = video.id in videos || (channelKey(video)?.let { it in channels } == true)

    fun hide(video: VideoItem, channel: Boolean) {
        if (channel) channelKey(video)?.let { channels[it] = Unit } else videos[video.id] = Unit
        if (videos.size > MAX_VIDEOS) videos.keys.take(videos.size - MAX_VIDEOS).forEach(videos::remove)
        if (channels.size > MAX_CHANNELS) channels.keys.take(channels.size - MAX_CHANNELS).forEach(channels::remove)
        save()
    }

    fun restore(video: VideoItem, channel: Boolean) {
        if (channel) channelKey(video)?.let(channels::remove) else videos.remove(video.id)
        save()
    }

    private fun save() {
        prefs?.edit()
            ?.putString("videos", videos.keys.joinToString(","))
            ?.putString("channels", channels.keys.joinToString(","))
            ?.apply()
    }
}

@Composable
fun FeedSkeleton(columns: Int = 1, cards: Int = 6) {
    val phase = rememberSkeletonPhase()
    Column(Modifier.fillMaxWidth()) {
        if (columns <= 1) {
            repeat(cards) { SkeletonCard(phase) }
        } else {
            repeat((cards + columns - 1) / columns) {
                Row(Modifier.fillMaxWidth().padding(horizontal = 5.dp)) {
                    repeat(columns) {
                        Box(Modifier.weight(1f)) { SkeletonCard(phase) }
                    }
                }
            }
        }
    }
}

@Composable
private fun SkeletonCard(phase: Float, modifier: Modifier = Modifier) {
    Column(
        modifier
            .padding(VideoCardInset)
            .fillMaxWidth(),
    ) {
        SkeletonBlock(Modifier.fillMaxWidth().aspectRatio(16f / 9f), RoundedCornerShape(VideoCardCorner), phase)
        Row(Modifier.padding(start = 12.dp, end = 12.dp, top = 12.dp, bottom = 8.dp)) {
            SkeletonBlock(Modifier.size(36.dp), CircleShape, phase)
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                SkeletonBlock(Modifier.fillMaxWidth(0.92f).height(14.dp), RoundedCornerShape(4.dp), phase)
                Spacer(Modifier.height(6.dp))
                SkeletonBlock(Modifier.fillMaxWidth(0.58f).height(14.dp), RoundedCornerShape(4.dp), phase)
                Spacer(Modifier.height(8.dp))
                SkeletonBlock(Modifier.fillMaxWidth(0.42f).height(11.dp), RoundedCornerShape(4.dp), phase)
            }
        }
    }
}

@Composable
fun FeedList(
    feed: FeedState,
    contentPadding: PaddingValues,
    onOpen: (VideoItem) -> Unit,
    header: LazyListScope.() -> Unit = {},
    scrollToTop: Int = 0,
    pullToRefresh: Boolean = true,

    indicatorTop: Dp = 0.dp,

    gridExtra: (@Composable (Modifier) -> Unit)? = null,

    onSwipeAway: ((VideoItem) -> Unit)? = null,

    videos: List<VideoItem> = feed.videos,

    scrollKey: Any? = null,

    state: LazyListState? = null,

    showLoader: Boolean = true,

    footer: LazyListScope.() -> Unit = {},

    filtered: Boolean = false,
    filteredEmpty: (@Composable (loadMore: (() -> Unit)?) -> Unit)? = null,
) {
    val c = MaterialTheme.colorScheme
    val list = rememberScrollToTop(scrollToTop, state ?: rememberLazyListState())

    val opened = remember(feed) { feed.generation to scrollKey }
    LaunchedEffect(feed.generation, scrollKey) {
        if (opened != feed.generation to scrollKey) list.scrollToItem(0)
    }
    val nearEnd by remember {
        derivedStateOf {
            val last = list.layoutInfo.visibleItemsInfo.lastOrNull()?.index ?: 0
            last >= list.layoutInfo.totalItemsCount - 4
        }
    }

    var dry by remember(feed, scrollKey) { mutableIntStateOf(0) }
    val shown = videos.size
    val shownNow by rememberUpdatedState(shown)
    var shownAtLoad by remember(feed) { mutableIntStateOf(-1) }

    var landed by remember(feed) { mutableIntStateOf(0) }
    LaunchedEffect(feed.loading) {
        if (feed.loading) { shownAtLoad = shownNow; return@LaunchedEffect }
        if (shownAtLoad < 0) return@LaunchedEffect
        if (feed.error == null) { dry = if (filtered && shownNow == shownAtLoad) dry + 1 else 0; landed++ }
        shownAtLoad = -1
    }

    LaunchedEffect(shown) { if (shown > 0) dry = 0 }
    LaunchedEffect(feed.generation, filtered) { dry = 0 }
    val paused = filtered && dry >= DryLoadsMax && feed.hasMore

    LaunchedEffect(nearEnd, feed.videos.size, shown, scrollKey, paused, landed) {
        if (nearEnd && feed.videos.isNotEmpty() && !paused && feed.error == null) feed.loadMore()
    }
    val loadOn = { dry = 0; feed.loadMore() }
    val columns = gridColumns()
    PullToRefresh(enabled = pullToRefresh, refreshing = feed.refreshing, onRefresh = feed::refresh, topPadding = indicatorTop) {
    LazyColumn(state = list, contentPadding = contentPadding) {
        header()
        videoCards(videos, columns, onOpen, extra = gridExtra, onSwipeAway = onSwipeAway)
        when {

            feed.error != null && videos.isEmpty() -> item {

                val openDownloads = LocalDownloadsOpener.current?.takeIf { Downloads.entries.values.any { it.ready } }
                EmptyState(
                    icon = Icons.Rounded.CloudOff,
                    title = stringResource(R.string.ui_feed_error_title),
                    body = feed.error.orEmpty(),
                    action = {
                        androidx.compose.foundation.layout.Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            PillButton(stringResource(R.string.ui_try_again), { feed.refresh() })
                            if (openDownloads != null) {
                                Spacer(Modifier.size(10.dp))
                                androidx.compose.material3.Text(
                                    stringResource(R.string.dl_open), color = c.primary, fontWeight = androidx.compose.ui.text.font.FontWeight.ExtraBold,
                                    fontSize = androidx.compose.ui.unit.TextUnit(14f, androidx.compose.ui.unit.TextUnitType.Sp),
                                    modifier = Modifier.pressable(onClick = openDownloads).padding(8.dp),
                                )
                            }
                        }
                    },
                )
            }

            showLoader && feed.error != null && !feed.loading -> item {
                Column(Modifier.fillMaxWidth().padding(20.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    androidx.compose.material3.Text(feed.error.orEmpty(), color = c.onSurfaceVariant, fontSize = androidx.compose.ui.unit.TextUnit(13f, androidx.compose.ui.unit.TextUnitType.Sp))
                    Spacer(Modifier.size(10.dp))

                    PillButton(stringResource(R.string.ui_try_again), { if (feed.hasMore) loadOn() else feed.refresh() })
                }
            }

            filtered && videos.isEmpty() && feed.videos.isNotEmpty() && !feed.loading && filteredEmpty != null && (paused || !feed.hasMore) -> item {
                filteredEmpty(loadOn.takeIf { feed.hasMore })
            }
            paused && !feed.loading -> item {
                Box(Modifier.fillMaxWidth().padding(20.dp), Alignment.Center) { PillButton(stringResource(R.string.feed_load_more), loadOn) }
            }

            showLoader && feed.loading && videos.isEmpty() -> item { FeedSkeleton(columns) }
            showLoader && (feed.loading || feed.hasMore) -> item {
                Box(Modifier.fillMaxWidth().padding(28.dp), Alignment.Center) {
                    CircularProgressIndicator(color = c.primary, strokeWidth = 4.dp, modifier = Modifier.size(32.dp))
                }
            }
        }
        footer()
    }
    }
}

@OptIn(androidx.compose.material3.ExperimentalMaterial3Api::class)
@Composable
fun PullToRefresh(enabled: Boolean, refreshing: Boolean, onRefresh: () -> Unit, topPadding: Dp = 0.dp, content: @Composable () -> Unit) {
    if (!enabled) { content(); return }
    val c = MaterialTheme.colorScheme
    val pull = androidx.compose.material3.pulltorefresh.rememberPullToRefreshState()
    androidx.compose.material3.pulltorefresh.PullToRefreshBox(
        isRefreshing = refreshing,
        onRefresh = onRefresh,
        state = pull,
        indicator = {
            androidx.compose.material3.pulltorefresh.PullToRefreshDefaults.Indicator(
                state = pull, isRefreshing = refreshing,
                containerColor = c.primaryContainer, color = c.onPrimaryContainer,
                modifier = Modifier.align(Alignment.TopCenter).padding(top = topPadding),
            )
        },
    ) { content() }
}
