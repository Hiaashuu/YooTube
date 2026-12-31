package com.hiaashuu.yootube

import android.content.Context
import android.content.SharedPreferences
import android.os.SystemClock
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.delay
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.withContext
import org.schabi.newpipe.extractor.Image
import org.schabi.newpipe.extractor.MediaFormat
import org.schabi.newpipe.extractor.channel.ChannelInfo
import org.schabi.newpipe.extractor.channel.tabs.ChannelTabInfo
import org.schabi.newpipe.extractor.channel.tabs.ChannelTabs
import org.schabi.newpipe.extractor.linkhandler.ListLinkHandler
import org.schabi.newpipe.extractor.ServiceList
import org.schabi.newpipe.extractor.exceptions.AgeRestrictedContentException
import org.schabi.newpipe.extractor.exceptions.ContentNotAvailableException
import org.schabi.newpipe.extractor.exceptions.GeographicRestrictionException
import org.schabi.newpipe.extractor.exceptions.ReCaptchaException
import org.schabi.newpipe.extractor.exceptions.SignInConfirmNotBotException
import org.schabi.newpipe.extractor.search.SearchInfo
import org.schabi.newpipe.extractor.services.youtube.linkHandler.YoutubeSearchQueryHandlerFactory
import org.schabi.newpipe.extractor.stream.AudioStream
import org.schabi.newpipe.extractor.stream.AudioTrackType
import org.schabi.newpipe.extractor.stream.DeliveryMethod
import org.schabi.newpipe.extractor.stream.Stream
import org.schabi.newpipe.extractor.stream.StreamInfo
import org.schabi.newpipe.extractor.stream.StreamInfoItem
import org.schabi.newpipe.extractor.stream.StreamType
import org.schabi.newpipe.extractor.stream.VideoStream
import org.schabi.newpipe.extractor.localization.DateWrapper
import java.io.IOException
import java.time.Duration
import java.time.Instant
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.ExecutionException
import java.util.concurrent.Executors
import java.util.concurrent.FutureTask
import kotlin.math.abs

@Immutable
data class VideoItem(
    val id: String,
    val title: String,
    val channel: String,
    val channelUrl: String?,
    val thumbnail: String?,
    val avatar: String?,
    val durationSec: Long,
    val views: Long,
    val uploaded: String?,

    val feedback: CardFeedback? = null,

    val live: Boolean = false,

    val upcoming: Boolean = false,

    val startsAt: Long = 0,

    val ai: Boolean = false,

    val spoiler: Boolean = false,

    val short: Boolean = false,

    val openComments: Boolean = false,
)

@Immutable
data class CardFeedback(val notInterested: String?, val dontRecommend: String?)

@Immutable
data class VideoDetails(
    val item: VideoItem,

    val description: Description,
    val likes: Long,
    val subscribers: Long,
    val related: List<VideoItem>,
    val playable: Boolean,

    val quality: String?,

    val qualities: List<Int>,

    val aspect: Float? = null,

    val chapters: List<Chapter> = emptyList(),

    val storyboards: List<Storyboard> = emptyList(),

    val captions: List<CaptionTrack> = emptyList(),

    val audioTracks: List<AudioTrack> = emptyList(),

    val audioTrackId: String? = null,

    val live: Boolean = false,

    val liveSince: Long = 0,
)

@Immutable
data class Chapter(val startMs: Long, val title: String)

@Immutable
data class Storyboard(
    val urls: List<String>,
    val frameWidth: Int,
    val frameHeight: Int,
    val columns: Int,
    val rows: Int,
    val count: Int,
    val msPerFrame: Int,
) {

    fun frameAt(ms: Long, durationMs: Long): StoryboardFrame? {
        if (urls.isEmpty() || count <= 0 || columns <= 0 || rows <= 0) return null
        val step = if (msPerFrame > 0) msPerFrame.toLong() else (durationMs / count).coerceAtLeast(1L)
        val n = (ms / step).toInt().coerceIn(0, count - 1)
        val perSheet = columns * rows
        val url = urls.getOrNull(n / perSheet) ?: return null
        val k = n % perSheet
        return StoryboardFrame(url, (k % columns) * frameWidth, (k / columns) * frameHeight, frameWidth, frameHeight)
    }
}

