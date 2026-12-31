package com.hiaashuu.yootube

import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.focus.focusProperties
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.foundation.focusable
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onKeyEvent
import androidx.compose.ui.input.key.type
import android.view.HapticFeedbackConstants
import androidx.compose.ui.input.pointer.positionChange
import androidx.compose.foundation.layout.wrapContentWidth
import androidx.media3.exoplayer.SeekParameters
import android.content.Context
import android.graphics.Bitmap
import android.graphics.SurfaceTexture
import android.os.SystemClock
import android.view.Surface
import android.view.TextureView
import androidx.annotation.OptIn
import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.waitForUpOrCancellation
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.pager.VerticalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountCircle
import androidx.compose.material.icons.rounded.CloudOff
import androidx.compose.material.icons.rounded.PersonAdd
import androidx.compose.material.icons.rounded.NotificationsActive
import androidx.compose.material.icons.rounded.NotificationsNone
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.PersonRemove
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.LocalTextStyle
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.ui.draw.blur
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.geometry.RoundRect
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.FilterQuality
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.graphics.vector.addPathNodes
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.layout.positionInRoot
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.unit.toSize
import androidx.compose.ui.viewinterop.AndroidView
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.common.util.UnstableApi
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.ExoPlayer
import coil.compose.AsyncImage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt
import kotlin.math.abs
import androidx.compose.ui.graphics.drawscope.rotate
import kotlin.math.sin
import kotlin.math.cos
import kotlin.math.PI
import kotlin.random.Random
import kotlinx.coroutines.coroutineScope
import androidx.compose.ui.graphics.TransformOrigin
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.Animatable

internal val GlassHeight = 50.dp
private val BackWidth = 50.dp
private val GlassGap = 8.dp
private val PillWidth = 236.dp

private val PillInset = 6.dp

private val BackFrom = 62.dp

private val GlassTint = Color(0xFF252525).copy(alpha = 0.38f)

private val GlassTintBare = Color(0xFF252525).copy(alpha = 0.6f)
private val Ink = Color(0xFFFAFAFA)

const val ShortsEnterMs = 620
const val ShortsExitMs = 460
val ShortsExitEasing = CubicBezierEasing(0.33f, 1f, 0.68f, 1f)

private fun decel(t: Float): Float { val u = 1f - t; return 1f - u * u * u }

internal fun shortsTabDrop(p: Float, i: Int) = if (i == 0) 0f else decel(ramp(p, 0.04f * (i - 1), 0.24f + 0.04f * (i - 1)))
internal fun shortsHomeFade(p: Float) = ramp(p, 0f, 0.18f)

internal fun shortsBarFade(p: Float) = ramp(p, 0.04f, 0.4f)

private const val TAG = "MyTube"

private const val PoolSize = 4
private const val TickMs = 150L

private const val ShortBufferBytes = 20 * 1024 * 1024
private const val ShortBufferMs = 180_000

private const val PreviewMs = 5_000L

private const val LeadMs = 5_000L

private const val LinkFetches = 3

private const val LinksAhead = 5

private const val GlassSampleWidth = 40
private const val GlassBlurRadius = 2

object ShortsSetting {
    private const val KEY = "shorts_enabled"
    private var prefs: android.content.SharedPreferences? = null

    var enabled by mutableStateOf(true)
        private set

    fun init(context: Context) {
        prefs = context.getSharedPreferences("playback", Context.MODE_PRIVATE)
        enabled = prefs?.getBoolean(KEY, true) != false
    }

    fun set(context: Context, on: Boolean) {
        if (on == enabled) return
        enabled = on
        prefs?.edit()?.putBoolean(KEY, on)?.apply()
        if (!on) (context.applicationContext as MyTubeApplication).shorts.turnOff()
    }
}

class ShortsList(val items: List<VideoItem>, val start: Int, val next: String? = null, val more: (suspend (String) -> FeedPage)? = null)

internal enum class ShortsAccountAction { Like, Subscribe, Comment }

@androidx.annotation.StringRes
internal fun shortsSignInPromptFor(action: ShortsAccountAction, signedIn: Boolean): Int? {
    if (signedIn) return null
    return when (action) {
        ShortsAccountAction.Like -> R.string.shorts_sign_in_to_like
        ShortsAccountAction.Subscribe -> R.string.shorts_sign_in_to_subscribe
        ShortsAccountAction.Comment -> R.string.shorts_sign_in_to_comment
    }
}

private val ShortPromoTag = Regex(
    "(?:^|\\s)#(?:ad|ads|sponsored|paidpartnership|promotion|collab)\\b|\\b(?:paid\\s+promotion|includes\\s+paid\\s+promotion|sponsored\\s+by|in\\s+partnership\\s+with|brand\\s+partnership)\\b",
    RegexOption.IGNORE_CASE,
)
private val ShortAdBrands = Regex(
    "\\b(?:bigbasket|big\\s*basket|blinkit|zepto|swiggy|zomato|dream11|my11circle|winzo|meesho|nykaa|lenskart|cred|phonepe|paytm|groww|upstox|policybazaar|byju|unacademy|vedantu|flipkart|amazon)\\b",
    RegexOption.IGNORE_CASE,
)
private val ShortAdSignals = Regex(
    "\\b(?:use\\s+code|coupon|discount|sale|offer|download\\s+now|order\\s+now|shop\\s+now|install\\s+now|link\\s+in\\s+bio|flat\\s+\\d+%|\\boff\\b|sponsored|promo)\\b",
    RegexOption.IGNORE_CASE,
)

private fun isShortBrandAd(item: VideoItem, description: String?): Boolean {
    val combined = listOfNotNull(item.title, item.channel, description).joinToString(" ")
    if (ShortPromoTag.containsMatchIn(combined)) return true
    if (ShortAdBrands.containsMatchIn(item.channel)) return true
    if (ShortAdBrands.containsMatchIn(combined) && ShortAdSignals.containsMatchIn(combined)) return true
    return false
}

@Stable
class ShortsState(context: Context, internal val scope: CoroutineScope) {
    private val app = context.applicationContext

    private val viewed = HashSet<String>()
    private var bankJob: Job? = null

    private var bankClearJob: Job? = null
    private var bankingId: String? = null
    private val bankFailed = HashSet<String>()

    var mainBusy: () -> Boolean = { false }

    var items by mutableStateOf<List<VideoItem>>(emptyList())
        private set
    var loading by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set

    var feedVersion by mutableIntStateOf(0)
        private set
    private var next: String? = null

    private var tokenContext: String? = null
    private var pageJob: Job? = null
    private var moreFailedAt = 0L

    var index by mutableIntStateOf(0)
        private set
    val current: VideoItem? get() = items.getOrNull(index)

    val details = mutableStateMapOf<String, VideoDetails>()
    val failed = mutableStateMapOf<String, String>()
    private val detailJobs = HashMap<String, Job>()

    val aspects = mutableStateMapOf<String, Float>()

    val accountStates = mutableStateMapOf<String, VideoAccountState>()
    private val accountAsked = HashSet<String>()
    private val watched = HashSet<String>()

    var onMessage: (String) -> Unit = {}

    var signInPrompt by mutableStateOf<String?>(null)
        private set

    var onSignIn: () -> Unit = {}

    fun dismissSignInPrompt() { signInPrompt = null }
    fun confirmSignInPrompt() { signInPrompt = null; onSignIn() }
    fun requestCommentSignIn() { requireSignIn(ShortsAccountAction.Comment) }

    private fun requireSignIn(action: ShortsAccountAction): Boolean {
        val prompt = shortsSignInPromptFor(action, Account.signedIn && !GuestMode.active) ?: return true
        signInPrompt = str(prompt)
        return false
    }

    val comments = CommentsState(scope)
    var commentsOpen by mutableStateOf(false)

    var channelMenu by mutableStateOf(false)

    var covered by mutableStateOf(false)
    private var commentsFor: String? = null

    private val pool = ArrayList<ShortPlayer>()

    internal val assigned = mutableStateMapOf<Int, ShortPlayer>()
    var active by mutableStateOf(false)
        private set
    private var foreground = true
    var userPaused by mutableStateOf(false)
        private set
    var playing by mutableStateOf(false)
        private set
    var buffering by mutableStateOf(false)
        private set

    var progress by mutableFloatStateOf(0f)
        private set

    var scrub by mutableStateOf<Float?>(null)
        private set

    val durationMs: Long get() = assigned[index]?.exo?.duration?.takeIf { it > 0 } ?: 0L
    private var loop: Job? = null

    private var maxAhead = 2
    private val decoderFailures = HashMap<String, Int>()

    private var onScreenAt = 0L
    private var readyWhenShown = ""
    private var startLogged = false

    internal val glassFrames = mutableStateMapOf<Int, ImageBitmap>()

    internal val videoRects = mutableStateMapOf<Int, Rect>()

    internal var barTop = 0f
    internal var barBottom = 0f
    private val samples = HashMap<Int, Array<Bitmap?>>()
    private val flips = HashMap<Int, Int>()
    private val sampledAt = HashMap<Int, Long>()
    private var pixels = IntArray(0)
    private var spare = IntArray(0)

    private val countryListener: (String?) -> Unit = { onCountryChanged() }

    init {

        val context = CountryPreference.contextKey
        val bankContext = ShortsBank.nextContext
        val bankFits = bankContext == null || tokenMatchesContext(bankContext, context)
        if (bankFits) {
            val banked = ShortsBank.entries()
            if (banked.isNotEmpty()) {
                items = banked.map { it.item }
                banked.forEach { details[it.item.id] = it.details() }
                val savedNext = ShortsBank.next
                if (savedNext != null && (bankContext == null || tokenMatchesContext(bankContext, context))) {
                    next = savedNext
                    tokenContext = context
                }
                feedVersion++
            }
        } else {
            clearBank("country context changed")
        }
        CountryPreference.addListener(countryListener)

        scope.launch { delay(3_000); while (isActive) { if (ShortsSetting.enabled) fillBank(); delay(1_500) } }
    }

    fun turnOff() {
        if (active) return
        bankJob?.cancel()
        pageJob?.cancel()
        bankingId = null
        loading = false
        pendingFresh = false
        releasePlayers()
        items = emptyList()
        next = null
        tokenContext = null
        index = 0
        feedVersion++
        clearBank("Shorts turned off")
    }

    private fun ShortsBank.Entry.details() = VideoDetails(
        item = item, description = Description.Empty, likes = -1, subscribers = -1, related = emptyList(),
        playable = true, quality = null, qualities = emptyList(), aspect = aspect,
    )

    private class SavedFeed(val items: List<VideoItem>, val next: String?, val index: Int, val tokenContext: String?)
    private var saved: SavedFeed? = null
    private var listMore: (suspend (String) -> FeedPage)? = null

    val inList get() = saved != null

    fun openList(list: ShortsList) {
        if (list.items.isEmpty()) return
        if (saved == null) saved = SavedFeed(items, next, index, tokenContext)
        bankJob?.cancel()
        swapFeed(list.items, list.next, list.start.coerceIn(list.items.indices))
        listMore = list.more
    }

    fun closeList() {
        val back = saved ?: return
        saved = null
        listMore = null
        if (back.items.isEmpty()) {

            swapFeed(emptyList(), null, 0)
            tokenContext = null
            if (active) loadWhenBankClearDone(requireActive = true)
            return
        }
        tokenContext = back.tokenContext
        swapFeed(back.items, back.next, back.index)
    }

