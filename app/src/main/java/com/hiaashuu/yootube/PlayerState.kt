package com.hiaashuu.yootube

import android.content.ComponentName
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.core.net.toUri
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.VideoSize
import androidx.media3.session.MediaController
import androidx.media3.session.SessionToken
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch

@Stable
class PlayerState(private val scope: CoroutineScope) {
    var controller by mutableStateOf<MediaController?>(null)
        internal set

    var current by mutableStateOf<VideoItem?>(null)
        private set
    var details by mutableStateOf<VideoDetails?>(null)

    var dislikes by mutableStateOf<Long?>(null)
        private set

    var descriptionLang by mutableStateOf<String?>(null)
        private set
    var translatedDescription by mutableStateOf<String?>(null)
        private set

    var translatedTitle by mutableStateOf<String?>(null)
        private set
    var descriptionTranslating by mutableStateOf(false)
        private set
    var loading by mutableStateOf(false)
        private set
    var error by mutableStateOf<String?>(null)
        private set

    var botCheck by mutableStateOf(false)
        private set

    var isPlaying by mutableStateOf(false)
        private set
    var isBuffering by mutableStateOf(false)
        private set
    var positionMs by mutableLongStateOf(0L)
        private set
    var bufferedMs by mutableLongStateOf(0L)
        private set
    var durationMs by mutableLongStateOf(0L)
        private set

    var speed by mutableFloatStateOf(1f)
        private set

    val isLive: Boolean get() = details?.live ?: (current?.live == true)

    var liveBehindMs by mutableLongStateOf(0L)
        private set

    val atLiveEdge: Boolean get() = liveBehindMs < LiveBehindMs

    fun liveAiredAt(positionMs: Long): Long = controller?.takeIf { !engineOnOther(it) }?.liveAiredAtMs(positionMs) ?: 0L

    fun goLive(play: Boolean = true) {
        val player = controller ?: return
        if (engineOnOther(player)) return
        AppLog.i(TAG, "live: back to the edge from ${liveBehindMs / 1000}s behind")
        player.seekToDefaultPosition()
        if (player.playbackState == Player.STATE_IDLE) player.prepare()
        if (play) player.play()
        syncFromPlayer()
    }

    val seekSpanMs: Long get() = if (isLive) liveEdgeMs.coerceIn(1L, durationMs.coerceAtLeast(1L)) else durationMs

    var liveEdgeMs by mutableLongStateOf(0L)
        private set

    val shownPositionMs: Long get() = if (isLive && atLiveEdge) seekSpanMs else positionMs

    var upcoming by mutableStateOf<Upcoming?>(null)
        private set

    var fullscreenChat by mutableStateOf(false)

    var fullscreenComments by mutableStateOf(false)

    val liveChat = LiveChatState(scope) { controller?.currentPosition ?: positionMs }

    init {

        scope.launch {
            snapshotFlow { StreamRecovery.recovering to StreamRecovery.failed }.collect { (_, failed) ->
                syncFromPlayer()
                if (failed != null && failed.first == current?.id) {
                    fail(failed.second)
                    isBuffering = false
                }
            }
        }
    }

    var stuck by mutableStateOf(false)
        private set
    private var waitingSince = 0L

    val stuckForMs: Long get() = if (waitingSince > 0L) android.os.SystemClock.elapsedRealtime() - waitingSince else 0L

    init {
        scope.launch {
            snapshotFlow { Triple(current?.id, (isBuffering || (loading && details == null)) && BotCheck.waiting != current?.id, error == null) }
                .collectLatest { (id, waiting, noError) ->
                    stuck = false

                    if (id == null || !waiting || !noError) { waitingSince = 0L; return@collectLatest }
                    waitingSince = android.os.SystemClock.elapsedRealtime()
                    delay(StuckAfterMs)
                    stuck = true
                    AppLog.w(
                        TAG,
                        "player: $id still on the spinner after ${StuckAfterMs / 1000} s (details ${if (details != null) "in" else "not yet"}, " +
                            "engine ${controller?.playbackState}, playWhenReady ${controller?.playWhenReady}, at ${positionMs / 1000}s, loaded to ${bufferedMs / 1000}s)",
                    )
                }
        }
    }

    var videoAspect by mutableFloatStateOf(16f / 9f)
        private set

    private var aspectFromFrames = false

    val stageAspect: Float get() = videoAspect.coerceIn(StageMinAspect, StageMaxAspect).coerceAtLeast(stageFloor)

    var stageFloor by mutableFloatStateOf(StageMinAspect)
    var firstFrameRendered by mutableStateOf(false)
        private set

    var videoStale by mutableStateOf(AudioOnly.enabled)
        private set
    private var staleAtMs = 0L

    val hidesStaleVideo: Boolean get() = videoStale && !AudioOnly.enabled

    val audioOnlyDownload: Boolean get() = current?.id?.let { id -> Downloads.entry(id)?.let { it.ready && it.audioOnly } } == true

    var playingFormat by mutableStateOf<String?>(null)
        private set

    var decodedHeight by mutableStateOf<Int?>(null)
        private set

    var expanded by mutableStateOf(false)

    var fullscreen by mutableStateOf(false)

    var sheet by mutableStateOf<PlayerSheet?>(null)

    val comments = CommentsState(scope).apply {

        onChapters = { id, chapters ->
            val d = details
            if (d != null && d.item.id == id && d.chapters.isEmpty()) details = d.copy(chapters = chapters)
        }
        onSortFailed = { actionMessage = it }
        onLiveChat = { id, chat, watching -> liveChat.use(id, chat, watching) }
    }

    val captions = CaptionsState(scope, { controller?.currentPosition ?: positionMs }) { videoId, track, cues ->

        val item = details?.item?.takeIf { it.id == videoId } ?: current?.takeIf { it.id == videoId }
        if (item != null) SceneIndex.indexCaptions(item, track, cues)
    }

    var accountState by mutableStateOf<VideoAccountState?>(null)
        private set
    private var originalLike = LikeStatus.None

    var actionMessage by mutableStateOf<String?>(null)

    var actionUndo by mutableStateOf<Pair<String, () -> Unit>?>(null)

    private var loadJob: Job? = null

    private val relatedFeed = RelatedFeed(scope)
    val related: List<VideoItem> get() = relatedFeed.items
    val relatedLoading: Boolean get() = relatedFeed.loading
    val relatedError: String? get() = relatedFeed.error

    private var pendingStart: VideoItem? = null

    private val known = HashMap<String, VideoItem>()

    var queue by mutableStateOf<List<VideoItem>>(emptyList())
        private set

    var upNextCancelledFor by mutableStateOf<String?>(null)
        private set

