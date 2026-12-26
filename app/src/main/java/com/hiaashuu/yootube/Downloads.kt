package com.hiaashuu.yootube

import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import android.content.SharedPreferences
import android.content.pm.ServiceInfo
import android.net.ConnectivityManager
import android.net.Network
import android.net.NetworkCapabilities
import android.net.Uri
import android.os.Build
import androidx.annotation.OptIn
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.app.NotificationCompat
import androidx.media3.common.MediaItem
import androidx.media3.common.util.UnstableApi
import androidx.media3.database.StandaloneDatabaseProvider
import androidx.media3.datasource.DataSpec
import androidx.media3.datasource.HttpDataSource
import androidx.media3.datasource.cache.CacheDataSource
import androidx.media3.datasource.cache.CacheWriter
import androidx.media3.datasource.cache.NoOpCacheEvictor
import androidx.media3.datasource.cache.SimpleCache
import androidx.media3.datasource.okhttp.OkHttpDataSource
import androidx.media3.exoplayer.dash.DashMediaSource
import androidx.media3.exoplayer.dash.manifest.DashManifestParser
import androidx.media3.exoplayer.source.MediaSource
import androidx.media3.exoplayer.source.MergingMediaSource
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.ForegroundInfo
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import org.schabi.newpipe.extractor.MediaFormat
import org.schabi.newpipe.extractor.services.youtube.dashmanifestcreators.YoutubeProgressiveDashManifestCreator
import org.schabi.newpipe.extractor.stream.AudioStream
import org.schabi.newpipe.extractor.stream.DeliveryMethod
import org.schabi.newpipe.extractor.stream.Stream
import org.schabi.newpipe.extractor.stream.StreamInfo
import org.schabi.newpipe.extractor.stream.VideoStream
import java.io.File
import java.io.IOException
import java.util.concurrent.Executors

@OptIn(UnstableApi::class)
object MediaDatabase {
    @Volatile private var provider: StandaloneDatabaseProvider? = null
    fun get(context: Context): StandaloneDatabaseProvider =
        provider ?: synchronized(this) { provider ?: StandaloneDatabaseProvider(context.applicationContext).also { provider = it } }
}

@OptIn(UnstableApi::class)
object Downloads {
    private const val TAG = "MyTube"

    private const val ChunkBytes = 1L shl 20

    private const val MaxCaptionFiles = 6
    const val WatchLaterCount = 5
    private const val WORK = "downloads"
    private const val GB = 1_000_000_000L

    enum class Status { Queued, Downloading, Done, Failed }

    enum class Source { Manual, Queue, WatchLater }

    @Immutable
    data class Track(val key: String, val itag: Int, val manifest: String, val bytes: Long)

    @Immutable
    data class Entry(
        val item: VideoItem,

        val height: Int?,
        val source: Source,
        val addedAt: Long,
        val status: Status = Status.Queued,
        val video: Track? = null,
        val audio: Track? = null,
        val doneBytes: Long = 0,
        val totalBytes: Long = 0,

        val error: String? = null,

        val snapshot: String? = null,
    ) {
        val id get() = item.id
        val ready get() = status == Status.Done
        val auto get() = source != Source.Manual
        val audioOnly get() = height == null
        val progress get() = if (totalBytes > 0) (doneBytes.toFloat() / totalBytes).coerceIn(0f, 1f) else 0f
    }

    private var prefs: SharedPreferences? = null
    var autoQueue by mutableStateOf(false)
        private set
    var autoWatchLater by mutableStateOf(false)
        private set
    var deleteWatched by mutableStateOf(true)
        private set
    var wifiOnly by mutableStateOf(true)
        private set
    var limitGb by mutableIntStateOf(4)
        private set

    var autoHeight by mutableIntStateOf(720)
        private set
    val limitChoices = listOf(2, 4, 8, 16)
    val heightChoices = listOf(1080, 720, 480, 0)

    val entries = mutableStateMapOf<String, Entry>()

    var metered by mutableStateOf(false)
        private set

    @Volatile var online = true
        private set

    private var cache: SimpleCache? = null
    private lateinit var dir: File
    private lateinit var indexFile: File
    private lateinit var app: Context
    private val main = android.os.Handler(android.os.Looper.getMainLooper())
    private val io = Executors.newSingleThreadExecutor { r -> Thread(r, "downloads-io").apply { isDaemon = true } }
    @Volatile private var loaded = false
    private val upstream by lazy { OkHttpDataSource.Factory(Net.client).setUserAgent(Net.USER_AGENT) }