    private fun swapFeed(list: List<VideoItem>, token: String?, at: Int) {
        pageJob?.cancel()
        loading = false
        pool.forEach { it.exo.playWhenReady = false; it.free() }
        assigned.clear()
        glassFrames.clear()
        samples.clear()
        items = list
        next = token
        index = at
        error = null
        userPaused = false
        progress = 0f
        commentsOpen = false
        channelMenu = false
        feedVersion++
        if (active) { markShown(); tick() }
    }

    fun enter() {
        if (active) return
        active = true

        markShown()
        if (items.isEmpty() && !loading) loadWhenBankClearDone(requireActive = true)
        loop = scope.launch { while (isActive) { tick(); delay(TickMs) } }
    }

    fun leave() {
        if (!active) return
        active = false
        loop?.cancel()
        loop = null
        commentsOpen = false
        channelMenu = false
        covered = false
        playing = false
        buffering = false
        pool.forEach { it.exo.playWhenReady = false }

        val back = saved
        if (back != null) {
            saved = null
            listMore = null
            pageJob?.cancel()
            loading = false
            items = back.items
            next = back.next
            tokenContext = back.tokenContext
            index = back.index
            feedVersion++
            if (items.isEmpty()) loadWhenBankClearDone(requireActive = false)
        }

        else if (current?.id in viewed && index < items.lastIndex) {
            index++
            feedVersion++
        }
        val keep = assigned[index]?.takeIf { it.id == items.getOrNull(index)?.id && it.prepared }
        val going = pool.filter { it !== keep }
        pool.removeAll(going)
        assigned.clear()
        if (keep != null) assigned[index] = keep
        retired += going
        glassFrames.clear()
        samples.clear()
        retiring = scope.launch {
            delay(ShortsExitMs + 120L)
            while (retired.isNotEmpty()) {
                retired.removeAt(0).release()
                delay(32)
            }
        }
    }

    private val retired = ArrayList<ShortPlayer>()
    private var retiring: Job? = null

    private fun dropRetired() {
        retired.forEach { it.release() }
        retired.clear()
    }

    fun setForeground(value: Boolean) {
        foreground = value
        if (active) tick()

        else if (!value) releasePlayers()
    }

    private fun prewarm() {
        if (active || !foreground) return
        val id = items.getOrNull(index)?.id ?: return
        if (!ShortsBank.has(id) || id in viewed) return
        val held = assigned[index]
        if (held?.id == id) return
        val p = held ?: pool.firstOrNull { it.index == -1 } ?: ShortPlayer(app, this).also(pool::add)
        p.take(index, id)
        assigned[index] = p
        p.exo.playWhenReady = false
        prepare(p, "ready for the tab")
    }

    fun togglePause() {
        userPaused = !userPaused
        tick()
    }

    var pageRequest by mutableStateOf<Int?>(null)

    fun scrubTo(fraction: Float) {
        val exo = assigned[index]?.exo ?: return
        val f = fraction.coerceIn(0f, 1f)
        if (scrub == null) exo.setSeekParameters(SeekParameters.CLOSEST_SYNC)
        scrub = f
        progress = f
        exo.duration.takeIf { it > 0 }?.let { exo.seekTo((f * it).toLong()) }
        tick()
    }

    fun endScrub() {
        val f = scrub ?: return
        scrub = null
        assigned[index]?.exo?.let { exo ->
            exo.setSeekParameters(SeekParameters.EXACT)
            exo.duration.takeIf { it > 0 }?.let { exo.seekTo((f * it).toLong()) }
        }
        tick()
    }

    fun select(page: Int) {
        if (page == index) return
        assigned[index]?.exo?.let { it.playWhenReady = false; it.setSeekParameters(SeekParameters.EXACT); it.seekTo(0) }
        scrub = null
        index = page
        userPaused = false
        progress = 0f
        commentsOpen = false
        channelMenu = false
        val id = items.getOrNull(page)?.id
        if (id != null && failed.containsKey(id) && page + 1 < items.size) {
            pageRequest = page + 1
            return
        }
        markShown()
        tick()
    }

    internal fun skipFilteredPage(videoId: String) {
        val cur = items.getOrNull(index) ?: return
        if (cur.id == videoId && index + 1 < items.size) {
            pageRequest = index + 1
        }
    }

    private fun markShown() {

        current?.id?.let { id ->
            viewed.add(id)
            CommentFeed.prefetch(id)
        }
        onScreenAt = SystemClock.elapsedRealtime()
        startLogged = false
        val p = assigned[index]
        val id = items.getOrNull(index)?.id
        readyWhenShown = when {
            p?.firstFrame == true -> if (p.banked) "first frame ready, banked" else "first frame ready"
            p?.prepared == true -> if (p.banked) "loading, banked" else "loading"
            id != null && ShortsBank.has(id) -> "banked, not loading"
            id != null && details.containsKey(id) -> "links ready, not loading"
            else -> "nothing ready"
        }
    }

    internal fun onStartedPlaying(player: ShortPlayer) {
        if (startLogged || player.index != index) return
        startLogged = true
        AppLog.i(TAG, "shorts: ${player.id} playing ${SystemClock.elapsedRealtime() - onScreenAt} ms after coming on screen ($readyWhenShown)")
    }

    fun refresh() {
        pageJob?.cancel()
        loading = true
        error = null
        val ctx = CountryPreference.contextKey
        pageJob = scope.launch {
            runCatching { InnerTube.shorts() }
                .onSuccess { page ->
                    if (CountryPreference.contextKey != ctx) return@onSuccess
                    releasePlayers()
                    items = page.videos
                    next = page.next
                    tokenContext = if (next != null) ctx else null
                    index = 0
                    feedVersion++
                    ShortsBank.setNext(next)
                    if (page.videos.isEmpty()) error = str(R.string.shorts_none_offered)
                    page.videos.take(LinkFetches).forEach { want(it.id) }
                    if (active) markShown()
                }
                .onFailure {
                    if (it is CancellationException) throw it
                    if (CountryPreference.contextKey != ctx) return@onFailure
                    AppLog.w(TAG, "shorts: feed failed", it)

                    error = if (it is java.io.IOException && it.message?.startsWith("YouTube didn't") == true) str(R.string.shorts_none_offered) else YouTube.friendlyError(it)
                }
            if (CountryPreference.contextKey == ctx) loading = false
        }
    }

    private fun loadMore() {
        val token = next ?: return
        if (loading || SystemClock.elapsedRealtime() - moreFailedAt < 10_000) return

        val more = listMore
        val ctx = CountryPreference.contextKey
        if (more == null && !tokenMatchesContext(tokenContext, ctx)) {

            next = null; tokenContext = null; ShortsBank.setNext(null)
            return
        }
        loading = true
        pageJob = scope.launch {
            if (more == null && !tokenMatchesContext(tokenContext, ctx)) {

                loading = false; next = null; tokenContext = null; ShortsBank.setNext(null)
                return@launch
            }
            runCatching { more?.invoke(token) ?: InnerTube.shorts(token) }
                .onSuccess { page ->
                    if (more == null && CountryPreference.contextKey != ctx) return@onSuccess
                    val seen = items.mapTo(HashSet()) { it.id }
                    items = items + page.videos.filter { seen.add(it.id) }
                    next = page.next
                    if (more == null) {
                        tokenContext = if (next != null) ctx else null
                        ShortsBank.setNext(next)
                    }
                }
                .onFailure {
                    if (it is CancellationException) throw it
                    if (more == null && CountryPreference.contextKey != ctx) return@onFailure
                    AppLog.w(TAG, "shorts: next page failed", it)
                    moreFailedAt = SystemClock.elapsedRealtime()
                    onMessage(str(R.string.shorts_more_failed))

                    if (more == null && items.isNotEmpty()) { next = null; tokenContext = null; ShortsBank.setNext(null); pendingFresh = true }
                    else if (more == null) error = YouTube.friendlyError(it)
                }
            if (more != null || CountryPreference.contextKey == ctx) loading = false
        }
    }

    fun onCountryChanged() {
        val ctx = CountryPreference.contextKey
        clearBank("country changed")
        if (saved != null) {

            saved = SavedFeed(emptyList(), null, 0, null)
            return
        }
        pageJob?.cancel()
        bankJob?.cancel()
        bankingId = null
        loading = false
        pendingFresh = false
        releasePlayers()
        items = emptyList()
        next = null
        tokenContext = null
        index = 0
        error = null
        feedVersion++
        if (active) loadWhenBankClearDone(requireActive = true, ctx = ctx)
    }

    private fun clearBank(reason: String) {
        val previous = bankClearJob
        bankClearJob = scope.launch {
            previous?.join()
            withContext(Dispatchers.IO + kotlinx.coroutines.NonCancellable) { ShortsBank.clear(reason) }
        }
    }

    private fun loadWhenBankClearDone(requireActive: Boolean = true, ctx: String = CountryPreference.contextKey) {
        fun go() {
            if (CountryPreference.contextKey != ctx) return
            if (requireActive && !active) return
            if (saved == null && items.isEmpty() && !loading) refresh()
        }
        val pending = bankClearJob
        if (pending?.isActive == true) {
            bankClearJob = scope.launch {
                pending.join()
                go()
            }
        } else go()
    }

    private var pendingFresh = false

    private fun appendFresh() {
        if (loading) return
        pendingFresh = false
        loading = true
        val ctx = CountryPreference.contextKey
        pageJob = scope.launch {
            runCatching { InnerTube.shorts() }
                .onSuccess { page ->
                    if (CountryPreference.contextKey != ctx) return@onSuccess
                    val seen = items.mapTo(HashSet()) { it.id }
                    items = items + page.videos.filter { seen.add(it.id) }
                    next = page.next
                    tokenContext = if (next != null) ctx else null
                    ShortsBank.setNext(next)
                }
                .onFailure {
                    if (it is CancellationException) throw it
                    if (CountryPreference.contextKey != ctx) return@onFailure
                    AppLog.w(TAG, "shorts: fresh sequence failed", it)
                    onMessage(str(R.string.shorts_fresh_failed))
                    if (items.isEmpty()) error = YouTube.friendlyError(it)
                }
            if (CountryPreference.contextKey == ctx) loading = false
        }
    }

    private var ticking = false
    private var tickAgain = false

    private fun tick() {
        if (ticking) { tickAgain = true; return }
        ticking = true
        try {
            do { tickAgain = false; tickOnce() } while (tickAgain)
        } finally {
            ticking = false
        }
    }