    val upNextCountdown: UpNextCountdown?
        get() = upNextCountdown(
            positionMs = positionMs,
            durationMs = durationMs,
            hasNext = AutoNextVideo.on && queue.isNotEmpty() && !isLive,
            isPlaying = isPlaying,
            cancelled = upNextCancelledFor != null && upNextCancelledFor == current?.id,
        )

    fun cancelUpNext() {
        upNextCancelledFor = current?.id
        UpNextHold.setHold(true)
    }

    fun open(item: VideoItem, expand: Boolean = true, startAtMs: Long? = null) {
        if (expand) expanded = true
        if (current?.id == item.id && error == null) { startAtMs?.let(::seekTo); return }
        if (StreamRecovery.failed?.first == item.id) StreamRecovery.failed = null
        known[item.id] = item
        startAt = startAtMs?.let { item.id to it }
        show(item, startPlayback = true)
    }

    private var startAt: Pair<String, Long>? = null

    private var openedAt = 0L

    private var startedOpen: String? = null

    private fun show(item: VideoItem, startPlayback: Boolean) {
        openedAt = android.os.SystemClock.elapsedRealtime()
        AppLog.i("MyTubeTime", "open ${item.id}")
        if (startPlayback) {
            Net.prewarmMediaConnection()

            controller?.takeIf { it.currentMediaItem != null && it.currentMediaItem?.mediaId != item.id }?.let { player ->
                player.pause()
                player.stop()

                videoStale = true
                staleAtMs = android.os.SystemClock.elapsedRealtime()
            }
        }
        retryOnNetwork = false
        upNextCancelledFor = null
        UpNextHold.setHold(false)
        current = item
        upcoming = null
        liveBehindMs = 0L
        liveChat.clearFor(item.id)
        details = null
        error = null
        botCheck = false
        fastHoldLocked = false
        holdingFast = false
        heldFrom = null
        firstFrameRendered = false
        videoAspect = 16f / 9f
        aspectFromFrames = false
        decodedHeight = null
        playingFormat = null
        loading = true
        sheet = null
        comments.clearFor(item.id)
        captions.clear()
        accountState = null
        dislikes = null
        descriptionLang = null
        translatedDescription = null
        translatedTitle = null
        descriptionTranslating = false
        loadAccountState(item.id)
        loadDislikes(item.id)
        loadJob?.cancel()
        relatedFeed.reset()

        if (item.upcoming) { waitForStart(item); return }

        relatedFeed.load(item.id)
        loadJob = scope.launch {
            runCatching { YouTube.details(item.id) }
                .onSuccess { d ->
                    AppLog.i("MyTubeTime", "details +${android.os.SystemClock.elapsedRealtime() - openedAt}ms")
                    details = d
                    startedOpen = null

                    scope.launch {
                        val sample = d.description.text.ifBlank { d.item.title + " " + d.item.channel }
                        TextLanguage.of(sample.take(1_200))?.let { if (current?.id == d.item.id) descriptionLang = it }
                    }

                    if (current?.id == d.item.id && (current?.live != d.live || current?.upcoming == true)) current = current?.copy(live = d.live, upcoming = false, startsAt = 0)

                    if (!aspectFromFrames) d.aspect?.let { videoAspect = it }

                    comments.load(item.id)
                    known[item.id] = d.item

                    if (current?.id == d.item.id && current?.title.isNullOrBlank()) current = d.item
                    captions.useTracks(d.captions, d.item.id)
                    if (!d.playable) error = str(R.string.player_error_no_stream)
                    else if (startPlayback) startPlayback(d.item)
                }
                .onFailure {

                    if (it is CancellationException) throw it

                    if (LiveSchedule.isOffline(it)) {
                        AppLog.i(TAG, "${item.id} hasn't begun; counting down to it")

                        waitForStart(item.copy(upcoming = true, live = false), firstDelayMs = if (startedOpen == item.id) 15_000L else 0L)
                        return@launch
                    }
                    AppLog.w(TAG, "details failed for ${item.id}", it)
                    fail(it)

                    comments.load(item.id)
                }
            loading = false
        }
    }

    private fun waitForStart(item: VideoItem, firstDelayMs: Long = 0L) {
        current = item
        upcoming = Upcoming(item.id, item.startsAt)
        loading = false
        loadJob = scope.launch {

            if (firstDelayMs > 0) delay(firstDelayMs)
            while (isActive && current?.id == item.id) {
                val status = try { LiveSchedule.status(item.id) } catch (e: CancellationException) { throw e } catch (e: Exception) {
                    AppLog.w(TAG, "live: couldn't ask about ${item.id} (${e.javaClass.simpleName})")
                    null
                }
                if (current?.id != item.id) return@launch
                when (status) {
                    is LiveStatus.Scheduled -> {
                        if (status.startsAt > 0) upcoming = Upcoming(item.id, status.startsAt)

                        if (current?.title.isNullOrBlank() && status.title.isNotBlank()) current = item.copy(
                            title = status.title, channel = status.channel,
                            channelUrl = item.channelUrl ?: status.channelId?.let { "https://www.youtube.com/channel/$it" },
                            thumbnail = item.thumbnail ?: "https://i.ytimg.com/vi/${item.id}/hqdefault.jpg",
                        ).also { known[it.id] = it }
                    }
                    LiveStatus.Started -> {
                        AppLog.i(TAG, "live: ${item.id} has begun; opening it")
                        StreamCache.invalidate(item.id)
                        startedOpen = item.id

                        show((current ?: item).copy(upcoming = false, startsAt = 0), startPlayback = true)
                        return@launch
                    }
                    LiveStatus.Gone -> {
                        upcoming = null
                        error = str(R.string.player_error_unavailable)
                        return@launch
                    }
                    null -> Unit
                }
                val until = (upcoming?.startsAt ?: 0L) * 1000 - System.currentTimeMillis()
                delay(if (until > 2 * 60_000L) (until - 60_000L).coerceAtMost(10 * 60_000L) else 15_000L)
            }
        }
    }

    private fun loadAccountState(id: String) {
        if (!Account.signedIn) return
        scope.launch {
            runCatching { InnerTube.videoState(id) }
                .onSuccess { if (current?.id == id) { accountState = it; originalLike = it.like } }
                .onFailure { AppLog.w(TAG, "account state for $id", it) }
        }
    }

    private fun mediaItemFor(item: VideoItem) = MediaItem.Builder()
        .setMediaId(item.id)
        .setMediaMetadata(
            MediaMetadata.Builder()
                .setTitle(item.title)
                .setArtist(item.channel)
                .setArtworkUri(item.thumbnail?.toUri())
                .apply { if (item.durationSec > 0) setDurationMs(item.durationSec * 1000L) }
                .build(),
        )
        .build()

