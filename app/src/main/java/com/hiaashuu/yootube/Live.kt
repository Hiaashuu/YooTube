package com.hiaashuu.yootube

import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.app.NotificationCompat
import androidx.core.app.NotificationManagerCompat
import androidx.work.Constraints
import androidx.work.CoroutineWorker
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.WorkManager
import androidx.work.WorkerParameters
import androidx.work.workDataOf
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.Request
import org.json.JSONObject
import java.time.Instant
import java.time.ZoneId

import java.time.temporal.ChronoUnit
import java.util.concurrent.TimeUnit

object LiveSetting {
    private const val KEY = "live_streams"
    private var prefs: SharedPreferences? = null

    var show by mutableStateOf(true)
        private set

    fun init(context: Context) {
        prefs = context.getSharedPreferences("playback", Context.MODE_PRIVATE)
        show = prefs?.getBoolean(KEY, true) ?: true
    }

    fun set(on: Boolean) {
        show = on
        prefs?.edit()?.putBoolean(KEY, on)?.apply()
    }
}

internal const val LiveBehindMs = 12_000L

sealed interface LiveStatus {

    data class Scheduled(val startsAt: Long, val title: String, val channel: String, val channelId: String?) : LiveStatus

    data object Started : LiveStatus

    data object Gone : LiveStatus
}

object LiveSchedule {

    fun isOffline(t: Throwable): Boolean =
        generateSequence(t) { it.cause.takeIf { c -> c !== it } }.any { it.message.orEmpty().contains("LIVE_STREAM_OFFLINE") }

    suspend fun status(id: String): LiveStatus = withContext(Dispatchers.IO) {
        parseStatus(InnerTube.post("player", JSONObject().put("videoId", id), anonymous = true))
    }

    internal fun parseStatus(root: JSONObject): LiveStatus {
        val details = root.optJSONObject("videoDetails")
        val playability = root.optJSONObject("playabilityStatus")
        val state = playability?.optString("status").orEmpty()
        val upcoming = details?.optBoolean("isUpcoming") == true || state == "LIVE_STREAM_OFFLINE"
        if (!upcoming) return when {
            state == "ERROR" || state == "UNPLAYABLE" -> LiveStatus.Gone

            details != null && details.optString("videoId").isNotBlank() -> LiveStatus.Started
            state == "OK" -> LiveStatus.Started
            else -> throw java.io.IOException("no stream state in YouTube's answer ($state)")
        }
        val slate = playability?.findObject("liveStreamOfflineSlateRenderer")
        val startsAt = slate?.optString("scheduledStartTime")?.toLongOrNull()
            ?: root.findObject("liveBroadcastDetails")?.optString("startTimestamp")?.let { runCatching { java.time.OffsetDateTime.parse(it).toEpochSecond() }.getOrNull() }
            ?: 0L
        return LiveStatus.Scheduled(
            startsAt = startsAt,
            title = details?.optString("title").orEmpty(),
            channel = details?.optString("author").orEmpty(),
            channelId = details?.optString("channelId")?.takeIf { it.startsWith("UC") },
        )
    }
}

fun watchingLine(count: Long): String = plural(R.plurals.live_watching, compactQuantity(count), formatCount(count))
fun waitingLine(count: Long): String = plural(R.plurals.live_waiting, compactQuantity(count), formatCount(count))

