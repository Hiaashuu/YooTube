package com.hiaashuu.yootube

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.util.Locale
import kotlin.math.abs
import kotlin.math.roundToInt

object PlaybackSpeed {
    const val MIN = 0.5f
    const val MAX = 3f
    const val STEP = 0.05f

    const val HOLD = 2f

    val holdChoices = listOf(1.5f, 2f, 2.5f, 3f)

    val LAST_STEP = ((MAX - MIN) / STEP).roundToInt()

    private const val KEY_REMEMBER = "speed_remember"
    private const val KEY_SPEED = "speed_saved"
    private const val KEY_MUSIC = "speed_music_normal"
    private const val KEY_HOLD = "speed_hold"
    private var prefs: SharedPreferences? = null

    var remember by mutableStateOf(false)
        private set

    var saved by mutableFloatStateOf(1f)
        private set

    var hold by mutableFloatStateOf(HOLD)
        private set

    var musicAtNormal by mutableStateOf(true)
        private set

    fun init(context: Context) {
        prefs = context.getSharedPreferences("playback", Context.MODE_PRIVATE)
        remember = prefs?.getBoolean(KEY_REMEMBER, false) == true
        saved = snap(prefs?.getFloat(KEY_SPEED, 1f) ?: 1f)
        hold = snap(prefs?.getFloat(KEY_HOLD, HOLD) ?: HOLD).coerceIn(1.25f, MAX)
        musicAtNormal = prefs?.getBoolean(KEY_MUSIC, true) != false
    }

    fun forNewVideo(music: Boolean): Float = if (remember && !(music && musicAtNormal)) saved else 1f

    fun chooseHold(speed: Float) {
        hold = snap(speed).coerceIn(1.25f, MAX)
        prefs?.edit()?.putFloat(KEY_HOLD, hold)?.apply()
    }

    fun chooseMusicAtNormal(on: Boolean) {
        musicAtNormal = on
        prefs?.edit()?.putBoolean(KEY_MUSIC, on)?.apply()
    }

    fun setRemember(on: Boolean, current: Float) {
        remember = on
        saved = snap(current)
        persist()
    }

    fun save(speed: Float) {
        saved = snap(speed)
        persist()
    }

    private fun persist() {
        prefs?.edit()?.putBoolean(KEY_REMEMBER, remember)?.putFloat(KEY_SPEED, saved)?.apply()
    }

    fun step(speed: Float) = ((speed - MIN) / STEP).roundToInt().coerceIn(0, LAST_STEP)

    fun atStep(step: Int) = ((MIN + step * STEP) * 100f).roundToInt() / 100f
    fun snap(speed: Float) = atStep(step(speed))
    fun isNormal(speed: Float) = abs(speed - 1f) < STEP / 2

    fun label(speed: Float): String =
        String.format(Locale.US, "%.2f", snap(speed)).trimEnd('0').trimEnd('.')
}

object AudioOnly {
    private const val KEY = "audio_only"
    private var prefs: SharedPreferences? = null

    var enabled by mutableStateOf(false)
        private set

    fun init(context: Context) {
        prefs = context.getSharedPreferences("playback", Context.MODE_PRIVATE)
        enabled = prefs?.getBoolean(KEY, false) == true
    }

    fun set(on: Boolean) {
        enabled = on
        prefs?.edit()?.putBoolean(KEY, on)?.apply()
    }
}

object PlayerControls {
    private const val KEY = "controls_in_bar"
    private var prefs: SharedPreferences? = null

    var inBar by mutableStateOf(false)
        private set

    fun init(context: Context) {
        prefs = context.getSharedPreferences("playback", Context.MODE_PRIVATE)
        inBar = prefs?.getBoolean(KEY, false) ?: false
    }

    fun set(bar: Boolean) {
        inBar = bar
        prefs?.edit()?.putBoolean(KEY, bar)?.apply()
    }
}

object SeekStep {
    val choices = listOf(5, 10, 15, 20, 25, 30)
    private const val KEY = "seek_step"
    private var prefs: SharedPreferences? = null

    var seconds by mutableIntStateOf(10)
        private set
    val ms: Long get() = seconds * 1000L

    fun init(context: Context) {
        prefs = context.getSharedPreferences("playback", Context.MODE_PRIVATE)
        seconds = prefs?.getInt(KEY, 10)?.takeIf { it in choices } ?: 10
    }

    fun set(value: Int) {
        if (value !in choices) return
        seconds = value
        prefs?.edit()?.putInt(KEY, value)?.apply()
    }
}

