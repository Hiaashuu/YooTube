package com.hiaashuu.yootube

import android.content.Context
import android.content.SharedPreferences
import android.graphics.Bitmap
import android.os.SystemClock
import android.view.TextureView
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap

object Ambient {
    private const val TAG = "MyTube"
    private var prefs: SharedPreferences? = null
    var on by mutableStateOf(false)
        private set

    private val scratch = Bitmap.createBitmap(32, 18, Bitmap.Config.ARGB_8888)

    var image by mutableStateOf<ImageBitmap?>(null)
        private set

    var previous by mutableStateOf<ImageBitmap?>(null)
        private set

    @Volatile var sampling = false

    val filter: ColorFilter = ColorFilter.colorMatrix(ColorMatrix().apply { setToSaturation(1.7f) })

    private var lastAt = 0L

    private var gapMs = 33L

    fun init(context: Context) {
        val p = context.getSharedPreferences("appearance", Context.MODE_PRIVATE).also { prefs = it }
        on = p.getBoolean("ambient", false)
    }

    fun set(value: Boolean) {
        on = value
        prefs?.edit()?.putBoolean("ambient", value)?.apply()
        if (!value) clear()
    }

    fun clear() {
        image = null
        previous = null
        lastAt = 0L
    }

    private fun keep(bitmap: ImageBitmap) {
        previous = image
        image = bitmap
    }

    private fun paletteOf(frame: Bitmap): ImageBitmap {
        val top = (frame.height * 0.85f).toInt().coerceIn(0, frame.height - 1)
        val band = Bitmap.createBitmap(frame, 0, top, frame.width, frame.height - top)
        val row = Bitmap.createScaledBitmap(band, 16, 1, true)
        band.recycle()
        return row.asImageBitmap()
    }

    fun onFrame(view: TextureView) {
        if (!sampling || !on) return
        val now = SystemClock.uptimeMillis()
        if (now - lastAt < gapMs) return
        lastAt = now
        val started = SystemClock.uptimeMillis()
        val ok = runCatching { view.getBitmap(scratch) }.getOrNull() != null && view.isAvailable
        val cost = SystemClock.uptimeMillis() - started

        gapMs = (cost * 3).coerceIn(33L, 150L)
        if (!ok) return

        keep(paletteOf(scratch))
    }

    fun sampleNow() {
        val view = SharedVideoTexture.shown ?: return
        if (!sampling || !on || !view.isAvailable) return
        lastAt = SystemClock.uptimeMillis()
        val ok = runCatching { view.getBitmap(scratch) }.getOrNull() != null
        if (!ok) {
            AppLog.w(TAG, "ambient: no frame could be read")
            return
        }
        keep(scratch.copy(Bitmap.Config.ARGB_8888, false).asImageBitmap())
    }
}
