package com.hiaashuu.yootube

import android.app.ActivityManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Handler
import android.os.Looper
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.media3.common.PlaybackException
import androidx.media3.common.StreamKey
import androidx.media3.exoplayer.hls.HlsMediaSource
import androidx.media3.exoplayer.upstream.ParsingLoadable
import androidx.media3.common.ForwardingPlayer
import androidx.media3.common.Timeline
import androidx.media3.common.Player
import androidx.annotation.OptIn
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.MediaMetadata
import androidx.media3.common.util.UnstableApi
import androidx.media3.datasource.DataSource
import androidx.media3.datasource.DefaultDataSource
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.ExoPlayer
import androidx.media3.exoplayer.dash.DashMediaSource
import androidx.media3.exoplayer.dash.manifest.AdaptationSet
import androidx.media3.exoplayer.dash.manifest.DashManifest
import androidx.media3.exoplayer.dash.manifest.DashManifestParser
import androidx.media3.exoplayer.dash.manifest.Period
import androidx.media3.exoplayer.DefaultLoadControl
import androidx.media3.exoplayer.LoadControl
import androidx.media3.exoplayer.analytics.PlayerId
import androidx.media3.exoplayer.source.TrackGroupArray
import androidx.media3.exoplayer.trackselection.ExoTrackSelection
import androidx.media3.exoplayer.upstream.Allocator
import androidx.media3.exoplayer.trackselection.AdaptiveTrackSelection
import androidx.media3.exoplayer.trackselection.DefaultTrackSelector
import androidx.media3.exoplayer.drm.DrmSessionManagerProvider
import androidx.media3.exoplayer.source.DefaultMediaSourceFactory
import androidx.media3.exoplayer.source.MediaSource
import androidx.media3.exoplayer.source.MergingMediaSource
import androidx.media3.exoplayer.source.ProgressiveMediaSource
import androidx.media3.exoplayer.upstream.LoadErrorHandlingPolicy
import androidx.media3.session.MediaSession
import androidx.media3.session.MediaSessionService
import com.google.common.util.concurrent.ListenableFuture
import com.google.common.util.concurrent.MoreExecutors
import org.schabi.newpipe.extractor.services.youtube.dashmanifestcreators.YoutubeProgressiveDashManifestCreator
import org.schabi.newpipe.extractor.stream.Stream
import java.io.ByteArrayInputStream
import java.util.concurrent.Executors

@OptIn(UnstableApi::class)
class PlaybackService : MediaSessionService() {
    companion object {

        @Volatile var playing = false
    }

    private var session: MediaSession? = null
    private val resolver = MoreExecutors.listeningDecorator(Executors.newFixedThreadPool(2))

    override fun onCreate() {
        super.onCreate()

        val sources = YouTubeMediaSourceFactory(this)
        val player = ExoPlayer.Builder(this, SyncedRenderersFactory(this))
            .setMediaSourceFactory(sources)

            .setTrackSelector(
                DefaultTrackSelector(
                    this,
                    AdaptiveTrackSelection.Factory(
                         10_000,
                         25_000,
                         25_000,
                         0.75f,
                    ),
                ).apply {

                    setParameters(
                        buildUponParameters()
                            .setAllowVideoMixedDecoderSupportAdaptiveness(true)
                            .setAllowVideoNonSeamlessAdaptiveness(true),
                    )
                },
            )
            .setLoadControl(MemoryBudgetLoadControl(this))
            .setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
                    .build(),
                 true,
            )
            .setHandleAudioBecomingNoisy(true)

            .setWakeMode(C.WAKE_MODE_NETWORK)
            .setSeekBackIncrementMs(SeekStep.ms)
            .setSeekForwardIncrementMs(SeekStep.ms)
            .build()
        val openApp = PendingIntent.getActivity(
            this, 0,
            Intent(this, MainActivity::class.java).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        )
        player.setVideoFrameMetadataListener { _, releaseTimeNs, _, _ -> AvSync.onFrameReleased(releaseTimeNs) }

        player.addAnalyticsListener(PlaybackDiagnostics(player))
        player.addListener(SponsorSkipper(player))
        player.addListener(SpeedKeeper(player))
        liveGuard = LiveGuard(player).also(player::addListener)

        if (AudioOnly.enabled) {
            player.trackSelectionParameters = player.trackSelectionParameters.buildUpon()
                .setTrackTypeDisabled(C.TRACK_TYPE_VIDEO, true)
                .build()
        }