@Immutable
data class StoryboardFrame(val url: String, val x: Int, val y: Int, val width: Int, val height: Int)

@Immutable
data class ChannelDetails(
    val url: String,
    val id: String,
    val name: String,
    val avatar: String?,
    val banner: String?,
    val subscribers: Long,
    val description: String,
    val videosTab: ListLinkHandler?,
)

@Immutable
data class Comment(
    val id: String,

    val author: String,

    val channelId: String?,

    val name: String? = null,
    val avatar: String?,
    val text: String,
    val likes: Int,
    val ago: String?,
    val pinned: Boolean,
    val hearted: Boolean,
    val replyCount: Int,

    val repliesToken: String?,

    val liked: Boolean = false,
)

@Immutable
data class CommentSort(val newest: Boolean, val token: String, val selected: Boolean)

@Immutable
data class CommentsPage(
    val comments: List<Comment>,
    val total: Int,
    val disabled: Boolean,
    val next: String?,

    val chapters: List<Chapter> = emptyList(),

    val sorts: List<CommentSort> = emptyList(),

    val liveChat: LiveChatEntry? = null,

    val watching: Long = -1,
)

object YouTube {
    private val service get() = ServiceList.YouTube

    fun watchUrl(id: String) = "https://www.youtube.com/watch?v=$id"

    suspend fun search(query: String): List<VideoItem> = withContext(Dispatchers.IO) {
        val handler = service.searchQHFactory.fromQuery(query, listOf(YoutubeSearchQueryHandlerFactory.VIDEOS), "")
        SearchInfo.getInfo(service, handler).relatedItems
            .filterIsInstance<StreamInfoItem>()
            .mapNotNull { it.toVideoItem() }
    }

    fun isMusic(info: StreamInfo): Boolean =
        runCatching { info.category }.getOrNull().equals("Music", ignoreCase = true) ||
            info.uploaderName.orEmpty().endsWith(" - Topic")

    suspend fun details(id: String, wait: Boolean = true): VideoDetails = withContext(Dispatchers.IO) {

        val kept = Downloads.details(id)
        if (kept != null) {
            if (!Downloads.online) return@withContext kept
            return@withContext try {
                kotlinx.coroutines.withTimeout(8_000) { Downloads.overlay(liveDetails(id, wait = false)) }
            } catch (e: kotlinx.coroutines.CancellationException) {
                if (e is kotlinx.coroutines.TimeoutCancellationException) kept else throw e
            } catch (e: Exception) {
                AppLog.i("MyTube", "details for downloaded $id from the phone (${e.javaClass.simpleName})")
                kept
            }
        }
        liveDetails(id, wait)
    }

