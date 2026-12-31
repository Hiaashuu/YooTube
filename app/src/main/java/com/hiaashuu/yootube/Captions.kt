package com.hiaashuu.yootube

import android.content.Context
import android.content.SharedPreferences
import android.util.LruCache
import androidx.annotation.StringRes
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.Stable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.google.android.gms.tasks.Task
import com.google.mlkit.common.model.DownloadConditions
import com.google.mlkit.common.model.RemoteModelManager
import com.google.mlkit.nl.translate.TranslateLanguage
import com.google.mlkit.nl.translate.TranslateRemoteModel
import com.google.mlkit.nl.translate.Translation
import com.google.mlkit.nl.translate.TranslatorOptions
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.launch
import kotlinx.coroutines.suspendCancellableCoroutine
import kotlinx.coroutines.withContext
import java.io.IOException
import java.util.Locale
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException

@Immutable
data class CaptionTrack(val language: String, val auto: Boolean, val url: String) {

    val base: String get() = Locale.forLanguageTag(language).language.ifBlank { language }
}

@Immutable
data class CaptionWord(val offsetMs: Long, val text: String)

@Immutable
data class CaptionCue(val startMs: Long, val endMs: Long, val text: String, val words: List<CaptionWord>? = null) {

    val sound: Boolean get() = text.startsWith('[') && text.endsWith(']')
}

@Immutable
data class CaptionChoice(val track: CaptionTrack, val translateTo: String? = null) {

    val language: String get() = translateTo ?: track.base
    val label: String get() = CaptionNames.language(language)
}

@Immutable
data class CaptionLine(val text: String, val sound: Boolean)

fun captionLinesAt(cues: List<CaptionCue>, t: Long): List<CaptionLine> {
    val last = cueIndexAt(cues, t)
    if (last < 0) return emptyList()
    val active = ArrayList<CaptionCue>(3)

    var i = last
    while (i >= 0 && i > last - 8) {
        val cue = cues[i]
        if (cue.endMs > t) active.add(0, cue)
        i--
    }
    return active.takeLast(3).map { CaptionLine(it.text, it.sound) }
}

@Immutable
data class CaptionPage(val startMs: Long, val endMs: Long, val lines: List<CaptionLine>, val cues: List<CaptionCue> = emptyList())

fun captionPages(cues: List<CaptionCue>): List<CaptionPage> {
    val groups = ArrayList<List<CaptionCue>>()
    var i = 0
    while (i < cues.size) {
        val first = cues[i]
        val next = cues.getOrNull(i + 1)
        if (next != null && !first.sound && !next.sound && next.startMs - first.endMs <= PairGapMs) {
            groups += listOf(first, next)
            i += 2
        } else {
            groups += listOf(first)
            i++
        }
    }
    return groups.mapIndexed { k, group ->
        val next = groups.getOrNull(k + 1)?.first()?.startMs ?: Long.MAX_VALUE
        CaptionPage(group.first().startMs, minOf(group.maxOf { it.endMs }, next), group.map { CaptionLine(it.text, it.sound) }, group)
    }
}

fun captionPageAt(pages: List<CaptionPage>, t: Long, wordByWord: Boolean = false): List<CaptionLine> {
    var lo = 0
    var hi = pages.size - 1
    var last = -1
    while (lo <= hi) {
        val mid = (lo + hi) ushr 1
        if (pages[mid].startMs <= t) { last = mid; lo = mid + 1 } else hi = mid - 1
    }
    val page = pages.getOrNull(last) ?: return emptyList()
    if (t >= page.endMs) return emptyList()
    if (!wordByWord || page.cues.isEmpty()) return page.lines
    return page.cues.mapNotNull { cue ->
        val words = cue.words
        when {
            t < cue.startMs -> null
            cue.sound || words.isNullOrEmpty() -> CaptionLine(cue.text, cue.sound)
            else -> words.filter { cue.startMs + it.offsetMs <= t }.joinToString("") { it.text }.trim()
                .ifEmpty { null }?.let { CaptionLine(it, false) }
        }
    }
}