    private fun startPlayback(item: VideoItem) {
        val player = controller ?: run { pendingStart = item; return }

        val linked = startAt?.takeIf { it.first == item.id }?.second
        startAt = null

        replaceCurrent(player, item, positionMs = linked ?: if (item.live) C.TIME_UNSET else ResumeStore.startPosition(item.id))
        pendingList?.takeIf { it.first == item.id }?.let { (_, rest) ->
            pendingList = null
            clearQueue()
            rest.forEach { known[it.id] = it }
            player.addMediaItems(rest.map(::mediaItemFor))
        }
        player.play()
    }

    private var pendingList: Pair<String, List<VideoItem>>? = null
    private var playAllGeneration = 0

    fun playAll(items: List<VideoItem>, shuffle: Boolean = false): Int {
        val generation = ++playAllGeneration
        val list = (if (shuffle) items.shuffled() else items).distinctBy { it.id }
        val first = list.firstOrNull() ?: return generation
        pendingList = first.id to list.drop(1)
        if (current?.id == first.id && error == null) {

            expanded = true
            controller?.let { player ->
                pendingList = null
                clearQueue()
                list.drop(1).forEach { known[it.id] = it }
                player.addMediaItems(list.drop(1).map(::mediaItemFor))
                player.seekTo(player.currentMediaItemIndex, 0L)
                if (player.playbackState == Player.STATE_IDLE) player.prepare()
                player.play()
            }
            return generation
        }

        controller?.takeIf { it.mediaItemCount > 0 }?.let { player ->
            pendingList = null
            clearQueue()
            list.drop(1).forEach { known[it.id] = it }
            player.addMediaItems(list.drop(1).map(::mediaItemFor))
        }
        open(first)
        return generation
    }

    fun appendPlayAll(generation: Int, items: List<VideoItem>, shuffle: Boolean = false) {
        if (generation != playAllGeneration) return
        val existing = (listOfNotNull(current) + queue).mapTo(HashSet()) { it.id }
        val list = (if (shuffle) items.shuffled() else items).filter { existing.add(it.id) }
        if (list.isEmpty()) return
        list.forEach { known[it.id] = it }
        val pending = pendingList
        if (pending != null && pending.first == current?.id) {
            pendingList = pending.first to (pending.second + list)
        } else {
            controller?.addMediaItems(list.map(::mediaItemFor))
        }
    }

    private fun replaceCurrent(player: MediaController, item: VideoItem, positionMs: Long) {
        if (player.mediaItemCount == 0) {
            player.setMediaItem(mediaItemFor(item), positionMs)
        } else {

            swapping = true
            try {
                val index = player.currentMediaItemIndex
                player.addMediaItem(index + 1, mediaItemFor(item))
                player.seekTo(index + 1, positionMs)
                player.removeMediaItem(index)
            } finally {
                swapping = false
            }
        }
        player.prepare()
    }

    fun playNext(item: VideoItem) {

        if (item.upcoming) return
        val player = controller ?: return
        known[item.id] = item
        if (current == null || player.mediaItemCount == 0) { open(item, expand = false); return }
        player.addMediaItem(player.currentMediaItemIndex + 1, mediaItemFor(item))
        actionMessage = str(R.string.player_playing_next)
        continueIfEnded(player)
    }

    private fun continueIfEnded(player: MediaController) {
        if (player.playbackState == Player.STATE_ENDED && player.currentMediaItemIndex + 1 < player.mediaItemCount) {
            player.seekTo(player.currentMediaItemIndex + 1, 0L)
            player.play()
        }
    }

    fun addToQueue(item: VideoItem) {

        if (item.upcoming) return
        val player = controller ?: return
        known[item.id] = item
        if (current == null || player.mediaItemCount == 0) { open(item, expand = false); return }
        player.addMediaItem(mediaItemFor(item))
        actionMessage = str(R.string.player_added_to_queue)
        continueIfEnded(player)
    }

    private fun nextRelatedVideo(): VideoItem? =
        (related.ifEmpty { details?.related.orEmpty() })
            .firstOrNull { !FeedFilters.blocksChannel(it) && !Dismissed.hides(it) && it.id != current?.id }

    val canPlayNext: Boolean
        get() = queue.isNotEmpty() || nextRelatedVideo() != null

    val canPlayPrevious: Boolean
        get() = (controller?.currentMediaItemIndex ?: 0) > 0 || positionMs > 3_000L

    fun playNextUp() {
        if (queue.isNotEmpty()) {
            playFromQueue(0)
        } else {
            nextRelatedVideo()?.let { open(it, expand = false) }
        }
    }

    fun playPrevious() {
        val player = controller ?: return
        if (player.currentMediaItemIndex > 0) {
            upNextCancelledFor = null
            UpNextHold.setHold(!AutoNextVideo.on)
            player.seekToPreviousMediaItem()
            if (player.playbackState == Player.STATE_IDLE) player.prepare()
            player.play()
        } else {
            seekTo(0L)
        }
    }

    fun chapterAt(ms: Long): String? =
        details?.chapters?.lastOrNull { it.startMs <= ms }?.title?.takeIf { it.isNotBlank() }

    fun playFromQueue(index: Int) {
        val player = controller ?: return
        upNextCancelledFor = null
        UpNextHold.setHold(!AutoNextVideo.on)
        player.seekTo(player.currentMediaItemIndex + 1 + index, 0L)
        if (player.playbackState == Player.STATE_IDLE) player.prepare()
        player.play()
    }

    fun moveInQueue(from: Int, to: Int) {
        val player = controller ?: return
        val next = reorderList(queue, from, to) ?: return
        queue = next
        val base = player.currentMediaItemIndex + 1
        if (base + from < player.mediaItemCount && base + to < player.mediaItemCount) {
            player.moveMediaItem(base + from, base + to)
        }
    }

    fun removeFromQueue(index: Int) {
        val player = controller ?: return
        player.removeMediaItem(player.currentMediaItemIndex + 1 + index)
    }

    fun clearQueue() {
        val player = controller ?: return
        val from = player.currentMediaItemIndex + 1
        if (from < player.mediaItemCount) player.removeMediaItems(from, player.mediaItemCount)
    }

    private fun rebuildQueue() {
        val player = controller ?: return
        val from = player.currentMediaItemIndex + 1
        queue = (from until player.mediaItemCount).map { i -> itemFor(player.getMediaItemAt(i)) }

        Downloads.syncQueue(queue)
    }

    private fun itemFor(media: MediaItem): VideoItem = known[media.mediaId] ?: VideoItem(
        id = media.mediaId,
        title = media.mediaMetadata.title?.toString().orEmpty(),
        channel = media.mediaMetadata.artist?.toString().orEmpty(),
        channelUrl = null,
        thumbnail = media.mediaMetadata.artworkUri?.toString(),
        avatar = null,
        durationSec = (media.mediaMetadata.durationMs ?: 0L) / 1000L,
        views = -1,
        uploaded = null,
    ).also { known[media.mediaId] = it }