    private suspend fun liveDetails(id: String, wait: Boolean): VideoDetails = withContext(Dispatchers.IO) {
        val load = { Net.onceMoreAfterStall("links for $id") { StreamCache.getOrLoad(id) } }
        val info = if (wait) BotCheck.retrying(id, load) else BotCheck.withoutWaiting(id, load)
        val audioTracks = AudioTracks.from(info)
        val picked = StreamSelection.pick(info, id)
        val live = StreamSelection.isLive(info)
        VideoDetails(
            item = VideoItem(
                id = id,
                title = info.name,
                channel = info.uploaderName.orEmpty(),
                channelUrl = info.uploaderUrl,
                thumbnail = info.thumbnails.bestUrl(),
                avatar = info.uploaderAvatars.bestUrl(targetWidth = 96),
                durationSec = if (live) 0 else info.duration,
                views = info.viewCount,
                uploaded = if (live) null else uploadedText(info.textualUploadDate, info.uploadDate),
                live = live,
            ),
            live = live,
            liveSince = if (live) info.uploadDate?.offsetDateTime()?.toInstant()?.toEpochMilli() ?: 0L else 0L,
            description = info.description?.let { d ->
                if (d.type == org.schabi.newpipe.extractor.stream.Description.HTML) Description.fromHtml(d.content)
                else Description.fromPlain(d.content)
            } ?: Description.Empty,
            likes = info.likeCount,
            subscribers = info.uploaderSubscriberCount,

            related = emptyList(),

            playable = if (live) info.dashMpdUrl.isNotBlank() || info.hlsUrl.isNotBlank() else picked.isPlayable && (
                info.streamType != StreamType.POST_LIVE_STREAM || info.dashMpdUrl.isNotBlank() ||
                    (picked.video?.let(PostLiveManifests::cached) != null && picked.audio?.let(PostLiveManifests::cached) != null)
                ),
            quality = picked.playedHeight?.let { "${it}p" },
            qualities = StreamSelection.heights(info),
            aspect = (if (picked.usesSeparate) picked.video else picked.muxed)
                ?.takeIf { it.width > 0 && it.height > 0 }?.let { it.width.toFloat() / it.height },
            chapters = info.streamSegments.orEmpty()
                .map { Chapter(it.startTimeSeconds * 1000L, it.title.orEmpty().trim()) }
                .sortedBy { it.startMs },
            storyboards = info.previewFrames.orEmpty()
                .filter { it.urls.isNotEmpty() && it.frameWidth > 0 && it.frameHeight > 0 }
                .map { Storyboard(it.urls, it.frameWidth, it.frameHeight, it.framesPerPageX, it.framesPerPageY, it.totalCount, it.durationPerFrame) }
                .sortedBy { it.frameWidth },

            captions = info.subtitles.orEmpty()
                .filter { !it.content.isNullOrBlank() }
                .map { CaptionTrack(it.languageTag, it.isAutoGenerated, it.content.replace(Regex("([?&])fmt=[^&]*"), "$1fmt=srv3")) }
                .distinctBy { it.language to it.auto },
            audioTracks = audioTracks,
            audioTrackId = picked.audio?.let { it.audioTrackId.orEmpty() }?.takeIf { audioTracks.isNotEmpty() },
        )
    }

    suspend fun channel(url: String): ChannelDetails = withContext(Dispatchers.IO) {
        val info = ChannelInfo.getInfo(service, url)
        val videosTab = info.tabs.firstOrNull { it.contentFilters.contains(ChannelTabs.VIDEOS) }
        ChannelDetails(
            url = url,
            id = info.id,
            name = info.name,
            avatar = info.avatars.bestUrl(targetWidth = 176),
            banner = info.banners.bestUrl(targetWidth = 1080),
            subscribers = info.subscriberCount,
            description = info.description.orEmpty(),
            videosTab = videosTab,
        )
    }

    private fun StreamInfoItem.toVideoItem(): VideoItem? {

        val live = streamType == StreamType.LIVE_STREAM || streamType == StreamType.AUDIO_LIVE_STREAM
        if (streamType != StreamType.VIDEO_STREAM && !(live && LiveSetting.show)) return null
        val id = runCatching { service.streamLHFactory.getId(url) }.getOrNull() ?: return null
        return VideoItem(
            id = id,
            title = name,
            channel = uploaderName.orEmpty(),
            channelUrl = uploaderUrl,
            thumbnail = thumbnails.bestUrl(),
            avatar = uploaderAvatars.bestUrl(targetWidth = 96),
            durationSec = if (live) 0 else duration,
            views = viewCount,
            uploaded = if (live) null else uploadedText(textualUploadDate, uploadDate),
            live = live,
        )
    }

    private fun List<Image>.bestUrl(targetWidth: Int = 720): String? =
        filter { it.width > 0 }.minByOrNull { abs(it.width - targetWidth) }?.url ?: firstOrNull()?.url

    private fun uploadedText(textual: String?, date: DateWrapper?): String? {
        if (textual != null && !ISO_DATE.containsMatchIn(textual)) return textual
        val then = date?.offsetDateTime()?.toInstant() ?: return textual?.substringBefore('T')
        return relativeTime(then)
    }