private const val PairGapMs = 1_000L

fun cueIndexAt(cues: List<CaptionCue>, t: Long): Int {
    var lo = 0
    var hi = cues.size - 1
    var last = -1
    while (lo <= hi) {
        val mid = (lo + hi) ushr 1
        if (cues[mid].startMs <= t) { last = mid; lo = mid + 1 } else hi = mid - 1
    }
    return last
}

object Srv3 {
    private val paragraph = Regex("""<p\b([^>]*?)(?:/>|>(.*?)</p>)""", RegexOption.DOT_MATCHES_ALL)
    private val segment = Regex("""<s\b([^>]*?)(?:/>|>(.*?)</s>)""", RegexOption.DOT_MATCHES_ALL)
    private val attribute = Regex("""([\w:-]+)="([^"]*)"""")
    private val lineBreak = Regex("""<br\s*/?>""")
    private val tag = Regex("<[^>]+>")
    private val entity = Regex("""&(#x[0-9a-fA-F]+|#\d+|amp|lt|gt|quot|apos);""")

    fun parse(xml: String, timedWords: Boolean): List<CaptionCue> {
        val body = xml.substringAfter("<body>", "").substringBefore("</body>")
        return paragraph.findAll(body).mapNotNull { m ->
            val attrs = attributes(m.groupValues[1])
            val start = attrs["t"]?.toLongOrNull() ?: return@mapNotNull null
            val duration = attrs["d"]?.toLongOrNull() ?: return@mapNotNull null
            if (duration <= 0) return@mapNotNull null
            val inner = m.groupValues[2]
            val words = if (timedWords && inner.contains("<s")) {
                segment.findAll(inner).map { s ->
                    CaptionWord(attributes(s.groupValues[1])["t"]?.toLongOrNull() ?: 0L, unescape(tag.replace(s.groupValues[2], "")))
                }.filter { it.text.isNotBlank() }.toList().takeIf { it.isNotEmpty() }
            } else null
            val text = words?.joinToString("") { it.text }?.trim()
                ?: unescape(tag.replace(lineBreak.replace(inner, "\n"), "")).lines().joinToString("\n") { it.trim() }.trim()
            if (text.isBlank()) null else CaptionCue(start, start + duration, text, words)
        }.sortedBy { it.startMs }.toList()
    }

    private fun attributes(s: String): Map<String, String> = attribute.findAll(s).associate { it.groupValues[1] to it.groupValues[2] }

    private fun unescape(s: String): String = entity.replace(s) { m ->
        when (val e = m.groupValues[1]) {
            "amp" -> "&"; "lt" -> "<"; "gt" -> ">"; "quot" -> "\""; "apos" -> "'"
            else -> (if (e.startsWith("#x")) e.drop(2).toIntOrNull(16) else e.drop(1).toIntOrNull())
                ?.let { String(Character.toChars(it)) } ?: m.value
        }
    }
}

object CaptionNames {
    fun language(tag: String): String {
        val app = AppLanguage.locale
        val name = Locale.forLanguageTag(tag).getDisplayLanguage(app).ifBlank { tag }
        return name.replaceFirstChar { it.titlecase(app) }
    }

    fun full(tag: String): String {
        val app = AppLanguage.locale
        val name = Locale.forLanguageTag(tag).getDisplayName(app).ifBlank { tag }
        return name.replaceFirstChar { it.titlecase(app) }
    }
}

fun CaptionTrack.title(all: List<CaptionTrack>): String =
    if (all.count { it.base == base && it.auto == auto } > 1) CaptionNames.full(language) else CaptionNames.language(language)

object CaptionSettings {
    enum class Show { Never, Always, Foreign }
    enum class Look(@StringRes val labelRes: Int) {
        nbtube(R.string.captions_look_skipjack), Classic(R.string.captions_look_classic),
        Outline(R.string.captions_look_outline), System(R.string.captions_look_system),
    }