        player.addListener(DecoderStepDown(player, sources))
        player.addListener(StreamRecoverer(player, sources, resolver))
        resumeSaver = ResumeSaver(player).also(player::addListener)
        player.addListener(SessionSaver())
        watchTime = WatchTimeReporter(player).also(player::addListener)
        live = LiveActivity(this, player, resolver)
        widgets = WidgetBridge(this, player)
        UpNextHold.bind(player)
        SleepTimer.bind(player)
        val sessionPlayer = object : ForwardingPlayer(player) {
            private fun canSkipNext(): Boolean =
                super.hasNextMediaItem() || SessionNextBridge.hasNext()

            override fun getAvailableCommands(): Player.Commands {
                val base = super.getAvailableCommands()
                return if (!canSkipNext()) base
                else base.buildUpon()
                    .add(Player.COMMAND_SEEK_TO_NEXT)
                    .add(Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM)
                    .build()
            }

            override fun isCommandAvailable(command: Int): Boolean =
                if ((command == Player.COMMAND_SEEK_TO_NEXT || command == Player.COMMAND_SEEK_TO_NEXT_MEDIA_ITEM) && canSkipNext()) true
                else super.isCommandAvailable(command)

            override fun hasNextMediaItem(): Boolean = canSkipNext()

            override fun seekToNext() {
                if (super.hasNextMediaItem()) super.seekToNext()
                else SessionNextBridge.triggerNext()
            }

            override fun seekToNextMediaItem() {
                if (super.hasNextMediaItem()) super.seekToNextMediaItem()
                else SessionNextBridge.triggerNext()
            }
        }
        session = MediaSession.Builder(this, sessionPlayer)
            .setSessionActivity(openApp)
            .setCallback(SessionCallback())
            .build()
    }

    override fun onGetSession(controllerInfo: MediaSession.ControllerInfo): MediaSession? = session

    override fun onTaskRemoved(rootIntent: Intent?) {

        val open = MainActivity.openTaskId()
        if (open != null && getSystemService(ActivityManager::class.java).appTasks.any { it.taskInfo.taskId == open }) {
            AppLog.i("MyTube", "an older window's task was removed; still open in task $open, playing on")
            return
        }

        AppLog.i("MyTube", "task removed: pausing and stopping")
        pauseAllPlayersAndStopSelf()
    }

    private var resumeSaver: ResumeSaver? = null
    private var liveGuard: LiveGuard? = null
    private var watchTime: WatchTimeReporter? = null
    private var live: LiveActivity? = null
    private var widgets: WidgetBridge? = null

    override fun onDestroy() {
        playing = false
        UpNextHold.unbind()
        SleepTimer.unbind()
        liveGuard?.release()
        resumeSaver?.saveNow()
        watchTime?.finish()
        live?.release()
        widgets?.release()
        session?.run {
            player.release()
            release()
        }
        session = null
        resolver.shutdown()
        super.onDestroy()
    }

    private inner class SessionCallback : MediaSession.Callback {
        override fun onAddMediaItems(
            mediaSession: MediaSession,
            controller: MediaSession.ControllerInfo,
            mediaItems: MutableList<MediaItem>,
        ): ListenableFuture<MutableList<MediaItem>> = resolver.submit<MutableList<MediaItem>> {
            mediaItems.map { item ->

                val info = if (Downloads.isReady(item.mediaId)) null else try {
                    BotCheck.withoutWaiting(item.mediaId) { StreamCache.getOrLoad(item.mediaId) }
                } catch (e: Exception) {
                    AppLog.w("MyTube", "queued ${item.mediaId} unresolved (${e.javaClass.simpleName}); loads when it plays")
                    null
                }
                item.buildUpon()
                    .setUri(YouTube.watchUrl(item.mediaId))
                    .setMediaMetadata(
                        item.mediaMetadata.buildUpon()
                            .setTitle(item.mediaMetadata.title ?: info?.name)
                            .setArtist(item.mediaMetadata.artist ?: info?.uploaderName)

                            .setDurationMs(item.mediaMetadata.durationMs ?: info?.duration?.takeIf { it > 0 }?.times(1000))
                            .setMediaType(MediaMetadata.MEDIA_TYPE_VIDEO)
                            .build(),
                    )
                    .build()
            }.toMutableList()
        }
    }
}

object StreamRecovery {

    var recovering by mutableStateOf<String?>(null)
        internal set

    var failed by mutableStateOf<Pair<String, Throwable>?>(null)
        internal set
}

@OptIn(UnstableApi::class)
object UpNextHold {
    private val main = Handler(Looper.getMainLooper())
    @Volatile private var player: ExoPlayer? = null
    @Volatile private var held = false

    internal fun bind(exo: ExoPlayer) {
        player = exo
        exo.pauseAtEndOfMediaItems = held
    }

    internal fun unbind() {
        player = null
        held = false
    }

    fun setHold(hold: Boolean) {
        held = hold
        main.post { player?.pauseAtEndOfMediaItems = hold }
    }
}

object SessionNextBridge {
    private val main = Handler(Looper.getMainLooper())
    @Volatile var hasNext: () -> Boolean = { false }
    @Volatile var onNext: (() -> Unit)? = null

    fun triggerNext() {
        main.post { onNext?.invoke() }
    }
}

@OptIn(UnstableApi::class)
object SleepTimer {
    private val main = Handler(Looper.getMainLooper())
    @Volatile private var player: ExoPlayer? = null
    private var runnable: Runnable? = null

    private var fade: Runnable? = null

    private const val FADE_MS = 4_000L

    var minutes by mutableIntStateOf(0)
        private set

    var atEndOfVideo by mutableStateOf(false)
        private set

    internal fun bind(exo: ExoPlayer) {
        player = exo
    }

    internal fun unbind() {
        player = null
        clear()
    }

    fun set(minutes: Int) {
        clear()
        if (minutes <= 0) return
        this.minutes = minutes
        val r = Runnable { startFade() }
        runnable = r

        main.postDelayed(r, (minutes * 60_000L - FADE_MS).coerceAtLeast(0L))
    }

    private fun startFade() {
        val exo = player ?: return clear()
        val ticks = 20
        var i = 0
        val step = object : Runnable {
            override fun run() {
                val playing = player ?: return
                i++
                playing.volume = (1f - i.toFloat() / ticks).coerceIn(0f, 1f)
                if (i >= ticks) {
                    playing.pause()
                    playing.volume = 1f
                    fade = null
                    clear()
                } else main.postDelayed(this, FADE_MS / ticks)
            }
        }
        fade = step
        main.post(step)
    }

