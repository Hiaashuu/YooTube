package com.hiaashuu.yootube

import android.content.Context
import android.content.SharedPreferences
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import org.json.JSONArray
import org.json.JSONObject
import java.util.Locale

/**
 * Built-in family-safe filter for discovery feeds (Home, Explore, Related / "More videos", and Shorts).
 * Enabled by default so new installs never get surprised by explicit 18+ or betting clickbait.
 * Never removes videos from the user's own Watch History, Downloads, Playlists, or explicit Searches.
 */
object SafeFeedFilter {
    private const val PREFS = "personal_feed"
    private const val KEY_SAFE = "safe_feed_enabled"
    private var prefs: SharedPreferences? = null

    var enabled by mutableStateOf(true)
        private set

    fun init(context: Context) {
        StartupIo.loadPrefs("safe feed", context, PREFS, { p -> p.getBoolean(KEY_SAFE, true) }) { p, saved ->
            prefs = p
            enabled = saved
        }
    }

    fun choose(on: Boolean) {
        enabled = on
        prefs?.edit()?.putBoolean(KEY_SAFE, on)?.apply()
    }

    // Careful low-false-positive matching for explicit 18+, adult/NSFW, vulgar, and gambling clickbait.
    private val ageMarker = Regex("(?<!\\d)(?:18|21)\\s*\\+")
    private val blockedTerms = Regex(
        "\\b(?:" + listOf(
            "nsfw", "xxx", "porn", "pornography", "pornhub", "xvideos", "xnxx",
            "hentai", "erotic", "erotica", "nude", "nudes", "nudity", "naked",
            "onlyfans", "fetish", "boobs", "milf", "blowjob", "striptease",
            "strip\\s+club", "lap\\s+dance", "bikini\\s+haul", "lingerie\\s+haul",
            "sex\\s+video", "sex\\s+scene", "sexy\\s+video", "sexy\\s+dance", "sexy\\s+song",
            "hot\\s+sexy", "hot\\s+dance", "hot\\s+bhabhi", "hot\\s+scene", "hot\\s+romance",
            "bhabhi\\s+romance", "aunty\\s+romance", "desi\\s+bhabhi", "desi\\s+mms",
            "mms\\s+viral", "mms\\s+leak", "leaked\\s+mms",
            "adult\\s+video", "adult\\s+comedy", "adult\\s+film", "adult\\s+movie", "adult\\s+web\\s+series",
            "bold\\s+scene", "kissing\\s+scene", "bed\\s+scene", "intimate\\s+scene",
            "uncensored", "double\\s+meaning", "dirty\\s+jokes",
            "ullu", "altbalaji", "kooku", "suhagrat", "kamvasna", "chudai", "gandi\\s+baat",
            "blue\\s+film", "bf\\s+video", "call\\s+girl", "escort\\s+service",
            "satta\\s+matka", "casino", "betting\\s+tips", "online\\s+betting", "gambling",
        ).joinToString("|") + ")\\b",
        RegexOption.IGNORE_CASE,
    )

    fun isBlocked(video: VideoItem): Boolean =
        if (!enabled) false else isBlockedText(video.title) || isBlockedText(video.channel)

    fun isBlockedText(text: String): Boolean {
        if (!enabled || text.isBlank()) return false
        val lower = text.lowercase(Locale.ROOT)
        return ageMarker.containsMatchIn(lower) || blockedTerms.containsMatchIn(lower)
    }

    internal fun resetForTest() {
        enabled = true
    }
}

/**
 * On-device interest engine that tailors Home fallback, Shorts seeds, and related ordering from the
 * user's own liked videos, saved playlists, subscribed channels, and watch history.
 *
 * Works both signed out and signed in, stays 100% on the phone, skips anything blocked by
 * [SafeFeedFilter], and respects [GuestMode] (no reads or writes while Guest Mode is active).
 */
object PersonalFeed {
    private const val PREFS = "personal_feed"
    private const val KEY_PERSONALIZE = "personalize_enabled"
    private const val KEY_LIKED = "liked_signals"
    private const val KEY_SUBS = "subscribed_signals"
    private const val MAX_SIGNALS = 150
    private var prefs: SharedPreferences? = null

    data class Signal(val id: String, val title: String, val channel: String)
    data class SubSignal(val id: String, val name: String)

    var enabled by mutableStateOf(true)
        private set

    var likedSignals by mutableStateOf<List<Signal>>(emptyList())
        private set

    var subscribedSignals by mutableStateOf<List<SubSignal>>(emptyList())
        private set

    private val wordRegex = Regex("[\\p{L}\\p{M}\\p{N}]+")

