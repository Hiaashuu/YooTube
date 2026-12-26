package com.hiaashuu.yootube

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.schabi.newpipe.extractor.MediaFormat
import org.schabi.newpipe.extractor.stream.AudioStream
import org.schabi.newpipe.extractor.stream.AudioTrackType
import org.schabi.newpipe.extractor.stream.DeliveryMethod
import org.schabi.newpipe.extractor.stream.StreamInfo
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

@Immutable
data class AudioTrack(

    val id: String,

    val language: String,

    val rawName: String,
    val type: AudioTrackType?,
    val autoDubbed: Boolean = false,
) {
    val isOriginal: Boolean get() = type == null || type == AudioTrackType.ORIGINAL
    val isDescriptive: Boolean get() = type == AudioTrackType.DESCRIPTIVE
    val isSecondary: Boolean get() = type == AudioTrackType.SECONDARY

    val baseLanguage: String get() = normalizeBaseLanguage(language)

    val shortCode: String
        get() = when {
            isDescriptive -> "AD"
            baseLanguage.isNotBlank() -> baseLanguage.uppercase(Locale.US).take(3)
            else -> rawName.take(2).uppercase(Locale.US)
        }

    fun title(all: List<AudioTrack>, locale: Locale = currentAppLocale()): String {
        if (language.isBlank()) return rawName.ifBlank { id }
        val tagLocale = Locale.forLanguageTag(language)
        val sameBase = all.count { it.baseLanguage == baseLanguage && it.isDescriptive == isDescriptive } > 1
        val needsFull = sameBase || tagLocale.script.isNotBlank()
        val localized = (if (needsFull) tagLocale.getDisplayName(locale) else tagLocale.getDisplayLanguage(locale))
            .ifBlank { rawName }
            .ifBlank { language }
        return localized.replaceFirstChar { it.titlecase(locale) }
    }

    fun shortLabel(locale: Locale = currentAppLocale()): String {
        if (language.isBlank()) return rawName.ifBlank { id }
        val tagLocale = Locale.forLanguageTag(language)
        val localized = tagLocale.getDisplayLanguage(locale).ifBlank { rawName }.ifBlank { language }
        return localized.replaceFirstChar { it.titlecase(locale) }
    }
}

object AudioTrackPreference {
    enum class Mode { Original, Custom }

    private const val KEY_MODE = "audio_track_mode"
    private const val KEY_AUTO_DUB = "audio_allow_auto_dub"
    private const val KEY_LAST_LANG = "audio_last_language"
    private const val KEY_PREFERRED_LANG = "audio_preferred_language"
    private var prefs: SharedPreferences? = null

    var mode by mutableStateOf(Mode.Original)
        private set

    var allowAutoDub by mutableStateOf(false)
        private set

    var lastPickedLanguage by mutableStateOf<String?>(null)
        private set

    var preferredLanguage by mutableStateOf<String?>(null)
        private set

    private val videoOverrides = ConcurrentHashMap<String, String>()

    var overrideVersion by mutableIntStateOf(0)
        private set

    fun init(context: Context) {
        prefs = context.getSharedPreferences("playback", Context.MODE_PRIVATE)
        val savedMode = prefs?.getString(KEY_MODE, null)?.let { s -> Mode.entries.firstOrNull { it.name == s } } ?: Mode.Original
        allowAutoDub = prefs?.getBoolean(KEY_AUTO_DUB, false) == true
        lastPickedLanguage = prefs?.getString(KEY_LAST_LANG, null)?.ifBlank { null }
        preferredLanguage = prefs?.getString(KEY_PREFERRED_LANG, null)?.ifBlank { null }
        mode = if (savedMode == Mode.Custom && preferredLanguage == null) Mode.Original else savedMode
    }

    fun chooseMode(value: Mode) {
        mode = value
        prefs?.edit()?.putString(KEY_MODE, value.name)?.apply()
        clearOverrides()
    }

