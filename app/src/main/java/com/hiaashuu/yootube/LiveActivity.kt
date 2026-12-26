package com.hiaashuu.yootube

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.SharedPreferences
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.drawable.Icon
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import androidx.annotation.OptIn
import androidx.annotation.RequiresApi
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.toArgb
import androidx.core.app.NotificationManagerCompat
import androidx.media3.common.C
import androidx.media3.common.Player
import androidx.media3.common.util.UnstableApi
import androidx.media3.common.util.Util
import okhttp3.Request
import java.util.concurrent.Executor

object LiveControls {
    private const val KEY = "live_controls"
    internal const val CHANNEL = "live_controls"
    internal const val EXTRA_OPEN = "com.hiaashuu.yootube.live.open"
    private var prefs: SharedPreferences? = null

    var on by mutableStateOf(false)
        private set

    var refusedBySystem by mutableStateOf(false)
        internal set

    fun supported(context: Context): Boolean {
        if (Build.VERSION.SDK_INT < 36) return false
        if (Build.VERSION.SDK_INT_FULL >= SDK_36_1) return true
        return context.getSystemService(NotificationManager::class.java)?.canPostPromotedNotifications() == true
    }

    var onScreen = false
        private set

    internal var target: LiveActivity? = null

    var openPlayer by mutableStateOf(false)

    fun init(context: Context) {
        prefs = context.getSharedPreferences("playback", Context.MODE_PRIVATE)
        on = prefs?.getBoolean(KEY, false) == true
    }

    fun set(value: Boolean) {
        on = value
        if (value) refusedBySystem = false
        prefs?.edit()?.putBoolean(KEY, value)?.apply()
    }

    fun setOnScreen(visible: Boolean) {
        if (onScreen == visible) return
        onScreen = visible
        target?.update()
    }

    fun canPromote(context: Context): Boolean {
        if (!supported(context) || !NotificationManagerCompat.from(context).areNotificationsEnabled()) return false
        val manager = context.getSystemService(NotificationManager::class.java) ?: return false
        if (!manager.canPostPromotedNotifications()) return false
        return manager.getNotificationChannel(CHANNEL)?.importance != NotificationManager.IMPORTANCE_NONE
    }

    fun openSettings(context: Context) {
        val appOff = !NotificationManagerCompat.from(context).areNotificationsEnabled()
        val action = if (!appOff && Build.VERSION.SDK_INT >= 36 && Build.VERSION.SDK_INT_FULL >= SDK_36_1) Settings.ACTION_APP_NOTIFICATION_PROMOTION_SETTINGS else Settings.ACTION_APP_NOTIFICATION_SETTINGS
        val intent = Intent(action).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        runCatching { context.startActivity(intent) }.recoverCatching {
            context.startActivity(
                Intent(Settings.ACTION_APP_NOTIFICATION_SETTINGS).putExtra(Settings.EXTRA_APP_PACKAGE, context.packageName)
                    .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
            )
        }.onFailure { AppLog.w(TAG, "live activity: no notification settings page (${it.message})") }
    }

    fun takeOpen(intent: Intent?) {
        if (intent?.getBooleanExtra(EXTRA_OPEN, false) != true) return
        intent.removeExtra(EXTRA_OPEN)
        openPlayer = true
    }

    private const val TAG = "MyTube"

    private const val SDK_36_1 = 3_600_001
}

class LiveControlsReceiver : BroadcastReceiver() {
    override fun onReceive(context: Context, intent: Intent) {
        LiveControls.target?.command(intent.action)
    }
}