    fun init(context: Context) {
        app = context.applicationContext
        val ctx = app
        dir = File(context.filesDir, "downloads")
        indexFile = File(context.filesDir, "downloads.json")
        watchNetwork(context)

        io.execute {
            val p = ctx.getSharedPreferences("downloads", Context.MODE_PRIVATE)
            val savedAutoQueue = p.getBoolean("auto_queue", false)
            val savedAutoWatchLater = p.getBoolean("auto_wl", false)
            val savedDeleteWatched = p.getBoolean("delete_watched", true)
            val savedWifiOnly = p.getBoolean("wifi_only", true)
            val savedLimitGb = p.getInt("limit_gb", 4).takeIf { it in limitChoices } ?: 4
            val savedAutoHeight = p.getInt("auto_height", 720).takeIf { it in heightChoices } ?: 720
            dir.mkdirs()
            val openedCache = runCatching { SimpleCache(File(dir, "media"), NoOpCacheEvictor(), MediaDatabase.get(ctx)) }
                .onFailure { AppLog.w(TAG, "downloads: no media cache", it) }
                .getOrNull()
            val fromDisk = loadFromDisk(openedCache)
            main.post {
                prefs = p
                autoQueue = savedAutoQueue
                autoWatchLater = savedAutoWatchLater
                deleteWatched = savedDeleteWatched
                wifiOnly = savedWifiOnly
                limitGb = savedLimitGb
                autoHeight = savedAutoHeight
                cache = openedCache
                val askedMeanwhile = entries.isNotEmpty()
                fromDisk.forEach { (id, entry) -> if (!entries.containsKey(id)) entries[id] = entry }
                loaded = true
                if (askedMeanwhile) save()
                if (entries.values.any { !it.ready && it.status != Status.Failed }) schedule()
                AppLog.i(TAG, "downloads: ${entries.values.count { it.ready }} ready, ${entries.size} in all")
                pruneOrphans()
            }
        }
    }

    fun chooseAutoQueue(on: Boolean) {
        autoQueue = on
        prefs?.edit()?.putBoolean("auto_queue", on)?.apply()
        if (on) syncQueue(lastQueue) else dropAuto(Source.Queue)
    }
    fun chooseAutoWatchLater(on: Boolean) { autoWatchLater = on; prefs?.edit()?.putBoolean("auto_wl", on)?.apply(); if (!on) dropAuto(Source.WatchLater) else schedule() }
    fun chooseDeleteWatched(on: Boolean) { deleteWatched = on; prefs?.edit()?.putBoolean("delete_watched", on)?.apply(); if (on) clearWatched(currentId = playingId) }
    fun chooseWifiOnly(on: Boolean) { wifiOnly = on; prefs?.edit()?.putBoolean("wifi_only", on)?.apply(); schedule(replace = true) }
    fun chooseLimitGb(gb: Int) { limitGb = gb; prefs?.edit()?.putInt("limit_gb", gb)?.apply(); makeRoom(); schedule() }
    fun chooseAutoHeight(h: Int) { autoHeight = h; prefs?.edit()?.putInt("auto_height", h)?.apply() }

    fun entry(id: String): Entry? = entries[id]
    fun isReady(id: String) = entries[id]?.ready == true
    val usedBytes: Long get() = entries.values.sumOf { if (it.ready) it.totalBytes else it.doneBytes }
    val limitBytes: Long get() = limitGb * GB

    val full: Boolean get() = usedBytes >= limitBytes
    val waitingForWifi: Boolean get() = wifiOnly && metered

    fun thumbnailFile(id: String): File? = File(dir, "thumbs/$id.jpg").takeIf { it.exists() }

    fun withLocalThumb(item: VideoItem): VideoItem = thumbnailFile(item.id)?.let { item.copy(thumbnail = Uri.fromFile(it).toString()) } ?: item

    fun request(item: VideoItem, height: Int?) {
        makeRoom()
        val known = entries[item.id]
        if (known != null && known.source == Source.Manual && known.height == height && known.status != Status.Failed) return
        if (known != null && known.height != height) removeBytes(known)
        entries[item.id] = Entry(item, height, Source.Manual, System.currentTimeMillis())
        save()
        schedule()
        AppLog.i(TAG, "downloads: ${item.id} asked for (${height?.let { "${it}p" } ?: "audio"})")
    }

    fun requestAll(items: List<VideoItem>, height: Int?) {
        makeRoom()
        var changed = false
        items.forEach { item ->
            val known = entries[item.id]
            if (known != null && known.source == Source.Manual && known.height == height && known.status != Status.Failed) return@forEach
            if (known != null && known.height != height) removeBytes(known)
            entries[item.id] = Entry(item, height, Source.Manual, System.currentTimeMillis())
            changed = true
        }
        if (!changed) return
        save()
        schedule()
        AppLog.i(TAG, "downloads: ${items.size} asked for at once (${height?.let { "${it}p" } ?: "audio"})")
    }

    fun retry(id: String) {
        val e = entries[id] ?: return
        entries[id] = e.copy(status = Status.Queued, error = null)
        save()
        schedule()
    }

    fun remove(id: String): Entry? {
        val e = entries.remove(id) ?: return null
        save()

        pendingRemoval[id] = e
        main.postDelayed({ dropBytesWhenFree(id) }, UndoWindowMs + 500)
        if (entries.values.any { it.status == Status.Queued }) schedule()
        return e
    }