    private var swapping = false

    private fun onPlayerMovedTo(media: MediaItem) {
        val player = controller ?: return
        if (swapping || media.mediaId.isBlank()) return

        if (player.currentMediaItemIndex > 0) player.removeMediaItems(0, player.currentMediaItemIndex)
        if (media.mediaId != current?.id) show(itemFor(media), startPlayback = false)
    }

    val segments: List<SponsorBlock.Segment>
        get() = current?.id?.let { SponsorBlock.forUi[it] }.orEmpty()

    val askSegment: SponsorBlock.Segment?
        get() = if (!SponsorBlock.enabled) null else segments.firstOrNull {
            it.action == SponsorBlock.Action.Button && positionMs in it.startMs until it.endMs - 500
        }

    fun skipSegment(segment: SponsorBlock.Segment) {
        SponsorBlock.recordSaved(segment.lengthMs)
        seekTo(segment.endMs)
    }

    fun undoSkip(skip: SponsorBlock.Skip) {
        if (skip.videoId == current?.id) seekTo(skip.segment.startMs)
        SponsorBlock.lastSkip = null
    }

    fun refreshAccountState() {
        val item = current ?: return
        accountState = null
        if (!Account.signedIn) return
        scope.launch {
            runCatching { InnerTube.videoState(item.id) }
                .onSuccess { if (current?.id == item.id) { accountState = it; originalLike = it.like } }
                .onFailure { AppLog.w(TAG, "account state for ${item.id}", it) }
        }
    }

    private fun loadDislikes(id: String) {
        Dislikes.cached(id)?.let { dislikes = it; return }
        scope.launch {
            val n = Dislikes.count(id) ?: return@launch
            if (current?.id == id) dislikes = n
        }
    }

    val canTranslateDescription: Boolean
        get() {
            val source = descriptionLang ?: return false
            val target = CaptionTranslator.code(AppLanguage.locale.language) ?: return false
            return source != target && CaptionTranslator.code(source) != null
        }

    fun translateDescription() {
        val d = details ?: return
        val source = descriptionLang ?: return
        val target = CaptionTranslator.code(AppLanguage.locale.language) ?: return
        if (descriptionTranslating) return
        descriptionTranslating = true
        scope.launch {
            runCatching {
                CaptionTranslator.prepare(source, target)

                CaptionTranslator.translate(source, target, listOf(0 to d.item.title)) { _, out -> translatedTitle = out }
                val pieces = textPieces(d.description.text)
                val done = arrayOfNulls<String>(pieces.size)
                CaptionTranslator.translate(source, target, pieces.mapIndexed { i, piece -> i to piece }) { i, out -> done[i] = out }
                translatedDescription = done.joinToString("") { it.orEmpty() }
            }.onFailure { AppLog.w(TAG, "description translation", it) }
            descriptionTranslating = false
        }
    }

    fun showOriginalDescription() {
        translatedDescription = null
        translatedTitle = null
    }

    val displayDislikes: Long?
        get() {
            val base = dislikes ?: return null
            val now = accountState?.like ?: return base
            return base + when {
                now == LikeStatus.Dislike && originalLike != LikeStatus.Dislike -> 1
                now != LikeStatus.Dislike && originalLike == LikeStatus.Dislike -> -1
                else -> 0
            }
        }

    val displayLikes: Long
        get() {
            val base = details?.likes ?: return -1
            val now = accountState?.like ?: return base
            return base + when {
                now == LikeStatus.Like && originalLike != LikeStatus.Like -> 1
                now != LikeStatus.Like && originalLike == LikeStatus.Like -> -1
                else -> 0
            }
        }

    fun setLike(target: LikeStatus) {
        val item = current ?: return
        val id = item.id
        val before = accountState ?: return
        val next = if (before.like == target) LikeStatus.None else target
        accountState = before.copy(like = next)
        PersonalFeed.recordLike(details?.item ?: item, next == LikeStatus.Like)
        scope.launch {
            runCatching { InnerTube.setLike(id, next) }
                .onFailure {
                    accountState = before
                    PersonalFeed.recordLike(details?.item ?: item, before.like == LikeStatus.Like)
                    actionMessage = str(R.string.player_like_failed)
                }
        }
    }

    fun toggleSubscribe() {
        val before = accountState ?: return
        val channelId = before.channelId
            ?: details?.item?.channelUrl?.substringAfter("/channel/", "")?.takeIf { it.startsWith("UC") }
            ?: return
        val channelName = details?.item?.channel ?: current?.channel.orEmpty()
        val subscribe = before.subscribed != true
        accountState = before.copy(subscribed = subscribe, channelId = channelId)
        PersonalFeed.recordSubscribe(channelId, channelName, subscribe)
        scope.launch {
            runCatching { InnerTube.setSubscribed(channelId, subscribe) }
                .onSuccess { if (!subscribe) Bells.forget(channelId) }
                .onFailure {
                    accountState = before
                    PersonalFeed.recordSubscribe(channelId, channelName, before.subscribed == true)
                    actionMessage = str(R.string.player_subscribe_failed)
                }
        }
    }

    fun saveToWatchLater(video: VideoItem) {
        scope.launch {
            runCatching { InnerTube.setInWatchLater(video.id, true) }
                .onSuccess { actionMessage = str(R.string.player_saved_watch_later); Account.contentChanged() }
                .onFailure { actionMessage = str(R.string.player_watch_later_failed); AppLog.w(TAG, "watch later ${video.id}", it) }
        }
    }

    fun notInterested(video: VideoItem) = sendFeedback(video, video.feedback?.notInterested, channel = false)

    fun dontRecommendChannel(video: VideoItem) = sendFeedback(video, video.feedback?.dontRecommend, channel = true)

    private fun sendFeedback(video: VideoItem, token: String?, channel: Boolean) {

        Dismissed.hide(video, channel)
        val message = str(if (channel) R.string.player_channel_not_recommended else R.string.player_not_interested_done)
        actionMessage = message
        actionUndo = message to { Dismissed.restore(video, channel) }
        if (token == null) return
        scope.launch {

            runCatching { InnerTube.sendFeedback(token) }
                .onFailure { AppLog.w(TAG, "feedback for ${video.id} (channel: $channel) not sent", it) }
        }
    }

    var downloadTarget by mutableStateOf<VideoItem?>(null)

    var playlistTarget by mutableStateOf<VideoItem?>(null)
        private set

    var playlistChoices by mutableStateOf<List<PlaylistChoice>?>(null)
        private set
    var playlistError by mutableStateOf<String?>(null)
        private set
    private var choicesJob: Job? = null