    fun setEndOfVideo(on: Boolean) {
        clear()
        atEndOfVideo = on
        main.post { player?.pauseAtEndOfMediaItems = on }
    }

    fun clear() {
        runnable?.let(main::removeCallbacks)
        runnable = null
        fade?.let(main::removeCallbacks)
        fade = null
        player?.volume = 1f
        if (minutes != 0) minutes = 0
        if (atEndOfVideo) {
            atEndOfVideo = false
            main.post { player?.pauseAtEndOfMediaItems = false }
        }
    }
}

@OptIn(UnstableApi::class)
private class StreamRecoverer(
    private val player: ExoPlayer,
    private val sources: MediaSource.Factory,
    private val resolver: java.util.concurrent.Executor,
) : Player.Listener {
    private val main = Handler(Looper.getMainLooper())
    private var lastId: String? = null
    private var lastPositionMs = 0L
    private var lastAt = 0L
    private var attemptsAtSpot = 0
    private var pendingRetry: Runnable? = null

    override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
        if (mediaItem?.mediaId != lastId) {
            pendingRetry?.let(main::removeCallbacks)
            pendingRetry = null
            lastId?.let { if (StreamRecovery.recovering == it) StreamRecovery.recovering = null }
            lastId = null
            lastPositionMs = 0L
            lastAt = 0L
            attemptsAtSpot = 0
        }
    }

    override fun onPlayerError(error: PlaybackException) {
        val item = player.currentMediaItem ?: return
        val id = item.mediaId

        val live = player.isCurrentMediaItemLive || StreamCache.isLive(id)

        val atEdge = live && player.playWhenReady && (LiveEdgeWatch.recent(id) ?: player.liveBehindMs()) < LiveBehindMs
        val aired = if (live && !atEdge) player.liveAiredAtMs() else 0L
        val now = android.os.SystemClock.elapsedRealtime()

        if (Downloads.isReady(id)) return
        val unresolved = StreamCache.get(id) == null
        if (error.errorCode != PlaybackException.ERROR_CODE_IO_BAD_HTTP_STATUS && !unresolved) return
        val position = player.currentPosition
        val sameSpot = id == lastId &&
            now - lastAt < SPOT_WINDOW_MS &&
            (live || position < lastPositionMs + PROGRESS_MS)
        if (!sameSpot) {
            attemptsAtSpot = 0
        } else if (attemptsAtSpot >= MAX_ATTEMPTS) {
            AppLog.w("MyTube", "stream refused $attemptsAtSpot times for $id at ${position / 1000}s; giving up")
            StreamRecovery.recovering = null
            StreamRecovery.failed = id to error
            return
        }
        attemptsAtSpot++
        val attempt = attemptsAtSpot
        val delayMs = when (attempt) {
            1 -> 0L
            2 -> 800L
            else -> 1_800L
        }
        val evictConnections = attempt >= 2 || (id == lastId && now - lastAt >= SPOT_WINDOW_MS)
        lastId = id
        lastPositionMs = position
        lastAt = now
        AppLog.i(
            "MyTube",
            if (unresolved) "no links yet for $id (queued unresolved); extracting"
            else "stream refused for $id (attempt $attempt/$MAX_ATTEMPTS); re-extracting and resuming at ${position / 1000}s",
        )
        pendingRetry?.let(main::removeCallbacks)
        StreamRecovery.failed = null
        StreamRecovery.recovering = id
        StreamCache.invalidate(id)
        val task = Runnable {
            pendingRetry = null
            if (player.currentMediaItem?.mediaId != id) {
                if (StreamRecovery.recovering == id) StreamRecovery.recovering = null
                return@Runnable
            }
            resolver.execute {
                if (evictConnections) {
                    runCatching { Net.client.connectionPool.evictAll() }
                }
                val result = runCatching {
                    BotCheck.retryingBlocking(id) {
                        Net.onceMoreAfterStall("links for $id") { StreamCache.getOrLoad(id) }
                    }
                }
                main.post {

                    if (player.currentMediaItem?.mediaId != id || player.playerError == null) {
                        if (StreamRecovery.recovering == id) StreamRecovery.recovering = null
                        return@post
                    }
                    StreamRecovery.recovering = null
                    result

                        .onSuccess { if (live || StreamCache.isLive(id)) resumeLive(item, aired) else resume(item, position) }
                        .onFailure {
                            AppLog.w("MyTube", "re-extracting $id failed (attempt $attempt/$MAX_ATTEMPTS)", it)
                            StreamRecovery.failed = id to it
                        }
                }
            }
        }
        if (delayMs > 0L) {
            pendingRetry = task
            main.postDelayed(task, delayMs)
        } else {
            task.run()
        }
    }

    private fun resume(item: MediaItem, positionMs: Long) {
        val index = player.currentMediaItemIndex
        player.addMediaSource(index + 1, sources.createMediaSource(item))
        player.removeMediaItem(index)
        player.seekTo(index, positionMs)
        player.prepare()
    }

    private fun resumeLive(item: MediaItem, aired: Long) {
        val index = player.currentMediaItemIndex
        val stale = player.windowUidAt(index)
        player.addMediaSource(index + 1, sources.createMediaSource(item))
        player.removeMediaItem(index)
        player.reopenLiveAt(index, aired, item.mediaId, stale)
        player.prepare()
    }

    private companion object {
        const val PROGRESS_MS = 30_000L
        const val SPOT_WINDOW_MS = 60_000L
        const val MAX_ATTEMPTS = 3
    }
}