    val sizes = listOf(
        0.85f to R.string.captions_size_small, 1f to R.string.captions_size_medium,
        1.22f to R.string.captions_size_large, 1.5f to R.string.captions_size_huge,
        1.85f to R.string.captions_size_huger,
    )

    private const val KEY_SHOW = "show"
    private const val KEY_LOOK = "look"
    private const val KEY_SIZE = "size"
    private const val KEY_WORD_BY_WORD = "word_by_word"
    private const val KEY_LANGUAGE = "language"
    private var prefs: SharedPreferences? = null

    var show by mutableStateOf(Show.Never)
        private set
    var look by mutableStateOf(Look.nbtube)
        private set
    var size by mutableFloatStateOf(1f)
        private set

    var wordByWord by mutableStateOf(false)
        private set

    private var pickedLanguage by mutableStateOf<String?>(null)

    val language: String get() = pickedLanguage ?: appLanguage

    val appLanguage: String get() = AppLanguage.locale.language.ifBlank { "en" }

    fun init(context: Context) {
        prefs = context.getSharedPreferences("captions", Context.MODE_PRIVATE)
        show = prefs?.getString(KEY_SHOW, null)?.let { s -> Show.entries.firstOrNull { it.name == s } } ?: Show.Never
        look = prefs?.getString(KEY_LOOK, null)?.let { s -> Look.entries.firstOrNull { it.name == s } } ?: Look.nbtube
        size = prefs?.getFloat(KEY_SIZE, 1f) ?: 1f
        wordByWord = prefs?.getBoolean(KEY_WORD_BY_WORD, false) == true
        pickedLanguage = prefs?.getString(KEY_LANGUAGE, null)
    }

    fun chooseShow(value: Show) { show = value; prefs?.edit()?.putString(KEY_SHOW, value.name)?.apply() }
    fun chooseLook(value: Look) { look = value; prefs?.edit()?.putString(KEY_LOOK, value.name)?.apply() }
    fun chooseWordByWord(value: Boolean) { wordByWord = value; prefs?.edit()?.putBoolean(KEY_WORD_BY_WORD, value)?.apply() }
    fun chooseSize(value: Float) { size = value; prefs?.edit()?.putFloat(KEY_SIZE, value)?.apply() }
    fun rememberLanguage(value: String) { pickedLanguage = value; prefs?.edit()?.putString(KEY_LANGUAGE, value)?.apply() }
}

object CaptionFiles {
    private val cache = LruCache<String, List<CaptionCue>>(12)

    suspend fun load(track: CaptionTrack): List<CaptionCue> = cache.get(track.url) ?: withContext(Dispatchers.IO) {

        Downloads.captionText(track.url)?.let { kept ->
            return@withContext Srv3.parse(kept, timedWords = track.auto).also { cache.put(track.url, it) }
        }
        val request = okhttp3.Request.Builder().url(track.url).header("User-Agent", Net.USER_AGENT).build()

        val xpe = "exp=xpe" in track.url
        val body = Net.client.newCall(request).execute().use { response ->
            if (!response.isSuccessful) throw IOException("caption file HTTP ${response.code}${if (xpe) ", exp=xpe" else ""}")
            response.body?.string().orEmpty()
        }
        if (body.isBlank()) throw IOException("empty caption file${if (xpe) " (exp=xpe: wants a PO token)" else ""}")
        Srv3.parse(body, timedWords = track.auto).also {
            AppLog.i(TAG, "captions: ${track.language}${if (track.auto) " (auto)" else ""} ${it.size} lines")
            cache.put(track.url, it)
        }
    }
}

object CaptionRescue {
    suspend fun tracks(videoId: String): List<CaptionTrack> = withContext(Dispatchers.IO) {
        val answer = PlayerFallback.freshAnswer(videoId)
        parseTracks(answer).also { AppLog.i(TAG, "captions: fresh links for $videoId, ${it.size} tracks") }
    }