    fun restore(entry: Entry) {
        pendingRemoval.remove(entry.id)
        entries[entry.id] = entry
        save()
        if (!entry.ready) schedule()
    }

    private val pendingRemoval = HashMap<String, Entry>()

    @Volatile var playingId: String? = null

    private fun dropBytesWhenFree(id: String) {
        if (entries.containsKey(id)) { pendingRemoval.remove(id); return }
        if (id == playingId) { main.postDelayed({ dropBytesWhenFree(id) }, 30_000); return }
        pendingRemoval.remove(id)?.let(::removeBytes)
    }

    fun syncQueue(queue: List<VideoItem>) {
        lastQueue = queue
        if (!autoQueue) return
        val ids = queue.mapTo(HashSet()) { it.id }
        var changed = false
        entries.values.filter { it.source == Source.Queue && !it.ready && it.id !in ids }.forEach { entries.remove(it.id); removeBytes(it); changed = true }
        queue.forEach { v ->
            if (!entries.containsKey(v.id)) {
                entries[v.id] = Entry(v, autoHeight.takeIf { it > 0 }, Source.Queue, System.currentTimeMillis())
                changed = true
            }
        }
        if (changed) { save(); schedule() }
    }

    internal fun syncWatchLater(top: List<VideoItem>) {
        main.post {
            if (!autoWatchLater) return@post
            val ids = top.mapTo(HashSet()) { it.id }
            entries.values.filter { it.source == Source.WatchLater && !it.ready && it.id !in ids }.forEach { entries.remove(it.id); removeBytes(it) }
            top.forEach { v -> if (!entries.containsKey(v.id)) entries[v.id] = Entry(v, autoHeight.takeIf { it > 0 }, Source.WatchLater, System.currentTimeMillis()) }
            save()
        }
    }

    private var lastQueue: List<VideoItem> = emptyList()

    private fun dropAuto(source: Source) {
        entries.values.filter { it.source == source && !it.ready }.forEach { entries.remove(it.id); removeBytes(it) }
        save()
    }

    fun clearWatched(currentId: String?) {
        if (!deleteWatched) return
        main.post {
            val gone = entries.values.filter { it.ready && it.id != currentId && WatchedStore.watched(it.id) }
            if (gone.isEmpty()) return@post
            gone.forEach { entries.remove(it.id); removeBytes(it) }
            save()
            if (entries.values.any { it.status == Status.Queued }) schedule()
            AppLog.i(TAG, "downloads: ${gone.size} watched download(s) deleted")
        }
    }

    private fun makeRoom() {
        val victims = evictionsFor(entries.values, usedBytes, limitBytes, playingId, WatchedStore.watchedOrder())
        if (victims.isEmpty()) return
        victims.forEach { entries.remove(it.id); removeBytes(it) }
        save()
        AppLog.i(TAG, "downloads: ${victims.size} watched download(s) deleted to keep the limit")
    }

    fun mediaSource(mediaItem: MediaItem): MediaSource? {
        val e = entries[mediaItem.mediaId]?.takeIf { it.ready } ?: return null
        val c = cache ?: return null

        val source = CacheDataSource.Factory().setCache(c).setUpstreamDataSourceFactory(null).setCacheWriteDataSinkFactory(null)
        val factory = DashMediaSource.Factory(source)
        fun one(t: Track) = factory.createMediaSource(DashManifestParser().parse(Uri.parse(t.key), t.manifest.byteInputStream()), mediaItem)
        val audio = e.audio ?: return null
        val video = e.video
        AppLog.i(TAG, "media source ${e.id}: downloaded ${e.height?.let { "${it}p (itag ${video?.itag})" } ?: "audio only"} + audio itag ${audio.itag}")
        return if (video != null) MergingMediaSource(true, true, one(video), one(audio)) else one(audio)
    }

    fun details(id: String): VideoDetails? {
        val e = entries[id]?.takeIf { it.ready } ?: return null
        val s = e.snapshot?.let { runCatching { JSONObject(it) }.getOrNull() }
        return detailsFrom(e, s)
    }

    fun captionText(url: String): String? {

        val link = runCatching { Uri.parse(url) }.getOrNull() ?: return null
        val id = link.getQueryParameter("v") ?: return null
        val s = entries[id]?.takeIf { it.ready }?.snapshot?.let { runCatching { JSONObject(it) }.getOrNull() } ?: return null
        val files = s.optJSONArray("captions") ?: return null
        val kept = (0 until files.length()).mapNotNull { files.optJSONObject(it) }

        val lang = link.getQueryParameter("lang")
        val auto = link.getQueryParameter("kind") == "asr"
        val f = kept.firstOrNull { it.optString("url") == url } ?: kept.firstOrNull { it.optString("lang") == lang && it.optBoolean("auto") == auto } ?: return null
        return File(dir, "captions/${f.optString("file")}").takeIf { it.exists() }?.readText()
    }