    private val ISO_DATE = Regex("^\\d{4}-\\d{2}-\\d{2}T")

    fun relativeTime(then: Instant, now: Instant = Instant.now()): String {
        val s = Duration.between(then, now).seconds.coerceAtLeast(0)
        fun ago(n: Long, unit: String) = "$n $unit${if (n == 1L) "" else "s"} ago"
        return when {
            s < 60 -> "just now"
            s < 3_600 -> ago(s / 60, "minute")
            s < 86_400 -> ago(s / 3_600, "hour")
            s < 7 * 86_400 -> ago(s / 86_400, "day")
            s < 30 * 86_400 -> ago(s / (7 * 86_400), "week")
            s < 365 * 86_400 -> ago(s / (30 * 86_400), "month")
            else -> ago(s / (365 * 86_400), "year")
        }
    }

    fun friendlyError(t: Throwable): String = when (t) {
        is AgeRestrictedContentException,
        is SignInConfirmNotBotException,
        is ReCaptchaException,
        -> str(R.string.player_error_bot_check)
        is GeographicRestrictionException -> str(R.string.player_error_geo)
        is org.schabi.newpipe.extractor.exceptions.PrivateContentException -> str(R.string.player_error_private)

        is ContentNotAvailableException -> {
            val msg = t.message.orEmpty()
            when {
                msg.contains("member", ignoreCase = true) || t is org.schabi.newpipe.extractor.exceptions.PaidContentException ->
                    str(R.string.player_error_members_only)
                msg.contains("sign in", ignoreCase = true) || msg.contains("login", ignoreCase = true) ->
                    str(R.string.player_error_bot_check)
                else -> str(R.string.player_error_unavailable)
            }
        }
        is IOException -> str(R.string.player_error_offline)
        else -> str(R.string.player_error_generic)
    }
}

object StreamCache {
    private const val MAX_AGE_MS = 45 * 60 * 1000L

    private const val REFUSED_MAX_AGE_MS = 10 * 60 * 1000L

    private const val LIVE_MAX_AGE_MS = 30 * 60 * 1000L
    private class Entry(val info: StreamInfo, val loadedAt: Long, val refused: Boolean = false) {
        val fresh get() = System.currentTimeMillis() - loadedAt <
            if (refused) REFUSED_MAX_AGE_MS else if (StreamSelection.isLive(info)) LIVE_MAX_AGE_MS else MAX_AGE_MS
    }

    fun isLive(id: String): Boolean = entries[id]?.info?.let(StreamSelection::isLive) == true
    private val entries = ConcurrentHashMap<String, Entry>()

    fun invalidate(id: String) { entries.remove(id) }

    fun invalidateAll() = entries.clear()

    fun get(id: String): StreamInfo? = entries[id]?.takeIf { it.fresh }?.info

    fun keepRefused(id: String, info: StreamInfo) {
        entries[id] = Entry(info, System.currentTimeMillis(), refused = true)
    }

    private val inflight = ConcurrentHashMap<String, FutureTask<StreamInfo>>()