fun startsAtLabel(epochSec: Long, now: Long = System.currentTimeMillis()): String {
    val locale = AppLanguage.locale
    val zone = ZoneId.systemDefault()
    val at = Instant.ofEpochSecond(epochSec).atZone(zone)
    val today = Instant.ofEpochMilli(now).atZone(zone).toLocalDate()
    val time = android.icu.text.DateFormat.getPatternInstance(android.icu.text.DateFormat.HOUR_MINUTE, latinDigitsLocale(locale))
        .format(java.util.Date(epochSec * 1000))
    return when (ChronoUnit.DAYS.between(today, at.toLocalDate())) {
        0L -> time
        1L -> android.icu.text.RelativeDateTimeFormatter.getInstance(
            latinDigitsLocale(locale), null, android.icu.text.RelativeDateTimeFormatter.Style.LONG,
            android.icu.text.DisplayContext.CAPITALIZATION_FOR_BEGINNING_OF_SENTENCE,
        ).format(android.icu.text.RelativeDateTimeFormatter.Direction.NEXT, android.icu.text.RelativeDateTimeFormatter.AbsoluteUnit.DAY) + " " + time
        else -> android.icu.text.DateFormat.getPatternInstance(android.icu.text.DateFormat.ABBR_MONTH_DAY, latinDigitsLocale(locale))
            .format(java.util.Date(epochSec * 1000)) + ", " + time
    }
}

fun liveSinceLine(epochMs: Long, now: Long = System.currentTimeMillis()): String? {
    if (epochMs <= 0L) return null
    return str(R.string.live_started, displayAge(YouTube.relativeTime(Instant.ofEpochMilli(epochMs), Instant.ofEpochMilli(now))) ?: return null)
}

fun countdownText(startsAt: Long, now: Long = System.currentTimeMillis()): String? {
    val left = startsAt * 1000 - now
    if (startsAt <= 0 || left <= 0) return null
    val s = left / 1000
    val days = s / 86_400
    val clock = String.format(java.util.Locale.US, "%02d:%02d:%02d", (s % 86_400) / 3600, (s % 3600) / 60, s % 60)
    return if (days > 0) str(R.string.live_countdown_days, wholeCount(days.toInt()), clock) else clock
}

fun behindText(ms: Long): String = "−" + formatDuration(ms.coerceAtLeast(0L))

fun windowStartText(windowMs: Long): String {
    val minutes = (windowMs / 60_000L).coerceAtLeast(1L)
    val (amount, unit) = if (minutes >= 60) minutes / 60.0 to android.icu.text.RelativeDateTimeFormatter.RelativeUnit.HOURS
    else minutes.toDouble() to android.icu.text.RelativeDateTimeFormatter.RelativeUnit.MINUTES
    return android.icu.text.RelativeDateTimeFormatter.getInstance(
        latinDigitsLocale(AppLanguage.locale), android.icu.text.NumberFormat.getInstance(latinDigitsLocale(AppLanguage.locale)).apply { maximumFractionDigits = 0 },
        android.icu.text.RelativeDateTimeFormatter.Style.SHORT, android.icu.text.DisplayContext.CAPITALIZATION_NONE,
    ).format(kotlin.math.floor(amount), android.icu.text.RelativeDateTimeFormatter.Direction.LAST, unit)
}

fun airedAtText(epochMs: Long): String =
    android.icu.text.DateFormat.getPatternInstance(android.icu.text.DateFormat.HOUR_MINUTE, latinDigitsLocale(AppLanguage.locale)).format(java.util.Date(epochMs))

private fun latinDigitsLocale(locale: java.util.Locale): android.icu.util.ULocale =
    android.icu.util.ULocale.forLocale(locale).setKeywordValue("numbers", "latn")

object LiveReminders {
    private const val CHANNEL = "live_reminders"
    private const val TAG = "MyTube"
    private const val RECHECK_MS = 90_000L
    private const val LATE_GIVE_UP_MS = 30 * 60_000L
    @Volatile private var prefs: SharedPreferences? = null

    private val touched = HashSet<String>()

    private val pending = LinkedHashMap<String, String?>()
    @Volatile private var loaded = false

    val set = mutableStateMapOf<String, Long>()