    internal fun parseTracks(answer: org.json.JSONObject): List<CaptionTrack> {
        val list = answer.optJSONObject("captions")?.optJSONObject("playerCaptionsTracklistRenderer")
            ?.optJSONArray("captionTracks") ?: return emptyList()
        return (0 until list.length()).mapNotNull { i ->
            val t = list.optJSONObject(i) ?: return@mapNotNull null
            val url = t.optString("baseUrl").ifBlank { null } ?: return@mapNotNull null
            val bare = url.replace(Regex("&fmt=[^&]*"), "")
            CaptionTrack(t.optString("languageCode"), t.optString("kind") == "asr", "$bare&fmt=srv3")
        }
    }
}

object CaptionTranslator {
    private val scope: CoroutineScope = MainScope()

    var downloaded by mutableStateOf(setOf(TranslateLanguage.ENGLISH))
        private set

    var downloading by mutableStateOf(emptySet<String>())
        private set

    fun code(tag: String): String? {
        val language = when (val l = Locale.forLanguageTag(tag).language) { "in" -> "id"; "iw" -> "he"; "ji" -> "yi"; else -> l }
        return TranslateLanguage.fromLanguageTag(language)
    }

    val all: List<String> get() = TranslateLanguage.getAllLanguages()

    fun ready(source: String, target: String) = source in downloaded && target in downloaded

    fun refresh() {
        scope.launch {
            runCatching { withContext(Dispatchers.IO) { RemoteModelManager.getInstance().getDownloadedModels(TranslateRemoteModel::class.java).await() } }
                .onSuccess { models -> downloaded = models.map { it.language }.toSet() + TranslateLanguage.ENGLISH }
                .onFailure { AppLog.w(TAG, "captions: couldn't list translation models", it) }
        }
    }

    suspend fun prepare(source: String, target: String) {
        if (ready(source, target)) return
        val missing = setOf(source, target) - downloaded
        downloading = downloading + missing
        val translator = Translation.getClient(TranslatorOptions.Builder().setSourceLanguage(source).setTargetLanguage(target).build())
        try {
            AppLog.i(TAG, "captions: downloading translation models $missing")
            translator.downloadModelIfNeeded(DownloadConditions.Builder().build()).await()
            downloaded = downloaded + setOf(source, target)
        } finally {
            downloading = downloading - missing
            translator.close()
        }
    }

    suspend fun translate(source: String, target: String, texts: List<Pair<Int, String>>, onLine: (Int, String) -> Unit) {
        val translator = Translation.getClient(TranslatorOptions.Builder().setSourceLanguage(source).setTargetLanguage(target).build())
        try {
            for ((index, text) in texts) onLine(index, translator.translate(text).await())
        } finally {
            translator.close()
        }
    }

    fun delete(language: String) {
        if (language == TranslateLanguage.ENGLISH) return
        scope.launch {
            runCatching { RemoteModelManager.getInstance().deleteDownloadedModel(TranslateRemoteModel.Builder(language).build()).await() }
                .onFailure { AppLog.w(TAG, "captions: couldn't delete the $language model", it) }
            refresh()
        }
    }
}

internal fun textPieces(text: String, size: Int = 1_500): List<String> {
    val out = ArrayList<String>()
    var at = 0
    while (at < text.length) {
        var end = (at + size).coerceAtMost(text.length)
        if (end < text.length) {
            val nl = text.lastIndexOf('\n', end)
            if (nl > at + size / 2) end = nl + 1
        }
        out += text.substring(at, end)
        at = end
    }
    return out
}

object TextLanguage {
    private val client by lazy { com.google.mlkit.nl.languageid.LanguageIdentification.getClient() }