    fun isMusic(id: String): Boolean? = entries[id]?.takeIf { it.ready }?.snapshot?.let { runCatching { JSONObject(it).optBoolean("music") }.getOrNull() }

    fun segments(id: String): List<SponsorBlock.Segment>? {
        val s = entries[id]?.takeIf { it.ready }?.snapshot?.let { runCatching { JSONObject(it) }.getOrNull() } ?: return null
        val arr = s.optJSONArray("segments") ?: return null
        return (0 until arr.length()).mapNotNull { i ->
            val o = arr.optJSONObject(i) ?: return@mapNotNull null
            val cat = SponsorBlock.Category.of(o.optString("category")) ?: return@mapNotNull null
            SponsorBlock.Segment(o.optString("uuid"), cat, o.optLong("start"), o.optLong("end"))
        }
    }

    @Immutable
    data class Choice(val height: Int?, val bytes: Long, val estimated: Boolean)

    fun choices(info: StreamInfo): List<Choice> {
        val audio = pickAudio(info) ?: return emptyList()
        val seconds = info.duration.coerceAtLeast(0)
        fun size(s: Stream): Pair<Long, Boolean> {
            val exact = s.itagItem?.contentLength ?: -1
            if (exact > 0) return exact to false
            val bitrate = (s as? VideoStream)?.bitrate ?: (s as? AudioStream)?.averageBitrate?.times(1000) ?: 0
            return (bitrate.toLong() * seconds / 8) to true
        }
        val (aBytes, aEst) = size(audio)
        val heights = info.videoOnlyStreams.filter(::downloadable).map { it.height }.filter { it in 1..1080 }.distinct().sortedDescending()
        val video = heights.mapNotNull { h ->
            val v = pickVideo(info, h) ?: return@mapNotNull null
            val (vBytes, vEst) = size(v)
            Choice(h, vBytes + aBytes, vEst || aEst)
        }
        return video + Choice(null, aBytes, aEst)
    }

    private fun downloadable(s: VideoStream) =
        s.isUrl && s.deliveryMethod == DeliveryMethod.PROGRESSIVE_HTTP && s.itagItem != null && s.height > 0

    private fun pickVideo(info: StreamInfo, height: Int): VideoStream? {
        val all = info.videoOnlyStreams.filter(::downloadable)
        fun rank(s: VideoStream) = when {
            s.codec?.startsWith("avc") == true -> 0
            s.format == MediaFormat.WEBM -> 1
            else -> 2
        }
        all.filter { it.height == height }.minWithOrNull(compareBy<VideoStream>(::rank).thenByDescending { it.fps })?.let { return it }
        val under = all.filter { it.height <= height }
        val family = under.filter { rank(it) == 0 }.ifEmpty { under.filter { rank(it) == 1 } }.ifEmpty { under }
        return family.maxWithOrNull(compareBy({ it.height }, { it.fps }))
    }

    private fun pickAudio(info: StreamInfo): AudioStream? =
        StreamSelection.pick(info, info.id).audio?.takeIf { it.isUrl && it.itagItem != null && it.deliveryMethod == DeliveryMethod.PROGRESSIVE_HTTP }

    @Volatile internal var finishing = false

    fun schedule(replace: Boolean = false) {
        if (!::app.isInitialized) return
        val request = OneTimeWorkRequestBuilder<DownloadWorker>()
            .setConstraints(
                Constraints.Builder()
                    .setRequiredNetworkType(if (wifiOnly) NetworkType.UNMETERED else NetworkType.CONNECTED)
                    .setRequiresStorageNotLow(true)
                    .build(),
            )
            .build()
        val policy = when {
            replace -> ExistingWorkPolicy.REPLACE

            finishing -> ExistingWorkPolicy.APPEND_OR_REPLACE
            else -> ExistingWorkPolicy.KEEP
        }

        finishing = false
        WorkManager.getInstance(app).enqueueUniqueWork(WORK, policy, request)
    }

    internal fun nextPending(): Entry? {
        makeRoom()
        if (full) return null
        return entries.values
            .filter { it.status == Status.Queued || it.status == Status.Downloading }
            .minWithOrNull(compareBy({ it.source.ordinal }, { it.addedAt }))
    }

    private fun owns(e: Entry) = entries[e.id]?.addedAt == e.addedAt

    internal val anyPending get() = entries.values.any { it.status == Status.Queued || it.status == Status.Downloading }