    fun choosePreferredLanguage(tag: String) {
        val cleaned = tag.trim().ifBlank { return }
        preferredLanguage = cleaned
        mode = Mode.Custom
        prefs?.edit()
            ?.putString(KEY_PREFERRED_LANG, cleaned)
            ?.putString(KEY_MODE, Mode.Custom.name)
            ?.apply()
        clearOverrides()
    }

    fun chooseAllowAutoDub(on: Boolean) {
        allowAutoDub = on
        prefs?.edit()?.putBoolean(KEY_AUTO_DUB, on)?.apply()
        clearOverrides()
    }

    fun setForVideo(videoId: String, track: AudioTrack) {
        videoOverrides[videoId] = track.id
        overrideVersion++
        if (!track.isOriginal && track.language.isNotBlank()) {
            lastPickedLanguage = track.language
            prefs?.edit()?.putString(KEY_LAST_LANG, track.language)?.apply()
        }
    }

    fun overrideFor(videoId: String): String? = videoOverrides[videoId]

    fun clearOverrides() {
        if (videoOverrides.isNotEmpty()) {
            videoOverrides.clear()
            overrideVersion++
        }
    }

    fun resolveTrackId(
        tracks: List<AudioTrack>,
        overrideId: String? = null,
        mode: Mode = this.mode,
        allowAutoDub: Boolean = this.allowAutoDub,
        preferredLanguage: String? = this.preferredLanguage,
    ): String? {
        if (tracks.isEmpty()) return null
        val original = tracks.firstOrNull { it.isOriginal } ?: tracks.first()
        if (tracks.size == 1) return original.id
        if (overrideId != null && tracks.any { it.id == overrideId }) return overrideId
        if (mode == Mode.Original) return original.id

        val targetTag = preferredLanguage ?: return original.id
        val targetBase = normalizeBaseLanguage(targetTag)
        if (targetBase.isBlank()) return original.id

        if (original.baseLanguage == targetBase) return original.id

        val eligible = tracks.filter { !it.isOriginal && !it.isDescriptive && !it.isSecondary && (allowAutoDub || !it.autoDubbed) }
        val exact = eligible
            .filter { it.language.equals(targetTag, ignoreCase = true) }
            .minByOrNull { if (it.autoDubbed) 1 else 0 }
        if (exact != null) return exact.id

        val byBase = eligible
            .filter { it.baseLanguage == targetBase }
            .minByOrNull { if (it.autoDubbed) 1 else 0 }
        return byBase?.id ?: original.id
    }
}

object AudioTracks {
    private val TRAILING_ORIGINAL = Regex("\\s+original\\s*$", RegexOption.IGNORE_CASE)
    private val TRAILING_AUTO_DUB = Regex("\\s*\\(auto[- ]?dubbed\\)\\s*$", RegexOption.IGNORE_CASE)

    fun isAutoDubbed(url: String?, rawName: String?): Boolean {
        val u = url.orEmpty()
        if (u.contains("acont=dubbed-auto", ignoreCase = true) || u.contains("acont%3Ddubbed-auto", ignoreCase = true)) {
            return true
        }
        val n = rawName.orEmpty()
        return n.contains("auto-dubbed", ignoreCase = true) || n.contains("auto dubbed", ignoreCase = true)
    }

    fun isDrc(url: String?): Boolean {
        val u = url.orEmpty()
        return u.contains("drc=1", ignoreCase = true) || u.contains("drc%3D1", ignoreCase = true)
    }

    fun cleanRawName(raw: String?): String = raw.orEmpty()
        .replace(TRAILING_ORIGINAL, "")
        .replace(TRAILING_AUTO_DUB, "")
        .trim()

    val selectableLanguages: List<String> = listOf(
        "ar", "bn", "bg", "ca", "zh-Hans", "zh-Hant", "hr", "cs", "da", "nl",
        "en", "et", "fil", "fi", "fr", "de", "el", "gu", "he", "hi",
        "hu", "id", "it", "ja", "kn", "ko", "lv", "lt", "ms", "ml",
        "mr", "no", "fa", "pl", "pt", "pt-BR", "pa", "ro", "ru", "sr",
        "sk", "es", "es-419", "sv", "ta", "te", "th", "tr", "uk", "ur",
        "vi",
    )