    fun openPlaylists(video: VideoItem) {
        playlistTarget = video
        playlistChoices = null
        playlistError = null
        choicesJob?.cancel()
        val local = LocalPlaylists.lists.map { pl ->
            PlaylistChoice(pl.id, pl.title, pl.videos.any { it.id == video.id }, privacy = null)
        }
        if (!Account.signedIn) {
            playlistChoices = local
            return
        }
        choicesJob = scope.launch {
            runCatching { InnerTube.saveChoices(video.id) }
                .onSuccess { choices -> if (playlistTarget?.id == video.id) playlistChoices = choices + local }
                .onFailure {
                    if (it is CancellationException) throw it
                    AppLog.w(TAG, "playlists for ${video.id}", it)
                    if (playlistTarget?.id == video.id) playlistError = YouTube.friendlyError(it)
                }
        }
    }

    fun closePlaylists() {
        choicesJob?.cancel()
        playlistTarget = null
    }

    fun setInPlaylist(video: VideoItem, choice: PlaylistChoice, add: Boolean) {
        fun mark(value: Boolean?) {
            playlistChoices = playlistChoices?.map { if (it.id == choice.id) it.copy(contains = value) else it }
        }
        if (LocalPlaylists.isLocal(choice.id)) {
            if (add) LocalPlaylists.add(choice.id, video) else LocalPlaylists.remove(choice.id, video.id)
            mark(add)
            actionMessage = if (add) str(R.string.player_saved_to, choice.title) else str(R.string.player_removed_from, choice.title)

            if (Account.signedIn) scope.launch {
                val title = choice.title
                val localVideos = LocalPlaylists.videos(choice.id)
                val run = runCatching {
                    var remote = LocalPlaylists.remoteId(choice.id)
                    if (remote == null) {
                        remote = runCatching { InnerTube.playlists().firstOrNull { it.title.trim().equals(title.trim(), ignoreCase = true) }?.id }.getOrNull()
                        if (remote == null) {
                            val seed = localVideos.firstOrNull()?.id ?: video.id
                            remote = InnerTube.createPlaylist(title, "PRIVATE", seed)
                            LocalPlaylists.setRemoteId(choice.id, remote)
                        } else {
                            LocalPlaylists.setRemoteId(choice.id, remote)
                        }
                    }
                    if (add) {
                        runCatching { InnerTube.setInPlaylist(remote, video.id, true) }
                            .getOrThrow()

                        localVideos.filter { it.id != video.id }.forEach { v ->
                            InnerTube.setInPlaylist(remote, v.id, true)
                        }
                    } else {
                        InnerTube.setInPlaylist(remote, video.id, false)
                    }
                }
                run.onSuccess { Account.contentChanged() }
                    .onFailure {
                        AppLog.w(TAG, "local playlist ${choice.id} sync", it)
                        actionMessage = str(R.string.player_playlist_update_failed, title)
                    }
            }
            return
        }
        mark(add)
        scope.launch {
            runCatching { InnerTube.setInPlaylist(choice.id, video.id, add) }
                .onSuccess {
                    actionMessage = if (add) str(R.string.player_saved_to, choice.title) else str(R.string.player_removed_from, choice.title)
                    Account.contentChanged()
                }
                .onFailure {
                    mark(choice.contains)
                    actionMessage = str(R.string.player_playlist_update_failed, choice.title)
                    AppLog.w(TAG, "playlist ${choice.id} ${video.id}", it)
                }
        }
    }

    fun createPlaylist(video: VideoItem, title: String, privacy: String) {
        if (!Account.signedIn) {
            val id = LocalPlaylists.create(title, video)
            playlistChoices = playlistChoices.orEmpty() + PlaylistChoice(id, title, contains = true, privacy = null)
            actionMessage = str(R.string.player_saved_to, title)
            return
        }
        scope.launch {
            runCatching { InnerTube.createPlaylist(title, privacy, video.id) }
                .onSuccess { id ->
                    val made = PlaylistChoice(id, title, contains = true, privacy = privacy)
                    playlistChoices = playlistChoices?.let { list ->
                        val wl = list.takeWhile { it.id == "WL" }
                        wl + made + list.drop(wl.size)
                    }
                    actionMessage = str(R.string.player_saved_to, title)
                    Account.contentChanged()
                }
                .onFailure { actionMessage = str(R.string.player_create_playlist_failed); AppLog.w(TAG, "create playlist", it) }
        }
    }

    fun setQuality(height: Int?) {

        if (current?.id?.let(Downloads::isReady) == true) return
        QualityPreference.set(height)
        val player = controller ?: return
        val item = details?.item ?: current ?: return

        val live = isLive
        val aired = if (live && !atLiveEdge) liveAiredAt(player.currentPosition) else 0L
        val position = if (live) C.TIME_UNSET else player.currentPosition
        val playWhenReady = player.playWhenReady
        val stale = player.windowUidAt(player.currentMediaItemIndex)
        replaceCurrent(player, item, position)
        if (live && aired > 0L) player.reopenLiveAt(player.currentMediaItemIndex, aired, item.id, stale)
        player.playWhenReady = playWhenReady
        val info = StreamCache.get(item.id) ?: return
        details = details?.copy(quality = StreamSelection.pick(info, item.id).playedHeight?.let { "${it}p" })
    }

    val audioTracks: List<AudioTrack> get() = details?.audioTracks.orEmpty()

    val activeAudioTrack: AudioTrack?
        get() {
            val d = details ?: return null
            if (d.audioTracks.size <= 1) return null
            return d.audioTracks.firstOrNull { it.id == d.audioTrackId } ?: d.audioTracks.firstOrNull { it.isOriginal }
        }

    val isDubbedAudio: Boolean get() = activeAudioTrack?.let { !it.isOriginal } == true

    fun setAudioTrack(track: AudioTrack) {
        val item = details?.item ?: current ?: return
        val before = details?.audioTrackId
        AudioTrackPreference.setForVideo(item.id, track)
        details = details?.copy(audioTrackId = track.id)
        if (before == track.id) return
        val player = controller ?: return
        val position = player.currentPosition
        val playWhenReady = player.playWhenReady
        replaceCurrent(player, item, position)
        player.playWhenReady = playWhenReady
    }

    fun refreshAudioTrackForSetting() {
        val d = details ?: return
        if (d.audioTracks.size <= 1) return
        val item = d.item
        val nextId = AudioTrackPreference.resolveTrackId(d.audioTracks)
        if (nextId == null || nextId == d.audioTrackId) return
        details = d.copy(audioTrackId = nextId)
        val player = controller ?: return
        val position = player.currentPosition
        val playWhenReady = player.playWhenReady
        replaceCurrent(player, item, position)
        player.playWhenReady = playWhenReady
    }

