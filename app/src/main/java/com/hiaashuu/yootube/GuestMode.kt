package com.hiaashuu.yootube

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

object GuestMode {
    private var prefs: SharedPreferences? = null
    var active by mutableStateOf(false)
        private set

    fun init(context: Context) {
        prefs = context.getSharedPreferences("guest", Context.MODE_PRIVATE)
        active = prefs?.getBoolean("active", false) ?: false
    }

    fun set(on: Boolean) {
        active = on
        prefs?.edit()?.putBoolean("active", on)?.apply()
    }
}