    fun displayLanguageName(tag: String, locale: Locale = currentAppLocale()): String {
        if (tag.isBlank()) return ""
        val tagLocale = Locale.forLanguageTag(tag)
        val hasQualifier = tagLocale.country.isNotBlank() || tagLocale.script.isNotBlank()
        val name = (if (hasQualifier) tagLocale.getDisplayName(locale) else tagLocale.getDisplayLanguage(locale))
            .ifBlank { tag }
        return name.replaceFirstChar { it.titlecase(locale) }
    }

    fun nativeLanguageName(tag: String): String {
        if (tag.isBlank()) return ""
        val tagLocale = Locale.forLanguageTag(tag)
        return displayLanguageName(tag, tagLocale)
    }

    fun from(
        info: StreamInfo,
        appLocale: Locale = currentAppLocale(),
        lastPicked: String? = AudioTrackPreference.lastPickedLanguage,
        preferredLanguage: String? = AudioTrackPreference.preferredLanguage,
    ): List<AudioTrack> {
        val usable = info.audioStreams.filter { it.isUrl && it.deliveryMethod == DeliveryMethod.PROGRESSIVE_HTTP }
        if (usable.isEmpty()) return emptyList()
        val grouped = usable.groupBy { it.audioTrackId.orEmpty() }
        if (grouped.size <= 1) return emptyList()
        val tracks = grouped.map { (id, streams) ->
            val rep = bestStream(streams)
            val lang = rep.audioLocale?.toLanguageTag()?.takeIf { it.isNotBlank() && it != "und" }
                ?: id.substringBefore('.').takeIf { it.isNotBlank() && it != id }
                ?: ""
            AudioTrack(
                id = id,
                language = lang,
                rawName = cleanRawName(rep.audioTrackName),
                type = rep.audioTrackType,
                autoDubbed = streams.any { isAutoDubbed(it.content, it.audioTrackName) },
            )
        }
        return sort(tracks, appLocale, lastPicked, preferredLanguage)
    }

    fun sort(
        tracks: List<AudioTrack>,
        appLocale: Locale = currentAppLocale(),
        lastPicked: String? = null,
        preferredLanguage: String? = null,
    ): List<AudioTrack> {
        val appBase = normalizeBaseLanguage(appLocale.toLanguageTag())
        val pickedBase = lastPicked?.let(::normalizeBaseLanguage)?.takeIf { it.isNotBlank() }
        val preferredBase = preferredLanguage?.let(::normalizeBaseLanguage)?.takeIf { it.isNotBlank() }
        return tracks.sortedWith(
            compareBy<AudioTrack>(
                { !it.isOriginal },
                { it.isDescriptive || it.isSecondary },
                { preferredBase == null || it.baseLanguage != preferredBase },
                { it.baseLanguage != appBase },
                { pickedBase == null || it.baseLanguage != pickedBase },
                { it.autoDubbed },
                { it.title(tracks, appLocale).lowercase(appLocale) },
            ),
        )
    }

    fun bestStream(streams: List<AudioStream>): AudioStream = streams.sortedWith(
        compareBy<AudioStream> { if (isDrc(it.content)) 1 else 0 }
            .thenBy { if (it.format == MediaFormat.M4A) 0 else 1 }
            .thenByDescending { it.averageBitrate },
    ).first()
}

private fun currentAppLocale(): Locale = runCatching { AppLanguage.locale }.getOrElse { Locale.getDefault() }

internal fun normalizeBaseLanguage(tag: String): String {
    if (tag.isBlank()) return ""
    val primary = tag.substringBefore('-').substringBefore('_').lowercase(Locale.US)
    return when (primary) {
        "in" -> "id"
        "iw" -> "he"
        "ji" -> "yi"
        else -> primary
    }
}

internal fun AudioTrack.tagText(): String = when {
    isOriginal -> str(R.string.audio_track_original)
    isDescriptive -> str(R.string.audio_track_descriptive)
    isSecondary -> str(R.string.audio_track_secondary)
    autoDubbed -> str(R.string.audio_track_auto_dubbed)
    else -> str(R.string.audio_track_dubbed)
}