    fun getOrLoad(id: String): StreamInfo {
        entries[id]?.takeIf { it.fresh && !it.refused }?.let { return it.info }
        val mine = FutureTask {
            val startedAt = SystemClock.elapsedRealtime()
            StreamInfo.getInfo(ServiceList.YouTube, YouTube.watchUrl(id)).also {
                val picked = StreamSelection.pick(it, id)

                val hasStreams = picked.usesSeparate || (StreamSelection.isLive(it) && (it.dashMpdUrl.isNotBlank() || it.hlsUrl.isNotBlank()))

                if (!hasStreams && BotCheck.refusedSince(id, startedAt)) throw StreamsRefused(id, it)

                if (!hasStreams && Net.lastStallAt >= startedAt) throw java.io.InterruptedIOException("stream links request stalled for $id")
                if (it.streamType == StreamType.POST_LIVE_STREAM) PostLiveManifests.prepare(it, picked)
                entries[id] = Entry(it, System.currentTimeMillis())
                Net.noteMediaHost((picked.video ?: picked.muxed)?.content)
                Net.prewarmMediaConnection()
                AppLog.i(
                    "MyTube",
                    "links for $id in ${SystemClock.elapsedRealtime() - startedAt} ms${if (it.streamType == StreamType.POST_LIVE_STREAM) " (live stream that just ended)" else if (StreamSelection.isLive(it)) " (live now, ${if (it.hlsUrl.isNotBlank()) "HLS" else "DASH"})" else ""}: " +
                        "video ${StreamSelection.heights(it).takeIf { h -> h.isNotEmpty() }?.joinToString("/", postfix = "p") ?: "none usable (${it.videoOnlyStreams.size} offered)"}, " +
                        "${it.audioStreams.size} audio (${AudioTracks.from(it).size.coerceAtLeast(1)} track(s)), ${it.videoStreams.size} combined; " +
                        "picked ${picked.video?.let { v -> "itag ${v.itag} ${v.height}p" } ?: "no video"} + ${picked.audio?.let { a -> "itag ${a.itag}${a.audioTrackId?.let { t -> " [$t]" }.orEmpty()}" } ?: "no audio"}",
                )
            }
        }
        var running = inflight.putIfAbsent(id, mine)

        if (running != null && running.isDone && inflight.replace(id, running, mine)) running = null
        val task = running ?: mine.also { it.run() }
        try {
            return task.get()
        } catch (e: ExecutionException) {
            throw e.cause ?: e
        } finally {
            if (running == null) inflight.remove(id, mine)
        }
    }

    private val prefetcher = Executors.newFixedThreadPool(3)

    fun prefetch(id: String) {
        if (get(id) != null || inflight.containsKey(id)) return
        prefetcher.execute { runCatching { getOrLoad(id) } }
    }
}

class StreamsRefused(id: String, val info: StreamInfo) : SignInConfirmNotBotException("VISIONOS was refused for $id")

object BotCheck {

    private val RetryDelaysMs = longArrayOf()

    var waiting by mutableStateOf<String?>(null)
        private set

    private val refusedAt = ConcurrentHashMap<String, Long>()

    fun noteRefused(id: String) { refusedAt[id] = SystemClock.elapsedRealtime() }

    fun refusedSince(id: String, since: Long) = (refusedAt[id] ?: Long.MIN_VALUE) >= since

    suspend fun retrying(id: String, load: () -> StreamInfo): StreamInfo {
        var refused: SignInConfirmNotBotException? = null
        try {
            for ((attempt, wait) in RetryDelaysMs.withIndex()) {
                try {
                    return load()
                } catch (e: IOException) {

                    throw refused ?: e
                } catch (e: SignInConfirmNotBotException) {
                    refused = e

                    currentCoroutineContext().ensureActive()
                    AppLog.w("MyTube", "bot check for $id; trying again in ${wait / 1000}s (${attempt + 1}/${RetryDelaysMs.size})")
                    waiting = id
                    delay(wait)
                    Net.client.connectionPool.evictAll()
                }
            }
            return try {
                load().also { AppLog.i("MyTube", "bot check for $id passed on the last try") }
            } catch (e: IOException) {
                throw refused ?: e
            }
        } catch (e: SignInConfirmNotBotException) {
            return giveUp(id, e)
        } finally {
            if (waiting == id) waiting = null
        }
    }

    fun retryingBlocking(id: String, load: () -> StreamInfo): StreamInfo = runBlocking { retrying(id, load) }

    fun withoutWaiting(id: String, load: () -> StreamInfo): StreamInfo =
        try { load() } catch (e: SignInConfirmNotBotException) { giveUp(id, e) }

    private fun giveUp(id: String, e: SignInConfirmNotBotException): StreamInfo {
        val partial = (e as? StreamsRefused)?.info
        if (partial != null && StreamSelection.pick(partial).isPlayable) {
            AppLog.w("MyTube", "bot check for $id; giving up on the real streams, playing the 360p combined one")
            StreamCache.keepRefused(id, partial)
            return partial
        }
        AppLog.w("MyTube", "bot check for $id; giving up")
        throw e
    }
}