    fun init(context: Context) {

        StartupIo.loadPrefs("live reminders", context, "live_reminders", { p ->
            buildList {
                p.all.forEach { (id, v) ->
                    runCatching { add(id to JSONObject(v as String).optLong("startsAt")) }
                }
            }
        }) { p, read ->
            synchronized(pending) {
                prefs = p
                if (pending.isNotEmpty()) {
                    val edit = p.edit()
                    pending.forEach { (id, value) -> if (value == null) edit.remove(id) else edit.putString(id, value) }
                    edit.apply()
                    pending.clear()
                }
            }
            read.forEach { (id, startsAt) -> if (id !in touched && id !in set) set[id] = startsAt }
            loaded = true
        }
    }

    private suspend fun awaitLoaded() {
        if (loaded) return
        kotlinx.coroutines.withTimeoutOrNull(3_000L) {
            while (!loaded) kotlinx.coroutines.delay(10)
        }
    }

    private fun persist(id: String, json: String?) {
        synchronized(pending) {
            val p = prefs
            if (p != null) {
                if (json == null) p.edit().remove(id).apply() else p.edit().putString(id, json).apply()
            } else if (!loaded) {
                pending[id] = json
            }
        }
    }

    fun isSet(id: String) = id in set

    fun toggle(context: Context, item: VideoItem, startsAt: Long): Boolean {
        if (isSet(item.id)) { remove(context, item.id); return false }
        val json = JSONObject()
            .put("title", item.title).put("channel", item.channel)
            .put("channelUrl", item.channelUrl).put("thumbnail", item.thumbnail)
            .put("startsAt", startsAt)
        persist(item.id, json.toString())
        touched += item.id
        set[item.id] = startsAt
        schedule(context, item.id, delayMs = (startsAt * 1000 - System.currentTimeMillis()).coerceAtLeast(0L))
        AppLog.i(TAG, "live reminder set for ${item.id} at $startsAt")
        return true
    }

    fun remove(context: Context, id: String) {
        persist(id, null)
        touched += id
        set.remove(id)
        WorkManager.getInstance(context).cancelUniqueWork("live-reminder-$id")
    }

    private fun schedule(context: Context, id: String, delayMs: Long, fromWorker: Boolean = false) {
        val request = OneTimeWorkRequestBuilder<LiveReminderWorker>()
            .setInitialDelay(delayMs, TimeUnit.MILLISECONDS)
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .setInputData(workDataOf("id" to id))
            .build()
        WorkManager.getInstance(context).enqueueUniqueWork("live-reminder-$id", if (fromWorker) ExistingWorkPolicy.APPEND_OR_REPLACE else ExistingWorkPolicy.REPLACE, request)
    }

    internal suspend fun fire(context: Context, id: String): Boolean {
        awaitLoaded()
        prefs?.getString(id, null) ?: return true
        val status = runCatching { LiveSchedule.status(id) }.onFailure { AppLog.w(TAG, "live reminder $id: no answer (${it.message})") }.getOrNull()
            ?: return false

        val saved = prefs?.getString(id, null)?.let { runCatching { JSONObject(it) }.getOrNull() } ?: return true
        val now = System.currentTimeMillis()
        when (status) {
            LiveStatus.Gone -> {
                AppLog.i(TAG, "live reminder $id: the stream is gone; dropped")
                forget(id)
                return true
            }
            is LiveStatus.Scheduled -> {
                val due = status.startsAt * 1000
                if (status.startsAt > 0 && due > now + 2 * 60_000L) {

                    saved.put("startsAt", status.startsAt).remove("dueSince")
                    persist(id, saved.toString())
                    withContext(Dispatchers.Main) { touched += id; set[id] = status.startsAt }
                    schedule(context, id, due - now, fromWorker = true)
                    AppLog.i(TAG, "live reminder $id: waiting for ${status.startsAt}")
                    return true
                }

                val dueSince = saved.optLong("startsAt").takeIf { it > 0 }?.times(1000) ?: saved.optLong("dueSince").takeIf { it > 0 } ?: now
                if (!saved.has("dueSince")) { saved.put("dueSince", dueSince); persist(id, saved.toString()) }
                if (now - dueSince < LATE_GIVE_UP_MS) {
                    schedule(context, id, RECHECK_MS, fromWorker = true)
                    return true
                }
            }
            LiveStatus.Started -> Unit
        }
        notify(context, id, saved, live = status == LiveStatus.Started)
        forget(id)
        return true
    }