@OptIn(UnstableApi::class)
private class DecoderStepDown(
    private val player: ExoPlayer,
    private val sources: MediaSource.Factory,
) : Player.Listener {
    private var stepping: String? = null

    override fun onPlayerError(error: PlaybackException) {

        stepping?.let { if (StreamRecovery.recovering == it) StreamRecovery.recovering = null }
        stepping = null
        if (error.errorCode != PlaybackException.ERROR_CODE_DECODER_INIT_FAILED) return
        val format = (error as? androidx.media3.exoplayer.ExoPlaybackException)?.rendererFormat ?: return
        if (format.sampleMimeType?.startsWith("video/") != true) return
        val item = player.currentMediaItem ?: return

        if (Downloads.isReady(item.mediaId) || StreamCache.get(item.mediaId) == null) return
        val fps = format.frameRate.takeIf { it > 0 }?.let { kotlin.math.round(it).toInt() } ?: 30
        val side = if (format.width > 0 && format.height > 0) minOf(format.width, format.height) else format.height
        if (!DecoderLimits.noteFailed(side, fps)) {
            AppLog.w("MyTube", "decoder wouldn't start ${format.height}p$fps for ${item.mediaId}; nothing smaller left to try")
            return
        }
        val position = player.currentPosition

        val live = player.isCurrentMediaItemLive || StreamCache.isLive(item.mediaId)
        val aired = if (live && player.liveBehindMs() >= LiveBehindMs) player.liveAiredAtMs() else 0L
        AppLog.w("MyTube", "decoder wouldn't start ${format.height}p$fps (${format.codecs}) for ${item.mediaId}; stepping down at ${position / 1000}s")
        stepping = item.mediaId
        StreamRecovery.failed = null
        StreamRecovery.recovering = item.mediaId
        val index = player.currentMediaItemIndex
        val stale = player.windowUidAt(index)
        player.addMediaSource(index + 1, sources.createMediaSource(item))
        player.removeMediaItem(index)
        if (live) player.reopenLiveAt(index, aired, item.mediaId, stale) else player.seekTo(index, position)
        player.prepare()
    }

    override fun onPlaybackStateChanged(state: Int) {

        if (state == Player.STATE_READY || state == Player.STATE_ENDED || (state == Player.STATE_IDLE && player.playerError == null)) done()
    }

    override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
        if (mediaItem?.mediaId != stepping) done()
    }

    private fun done() {
        val id = stepping ?: return
        stepping = null
        if (StreamRecovery.recovering == id) StreamRecovery.recovering = null
    }
}

@OptIn(UnstableApi::class)
private class WatchTimeReporter(private val player: ExoPlayer) : Player.Listener {
    private val main = Handler(Looper.getMainLooper())
    private val io = Executors.newSingleThreadExecutor()
    private var videoId: String? = null
    private var session: InnerTube.WatchSession? = null
    private var startedAt = 0L

    private val starts = ArrayList<Double>()
    private val ends = ArrayList<Double>()

    private var stretchFrom: Long? = null
    private var pings = 0
    private val tick = Runnable { onTick() }

    private var live = false

    override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
        val id = mediaItem?.mediaId?.ifBlank { null }

        if (id == videoId) return
        finish()
        videoId = id
        if (id == null || !Account.signedIn) return
        startedAt = android.os.SystemClock.elapsedRealtime()
        live = StreamCache.isLive(id)
        if (player.isPlaying && !live) startStretch()
        io.execute {
            val started = runCatching { InnerTube.startWatch(id) }
                .onFailure { AppLog.w("MyTube", "watch start for $id", it) }.getOrNull()
            main.post { if (videoId == id) session = started }
        }
    }

    override fun onIsPlayingChanged(isPlaying: Boolean) {

        if (!live && player.isCurrentMediaItemLive && player.currentMediaItem?.mediaId == videoId) {
            live = true
            stretchFrom = null
            starts.clear(); ends.clear()
            main.removeCallbacks(tick)
        }
        if (videoId == null || !Account.signedIn || live) return
        if (isPlaying) {
            startStretch()
        } else {
            endStretch(player.currentPosition)
            send(playing = false, final = false)
        }
    }

    override fun onPositionDiscontinuity(oldPosition: Player.PositionInfo, newPosition: Player.PositionInfo, reason: Int) {
        if (stretchFrom == null) return
        endStretch(oldPosition.positionMs)

        if (oldPosition.mediaItemIndex == newPosition.mediaItemIndex && player.isPlaying) stretchFrom = newPosition.positionMs
    }

    fun finish() {
        main.removeCallbacks(tick)
        if (stretchFrom != null && player.currentMediaItem?.mediaId == videoId) endStretch(player.currentPosition)
        stretchFrom = null
        send(playing = false, final = true)
        videoId = null
        session = null
        starts.clear(); ends.clear()
        pings = 0
        live = false
    }

    private fun startStretch() {
        stretchFrom = player.currentPosition
        schedule()
    }

    private fun endStretch(atMs: Long) {
        val from = stretchFrom ?: return
        stretchFrom = null
        main.removeCallbacks(tick)
        if (atMs > from + 250) { starts += from / 1000.0; ends += atMs / 1000.0 }
    }

    private fun schedule() {
        main.removeCallbacks(tick)
        main.postDelayed(tick, PING_DELAYS_MS.getOrElse(pings) { PING_DELAYS_MS.last() })
    }

    private fun onTick() {
        if (!player.isPlaying) return
        val now = player.currentPosition
        endStretch(now)
        stretchFrom = now
        send(playing = true, final = false)
        schedule()
    }

    private fun send(playing: Boolean, final: Boolean) {
        if (live) return
        val s = session ?: return
        if (starts.isEmpty() && !final) return
        pings++
        val position = player.currentPosition / 1000.0
        val elapsed = (android.os.SystemClock.elapsedRealtime() - startedAt) / 1000.0
        val st = starts.toList()
        val et = ends.toList()
        starts.clear(); ends.clear()
        io.execute {
            runCatching { InnerTube.pingWatchtime(s, position, st, et, playing, elapsed, final) }
                .onFailure { AppLog.w("MyTube", "watch time for ${s.videoId}", it) }
        }
    }

    private companion object {
        val PING_DELAYS_MS = longArrayOf(10_000, 10_000, 10_000, 40_000).toList()
    }
}

