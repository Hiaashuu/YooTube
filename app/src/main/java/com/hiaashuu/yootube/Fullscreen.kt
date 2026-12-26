package com.hiaashuu.yootube

import android.app.Activity
import android.app.PendingIntent
import android.app.PictureInPictureParams
import android.app.RemoteAction
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import android.graphics.drawable.Icon
import android.util.Rational
import androidx.activity.ComponentActivity
import androidx.core.app.MultiWindowModeChangedInfo
import androidx.core.app.PictureInPictureModeChangedInfo
import androidx.core.content.ContextCompat
import androidx.core.util.Consumer
import androidx.lifecycle.Lifecycle
import android.provider.Settings
import android.view.OrientationEventListener
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.rememberUpdatedState
import android.os.Build
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.geometry.Rect
import androidx.compose.ui.platform.LocalConfiguration
import androidx.compose.ui.platform.LocalView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import kotlin.math.roundToInt

@Stable
class OrientationController(private val activity: ComponentActivity) {
    private enum class Forced { Landscape, Portrait }

    private var forced by mutableStateOf<Forced?>(null)
    private var playerOpen = false

    var multiWindow by mutableStateOf(activity.isInMultiWindowMode)
        private set

    var largeScreen by mutableStateOf(activity.onLargeScreen())
        private set

    private val free get() = multiWindow || largeScreen

    private var paneFullscreen by mutableStateOf<Boolean?>(null)

    private var squareScreen by mutableStateOf(activity.onSquareScreen())

    private var portraitFullscreen by mutableStateOf(false)

    private var holdUntil = 0L
    private val holdHandler = Handler(Looper.getMainLooper())
    private val holdEnded = Runnable { apply() }
    private val holding get() = SystemClock.uptimeMillis() < holdUntil

    private val listener = object : OrientationEventListener(activity) {
        override fun onOrientationChanged(degrees: Int) {
            if (degrees == ORIENTATION_UNKNOWN) return
            val physicallyLandscape = degrees in 60..120 || degrees in 240..300
            val physicallyPortrait = degrees <= 30 || degrees >= 330
            when {

                forced == Forced.Landscape && physicallyLandscape && autoRotateOn() -> forced = null
                forced == Forced.Portrait && physicallyPortrait -> forced = null
            }
        }
    }

    private fun autoRotateOn() =
        Settings.System.getInt(activity.contentResolver, Settings.System.ACCELEROMETER_ROTATION, 0) == 1

    fun showsFullscreen(playerOpen: Boolean, landscape: Boolean): Boolean = when {
        !playerOpen -> false

        multiWindow -> !AudioOnly.enabled && (paneFullscreen ?: landscape)
        largeScreen -> !AudioOnly.enabled && paneFullscreen == true
        else -> landscape || (portraitFullscreen && !AudioOnly.enabled)
    }

    fun enterFullscreen(vertical: Boolean) {
        endHold()
        when {
            free -> paneFullscreen = true
            vertical || squareScreen -> portraitFullscreen = true
            else -> forced = Forced.Landscape
        }

        apply()
    }

    fun exitFullscreen() {
        when {
            free -> paneFullscreen = false
            portraitFullscreen -> portraitFullscreen = false
            else -> {
                forced = Forced.Portrait
                holdUntil = SystemClock.uptimeMillis() + ExitRotationHoldMs
                holdHandler.removeCallbacks(holdEnded)
                holdHandler.postDelayed(holdEnded, ExitRotationHoldMs)
            }
        }

        WindowCompat.getInsetsController(activity.window, activity.window.decorView).show(WindowInsetsCompat.Type.systemBars())
        apply()
    }

    fun setPlayerOpen(open: Boolean) {
        playerOpen = open
        if (!open) { forced = null; paneFullscreen = null; portraitFullscreen = false }
        apply()
    }

    fun apply() {
        activity.requestedOrientation = when {
            free -> ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
            !playerOpen -> ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            holding -> ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            forced == Forced.Landscape -> ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
            forced == Forced.Portrait -> ActivityInfo.SCREEN_ORIENTATION_PORTRAIT
            else -> ActivityInfo.SCREEN_ORIENTATION_USER
        }
    }

    private fun endHold() {
        holdUntil = 0L
        holdHandler.removeCallbacks(holdEnded)
    }

