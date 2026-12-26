package com.hiaashuu.yootube

import android.content.SharedPreferences
import android.os.Handler
import android.os.Looper
import java.util.concurrent.Executors

internal object StartupIo {
    private val executor = Executors.newSingleThreadExecutor { r ->
        Thread(r, "yootube-startup").apply { isDaemon = true }
    }

    private val criticalExecutor = Executors.newSingleThreadExecutor { r ->
        Thread(r, "yootube-critical").apply { isDaemon = true }
    }
    private val main = Handler(Looper.getMainLooper())

    fun write(tag: String, block: () -> Unit) {
        executor.execute {
            runCatching(block).onFailure { AppLog.w("MyTube", "write: $tag", it) }
        }
    }

    fun <T> load(tag: String, read: () -> T, apply: (T) -> Unit) = enqueue(executor, tag, read, apply)

    fun <T> critical(tag: String, read: () -> T, apply: (T) -> Unit) = enqueue(criticalExecutor, tag, read, apply)

    private fun <T> enqueue(
        target: java.util.concurrent.Executor,
        tag: String,
        read: () -> T,
        apply: (T) -> Unit,
    ) {
        target.execute {
            val result = runCatching(read)
            result.onFailure { AppLog.w("MyTube", "startup: $tag", it) }
            main.post { result.onSuccess(apply) }
        }
    }

    fun <T> loadPrefs(
        tag: String,
        context: android.content.Context,
        name: String,
        read: (SharedPreferences) -> T,
        apply: (SharedPreferences, T) -> Unit,
    ) {
        val app = context.applicationContext
        load(tag, {
            val prefs = app.getSharedPreferences(name, android.content.Context.MODE_PRIVATE)
            prefs to read(prefs)
        }) { (prefs, value) -> apply(prefs, value) }
    }
}