@OptIn(UnstableApi::class)
private class MemoryBudgetLoadControl(
    context: Context,
    private val budgetBytes: Long = context.getSystemService(ActivityManager::class.java)
        .largeMemoryClass * 1024L * 1024L * 60 / 100,
    private val inner: DefaultLoadControl = DefaultLoadControl.Builder()
        .setBufferDurationsMs(MIN_AHEAD_MS, Int.MAX_VALUE, 1_000, 2_000)
        .setBackBuffer(BACK_BUFFER_MS,  true)
        .setTargetBufferBytes(budgetBytes.toInt())
        .build(),
) : LoadControl {

    override fun onPrepared(playerId: PlayerId) = inner.onPrepared(playerId)
    override fun onTracksSelected(
        parameters: LoadControl.Parameters,
        trackGroups: TrackGroupArray,
        trackSelections: Array<out ExoTrackSelection?>,
    ) = inner.onTracksSelected(parameters, trackGroups, trackSelections)
    override fun onStopped(playerId: PlayerId) = inner.onStopped(playerId)
    override fun onReleased(playerId: PlayerId) = inner.onReleased(playerId)
    override fun getAllocator(playerId: PlayerId): Allocator = inner.getAllocator(playerId)
    override fun getBackBufferDurationUs(playerId: PlayerId) = inner.getBackBufferDurationUs(playerId)
    override fun retainBackBufferFromKeyframe(playerId: PlayerId) =
        inner.retainBackBufferFromKeyframe(playerId)
    override fun shouldStartPlayback(parameters: LoadControl.Parameters) =
        inner.shouldStartPlayback(parameters)
    override fun shouldContinuePreloading(
        playerId: PlayerId,
        timeline: Timeline,
        mediaPeriodId: MediaSource.MediaPeriodId,
        bufferedDurationUs: Long,
    ) = inner.shouldContinuePreloading(playerId, timeline, mediaPeriodId, bufferedDurationUs)

    override fun shouldContinueLoading(parameters: LoadControl.Parameters): Boolean {

        val minAheadUs = (MIN_AHEAD_MS * 1_000L * maxOf(1f, parameters.playbackSpeed)).toLong()
        if (parameters.bufferedDurationUs < minAheadUs) return true
        return inner.getAllocator(parameters.playerId).totalBytesAllocated < budgetBytes
    }

    companion object {
        const val MIN_AHEAD_MS = 15_000
        const val BACK_BUFFER_MS = 3 * 60_000
    }
}

private class SpeedKeeper(private val player: ExoPlayer) : Player.Listener {
    private var videoId: String? = null

    override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
        val id = mediaItem?.mediaId?.ifBlank { null } ?: return
        if (id == videoId) return
        videoId = id

        val music = StreamCache.get(id)?.let(YouTube::isMusic) ?: Downloads.isMusic(id) ?: false

        val speed = if (StreamCache.isLive(id)) 1f else PlaybackSpeed.forNewVideo(music)
        player.setPlaybackSpeed(speed)
        if (music) AppLog.i("MyTube", "speed for $id: ${speed}× (music)")
    }
}

@OptIn(UnstableApi::class)
private class SponsorSkipper(private val player: ExoPlayer) : Player.Listener {
    private val main = Handler(Looper.getMainLooper())
    private val io = Executors.newSingleThreadExecutor()

    override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
        val id = mediaItem?.mediaId?.takeIf { it.isNotBlank() } ?: return

        if (StreamCache.isLive(id)) return
        io.execute {
            val segments = SponsorBlock.fetch(id)
            main.post {
                SponsorBlock.forUi[id] = segments

                if (player.currentMediaItem?.mediaId != id) return@post
                val index = player.currentMediaItemIndex
                segments.forEach { segment ->
                    player.createMessage { _, _ -> skip(id, segment) }
                        .setLooper(Looper.getMainLooper())
                        .setPosition(index, segment.startMs)
                        .send()
                }
            }
        }
    }

    private fun skip(videoId: String, segment: SponsorBlock.Segment) {

        if (!SponsorBlock.enabled || segment.action != SponsorBlock.Action.Auto) return
        if (player.currentMediaItem?.mediaId != videoId) return
        if (player.currentPosition > segment.endMs - 500) return
        AppLog.i("MyTube", "SponsorBlock: skipping ${segment.category.key} ${segment.startMs}-${segment.endMs} in $videoId")
        ramp(from = 1f, to = 0f, durationMs = 300) {
            player.seekTo(segment.endMs)
            SponsorBlock.recordSaved(segment.lengthMs)
            SponsorBlock.lastSkip = SponsorBlock.Skip(videoId, segment)
            ramp(from = 0f, to = 1f, durationMs = 450) {}
        }
    }

    private fun ramp(from: Float, to: Float, durationMs: Long, then: () -> Unit) {
        val start = android.os.SystemClock.uptimeMillis()
        val step = object : Runnable {
            override fun run() {
                val t = ((android.os.SystemClock.uptimeMillis() - start).toFloat() / durationMs).coerceIn(0f, 1f)
                player.volume = from + (to - from) * t
                if (t < 1f) main.postDelayed(this, 16) else then()
            }
        }
        main.post(step)
    }
}