object BackgroundPlay {
    private const val KEY = "background_play"
    private var prefs: SharedPreferences? = null

    var on by mutableStateOf(true)
        private set

    fun init(context: Context) {
        prefs = context.getSharedPreferences("playback", Context.MODE_PRIVATE)
        on = prefs?.getBoolean(KEY, true) != false
    }

    fun set(value: Boolean) {
        on = value
        prefs?.edit()?.putBoolean(KEY, value)?.apply()
    }
}

object AutoNextVideo {
    private const val KEY = "auto_next_video"
    private var prefs: SharedPreferences? = null

    var on by mutableStateOf(true)
        private set

    fun init(context: Context) {
        prefs = context.getSharedPreferences("playback", Context.MODE_PRIVATE)
        on = prefs?.getBoolean(KEY, true) != false
        UpNextHold.setHold(!on)
    }

    fun set(value: Boolean) {
        on = value
        prefs?.edit()?.putBoolean(KEY, value)?.apply()
        UpNextHold.setHold(!value)
    }
}

object ChaptersStayOpen {
    private const val KEY = "chapters_stay_open"
    private var prefs: SharedPreferences? = null

    var on by mutableStateOf(false)
        private set

    fun init(context: Context) {
        prefs = context.getSharedPreferences("playback", Context.MODE_PRIVATE)
        on = prefs?.getBoolean(KEY, false) == true
    }

    fun set(value: Boolean) {
        on = value
        prefs?.edit()?.putBoolean(KEY, value)?.apply()
    }
}

object AutoPip {
    private const val KEY = "auto_pip"
    private var prefs: SharedPreferences? = null

    var on by mutableStateOf(false)
        private set

    fun init(context: Context) {
        prefs = context.getSharedPreferences("playback", Context.MODE_PRIVATE)
        on = prefs?.getBoolean(KEY, false) == true
    }

    fun set(value: Boolean) {
        on = value
        prefs?.edit()?.putBoolean(KEY, value)?.apply()
    }
}

enum class FullscreenAspect(val key: String) {
    Fit("fit"), Zoom("zoom"), Fill("fill"),
}

object FullscreenAspectSetting {
    private const val KEY = "fullscreen_aspect"
    private const val LEGACY_KEY = "zoom_fill"
    private const val PINCH_KEY = "fullscreen_pinch"
    private var prefs: SharedPreferences? = null

    var mode by mutableStateOf(FullscreenAspect.Fit)
        private set

    var pinchOn by mutableStateOf(true)
        private set

    fun init(context: Context) {
        prefs = context.getSharedPreferences("playback", Context.MODE_PRIVATE)
        mode = prefs?.getString(KEY, null)?.let { saved -> FullscreenAspect.entries.firstOrNull { it.key == saved } }
            ?: if (prefs?.getBoolean(LEGACY_KEY, false) == true) FullscreenAspect.Zoom else FullscreenAspect.Fit
        pinchOn = prefs?.getBoolean(PINCH_KEY, true) ?: true
    }

    fun set(value: FullscreenAspect) {
        mode = value
        prefs?.edit()?.putString(KEY, value.key)?.apply()
    }

    fun setPinch(on: Boolean) {
        pinchOn = on
        prefs?.edit()?.putBoolean(PINCH_KEY, on)?.apply()
    }
}

internal fun fullscreenAspectLabelRes(aspect: FullscreenAspect): Int = when (aspect) {
    FullscreenAspect.Fit -> R.string.settings_aspect_fit
    FullscreenAspect.Zoom -> R.string.settings_aspect_zoom
    FullscreenAspect.Fill -> R.string.settings_aspect_fill
}

object FullscreenSwipes {
    private const val KEY_BRIGHTNESS = "swipe_brightness"
    private const val KEY_VOLUME = "swipe_volume"
    private var prefs: SharedPreferences? = null

    var brightness by mutableStateOf(true)
        private set

    var volume by mutableStateOf(true)
        private set

    fun init(context: Context) {
        prefs = context.getSharedPreferences("playback", Context.MODE_PRIVATE)
        brightness = prefs?.getBoolean(KEY_BRIGHTNESS, true) != false
        volume = prefs?.getBoolean(KEY_VOLUME, true) != false
    }

    fun turnBrightness(on: Boolean) {
        brightness = on
        prefs?.edit()?.putBoolean(KEY_BRIGHTNESS, on)?.apply()
    }

    fun turnVolume(on: Boolean) {
        volume = on
        prefs?.edit()?.putBoolean(KEY_VOLUME, on)?.apply()
    }
}
