package com.hiaashuu.yootube

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import java.util.Calendar

object FocusMode {
    private var prefs: SharedPreferences? = null

    var on by mutableStateOf(false)
        private set

    var scheduled by mutableStateOf(false)
        private set
    var startMinute by mutableIntStateOf(7 * 60)
        private set
    var endMinute by mutableIntStateOf(14 * 60)
        private set

    var now by mutableIntStateOf(minuteOfDay())
        private set

    private var skippedUntil by mutableLongStateOf(0L)

    fun init(context: Context) {
        val p = context.getSharedPreferences("focus", Context.MODE_PRIVATE).also { prefs = it }
        on = p.getBoolean("on", false)
        scheduled = p.getBoolean("scheduled", false)
        startMinute = p.getInt("start", 7 * 60).coerceIn(0, 24 * 60 - 1)
        endMinute = p.getInt("end", 14 * 60).coerceIn(0, 24 * 60 - 1)
    }

    fun chooseOn(value: Boolean) {
        on = value
        if (value) skippedUntil = 0L
        prefs?.edit()?.putBoolean("on", value)?.apply()
    }

    fun chooseScheduled(value: Boolean) {
        scheduled = value
        prefs?.edit()?.putBoolean("scheduled", value)?.apply()
    }

    fun setStart(minute: Int) {
        startMinute = minute.coerceIn(0, 24 * 60 - 1)
        prefs?.edit()?.putInt("start", startMinute)?.apply()
    }

    fun setEnd(minute: Int) {
        endMinute = minute.coerceIn(0, 24 * 60 - 1)
        prefs?.edit()?.putInt("end", endMinute)?.apply()
    }

    fun tick() {
        now = minuteOfDay()
    }

    val inWindow: Boolean
        get() = scheduled && startMinute != endMinute && run {
            if (startMinute < endMinute) now >= startMinute && now < endMinute
            else now >= startMinute || now < endMinute
        }

    val active: Boolean
        get() = System.currentTimeMillis() >= skippedUntil && (on || inWindow)

    fun skipNow() {
        chooseOn(false)
        if (inWindow) skippedUntil = windowEnd()
    }

    private fun windowEnd(): Long {
        val cal = Calendar.getInstance()
        val end = (cal.clone() as Calendar).apply {
            set(Calendar.HOUR_OF_DAY, endMinute / 60)
            set(Calendar.MINUTE, endMinute % 60)
            set(Calendar.SECOND, 0)
            set(Calendar.MILLISECOND, 0)
        }
        if (end.timeInMillis <= System.currentTimeMillis()) end.add(Calendar.DAY_OF_YEAR, 1)
        return end.timeInMillis
    }

    fun label(minute: Int): String = String.format(java.util.Locale.US, "%02d:%02d", minute / 60, minute % 60)

    private fun minuteOfDay(): Int {
        val c = Calendar.getInstance()
        return c.get(Calendar.HOUR_OF_DAY) * 60 + c.get(Calendar.MINUTE)
    }
}