    internal suspend fun download(e: Entry, report: (Entry) -> Unit) = withContext(Dispatchers.IO) {
        val c = cache ?: error("no media cache")
        val info = BotCheck.withoutWaiting(e.id) { StreamCache.getOrLoad(e.id) }
        val audioStream = pickAudio(info) ?: throw IOException("no audio stream")
        val videoStream = e.height?.let { pickVideo(info, it) ?: throw IOException("no video stream") }
        val seconds = info.duration.takeIf { it > 0 } ?: throw IOException("unknown length")

        val video = videoStream?.let { trackOf(e.id, it, seconds) }
        val audio = trackOf(e.id, audioStream, seconds)
        listOfNotNull(e.video, e.audio).filter { old -> listOfNotNull(video, audio).none { it.key == old.key } }.forEach { runCatching { c.removeResource(it.key) } }
        val total = (video?.bytes ?: 0) + audio.bytes

        var current = e.copy(status = Status.Downloading, height = videoStream?.height ?: e.height, video = video, audio = audio, totalBytes = total, error = null)
        if (!withContext(Dispatchers.Main) { owns(e).also { if (it) { entries[e.id] = current; save() } } }) return@withContext

        val snapshot = runCatching { snapshotOf(e.id, info) }.onFailure { AppLog.w(TAG, "downloads: details for ${e.id}", it) }.getOrNull()
        saveThumbnail(e.id, e.item.thumbnail)
        val source = CacheDataSource.Factory().setCache(c).setUpstreamDataSourceFactory(upstream).createDataSource()
        val startedAt = android.os.SystemClock.elapsedRealtime()
        var lastReport = 0L
        for ((stream, track) in listOfNotNull(videoStream?.let { it to video!! }, audioStream to audio)) {
            var at = 0L
            while (at < track.bytes) {
                ensureActive()
                if (!owns(e)) return@withContext
                val length = minOf(ChunkBytes, track.bytes - at)
                if (!c.isCached(track.key, at, length)) {
                    val spec = DataSpec.Builder().setUri(stream.content).setKey(track.key).setPosition(at).setLength(length).build()
                    try {
                        CacheWriter(source, spec, null, null).cache()
                    } catch (x: HttpDataSource.InvalidResponseCodeException) {

                        if (x.responseCode != 403 && x.responseCode != 404) throw x
                        throw LinksExpired(e.id)
                    }
                }
                at += length
                val done = listOfNotNull(video, audio).sumOf { c.getCachedBytes(it.key, 0, it.bytes) }
                val now = android.os.SystemClock.elapsedRealtime()
                if (now - lastReport > 400) {
                    lastReport = now
                    current = current.copy(doneBytes = done)
                    report(current)
                }
            }
        }
        val complete = listOfNotNull(video, audio).all { c.isCached(it.key, 0, it.bytes) }
        if (!complete) throw IOException("bytes missing after download")
        current = current.copy(status = Status.Done, doneBytes = total, snapshot = snapshot?.toString() ?: current.snapshot)
        withContext(Dispatchers.Main) { if (owns(e)) { entries[e.id] = current; save() } }
        AppLog.i(TAG, "downloads: ${e.id} ready (${total / 1024} KB in ${android.os.SystemClock.elapsedRealtime() - startedAt} ms)")
    }

    internal fun requeueStuck() {
        val stuck = entries.values.filter { it.status == Status.Downloading }
        if (stuck.isEmpty()) return
        stuck.forEach { entries[it.id] = it.copy(status = Status.Queued) }
        save()
    }

    internal class LinksExpired(id: String) : IOException("links expired for $id")

    internal fun report(e: Entry) = main.post { if (owns(e)) entries[e.id] = e }

    internal fun fail(e: Entry, why: Throwable) = main.post {
        val now = entries[e.id]?.takeIf { owns(e) } ?: return@post
        entries[e.id] = now.copy(status = Status.Failed, error = YouTube.friendlyError(why))
        save()
    }

    internal fun testCache(): SimpleCache? = cache
    internal fun putReadyForTest(e: Entry) = main.post { entries[e.id] = e; save() }

    private fun keyOf(id: String, itag: Int) = "skipjack-dl://$id/$itag"

    private fun trackOf(id: String, s: Stream, seconds: Long): Track {
        val itag = s.itagItem ?: throw IOException("no itag")
        val key = keyOf(id, itag.id)
        val xml = YoutubeProgressiveDashManifestCreator.fromProgressiveStreamingUrl(s.content, itag, seconds)
        val manifest = xml.replace(Regex("<BaseURL>[^<]*</BaseURL>"), "<BaseURL>$key</BaseURL>")
        val bytes = itag.contentLength.takeIf { it > 0 } ?: throw IOException("unknown size for itag ${itag.id}")
        return Track(key, itag.id, manifest, bytes)
    }

    private fun removeBytes(e: Entry) {
        val c = cache ?: return
        listOfNotNull(e.video, e.audio).forEach { runCatching { c.removeResource(it.key) } }

        c.keys.filter { it.startsWith("skipjack-dl://${e.id}/") }.forEach { runCatching { c.removeResource(it) } }
        File(dir, "thumbs/${e.id}.jpg").delete()
        File(dir, "captions").listFiles()?.filter { it.name.startsWith(e.id + "_") }?.forEach { it.delete() }
    }