    @Composable
    fun Bind(playerOpen: Boolean, landscape: Boolean) {
        DisposableEffect(Unit) {
            if (listener.canDetectOrientation()) listener.enable()
            val windowListener = Consumer<MultiWindowModeChangedInfo> { info ->
                multiWindow = info.isInMultiWindowMode
                forced = null
            }
            activity.addOnMultiWindowModeChangedListener(windowListener)
            onDispose {
                listener.disable()
                endHold()
                activity.removeOnMultiWindowModeChangedListener(windowListener)
            }
        }

        LaunchedEffect(landscape, multiWindow) {
            if (multiWindow || !largeScreen) paneFullscreen = null

            if (landscape || multiWindow) portraitFullscreen = false
        }

        val config = LocalConfiguration.current
        val screen = remember(config.screenWidthDp, config.screenHeightDp, config.densityDpi) { activity.screenSides() }

        val wasFullscreen = remember { booleanArrayOf(false) }
        LaunchedEffect(screen) {
            forced = null
            val large = activity.onLargeScreen()
            if (large && !largeScreen) paneFullscreen = if (wasFullscreen[0]) true else null
            largeScreen = large
            squareScreen = activity.onSquareScreen()
        }
        SideEffect { wasFullscreen[0] = showsFullscreen(playerOpen, landscape) }
        LaunchedEffect(playerOpen, forced, multiWindow, largeScreen) { setPlayerOpen(playerOpen) }
    }
}

const val ExitRotationHoldMs = 5_000L

@Composable
fun rememberOrientationController(activity: ComponentActivity) = remember(activity) { OrientationController(activity) }

@Composable
fun SystemBarsHidden(hidden: Boolean) {
    val view = LocalView.current
    DisposableEffect(hidden) {
        val window = (view.context as Activity).window
        val controller = WindowCompat.getInsetsController(window, view)
        if (hidden) {
            controller.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
            controller.hide(WindowInsetsCompat.Type.systemBars())
        } else {
            controller.show(WindowInsetsCompat.Type.systemBars())
        }
        onDispose { controller.show(WindowInsetsCompat.Type.systemBars()) }
    }
}