    private fun tickOnce() {
        val list = items
        if (!active || list.isEmpty()) return
        val cur = index.coerceIn(0, list.lastIndex)

        val window = (cur - 1)..(cur + 2)
        pool.forEach { p -> if (p.index != -1 && p.index !in window) { assigned.remove(p.index); p.free() } }
        for (i in window) {
            if (i !in list.indices || assigned[i] != null) continue
            val p = pool.firstOrNull { it.index == -1 } ?: if (pool.size < PoolSize) ShortPlayer(app, this).also(pool::add) else break
            p.take(i, list[i].id)
            assigned[i] = p
        }

        val curId = list[cur].id
        (listOf(cur) + (cur + 1..cur + LinksAhead) + (cur - 1)).forEach { i -> list.getOrNull(i)?.let { want(it.id) } }

        val now = assigned[cur]
        if (now != null && !now.prepared) prepare(now, "on screen")
        now?.capMs = Long.MAX_VALUE
        pool.forEach { it.exo.playWhenReady = it === now && foreground && !userPaused && !covered && scrub == null }

        val started = now == null || failed.containsKey(curId) || !foreground ||
            now.exo.currentPosition >= 1_000 || (userPaused && now.firstFrame)
        val nowOk = started && (now == null || failed.containsKey(curId) || now.loaded || now.lead >= LeadMs)
        var allBefore = now == null || failed.containsKey(curId) || now.loaded
        var previewBefore = nowOk
        for (i in cur + 1..cur + maxAhead) {
            val p = assigned[i] ?: break
            val id = p.id ?: break
            if (failed.containsKey(id)) continue
            if (!started) break

            if (ShortsBank.has(id) || p.banked) {
                p.capMs = Long.MAX_VALUE
                if (!p.prepared) prepare(p, if (i == cur + 1) "next, banked" else "after next, banked")
                continue
            }
            if (!previewBefore) break
            p.capMs = if (allBefore) Long.MAX_VALUE else PreviewMs
            if (!p.prepared && !prepare(p, if (i == cur + 1) "next" else "after next")) break
            previewBefore = p.loaded || p.lead >= PreviewMs - 500
            allBefore = allBefore && p.loaded
        }

        bankMay = started && previewBefore && (now == null || now.banked || now.loaded || now.lead >= LeadMs)
        pool.forEach { it.noteLoaded() }
        if (cur >= list.size - 4) loadMore()

        playing = now?.exo?.isPlaying == true
        buffering = now != null && !failed.containsKey(curId) && (!now.prepared || now.exo.playbackState == Player.STATE_BUFFERING)
        val duration = now?.exo?.duration ?: 0L
        progress = scrub ?: if (now != null && duration > 0) (now.exo.currentPosition.toFloat() / duration).coerceIn(0f, 1f) else 0f

        (cur..cur + 2).forEach { i -> list.getOrNull(i)?.let { accountFor(it.id) } }
        if (playing) joinHistory(curId)
    }

    private fun prepare(p: ShortPlayer, why: String): Boolean {
        val id = p.id ?: return false
        val item = MediaItem.Builder().setMediaId(id).setUri(YouTube.watchUrl(id)).build()
        ShortsBank.get(id)?.let { e ->
            p.prepare(why, ShortsBank.mediaSource(e.video, e.audio, item), e.urls, banked = true)

            if (id in viewed) ShortsBank.forget(id)
            return true
        }
        if (!details.containsKey(id)) return false
        val info = StreamCache.get(id)
        val tracks = info?.let { ShortsBank.tracks(it) }
        if (tracks == null) {

            if (info == null) details.remove(id) else failed[id] = str(R.string.shorts_cant_play_now)
            return false
        }
        p.prepare(why, ShortsBank.mediaSource(tracks.first, tracks.second, item), listOf(tracks.first.url, tracks.second.url), banked = false)
        return true
    }

    private var bankMay = true

    private fun fillBank() {

        if (saved != null) return
        if (bankClearJob?.isActive == true) return
        val list = items
        if (list.isEmpty()) { if (!active && !loading && error == null) refresh(); return }
        if (pendingFresh) appendFresh()

        ShortsBank.entries().forEach { e ->
            val id = e.item.id
            if (id in viewed && pool.none { it.id == id && !it.prepared }) ShortsBank.forget(id)
        }
        val upcoming = list.drop(index).filter { it.id !in viewed && it.id !in bankFailed && !failed.containsKey(it.id) }.take(ShortsBank.Size)
        if (upcoming.size < ShortsBank.Size) loadMore()
        val busy = if (active) !bankMay else mainBusy()
        val running = bankJob?.isActive == true

        if (running && (bankingId in viewed || busy)) { bankJob?.cancel(); return }
        prewarm()
        if (running || busy || ShortsBank.size >= ShortsBank.Size) return
        val target = upcoming.firstOrNull { !ShortsBank.has(it.id) } ?: return
        bankingId = target.id
        bankJob = scope.launch {
            runCatching {
                val info = withContext(Dispatchers.IO) { BotCheck.withoutWaiting(target.id) { StreamCache.getOrLoad(target.id) } }
                val tracks = ShortsBank.tracks(info) ?: error("no playable streams")
                val d = details[target.id] ?: YouTube.details(target.id, wait = false).also { details[target.id] = it }
                ShortsBank.download(d.item, aspects[target.id] ?: d.aspect ?: (9f / 16f), tracks.first, tracks.second)
            }.onFailure {
                if (it is CancellationException) return@onFailure
                AppLog.w(TAG, "shorts bank: couldn't bank ${target.id}", it)
                bankFailed.add(target.id)
            }
            withContext(Dispatchers.IO + kotlinx.coroutines.NonCancellable) { ShortsBank.cleanup(inUseUrls()) }
        }
    }

    private fun inUseUrls(): Set<String> = pool.flatMapTo(HashSet()) { it.urls }

    private fun want(id: String) {
        if (details.containsKey(id) || failed.containsKey(id) || detailJobs[id]?.isActive == true) return
        if (detailJobs.values.count { it.isActive } >= LinkFetches) return
        val startedAt = SystemClock.elapsedRealtime()
        detailJobs[id] = scope.launch {
            runCatching { YouTube.details(id, wait = false) }
                .onSuccess {
                    if (SafeFeedFilter.isBlocked(it.item) || FeedFilters.hides(it.item) || isShortBrandAd(it.item, it.description.text)) {
                        AppLog.i(TAG, "shorts: filtered $id (SafeFeed / Ad)")
                        failed[id] = "Filtered by Safe feed"
                        skipFilteredPage(id)
                        return@onSuccess
                    }
                    AppLog.i(TAG, "shorts: links for $id in ${SystemClock.elapsedRealtime() - startedAt} ms")
                    details[id] = it
                    poke()
                }
                .onFailure {
                    if (it is CancellationException) throw it
                    AppLog.w(TAG, "shorts: details for $id", it)
                    failed[id] = YouTube.friendlyError(it)
                }
        }
    }

    internal fun poke() {
        if (active) tick()
    }

    internal fun onPlayerError(player: ShortPlayer, error: PlaybackException) {
        val id = player.id ?: return

        if (player.banked) {
            AppLog.w(TAG, "shorts bank: $id didn't play from the bank (${error.errorCodeName}); playing it live")
            ShortsBank.forget(id)
            if (StreamCache.get(id) == null) details.remove(id)
            player.unprepare()
            return
        }

        if (error.errorCode == PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS && player.retry()) {
            AppLog.i(TAG, "shorts: stream refused for $id; fetching fresh links")
            StreamCache.invalidate(id)
            details.remove(id)
            return
        }

        if (error.errorCode == PlaybackException.ERROR_CODE_DECODER_INIT_FAILED ||
            error.errorCode == PlaybackException.ERROR_CODE_DECODING_RESOURCES_RECLAIMED
        ) {
            val tries = (decoderFailures[id] ?: 0) + 1
            decoderFailures[id] = tries
            if (tries <= 3) {
                AppLog.w(TAG, "shorts: no video decoder free for $id; loading one short ahead from now on")
                maxAhead = 1
                player.unprepare()
                if (player.index == index) assigned[index - 1]?.unprepare()
                return
            }
        }
        AppLog.w(TAG, "shorts: playback error for $id (${error.errorCodeName})", error)
        failed[id] = str(R.string.shorts_cant_play_now)
    }

    private fun releasePlayers() {
        retiring?.cancel()
        dropRetired()
        pool.forEach { it.release() }
        pool.clear()
        assigned.clear()
        glassFrames.clear()
        samples.clear()
    }

    internal fun forgetPage(page: Int) {
        videoRects.remove(page)
        glassFrames.remove(page)
        samples.remove(page)
        sampledAt.remove(page)
    }

    private fun accountFor(id: String) {
        if (!Account.signedIn || GuestMode.active || !accountAsked.add(id)) return
        scope.launch {
            runCatching { InnerTube.videoState(id) }

                .onSuccess { got ->
                    val local = accountStates[id]
                    accountStates[id] = if (local == null) got
                    else got.copy(like = local.like, subscribed = local.subscribed ?: got.subscribed)
                }
                .onFailure { if (it !is CancellationException) { AppLog.w(TAG, "shorts: account state for $id", it); accountAsked.remove(id) } }
        }
    }

    private fun joinHistory(id: String) {
        if (!Account.signedIn || GuestMode.active || !watched.add(id)) return
        scope.launch(Dispatchers.IO) {
            runCatching { InnerTube.startWatch(id) }.onFailure { AppLog.w(TAG, "shorts: history for $id", it) }
        }
    }

    fun toggleLike() {
        val id = current?.id ?: return
        if (!requireSignIn(ShortsAccountAction.Like)) return

        val before = accountStates[id] ?: VideoAccountState(LikeStatus.None, subscribed = null, channelId = null)
        val next = if (before.like == LikeStatus.Like) LikeStatus.None else LikeStatus.Like
        val item = details[id]?.item ?: current
        accountStates[id] = before.copy(like = next)
        item?.let { PersonalFeed.recordLike(it, next == LikeStatus.Like) }
        scope.launch {
            runCatching { InnerTube.setLike(id, next) }
                .onFailure {
                    if (it is CancellationException) throw it
                    accountStates[id]?.let { s -> accountStates[id] = s.copy(like = before.like) }
                    item?.let { v -> PersonalFeed.recordLike(v, before.like == LikeStatus.Like) }
                    onMessage(str(R.string.shorts_like_failed))
                }
        }
    }

    fun likeFromTap(): Boolean {
        val id = current?.id ?: return false
        if (!requireSignIn(ShortsAccountAction.Like)) return false
        if (accountStates[id]?.like != LikeStatus.Like) toggleLike()
        return true
    }

    fun toggleSubscribe() {
        val id = current?.id ?: return
        if (!requireSignIn(ShortsAccountAction.Subscribe)) return
        val before = accountStates[id]
        val channelId = before?.channelId
            ?: details[id]?.item?.channelUrl?.substringAfter("/channel/", "")?.takeIf { it.startsWith("UC") }
            ?: return
        val channelName = details[id]?.item?.channel ?: current?.channel.orEmpty()
        val subscribe = before?.subscribed != true

        val touched = accountStates.filterValues { it.channelId == channelId }.keys + id
        val previous = touched.associateWith { accountStates[it] }
        val base = before ?: VideoAccountState(LikeStatus.None, subscribed = null, channelId = channelId)
        accountStates[id] = base.copy(subscribed = subscribe, channelId = channelId)
        PersonalFeed.recordSubscribe(channelId, channelName, subscribe)
        touched.forEach { k ->
            if (k != id) accountStates[k]?.let { accountStates[k] = it.copy(subscribed = subscribe, channelId = channelId) }
        }
        scope.launch {
            runCatching { InnerTube.setSubscribed(channelId, subscribe) }
                .onSuccess { if (!subscribe) Bells.forget(channelId) }
                .onFailure {
                    if (it is CancellationException) throw it
                    previous.forEach { (k, state) ->
                        if (state == null) accountStates.remove(k) else accountStates[k] = state
                    }
                    PersonalFeed.recordSubscribe(channelId, channelName, before?.subscribed == true)
                    onMessage(str(R.string.shorts_subscription_failed))
                }
        }
    }

    fun toggleChannelMenu() {
        channelMenu = !channelMenu
    }

    fun cover(value: Boolean) {
        if (covered == value) return
        covered = value
        if (value) channelMenu = false
        if (active) tick()
    }

    fun openComments() {
        val id = current?.id ?: return
        if (commentsFor != id) { comments.load(id); commentsFor = id }
        commentsOpen = true
    }