    private suspend fun snapshotOf(id: String, info: StreamInfo): JSONObject {
        val d = YouTube.details(id, wait = false)
        val o = JSONObject()
            .put("title", d.item.title).put("channel", d.item.channel).put("channelUrl", d.item.channelUrl)
            .put("avatar", d.item.avatar).put("durationSec", d.item.durationSec).put("views", d.item.views).put("uploaded", d.item.uploaded)
            .put("description", d.description.text)
            .put("links", JSONArray().apply { d.description.links.forEach { put(JSONObject().put("s", it.start).put("e", it.end).put("u", it.url)) } })
            .put("likes", d.likes).put("subscribers", d.subscribers)
            .put("aspect", d.aspect?.toDouble())
            .put("music", YouTube.isMusic(info))
            .put("chapters", JSONArray().apply { d.chapters.forEach { put(JSONObject().put("ms", it.startMs).put("t", it.title)) } })

        val captionDir = File(dir, "captions").apply { mkdirs() }
        val kept = JSONArray()
        d.captions.sortedBy { if (it.auto) 1 else 0 }.take(MaxCaptionFiles).forEachIndexed { i, t ->
            runCatching {
                val body = Net.client.newCall(okhttp3.Request.Builder().url(t.url).header("User-Agent", Net.USER_AGENT).build()).execute()
                    .use { r -> if (!r.isSuccessful) null else r.body?.string() }
                if (!body.isNullOrBlank()) {
                    val file = "${id}_$i.srv3"
                    File(captionDir, file).writeText(body)
                    kept.put(JSONObject().put("lang", t.language).put("auto", t.auto).put("url", t.url).put("file", file))
                }
            }
        }
        o.put("captions", kept)
        val segments = runCatching { SponsorBlock.fetch(id) }.getOrDefault(emptyList())
        o.put("segments", JSONArray().apply { segments.forEach { put(JSONObject().put("uuid", it.uuid).put("category", it.category.key).put("start", it.startMs).put("end", it.endMs)) } })
        return o
    }

    private fun detailsFrom(e: Entry, s: JSONObject?): VideoDetails {
        val item = withLocalThumb(
            if (s == null) e.item else e.item.copy(
                title = s.optString("title").ifBlank { e.item.title },
                channel = s.optString("channel").ifBlank { e.item.channel },
                channelUrl = s.optString("channelUrl").ifBlank { null } ?: e.item.channelUrl,
                avatar = s.optString("avatar").ifBlank { null } ?: e.item.avatar,
                durationSec = s.optLong("durationSec", e.item.durationSec),
                views = s.optLong("views", e.item.views),
                uploaded = s.optString("uploaded").ifBlank { null } ?: e.item.uploaded,
            ),
        )
        val links = s?.optJSONArray("links")?.let { a -> (0 until a.length()).mapNotNull { i -> a.optJSONObject(i)?.let { DescriptionLink(it.optInt("s"), it.optInt("e"), it.optString("u")) } } }.orEmpty()
        val chapters = s?.optJSONArray("chapters")?.let { a -> (0 until a.length()).mapNotNull { i -> a.optJSONObject(i)?.let { Chapter(it.optLong("ms"), it.optString("t")) } } }.orEmpty()
        val captions = s?.optJSONArray("captions")?.let { a -> (0 until a.length()).mapNotNull { i -> a.optJSONObject(i)?.let { CaptionTrack(it.optString("lang"), it.optBoolean("auto"), it.optString("url")) } } }.orEmpty()
        return VideoDetails(
            item = item,
            description = Description(s?.optString("description").orEmpty(), links),
            likes = s?.optLong("likes", -1) ?: -1,
            subscribers = s?.optLong("subscribers", -1) ?: -1,
            related = emptyList(),
            playable = true,
            quality = e.height?.let { "${it}p" },
            qualities = listOfNotNull(e.height),
            aspect = s?.optDouble("aspect")?.takeIf { !it.isNaN() && it > 0 }?.toFloat(),
            chapters = chapters,
            captions = captions,
        )
    }

    fun overlay(d: VideoDetails): VideoDetails {
        val e = entries[d.item.id]?.takeIf { it.ready } ?: return d

        return d.copy(quality = e.height?.let { "${it}p" }, qualities = listOfNotNull(e.height), playable = true, audioTracks = emptyList(), audioTrackId = null)
    }

    private fun saveThumbnail(id: String, url: String?) {
        val target = File(dir, "thumbs/$id.jpg")
        if (target.exists()) return
        val link = url?.takeIf { it.startsWith("http") } ?: "https://i.ytimg.com/vi/$id/hqdefault.jpg"
        runCatching {
            target.parentFile?.mkdirs()
            Net.client.newCall(okhttp3.Request.Builder().url(link).build()).execute().use { r ->
                if (r.isSuccessful) r.body?.byteStream()?.use { input -> target.outputStream().use { input.copyTo(it) } }
            }
        }.onFailure { target.delete() }
    }