    internal suspend fun forget(id: String) {
        awaitLoaded()
        persist(id, null)
        withContext(Dispatchers.Main) { touched += id; set.remove(id) }
    }

    private fun notify(context: Context, id: String, saved: JSONObject, live: Boolean) {
        if (!canNotify(context)) { AppLog.w(TAG, "live reminder $id: notifications are off"); return }
        val channel = saved.optString("channel")
        val title = saved.optString("title")
        val picture = runCatching { fetchBitmap("https://i.ytimg.com/vi/$id/mqdefault.jpg") }.getOrNull()
        val open = Intent(context, MainActivity::class.java)
            .setAction(Intent.ACTION_VIEW)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            .putExtra(NewVideos.EXTRA_ID, id)
            .putExtra(NewVideos.EXTRA_TITLE, title)
            .putExtra(NewVideos.EXTRA_CHANNEL, channel)
        val notification = NotificationCompat.Builder(context, CHANNEL)
            .setSmallIcon(R.drawable.ic_stat_yootube)
            .setContentTitle(str(if (live) R.string.live_reminder_live else R.string.live_reminder_starting, channel.ifBlank { title }))
            .setContentText(title)
            .setShowWhen(true)
            .apply {
                if (picture != null) {
                    setLargeIcon(picture)
                    setStyle(NotificationCompat.BigPictureStyle().bigPicture(picture).bigLargeIcon(null as Bitmap?))
                }
            }
            .setAutoCancel(true)
            .setContentIntent(PendingIntent.getActivity(context, ("live" + id).hashCode(), open, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT))
            .build()
        runCatching { NotificationManagerCompat.from(context).notify(("live" + id).hashCode(), notification) }
            .onSuccess { AppLog.i(TAG, "live reminder $id: notified (${if (live) "live" else "due"})") }
            .onFailure { AppLog.w(TAG, "live reminder $id: couldn't post (${it.message})") }
    }

    fun canNotify(context: Context): Boolean {
        if (!NotificationManagerCompat.from(context).areNotificationsEnabled()) return false
        val manager = context.getSystemService(NotificationManager::class.java) ?: return true
        manager.createNotificationChannel(
            NotificationChannel(CHANNEL, str(R.string.live_reminder_channel), NotificationManager.IMPORTANCE_HIGH).apply {
                description = str(R.string.live_reminder_channel_description)
            },
        )
        return manager.getNotificationChannel(CHANNEL)?.importance != NotificationManager.IMPORTANCE_NONE
    }

    private fun fetchBitmap(url: String): Bitmap? {
        val request = Request.Builder().url(url).header("User-Agent", Net.USER_AGENT).build()
        Net.client.newCall(request).execute().use { r ->
            if (!r.isSuccessful) return null
            return r.body?.byteStream()?.use(BitmapFactory::decodeStream)
        }
    }
}

class LiveReminderWorker(context: Context, params: WorkerParameters) : CoroutineWorker(context, params) {
    override suspend fun doWork(): Result {
        val id = inputData.getString("id") ?: return Result.success()
        if (LiveReminders.fire(applicationContext, id)) return Result.success()

        if (runAttemptCount < 12) return Result.retry()
        AppLog.w("MyTube", "live reminder $id: no answer after ${runAttemptCount + 1} tries; dropped")
        LiveReminders.forget(id)
        return Result.success()
    }
}

internal fun scheduledLine(startsAt: Long): String? = if (startsAt > 0) str(R.string.live_scheduled_for, startsAtLabel(startsAt)) else null