object QualityPreference {
    private const val KEY = "quality_height"
    private var prefs: SharedPreferences? = null

    @Volatile
    var height: Int? = null
        private set

    fun init(context: Context) {
        prefs = context.getSharedPreferences("playback", Context.MODE_PRIVATE)
        height = prefs?.getInt(KEY, 0)?.takeIf { it > 0 }

        if (prefs?.getBoolean(KEY_SHORT_SIDE, false) != true) {
            if (height != null && height !in StandardQualities) set(null)
            prefs?.edit()?.putBoolean(KEY_SHORT_SIDE, true)?.apply()
        }
    }

    private const val KEY_SHORT_SIDE = "quality_short_side"
    private val StandardQualities = setOf(144, 240, 360, 480, 720, 1080, 1440, 2160, 4320)

    fun set(value: Int?) {
        height = value
        prefs?.edit()?.putInt(KEY, value ?: 0)?.apply()
    }
}

object StreamSelection {

    private const val MAX_HEIGHT = 1080

    data class Picked(val video: VideoStream?, val audio: AudioStream?, val muxed: VideoStream?) {
        val isPlayable get() = (video != null && audio != null) || muxed != null

        val usesSeparate get() = video != null && audio != null
        val playedHeight: Int? get() = (if (usesSeparate) video else muxed)?.let(::side)?.takeIf { it > 0 }
    }

    fun side(stream: VideoStream): Int = if (stream.width > 0 && stream.height > 0) minOf(stream.width, stream.height) else stream.height

    fun isLive(info: StreamInfo): Boolean = info.streamType == StreamType.LIVE_STREAM || info.streamType == StreamType.AUDIO_LIVE_STREAM

    fun isPostLive(stream: Stream): Boolean =
        stream.deliveryMethod == DeliveryMethod.DASH && !stream.isUrl && (stream.itagItem?.targetDurationSec ?: 0) > 0

    fun isUsable(stream: Stream): Boolean =
        (stream.isUrl && stream.deliveryMethod == DeliveryMethod.PROGRESSIVE_HTTP) || isPostLive(stream)

    private fun videoCandidates(info: StreamInfo): List<VideoStream> {
        val usable = info.videoOnlyStreams.filter { isUsable(it) && it.height > 0 }
        return usable.filter { DecoderLimits.allows(side(it), it.fps) }.ifEmpty { usable }
    }

    fun pick(info: StreamInfo, videoId: String? = null): Picked {

        fun formatRank(format: MediaFormat?) = when (format) {
            MediaFormat.MPEG_4 -> 0
            MediaFormat.WEBM -> 1
            else -> 2
        }
        val candidates = videoCandidates(info)
        val chosen = QualityPreference.height

        val ceiling = chosen ?: AdaptiveStream.ceiling().coerceAtMost(MAX_HEIGHT)
        val video = (candidates.filter { side(it) <= ceiling }.ifEmpty { candidates })
            .sortedWith(
                compareBy<VideoStream> { if (side(it) <= ceiling) ceiling - side(it) else side(it) }
                    .thenBy { formatRank(it.format) },
            )
            .firstOrNull()

        val usableAudio = info.audioStreams.filter { isUsable(it) }
        val tracks = AudioTracks.from(info)
        val wantedTrackId = if (tracks.size > 1) {
            AudioTrackPreference.resolveTrackId(tracks, overrideId = videoId?.let(AudioTrackPreference::overrideFor))
        } else null
        val audio = wantedTrackId
            ?.let { id -> usableAudio.filter { it.audioTrackId.orEmpty() == id }.takeIf { it.isNotEmpty() } }
            ?.let(AudioTracks::bestStream)
            ?: usableAudio
                .sortedWith(
                    compareBy<AudioStream> { if (it.audioTrackType == null || it.audioTrackType == AudioTrackType.ORIGINAL) 0 else 1 }
                        .thenBy { if (AudioTracks.isDrc(it.content)) 1 else 0 }
                        .thenBy { if (it.format == MediaFormat.M4A) 0 else 1 }
                        .thenByDescending { it.averageBitrate },
                )
                .firstOrNull()
        val muxed = info.videoStreams
            .filter { it.isUrl && it.deliveryMethod == DeliveryMethod.PROGRESSIVE_HTTP }
            .maxByOrNull { it.height }
        return Picked(video, audio, muxed)
    }