    internal fun onFrameDrawn(view: TextureView, page: Int) {
        if (view.width <= 0 || view.height <= 0) return
        val rect = videoRects[page] ?: return
        val underBar = rect.top < barBottom && rect.bottom > barTop
        if (!underBar && glassFrames.containsKey(page)) return
        val now = SystemClock.uptimeMillis()
        if (now - (sampledAt[page] ?: 0L) < 33) return
        sampledAt[page] = now
        val w = GlassSampleWidth
        val h = (w.toLong() * view.height / view.width).toInt().coerceIn(1, w * 4)

        val flip = 1 - (flips[page] ?: 0)
        flips[page] = flip
        val pair = samples.getOrPut(page) { arrayOfNulls(2) }
        val bitmap = pair[flip]?.takeIf { it.width == w && it.height == h }
            ?: Bitmap.createBitmap(w, h, Bitmap.Config.ARGB_8888).also { pair[flip] = it }
        view.getBitmap(bitmap) ?: return
        blur(bitmap)
        glassFrames[page] = bitmap.asImageBitmap()
    }

    private fun blur(bitmap: Bitmap) {
        val w = bitmap.width
        val h = bitmap.height
        if (pixels.size != w * h) { pixels = IntArray(w * h); spare = IntArray(w * h) }
        bitmap.getPixels(pixels, 0, w, 0, 0, w, h)
        repeat(3) {
            boxPass(pixels, spare, w, h, horizontal = true)
            boxPass(spare, pixels, w, h, horizontal = false)
        }
        bitmap.setPixels(pixels, 0, w, 0, 0, w, h)
    }

    private fun boxPass(src: IntArray, dst: IntArray, w: Int, h: Int, horizontal: Boolean) {
        val r = GlassBlurRadius
        val lines = if (horizontal) h else w
        val length = if (horizontal) w else h
        val n = 2 * r + 1
        for (line in 0 until lines) {
            for (i in 0 until length) {
                var red = 0; var green = 0; var blue = 0
                for (k in -r..r) {
                    val j = (i + k).coerceIn(0, length - 1)
                    val c = src[if (horizontal) line * w + j else j * w + line]
                    red += (c shr 16) and 0xFF; green += (c shr 8) and 0xFF; blue += c and 0xFF
                }
                dst[if (horizontal) line * w + i else i * w + line] =
                    (0xFF shl 24) or ((red / n) shl 16) or ((green / n) shl 8) or (blue / n)
            }
        }
    }
}

@OptIn(UnstableApi::class)
internal class ShortPlayer(context: Context, private val state: ShortsState) {
    val exo: ExoPlayer = ExoPlayer.Builder(context, SyncedRenderersFactory(context))
        .setMediaSourceFactory(YouTubeMediaSourceFactory(context))

        .setLoadControl(CappedLoadControl(capUs = { capMs.let { if (it == Long.MAX_VALUE) it else it * 1_000 } }))
        .setAudioAttributes(
            AudioAttributes.Builder().setUsage(C.USAGE_MEDIA).setContentType(C.AUDIO_CONTENT_TYPE_MOVIE).build(),
             true,
        )
        .build()
        .apply { repeatMode = Player.REPEAT_MODE_ONE }

    var index = -1
        private set
    var id: String? = null
        private set
    var prepared = false
        private set

    var firstFrame by mutableStateOf(false)
        private set
    private var surface: Surface? = null
    private var retried = false
    private var loadedNoted = false

    @Volatile
    var capMs = Long.MAX_VALUE

    private var sponsorSegments: List<SponsorBlock.Segment> = emptyList()
    private var sponsorJob: Job? = null

    val lead: Long get() = if (prepared) (exo.bufferedPosition - exo.currentPosition).coerceAtLeast(0) else 0

    init {
        exo.addListener(object : Player.Listener {
            override fun onRenderedFirstFrame() { firstFrame = true }
            override fun onIsPlayingChanged(isPlaying: Boolean) { if (isPlaying) state.onStartedPlaying(this@ShortPlayer) }
            override fun onIsLoadingChanged(isLoading: Boolean) = state.poke()
            override fun onPlaybackStateChanged(playbackState: Int) {
                if (playbackState == Player.STATE_BUFFERING && exo.currentPosition > 0 && index == state.index) {
                    AppLog.w("MyTube", "shorts: $id stalled at ${exo.currentPosition / 1000}s (${lead} ms loaded ahead)")
                }
                state.poke()
            }
            override fun onPositionDiscontinuity(
                oldPosition: Player.PositionInfo,
                newPosition: Player.PositionInfo,
                reason: Int,
            ) {
                if (reason == Player.DISCONTINUITY_REASON_AUTO_TRANSITION) {
                    val v = id ?: return
                    armSponsorSkips(v, sponsorSegments)
                }
            }
            override fun onVideoSizeChanged(videoSize: VideoSize) {
                val v = id ?: return
                if (videoSize.width > 0 && videoSize.height > 0) state.aspects[v] = videoSize.width * videoSize.pixelWidthHeightRatio / videoSize.height
            }
            override fun onPlayerError(error: PlaybackException) = state.onPlayerError(this@ShortPlayer, error)
        })

        exo.setVideoFrameMetadataListener { _, releaseTimeNs, _, _ -> AvSync.onFrameReleased(releaseTimeNs) }
    }

    private fun armSponsorSkips(videoId: String, segments: List<SponsorBlock.Segment>) {
        if (!SponsorBlock.enabled || id != videoId || segments.isEmpty()) return
        val itemIndex = exo.currentMediaItemIndex
        val mainLooper = android.os.Looper.getMainLooper()
        segments.forEach { segment ->
            if (segment.action == SponsorBlock.Action.Auto) {
                exo.createMessage { _, _ -> skipShortSegment(videoId, segment) }
                    .setLooper(mainLooper)
                    .setPosition(itemIndex, segment.startMs)
                    .send()
            }
        }
    }

    private fun skipShortSegment(videoId: String, segment: SponsorBlock.Segment) {
        if (!SponsorBlock.enabled || segment.action != SponsorBlock.Action.Auto) return
        if (id != videoId || !prepared) return
        if (exo.currentPosition > segment.endMs - 300) return
        AppLog.i("MyTube", "SponsorBlock (shorts): skipping ${segment.category.key} ${segment.startMs}-${segment.endMs} in $videoId")
        val dur = exo.duration
        val target = if (dur != C.TIME_UNSET && segment.endMs >= dur - 250) 0L else segment.endMs
        exo.seekTo(target)
        SponsorBlock.recordSaved(segment.lengthMs)
        SponsorBlock.lastSkip = SponsorBlock.Skip(videoId, segment)
    }

    fun take(page: Int, videoId: String) {
        sponsorJob?.cancel()
        sponsorJob = null
        sponsorSegments = emptyList()
        exo.stop()
        exo.clearMediaItems()
        index = page
        id = videoId
        prepared = false
        firstFrame = false
        retried = false
        loadedNoted = false
        capMs = PreviewMs
        urls = emptyList()
        banked = false
    }

    fun free() {
        take(-1, "")
        id = null
    }

    var urls: List<String> = emptyList()
        private set

    var banked = false
        private set

    fun prepare(why: String, source: androidx.media3.exoplayer.source.MediaSource, streamUrls: List<String>, banked: Boolean) {
        val v = id ?: return
        AppLog.i("MyTube", "shorts: loading $v ($why)")
        prepared = true
        urls = streamUrls
        this.banked = banked
        exo.setMediaSource(source)
        exo.prepare()
        sponsorJob?.cancel()
        sponsorSegments = emptyList()
        if (SponsorBlock.enabled && v.isNotBlank()) {
            sponsorJob = state.scope.launch(Dispatchers.IO) {
                val segments = SponsorBlock.fetch(v)
                withContext(Dispatchers.Main) {
                    if (id == v && prepared) {
                        sponsorSegments = segments
                        SponsorBlock.forUi[v] = segments
                        val dur = exo.duration
                        val adMs = segments.filter {
                            it.action == SponsorBlock.Action.Auto &&
                                (it.category == SponsorBlock.Category.Sponsor || it.category == SponsorBlock.Category.SelfPromo)
                        }.sumOf { it.lengthMs }
                        if (dur != C.TIME_UNSET && dur > 0L && adMs >= (dur * 0.75f).toLong()) {
                            AppLog.i(TAG, "SponsorBlock (shorts): skipping full ad Short $v")
                            SponsorBlock.recordSaved(adMs)
                            state.skipFilteredPage(v)
                        } else {
                            armSponsorSkips(v, segments)
                        }
                    }
                }
            }
        }
    }

    fun retry(): Boolean {
        if (retried) return false
        retried = true
        unprepare()
        return true
    }

    fun unprepare() {
        sponsorJob?.cancel()
        sponsorJob = null
        sponsorSegments = emptyList()
        exo.stop()
        prepared = false
        banked = false
        firstFrame = false
        loadedNoted = false
    }

    val loaded: Boolean
        get() {
            val duration = exo.duration
            if (!prepared || duration == C.TIME_UNSET || duration <= 0) return false
            val buffered = exo.bufferedPosition
            return buffered >= duration - 300 || (!exo.isLoading && buffered - exo.currentPosition >= 30_000)
        }

    fun noteLoaded() {
        if (loadedNoted || !loaded) return
        loadedNoted = true
        AppLog.i("MyTube", "shorts: $id loaded (${exo.bufferedPosition / 1000}s of ${exo.duration / 1000}s)")
    }

    fun attach(s: Surface) {
        if (surface === s) return
        surface = s
        firstFrame = false
        exo.setVideoSurface(s)
    }

    fun detach(s: Surface) {
        if (surface !== s) return
        exo.clearVideoSurface(s)
        surface = null
        firstFrame = false
    }

    fun release() = exo.release()
}

@OptIn(UnstableApi::class)
private class CappedLoadControl(
    private val capUs: () -> Long,
    private val inner: DefaultLoadControl = DefaultLoadControl.Builder()
        .setBufferDurationsMs(ShortBufferMs, ShortBufferMs, 500, 1_000)
        .setTargetBufferBytes(ShortBufferBytes)
        .build(),
) : androidx.media3.exoplayer.LoadControl {
    override fun onPrepared(playerId: androidx.media3.exoplayer.analytics.PlayerId) = inner.onPrepared(playerId)
    override fun onTracksSelected(
        parameters: androidx.media3.exoplayer.LoadControl.Parameters,
        trackGroups: androidx.media3.exoplayer.source.TrackGroupArray,
        trackSelections: Array<out androidx.media3.exoplayer.trackselection.ExoTrackSelection?>,
    ) = inner.onTracksSelected(parameters, trackGroups, trackSelections)
    override fun onStopped(playerId: androidx.media3.exoplayer.analytics.PlayerId) = inner.onStopped(playerId)
    override fun onReleased(playerId: androidx.media3.exoplayer.analytics.PlayerId) = inner.onReleased(playerId)
    override fun getAllocator(playerId: androidx.media3.exoplayer.analytics.PlayerId) = inner.getAllocator(playerId)
    override fun getBackBufferDurationUs(playerId: androidx.media3.exoplayer.analytics.PlayerId) = inner.getBackBufferDurationUs(playerId)
    override fun retainBackBufferFromKeyframe(playerId: androidx.media3.exoplayer.analytics.PlayerId) = inner.retainBackBufferFromKeyframe(playerId)
    override fun shouldStartPlayback(parameters: androidx.media3.exoplayer.LoadControl.Parameters) = inner.shouldStartPlayback(parameters)
    override fun shouldContinuePreloading(
        playerId: androidx.media3.exoplayer.analytics.PlayerId,
        timeline: androidx.media3.common.Timeline,
        mediaPeriodId: androidx.media3.exoplayer.source.MediaSource.MediaPeriodId,
        bufferedDurationUs: Long,
    ) = inner.shouldContinuePreloading(playerId, timeline, mediaPeriodId, bufferedDurationUs)

    override fun shouldContinueLoading(parameters: androidx.media3.exoplayer.LoadControl.Parameters): Boolean {
        if (parameters.bufferedDurationUs >= capUs()) return false
        return inner.shouldContinueLoading(parameters)
    }
}