@OptIn(UnstableApi::class)
class LiveActivity(
    private val service: Service,
    private val player: Player,
    private val io: Executor,
) : Player.Listener {
    private val manager = service.getSystemService(NotificationManager::class.java)
    private val main = Handler(Looper.getMainLooper())

    private var armed = false
    private var shown = false

    private var dismissed = false

    private var refused = false
    private var thumbId: String? = null
    private var thumb: Bitmap? = null
    private var postQueued = false

    init {
        player.addListener(this)
        LiveControls.target = this
    }

    fun release() {
        player.removeListener(this)
        main.removeCallbacksAndMessages(null)
        cancel()
        if (LiveControls.target === this) LiveControls.target = null
    }

    override fun onEvents(player: Player, events: Player.Events) {
        if (events.containsAny(
                Player.EVENT_PLAY_WHEN_READY_CHANGED,
                Player.EVENT_IS_PLAYING_CHANGED,
                Player.EVENT_PLAYBACK_STATE_CHANGED,
                Player.EVENT_MEDIA_ITEM_TRANSITION,
                Player.EVENT_MEDIA_METADATA_CHANGED,
                Player.EVENT_TIMELINE_CHANGED,
                Player.EVENT_POSITION_DISCONTINUITY,
                Player.EVENT_PLAYBACK_PARAMETERS_CHANGED,
            )
        ) update()
    }

    fun update() {
        if (LiveControls.onScreen) {
            armed = false
            dismissed = false
            refused = false
            cancel()
            return
        }
        if (player.playWhenReady) armed = true
        val wanted = LiveControls.on && armed && !dismissed && !refused &&
            player.currentMediaItem != null && player.playbackState != Player.STATE_ENDED
        val allowed = wanted && LiveControls.canPromote(service)
        if (wanted && !allowed && !saidNotAllowed) {
            saidNotAllowed = true
            AppLog.i(TAG, "live activity: not allowed (Android ${Build.VERSION.SDK_INT}, notifications or Live Updates off for YooTube)")
        }
        if (!allowed) cancel() else schedulePost()
    }

    private var saidNotAllowed = false

    fun command(action: String?) {
        when (action) {
            ACTION_BACK -> player.seekBack()
            ACTION_PLAY_PAUSE -> Util.handlePlayPauseButtonAction(player)
            ACTION_FORWARD -> player.seekForward()
            ACTION_DISMISSED -> {
                AppLog.i(TAG, "live activity: dismissed; back once the app has been on screen")
                dismissed = true
                shown = false
                main.removeCallbacks(refresh)
            }
        }
    }

    private fun schedulePost() {
        if (postQueued) return
        postQueued = true
        main.postDelayed({
            postQueued = false
            if (!LiveControls.onScreen && !dismissed && !refused && LiveControls.target === this) post()
        }, 120)
    }

    private val refresh = Runnable { update() }

    private fun post() {
        if (Build.VERSION.SDK_INT < 36) return
        val item = player.currentMediaItem ?: return
        loadThumb(item.mediaId)
        ensureChannel()
        val notification = build(item.mediaMetadata.title?.toString().orEmpty(), item.mediaMetadata.artist?.toString(), item.mediaId)
        val first = !shown
        runCatching { manager.notify(ID, notification) }
            .onSuccess {
                shown = true
                if (first) {
                    AppLog.i(TAG, "live activity: posted for ${item.mediaId}")
                    main.postDelayed(::checkPromoted, 1_000)
                }
            }
            .onFailure { AppLog.w(TAG, "live activity: couldn't post (${it.message})") }
        main.removeCallbacks(refresh)
        if (player.isPlaying) main.postDelayed(refresh, REFRESH_MS)
    }

    @RequiresApi(36)
    private fun build(title: String, channel: String?, videoId: String): Notification {
        val playing = player.playWhenReady
        val duration = player.duration.takeIf { it != C.TIME_UNSET && it > 0 }

        val live = player.isCurrentMediaItemLive
        val position = if (live && duration != null) (duration - player.liveBehindMs()).coerceAtLeast(0) else player.currentPosition.coerceAtLeast(0)
        val step = (player.seekBackIncrement / 1000).toInt()
        val open = Intent(service, MainActivity::class.java)
            .setAction(Intent.ACTION_VIEW)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_SINGLE_TOP)
            .putExtra(LiveControls.EXTRA_OPEN, true)
        return Notification.Builder(service, LiveControls.CHANNEL)

            .setSmallIcon(if (playing) R.drawable.ic_stat_yootube else androidx.media3.session.R.drawable.media3_icon_pause)
            .setColor(service.getColor(R.color.brand))
            .setContentTitle(title.ifEmpty { str(R.string.app_name) })
            .apply { if (!channel.isNullOrEmpty()) setContentText(channel) }
            .apply { thumb?.takeIf { thumbId == videoId }?.let { setLargeIcon(Icon.createWithBitmap(it)) } }
            .setStyle(progressStyle(videoId, duration, position))
            .setOngoing(true)
            .setOnlyAlertOnce(true)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .addExtras(Bundle().apply { putBoolean(EXTRA_REQUEST_PROMOTED_ONGOING, true) })
            .apply {

                if (live) {
                    setShowWhen(false)
                    if (android.os.Build.VERSION.SDK_INT >= 36) runCatching { setShortCriticalText(str(R.string.live_badge)) }
                } else if (player.isPlaying && duration != null) {
                    val speed = player.playbackParameters.speed.coerceAtLeast(0.1f)
                    setWhen(System.currentTimeMillis() + ((duration - position).coerceAtLeast(0) / speed).toLong())
                    setUsesChronometer(true)
                    setChronometerCountDown(true)
                    setShowWhen(true)
                } else {
                    setShowWhen(false)
                }
            }
            .setContentIntent(
                PendingIntent.getActivity(service, 0, open, PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT),
            )
            .setDeleteIntent(broadcast(ACTION_DISMISSED))
            .addAction(action(skipBackIcon(step), str(R.string.app_live_back, step.toString()), ACTION_BACK))
            .addAction(
                action(
                    if (playing) androidx.media3.session.R.drawable.media3_icon_pause else androidx.media3.session.R.drawable.media3_icon_play,
                    str(if (playing) R.string.bar_pause else R.string.bar_play),
                    ACTION_PLAY_PAUSE,
                ),
            )
            .addAction(action(skipForwardIcon(step), str(R.string.app_live_forward, step.toString()), ACTION_FORWARD))
            .build()
    }

    @RequiresApi(36)
    private fun progressStyle(videoId: String, duration: Long?, position: Long): Notification.ProgressStyle {
        val style = Notification.ProgressStyle().setStyledByProgress(true)
        if (duration == null) return style.setProgressIndeterminate(true)
        val total = (duration / 1000).toInt().coerceAtLeast(1)
        val pieces = mutableListOf<Notification.ProgressStyle.Segment>()
        var at = 0
        SponsorBlock.cached(videoId).orEmpty()
            .filter { it.action != SponsorBlock.Action.Off }
            .sortedBy { it.startMs }
            .forEach { s ->
                val start = (s.startMs / 1000).toInt().coerceIn(at, total)
                val end = (s.endMs / 1000).toInt().coerceIn(start, total)
                if (end - start < 1) return@forEach
                if (start > at) pieces += Notification.ProgressStyle.Segment(start - at)
                pieces += Notification.ProgressStyle.Segment(end - start).setColor(s.category.color.toArgb())
                at = end
            }
        if (at < total) pieces += Notification.ProgressStyle.Segment(total - at)
        val segments = if (pieces.size <= MAX_SEGMENTS) pieces else listOf(Notification.ProgressStyle.Segment(total))
        return style.setProgressSegments(segments).setProgress((position / 1000).toInt().coerceIn(0, total))
    }

    private fun checkPromoted() {
        if (!shown || Build.VERSION.SDK_INT < 36) return
        val posted = manager.activeNotifications.firstOrNull { it.id == ID } ?: return
        if (posted.notification.flags and Notification.FLAG_PROMOTED_ONGOING != 0) {
            LiveControls.refusedBySystem = false
            return
        }
        AppLog.i(TAG, "live activity: not promoted by the system; the media controls stay the only ones")
        refused = true
        LiveControls.refusedBySystem = true
        cancel()
    }

    private fun cancel() {
        main.removeCallbacks(refresh)
        if (!shown) return
        shown = false
        manager.cancel(ID)
        AppLog.i(TAG, "live activity: removed")
    }

    private fun loadThumb(id: String) {
        if (thumbId == id) return
        thumbId = id
        thumb = null
        io.execute {
            val bitmap = runCatching { fetchSquare("https://i.ytimg.com/vi/$id/mqdefault.jpg") }.getOrNull()
            main.post {
                if (thumbId != id || bitmap == null) return@post
                thumb = bitmap
                if (shown) schedulePost()
            }
        }
    }

    private fun fetchSquare(url: String): Bitmap? {
        val request = Request.Builder().url(url).header("User-Agent", Net.USER_AGENT).build()
        val full = Net.client.newCall(request).execute().use { r ->
            if (!r.isSuccessful) return null
            r.body?.byteStream()?.use(BitmapFactory::decodeStream)
        } ?: return null
        val side = minOf(full.width, full.height)
        return Bitmap.createBitmap(full, (full.width - side) / 2, (full.height - side) / 2, side, side)
    }

    private fun ensureChannel() {

        manager.createNotificationChannel(
            NotificationChannel(LiveControls.CHANNEL, str(R.string.app_live_channel), NotificationManager.IMPORTANCE_DEFAULT).apply {
                description = str(R.string.app_live_channel_description)
                setSound(null, null)
                enableVibration(false)
                setShowBadge(false)
            },
        )
    }

    private fun broadcast(action: String): PendingIntent = PendingIntent.getBroadcast(
        service, action.hashCode(),
        Intent(service, LiveControlsReceiver::class.java).setAction(action),
        PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
    )

    private fun action(icon: Int, label: String, action: String) =
        Notification.Action.Builder(Icon.createWithResource(service, icon), label, broadcast(action)).build()

    private fun skipBackIcon(step: Int) = when (step) {
        5 -> androidx.media3.session.R.drawable.media3_icon_skip_back_5
        10 -> androidx.media3.session.R.drawable.media3_icon_skip_back_10
        15 -> androidx.media3.session.R.drawable.media3_icon_skip_back_15
        30 -> androidx.media3.session.R.drawable.media3_icon_skip_back_30
        else -> androidx.media3.session.R.drawable.media3_icon_skip_back
    }

    private fun skipForwardIcon(step: Int) = when (step) {
        5 -> androidx.media3.session.R.drawable.media3_icon_skip_forward_5
        10 -> androidx.media3.session.R.drawable.media3_icon_skip_forward_10
        15 -> androidx.media3.session.R.drawable.media3_icon_skip_forward_15
        30 -> androidx.media3.session.R.drawable.media3_icon_skip_forward_30
        else -> androidx.media3.session.R.drawable.media3_icon_skip_forward
    }

    private companion object {
        const val TAG = "MyTube"
        const val ID = 0x5C1B
        const val REFRESH_MS = 5_000L

        const val EXTRA_REQUEST_PROMOTED_ONGOING = "android.requestPromotedOngoing"

        const val MAX_SEGMENTS = 15
        const val ACTION_BACK = "com.hiaashuu.yootube.live.BACK"
        const val ACTION_PLAY_PAUSE = "com.hiaashuu.yootube.live.PLAY_PAUSE"
        const val ACTION_FORWARD = "com.hiaashuu.yootube.live.FORWARD"
        const val ACTION_DISMISSED = "com.hiaashuu.yootube.live.DISMISSED"
    }
}