    private fun fail(t: Throwable) {
        error = when (t) {
            is PlaybackException -> when (t.errorCode) {
                PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED,
                PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT -> str(R.string.player_error_connection)
                PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS -> str(R.string.player_error_refused)
                else -> str(R.string.player_error_unplayable)
            }
            else -> YouTube.friendlyError(t)
        }
        botCheck = t is org.schabi.newpipe.extractor.exceptions.SignInConfirmNotBotException
        retryOnNetwork = botCheck ||
            (t is PlaybackException && (
                t.errorCode == PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED ||
                    t.errorCode == PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT
                )) ||
            generateSequence(t) { it.cause.takeIf { c -> c !== it } }.any { it is java.io.IOException }
    }

    private var retryOnNetwork = false

    init {
        scope.launch {
            Net.networkUps.drop(1).collectLatest {

                delay(NetworkSettleMs)
                retryAfterNetwork()
            }
        }
    }

    private var networkCameBack = false

    private fun retryAfterNetwork() {
        val item = current ?: return
        if (error == null || !retryOnNetwork) return
        if (wantBackground || wantAside) { networkCameBack = true; return }
        networkCameBack = false
        AppLog.i(TAG, "network back: trying ${item.id} again")
        retry(expand = false)
    }

    fun retry(expand: Boolean = true) = current?.let { item ->
        val resumeAt = positionMs.takeIf { it > 3_000L }
        StreamRecovery.failed = null
        StreamCache.invalidate(item.id)
        scope.launch(Dispatchers.IO) { runCatching { Net.client.connectionPool.evictAll() } }
        current = null
        open(item, expand = expand, startAtMs = resumeAt)
    }

    fun openInYouTube(context: android.content.Context) {
        val item = current ?: return
        val seconds = positionMs / 1000
        val url = YouTube.watchUrl(item.id) + if (seconds > 0) "&t=${seconds}s" else ""
        try {
            context.startActivity(android.content.Intent(android.content.Intent.ACTION_VIEW, android.net.Uri.parse(url)).addFlags(android.content.Intent.FLAG_ACTIVITY_NEW_TASK))
        } catch (_: android.content.ActivityNotFoundException) {
            actionMessage = str(R.string.settings_no_app)
        }
    }

    fun pause() {
        controller?.pause()
    }

    fun togglePlay() {
        val player = controller ?: return

        if (engineOnOther(player)) { if (error != null) retry(expand = false); return }
        if (player.isPlaying) player.pause() else {
            val atEnd = player.playbackState == Player.STATE_ENDED ||
                (upNextCancelledFor == current?.id && durationMs > 0L && positionMs >= durationMs - 600L)
            if (atEnd) {
                upNextCancelledFor = null
                UpNextHold.setHold(false)
                player.seekTo(0)
            }
            if (player.playbackState == Player.STATE_IDLE) player.prepare()
            player.play()
        }
    }

    fun seekBy(deltaMs: Long): Long {
        val player = controller ?: return 0L
        val from = player.currentPosition

        if (isLive && deltaMs > 0 && liveBehindMs <= deltaMs + 2_000L) { goLive(); return positionMs - from }
        seekTo(from + deltaMs)
        return positionMs - from
    }

    fun seekTo(ms: Long) {
        val player = controller ?: return
        if (engineOnOther(player)) return

        if (isLive && ms > positionMs && liveEdgeMs > 0 && ms >= liveEdgeMs - LiveBehindMs / 2) { goLive(play = false); return }
        val max = player.duration.takeIf { it > 0 } ?: Long.MAX_VALUE
        val to = ms.coerceIn(0L, max)

        if (player.isCommandAvailable(Player.COMMAND_SEEK_IN_CURRENT_MEDIA_ITEM)) player.seekTo(to)
        else player.seekTo(player.currentMediaItemIndex, to)
        positionMs = player.currentPosition
    }

    fun previewSpeed(value: Float) {
        val player = controller ?: return
        val s = PlaybackSpeed.snap(value)
        if (player.playbackParameters.speed != s) player.setPlaybackSpeed(s)
        speed = s
    }

    fun commitSpeed(value: Float) {
        if (fastHoldLocked || holdingFast) {
            fastHoldLocked = false
            holdingFast = false
            heldFrom = null
        }
        previewSpeed(value)
        val s = PlaybackSpeed.snap(value)
        if (!PlaybackSpeed.remember) return
        if (PlaybackSpeed.isNormal(s) && !PlaybackSpeed.isNormal(PlaybackSpeed.saved)) PlaybackSpeed.setRemember(false, 1f)
        else PlaybackSpeed.save(s)
    }

    fun toggleRememberSpeed() = PlaybackSpeed.setRemember(!PlaybackSpeed.remember, speed)

    private var aspectFor by mutableStateOf<Pair<String, FullscreenAspect>?>(null)

    val fullscreenAspect: FullscreenAspect
        get() = aspectFor?.takeIf { it.first == current?.id }?.second ?: FullscreenAspectSetting.mode

    fun setFullscreenAspect(aspect: FullscreenAspect) {
        aspectFor = current?.id?.let { it to aspect }
    }

    fun setFullscreenAspectSetting(aspect: FullscreenAspect) {
        FullscreenAspectSetting.set(aspect)
        aspectFor = null
    }

    var holdingFast by mutableStateOf(false)
        private set

    var fastHoldLocked by mutableStateOf(false)
        private set
    private var heldFrom: HeldSpeed? = null
    private class HeldSpeed(val videoId: String?, val speed: Float, val wasPlaying: Boolean)

    fun startFastHold(): Boolean {
        val player = controller ?: return false
        if (holdingFast || fastHoldLocked || player.playbackState == Player.STATE_IDLE || player.playbackState == Player.STATE_ENDED) return false

        if (isLive && atLiveEdge) return false
        heldFrom = HeldSpeed(current?.id, player.playbackParameters.speed, player.playWhenReady)
        player.setPlaybackSpeed(PlaybackSpeed.hold)
        if (!player.playWhenReady) player.play()
        holdingFast = true
        return true
    }

    fun lockFastHold() {
        if (!holdingFast) return
        fastHoldLocked = true
    }

    fun endFastHold() {
        if (fastHoldLocked) {
            holdingFast = false

            if (heldFrom?.videoId != current?.id) {
                fastHoldLocked = false
                heldFrom = null
            }
            return
        }
        val from = heldFrom ?: return
        heldFrom = null
        holdingFast = false
        val player = controller ?: return

        if (from.videoId != current?.id) return
        player.setPlaybackSpeed(from.speed)
        if (!from.wasPlaying) player.pause()
    }