@Composable
fun ShortsScreen(
    shorts: ShortsState,
    progress: () -> Float,
    overlayBottom: Dp,
    shortFocus: FocusRequester = remember { FocusRequester() },
    barFocus: FocusRequester? = null,
) {

    val tv = LocalWindowLayout.current.tv
    LaunchedEffect(tv) { if (tv) shortFocus.focusWhenReady() }
    Box(
        Modifier
            .fillMaxSize()
            .background(Color.Black)
            .then(
                if (!tv) Modifier else Modifier
                    .onKeyEvent { event ->
                        val down = event.type == KeyEventType.KeyDown
                        when (event.key) {
                            Key.DirectionUp, Key.DirectionDown -> {
                                if (down && !shorts.commentsOpen) shorts.pageRequest = shorts.index + if (event.key == Key.DirectionUp) -1 else 1
                                true
                            }
                            Key.DirectionCenter, Key.Enter, Key.NumPadEnter -> {
                                if (down && event.nativeKeyEvent.repeatCount == 0) shorts.togglePause()
                                true
                            }
                            else -> false
                        }
                    }
                    .focusRequester(shortFocus)
                    .focusProperties { if (barFocus != null) right = barFocus }
                    .focusable(),
            ),
    ) {
        Box(
            Modifier
                .fillMaxSize()

                .graphicsLayer {
                    val s = lerpF(1.07f, 1f, decel(ramp(progress(), 0f, 0.8f)))
                    scaleX = s
                    scaleY = s
                },
        ) {
            when {
                shorts.items.isNotEmpty() -> key(shorts.feedVersion) { ShortsPager(shorts, overlayBottom, progress) }
                shorts.error != null && !shorts.loading -> ShortsProblem(shorts.error.orEmpty(), onRetry = shorts::refresh)
                else -> GoogleExpressiveLoadingIndicator(size = 44.dp, contained = false, color = Ink, modifier = Modifier.align(Alignment.Center))
            }
        }
        if (shorts.commentsOpen) {

            androidx.compose.runtime.CompositionLocalProvider(LocalLinkOpener provides null) {
            BoxWithConstraints(Modifier.fillMaxSize()) {

                val height = maxHeight
                val margin = shortsMargin(LocalWindowLayout.current, maxWidth, height)
                if (margin == null) CommentsPanel(shorts.comments, partialTop = height * 0.42f, onClose = { shorts.commentsOpen = false }, onSignIn = shorts::requestCommentSignIn, signedIn = Account.signedIn && !GuestMode.active)
                else Box(Modifier.padding(start = margin.first).width(margin.second).padding(horizontal = 12.dp)) {
                    CommentsPanel(shorts.comments, partialTop = height * 0.1f, onClose = { shorts.commentsOpen = false }, onSignIn = shorts::requestCommentSignIn, signedIn = Account.signedIn && !GuestMode.active)
                }
            }
            }
        }
        shorts.signInPrompt?.let { message ->
            AlertDialog(
                onDismissRequest = shorts::dismissSignInPrompt,
                containerColor = MaterialTheme.colorScheme.surfaceContainerHigh,
                titleContentColor = MaterialTheme.colorScheme.onSurface,
                textContentColor = MaterialTheme.colorScheme.onSurfaceVariant,
                title = { Text(stringResource(R.string.shorts_sign_in_title), fontWeight = FontWeight.ExtraBold) },
                text = { Text(message, fontSize = 14.sp, lineHeight = 20.sp) },
                confirmButton = {
                    TextButton(onClick = shorts::confirmSignInPrompt) {
                        Text(stringResource(R.string.ui_sign_in_with_google), fontWeight = FontWeight.Bold)
                    }
                },
                dismissButton = {
                    TextButton(onClick = shorts::dismissSignInPrompt) {
                        Text(stringResource(R.string.ui_cancel))
                    }
                },
            )
        }
    }
}