@OptIn(UnstableApi::class)
internal class YouTubeMediaSourceFactory(context: Context) : MediaSource.Factory {
    private val dataSourceFactory: DataSource.Factory = DefaultDataSource.Factory(
        context,
        OkHttpDataSource.Factory(Net.client).setUserAgent(Net.USER_AGENT),
    )
    private val fallback = DefaultMediaSourceFactory(dataSourceFactory)

    override fun setDrmSessionManagerProvider(provider: DrmSessionManagerProvider): MediaSource.Factory =
        apply { fallback.setDrmSessionManagerProvider(provider) }

    override fun setLoadErrorHandlingPolicy(policy: LoadErrorHandlingPolicy): MediaSource.Factory =
        apply { fallback.setLoadErrorHandlingPolicy(policy) }

    override fun getSupportedTypes(): IntArray = fallback.supportedTypes

    override fun createMediaSource(mediaItem: MediaItem): MediaSource {

        Downloads.mediaSource(mediaItem)?.let { return it }
        val info = StreamCache.get(mediaItem.mediaId) ?: return fallback.createMediaSource(mediaItem)
        if (StreamSelection.isLive(info)) return liveSource(info, mediaItem)
        val postLive = info.streamType == org.schabi.newpipe.extractor.stream.StreamType.POST_LIVE_STREAM
        val picked = StreamSelection.pick(info, mediaItem.mediaId)
        val trackNote = picked.audio?.audioTrackId?.let { " [$it]" }.orEmpty()

        if (postLive && info.dashMpdUrl.isNotBlank() &&
            (picked.video == null || picked.audio == null || PostLiveManifests.cached(picked.video) == null || PostLiveManifests.cached(picked.audio) == null)
        ) {
            AppLog.i("MyTube", "media source ${mediaItem.mediaId}: YouTube's manifest (live stream that just ended)")
            return DashMediaSource.Factory(dataSourceFactory).createMediaSource(
                mediaItem.buildUpon().setUri(info.dashMpdUrl).setMimeType(androidx.media3.common.MimeTypes.APPLICATION_MPD).build(),
            )
        }

        if (QualityPreference.height == null && picked.audio != null) {
            val adaptive = adaptiveVideo(info, mediaItem)
            if (adaptive != null) {
                val auto = AdaptiveStream.choice()
                AppLog.i("MyTube", "media source ${mediaItem.mediaId}: adaptive video ${StreamSelection.autoLadder(info).joinToString("/") { "${it.height}" }}p (Auto ${auto.height}p, ${auto.reason}) + audio itag ${picked.audio.itag}$trackNote")
                return MergingMediaSource(true, true, adaptive, source(picked.audio, info.duration, mediaItem))
            }
        }
        AppLog.i(
            "MyTube",
            "media source ${mediaItem.mediaId}: " + if (picked.usesSeparate) "video itag ${picked.video?.itag} (${picked.video?.height}p) + audio itag ${picked.audio?.itag}$trackNote"
            else "combined fallback itag ${picked.muxed?.itag} (${picked.muxed?.height}p); video=${picked.video != null} audio=${picked.audio != null}; " +
                "audio offered: " + info.audioStreams.joinToString { "${it.itag}/${it.format}/${it.deliveryMethod}/url=${it.isUrl}/${it.audioTrackType}" },
        )
        val video = picked.video
        val audio = picked.audio
        return when {
            video != null && audio != null -> MergingMediaSource(
                 true,
                 true,
                source(video, info.duration, mediaItem),
                source(audio, info.duration, mediaItem),
            )
            picked.muxed != null -> source(picked.muxed, info.duration, mediaItem)

            else -> fallback.createMediaSource(mediaItem)
        }
    }

    private fun liveSource(info: org.schabi.newpipe.extractor.stream.StreamInfo, mediaItem: MediaItem): MediaSource {
        val segmentSec = (info.videoOnlyStreams + info.audioStreams).firstNotNullOfOrNull { it.itagItem?.targetDurationSec?.takeIf { s -> s > 0 } } ?: 5
        val config = MediaItem.LiveConfiguration.Builder()
            .setTargetOffsetMs(segmentSec * LiveOffsetSegments * 1000L + 1_000L)
            .build()
        val height = QualityPreference.height
        val autoCap = if (height == null) AdaptiveStream.ceiling() else null
        val quality = height?.let { "${it}p" } ?: "Auto up to ${autoCap}p (${AdaptiveStream.choice().reason})"
        if (info.hlsUrl.isNotBlank()) {
            AppLog.i("MyTube", "media source ${mediaItem.mediaId}: live, YouTube's HLS playlist (${segmentSec}s segments, ${config.targetOffsetMs / 1000}s behind the edge, $quality)")
            return HlsMediaSource.Factory(dataSourceFactory)
                .setPlaylistParserFactory(LiveHlsParsers(height, autoCap))
                .createMediaSource(
                    mediaItem.buildUpon().setUri(info.hlsUrl).setMimeType(androidx.media3.common.MimeTypes.APPLICATION_M3U8).setLiveConfiguration(config).build(),
                )
        }
        AppLog.i("MyTube", "media source ${mediaItem.mediaId}: live, YouTube's DASH manifest (no HLS; ${segmentSec}s segments, $quality)")
        return DashMediaSource.Factory(dataSourceFactory)
            .setManifestParser(LiveQualityParser(height, autoCap))
            .createMediaSource(
                mediaItem.buildUpon().setUri(info.dashMpdUrl).setMimeType(androidx.media3.common.MimeTypes.APPLICATION_MPD).setLiveConfiguration(config).build(),
            )
    }