    fun unlockFastHold() {
        val from = heldFrom
        heldFrom = null
        holdingFast = false
        fastHoldLocked = false
        val player = controller ?: return
        if (from == null || from.videoId != current?.id) {
            player.setPlaybackSpeed(PlaybackSpeed.forNewVideo(false))
            return
        }
        player.setPlaybackSpeed(from.speed)
        if (!from.wasPlaying) player.pause()
    }

    fun setAudioOnly(on: Boolean) {
        AudioOnly.set(on)
        if (on) videoStale = true
        applyVideoTrack()
    }

    fun setBackground(background: Boolean) {
        wantBackground = background
        applyVideoTrack()
        if (!background && networkCameBack) retryAfterNetwork()
    }

    private var wantBackground = false

    fun setVideoAside(aside: Boolean) {
        wantAside = aside
        applyVideoTrack()
        if (!aside && networkCameBack) retryAfterNetwork()
    }

    private var wantAside = false

    private fun applyVideoTrack() {
        val off = wantBackground || wantAside || AudioOnly.enabled
        val player = controller ?: return
        if (player.trackSelectionParameters.disabledTrackTypes.contains(androidx.media3.common.C.TRACK_TYPE_VIDEO) == off) return
        AppLog.i(TAG, if (off) "video off (${if (AudioOnly.enabled) "audio only" else if (wantAside) "Shorts" else "background"})" else "video on")
        player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
            .setTrackTypeDisabled(androidx.media3.common.C.TRACK_TYPE_VIDEO, off)
            .build()
    }

    fun retryRelated() {
        val item = current ?: return
        if (item.upcoming) return
        relatedFeed.load(item.id, force = true)
    }

    internal fun onCountryChanged() {
        val item = current ?: return
        if (item.upcoming) return
        relatedFeed.load(item.id, force = true)
    }

    fun close() {
        loadJob?.cancel()
        relatedFeed.reset()
        controller?.run { stop(); clearMediaItems() }
        queue = emptyList()
        upNextCancelledFor = null
        UpNextHold.setHold(false)
        expanded = false
        fullscreen = false
        sheet = null
        current = null
        details = null
        upcoming = null
        liveBehindMs = 0L
        liveChat.clearFor(null)
        captions.clear()
        error = null
        botCheck = false
        loading = false
    }

    internal fun onConnected() {
        syncFromPlayer()
        applyVideoTrack()
        controller?.videoSize?.let(::takeVideoSize)
        pendingStart?.let { pendingStart = null; startPlayback(it); return }
        val player = controller ?: return
        if (player.mediaItemCount == 0 && current == null) { restoreSession(player); return }
        rebuildQueue()
        val playing = player.currentMediaItem ?: return
        if (current != null || playing.mediaId.isBlank()) return
        val meta = playing.mediaMetadata
        val item = VideoItem(
            id = playing.mediaId,
            title = meta.title?.toString().orEmpty(),
            channel = meta.artist?.toString().orEmpty(),
            channelUrl = null,
            thumbnail = meta.artworkUri?.toString(),
            avatar = null,
            durationSec = if (player.isCurrentMediaItemLive) 0L else player.duration.takeIf { it > 0 }?.div(1000) ?: 0L,
            views = -1,
            uploaded = null,
            live = player.isCurrentMediaItemLive,
        )
        current = item

        comments.clearFor(item.id)
        liveChat.clearFor(item.id)
        loadAccountState(item.id)
        loadJob = scope.launch {
            runCatching { YouTube.details(item.id) }.onSuccess {
                details = it; current = it.item; captions.useTracks(it.captions, it.item.id)
                Wrapped.rememberAvatar(it.item.channel, it.item.avatar)
            }
            comments.load(item.id)
        }
    }

    private fun restoreSession(player: MediaController) {
        if (!SavedSession.isLoaded) {

            SavedSession.whenLoaded {
                if (current == null && player.mediaItemCount == 0) restoreSession(player)
            }
            return
        }
        val saved = SavedSession.load().takeIf { it.isNotEmpty() } ?: return
        val items = saved.map {
            VideoItem(
                id = it.id, title = it.title, channel = it.channel, channelUrl = null, thumbnail = it.thumbnail,
                avatar = null, durationSec = it.durationSec, views = -1, uploaded = null,
            ).also { item -> known[item.id] = item }
        }
        AppLog.i(TAG, "restoring ${items.first().id} + ${items.size - 1} queued")

        player.setMediaItems(items.map(::mediaItemFor), 0, ResumeStore.startPositionOrUnset(items.first().id))
        show(items.first(), startPlayback = false)
    }

    private fun engineOnOther(player: Player): Boolean {
        val id = current?.id ?: return false
        val onId = player.currentMediaItem?.mediaId ?: return false
        return onId != id
    }

    private var autoAdvancedFor: String? = null

    internal fun syncFromPlayer() {
        SessionNextBridge.hasNext = { canPlayNext && !isLive }
        SessionNextBridge.onNext = { playNextUp() }
        val player = controller ?: return
        if (engineOnOther(player)) {
            isPlaying = false
            isBuffering = false
            positionMs = 0L
            bufferedMs = 0L
            durationMs = (current?.durationSec ?: 0L) * 1000L
            liveBehindMs = 0L
            liveEdgeMs = 0L
            return
        }
        isPlaying = player.isPlaying

        if (error != null && !botCheck && player.playerError == null && (player.isPlaying || player.playbackState == Player.STATE_READY)) {
            error = null
            retryOnNetwork = false
        }

        isBuffering = player.playbackState == Player.STATE_BUFFERING || (current != null && StreamRecovery.recovering == current?.id)
        positionMs = player.currentPosition.coerceAtLeast(0L)
        bufferedMs = player.bufferedPosition.coerceAtLeast(0L)
        durationMs = player.duration.takeIf { it > 0 } ?: ((current?.durationSec ?: 0L) * 1000L)
        speed = player.playbackParameters.speed
        liveBehindMs = player.liveBehindMs()
        liveEdgeMs = player.liveEdgeMs()
        val curId = current?.id
        if (player.playbackState == Player.STATE_ENDED &&
            AutoNextVideo.on &&
            !isLive &&
            queue.isEmpty() &&
            curId != null &&
            upNextCancelledFor != curId &&
            autoAdvancedFor != curId
        ) {
            val next = nextRelatedVideo()
            if (next != null) {
                autoAdvancedFor = curId
                open(next, expand = false)
                return
            }
        }
        if (videoStale && !AudioOnly.enabled && player.playbackState == Player.STATE_READY &&
            (player.isPlaying || player.currentPosition > 0L) &&
            (android.os.SystemClock.elapsedRealtime() - staleAtMs >= 300L || aspectFromFrames)
        ) {
            firstFrameRendered = true
            videoStale = false
        }
        SharedVideoTexture.onFrameDrawn = if (videoStale && !AudioOnly.enabled) {
            {
                val p = controller
                if (p != null && !engineOnOther(p) && p.playbackState == Player.STATE_READY &&
                    android.os.SystemClock.elapsedRealtime() - staleAtMs >= 80L
                ) {
                    firstFrameRendered = true
                    videoStale = false
                    SharedVideoTexture.onFrameDrawn = null
                }
            }
        } else null
    }