fun androidx.media3.common.Player.liveBehindMs(): Long {
    if (!isCurrentMediaItemLive) return 0L
    val timeline = currentTimeline
    if (timeline.isEmpty) return 0L
    val window = timeline.getWindow(currentMediaItemIndex, androidx.media3.common.Timeline.Window())

    val target = window.liveConfiguration?.targetOffsetMs?.takeIf { it != androidx.media3.common.C.TIME_UNSET } ?: 0L
    val offset = currentLiveOffset.takeIf { it != androidx.media3.common.C.TIME_UNSET }?.let { (it - target).coerceAtLeast(0L) }
    val edge = window.defaultPositionMs.takeIf { it != androidx.media3.common.C.TIME_UNSET && it > 0 }
    val position = currentPosition
    return when {
        edge == null -> offset ?: 0L
        position <= 0L && offset != null -> maxOf(offset, edge)
        else -> (edge - position).coerceAtLeast(0L)
    }
}

fun androidx.media3.common.Player.liveEdgeMs(): Long {
    if (!isCurrentMediaItemLive || currentTimeline.isEmpty) return 0L
    val window = currentTimeline.getWindow(currentMediaItemIndex, androidx.media3.common.Timeline.Window())
    return window.defaultPositionMs.takeIf { it != androidx.media3.common.C.TIME_UNSET && it > 0 } ?: 0L
}

fun androidx.media3.common.Player.liveAiredAtMs(positionMs: Long = currentPosition): Long {
    if (!isCurrentMediaItemLive || currentTimeline.isEmpty) return 0L
    val window = currentTimeline.getWindow(currentMediaItemIndex, androidx.media3.common.Timeline.Window())
    return if (window.windowStartTimeMs != androidx.media3.common.C.TIME_UNSET) window.windowStartTimeMs + positionMs else 0L
}

fun androidx.media3.common.Player.reopenLiveAt(index: Int, airedAtMs: Long, mediaId: String?, staleUid: Any?) {
    seekToDefaultPosition(index)
    if (airedAtMs <= 0L) return
    val player = this
    val main = android.os.Handler(android.os.Looper.getMainLooper())
    lateinit var giveUp: Runnable
    val listener = object : androidx.media3.common.Player.Listener {
        override fun onTimelineChanged(timeline: androidx.media3.common.Timeline, reason: Int) {
            if (timeline.isEmpty || index >= timeline.windowCount) return
            val window = timeline.getWindow(index, androidx.media3.common.Timeline.Window())
            if (window.uid == staleUid || (mediaId != null && window.mediaItem.mediaId != mediaId)) return
            if (!window.isLive() || window.windowStartTimeMs == androidx.media3.common.C.TIME_UNSET || window.defaultPositionMs <= 0) return
            done()
            val at = (airedAtMs - window.windowStartTimeMs).coerceAtLeast(0L)
            if (at < window.defaultPositionMs) player.seekTo(index, at)
        }

        override fun onMediaItemTransition(mediaItem: androidx.media3.common.MediaItem?, reason: Int) {
            if (mediaId != null && mediaItem?.mediaId != mediaId) done()
        }

        fun done() {
            player.removeListener(this)
            main.removeCallbacks(giveUp)
        }
    }
    giveUp = Runnable { player.removeListener(listener) }
    addListener(listener)

    main.postDelayed(giveUp, 15_000L)
}

fun androidx.media3.common.Player.windowUidAt(index: Int): Any? =
    currentTimeline.takeIf { !it.isEmpty && index < it.windowCount }?.getWindow(index, androidx.media3.common.Timeline.Window())?.uid

object LiveEdgeWatch {
    @Volatile private var behind = 0L
    @Volatile private var at = 0L
    @Volatile private var id: String? = null

    fun note(mediaId: String?, behindMs: Long) { id = mediaId; behind = behindMs; at = android.os.SystemClock.elapsedRealtime() }

    fun clear() { id = null; at = 0L }

    fun recent(mediaId: String): Long? = behind.takeIf { id == mediaId && android.os.SystemClock.elapsedRealtime() - at < 30_000L }
}