    private fun adaptiveVideo(info: org.schabi.newpipe.extractor.stream.StreamInfo, mediaItem: MediaItem): MediaSource? {
        val durationSec = info.duration.takeIf { it > 0 } ?: return null
        val manifests = StreamSelection.autoLadder(info).mapNotNull { stream ->
            runCatching {
                val xml = manifestXml(stream, durationSec) ?: return@mapNotNull null
                DashManifestParser().parse(Uri.parse(stream.content), ByteArrayInputStream(xml.toByteArray()))
            }.getOrNull()
        }
        if (manifests.size < 2) return null
        val representations = manifests.map { it.getPeriod(0).adaptationSets[0].representations[0] }
        val base = manifests.first()
        val manifest = DashManifest(
            base.availabilityStartTimeMs, base.durationMs, base.minBufferTimeMs, false,
            C.TIME_UNSET, C.TIME_UNSET, C.TIME_UNSET, C.TIME_UNSET, null, null, null, null,
            listOf(Period("0", 0, listOf(AdaptationSet(0, C.TRACK_TYPE_VIDEO, representations, emptyList(), emptyList(), emptyList())))),
        )
        return DashMediaSource.Factory(dataSourceFactory).createMediaSource(manifest, mediaItem)
    }

    private fun manifestXml(stream: Stream, durationSec: Long): String? =
        if (StreamSelection.isPostLive(stream)) PostLiveManifests.cached(stream)
        else YoutubeProgressiveDashManifestCreator.fromProgressiveStreamingUrl(stream.content, stream.itagItem!!, durationSec)

    private fun source(stream: Stream, durationSec: Long, mediaItem: MediaItem): MediaSource {
        val url = stream.content
        val itag = stream.itagItem
        if (itag != null && durationSec > 0) {
            val dash = runCatching {
                val xml = manifestXml(stream, durationSec)!!
                val manifest = DashManifestParser().parse(Uri.parse(url), ByteArrayInputStream(xml.toByteArray()))
                DashMediaSource.Factory(dataSourceFactory).createMediaSource(manifest, mediaItem)
            }.getOrNull()
            if (dash != null) return dash
        }

        return ProgressiveMediaSource.Factory(dataSourceFactory)
            .createMediaSource(mediaItem.buildUpon().setUri(url).build())
    }
}

private const val LiveOffsetSegments = 3

@OptIn(UnstableApi::class)
private class LiveQualityParser(private val height: Int?, private val autoCap: Int? = null) : ParsingLoadable.Parser<DashManifest> {
    private val inner = DashManifestParser()

    override fun parse(uri: Uri, inputStream: java.io.InputStream): DashManifest {
        val manifest = inner.parse(uri, inputStream)
        val keys = ArrayList<StreamKey>()
        for (p in 0 until manifest.periodCount) {
            manifest.getPeriod(p).adaptationSets.forEachIndexed { g, set ->
                val reps = set.representations
                if (reps.isEmpty()) return@forEachIndexed
                if (set.type != C.TRACK_TYPE_VIDEO) { reps.indices.forEach { keys += StreamKey(p, g, it) }; return@forEachIndexed }
                fun side(i: Int) = reps[i].format.let { f -> if (f.width > 0 && f.height > 0) minOf(f.width, f.height) else f.height }
                val allowed = reps.indices.filter { DecoderLimits.allows(side(it), reps[it].format.frameRate.takeIf { r -> r > 0 }?.let { r -> kotlin.math.round(r).toInt() } ?: 30) }
                    .ifEmpty { listOf(reps.indices.minBy { side(it) }) }
                val kept = if (height == null) {
                    if (autoCap == null) allowed else allowed.filter { side(it) <= autoCap }.ifEmpty { allowed }
                } else {
                    val best = allowed.map(::side).filter { it <= height }.maxOrNull() ?: allowed.minOf(::side)
                    allowed.filter { side(it) == best }
                }
                kept.forEach { keys += StreamKey(p, g, it) }
            }
        }
        return manifest.copy(keys)
    }
}

@OptIn(UnstableApi::class)
private class LiveGuard(private val player: ExoPlayer) : Player.Listener {
    private val main = Handler(Looper.getMainLooper())
    private val recoveries = ArrayDeque<Long>()
    private var recovering: String? = null
    private val check = object : Runnable {
        override fun run() {
            if (!player.isPlaying) return
            if (player.isCurrentMediaItemLive) LiveEdgeWatch.note(player.currentMediaItem?.mediaId, player.liveBehindMs())
            if (player.isCurrentMediaItemLive && player.playbackParameters.speed > 1f && player.liveBehindMs() < 2_000L) {
                AppLog.i("MyTube", "live: caught up with the edge at ${player.playbackParameters.speed}×; back to 1×")
                player.setPlaybackSpeed(1f)
            }
            main.postDelayed(this, 1_000L)
        }
    }