    private val stopWords = setOf(
        // English filler & YouTube noise
        "the", "and", "for", "with", "from", "this", "that", "your", "you", "our", "are",
        "was", "were", "has", "have", "had", "not", "but", "all", "can", "will", "just",
        "out", "into", "over", "after", "about", "more", "most", "very", "how", "what",
        "why", "when", "where", "who", "which", "best", "top", "new", "latest", "full",
        "official", "video", "videos", "audio", "song", "songs", "music", "hd", "4k", "uhd",
        "live", "viral", "short", "shorts", "status", "whatsapp", "part", "episode", "ep",
        "feat", "ft", "by", "in", "on", "at", "of", "to", "is", "it", "be", "as", "an",
        "no", "so", "up", "day", "today", "now", "watch", "subscribe", "channel", "clip",
        "clips", "reels", "reel", "trending", "non", "stop", "nonstop", "mix", "2023",
        "2024", "2025", "2026", "2027", "2028",
        // Common Hindi/Hinglish filler words
        "hai", "hain", "tha", "thi", "the", "ka", "ki", "ke", "ko", "se", "me", "mein",
        "par", "pe", "aur", "ya", "bhi", "nahi", "ye", "yeh", "wo", "woh", "kya", "kaise",
        "kyun", "kab", "aaj", "ab", "kar", "karo", "kare", "wala", "wali", "wale", "apna",
        "apne", "apni", "mera", "meri", "mere", "tera", "teri", "tere", "ek", "do",
        "bahut", "sab", "sabse", "koi", "kuch", "sirf", "phir",
    )

    // Clean wholesome fallback Shorts seeds when a brand-new user has zero history/likes/saves yet.
    val safeDefaultShortsSeeds = listOf(
        "nature documentary shorts",
        "science facts shorts",
        "healthy cooking shorts",
        "world travel shorts",
        "morning motivation shorts",
        "art drawing shorts",
        "history facts shorts",
        "wildlife shorts",
    )

    private class Snapshot(
        val enabled: Boolean,
        val liked: List<Signal>,
        val subs: List<SubSignal>,
    )

    fun init(context: Context) {
        StartupIo.loadPrefs("personal feed", context, PREFS, { p ->
            Snapshot(
                enabled = p.getBoolean(KEY_PERSONALIZE, true),
                liked = readLikes(p.getString(KEY_LIKED, null)),
                subs = readSubs(p.getString(KEY_SUBS, null)),
            )
        }) { p, snap ->
            prefs = p
            enabled = snap.enabled
            likedSignals = snap.liked
            subscribedSignals = snap.subs
        }
    }

    fun choose(on: Boolean) {
        enabled = on
        prefs?.edit()?.putBoolean(KEY_PERSONALIZE, on)?.apply()
    }

    fun recordLike(video: VideoItem, liked: Boolean) {
        if (GuestMode.active || video.id.isBlank()) return
        val next = likedSignals.filterNot { it.id == video.id }.toMutableList()
        if (liked && !SafeFeedFilter.isBlocked(video)) {
            next.add(0, Signal(video.id, video.title.trim(), video.channel.trim()))
            while (next.size > MAX_SIGNALS) next.removeAt(next.lastIndex)
        }
        likedSignals = next
        saveLikes()
    }

    fun recordSubscribe(channelId: String, channelName: String, subscribed: Boolean) {
        if (GuestMode.active || channelId.isBlank()) return
        val cleanName = channelName.trim()
        val next = subscribedSignals.filterNot { it.id == channelId }.toMutableList()
        if (subscribed && cleanName.isNotEmpty() && !SafeFeedFilter.isBlockedText(cleanName)) {
            next.add(0, SubSignal(channelId, cleanName))
            while (next.size > MAX_SIGNALS) next.removeAt(next.lastIndex)
        }
        subscribedSignals = next
        saveSubs()
    }

    /** Merges account-synced subscribed channels into local personalization signals. */
    fun syncSubscribedChannels(channels: List<ChannelRef>) {
        if (GuestMode.active || channels.isEmpty()) return
        val merged = LinkedHashMap<String, SubSignal>()
        subscribedSignals.forEach { merged[it.id] = it }
        channels.forEach { ch ->
            val name = ch.name.trim()
            if (ch.id.isNotBlank() && name.isNotEmpty() && !SafeFeedFilter.isBlockedText(name)) {
                merged.putIfAbsent(ch.id, SubSignal(ch.id, name))
            }
        }
        val list = merged.values.take(MAX_SIGNALS)
        if (list != subscribedSignals) {
            subscribedSignals = list
            saveSubs()
        }
    }

    fun resetInterests() {
        likedSignals = emptyList()
        subscribedSignals = emptyList()
        prefs?.edit()?.remove(KEY_LIKED)?.remove(KEY_SUBS)?.apply()
    }

    /** True when the user has any non-guest personal signals available for recommendations. */
    fun hasSignals(
        saved: List<VideoItem> = savedVideos(),
        recent: List<VideoItem> = RecentVideos.items,
    ): Boolean = enabled && !GuestMode.active && (
        likedSignals.isNotEmpty() || subscribedSignals.isNotEmpty() || saved.isNotEmpty() || recent.isNotEmpty()
    )