    fun autoLadder(info: StreamInfo): List<VideoStream> {
        val ceiling = (QualityPreference.height ?: AdaptiveStream.ceiling()).coerceAtMost(MAX_HEIGHT)
        val usable = videoCandidates(info).filter { side(it) <= ceiling && it.itagItem != null }
        val family = usable.filter { it.codec?.startsWith("avc") == true }.ifEmpty { usable.filter { it.format == MediaFormat.WEBM } }
        return family.groupBy { side(it) }
            .map { (_, sameHeight) -> sameHeight.maxBy { it.fps * 100_000L + it.bitrate } }
            .sortedBy { it.height }
    }

    fun heights(info: StreamInfo): List<Int> =

        (if (isLive(info)) info.videoOnlyStreams.filter { it.height > 0 && DecoderLimits.allows(side(it), it.fps) } else videoCandidates(info))
            .map { side(it) }
            .distinct()
            .sortedDescending()
}

object DecoderLimits {
    private data class Failed(val height: Int, val fps: Int)
    private val failed = java.util.concurrent.CopyOnWriteArrayList<Failed>()

    fun allows(height: Int, fps: Int): Boolean = failed.none { f -> height > f.height || (height == f.height && fps >= f.fps) }

    fun noteFailed(height: Int, fps: Int): Boolean {
        if (height <= 0 || !allows(height, fps)) return false
        failed += Failed(height, fps.coerceAtLeast(1))
        return true
    }

    internal fun resetForTest() = failed.clear()

    fun summary(): String? = failed.takeIf { it.isNotEmpty() }?.joinToString { "${it.height}p${it.fps}" }
}

object PostLiveManifests {
    private val pool = Executors.newFixedThreadPool(4)

    fun prepare(info: StreamInfo, picked: StreamSelection.Picked) {
        val durationSec = info.duration.takeIf { it > 0 } ?: return
        val streams = (StreamSelection.autoLadder(info) + listOfNotNull(picked.video, picked.audio))
            .filter { StreamSelection.isPostLive(it) && it.itagItem != null }
            .distinctBy { it.content }
        val startedAt = SystemClock.elapsedRealtime()
        val failures = streams.map { stream ->
            pool.submit<Throwable?> { runCatching { create(stream, durationSec) }.onFailure { e -> AppLog.w("MyTube", "post-live manifest for itag ${stream.itagItem?.id}", e) }.exceptionOrNull() }
        }.mapNotNull { it.get() }
        AppLog.i("MyTube", "post-live manifests for ${info.id}: ${streams.size - failures.size} of ${streams.size} in ${SystemClock.elapsedRealtime() - startedAt} ms")

        failures.firstOrNull { Net.isStall(it) }?.let { throw java.io.InterruptedIOException("post-live manifests stalled for ${info.id}").apply { initCause(it) } }
    }

    private fun create(stream: Stream, durationSec: Long): String {
        val itag = stream.itagItem!!
        return org.schabi.newpipe.extractor.services.youtube.dashmanifestcreators.YoutubePostLiveStreamDvrDashManifestCreator
            .fromPostLiveStreamDvrStreamingUrl(stream.content, itag, itag.targetDurationSec, durationSec)
    }

    fun cached(stream: Stream): String? {
        val cache = org.schabi.newpipe.extractor.services.youtube.dashmanifestcreators.YoutubePostLiveStreamDvrDashManifestCreator.getCache()
        return if (cache.containsKey(stream.content)) cache.get(stream.content)?.second else null
    }
}