    override fun onPlayerError(error: PlaybackException) {
        recovering?.let { if (StreamRecovery.recovering == it) StreamRecovery.recovering = null }
        recovering = null
        if (error.errorCode != PlaybackException.ERROR_CODE_BEHIND_LIVE_WINDOW) return
        val id = player.currentMediaItem?.mediaId ?: return
        val now = android.os.SystemClock.elapsedRealtime()
        while (recoveries.isNotEmpty() && now - recoveries.first() > 60_000L) recoveries.removeFirst()
        if (recoveries.size >= MAX_RECOVERIES) {
            AppLog.w("MyTube", "live: $id keeps falling out of its rewind window; giving up")
            return
        }
        recoveries.addLast(now)
        AppLog.i("MyTube", "live: $id fell out of the rewind window; back to live")
        recovering = id
        StreamRecovery.failed = null
        StreamRecovery.recovering = id
        player.seekToDefaultPosition()
        player.prepare()
    }

    override fun onPlaybackStateChanged(state: Int) {
        if (state == Player.STATE_READY || state == Player.STATE_ENDED || (state == Player.STATE_IDLE && player.playerError == null)) clearRecovering()
    }

    override fun onPositionDiscontinuity(oldPosition: Player.PositionInfo, newPosition: Player.PositionInfo, reason: Int) {

        if (reason == Player.DISCONTINUITY_REASON_SEEK) {
            if (player.isCurrentMediaItemLive) LiveEdgeWatch.note(player.currentMediaItem?.mediaId, player.liveBehindMs()) else LiveEdgeWatch.clear()
        }
    }

    override fun onPlayWhenReadyChanged(playWhenReady: Boolean, reason: Int) {
        if (!playWhenReady) LiveEdgeWatch.clear()
    }

    override fun onMediaItemTransition(mediaItem: MediaItem?, reason: Int) {
        LiveEdgeWatch.clear()
        if (mediaItem?.mediaId != recovering) clearRecovering()
        recoveries.clear()
        main.removeCallbacks(check)
        if (player.isPlaying) main.postDelayed(check, 1_000L)
    }

    private fun clearRecovering() {
        recovering?.let { if (StreamRecovery.recovering == it) StreamRecovery.recovering = null }
        recovering = null
    }

    override fun onIsPlayingChanged(isPlaying: Boolean) {
        main.removeCallbacks(check)
        if (isPlaying) main.postDelayed(check, 1_000L)
    }

    fun release() {
        main.removeCallbacks(check)
    }

    private companion object {
        const val MAX_RECOVERIES = 3
    }
}

@OptIn(UnstableApi::class)
private class LiveHlsParsers(private val height: Int?, private val autoCap: Int? = null) : androidx.media3.exoplayer.hls.playlist.HlsPlaylistParserFactory {
    private val inner = androidx.media3.exoplayer.hls.playlist.DefaultHlsPlaylistParserFactory()

    override fun createPlaylistParser(): ParsingLoadable.Parser<androidx.media3.exoplayer.hls.playlist.HlsPlaylist> = filtered(inner.createPlaylistParser())

    override fun createPlaylistParser(
        multivariantPlaylist: androidx.media3.exoplayer.hls.playlist.HlsMultivariantPlaylist,
        previousMediaPlaylist: androidx.media3.exoplayer.hls.playlist.HlsMediaPlaylist?,
    ): ParsingLoadable.Parser<androidx.media3.exoplayer.hls.playlist.HlsPlaylist> = inner.createPlaylistParser(multivariantPlaylist, previousMediaPlaylist)

    private fun filtered(parser: ParsingLoadable.Parser<androidx.media3.exoplayer.hls.playlist.HlsPlaylist>) =
        ParsingLoadable.Parser<androidx.media3.exoplayer.hls.playlist.HlsPlaylist> { uri, input ->
            val playlist = parser.parse(uri, input)
            if (playlist is androidx.media3.exoplayer.hls.playlist.HlsMultivariantPlaylist) keep(playlist) else playlist
        }

    private fun keep(p: androidx.media3.exoplayer.hls.playlist.HlsMultivariantPlaylist): androidx.media3.exoplayer.hls.playlist.HlsMultivariantPlaylist {
        val variants = p.variants
        fun side(i: Int) = variants[i].format.let { f -> if (f.width > 0 && f.height > 0) minOf(f.width, f.height) else f.height }
        val allowed = variants.indices.filter { side(it) <= 0 || DecoderLimits.allows(side(it), variants[it].format.frameRate.takeIf { r -> r > 0 }?.let { r -> kotlin.math.round(r).toInt() } ?: 30) }
            .ifEmpty { variants.indices.toList() }
        val kept = if (height == null) {
            if (autoCap == null) allowed else allowed.filter { side(it) <= 0 || side(it) <= autoCap }.ifEmpty { allowed }
        } else {
            val sides = allowed.map(::side).filter { it > 0 }
            val best = sides.filter { it <= height }.maxOrNull() ?: sides.minOrNull()
            allowed.filter { side(it) == best }.ifEmpty { allowed }
        }
        val keys = ArrayList<StreamKey>()
        kept.forEach { keys += StreamKey(androidx.media3.exoplayer.hls.playlist.HlsMultivariantPlaylist.GROUP_INDEX_VARIANT, it) }
        p.audios.indices.forEach { keys += StreamKey(androidx.media3.exoplayer.hls.playlist.HlsMultivariantPlaylist.GROUP_INDEX_AUDIO, it) }
        return p.copy(keys)
    }
}