    private fun savedVideos(): List<VideoItem> =
        if (GuestMode.active) emptyList() else LocalPlaylists.lists.flatMap { it.videos }

    /**
     * Builds ranked search queries directly from the user's likes, subscriptions, saved playlists,
     * and watch history. Returns an empty list when personalization is off, in Guest Mode, or when
     * the user has no activity yet.
     */
    fun interestQueries(
        maxCount: Int = 9,
        liked: List<Signal> = likedSignals,
        subs: List<SubSignal> = subscribedSignals,
        saved: List<VideoItem> = savedVideos(),
        recent: List<VideoItem> = RecentVideos.items,
    ): List<String> {
        if (!enabled || GuestMode.active) return emptyList()

        val channelWeights = LinkedHashMap<String, Double>()
        val channelDisplay = HashMap<String, String>()
        val phraseWeights = LinkedHashMap<String, Double>()
        val phraseDisplay = HashMap<String, String>()

        fun bumpChannel(name: String, weight: Double) {
            val clean = name.trim()
            if (clean.length < 3 || SafeFeedFilter.isBlockedText(clean)) return
            val key = clean.lowercase(Locale.ROOT)
            channelWeights[key] = (channelWeights[key] ?: 0.0) + weight
            channelDisplay.putIfAbsent(key, clean)
        }

        fun bumpPhrase(phrase: String, weight: Double) {
            val clean = phrase.trim()
            if (clean.length < 3 || SafeFeedFilter.isBlockedText(clean)) return
            val key = clean.lowercase(Locale.ROOT)
            phraseWeights[key] = (phraseWeights[key] ?: 0.0) + weight
            phraseDisplay.putIfAbsent(key, clean)
        }

        fun absorbTitle(title: String, weight: Double) {
            if (SafeFeedFilter.isBlockedText(title)) return
            val tokens = extractKeywords(title)
            val seenUni = HashSet<String>()
            tokens.forEach { tok ->
                if (seenUni.add(tok.lowercase(Locale.ROOT))) bumpPhrase(tok, weight)
            }
            for (i in 0 until tokens.size - 1) {
                val bigram = "${tokens[i]} ${tokens[i + 1]}"
                bumpPhrase(bigram, weight * 1.35)
            }
        }

        // Highest priority: liked videos & subscribed channels.
        liked.take(40).forEach { s ->
            if (SafeFeedFilter.isBlockedText(s.title) || SafeFeedFilter.isBlockedText(s.channel)) return@forEach
            bumpChannel(s.channel, 4.0)
            absorbTitle(s.title, 4.0)
        }
        subs.take(40).forEach { s ->
            bumpChannel(s.name, 3.5)
        }
        // Saved playlists (e.g. Watch later, favorites, spiritual playlists).
        saved.take(40).forEach { v ->
            if (SafeFeedFilter.isBlocked(v)) return@forEach
            bumpChannel(v.channel, 3.0)
            absorbTitle(v.title, 3.0)
        }
        // Watch history, recency weighted so current interests dominate.
        recent.take(40).forEachIndexed { idx, v ->
            if (SafeFeedFilter.isBlocked(v)) return@forEachIndexed
            val decay = (1.0 - idx * 0.015).coerceAtLeast(0.4)
            bumpChannel(v.channel, 2.2 * decay)
            absorbTitle(v.title, 2.0 * decay)
        }

        val topChannels = channelWeights.entries
            .sortedByDescending { it.value }
            .take((maxCount + 1) / 2)
            .mapNotNull { channelDisplay[it.key] }

        // Prefer two-word phrases (e.g. "hanuman chalisa", "morning bhajan") over generic single words.
        val topPhrases = phraseWeights.entries
            .sortedWith(compareByDescending<Map.Entry<String, Double>> { it.value }.thenByDescending { ' ' in it.key })
            .mapNotNull { phraseDisplay[it.key] }
            .filter { p -> topChannels.none { ch -> ch.equals(p, ignoreCase = true) } }
            .take(maxCount)

        // Interleave favorite channels and top recurring topic phrases.
        val out = ArrayList<String>(maxCount)
        val seen = HashSet<String>()
        var i = 0
        while (out.size < maxCount && (i < topPhrases.size || i < topChannels.size)) {
            if (i < topPhrases.size) {
                val p = topPhrases[i]
                if (seen.add(p.lowercase(Locale.ROOT))) out += p
            }
            if (out.size < maxCount && i < topChannels.size) {
                val ch = topChannels[i]
                if (seen.add(ch.lowercase(Locale.ROOT))) out += ch
            }
            i++
        }
        return out
    }