    private fun save() {

        val all = entries.values.toList()
        val target = indexFile
        io.execute {
            runCatching {
                val json = JSONArray().apply { all.forEach { put(it.toJson()) } }.toString()
                val tmp = File(target.path + ".tmp")
                tmp.writeText(json)
                tmp.renameTo(target)
            }.onFailure { AppLog.w(TAG, "downloads: couldn't save", it) }
        }
    }

    private fun loadFromDisk(c: SimpleCache?): Map<String, Entry> {
        if (!indexFile.exists()) return emptyMap()
        val out = LinkedHashMap<String, Entry>()
        runCatching {
            val arr = JSONArray(indexFile.readText())
            for (i in 0 until arr.length()) {
                var e = entryFrom(arr.getJSONObject(i)) ?: continue

                if (e.ready && !complete(c, e)) e = e.copy(status = Status.Queued)
                if (e.status == Status.Downloading) e = e.copy(status = Status.Queued)
                out[e.id] = e
            }
        }.onFailure { AppLog.w(TAG, "downloads: unreadable index; starting empty", it) }
        return out
    }

    private fun pruneOrphans() {
        val c = cache ?: return

        fun keeps(id: String, key: String?): Boolean {
            val e = entries[id] ?: return false

            return key == null || !e.ready || listOfNotNull(e.video, e.audio).any { it.key == key }
        }
        Thread({
            runCatching {
                var freed = 0L
                c.keys.filter { it.startsWith("skipjack-dl://") }.forEach { key ->
                    val id = key.removePrefix("skipjack-dl://").substringBefore('/')
                    if (!keeps(id, key)) { freed += c.getCachedBytes(key, 0, Long.MAX_VALUE).coerceAtLeast(0); c.removeResource(key) }
                }
                File(dir, "thumbs").listFiles()?.filter { !keeps(it.nameWithoutExtension, null) }?.forEach { it.delete() }
                File(dir, "captions").listFiles()?.filter { !keeps(it.name.substringBeforeLast('_'), null) }?.forEach { it.delete() }
                if (freed > 0) AppLog.i(TAG, "downloads: ${freed / 1024} KB no download owned, freed")
            }.onFailure { AppLog.w(TAG, "downloads: orphan check failed", it) }
        }, "downloads-prune").start()
    }

    private fun complete(c: SimpleCache?, e: Entry): Boolean {
        if (c == null) return false
        return listOfNotNull(e.video, e.audio).let { tracks -> tracks.isNotEmpty() && e.audio != null && tracks.all { c.isCached(it.key, 0, it.bytes) } }
    }

    private fun Entry.toJson() = JSONObject()
        .put("id", item.id).put("title", item.title).put("channel", item.channel).put("channelUrl", item.channelUrl)
        .put("thumbnail", item.thumbnail).put("avatar", item.avatar).put("durationSec", item.durationSec)
        .put("views", item.views).put("uploaded", item.uploaded)
        .put("height", height ?: 0).put("source", source.name).put("addedAt", addedAt).put("status", status.name)
        .put("video", video?.toJson()).put("audio", audio?.toJson())
        .put("doneBytes", doneBytes).put("totalBytes", totalBytes).put("error", error).put("snapshot", snapshot)

    private fun Track.toJson() = JSONObject().put("key", key).put("itag", itag).put("manifest", manifest).put("bytes", bytes)

    private fun entryFrom(o: JSONObject): Entry? = runCatching {
        fun track(t: JSONObject?) = t?.let { Track(it.getString("key"), it.getInt("itag"), it.getString("manifest"), it.getLong("bytes")) }
        Entry(
            item = VideoItem(
                id = o.getString("id"), title = o.optString("title"), channel = o.optString("channel"),
                channelUrl = o.optString("channelUrl").ifBlank { null }, thumbnail = o.optString("thumbnail").ifBlank { null },
                avatar = o.optString("avatar").ifBlank { null }, durationSec = o.optLong("durationSec"),
                views = o.optLong("views", -1), uploaded = o.optString("uploaded").ifBlank { null },
            ),
            height = o.optInt("height").takeIf { it > 0 },
            source = runCatching { Source.valueOf(o.optString("source")) }.getOrDefault(Source.Manual),
            addedAt = o.optLong("addedAt"),
            status = runCatching { Status.valueOf(o.optString("status")) }.getOrDefault(Status.Queued),
            video = track(o.optJSONObject("video")),
            audio = track(o.optJSONObject("audio")),
            doneBytes = o.optLong("doneBytes"),
            totalBytes = o.optLong("totalBytes"),
            error = o.optString("error").ifBlank { null },
            snapshot = o.optString("snapshot").ifBlank { null },
        )
    }.getOrNull()