    suspend fun of(text: String): String? {
        if (text.count { it.isLetter() } < 8) return null
        return runCatching { client.identifyLanguage(text).await() }.getOrNull()?.takeIf { it != "und" }
    }
}

private suspend fun <T> Task<T>.await(): T = suspendCancellableCoroutine { cont ->
    addOnSuccessListener { cont.resume(it) }
    addOnFailureListener { cont.resumeWithException(it) }
    addOnCanceledListener { cont.cancel() }
}

@Stable
class CaptionsState(
    private val scope: CoroutineScope,
    private val positionMs: () -> Long,

    private val onOriginalCues: (videoId: String, track: CaptionTrack, cues: List<CaptionCue>) -> Unit = { _, _, _ -> },
) {

    private var videoId: String? = null

    private var rescued = false
    var tracks by mutableStateOf<List<CaptionTrack>>(emptyList())
        private set
    var choice by mutableStateOf<CaptionChoice?>(null)
        private set
    var on by mutableStateOf(false)
        private set

    var cues by mutableStateOf<List<CaptionCue>?>(null)
        private set
    var loading by mutableStateOf(false)
        private set

    var error by mutableStateOf<String?>(null)
        private set
    private var transcriptOpen = false
    private var job: Job? = null
    private var loadedFor: CaptionChoice? = null

    val videoLanguage: String? get() = tracks.firstOrNull { it.auto }?.base

    val translationSource: CaptionTrack?
        get() {
            val spoken = videoLanguage
            return tracks.firstOrNull { !it.auto && it.base == spoken } ?: tracks.firstOrNull { it.auto } ?: tracks.singleOrNull()
        }

    fun clear() {
        job?.cancel()
        job = null
        tracks = emptyList()
        choice = null
        on = false
        cues = null
        loading = false
        error = null
        loadedFor = null
    }

    fun useTracks(list: List<CaptionTrack>, videoId: String) {
        clear()
        this.videoId = videoId
        rescued = false
        AppLog.i(TAG, "captions: ${list.size} tracks ${list.map { it.language + if (it.auto) " (auto)" else "" }}")

        tracks = list.sortedWith(
            compareBy<CaptionTrack>(
                { it.base != CaptionSettings.language }, { it.base != CaptionSettings.appLanguage },
                { CaptionNames.full(it.language) }, { it.auto },
            ),
        )
        if (tracks.isEmpty()) return
        val best = bestFor(CaptionSettings.language)
        val spoken = videoLanguage
        val foreign = spoken != null && spoken != CaptionSettings.appLanguage
        on = when (CaptionSettings.show) {
            CaptionSettings.Show.Never -> false
            CaptionSettings.Show.Always -> true
            CaptionSettings.Show.Foreign -> foreign && best != null
        }
        choice = best ?: translationSource?.let { CaptionChoice(it) } ?: tracks.first().let { CaptionChoice(it) }
        reload()
    }

    fun bestFor(language: String): CaptionChoice? =
        tracks.firstOrNull { !it.auto && it.base == language }?.let { CaptionChoice(it) }
            ?: tracks.firstOrNull { it.auto && it.base == language }?.let { CaptionChoice(it) }
            ?: translationInto(language)?.takeIf { c -> CaptionTranslator.ready(CaptionTranslator.code(c.track.base) ?: "", c.translateTo ?: "") }

    fun translationInto(language: String): CaptionChoice? {
        val source = translationSource ?: return null
        val from = CaptionTranslator.code(source.base) ?: return null
        val to = CaptionTranslator.code(language) ?: return null
        if (from == to) return null
        return CaptionChoice(source, to)
    }

    fun pick(c: CaptionChoice) {
        choice = c
        on = true
        CaptionSettings.rememberLanguage(c.language)
        reload()
    }

    fun turn(value: Boolean) {
        if (value && choice == null) return
        on = value
        reload()
    }

    fun setTranscript(open: Boolean) {
        transcriptOpen = open
        reload()
    }

    fun reload() {
        val c = choice ?: return
        if (!on && !transcriptOpen) return
        if (c == loadedFor) return
        job?.cancel()
        loadedFor = c
        cues = null
        error = null
        loading = true
        job = scope.launch {
            var now = c
            var loaded = false
            try {
                val source = try {
                    CaptionFiles.load(c.track)
                } catch (e: IOException) {

                    val fresh = rescue(c.track) ?: throw e
                    AppLog.w(TAG, "captions: ${c.track.language} failed (${e.message}); trying fresh links")
                    now = c.copy(track = fresh)
                    if (loadedFor == c) { loadedFor = now; choice = now }
                    CaptionFiles.load(fresh)
                }
                loaded = true

                videoId?.let { id -> runCatching { onOriginalCues(id, now.track, source) } }
                val target = now.translateTo
                if (target == null) {
                    cues = source
                } else {
                    val from = CaptionTranslator.code(now.track.base) ?: throw IOException("can't translate ${now.track.base}")
                    CaptionTranslator.prepare(from, target)
                    translate(source, from, target)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                AppLog.w(TAG, "captions: ${now.track.language} → ${now.translateTo ?: "-"} failed", e)
                if (loadedFor == now) {
                    error = when {
                        now.translateTo != null && now.translateTo !in CaptionTranslator.downloaded -> str(R.string.captions_error_download, now.label)

                        loaded -> str(R.string.captions_error_translate, now.label)
                        else -> str(R.string.captions_error_load)
                    }
                    loadedFor = null
                }
            } finally {
                if (loadedFor == now || loadedFor == null) loading = false
            }
        }
    }

    private suspend fun rescue(track: CaptionTrack): CaptionTrack? {
        val id = videoId ?: return null
        if (rescued) return null
        rescued = true
        val fresh = runCatching { CaptionRescue.tracks(id) }
            .onFailure { if (it is CancellationException) throw it; AppLog.w(TAG, "captions: fresh links for $id failed", it) }
            .getOrNull().orEmpty()
        if (fresh.isEmpty() || videoId != id) return null
        val match = fresh.firstOrNull { it.language == track.language && it.auto == track.auto }
            ?: fresh.firstOrNull { it.base == track.base && it.auto == track.auto }
            ?: return null

        tracks = tracks.map { old -> fresh.firstOrNull { it.language == old.language && it.auto == old.auto } ?: old }
        return match
    }

    private suspend fun translate(source: List<CaptionCue>, from: String, to: String) {
        val sentences = sentencesOf(source)
        val done = arrayOfNulls<String>(source.size)
        val now = cueIndexAt(source, positionMs()).coerceAtLeast(0)
        val first = sentences.indexOfFirst { now in it }.coerceAtLeast(0)
        val order = (first until sentences.size) + (0 until first)
        var since = 0
        fun publish() {
            cues = source.indices.mapNotNull { i -> done[i]?.takeIf { it.isNotBlank() }?.let { source[i].copy(text = it, words = null) } }
        }
        CaptionTranslator.translate(from, to, order.map { s -> s to sentences[s].joinToString(" ") { source[it].text } }) { s, text ->
            val lines = sentences[s]
            shareOut(text, lines.map { source[it].text.length }).forEachIndexed { k, part -> done[lines.first + k] = part }

            if (++since >= 8 || s in first..first + 1) { since = 0; publish() }
        }
        publish()
    }

    private fun sentencesOf(source: List<CaptionCue>): List<IntRange> {
        val out = ArrayList<IntRange>()
        var from = 0
        for (i in source.indices) {
            val cue = source[i]
            val next = source.getOrNull(i + 1)
            val ends = cue.sound || next == null || next.sound || i - from >= 4 ||
                next.startMs - cue.endMs > 1_500 || cue.text.trimEnd('"', '\'', ')', '”', '’').lastOrNull()?.let { it in ".?!…。？！" } == true
            if (ends) { out += from..i; from = i + 1 }
        }
        return out
    }

    private fun shareOut(text: String, lengths: List<Int>): List<String> {
        if (lengths.size <= 1) return listOf(text)
        val words = text.split(' ').filter { it.isNotEmpty() }
        val total = lengths.sum().coerceAtLeast(1)
        val parts = ArrayList<String>(lengths.size)
        var w = 0
        var share = 0
        for ((k, length) in lengths.withIndex()) {
            share += length
            val end = if (k == lengths.lastIndex) words.size
            else (words.size * share.toFloat() / total).toInt().coerceIn(w, words.size)
            parts += words.subList(w, end).joinToString(" ")
            w = end
        }
        return parts
    }
}

private const val TAG = "MyTube"