    /**
     * Queries used by Home's public/fallback discovery feed (`ExploreMix`).
     * Returns rotating queries derived from the user's likes/saves/subscriptions/watch history when
     * present; otherwise falls back to [ExploreMix.queriesFor].
     */
    fun homeQueries(gl: String, round: Int, perPage: Int = ExploreMix.QUERIES_PER_PAGE): List<String> {
        val personal = interestQueries(maxCount = 9)
        if (personal.isEmpty()) return ExploreMix.queriesFor(gl, round)
        if (personal.size <= perPage) return personal
        val start = Math.floorMod(round * perPage, personal.size)
        return List(perPage) { idx -> personal[(start + idx) % personal.size] }
    }

    /**
     * Search query used to seed anonymous / fallback Shorts so Shorts match the user's actual
     * taste instead of a bare random "shorts" search.
     */
    fun shortsSeedQuery(round: Int = (System.currentTimeMillis() / 15_000L).toInt()): String {
        val personal = interestQueries(maxCount = 6)
        if (personal.isEmpty()) {
            return safeDefaultShortsSeeds[Math.floorMod(round, safeDefaultShortsSeeds.size)]
        }
        val pick = personal[Math.floorMod(round, personal.size)]
        return if (pick.contains("shorts", ignoreCase = true)) pick else "$pick shorts"
    }

    /**
     * Gently boosts videos matching the user's favorite channels and recurring topic keywords while
     * keeping relative order for ties. Returns [videos] unchanged when there are no signals.
     */
    fun rankVideos(
        videos: List<VideoItem>,
        liked: List<Signal> = likedSignals,
        subs: List<SubSignal> = subscribedSignals,
        saved: List<VideoItem> = savedVideos(),
        recent: List<VideoItem> = RecentVideos.items,
    ): List<VideoItem> {
        if (videos.size <= 1 || !enabled || GuestMode.active) return videos
        val favChannels = HashSet<String>()
        liked.forEach { if (it.channel.isNotBlank()) favChannels += it.channel.trim().lowercase(Locale.ROOT) }
        subs.forEach { if (it.name.isNotBlank()) favChannels += it.name.trim().lowercase(Locale.ROOT) }
        saved.forEach { if (it.channel.isNotBlank()) favChannels += it.channel.trim().lowercase(Locale.ROOT) }
        recent.take(25).forEach { if (it.channel.isNotBlank()) favChannels += it.channel.trim().lowercase(Locale.ROOT) }

        val topWords = interestQueries(maxCount = 12, liked = liked, subs = subs, saved = saved, recent = recent)
            .flatMap { extractKeywords(it) }
            .map { it.lowercase(Locale.ROOT) }
            .toSet()

        if (favChannels.isEmpty() && topWords.isEmpty()) return videos

        return videos.mapIndexed { idx, v ->
            var score = 0
            if (v.channel.trim().lowercase(Locale.ROOT) in favChannels) score += 6
            val words = extractKeywords(v.title)
            words.forEach { w -> if (w.lowercase(Locale.ROOT) in topWords) score += 2 }
            Triple(score, idx, v)
        }.sortedWith(compareByDescending<Triple<Int, Int, VideoItem>> { it.first }.thenBy { it.second })
            .map { it.third }
    }

    internal fun extractKeywords(text: String): List<String> =
        wordRegex.findAll(text)
            .map { it.value }
            .filter { w ->
                w.length >= 3 &&
                    w.lowercase(Locale.ROOT) !in stopWords &&
                    !w.all { it.isDigit() }
            }
            .take(10)
            .toList()

    private fun saveLikes() {
        val arr = JSONArray()
        likedSignals.forEach { s ->
            arr.put(JSONObject().put("id", s.id).put("t", s.title).put("c", s.channel))
        }
        prefs?.edit()?.putString(KEY_LIKED, arr.toString())?.apply()
    }

    private fun readLikes(raw: String?): List<Signal> = runCatching {
        val arr = JSONArray(raw ?: return emptyList())
        List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            Signal(o.getString("id"), o.optString("t"), o.optString("c"))
        }.filter { it.id.isNotBlank() }
    }.getOrDefault(emptyList())

    private fun saveSubs() {
        val arr = JSONArray()
        subscribedSignals.forEach { s ->
            arr.put(JSONObject().put("id", s.id).put("n", s.name))
        }
        prefs?.edit()?.putString(KEY_SUBS, arr.toString())?.apply()
    }

    private fun readSubs(raw: String?): List<SubSignal> = runCatching {
        val arr = JSONArray(raw ?: return emptyList())
        List(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            SubSignal(o.getString("id"), o.optString("n"))
        }.filter { it.id.isNotBlank() && it.name.isNotBlank() }
    }.getOrDefault(emptyList())

    internal fun resetForTest() {
        enabled = true
        likedSignals = emptyList()
        subscribedSignals = emptyList()
    }
}