@Composable
fun ShortsHomeCard(shorts: ShortsState, onOpen: () -> Unit, modifier: Modifier = Modifier) {
    val c = MaterialTheme.colorScheme
    val next = shorts.items.drop(shorts.index).take(3)
    if (next.isEmpty()) return
    Column(
        modifier
            .padding(horizontal = 6.dp, vertical = 7.dp)
            .fillMaxWidth()
            .pressable(pressedScale = 0.97f, onClick = onOpen)
            .clip(RoundedCornerShape(28.dp))
            .background(c.surfaceContainerLow)
            .padding(5.dp),
    ) {
        Row(Modifier.fillMaxWidth().aspectRatio(16f / 9f), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            next.forEachIndexed { i, short ->
                val corners = RoundedCornerShape(
                    topStart = if (i == 0) 23.dp else 8.dp, bottomStart = if (i == 0) 23.dp else 8.dp,
                    topEnd = if (i == next.lastIndex) 23.dp else 8.dp, bottomEnd = if (i == next.lastIndex) 23.dp else 8.dp,
                )
                AsyncImage(
                    model = short.thumbnail, contentDescription = null, contentScale = ContentScale.Crop,
                    modifier = Modifier.weight(1f).fillMaxHeight().clip(corners).background(c.surfaceContainerHigh),
                )
            }
        }
        Row(Modifier.padding(start = 8.dp, end = 6.dp, top = 12.dp, bottom = 10.dp), verticalAlignment = Alignment.CenterVertically) {
            Box(Modifier.size(40.dp).clip(CircleShape).background(c.primary), contentAlignment = Alignment.Center) {
                Icon(Tab.Shorts.selectedIcon, null, tint = c.onPrimary, modifier = Modifier.size(22.dp))
            }
            Spacer(Modifier.width(12.dp))
            Column(Modifier.weight(1f)) {
                Text(stringResource(R.string.app_tab_shorts), fontWeight = FontWeight.Bold, fontSize = 16.sp, lineHeight = 20.sp)
                Spacer(Modifier.height(4.dp))
                Text(
                    next.map { it.channel }.filter { it.isNotBlank() }.distinct().joinDots(),
                    color = c.onSurfaceVariant, fontSize = 13.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

internal fun shortsMargin(window: WindowLayout, width: Dp, height: Dp): Pair<Dp, Dp>? {
    if (!window.wide) return null
    val video = minOf(width, height * (9f / 16f))
    val start = if (window.foldX != null) video else (width + video) / 2
    return start to (width - start)
}

@Composable
private fun ShortsPager(shorts: ShortsState, overlayBottom: Dp, barProgress: () -> Float) {
    val pager = rememberPagerState(initialPage = shorts.index.coerceIn(0, (shorts.items.size - 1).coerceAtLeast(0))) { shorts.items.size }
    LaunchedEffect(pager) { snapshotFlow { pager.settledPage }.collect { shorts.select(it) } }
    LaunchedEffect(shorts.pageRequest) {
        val page = shorts.pageRequest ?: return@LaunchedEffect
        shorts.pageRequest = null
        if (pager.pageCount > 0) pager.animateScrollToPage(page.coerceIn(0, pager.pageCount - 1))
    }
    VerticalPager(
        state = pager,
        modifier = Modifier.fillMaxSize(),

        beyondViewportPageCount = 1,
        key = { shorts.items.getOrNull(it)?.id ?: it },
    ) { page -> ShortPage(shorts, page, overlayBottom, barProgress) }
}

@Composable
private fun ShortPage(shorts: ShortsState, page: Int, overlayBottom: Dp, barProgress: () -> Float) {
    val item = shorts.items.getOrNull(page) ?: return
    val details = shorts.details[item.id]
    val failure = shorts.failed[item.id]
    val aspect = shorts.aspects[item.id] ?: details?.aspect ?: (9f / 16f)
    val onScreen = shorts.index == page
    LaunchedEffect(item.id, failure, onScreen) {
        if (onScreen && failure != null && page + 1 < shorts.items.size) {
            shorts.pageRequest = page + 1
        }
    }
    DisposableEffect(page) { onDispose { shorts.forgetPage(page) } }

    val window = LocalWindowLayout.current

    val thumbs = remember { mutableStateListOf<TapThumb>() }
    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .background(Color.Black)
            .shortTaps(
                page,
                onTap = { if (shorts.index == page) shorts.togglePause() },
                onDoubleTap = { at -> if (shorts.index == page && shorts.likeFromTap()) thumbs += TapThumb(at) },
            ),
    ) {
        val wide = window.wide
        val videoWidth = if (wide) minOf(maxWidth, maxHeight * aspect) else maxWidth
        val videoStart = if (!wide || window.foldX != null) 0.dp else (maxWidth - videoWidth) / 2
        if (wide) {

            AsyncImage(
                model = item.thumbnail, contentDescription = null, contentScale = ContentScale.Crop,
                modifier = Modifier.fillMaxSize().blur(48.dp).graphicsLayer { alpha = 0.55f },
            )
        }
        Box(Modifier.fillMaxSize().clipToBounds()) {

            Box(
                Modifier
                    .padding(start = videoStart)
                    .width(videoWidth)
                    .fillMaxHeight()
                    .aspectFit(aspect, cover = !wide && aspect < 0.7f)
                    .onGloballyPositioned { shorts.videoRects[page] = Rect(it.positionInRoot(), it.size.toSize()) },
            ) {
                AsyncImage(model = item.thumbnail, contentDescription = null, contentScale = ContentScale.Crop, modifier = Modifier.fillMaxSize())
                ShortVideo(shorts, page, Modifier.fillMaxSize())
            }
        }

        Box(
            Modifier.fillMaxWidth().height(110.dp)
                .background(Brush.verticalGradient(listOf(Color.Black.copy(alpha = 0.38f), Color.Black.copy(alpha = 0f)))),
        )
        Box(
            Modifier.align(Alignment.BottomCenter).fillMaxWidth().height(330.dp)
                .background(Brush.verticalGradient(0f to Color.Black.copy(alpha = 0f), 0.35f to Color.Black.copy(alpha = 0.18f), 1f to Color.Black.copy(alpha = 0.62f))),
        )

        val scrubbing = onScreen && shorts.scrub != null
        val reduced = rememberReducedMotion()
        val swell by animateFloatAsState(
            if (scrubbing) 1f else 0f,
            if (reduced) tween(0) else spring(dampingRatio = 0.8f, stiffness = 900f),
            label = "shortScrub",
        )
        if (details != null) {
            val shade = LocalTextStyle.current.copy(shadow = Shadow(Color.Black.copy(alpha = 0.3f), Offset(0f, 2f), 4f))

            val textPlace = when {
                !wide -> Modifier.fillMaxWidth().padding(start = 16.dp, end = 24.dp, bottom = overlayBottom + LineRoom)
                window.foldX != null -> Modifier.fillMaxWidth().padding(start = videoWidth + 28.dp, end = 28.dp, bottom = overlayBottom + 8.dp)
                else -> Modifier.width(videoStart).padding(start = 32.dp, end = 32.dp, bottom = 40.dp)
            }
            Column(Modifier.align(Alignment.BottomStart).then(textPlace).graphicsLayer { alpha = 1f - swell }) {
                Text(details.item.channel, modifier = Modifier.channelMarquee(), color = Ink, fontWeight = FontWeight.SemiBold, fontSize = if (wide) 16.sp else 14.5.sp, maxLines = 1, overflow = TextOverflow.Ellipsis, style = shade)
                if (details.item.title.isNotBlank()) {
                    Spacer(Modifier.height(6.dp))
                    Text(
                        details.item.title, color = Ink, fontSize = if (wide) 19.sp else 14.sp, lineHeight = if (wide) 25.sp else 19.sp,
                        fontWeight = if (wide) FontWeight.Bold else null, maxLines = if (wide) 5 else 3, overflow = TextOverflow.Ellipsis, style = shade,
                    )
                }
            }
        }

        val lineStart = if (wide) videoStart + LineInset else LineInset
        val lineWidth = (if (wide) videoWidth else maxWidth) - LineInset * 2
        val lineCentre = if (wide) LineWideBottom else overlayBottom - LineOverBar
        val view = LocalView.current
        if (scrubbing || swell > 0f) {
            val at = shorts.scrub ?: shorts.progress
            val length = shorts.durationMs
            Text(
                "${formatDuration((at * length).toLong())} / ${formatDuration(length)}",
                color = Ink, fontSize = 30.sp, fontWeight = FontWeight.Bold,
                style = LocalTextStyle.current.copy(shadow = Shadow(Color.Black.copy(alpha = 0.45f), Offset(0f, 2f), 8f)),
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(start = lineStart, bottom = lineCentre + LineTimeRaise)
                    .width(lineWidth)
                    .wrapContentWidth()
                    .graphicsLayer { alpha = swell; translationY = (1f - swell) * 12.dp.toPx() },
            )
        }
        Box(
            Modifier
                .align(Alignment.BottomStart)
                .padding(start = lineStart, bottom = lineCentre - LineTouch / 2)
                .width(lineWidth)
                .height(LineTouch)
                .graphicsLayer { alpha = ramp(barProgress(), 0.5f, 1f) }
                .pointerInput(page) {
                    awaitEachGesture {
                        val down = awaitFirstDown(requireUnconsumed = false)
                        if (shorts.index != page || shorts.durationMs <= 0) return@awaitEachGesture
                        fun at(x: Float) = (x / size.width).coerceIn(0f, 1f)
                        val slop = viewConfiguration.touchSlop
                        var moved = Offset.Zero
                        var dragging = false
                        try {
                            while (true) {
                                val change = awaitPointerEvent().changes.firstOrNull { it.id == down.id } ?: break
                                if (!change.pressed) {

                                    if (!dragging) { change.consume(); shorts.scrubTo(at(change.position.x)) }
                                    break
                                }
                                moved += change.positionChange()
                                if (!dragging) {

                                    if (abs(moved.y) > slop && abs(moved.y) >= abs(moved.x)) return@awaitEachGesture
                                    if (abs(moved.x) <= slop) continue
                                    dragging = true
                                    view.performHapticFeedback(HapticFeedbackConstants.CONTEXT_CLICK)
                                }
                                change.consume()
                                shorts.scrubTo(at(change.position.x))
                            }
                        } finally {
                            shorts.endScrub()
                        }
                    }
                }
                .drawBehind {
                    val thick = lerpF(LineThickness.toPx(), LineScrubThickness.toPx(), swell)
                    val top = size.height / 2f - thick / 2f
                    val ends = CornerRadius(thick / 2f)
                    val fill = if (shorts.index == page) shorts.progress else 0f
                    drawRoundRect(Color.White.copy(alpha = 0.3f), Offset(0f, top), Size(size.width, thick), ends)
                    drawRoundRect(Ink, Offset(0f, top), Size(size.width * fill, thick), ends)
                    if (swell > 0f) drawCircle(Ink, LineKnob.toPx() * swell, Offset(size.width * fill, size.height / 2f))
                },
        )
        when {
            failure != null -> Column(Modifier.align(Alignment.Center).padding(horizontal = 40.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                Text(stringResource(R.string.shorts_cant_play_title), color = Ink, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Spacer(Modifier.height(6.dp))
                Text(failure, color = Ink.copy(alpha = 0.8f), fontSize = 13.5.sp, textAlign = TextAlign.Center)
            }
            onScreen && shorts.buffering -> GoogleExpressiveLoadingIndicator(size = 44.dp, contained = false, color = Ink, modifier = Modifier.align(Alignment.Center))
        }
        val pausedAlpha by animateFloatAsState(if (onScreen && shorts.userPaused) 1f else 0f, tween(160), label = "shortPaused")
        Icon(
            Icons.Rounded.PlayArrow, contentDescription = null, tint = Ink,
            modifier = Modifier.align(Alignment.Center).size(72.dp).graphicsLayer { alpha = pausedAlpha * 0.9f },
        )
        thumbs.forEach { thumb -> key(thumb) { ThumbBurst(thumb, onDone = { thumbs.remove(thumb) }) } }
    }
}

private fun Modifier.shortTaps(key: Any, onTap: () -> Unit, onDoubleTap: (Offset) -> Unit) =
    this.then(
        Modifier.pointerInput(key) {
            val doubleTapMs = viewConfiguration.doubleTapTimeoutMillis
            coroutineScope {
                var pendingTap: Job? = null
                var lastUp = Long.MIN_VALUE / 2
                var liking = false
                awaitEachGesture {
                    val down = awaitFirstDown(requireUnconsumed = false)
                    val up = waitForUpOrCancellation() ?: return@awaitEachGesture
                    if ((up.position - down.position).getDistance() >= viewConfiguration.touchSlop ||
                        up.uptimeMillis - down.uptimeMillis >= viewConfiguration.longPressTimeoutMillis
                    ) return@awaitEachGesture
                    val follows = down.uptimeMillis - lastUp < (if (liking) ThumbRunWindowMs else doubleTapMs)
                    lastUp = up.uptimeMillis
                    pendingTap?.cancel()
                    if (follows) {
                        liking = true
                        onDoubleTap(up.position)
                    } else {
                        liking = false
                        pendingTap = launch { delay(doubleTapMs); onTap() }
                    }
                }
            }
        },
    )

private const val ThumbRunWindowMs = 600L

private val LineOverBar = 4.dp
private val LineRoom = 14.dp
private val LineInset = 16.dp

private val LineWideBottom = 22.dp
private val LineThickness = 3.dp
private val LineScrubThickness = 6.dp
private val LineKnob = 7.dp

private val LineTouch = 36.dp

private val LineTimeRaise = 34.dp

private class TapThumb(val at: Offset) {
    val confetti = List(ConfettiCount) { k ->
        Confetto(
            color = ConfettiColors[k % ConfettiColors.size],
            round = k % 3 == 0,

            angle = Math.toRadians(-170.0 + Random.nextDouble() * 160.0).toFloat(),
            speed = 167f + Random.nextFloat() * 153f,
            spin = -540f + Random.nextFloat() * 1080f,
        )
    }
}

private class Confetto(val color: Color, val round: Boolean, val angle: Float, val speed: Float, val spin: Float)

private val ThumbSize = 104.dp

private val ThumbAboveFinger = 96.dp

private val ThumbTopMargin = 24.dp

private const val ThumbMs = 1100
private const val ConfettiCount = 16
private const val ConfettiDelayMs = 40
private const val ConfettiFlightMs = 900

private const val ConfettiGravity = 722f
private val ThumbRise = 42.dp
private val ConfettiDot = 8.3.dp
private val ConfettiStripW = 5.6.dp
private val ConfettiStripH = 12.5.dp
private val ConfettiColors = listOf(
    Color(0xFFFF0033), Color(0xFFFFD000), Color(0xFF3EA6FF), Color(0xFFFF4FB8), Color(0xFF7CF29A), Color.White,
)

private val ThumbEasing = CubicBezierEasing(0f, 0f, 0.58f, 1f)

private fun keyframe(p: Float, vararg keys: Float): Float {
    var i = 2
    while (i < keys.size - 2 && p > keys[i]) i += 2
    val (p0, v0, p1, v1) = listOf(keys[i - 2], keys[i - 1], keys[i], keys[i + 1])
    return if (p1 <= p0) v1 else v0 + (v1 - v0) * ((p - p0) / (p1 - p0)).coerceIn(0f, 1f)
}

@Composable
private fun ThumbBurst(thumb: TapThumb, onDone: () -> Unit) {
    val reduced = rememberReducedMotion()

    val clock = remember { Animatable(0f) }
    val fade = remember { Animatable(0f) }
    val done by rememberUpdatedState(onDone)
    LaunchedEffect(thumb) {
        if (reduced) {
            fade.animateTo(1f, tween(120))
            delay(500)
            fade.animateTo(0f, tween(220))
        } else {
            clock.animateTo(ThumbMs.toFloat(), tween(ThumbMs, easing = LinearEasing))
        }
        done()
    }
    val p = { ThumbEasing.transform((clock.value / ThumbMs).coerceIn(0f, 1f)) }
    val thumbAlpha = { if (reduced) fade.value else keyframe(p(), 0f, 1f, 0.7f, 1f, 1f, 0f) }
    val half = ThumbSize / 2
    Box(
        Modifier
            .offset {
                val y = maxOf(thumb.at.y - ThumbAboveFinger.toPx(), half.toPx() + ThumbTopMargin.toPx())
                IntOffset((thumb.at.x - half.toPx()).roundToInt(), (y - half.toPx()).roundToInt())
            }
            .size(ThumbSize)
            .drawBehind {
                val c = center

                drawCircle(
                    Brush.radialGradient(listOf(Color.Black.copy(alpha = 0.22f * thumbAlpha()), Color.Black.copy(alpha = 0f)), c, size.minDimension * 0.62f),
                    radius = size.minDimension * 0.62f, center = c,
                )
                if (reduced) return@drawBehind
                val flight = (clock.value - ConfettiDelayMs) / ConfettiFlightMs
                if (flight <= 0f || flight >= 1f) return@drawBehind

                val t = flight * ConfettiFlightMs / 1000f
                val alpha = if (flight < 0.6f) 1f else 1f - (flight - 0.6f) / 0.4f
                val dp = density
                thumb.confetti.forEach { piece ->
                    val at = Offset(
                        c.x + cos(piece.angle) * piece.speed * t * dp,
                        c.y + (sin(piece.angle) * piece.speed * t + 0.5f * ConfettiGravity * t * t) * dp,
                    )
                    val color = piece.color.copy(alpha = alpha)
                    if (piece.round) {
                        drawCircle(color, radius = ConfettiDot.toPx() / 2f, center = at)
                    } else {
                        val w = ConfettiStripW.toPx()
                        val h = ConfettiStripH.toPx()
                        rotate(piece.spin * t, pivot = at) {
                            drawRoundRect(color, Offset(at.x - w / 2f, at.y - h / 2f), Size(w, h), CornerRadius(2.dp.toPx()))
                        }
                    }
                }
            },
        contentAlignment = Alignment.Center,
    ) {
        Icon(
            LikedGlyph, contentDescription = null, tint = Ink,
            modifier = Modifier
                .size(ThumbSize * 0.62f)
                .optical(Mass.like, ThumbSize * 0.62f)
                .graphicsLayer {
                    if (reduced) {
                        alpha = fade.value
                        return@graphicsLayer
                    }
                    val q = p()
                    val scale = keyframe(q, 0f, 0f, 0.18f, 1.2f, 0.32f, 0.97f, 0.7f, 1f, 1f, 1f)
                    scaleX = scale; scaleY = scale
                    rotationZ = keyframe(q, 0f, 0f, 0.18f, -8f, 0.32f, 3f, 0.7f, 0f, 1f, 0f)
                    translationY = -keyframe(q, 0f, 0f, 0.7f, 0f, 1f, 1f) * ThumbRise.toPx()
                    alpha = thumbAlpha()
                    transformOrigin = TransformOrigin(0.5f, 0.7f)
                },
        )
    }
}

@Composable
private fun ShortVideo(shorts: ShortsState, page: Int, modifier: Modifier) {
    val player = shorts.assigned[page]
    val latest by rememberUpdatedState(player)
    var surface by remember { mutableStateOf<Surface?>(null) }
    AndroidView(
        factory = { context ->
            TextureView(context).apply {
                surfaceTextureListener = object : TextureView.SurfaceTextureListener {
                    override fun onSurfaceTextureAvailable(st: SurfaceTexture, width: Int, height: Int) { surface = Surface(st) }
                    override fun onSurfaceTextureSizeChanged(st: SurfaceTexture, width: Int, height: Int) {}
                    override fun onSurfaceTextureDestroyed(st: SurfaceTexture): Boolean {
                        surface?.let { s -> latest?.detach(s); s.release() }
                        surface = null
                        return true
                    }
                    override fun onSurfaceTextureUpdated(st: SurfaceTexture) {
                        AvSync.onFrameDrawn()
                        shorts.onFrameDrawn(this@apply, page)
                    }
                }
            }
        },
        modifier = modifier.graphicsLayer { alpha = if (latest?.firstFrame == true) 1f else 0f },
    )
    DisposableEffect(player, surface) {
        val s = surface
        if (player != null && s != null) player.attach(s)
        onDispose { if (player != null && s != null) player.detach(s) }
    }
}

@Composable
private fun ShortsProblem(message: String, onRetry: () -> Unit) {
    val c = MaterialTheme.colorScheme
    Column(Modifier.fillMaxSize().padding(horizontal = 40.dp), verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center, horizontalAlignment = Alignment.CenterHorizontally) {
        Icon(Icons.Rounded.CloudOff, contentDescription = null, tint = Ink.copy(alpha = 0.8f), modifier = Modifier.size(44.dp))
        Spacer(Modifier.height(12.dp))
        Text(message, color = Ink, fontSize = 14.sp, textAlign = TextAlign.Center)
        Spacer(Modifier.height(18.dp))
        Box(
            Modifier
                .pressable(onClick = onRetry)
                .background(c.primary, CircleShape)
                .padding(horizontal = 22.dp, vertical = 11.dp),
        ) { Text(stringResource(R.string.shorts_try_again), color = c.onPrimary, fontWeight = FontWeight.Bold, fontSize = 14.sp) }
    }
}

@Composable
fun ShortsBar(
    shorts: ShortsState,
    progress: () -> Float,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,

    focus: FocusRequester? = null,
    shortFocus: FocusRequester? = null,
) {
    val context = LocalContext.current
    val live by remember { derivedStateOf { progress() > 0.99f } }
    var origin by remember { mutableStateOf(Offset.Zero) }
    BoxWithConstraints(
        modifier
            .then(
                if (shortFocus == null) Modifier
                else Modifier.leaveTo(shortFocus, listOf(FocusDirection.Left, FocusDirection.Up)),
            )
            .onGloballyPositioned {
            origin = it.positionInRoot()
            shorts.barTop = origin.y
            shorts.barBottom = origin.y + it.size.height
        },
    ) {
        val density = LocalDensity.current
        val g = remember(constraints.maxWidth, constraints.maxHeight, density) {
            GlassGeometry(constraints.maxWidth.toFloat(), constraints.maxHeight.toFloat(), density)
        }
        Box(Modifier.fillMaxSize().drawBehind { drawGlass(shorts, g, progress(), origin) })

        val id = shorts.current?.id
        val details = id?.let { shorts.details[it] }
        val account = id?.let { shorts.accountStates[it] }
        with(density) {

            GlassSlot(g, g.backCenterX, BackWidth.toPx(), progress, piece = { g.left(it) }, follow = { r, x -> x - g.backCenterX + r.center.x }, appear = { p ->
                val t = ramp(p, 0.12f, 0.4f)
                Appear(alpha = t, dx = lerpF(7.dp.toPx(), 0f, decel(t)), rotation = lerpF(-25f, 0f, decel(t)))
            }, enabled = live, description = stringResource(R.string.shorts_back), onClick = onBack) {
                Icon(BackGlyph, contentDescription = null, tint = Ink, modifier = Modifier.size(22.dp).optical(Mass.back, 22.dp))
            }
            val slot = g.slotWidth
            val tool = { k: Int -> { p: Float ->
                val t = ramp(p, 0.26f + 0.07f * k, 0.6f + 0.07f * k)
                Appear(alpha = ramp(t, 0f, 0.35f), dy = lerpF(14.dp.toPx(), 0f, decel(t)), scale = 0.6f + 0.4f * Motion.Pop.transform(t))
            } }
            val onPill = { r: Rect, x: Float -> r.left + (x - g.pillLeft) * r.width / g.pw }
            GlassSlot(g, g.toolCenterX(0), slot, progress, piece = { g.right(it) }, follow = onPill, appear = tool(0), enabled = live, description = stringResource(R.string.shorts_like), focus = focus, onClick = shorts::toggleLike) {
                val liked = account?.like == LikeStatus.Like

                key(id, account != null) {
                    Box(Modifier.optical(Mass.like, 22.dp)) {
                        FlourishIcon(if (liked) LikedGlyph else LikeGlyph, null, active = liked, kind = Flourish.Pop, tint = Ink, size = 22.dp)
                    }
                }
            }
            GlassSlot(g, g.toolCenterX(1), slot, progress, piece = { g.right(it) }, follow = onPill, appear = tool(1), enabled = live, description = stringResource(R.string.shorts_comments), onClick = shorts::openComments) {
                Icon(CommentGlyph, contentDescription = null, tint = Ink, modifier = Modifier.size(22.dp).optical(Mass.comment, 22.dp))
            }
            GlassSlot(g, g.toolCenterX(2), slot, progress, piece = { g.right(it) }, follow = onPill, appear = tool(2), enabled = live, description = stringResource(R.string.shorts_share), onClick = {
                val v = shorts.current ?: return@GlassSlot
                shareLink(context, "https://youtube.com/shorts/${v.id}", shorts.details[v.id]?.item?.title ?: "")
            }) {
                Icon(ShareGlyph, contentDescription = null, tint = Ink, modifier = Modifier.size(23.dp).optical(Mass.share, 23.dp))
            }
            GlassSlot(g, g.toolCenterX(3), slot, progress, piece = { g.right(it) }, follow = onPill, appear = tool(3), enabled = live, description = stringResource(R.string.shorts_channel), onClick = shorts::toggleChannelMenu) {

                Box(Modifier.size(30.dp)) {
                    ChannelAvatar(details?.item?.avatar, details?.item?.channel.orEmpty(), size = 30)
                    if (Account.signedIn && !GuestMode.active && account != null) {
                        val subscribed = account.subscribed == true
                        Box(
                            Modifier
                                .align(Alignment.BottomEnd)
                                .offset(x = 4.dp, y = 2.dp)
                                .size(15.dp)
                                .squishOn(subscribed)
                                .background(Ink, CircleShape),
                            contentAlignment = Alignment.Center,
                        ) { Icon(if (subscribed) CheckGlyph else PlusGlyph, contentDescription = null, tint = Color(0xFF141218), modifier = Modifier.size(11.dp)) }
                    }
                }
            }
        }
    }
}

private class Appear(val alpha: Float, val dx: Float = 0f, val dy: Float = 0f, val rotation: Float = 0f, val scale: Float = 1f)

@Composable
private fun GlassSlot(
    g: GlassGeometry,
    centerX: Float,
    width: Float,
    progress: () -> Float,
    piece: (Float) -> Rect,
    follow: (Rect, Float) -> Float,
    appear: (Float) -> Appear,
    enabled: Boolean,
    description: String,
    focus: FocusRequester? = null,
    onClick: () -> Unit,
    content: @Composable () -> Unit,
) {
    val density = LocalDensity.current
    Box(
        Modifier
            .offset { IntOffset((centerX - width / 2f).roundToInt(), (g.h - g.h2).roundToInt()) }
            .size(with(density) { width.toDp() }, with(density) { g.h2.toDp() })
            .graphicsLayer {
                val p = progress()
                val r = piece(p)
                val a = appear(p)
                translationX = follow(r, centerX) - centerX + a.dx
                translationY = r.center.y - g.centerY + a.dy
                alpha = a.alpha
                rotationZ = a.rotation
                scaleX = a.scale
                scaleY = a.scale
            }
            .then(if (focus != null) Modifier.focusRequester(focus) else Modifier)
            .pressable(enabled = enabled, onClick = onClick)
            .semanticsLabel(description),
        contentAlignment = Alignment.Center,
    ) { content() }
}

private fun Modifier.semanticsLabel(label: String) =
    this.then(Modifier.semantics { contentDescription = label })

private class GlassGeometry(val w: Float, val h: Float, density: Density) {
    val h2: Float
    private val cw: Float
    private val backFrom: Float
    val pw: Float
    private val x0: Float
    val pillLeft: Float
    private val inset: Float

    init {
        with(density) {
            h2 = GlassHeight.toPx()
            cw = BackWidth.toPx()
            backFrom = BackFrom.toPx()
            val gap = GlassGap.toPx()
            pw = PillWidth.toPx().coerceAtMost(w - cw - gap)
            x0 = (w - (cw + gap + pw)) / 2f
            pillLeft = x0 + cw + gap
            inset = PillInset.toPx()
        }
    }

    val centerY get() = h - h2 / 2f
    val backCenterX get() = x0 + cw / 2f
    val slotWidth get() = (pw - 2 * inset) / 4f
    fun toolCenterX(k: Int) = pillLeft + inset + (k + 0.5f) * slotWidth

    fun split(p: Float) = decel(ramp(p, 0.04f, 0.66f))

    private fun height(p: Float) = lerpF(h, h2, split(p))

    fun left(p: Float): Rect {
        val s = split(p)
        val x = lerpF(0f, x0, s)
        return Rect(x, h - height(p), x + lerpF(backFrom, cw, s), h)
    }

    fun right(p: Float): Rect {
        val s = split(p)
        val x = lerpF(backFrom, pillLeft, s)
        return Rect(x, h - height(p), x + lerpF(w - backFrom, pw, s), h)
    }
}

private val GlassTone: ColorFilter = run {
    val s = 1.25f
    val inv = 1f - s
    val r = 0.213f * inv
    val g = 0.715f * inv
    val b = 0.072f * inv
    val k = (232f - 53.5f) / (255f - 15f)
    val o = 53.5f - 15f * k
    ColorFilter.colorMatrix(
        ColorMatrix(
            floatArrayOf(
                k * (r + s), k * g, k * b, 0f, o,
                k * r, k * (g + s), k * b, 0f, o,
                k * r, k * g, k * (b + s), 0f, o,
                0f, 0f, 0f, 1f, 0f,
            ),
        ),
    )
}

private fun DrawScope.drawGlass(shorts: ShortsState, g: GlassGeometry, p: Float, origin: Offset) {
    val alpha = ramp(p, 0f, 0.28f)
    if (alpha <= 0f) return
    val s = g.split(p)

    val under = shorts.framesUnder(origin, size)
    for (leftPiece in booleanArrayOf(true, false)) {
        val rect = if (leftPiece) g.left(p) else g.right(p)
        val outer = CornerRadius(rect.height / 2f)
        val inner = CornerRadius(rect.height / 2f * s)
        val shape = Path().apply {
            addRoundRect(
                RoundRect(
                    rect,
                    topLeft = if (leftPiece) outer else inner,
                    topRight = if (leftPiece) inner else outer,
                    bottomRight = if (leftPiece) inner else outer,
                    bottomLeft = if (leftPiece) outer else inner,
                ),
            )
        }
        drawFrost(shape, under, origin, alpha, GlassTint)
    }
}

private fun DrawScope.drawFrost(shape: Path, under: List<Pair<Rect, ImageBitmap>>, origin: Offset, alpha: Float, tint: Color) {
    clipPath(shape) {
        under.forEach { (video, frame) ->
            drawImage(
                frame,
                srcOffset = IntOffset.Zero,
                srcSize = IntSize(frame.width, frame.height),
                dstOffset = IntOffset((video.left - origin.x).roundToInt(), (video.top - origin.y).roundToInt()),
                dstSize = IntSize(video.width.roundToInt(), video.height.roundToInt()),
                alpha = alpha,
                colorFilter = GlassTone,
                filterQuality = FilterQuality.Low,
            )
        }
        drawRect(if (under.isNotEmpty()) tint else GlassTintBare, alpha = alpha)
    }
}

private fun ShortsState.framesUnder(origin: Offset, size: Size) = glassFrames.mapNotNull { (page, frame) ->
    videoRects[page]?.takeIf { it.top < origin.y + size.height && it.bottom > origin.y }?.let { it to frame }
}

private val MenuTint = Color(0xFF252525).copy(alpha = 0.62f)

@Composable
fun ShortsChannelMenu(shorts: ShortsState, bottom: Dp, onChannel: (String) -> Unit) {
    val reduced = rememberReducedMotion()
    val open = shorts.channelMenu
    val shown by animateFloatAsState(
        if (open) 1f else 0f,
        if (reduced) tween(0) else if (open) androidx.compose.animation.core.spring(dampingRatio = 0.72f, stiffness = 700f) else tween(140),
        label = "channelMenu",
    )
    if (!open && shown <= 0f) return
    val id = shorts.current?.id
    val details = id?.let { shorts.details[it] }
    val account = id?.let { shorts.accountStates[it] }
    val subscribed = account?.subscribed == true
    val density = LocalDensity.current
    BoxWithConstraints(Modifier.fillMaxSize()) {

        if (open) {
            Box(
                Modifier.fillMaxSize().pointerInput(Unit) {
                    awaitEachGesture {
                        awaitFirstDown(requireUnconsumed = false).consume()
                        shorts.channelMenu = false
                        do {
                            val event = awaitPointerEvent()
                            event.changes.forEach { it.consume() }
                        } while (event.changes.any { it.pressed })
                    }
                },
            )
        }

        val slot = minOf(maxWidth - 32.dp, NavWidth)
        val group = BackWidth + GlassGap + minOf(PillWidth, slot - BackWidth - GlassGap)
        val end = (maxWidth - group) / 2
        var origin by remember { mutableStateOf(Offset.Zero) }
        Column(
            Modifier
                .align(Alignment.BottomEnd)
                .padding(end = end, bottom = bottom)
                .width(MenuWidth)
                .onGloballyPositioned { origin = it.positionInRoot() }
                .graphicsLayer {
                    alpha = shown.coerceIn(0f, 1f)
                    val k = 0.82f + 0.18f * shown
                    scaleX = k
                    scaleY = k

                    transformOrigin = androidx.compose.ui.graphics.TransformOrigin(0.86f, 1.15f)
                }
                .drawBehind {
                    val r = with(density) { 24.dp.toPx() }
                    val shape = Path().apply { addRoundRect(RoundRect(Rect(Offset.Zero, size), CornerRadius(r))) }
                    drawFrost(shape, shorts.framesUnder(origin, size), origin, 1f, MenuTint)
                }

                .pointerInput(Unit) { awaitPointerEventScope { while (true) awaitPointerEvent() } }
                .padding(vertical = 8.dp),
        ) {
            Text(
                details?.item?.channel.orEmpty(),
                color = Ink.copy(alpha = 0.7f),
                fontSize = 12.5.sp,
                fontWeight = FontWeight.SemiBold,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis,
                modifier = Modifier.padding(start = 18.dp, end = 18.dp, top = 6.dp, bottom = 4.dp),
            )

            val channelId = account?.channelId
            val toggleBell = rememberBellToggle(shorts.onMessage)
            MenuRow(
                icon = if (subscribed) Icons.Rounded.PersonRemove else Icons.Rounded.PersonAdd,
                label = stringResource(if (subscribed) R.string.shorts_unsubscribe else R.string.shorts_subscribe),
                enabled = open,
                trailing = if (subscribed && channelId != null) {
                    {
                        val bell = Bells.isOn(channelId)
                        Box(
                            Modifier
                                .squishOn(bell)
                                .size(38.dp)
                                .pressable(enabled = open) {
                                    toggleBell(BellChannel(channelId, details?.item?.channel?.ifBlank { null }, details?.item?.avatar))
                                }
                                .clip(CircleShape)
                                .background(if (bell) Ink else Ink.copy(alpha = 0.16f)),
                            contentAlignment = Alignment.Center,
                        ) {
                            FlourishIcon(
                                if (bell) Icons.Rounded.NotificationsActive else Icons.Rounded.NotificationsNone,
                                stringResource(if (bell) R.string.shorts_bell_on else R.string.shorts_bell_off),
                                active = bell, kind = Flourish.Ring, tint = if (bell) Color(0xFF1A1A1A) else Ink, size = 20.dp,
                            )
                        }
                    }
                } else null,
            ) {
                shorts.toggleSubscribe()
                shorts.channelMenu = false
            }
            MenuRow(icon = Icons.Rounded.AccountCircle, label = stringResource(R.string.shorts_go_to_channel), enabled = open) {
                shorts.channelMenu = false
                details?.item?.channelUrl?.let(onChannel) ?: shorts.onMessage(str(R.string.shorts_channel_unavailable))
            }

            details?.item?.takeIf { it.channelId() != null }?.let { video ->
                MenuRow(icon = Icons.Rounded.Block, label = stringResource(R.string.feed_mute_channel), enabled = open) {
                    shorts.channelMenu = false
                    FeedFilters.muteChannelOf(video)?.let { ref -> shorts.onMessage(str(R.string.feed_muted, ref.name.ifBlank { video.channel })) }
                }
            }
        }
    }
}

private val MenuWidth = 228.dp

@Composable
private fun MenuRow(icon: ImageVector, label: String, enabled: Boolean, trailing: (@Composable () -> Unit)? = null, onClick: () -> Unit) {
    androidx.compose.foundation.layout.Row(
        Modifier
            .fillMaxWidth()
            .pressable(enabled = enabled, pressedScale = 0.97f, onClick = onClick)

            .padding(start = 18.dp, end = if (trailing != null) 10.dp else 18.dp, top = if (trailing != null) 4.dp else 12.dp, bottom = if (trailing != null) 4.dp else 12.dp),
        verticalAlignment = Alignment.CenterVertically,
    ) {
        Icon(icon, contentDescription = null, tint = Ink, modifier = Modifier.size(22.dp))
        Spacer(Modifier.width(14.dp))
        Text(label, color = Ink, fontSize = 15.sp, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
        trailing?.invoke()
    }
}

private fun glyph(name: String, vararg paths: String, stroke: Float = 0f): ImageVector =
    ImageVector.Builder(name, 24.dp, 24.dp, 24f, 24f).apply {
        paths.forEach { d ->
            if (stroke > 0f) addPath(addPathNodes(d), stroke = SolidColor(Color.Black), strokeLineWidth = stroke, strokeLineCap = StrokeCap.Round, strokeLineJoin = StrokeJoin.Round)
            else addPath(addPathNodes(d), fill = SolidColor(Color.Black))
        }
    }.build()

private val BackGlyph = glyph("ShortsBack", "M15 4.5 7.5 12l7.5 7.5", stroke = 2.8f)
private val LikeGlyph = glyph(
    "ShortsLike",
    "M9 21h9c.83 0 1.54-.5 1.84-1.22l3.02-7.05c.09-.23.14-.47.14-.73v-2c0-1.1-.9-2-2-2h-6.31l.95-4.57.03-.32c0-.41-.17-.79-.44-1.06L14.17 1 7.58 7.59C7.22 7.95 7 8.45 7 9v10c0 1.1.9 2 2 2zM9 9l4.34-4.34L12 10h9v2l-3 7H9V9zM1 9h4v12H1z",
)
private val LikedGlyph = glyph(
    "ShortsLiked",
    "M1 21h4V9H1v12zm22-11c0-1.1-.9-2-2-2h-6.31l.95-4.57.03-.32c0-.41-.17-.79-.44-1.06L14.17 1 7.59 7.59C7.22 7.95 7 8.45 7 9v10c0 1.1.9 2 2 2h9c.83 0 1.54-.5 1.84-1.22l3.02-7.05c.09-.23.14-.47.14-.73v-2z",
)
private val CommentGlyph = glyph(
    "ShortsComment",
    "M20 2H4c-1.1 0-2 .9-2 2v18l4-4h14c1.1 0 2-.9 2-2V4c0-1.1-.9-2-2-2zm0 14H6l-2 2V4h16v12z",
    "M8 9h8a1 1 0 0 1 0 2H8a1 1 0 0 1 0-2z",
)
private val ShareGlyph = glyph(
    "ShortsShare",
    "M18 16.08c-.76 0-1.44.3-1.96.77L8.91 12.7c.05-.23.09-.46.09-.7s-.04-.47-.09-.7l7.05-4.11c.54.5 1.25.81 2.04.81 1.66 0 3-1.34 3-3s-1.34-3-3-3-3 1.34-3 3c0 .24.04.47.09.7L8.04 9.81C7.5 9.31 6.79 9 6 9c-1.66 0-3 1.34-3 3s1.34 3 3 3c.79 0 1.5-.31 2.04-.81l7.12 4.16c-.05.21-.08.43-.08.65 0 1.61 1.31 2.92 2.92 2.92s2.92-1.31 2.92-2.92-1.31-2.92-2.92-2.92z",
)
private val PlusGlyph = glyph("ShortsPlus", "M12 5.5v13M5.5 12h13", stroke = 3.2f)
private val CheckGlyph = glyph("ShortsCheck", "M5 12.6l4.6 4.6L19.2 7.4", stroke = 2.6f)

private object Mass {
    val back = Offset(12.97f, 11.97f)
    val like = Offset(11.64f, 13.42f)
    val comment = Offset(11.74f, 11.12f)
    val share = Offset(13.38f, 11.9f)
}

private fun Modifier.optical(mass: Offset, size: Dp) =
    this.then(Modifier.offset(x = size * ((12f - mass.x) / 24f), y = size * ((12f - mass.y) / 24f)))