    internal val listener = object : Player.Listener {
        override fun onEvents(player: Player, events: Player.Events) {
            syncFromPlayer()
            if (events.contains(Player.EVENT_TIMELINE_CHANGED) || events.contains(Player.EVENT_MEDIA_ITEM_TRANSITION)) rebuildQueue()
        }

        override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
            if (mediaItem != null) onPlayerMovedTo(mediaItem)
        }

        override fun onVideoSizeChanged(videoSize: VideoSize) = takeVideoSize(videoSize)

        override fun onTracksChanged(tracks: androidx.media3.common.Tracks) {
            controller?.videoSize?.takeIf { it.height > 0 }?.let { describeFormat(it.height, it.width) }
        }

        override fun onRenderedFirstFrame() {
            AppLog.i("MyTubeTime", "first frame +${android.os.SystemClock.elapsedRealtime() - openedAt}ms")
            firstFrameRendered = true
            videoStale = false
            SharedVideoTexture.onFrameDrawn = null
        }

        override fun onPlayerError(e: PlaybackException) {
            val status = (e.cause as? androidx.media3.datasource.HttpDataSource.InvalidResponseCodeException)?.responseCode
            val failedId = controller?.currentMediaItem?.mediaId
            AppLog.w(TAG, "playback error ${e.errorCodeName}${status?.let { " (HTTP $it)" } ?: ""} for $failedId", e)

            val activeId = current?.id ?: return
            if (failedId != null && failedId != activeId) return

            if (StreamRecovery.recovering == activeId) return

            if (e.errorCode == PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS &&
                !Downloads.isReady(activeId) &&
                StreamRecovery.failed?.first != activeId
            ) {
                isBuffering = true
                return
            }
            botCheck = false
            retryOnNetwork = e.errorCode == PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED ||
                e.errorCode == PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT
            error = when (e.errorCode) {
                PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_FAILED,
                PlaybackException.ERROR_CODE_IO_NETWORK_CONNECTION_TIMEOUT -> str(R.string.player_error_connection)
                PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS -> str(R.string.player_error_refused)
                else -> str(R.string.player_error_unplayable)
            }
        }
    }

    private fun takeVideoSize(videoSize: VideoSize) {
        if (videoSize.width <= 0 || videoSize.height <= 0) return
        videoAspect = videoSize.width * videoSize.pixelWidthHeightRatio / videoSize.height
        aspectFromFrames = true

        describeFormat(videoSize.height, videoSize.width)
    }

    private fun describeFormat(height: Int, width: Int = 0) {

        val side = if (width > 0) minOf(width, height) else height
        if (decodedHeight != side) AppLog.i("MyTubeTime", "now ${side}p at +${android.os.SystemClock.elapsedRealtime() - openedAt}ms")
        decodedHeight = side
        val formats = controller?.currentTracks?.groups.orEmpty()
            .filter { it.type == androidx.media3.common.C.TRACK_TYPE_VIDEO }
            .flatMap { g -> (0 until g.length).map { g.getTrackFormat(it) } }
        val format = formats.firstOrNull { it.height == height }
        if (format == null) { playingFormat = "${height}p"; return }
        run {
            val codec = when {
                format.codecs?.startsWith("avc") == true -> "H.264"
                format.codecs?.startsWith("vp9") == true || format.codecs?.startsWith("vp09") == true -> "VP9"
                format.codecs?.startsWith("av01") == true -> "AV1"
                else -> format.codecs ?: format.sampleMimeType ?: "?"
            }
            val auto = if (formats.size > 1) str(R.string.player_quality_auto) else null
            playingFormat = listOfNotNull(auto, "${format.width}×${format.height}", codec, format.id?.substringAfterLast(":")?.let { "itag $it" }).joinToString(" · ")
        }
    }
}

@Composable
fun rememberPlayerState(): PlayerState {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val state = remember { PlayerState(scope) }
    DisposableEffect(context) {

        val app = context.applicationContext
        val token = SessionToken(app, ComponentName(app, PlaybackService::class.java))
        val future = MediaController.Builder(app, token).buildAsync()
        future.addListener({
            runCatching { future.get() }.getOrNull()?.let { controller ->
                state.controller = controller
                controller.addListener(state.listener)
                state.onConnected()
            }
        }, ContextCompat.getMainExecutor(context))
        onDispose {
            state.controller?.removeListener(state.listener)
            MediaController.releaseFuture(future)
            state.controller = null
        }
    }

    LaunchedEffect(state.isPlaying, state.isLive) {
        while (isActive && (state.isPlaying || state.isLive)) {
            state.syncFromPlayer()
            delay(if (state.upNextCountdown != null) 80 else if (state.isPlaying) 250 else 1_000)
        }
    }
    return state
}

enum class PlayerSheet { Quality, Speed, Audio, Comments, Queue, Captions, Transcript, Chat }

val PlayerSheet?.isPanel: Boolean get() = this == PlayerSheet.Comments || this == PlayerSheet.Transcript || this == PlayerSheet.Chat

@androidx.compose.runtime.Immutable
data class Upcoming(val id: String, val startsAt: Long)

private const val NetworkSettleMs = 1_500L

internal const val StuckAfterMs = 20_000L

internal const val UpNextWindowMs = 8_000L
internal const val UpNextMinVideoMs = 15_000L

data class UpNextCountdown(val remainingMs: Long, val secondsLeft: Int, val progress: Float)

internal fun upNextCountdown(
    positionMs: Long,
    durationMs: Long,
    hasNext: Boolean,
    isPlaying: Boolean,
    cancelled: Boolean,
): UpNextCountdown? {
    if (!hasNext || !isPlaying || cancelled || durationMs < UpNextMinVideoMs) return null
    val rem = durationMs - positionMs
    if (rem !in 1L..UpNextWindowMs) return null
    val secs = ((rem + 999L) / 1000L).toInt().coerceIn(1, (UpNextWindowMs / 1000L).toInt())
    return UpNextCountdown(rem, secs, (rem.toFloat() / UpNextWindowMs).coerceIn(0f, 1f))
}

internal fun <T> reorderList(items: List<T>, from: Int, to: Int): List<T>? {
    if (from == to || from !in items.indices || to !in items.indices) return null
    return items.toMutableList().apply { add(to, removeAt(from)) }
}

internal fun queueTotalDurationSec(items: List<VideoItem>): Long =
    items.sumOf { it.durationSec.coerceAtLeast(0L) }

private const val TAG = "MyTube"