    private fun watchNetwork(context: Context) {
        val cm = context.getSystemService(ConnectivityManager::class.java) ?: return
        fun update(caps: NetworkCapabilities?) {
            val m = caps != null && !caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_NOT_METERED)
            online = caps?.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET) == true
            main.post { metered = m }
        }
        update(cm.getNetworkCapabilities(cm.activeNetwork))
        runCatching {
            cm.registerDefaultNetworkCallback(object : ConnectivityManager.NetworkCallback() {
                override fun onCapabilitiesChanged(network: Network, caps: NetworkCapabilities) = update(caps)
                override fun onLost(network: Network) = update(null)
            })
        }
    }

    internal const val ChannelId = "downloads"

    internal fun ensureChannel(context: Context) {
        if (Build.VERSION.SDK_INT < 26) return
        val nm = context.getSystemService(NotificationManager::class.java) ?: return
        if (nm.getNotificationChannel(ChannelId) != null) return
        nm.createNotificationChannel(NotificationChannel(ChannelId, str(R.string.dl_channel), NotificationManager.IMPORTANCE_LOW))
    }
}

internal fun evictionsFor(
    entries: Collection<Downloads.Entry>, used: Long, limit: Long, playingId: String?, watchedOrder: List<String>,
): List<Downloads.Entry> {
    if (used < limit) return emptyList()
    val rank = watchedOrder.withIndex().associate { it.value to it.index }
    val out = ArrayList<Downloads.Entry>()
    var left = used
    entries.filter { it.ready && it.id != playingId && it.id in rank }
        .sortedBy { rank.getValue(it.id) }
        .forEach { if (left >= limit) { out += it; left -= it.totalBytes } }
    return out
}

@OptIn(UnstableApi::class)
class DownloadWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        withContext(Dispatchers.Main) { Downloads.finishing = false }
        Downloads.ensureChannel(applicationContext)

        if (Downloads.autoWatchLater && Account.signedIn) {
            runCatching { InnerTube.playlist("WL").videos.take(Downloads.WatchLaterCount) }
                .onSuccess { Downloads.syncWatchLater(it) }
                .onFailure { AppLog.w("MyTube", "downloads: Watch later not read (${it.message})") }
            kotlinx.coroutines.delay(200)
        }
        val expiredOnce = HashSet<String>()
        try {
            while (true) {
                val next = withContext(Dispatchers.Main) { Downloads.nextPending().also { Downloads.finishing = it == null } } ?: break

                val foreground = runCatching { setForeground(foregroundInfo(next, 0f)) }
                    .onFailure { AppLog.w("MyTube", "downloads: not in the foreground (${it.javaClass.simpleName}); carrying on") }
                    .isSuccess
                try {
                    Downloads.download(next) { e ->
                        Downloads.report(e)
                        if (foreground) runCatching { notificationManager()?.notify(NOTE_ID, notification(e, e.progress)) }
                            .onFailure { AppLog.w("MyTube", "downloads: progress notification", it) }
                    }
                } catch (x: kotlinx.coroutines.CancellationException) {
                    throw x
                } catch (x: Downloads.LinksExpired) {

                    StreamCache.invalidate(next.id)
                    if (!expiredOnce.add(next.id)) { Downloads.fail(next, x); kotlinx.coroutines.delay(200) }
                } catch (x: Exception) {
                    AppLog.w("MyTube", "downloads: ${next.id} failed", x)
                    Downloads.fail(next, x)
                    kotlinx.coroutines.delay(200)
                }
            }
        } finally {

            notificationManager()?.cancel(NOTE_ID)
            withContext(kotlinx.coroutines.NonCancellable + Dispatchers.Main) { Downloads.requeueStuck() }
        }
        return Result.success()
    }

    private fun notificationManager() = applicationContext.getSystemService(NotificationManager::class.java)

    private fun notification(e: Downloads.Entry, progress: Float) = NotificationCompat.Builder(applicationContext, Downloads.ChannelId)
        .setSmallIcon(android.R.drawable.stat_sys_download)
        .setContentTitle(str(R.string.dl_notification_title))
        .setContentText(e.item.title)
        .setProgress(100, (progress * 100).toInt(), progress <= 0f)
        .setOngoing(true)
        .setOnlyAlertOnce(true)
        .setSilent(true)
        .setContentIntent(
            android.app.PendingIntent.getActivity(
                applicationContext, 7, android.content.Intent(applicationContext, MainActivity::class.java).putExtra(EXTRA_OPEN_DOWNLOADS, true)
                    .addFlags(android.content.Intent.FLAG_ACTIVITY_SINGLE_TOP),
                android.app.PendingIntent.FLAG_IMMUTABLE or android.app.PendingIntent.FLAG_UPDATE_CURRENT,
            ),
        )
        .build()

    private fun foregroundInfo(e: Downloads.Entry, progress: Float): ForegroundInfo =
        if (Build.VERSION.SDK_INT >= 29) ForegroundInfo(NOTE_ID, notification(e, progress), ServiceInfo.FOREGROUND_SERVICE_TYPE_DATA_SYNC)
        else ForegroundInfo(NOTE_ID, notification(e, progress))

    companion object {
        private const val NOTE_ID = 4711
        const val EXTRA_OPEN_DOWNLOADS = "com.hiaashuu.yootube.OPEN_DOWNLOADS"
    }
}
