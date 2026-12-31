package com.hiaashuu.yootube

import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.OkHttpClient
import okhttp3.RequestBody.Companion.toRequestBody
import org.schabi.newpipe.extractor.downloader.Downloader
import org.schabi.newpipe.extractor.downloader.Request
import org.schabi.newpipe.extractor.downloader.Response
import org.schabi.newpipe.extractor.exceptions.ReCaptchaException
import java.util.concurrent.TimeUnit

object Net {

    const val USER_AGENT = "Mozilla/5.0 (Windows NT 10.0; Win64; x64; rv:140.0) Gecko/20100101 Firefox/140.0"

    val client: OkHttpClient by lazy {
        OkHttpClient.Builder()
            .connectTimeout(10, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .connectionPool(okhttp3.ConnectionPool(16, 5, TimeUnit.MINUTES))
            .build()
    }

    val extractorClient: OkHttpClient by lazy {
        client.newBuilder().callTimeout(EXTRACTOR_CALL_TIMEOUT_S, TimeUnit.SECONDS).build()
    }
    private const val EXTRACTOR_CALL_TIMEOUT_S = 15L

    internal val extractorCalls: MutableSet<okhttp3.Call> = java.util.concurrent.ConcurrentHashMap.newKeySet()

    val networkUps = kotlinx.coroutines.flow.MutableStateFlow(0)

    fun networkChanged(up: Boolean, first: Boolean = false) {

        if (!first) {
            client.connectionPool.evictAll()
            extractorCalls.forEach { it.cancel() }
        }
        if (up) networkUps.value++
    }

    @Volatile var lastStallAt = 0L
        private set

    internal fun noteStall() { lastStallAt = android.os.SystemClock.elapsedRealtime() }

    fun <T> onceMoreAfterStall(what: String, load: () -> T): T = try {
        load()
    } catch (e: Exception) {
        if (!isStall(e)) throw e
        AppLog.w("MyTube", "$what stalled (${e.javaClass.simpleName}: ${e.message}); trying once more on a fresh connection")
        client.connectionPool.evictAll()
        load()
    }

    fun isStall(e: Throwable): Boolean = generateSequence(e) { it.cause.takeIf { c -> c !== it } }.any {
        it is java.io.InterruptedIOException || it is java.net.SocketException ||
            (it is java.io.IOException && it.message.equals("Canceled", ignoreCase = true))
    }

    @Volatile private var mediaHost: String? = null

    fun noteMediaHost(url: String?) {
        url?.toHttpUrlOrNull()?.host?.let { mediaHost = it }
    }

    fun prewarmMediaConnection() {
        val host = mediaHost ?: return
        val request = okhttp3.Request.Builder().url("https://$host/generate_204").head().header("User-Agent", USER_AGENT).build()
        client.newCall(request).enqueue(object : okhttp3.Callback {
            override fun onFailure(call: okhttp3.Call, e: java.io.IOException) {}
            override fun onResponse(call: okhttp3.Call, response: okhttp3.Response) = response.close()
        })
    }
}

class NewPipeDownloader private constructor(private val client: OkHttpClient) : Downloader() {

    override fun execute(request: Request): Response {
        val body = request.dataToSend()?.toRequestBody()
        val builder = okhttp3.Request.Builder()
            .method(request.httpMethod(), body)
            .url(request.url())
            .addHeader("User-Agent", Net.USER_AGENT)
        request.headers().forEach { (name, values) ->
            builder.removeHeader(name)
            values.forEach { builder.addHeader(name, it) }
        }
        val call = client.newCall(builder.build())
        Net.extractorCalls += call
        val startedAt = android.os.SystemClock.elapsedRealtime()

        fun took() = android.os.SystemClock.elapsedRealtime() - startedAt
        val what = { "${request.httpMethod()} ${call.request().url.host}${call.request().url.encodedPath}" }

        val (code, message, headers, text, finalUrl) = try {
            call.execute().use { response ->

                if (response.code == 429) throw ReCaptchaException("reCaptcha challenge requested", request.url())
                Answer(response.code, response.message, response.headers.toMultimap(), response.body?.string(), response.request.url.toString())
            }.also { if (took() > SLOW_MS) AppLog.w("MyTube", "extractor: ${what()} answered ${it.code} after ${took()} ms") }
        } catch (e: java.io.IOException) {
            if (Net.isStall(e)) Net.noteStall()
            AppLog.w("MyTube", "extractor: ${what()} failed after ${took()} ms (${e.javaClass.simpleName}: ${e.message})")
            throw e
        } finally {
            Net.extractorCalls -= call
        }
        return Response(
            code,
            message,
            headers,
            if (PlayerFallback.handles(request.url())) PlayerFallback.substitute(request.url(), request.dataToSend(), text) else text,
            finalUrl,
        )
    }

    private data class Answer(val code: Int, val message: String, val headers: Map<String, List<String>>, val text: String?, val url: String)

    companion object {
        private const val SLOW_MS = 4_000L
        val instance: NewPipeDownloader by lazy { NewPipeDownloader(Net.extractorClient) }
    }
}