@Stable
class PipController(private val activity: ComponentActivity) {
    var isInPictureInPictureMode by mutableStateOf(activity.isInPictureInPictureMode)
        private set
    val supported = activity.packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE)

    var videoBounds by mutableStateOf<Rect?>(null)
        private set

    private var aspect = 16f / 9f
    private var playing = false
    private var autoEnterWanted = false
    private var actionsEnabled = false

    internal fun updateVideoBounds(bounds: Rect) {
        if (bounds != videoBounds) videoBounds = bounds
    }

    fun enter(videoAspect: Float): Boolean {
        if (!supported) return false
        aspect = videoAspect
        val params = buildParams()
        return runCatching {
            if (Build.VERSION.SDK_INT < 31) setParams(params)
            activity.enterPictureInPictureMode(params)
        }.getOrElse {
            AppLog.w("MyTube", "pip: couldn't enter", it)
            false
        }
    }

    private fun setParams(params: PictureInPictureParams) {
        runCatching { activity.setPictureInPictureParams(params) }
            .onFailure { AppLog.w("MyTube", "pip: params refused", it) }
    }

    private fun buildParams(): PictureInPictureParams =
        PictureInPictureParams.Builder()
            .setAspectRatio(pipAspectRatio(aspect))
            .setActions(if (actionsEnabled) pipActions(playing) else emptyList())
            .apply {
                if (Build.VERSION.SDK_INT >= 31) {
                    setAutoEnterEnabled(autoEnterWanted)
                    setSeamlessResizeEnabled(true)
                }
                videoBounds?.let { b ->
                    setSourceRectHint(
                        android.graphics.Rect(b.left.roundToInt(), b.top.roundToInt(), b.right.roundToInt(), b.bottom.roundToInt()),
                    )
                }
            }
            .build()

    private fun pipActions(playing: Boolean): List<RemoteAction> {
        val back = activity.getString(R.string.app_live_back, "10")
        val forward = activity.getString(R.string.app_live_forward, "10")
        val toggle = activity.getString(if (playing) R.string.bar_pause else R.string.bar_play)
        return listOf(
            remoteAction(R.drawable.ic_pip_rewind, back, ACTION_REWIND, 1),
            remoteAction(if (playing) R.drawable.ic_pip_pause else R.drawable.ic_pip_play, toggle, ACTION_TOGGLE, 2),
            remoteAction(R.drawable.ic_pip_forward, forward, ACTION_FORWARD, 3),
        )
    }

    private fun remoteAction(icon: Int, label: String, action: String, requestCode: Int) = RemoteAction(
        Icon.createWithResource(activity, icon), label, label,
        PendingIntent.getBroadcast(
            activity, requestCode, Intent(action).setPackage(activity.packageName),
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT,
        ),
    )

    private fun sync(videoAspect: Float, playingNow: Boolean, wanted: Boolean, actions: Boolean) {
        aspect = videoAspect
        playing = playingNow
        autoEnterWanted = wanted
        actionsEnabled = actions
        if (Build.VERSION.SDK_INT >= 31 || isInPictureInPictureMode) setParams(buildParams())
    }

    @Composable
    fun Sync(wanted: Boolean, videoAspect: Float, playing: Boolean, actionsEnabled: Boolean) {
        if (!supported) return
        val currentWanted by rememberUpdatedState(wanted)
        val currentAspect by rememberUpdatedState(videoAspect)
        val bounds = videoBounds
        LaunchedEffect(wanted, videoAspect, playing, actionsEnabled, bounds) {
            sync(videoAspect, playing, wanted, actionsEnabled)
        }
        if (Build.VERSION.SDK_INT < 31) {
            DisposableEffect(activity) {
                val listener = Runnable { if (currentWanted && !isInPictureInPictureMode) enter(currentAspect) }
                activity.addOnUserLeaveHintListener(listener)
                onDispose { activity.removeOnUserLeaveHintListener(listener) }
            }
        }
    }

    @Composable
    fun BindActions(onRewind: () -> Unit, onTogglePlay: () -> Unit, onForward: () -> Unit) {
        if (!supported) return
        val rewind by rememberUpdatedState(onRewind)
        val toggle by rememberUpdatedState(onTogglePlay)
        val forward by rememberUpdatedState(onForward)
        DisposableEffect(activity) {
            val receiver = object : BroadcastReceiver() {
                override fun onReceive(context: Context, intent: Intent) {
                    when (intent.action) {
                        ACTION_REWIND -> rewind()
                        ACTION_TOGGLE -> toggle()
                        ACTION_FORWARD -> forward()
                    }
                }
            }
            val filter = IntentFilter().apply {
                addAction(ACTION_REWIND)
                addAction(ACTION_TOGGLE)
                addAction(ACTION_FORWARD)
            }
            ContextCompat.registerReceiver(activity, receiver, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
            onDispose { runCatching { activity.unregisterReceiver(receiver) } }
        }
    }

    @Composable
    fun Bind(onClosed: () -> Unit) {
        DisposableEffect(activity) {
            val listener = Consumer<PictureInPictureModeChangedInfo> { info ->
                isInPictureInPictureMode = info.isInPictureInPictureMode

                if (!info.isInPictureInPictureMode && !activity.lifecycle.currentState.isAtLeast(Lifecycle.State.STARTED)) onClosed()
            }
            activity.addOnPictureInPictureModeChangedListener(listener)
            onDispose { activity.removeOnPictureInPictureModeChangedListener(listener) }
        }
    }

    companion object {
        const val ACTION_REWIND = "com.hiaashuu.yootube.pip.REWIND"
        const val ACTION_TOGGLE = "com.hiaashuu.yootube.pip.TOGGLE"
        const val ACTION_FORWARD = "com.hiaashuu.yootube.pip.FORWARD"
    }
}

private const val PIP_MIN_ASPECT = 0.419f
private const val PIP_MAX_ASPECT = 2.389f

internal fun pipAspect(aspect: Float): Float =
    if (aspect.isFinite() && aspect > 0f) aspect.coerceIn(PIP_MIN_ASPECT, PIP_MAX_ASPECT) else 16f / 9f

internal fun pipAspectRatio(aspect: Float): Rational =
    Rational((pipAspect(aspect) * 10_000f).roundToInt(), 10_000)

val LocalPictureInPicture = staticCompositionLocalOf<PipController?> { null }
