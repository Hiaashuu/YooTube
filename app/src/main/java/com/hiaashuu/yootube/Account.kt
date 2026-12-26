package com.hiaashuu.yootube

import android.content.Context
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.io.IOException
import java.security.MessageDigest
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import kotlin.random.Random

@Immutable
data class Profile(val name: String, val handle: String?, val avatar: String?)

@Immutable
data class AccountSummary(val id: String, val name: String, val handle: String?, val avatar: String?)

@Immutable
data class PlaylistRef(val id: String, val title: String, val thumbnail: String?, val subtitle: String?)

@Immutable
data class PlaylistChoice(val id: String, val title: String, val contains: Boolean?, val privacy: String?)

@Immutable
data class ChannelRef(val id: String, val name: String, val avatar: String?)

@Immutable
data class FeedPage(
    val videos: List<VideoItem>,
    val next: String?,
    val chips: List<FeedChip> = emptyList(),

    val shorts: List<VideoItem> = emptyList(),

    val fallback: Boolean = false,

    val searchFallback: Boolean = false,
)

@Immutable
data class FeedChip(val title: String, val token: String?)

@Immutable
data class HistoryPlay(val item: VideoItem, val percent: Int?)

@Immutable
data class PlaylistPage(val playlists: List<PlaylistRef>, val next: String?)

enum class ChannelTab(val title: String) { Home("Home"), Videos("Videos"), Shorts("Shorts"), Playlists("Playlists"), Search("Search") }

sealed interface ShelfLink {
    data class Tab(val tab: ChannelTab) : ShelfLink
    data class Playlist(val ref: PlaylistRef) : ShelfLink
}

@Immutable
data class ChannelShelf(
    val title: String,
    val videos: List<VideoItem> = emptyList(),
    val shorts: List<VideoItem> = emptyList(),
    val playlists: List<PlaylistRef> = emptyList(),
    val channels: List<ChannelRef> = emptyList(),
    val link: ShelfLink? = null,
)

@Immutable
data class ChannelHome(
    val tabs: Map<ChannelTab, String>,
    val featured: VideoItem?,
    val shelves: List<ChannelShelf>,
    val subscribed: Boolean? = null,
)

enum class LikeStatus { Like, Dislike, None }

@Immutable
data class VideoAccountState(val like: LikeStatus, val subscribed: Boolean?, val channelId: String?, val bell: Boolean? = null)

data class SubscribedChannel(val ref: ChannelRef, val bell: Boolean?)

class NotSignedInException : IOException("Not signed in")

class YouTubeRefusedException(val code: Int) : IOException(
    if (code == 401 || code == 403) "YouTube rejected the session ($code). Try signing in again." else "YouTube returned $code",
) {
    override fun getLocalizedMessage(): String =
        if (code == 401 || code == 403) str(R.string.app_error_session_rejected, code.toString())
        else str(R.string.app_error_youtube_returned, code.toString())
}

object Account {

    var ready by mutableStateOf(false)
        private set
    private val readyLatch = CountDownLatch(1)

    var profile by mutableStateOf<Profile?>(null)
        private set
    val signedIn get() = profile != null

    var accounts by mutableStateOf<List<AccountSummary>>(emptyList())
        private set
    var activeId by mutableStateOf<String?>(null)
        private set

    var revision by mutableIntStateOf(0)
        private set

    var contentRevision by mutableIntStateOf(0)
        private set

    fun contentChanged() { contentRevision++ }

    private var store: SecureStore? = null
    private var accountsStore: SecureStore? = null

    private var list = mutableListOf<Saved>()
    private val cookies = linkedMapOf<String, String>()
    private var clientVersion = FALLBACK_CLIENT_VERSION
    private var visitorData: String? = null

    private data class Saved(
        val id: String,
        val name: String,
        val handle: String?,
        val avatar: String?,
        val cookies: String,
        val clientVersion: String,
        val visitor: String?,
    )

    private class LoadedSession(
        val store: SecureStore?,
        val accountsStore: SecureStore?,
        val saved: MutableList<Saved>,
        val entry: Saved?,
    )

    fun init(context: Context) {
        if (ready) return
        val app = context.applicationContext

        val fallbackName = str(R.string.app_account_fallback_name)
        StartupIo.critical("account session", {
            runCatching {
                val s = SecureStore(app, "account")
                val accounts = SecureStore(app, "accounts")
                val saved = readSaved(accounts, fallbackName)
                val activeId = s.get(KEY_ID)
                if (saved.isEmpty()) {

                    val legacy = s.get(KEY_COOKIES)?.takeIf { it.contains("SAPISID") }
                    if (legacy != null) {
                        val name = s.get(KEY_NAME)
                        val handle = s.get(KEY_HANDLE)
                        saved += Saved(
                            id = activeId ?: handle ?: name ?: newId(),
                            name = name ?: fallbackName,
                            handle = handle,
                            avatar = s.get(KEY_AVATAR),
                            cookies = legacy,
                            clientVersion = s.get(KEY_CLIENT_VERSION) ?: FALLBACK_CLIENT_VERSION,
                            visitor = s.get(KEY_VISITOR),
                        )
                    }
                }
                val entry = saved.firstOrNull { it.id == activeId } ?: saved.firstOrNull()
                LoadedSession(s, accounts, saved, entry)
            }.getOrElse {
                AppLog.w("MyTube", "account session couldn't be read; starting signed out", it)
                LoadedSession(null, null, mutableListOf(), null)
            }
        }) { loaded ->
            store = loaded.store
            accountsStore = loaded.accountsStore
            list = loaded.saved
            if (loaded.entry != null) apply(loaded.entry, persist = false) else publish()
            ready = true
            readyLatch.countDown()
        }
    }

    fun awaitReady(timeoutMs: Long = 5_000L): Boolean {
        if (ready) return true
        return try {
            readyLatch.await(timeoutMs, TimeUnit.MILLISECONDS)
            ready
        } catch (_: InterruptedException) {
            Thread.currentThread().interrupt()
            false
        }
    }

    private fun apply(entry: Saved, persist: Boolean) {
        synchronized(cookies) {
            cookies.clear()
            parseCookieHeader(entry.cookies, cookies)
        }
        clientVersion = entry.clientVersion
        visitorData = entry.visitor
        profile = Profile(entry.name, entry.handle, entry.avatar)
        activeId = entry.id
        if (persist) {
            store?.apply {
                put(KEY_ID, entry.id); put(KEY_COOKIES, entry.cookies)
                put(KEY_CLIENT_VERSION, entry.clientVersion); put(KEY_VISITOR, entry.visitor)
                put(KEY_NAME, entry.name); put(KEY_HANDLE, entry.handle); put(KEY_AVATAR, entry.avatar)
            }
        }
        publish()
    }

    private fun publish() {
        accounts = list.sortedByDescending { it.id == activeId }.map { AccountSummary(it.id, it.name, it.handle, it.avatar) }
    }

    private fun saveActive() {
        val id = activeId ?: return
        val i = list.indexOfFirst { it.id == id }
        val p = profile ?: return
        val updated = Saved(id, p.name, p.handle, p.avatar, cookieHeader(), clientVersion, visitorData)
        if (i >= 0) list[i] = updated else list += updated
        writeSaved()
    }

    private fun readSaved(accounts: SecureStore, fallbackName: String): MutableList<Saved> = runCatching {
        val arr = JSONArray(accounts.get(KEY_LIST) ?: return mutableListOf())
        MutableList(arr.length()) { i ->
            val o = arr.getJSONObject(i)
            Saved(
                id = o.getString("id"),
                name = o.optString("name").ifBlank { fallbackName },
                handle = o.optString("handle").ifBlank { null },
                avatar = o.optString("avatar").ifBlank { null },
                cookies = o.optString("cookies"),
                clientVersion = o.optString("clientVersion").ifBlank { FALLBACK_CLIENT_VERSION },
                visitor = o.optString("visitor").ifBlank { null },
            )
        }.filter { it.cookies.isNotBlank() }.toMutableList()
    }.getOrDefault(mutableListOf())

    private fun writeSaved() = accountsStore?.put(
        KEY_LIST,
        JSONArray().apply {
            list.forEach { e ->
                put(
                    JSONObject().put("id", e.id).put("name", e.name).put("handle", e.handle ?: "")
                        .put("avatar", e.avatar ?: "").put("cookies", e.cookies)
                        .put("clientVersion", e.clientVersion).put("visitor", e.visitor ?: ""),
                )
            }
        }.toString(),
    )

    private fun newId() = "acc-" + java.util.UUID.randomUUID().toString().take(8)

    fun switchTo(id: String) {
        if (id == activeId) return
        val entry = list.firstOrNull { it.id == id } ?: return
        saveActive()
        android.webkit.CookieManager.getInstance().apply { removeAllCookies(null); flush() }
        apply(entry, persist = true)

        Bells.clear()
        revision++
    }

    fun looksSignedIn(cookieHeader: String?): Boolean {
        val names = cookieHeader.orEmpty().split(';').map { it.substringBefore('=').trim() }.toSet()
        return ("SAPISID" in names || "__Secure-3PAPISID" in names) && "LOGIN_INFO" in names
    }

    suspend fun completeSignIn(cookieHeader: String) = withContext(Dispatchers.IO) {

        saveActive()
        synchronized(cookies) {
            cookies.clear()
            parseCookieHeader(cookieHeader, cookies)
        }
        persistCookies()
        refreshClientConfig()
        val menu = try {
            InnerTube.post("account/account_menu", JSONObject())
        } catch (e: YouTubeRefusedException) {
            if (e.code == 401 || e.code == 403) throw e
            JSONObject()
        } catch (_: Exception) {
            runCatching { InnerTube.post("account/account_menu", JSONObject()) }.getOrElse { JSONObject() }
        }

        val fallbackName = str(R.string.app_account_fallback_name)
        val p = parseAccountProfile(menu) ?: Profile(fallbackName, null, null)

        val id = p.handle ?: p.name.ifBlank { null } ?: newId()
        val entry = Saved(id, p.name, p.handle, p.avatar, cookieHeader(), clientVersion, visitorData)
        val i = list.indexOfFirst { it.id == id }
        if (i >= 0) list[i] = entry else list += entry
        store?.apply {
            put(KEY_ID, id); put(KEY_NAME, p.name); put(KEY_HANDLE, p.handle); put(KEY_AVATAR, p.avatar)
        }
        writeSaved()
        withContext(Dispatchers.Main) {
            profile = p
            activeId = id
            publish()
            Bells.clear()
            revision++
        }
    }

    suspend fun refreshProfile(): Profile? = withContext(Dispatchers.IO) {
        if (!signedIn) throw NotSignedInException()
        val menu = InnerTube.post("account/account_menu", JSONObject())
        val updated = parseAccountProfile(menu) ?: return@withContext null
        withContext(Dispatchers.Main) {
            if (profile == null) return@withContext null
            profile = updated
            val id = activeId
            val i = list.indexOfFirst { it.id == id }
            if (i >= 0) {
                val old = list[i]
                list[i] = old.copy(name = updated.name, handle = updated.handle, avatar = updated.avatar)
                writeSaved()
            } else {
                saveActive()
            }
            publish()
        }
        updated
    }

    fun signOut() {
        list.removeAll { it.id == activeId }
        writeSaved()

        Bells.clear()
        android.webkit.CookieManager.getInstance().apply { removeAllCookies(null); flush() }
        val next = list.firstOrNull()
        if (next != null) {

            apply(next, persist = true)
        } else {
            synchronized(cookies) { cookies.clear() }
            store?.clear()
            profile = null
            activeId = null
            publish()
        }
        revision++
    }

    private fun refreshClientConfig() {
        runCatching {
            val request = Request.Builder().url("https://www.youtube.com/?hl=en")
                .header("User-Agent", Net.USER_AGENT)
                .header("Cookie", cookieHeader())
                .build()
            Net.client.newCall(request).execute().use { r ->
                absorbSetCookies(r.headers("Set-Cookie"))
                val html = r.body?.string().orEmpty()
                Regex("\"INNERTUBE_CLIENT_VERSION\":\"([^\"]+)\"").find(html)?.groupValues?.get(1)?.let { clientVersion = it }
                Regex("\"VISITOR_DATA\":\"([^\"]+)\"").find(html)?.groupValues?.get(1)?.let { visitorData = it }
            }
            store?.put(KEY_CLIENT_VERSION, clientVersion)
            store?.put(KEY_VISITOR, visitorData)
        }
    }

    internal fun clientVersion() = clientVersion
    internal fun visitorData() = visitorData

    internal fun cookieHeader(): String = synchronized(cookies) { cookies.entries.joinToString("; ") { "${it.key}=${it.value}" } }

    internal fun cookiePairs(): List<Pair<String, String>> = synchronized(cookies) { cookies.entries.map { it.key to it.value } }

    internal fun authorization(origin: String = ORIGIN): String? {
        val ts = System.currentTimeMillis() / 1000
        fun hash(secret: String): String {
            val digest = MessageDigest.getInstance("SHA-1").digest("$ts $secret $origin".toByteArray())
            return "${ts}_" + digest.joinToString("") { "%02x".format(it) }
        }
        val (sapisid, p1, p3) = synchronized(cookies) {
            Triple(cookies["SAPISID"] ?: cookies["__Secure-3PAPISID"], cookies["__Secure-1PAPISID"], cookies["__Secure-3PAPISID"])
        }
        sapisid ?: return null
        return buildString {
            append("SAPISIDHASH ").append(hash(sapisid))
            p1?.let { append(" SAPISID1PHASH ").append(hash(it)) }
            p3?.let { append(" SAPISID3PHASH ").append(hash(it)) }
        }
    }

    internal fun absorbSetCookies(setCookies: List<String>) {
        if (setCookies.isEmpty()) return
        var changed = false
        synchronized(cookies) {
            setCookies.forEach { header ->
                val pair = header.substringBefore(';')
                val name = pair.substringBefore('=').trim()
                val value = pair.substringAfter('=', "").trim()
                if (name.isEmpty()) return@forEach
                if (cookies[name] != value) { cookies[name] = value; changed = true }
            }
        }
        if (changed) persistCookies()
    }

    private fun persistCookies() {
        store?.put(KEY_COOKIES, cookieHeader())
        saveActive()
    }

    private fun parseCookieHeader(header: String, into: MutableMap<String, String>) {
        header.split(';').forEach { part ->
            val name = part.substringBefore('=').trim()
            if (name.isNotEmpty()) into[name] = part.substringAfter('=', "").trim()
        }
    }

    const val ORIGIN = "https://www.youtube.com"
    private const val FALLBACK_CLIENT_VERSION = "2.20260901.00.00"
    private const val KEY_ID = "id"
    private const val KEY_LIST = "sessions"
    private const val KEY_COOKIES = "cookies"
    private const val KEY_CLIENT_VERSION = "client_version"
    private const val KEY_VISITOR = "visitor"
    private const val KEY_NAME = "name"
    private const val KEY_HANDLE = "handle"
    private const val KEY_AVATAR = "avatar"
}

sealed interface AccountUiState {
    data object Guest : AccountUiState
    data class SignedIn(val profile: Profile, val accounts: List<AccountSummary>) : AccountUiState
}

internal fun accountUiState(profile: Profile?, accounts: List<AccountSummary>): AccountUiState =
    if (profile == null) AccountUiState.Guest else AccountUiState.SignedIn(profile, accounts)

internal fun parseAccountProfile(menu: JSONObject): Profile? {
    var found: Profile? = null
    menu.walk { key, obj ->
        if (key == "activeAccountHeaderRenderer" && found == null) {
            val name = obj.text("accountName")?.trim()?.takeIf { it.isNotEmpty() }
            if (name != null) {
                found = Profile(
                    name = name,
                    handle = obj.text("channelHandle")?.trim()?.takeIf { it.isNotEmpty() },
                    avatar = obj.optJSONObject("accountPhoto")?.thumbnails()?.lastOrNull(),
                )
            }
        }
    }
    return found
}

internal data class InnerTubeRequest(val endpoint: String, val body: JSONObject, val regional: Boolean)

internal fun homeRequest(next: String? = null) = InnerTubeRequest(
    endpoint = "browse",
    body = if (next != null) JSONObject().put("continuation", next) else JSONObject().put("browseId", "FEwhat_to_watch"),
    regional = true,
)

internal fun searchRequest(query: String, filters: SearchFilters, continuation: String? = null) = InnerTubeRequest(
    endpoint = "search",
    body = if (continuation != null) JSONObject().put("continuation", continuation)
    else JSONObject().put("query", query).apply { filters.params()?.let { put("params", it) } },
    regional = true,
)

internal fun shortsSequenceRequest(sequenceParams: String) = InnerTubeRequest(
    endpoint = "reel/reel_watch_sequence",
    body = JSONObject().put("sequenceParams", sequenceParams),
    regional = true,
)

internal fun shortsSeedHomeRequest() = InnerTubeRequest(
    endpoint = "browse",
    body = JSONObject().put("browseId", "FEwhat_to_watch"),
    regional = true,
)

internal fun shortsSeedSearchRequest(query: String = "shorts") = InnerTubeRequest(
    endpoint = "search",
    body = JSONObject().put("query", query),
    regional = true,
)

internal data class InnerTubeTestCall(
    val endpoint: String,
    val body: JSONObject,
    val authenticated: Boolean,
    val cookie: String?,
    val authorization: String?,
)

internal class InnerTubeTestSession(
    var signedIn: Boolean,
    var authorization: String? = "SAPISIDHASH test",
    var cookie: String = "SAPISID=test",
    val respond: (InnerTubeTestCall) -> JSONObject,
)

object InnerTube {

    internal var testSession: InnerTubeTestSession? = null
    internal fun resetTestSession() { testSession = null }

    private fun signedInNow(): Boolean = testSession?.signedIn ?: (Account.signedIn && !GuestMode.active)

    private const val BASE = "https://www.youtube.com/youtubei/v1/"
    private val JSON_TYPE = "application/json".toMediaType()

    internal const val CLIENT_HL = "en"

    private val exploreRound = java.util.concurrent.atomic.AtomicInteger(0)
    internal fun resetExploreRoundForTest() { exploreRound.set(0) }

    internal const val DEFAULT_GL = CountryPreference.DEFAULT_GL

    internal fun applyRequestContext(
        body: JSONObject,
        regional: Boolean,
        gl: String = CountryPreference.resolvedGl,
        hl: String = CLIENT_HL,
    ): JSONObject {
        val clientGl = if (regional) CountryPreference.normalizeCode(gl) ?: DEFAULT_GL else DEFAULT_GL
        body.put(
            "context",
            JSONObject().put(
                "client",
                JSONObject()
                    .put("clientName", "WEB")
                    .put("clientVersion", Account.clientVersion())
                    .put("hl", hl)
                    .put("gl", clientGl)
                    .apply { Account.visitorData()?.let { put("visitorData", it) } },
            ),
        )
        return body
    }

    internal fun postAny(endpoint: String, body: JSONObject, regional: Boolean = false, gl: String? = null): JSONObject =
        if (signedInNow()) post(endpoint, body, regional = regional, gl = gl)
        else post(endpoint, body, anonymous = true, regional = regional, gl = gl)

    internal fun post(
        endpoint: String,
        body: JSONObject,
        anonymous: Boolean = false,
        regional: Boolean = false,
        gl: String? = null,
    ): JSONObject {
        val requestGl = gl ?: CountryPreference.resolvedGl
        val test = testSession
        if (test != null) {
            val auth = if (anonymous) null else {
                if (!test.signedIn) throw NotSignedInException()
                test.authorization ?: throw NotSignedInException()
            }
            applyRequestContext(body, regional, gl = requestGl)
            val call = InnerTubeTestCall(
                endpoint = endpoint,
                body = JSONObject(body.toString()),
                authenticated = auth != null,
                cookie = if (auth != null) test.cookie else null,
                authorization = auth,
            )
            return test.respond(call)
        }
        val auth = if (anonymous) null else Account.authorization() ?: throw NotSignedInException()
        applyRequestContext(body, regional, gl = requestGl)
        val request = Request.Builder()
            .url("$BASE$endpoint?prettyPrint=false")
            .post(body.toString().toRequestBody(JSON_TYPE))
            .header("User-Agent", Net.USER_AGENT)
            .apply { if (auth != null) { header("Cookie", Account.cookieHeader()); header("Authorization", auth) } }
            .header("Origin", Account.ORIGIN)
            .header("X-Origin", Account.ORIGIN)
            .header("Referer", Account.ORIGIN + "/")
            .header("X-Goog-AuthUser", "0")
            .header("X-Youtube-Client-Name", "1")
            .header("X-Youtube-Client-Version", Account.clientVersion())
            .apply { Account.visitorData()?.let { header("X-Goog-Visitor-Id", it) } }
            .build()
        Net.client.newCall(request).execute().use { r ->
            if (auth != null) Account.absorbSetCookies(r.headers("Set-Cookie"))
            val text = r.body?.string().orEmpty()
            if (!r.isSuccessful) throw YouTubeRefusedException(r.code)
            return JSONObject(text)
        }
    }

    suspend fun browse(browseId: String, continuation: String? = null): FeedPage = withContext(Dispatchers.IO) {
        val body = if (continuation != null) JSONObject().put("continuation", continuation) else JSONObject().put("browseId", browseId)
        parseFeed(post("browse", body))
    }

    suspend fun home(next: String? = null): FeedPage = withContext(Dispatchers.IO) {
        if (next == null) {
            val signed = try {
                val req = homeRequest(null)
                val root = post(req.endpoint, req.body, regional = req.regional)
                val page = parseFeed(root)
                page.copy(chips = parseHomeChips(root))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                AppLog.w("MyTube", "home: signed-in discovery failed, falling back to public Explore", e)
                null
            }
            if (signed != null && signed.videos.isNotEmpty()) {
                val safeVideos = signed.videos.filterNot(SafeFeedFilter::isBlocked)
                if (safeVideos.isNotEmpty()) {
                    if (BuildConfig.DEBUG) AppLog.d("Discovery", "home source=signed gl=${CountryPreference.resolvedGl} ctx=${CountryPreference.contextKey} results=${safeVideos.size}")
                    return@withContext signed.copy(videos = safeVideos)
                }
            }
            if (BuildConfig.DEBUG) AppLog.d("Discovery", "home source=public-explore fallback=signed-unavailable gl=${CountryPreference.resolvedGl} ctx=${CountryPreference.contextKey}")
            return@withContext explore(null).copy(fallback = true)
        }
        val req = homeRequest(next)
        val root = post(req.endpoint, req.body, regional = req.regional)
        val page = parseFeed(root)
        page.copy(videos = page.videos.filterNot(SafeFeedFilter::isBlocked)).also {
            if (BuildConfig.DEBUG) AppLog.d("Discovery", "home source=signed-next gl=${CountryPreference.resolvedGl} ctx=${CountryPreference.contextKey} results=${it.videos.size}")
        }
    }

    suspend fun explore(next: String? = null): FeedPage {
        val gl = CountryPreference.resolvedGl
        return withContext(Dispatchers.IO) {
            if (next != null) {
                val req = homeRequest(next)
                val root = post(req.endpoint, req.body, anonymous = true, regional = req.regional, gl = gl)
                val page = parseFeed(root)
                return@withContext page.copy(videos = PersonalFeed.rankVideos(page.videos.filterNot(SafeFeedFilter::isBlocked)))
            }
            val req = homeRequest(null)
            var primaryError: Exception? = null
            val primary = try {
                val root = post(req.endpoint, req.body, anonymous = true, regional = req.regional, gl = gl)
                val page = parseFeed(root)
                page.copy(videos = PersonalFeed.rankVideos(page.videos.filterNot(SafeFeedFilter::isBlocked)), chips = parseHomeChips(root))
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                primaryError = e
                AppLog.w("MyTube", "explore: public Home failed, trying regional search fallback", e)
                null
            }
            if (primary != null && primary.videos.isNotEmpty()) {
                if (BuildConfig.DEBUG) AppLog.d("Discovery", "explore source=public-home gl=$gl ctx=${CountryPreference.contextKey} results=${primary.videos.size}")
                return@withContext primary
            }
            if (BuildConfig.DEBUG) AppLog.d("Discovery", "explore source=public-home empty/failed=${primaryError != null} gl=$gl ctx=${CountryPreference.contextKey} -> search-mix fallback")
            val fallback = try {
                exploreSearch(null)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                throw primaryError ?: e
            }
            if (fallback.videos.isNotEmpty()) return@withContext fallback

            if (primaryError != null) throw primaryError

            fallback
        }
    }

    suspend fun exploreSearch(next: String? = null): FeedPage {
        val gl = CountryPreference.resolvedGl
        val context = CountryPreference.contextKey
        return withContext(Dispatchers.IO) {
            if (next != null) {
                val decoded = ExploreMix.decodeToken(next)
                if (decoded == null || decoded.context != context) {

                    if (BuildConfig.DEBUG) AppLog.d("Discovery", "explore source=search-mix-next rejected=out-of-context ctx=$context")
                    return@withContext FeedPage(emptyList(), null, searchFallback = true)
                }
                val results = exploreBatch(decoded.cursors.map { it.query to it.token }, gl)
                val ok = results.mapIndexedNotNull { i, r -> r.getOrNull()?.let { i to it } }
                if (ok.isEmpty()) throw results.firstNotNullOf { it.exceptionOrNull() }
                val videos = PersonalFeed.rankVideos(ExploreMix.candidates(ExploreMix.mixPages(ok.map { it.second })))
                val cursors = decoded.cursors.mapIndexedNotNull { i, old ->
                    val result = results[i]
                    if (result.isFailure) old
                    else result.getOrNull()?.next?.let { ExploreMixCursor(old.query, it) }
                }
                val token = if (cursors.isEmpty()) null else ExploreMix.encodeToken(context, cursors)
                if (BuildConfig.DEBUG) AppLog.d(
                    "Discovery",
                    "explore source=search-mix-next gl=$gl ctx=$context topics=${decoded.cursors.joinToString("+") { it.query }} results=${videos.size} next=${token != null} fallback=regional-search",
                )
                return@withContext FeedPage(videos, token, searchFallback = true)
            }
            val round = exploreRound.getAndIncrement()
            val topics = PersonalFeed.homeQueries(gl, round)
            val results = exploreBatch(topics.map { it to null }, gl)
            val ok = results.mapIndexedNotNull { i, r -> r.getOrNull()?.let { i to it } }
            if (ok.isEmpty()) throw results.firstNotNullOf { it.exceptionOrNull() }
            val videos = PersonalFeed.rankVideos(ExploreMix.candidates(ExploreMix.mixPages(ok.map { it.second })))
            val cursors = ok.mapNotNull { (i, page) ->
                page.next?.let { ExploreMixCursor(topics[i], it) }
            }
            val token = if (cursors.isEmpty()) null else ExploreMix.encodeToken(context, cursors)
            if (BuildConfig.DEBUG) AppLog.d(
                "Discovery",
                "explore source=search-mix gl=$gl ctx=$context round=$round topics=${topics.joinToString("+")} results=${videos.size} next=${token != null} fallback=regional-search",
            )
            FeedPage(videos, token, searchFallback = true)
        }
    }

    private suspend fun exploreBatch(items: List<Pair<String, String?>>, gl: String): List<Result<SearchPage>> =
        coroutineScope {
            items.map { (query, continuation) ->
                async {
                    try {
                        val filters = if (continuation == null) SearchFilters(type = SearchType.Videos) else SearchFilters()
                        val req = searchRequest(query, filters, continuation)
                        val root = post(req.endpoint, req.body, anonymous = true, regional = req.regional, gl = gl)
                        Result.success(parseSearch(root))
                    } catch (e: CancellationException) {
                        throw e
                    } catch (e: Exception) {
                        AppLog.w("MyTube", "discovery search-mix topic failed: ${query.substring(0, query.length.coerceAtMost(32))} (${e.javaClass.simpleName})")
                        Result.failure(e)
                    }
                }
            }.awaitAll()
        }

    suspend fun related(videoId: String, gl: String = CountryPreference.resolvedGl): List<VideoItem> {
        val requestGl = CountryPreference.normalizeCode(gl) ?: DEFAULT_GL
        return withContext(Dispatchers.IO) {
            val root = post(
                "next",
                JSONObject().put("videoId", videoId),
                anonymous = true,
                regional = true,
                gl = requestGl,
            )
            val raw = parseRelated(root)
            val filtered = ExploreMix.candidates(raw.filterNot { it.id == videoId }) {
                SafeFeedFilter.isBlocked(it) || Dismissed.hides(it) || FeedFilters.blocksChannel(it)
            }
            val videos = PersonalFeed.rankVideos(filtered)
            if (BuildConfig.DEBUG) AppLog.d("Discovery", "related gl=$requestGl ctx=${CountryPreference.contextKey} results=${videos.size}/${raw.size}")
            videos
        }
    }

    internal fun parseRelated(root: JSONObject): List<VideoItem> {
        val secondary = root.optJSONObject("contents")
            ?.optJSONObject("twoColumnWatchNextResults")
            ?.optJSONObject("secondaryResults")
            ?.optJSONObject("secondaryResults")
        return if (secondary != null) parseFeed(secondary).videos else emptyList()
    }

    suspend fun channelVideos(channelId: String, continuation: String? = null): FeedPage = withContext(Dispatchers.IO) {
        val body = if (continuation != null) JSONObject().put("continuation", continuation)
        else JSONObject().put("browseId", channelId).put("params", CHANNEL_VIDEOS_TAB)
        val root = postAny("browse", body)
        val page = parseFeed(root)
        if (continuation == null) page.copy(chips = parseHomeChips(root)) else page
    }

    private const val CHANNEL_VIDEOS_TAB = "EgZ2aWRlb3PyBgQKAjoA"

    suspend fun channelHome(channelId: String, name: String?, avatar: String?): ChannelHome = withContext(Dispatchers.IO) {
        val root = postAny("browse", JSONObject().put("browseId", channelId))
        val home = parseChannelHome(root, channelId)
        if (!Account.signedIn) return@withContext home
        var subscribed: Boolean? = null
        var bell: Boolean? = null
        root.walk { key, obj ->
            if ((key == "subscribeButtonRenderer" || key == "subscriptionStateEntity") && obj.has("subscribed") && subscribed == null) {
                subscribed = obj.optBoolean("subscribed")
            }
            if (key == "subscriptionNotificationToggleButtonRenderer" && bell == null) bell = parseBell(obj)
        }
        Bells.learn(channelId, subscribed, bell, name, avatar)
        home.copy(subscribed = subscribed)
    }

    suspend fun channelShorts(channelId: String, params: String, continuation: String? = null): FeedPage = withContext(Dispatchers.IO) {
        val body = if (continuation != null) JSONObject().put("continuation", continuation)
        else JSONObject().put("browseId", channelId).put("params", params)
        parseChannelShorts(postAny("browse", body))
    }

    suspend fun channelSearch(channelId: String, query: String, continuation: String? = null): FeedPage = withContext(Dispatchers.IO) {
        val body = if (continuation != null) JSONObject().put("continuation", continuation)
        else JSONObject().put("continuation", channelSearchToken(channelId, query))
        parseFeed(postAny("browse", body))
    }

    internal fun channelSearchToken(channelId: String, query: String): String {
        fun varint(value: Long): ByteArray {
            var v = value
            val out = java.io.ByteArrayOutputStream()
            do {
                var byte = (v and 0x7f).toInt()
                v = v ushr 7
                if (v != 0L) byte = byte or 0x80
                out.write(byte)
            } while (v != 0L)
            return out.toByteArray()
        }
        fun tagged(field: Int, wire: Int, payload: ByteArray) =
            varint((field.toLong() shl 3) or wire.toLong()) + payload
        fun text(field: Int, value: String): ByteArray {
            val bytes = value.toByteArray(Charsets.UTF_8)
            return tagged(field, 2, varint(bytes.size.toLong()) + bytes)
        }
        fun number(field: Int, value: Long) = tagged(field, 0, varint(value))

        fun wrapped(field: Int, inner: ByteArray) = text(field, java.util.Base64.getUrlEncoder().encodeToString(inner))

        val searchTab = text(2, "search") + number(6, 1) + number(7, 1) + number(12, 1) +
            wrapped(15, number(3, 0)) + number(23, 0)
        val inner = text(2, channelId) + wrapped(3, searchTab) + text(11, query) +
            text(35, "browse-feed${channelId}search")
        return java.util.Base64.getUrlEncoder().encodeToString(tagged(80226972, 2, varint(inner.size.toLong()) + inner))
    }

    suspend fun channelPlaylists(channelId: String, params: String, continuation: String? = null): PlaylistPage = withContext(Dispatchers.IO) {
        val body = if (continuation != null) JSONObject().put("continuation", continuation)
        else JSONObject().put("browseId", channelId).put("params", params)
        val root = postAny("browse", body)
        PlaylistPage(parsePlaylists(root), parseFeed(root).next)
    }

    suspend fun subscriptionsFeed(next: String? = null): FeedPage = withContext(Dispatchers.IO) {
        val body = if (next != null) JSONObject().put("continuation", next) else JSONObject().put("browseId", "FEsubscriptions")
        parseSubscriptionsFeed(post("browse", body))
    }
    suspend fun history(next: String? = null) = browse("FEhistory", next)

    suspend fun notifications(next: String? = null): FeedPage = withContext(Dispatchers.IO) {
        val body = if (next != null) JSONObject().put("continuation", next) else JSONObject().put("browseId", "FEnotifications_inbox")
        parseNotifications(post("browse", body))
    }

    suspend fun historyPage(continuation: String? = null): Pair<List<HistoryPlay>, String?> = withContext(Dispatchers.IO) {
        val body = if (continuation != null) JSONObject().put("continuation", continuation) else JSONObject().put("browseId", "FEhistory")
        parseHistoryPage(post("browse", body))
    }

    suspend fun historyPlays(maxPages: Int = 24): List<HistoryPlay> {
        val out = ArrayList<HistoryPlay>()
        var next: String? = null
        var pages = 0
        do {
            val (page, token) = historyPage(next)
            out += page
            next = token
            pages++
        } while (next != null && pages < maxPages)
        return out
    }

    suspend fun historySearch(query: String, next: String? = null): FeedPage = withContext(Dispatchers.IO) {
        val body = if (next != null) JSONObject().put("continuation", next)
        else JSONObject().put("browseId", "FEhistory").put("query", query)
        parseFeed(post("browse", body))
    }

    suspend fun playlist(id: String, next: String? = null): FeedPage = withContext(Dispatchers.IO) {
        val body = if (next != null) JSONObject().put("continuation", next) else JSONObject().put("browseId", "VL$id")
        parseFeed(postAny("browse", body))
    }

    suspend fun channels(): List<ChannelRef> = withContext(Dispatchers.IO) {
        val out = LinkedHashMap<String, ChannelRef>()
        post("browse", JSONObject().put("browseId", "FEchannels")).walk { key, obj ->
            if (key == "channelRenderer" || key == "gridChannelRenderer") {
                val id = obj.optString("channelId").ifBlank { return@walk }
                out.getOrPut(id) {
                    ChannelRef(id, obj.text("title") ?: "", obj.thumbnails()?.lastOrNull()?.let(::absoluteUrl))
                }
            }
        }
        out.values.toList()
    }

    suspend fun search(query: String, filters: SearchFilters, continuation: String? = null): SearchPage = withContext(Dispatchers.IO) {
        val req = searchRequest(query, filters, continuation)
        parseSearch(postAny(req.endpoint, req.body, regional = req.regional))
    }

    internal fun parseSearch(root: JSONObject): SearchPage {
        val hits = ArrayList<SearchHit>()
        val seen = HashSet<String>()
        var next: String? = null
        fun add(hit: SearchHit) { if (seen.add(hit.key)) hits += hit }
        root.walk { key, section ->
            when (key) {
                "continuationItemRenderer" -> section.collectStrings("token").firstOrNull()?.let { next = it }
                "itemSectionRenderer" -> {
                    val contents = section.optJSONArray("contents") ?: return@walk
                    for (i in 0 until contents.length()) {
                        val item = contents.optJSONObject(i) ?: continue
                        item.optJSONObject("videoRenderer")?.let { o ->
                            if (!isMembersOnly(o) && keepLive(o) && !isMovie(o)) parseVideoRenderer(o)?.let { add(SearchHit.Video(it)) }
                        }
                        item.optJSONObject("channelRenderer")?.let { o -> parseChannelHit(o)?.let(::add) }
                        item.optJSONObject("lockupViewModel")?.let { o ->
                            when (o.optString("contentType")) {
                                "LOCKUP_CONTENT_TYPE_VIDEO" -> if (!isMembersOnly(o) && keepLive(o) && !isMovie(o)) parseLockup(o)?.let { add(SearchHit.Video(it)) }
                                "LOCKUP_CONTENT_TYPE_PLAYLIST" -> playlistOf("lockupViewModel", o)?.let { pl ->
                                    val owner = o.optJSONObject("metadata")?.optJSONObject("lockupMetadataViewModel")
                                        ?.optJSONObject("metadata")?.collectStrings("content")
                                        ?.map { it.trim() }?.firstOrNull { it.isNotEmpty() && !it.equals("Playlist", ignoreCase = true) && !it.contains("view full", ignoreCase = true) }
                                    add(SearchHit.Playlist(pl, owner))
                                }
                            }
                        }
                        item.optJSONObject("playlistRenderer")?.let { o -> playlistOf("playlistRenderer", o)?.let { add(SearchHit.Playlist(it, o.text("shortBylineText"))) } }
                    }
                }
            }
        }
        return SearchPage(hits, next)
    }

    private fun parseChannelHit(o: JSONObject): SearchHit.Channel? {
        val id = o.optString("channelId").takeIf { it.startsWith("UC") } ?: return null
        val name = o.text("title")?.trim()?.ifBlank { null } ?: return null
        val texts = listOfNotNull(o.text("subscriberCountText"), o.text("videoCountText"))
        return SearchHit.Channel(
            ChannelRef(id, name, o.thumbnails()?.lastOrNull()?.let(::absoluteUrl)),
            handle = texts.firstOrNull { it.startsWith("@") },
            subscribers = texts.firstOrNull { it.contains("subscriber", ignoreCase = true) }?.let(::parseViews) ?: -1,
        )
    }

    suspend fun playlists(): List<PlaylistRef> = withContext(Dispatchers.IO) {
        parsePlaylists(post("browse", JSONObject().put("browseId", "FEplaylist_aggregation"))).filterNot { it.id == "WL" || it.id == "LL" }
    }

    internal fun parsePlaylists(root: JSONObject): List<PlaylistRef> {
        val out = LinkedHashMap<String, PlaylistRef>()
        root.walk { key, obj -> playlistOf(key, obj)?.let { out.putIfAbsent(it.id, it) } }
        return out.values.toList()
    }

    private fun playlistOf(key: String, obj: JSONObject): PlaylistRef? = when (key) {
        "gridPlaylistRenderer", "playlistRenderer" -> obj.optString("playlistId").ifBlank { null }?.let { id ->
            PlaylistRef(id, obj.text("title") ?: "", obj.thumbnails()?.lastOrNull()?.let(::absoluteUrl), obj.text("videoCountText") ?: obj.text("videoCountShortText"))
        }
        "lockupViewModel" -> if (obj.optString("contentType") != "LOCKUP_CONTENT_TYPE_PLAYLIST") null
        else obj.optString("contentId").ifBlank { null }?.let { id ->
            val meta = obj.optJSONObject("metadata")?.optJSONObject("lockupMetadataViewModel")
            PlaylistRef(
                id = id,
                title = meta?.optJSONObject("title")?.optString("content").orEmpty(),
                thumbnail = obj.firstImageSource(),
                subtitle = obj.collectStrings("text").firstOrNull { it.contains("video", ignoreCase = true) },
            )
        }
        else -> null
    }

    suspend fun videoState(videoId: String): VideoAccountState = withContext(Dispatchers.IO) {
        val next = post("next", JSONObject().put("videoId", videoId))
        val state = parseVideoState(next)
        val owner = next.findObject("videoOwnerRenderer")
        state.channelId?.let { Bells.learn(it, state.subscribed, state.bell, owner?.text("title"), owner?.thumbnails()?.lastOrNull()?.let(::absoluteUrl)) }
        state
    }

    internal fun parseVideoState(next: JSONObject): VideoAccountState {
        var like = LikeStatus.None
        var subscribed: Boolean? = null
        var channelId: String? = null
        var bell: Boolean? = null
        next.walk { key, obj ->
            when (key) {
                "likeStatusEntity" -> like = when (obj.optString("likeStatus")) {
                    "LIKE" -> LikeStatus.Like
                    "DISLIKE" -> LikeStatus.Dislike
                    else -> like
                }
                "subscribeButtonRenderer" -> {
                    if (obj.has("subscribed")) subscribed = obj.optBoolean("subscribed")
                    obj.optString("channelId").ifBlank { null }?.let { channelId = it }
                }
                "subscriptionStateEntity" -> if (obj.has("subscribed")) subscribed = obj.optBoolean("subscribed")
                "subscriptionNotificationToggleButtonRenderer" -> if (bell == null) bell = parseBell(obj)
                "videoOwnerRenderer" -> obj.optJSONObject("navigationEndpoint")?.optJSONObject("browseEndpoint")
                    ?.optString("browseId")?.takeIf { it.startsWith("UC") }?.let { if (channelId == null) channelId = it }
            }
        }
        return VideoAccountState(like, subscribed, channelId, bell)
    }

    internal fun parseBell(toggle: JSONObject): Boolean? {
        val current = toggle.optInt("currentStateId", -1)
        val states = toggle.optJSONArray("states")
        for (i in 0 until (states?.length() ?: 0)) {
            val s = states?.optJSONObject(i) ?: continue
            if (s.optInt("stateId", -2) != current) continue
            when (s.collectStrings("iconType").firstOrNull()) {
                "NOTIFICATIONS_ACTIVE" -> return true
                "NOTIFICATIONS_NONE", "NOTIFICATIONS_OFF" -> return false
            }
        }
        return when (current) {
            2 -> true
            0, 3 -> false
            else -> null
        }
    }

    suspend fun subscriptions(): List<SubscribedChannel>? = withContext(Dispatchers.IO) {
        val out = LinkedHashMap<String, SubscribedChannel>()
        var page: JSONObject? = post("browse", JSONObject().put("browseId", "FEchannels"))
        var pages = 0
        while (page != null) {
            val (channels, next) = parseSubscriptions(page)
            channels.forEach { out.putIfAbsent(it.ref.id, it) }
            if (next == null) break
            if (++pages >= 50) return@withContext null
            page = runCatching { post("browse", JSONObject().put("continuation", next)) }.getOrElse {
                AppLog.w("MyTube", "bells: subscriptions page ${pages + 1} failed (${it.message})")
                return@withContext null
            }
        }
        out.values.toList()
    }

    internal fun parseSubscriptions(root: JSONObject): Pair<List<SubscribedChannel>, String?> {
        val out = LinkedHashMap<String, SubscribedChannel>()
        var next: String? = null
        root.walk { key, obj ->
            when (key) {
                "channelRenderer", "gridChannelRenderer" -> {
                    val id = obj.optString("channelId").ifBlank { return@walk }
                    out.putIfAbsent(id, SubscribedChannel(
                        ChannelRef(id, obj.text("title") ?: "", obj.thumbnails()?.lastOrNull()?.let(::absoluteUrl)),
                        obj.findObject("subscriptionNotificationToggleButtonRenderer")?.let(::parseBell),
                    ))
                }
                "continuationItemRenderer", "continuationItemViewModel" -> obj.collectStrings("token").firstOrNull()?.let { next = it }
            }
        }
        return out.values.toList() to next
    }

    private data class ShortSeed(val id: String, val fromAccount: Boolean)

    suspend fun shorts(token: String? = null): FeedPage = withContext(Dispatchers.IO) {
        if (token != null) {
            val req = shortsSequenceRequest(token)
            val root = sequenceWithAnonymousFallback(req, preferSignedIn = signedInNow())
            return@withContext parseShorts(root)
        }
        val seed = shortsSeed() ?: throw IOException("YouTube didn't offer any Shorts right now.")
        val req = shortsSequenceRequest(reelSequenceParams(seed.id))
        val root = sequenceWithAnonymousFallback(req, preferSignedIn = seed.fromAccount && signedInNow())
        val page = parseShorts(root)
        if (page.videos.isEmpty()) throw IOException("YouTube didn't offer any Shorts right now.")
        page.copy(videos = listOf(shortItem(seed.id, null)) + page.videos.filter { it.id != seed.id })
    }

    private fun sequenceWithAnonymousFallback(req: InnerTubeRequest, preferSignedIn: Boolean): JSONObject {
        if (preferSignedIn) {
            val signed = try {
                post(req.endpoint, req.body, regional = req.regional)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                AppLog.w("MyTube", "shorts: signed-in sequence failed, retrying anonymously", e)
                null
            }
            if (signed != null) {
                val page = parseShorts(signed)
                if (page.videos.isNotEmpty() || page.next != null) return signed
                AppLog.w("MyTube", "shorts: signed-in sequence was empty, retrying anonymously")
            }
        }
        return post(req.endpoint, req.body, anonymous = true, regional = req.regional)
    }

    private fun shortsSeed(): ShortSeed? {
        if (signedInNow()) {
            val req = shortsSeedHomeRequest()
            val homeSeed = try {
                reelIds(post(req.endpoint, req.body, regional = req.regional)).firstOrNull()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                AppLog.w("MyTube", "shorts: signed-in seed failed, using public seed", e)
                null
            }
            if (homeSeed != null) return ShortSeed(homeSeed, fromAccount = true)
        }

        val req = shortsSeedSearchRequest(PersonalFeed.shortsSeedQuery())
        val root = post(req.endpoint, req.body, anonymous = true, regional = req.regional)
        return reelIds(root).take(10).randomOrNull()?.let { ShortSeed(it, fromAccount = false) }
    }

    private fun reelIds(root: JSONObject): List<String> {
        val ids = LinkedHashSet<String>()
        root.walk { key, obj -> if (key == "reelWatchEndpoint") obj.optString("videoId").takeIf { it.length == 11 }?.let(ids::add) }
        return ids.toList()
    }

    internal fun reelSequenceParams(shortId: String): String {
        val id = shortId.toByteArray()
        val bytes = byteArrayOf(0x0A, id.size.toByte()) + id + byteArrayOf(0x2A, 0x02, 0x18, 0x05, 0x50, 25)
        return java.util.Base64.getEncoder().encodeToString(bytes)
    }

    internal fun parseShorts(root: JSONObject): FeedPage {
        val videos = LinkedHashMap<String, VideoItem>()
        val entries = root.optJSONArray("entries")
        for (i in 0 until (entries?.length() ?: 0)) {
            val reel = entries?.optJSONObject(i)?.optJSONObject("command")?.optJSONObject("reelWatchEndpoint") ?: continue
            val id = reel.optString("videoId").takeIf { it.length == 11 } ?: continue
            val frame = reel.optJSONObject("thumbnail")?.collectStrings("url")?.firstOrNull()
            videos.putIfAbsent(id, shortItem(id, frame))
        }
        val next = root.optJSONObject("continuationEndpoint")?.optJSONObject("continuationCommand")?.optString("token")?.ifBlank { null }
        return FeedPage(videos.values.toList(), next)
    }

    private fun shortItem(id: String, frame: String?) = VideoItem(
        id = id, title = "", channel = "", channelUrl = null,
        thumbnail = frame ?: "https://i.ytimg.com/vi/$id/oar2.jpg",
        avatar = null, durationSec = 0, views = 0, uploaded = null,
    )

    suspend fun setLike(videoId: String, status: LikeStatus) = withContext(Dispatchers.IO) {
        val endpoint = when (status) {
            LikeStatus.Like -> "like/like"
            LikeStatus.Dislike -> "like/dislike"
            LikeStatus.None -> "like/removelike"
        }
        post(endpoint, JSONObject().put("target", JSONObject().put("videoId", videoId)))
        Unit
    }

    suspend fun setSubscribed(channelId: String, subscribed: Boolean) = withContext(Dispatchers.IO) {
        post(
            if (subscribed) "subscription/subscribe" else "subscription/unsubscribe",
            JSONObject().put("channelIds", JSONArray().put(channelId)),
        )
        Unit
    }

    suspend fun setBell(channelId: String, all: Boolean) = withContext(Dispatchers.IO) {
        post("notification/modify_channel_preference", JSONObject().put("params", bellParams(channelId, if (all) BELL_ALL else BELL_PERSONALIZED)))
        Unit
    }

    private const val BELL_PERSONALIZED = 1
    private const val BELL_ALL = 2

    internal fun bellParams(channelId: String, preference: Int): String {
        val id = channelId.toByteArray()
        val bytes = byteArrayOf(0x0A, id.size.toByte()) + id +
            byteArrayOf(0x12, 0x02, 0x08, preference.toByte(), 0x18, 0x00, 0x20, 0x04)
        return java.net.URLEncoder.encode(java.util.Base64.getEncoder().encodeToString(bytes), "UTF-8")
    }

    suspend fun setInWatchLater(videoId: String, add: Boolean) = setInPlaylist("WL", videoId, add)

    suspend fun setInPlaylist(playlistId: String, videoId: String, add: Boolean) = withContext(Dispatchers.IO) {
        val action = if (add) JSONObject().put("action", "ACTION_ADD_VIDEO").put("addedVideoId", videoId)
        else JSONObject().put("action", "ACTION_REMOVE_VIDEO_BY_VIDEO_ID").put("removedVideoId", videoId)
        post("browse/edit_playlist", JSONObject().put("playlistId", playlistId).put("actions", JSONArray().put(action)))
        Unit
    }

    suspend fun saveChoices(videoId: String): List<PlaylistChoice> = withContext(Dispatchers.IO) {
        val answer = post(
            "playlist/get_add_to_playlist",
            JSONObject().put("videoIds", JSONArray().put(videoId)).put("excludeWatchLater", false),
        )
        parseSaveChoices(answer).ifEmpty {
            AppLog.w("MyTube", "playlists: no choices in the Save dialog's answer, using the Library's list")
            playlists().map { PlaylistChoice(it.id, it.title, contains = null, privacy = null) }
        }
    }

    suspend fun createPlaylist(title: String, privacy: String, videoId: String): String = withContext(Dispatchers.IO) {
        val answer = post(
            "playlist/create",
            JSONObject().put("title", title).put("privacyStatus", privacy).put("videoIds", JSONArray().put(videoId)),
        )
        answer.optString("playlistId").ifBlank { throw IOException("YouTube didn't create the playlist") }
    }

    class WatchSession(val videoId: String, val watchtimeUrl: String, val cpn: String)

    fun startWatch(videoId: String): WatchSession? {
        if (GuestMode.active) return null
        val cpn = (1..16).map { CPN_ALPHABET[Random.nextInt(CPN_ALPHABET.length)] }.joinToString("")
        val body = JSONObject()
            .put("videoId", videoId)
            .put("cpn", cpn)
            .put("playbackContext", JSONObject().put("contentPlaybackContext", JSONObject()
                .put("html5Preference", "HTML5_PREF_WANTS").put("cpn", cpn)))
        val tracking = post("player", body).optJSONObject("playbackTracking")
        if (tracking == null) {
            AppLog.w("MyTube", "watch start for $videoId: player answer had no playbackTracking")
            return null
        }
        tracking.optJSONObject("videostatsPlaybackUrl")?.optString("baseUrl")?.ifBlank { null }?.let { base ->
            ping(base, "ver=2&cpn=$cpn")
        }
        val watchtime = tracking.optJSONObject("videostatsWatchtimeUrl")?.optString("baseUrl")?.ifBlank { null } ?: return null
        return WatchSession(videoId, watchtime, cpn)
    }

    fun pingWatchtime(session: WatchSession, positionSec: Double, starts: List<Double>, ends: List<Double>, playing: Boolean, elapsedSec: Double, final: Boolean) {
        if (GuestMode.active) return
        fun f(x: Double) = String.format(java.util.Locale.US, "%.3f", x)
        val rt = f(elapsedSec)
        val query = buildString {
            append("ver=2&cpn=").append(session.cpn)
            append("&cmt=").append(f(positionSec))
            append("&st=").append(starts.joinToString(",") { f(it) })
            append("&et=").append(ends.joinToString(",") { f(it) })
            append("&state=").append(if (playing) "playing" else "paused")
            append("&rt=").append(rt).append("&rtn=").append(rt).append("&rti=").append(elapsedSec.toInt())
            append("&lact=").append(Random.nextInt(800, 4000))
            append("&volume=100&muted=0&fs=0&hl=en_US&cr=US&c=WEB&cver=").append(Account.clientVersion())
            if (final) append("&final=1")
        }
        ping(session.watchtimeUrl, query)
    }

    private fun ping(base: String, query: String) {
        val auth = Account.authorization()
        val request = Request.Builder().url(base + (if ('?' in base) "&" else "?") + query)
            .header("User-Agent", Net.USER_AGENT)
            .header("Cookie", Account.cookieHeader())
            .apply { if (auth != null) header("Authorization", auth) }
            .header("Origin", Account.ORIGIN)
            .header("X-Origin", Account.ORIGIN)
            .header("Referer", Account.ORIGIN + "/")
            .header("X-Goog-AuthUser", "0")
            .header("X-Youtube-Client-Name", "1")
            .header("X-Youtube-Client-Version", Account.clientVersion())
            .apply { Account.visitorData()?.let { header("X-Goog-Visitor-Id", it) } }
            .build()
        Net.client.newCall(request).execute().use { r ->
            Account.absorbSetCookies(r.headers("Set-Cookie"))
            if (!r.isSuccessful) throw IOException("stats ping ${r.code}")
        }
    }

    private const val CPN_ALPHABET = "abcdefghijklmnopqrstuvwxyzABCDEFGHIJKLMNOPQRSTUVWXYZ0123456789-_"

    internal fun parseHistoryPage(root: JSONObject): Pair<List<HistoryPlay>, String?> {
        val out = ArrayList<HistoryPlay>()
        var next: String? = null
        root.walk { key, obj ->
            when (key) {
                "videoRenderer", "gridVideoRenderer", "compactVideoRenderer", "playlistVideoRenderer" ->
                    if (!isMembersOnly(obj) && keepLive(obj) && !isMovie(obj)) {
                        parseVideoRenderer(obj)?.let { out += HistoryPlay(it, watchedPercent(obj)) }
                    }
                "lockupViewModel" -> if (obj.optString("contentType") == "LOCKUP_CONTENT_TYPE_VIDEO" && !isMembersOnly(obj) && keepLive(obj) && !isMovie(obj)) {
                    parseLockup(obj)?.let { out += HistoryPlay(it, watchedPercent(obj)) }
                }
                "continuationItemRenderer", "continuationItemViewModel" ->
                    obj.collectStrings("token").firstOrNull()?.let { next = it }
            }
        }
        return out to next
    }

    private fun watchedPercent(o: JSONObject): Int? {
        var found: Int? = null
        o.walk { key, obj ->
            if (key == "thumbnailOverlayResumePlaybackRenderer") {
                obj.optInt("percentDurationWatched", -1).takeIf { it in 1..100 }?.let { found = it }
            }
        }
        return found
    }

    internal fun parseNotifications(root: JSONObject): FeedPage {
        val videos = LinkedHashMap<String, VideoItem>()
        var next: String? = null
        root.walk { key, obj ->
            when (key) {
                "notificationRenderer" -> parseNotification(obj)?.let { videos.putIfAbsent(it.id, it) }
                "continuationItemRenderer", "continuationItemViewModel" ->
                    if (next == null) obj.collectStrings("token").firstOrNull()?.let { next = it }
            }
        }
        if (next == null) next = root.collectStrings("ctoken").firstOrNull()
        return FeedPage(videos.values.toList(), next)
    }

    private val SHORT_URL = Regex("/shorts/([A-Za-z0-9_-]{11})")
    private val SHORT_WORD = Regex("\\bshorts?\\b", RegexOption.IGNORE_CASE)
    private val REPLY_WORD = Regex("\\brepl(?:ied|y)\\b", RegexOption.IGNORE_CASE)

    private fun parseNotification(o: JSONObject): VideoItem? {
        val message = (o.text("shortMessage") ?: o.text("longMessage") ?: return null).replace("\u00AD", "").trim()
        val urls = o.collectStrings("url")
        val videoId = (o.optJSONObject("navigationEndpoint")?.optJSONObject("watchEndpoint")?.optString("videoId")
            ?: o.findObject("watchEndpoint")?.optString("videoId")
            ?: o.findObject("reelWatchEndpoint")?.optString("videoId")
            ?: urls.firstNotNullOfOrNull { SHORT_URL.find(it)?.groupValues?.get(1) }
            ?: urls.firstOrNull { it.contains("watch?v=") }?.substringAfter("watch?v=")?.take(11))
            ?.takeIf { VideoIdOk.matches(it) }
        val notificationId = o.optString("notificationId").ifBlank { message.hashCode().toString() }
        val id = videoId ?: "n:$notificationId"
        val colon = message.indexOf(": ")
        val before = if (colon > 0) message.substring(0, colon).trim() else ""
        val title = if (colon > 0) message.substring(colon + 2).trim().ifBlank { message } else message
        val channel = notificationChannel(o) ?: before
        val videoThumb = o.optJSONObject("videoThumbnail")?.thumbnails()?.lastOrNull()?.let(::absoluteUrl)
            ?: o.optJSONObject("thumbnail")?.thumbnails()?.lastOrNull()?.let(::absoluteUrl)
            ?: videoId?.let { "https://i.ytimg.com/vi/$it/hqdefault.jpg" }
        val logo = listOf("thumbnail", "authorThumbnail", "channelThumbnail").firstNotNullOfOrNull { key ->
            o.optJSONObject(key)?.thumbnails()?.lastOrNull()?.let(::absoluteUrl)
        }
        val head = if (colon > 0) before else message
        val short = videoId != null && (
            o.findObject("reelWatchEndpoint") != null ||
                urls.any { it.contains("/shorts/") } ||
                SHORT_WORD.containsMatchIn(head)
            )
        val openComments = message.contains("comment", ignoreCase = true) ||
            message.contains("mentioned you", ignoreCase = true) ||
            REPLY_WORD.containsMatchIn(message)
        return VideoItem(
            id = id, title = title, channel = channel, channelUrl = notificationChannelUrl(o),
            thumbnail = videoThumb, avatar = logo, durationSec = 0, views = -1,
            uploaded = o.text("sentTimeText") ?: o.text("publishedTimeText"),
            short = short, openComments = openComments,
        )
    }

    private val VideoIdOk = Regex("[A-Za-z0-9_-]{11}")

    private fun notificationChannelUrl(o: JSONObject): String? {
        var url: String? = null
        o.forEachObject { obj ->
            if (url == null) {
                val id = obj.optString("browseId")
                val canonical = obj.optString("canonicalBaseUrl")
                url = when {
                    id.startsWith("UC") -> "https://www.youtube.com/channel/$id"
                    canonical.startsWith("/") && canonical.length > 1 -> "https://www.youtube.com$canonical"
                    else -> null
                }
            }
        }
        return url
    }

    private fun notificationChannel(o: JSONObject): String? {
        val items = o.optJSONObject("contextualMenu")?.optJSONObject("menuRenderer")?.optJSONArray("items") ?: return null
        for (i in 0 until items.length()) {
            val runs = items.optJSONObject(i)?.optJSONObject("menuServiceItemRenderer")
                ?.optJSONObject("text")?.optJSONArray("runs") ?: continue
            for (j in 1 until runs.length()) {
                runs.optJSONObject(j)?.optString("text")?.trim()?.ifBlank { null }?.let { return it }
            }
        }
        return null
    }

    internal fun parseFeed(root: JSONObject): FeedPage {
        val videos = LinkedHashMap<String, VideoItem>()
        var next: String? = null
        root.walk { key, obj ->
            when (key) {

                "videoRenderer", "gridVideoRenderer", "compactVideoRenderer", "playlistVideoRenderer" ->
                    if (!isMembersOnly(obj) && keepLive(obj) && !isMovie(obj)) parseVideoRenderer(obj)?.let { videos.putIfAbsent(it.id, it) }
                "lockupViewModel" -> if (obj.optString("contentType") == "LOCKUP_CONTENT_TYPE_VIDEO" && !isMembersOnly(obj) && keepLive(obj) && !isMovie(obj)) {
                    parseLockup(obj)?.let { videos.putIfAbsent(it.id, it) }
                }

                "continuationItemRenderer", "continuationItemViewModel" ->
                    obj.collectStrings("token").firstOrNull()?.let { next = it }
            }
        }
        return FeedPage(videos.values.toList(), next)
    }

    internal fun parseSubscriptionsFeed(root: JSONObject): FeedPage {
        root.walk { key, shelf ->
            if (key != "richShelfRenderer" && key != "shelfRenderer") return@walk
            val title = shelf.text("title") ?: shelf.optJSONObject("header")?.collectStrings("content")?.firstOrNull()

            if (title?.trim().equals(MOST_RELEVANT, ignoreCase = true)) shelf.keys().asSequence().toList().forEach(shelf::remove)
        }
        val page = parseFeed(root)

        val shorts = LinkedHashMap<String, VideoItem>()
        root.walk { key, obj -> if (key == "shortsLockupViewModel" || key == "reelItemRenderer") parseShortLockup(obj)?.let { shorts.putIfAbsent(it.id, it) } }
        var last = 0L
        val ages = page.videos.associate { v -> v.id to (NewVideos.ageMs(v.uploaded) ?: last).also { last = it } }
        return page.copy(videos = page.videos.sortedBy { ages[it.id] }, shorts = shorts.values.toList())
    }

    private const val MOST_RELEVANT = "Most relevant"

    internal fun parseHomeChips(root: JSONObject): List<FeedChip> {
        val out = mutableListOf<FeedChip>()
        fun add(title: String?, selected: Boolean, token: String?) {
            val name = title?.trim()?.ifBlank { null } ?: return
            if (SKIPPED_CHIPS.any { it.equals(name, ignoreCase = true) }) return
            if (out.any { it.title == name }) return
            when {
                selected -> out += FeedChip(name, null)
                token != null -> out += FeedChip(name, token)
            }
        }
        fun tokenOf(command: JSONObject?) = command?.optJSONObject("continuationCommand")?.optString("token")?.ifBlank { null }
        val bar = root.findObject("feedFilterChipBarRenderer")
        if (bar != null) {
            bar.walk { key, chip ->
                if (key == "chipCloudChipRenderer") add(chip.text("text"), chip.optBoolean("isSelected"), tokenOf(chip.optJSONObject("navigationEndpoint")))
            }
            return out
        }
        val grid = root.findObject("richGridRenderer")?.optJSONObject("header")?.optJSONObject("chipBarViewModel") ?: return out
        grid.walk { key, chip ->
            if (key != "chipViewModel" || chip.optString("displayType").endsWith("DROP_DOWN")) return@walk
            add(chip.optString("text"), chip.optBoolean("selected"), tokenOf(chip.optJSONObject("tapCommand")?.optJSONObject("innertubeCommand")))
        }
        return out
    }

    private val SKIPPED_CHIPS get() = if (LiveSetting.show) listOf("Your custom feed") else listOf("Your custom feed", "Live")

    internal fun parseChannelHome(root: JSONObject, channelId: String): ChannelHome {
        val tabs = LinkedHashMap<ChannelTab, String>()
        var homeContent: JSONObject? = null
        val list = root.optJSONObject("contents")?.optJSONObject("twoColumnBrowseResultsRenderer")?.optJSONArray("tabs")
        for (i in 0 until (list?.length() ?: 0)) {
            val tab = list?.optJSONObject(i)?.optJSONObject("tabRenderer") ?: continue
            val kind = ChannelTab.entries.firstOrNull { it.title.equals(tab.optString("title"), ignoreCase = true) } ?: continue
            val params = tab.optJSONObject("endpoint")?.optJSONObject("browseEndpoint")?.optString("params")?.ifBlank { null } ?: continue
            tabs.putIfAbsent(kind, params)
            if (kind == ChannelTab.Home) homeContent = tab.optJSONObject("content")
        }
        var featured: VideoItem? = null
        val shelves = mutableListOf<ChannelShelf>()
        homeContent?.walk { key, obj ->
            when (key) {
                "channelVideoPlayerRenderer" -> if (featured == null) featured = parseFeatured(obj)
                "shelfRenderer", "reelShelfRenderer" -> parseShelf(obj, key == "reelShelfRenderer", channelId, tabs.keys)?.let(shelves::add)
            }
        }
        return ChannelHome(tabs, featured, shelves)
    }

    private fun parseFeatured(o: JSONObject): VideoItem? {
        val id = o.optString("videoId").takeIf { it.length == 11 } ?: return null
        return VideoItem(
            id = id,
            title = o.text("title") ?: return null,
            channel = "", channelUrl = null,
            thumbnail = "https://i.ytimg.com/vi/$id/hqdefault.jpg",
            avatar = null, durationSec = 0,
            views = parseViews(o.text("viewCountText")),
            uploaded = o.text("publishedTimeText"),
        )
    }

    private fun parseShelf(o: JSONObject, reel: Boolean, channelId: String, tabs: Set<ChannelTab>): ChannelShelf? {
        val title = o.text("title")?.trim()?.ifBlank { null } ?: return null
        val videos = LinkedHashMap<String, VideoItem>()
        val shorts = LinkedHashMap<String, VideoItem>()
        val playlists = LinkedHashMap<String, PlaylistRef>()
        val channels = LinkedHashMap<String, ChannelRef>()
        (o.optJSONObject("content") ?: o).walk { key, obj ->
            when (key) {
                "videoRenderer", "gridVideoRenderer" ->
                    if (!isMembersOnly(obj) && keepLive(obj) && !isMovie(obj)) parseVideoRenderer(obj)?.let { videos.putIfAbsent(it.id, it) }
                "lockupViewModel" -> when (obj.optString("contentType")) {
                    "LOCKUP_CONTENT_TYPE_VIDEO" -> if (!isMembersOnly(obj) && keepLive(obj) && !isMovie(obj)) parseLockup(obj)?.let { videos.putIfAbsent(it.id, it) }
                    else -> playlistOf(key, obj)?.let { playlists.putIfAbsent(it.id, it) }
                }
                "shortsLockupViewModel", "reelItemRenderer" -> parseShortLockup(obj)?.let { shorts.putIfAbsent(it.id, it) }
                "gridPlaylistRenderer", "playlistRenderer" -> playlistOf(key, obj)?.let { playlists.putIfAbsent(it.id, it) }
                "gridChannelRenderer", "channelRenderer" -> obj.optString("channelId").takeIf { it.startsWith("UC") }?.let { id ->
                    channels.putIfAbsent(id, ChannelRef(id, obj.text("title") ?: "", obj.thumbnails()?.lastOrNull()?.let(::absoluteUrl)))
                }
            }
        }
        if (videos.isEmpty() && shorts.isEmpty() && playlists.isEmpty() && channels.isEmpty()) return null
        val browse = o.optJSONObject("endpoint")?.optJSONObject("browseEndpoint")
        val target = browse?.optString("browseId").orEmpty()
        val link = when {
            target.startsWith("VL") -> ShelfLink.Playlist(PlaylistRef(target.removePrefix("VL"), title, videos.values.firstOrNull()?.thumbnail, null))
            target == channelId -> tabOfParams(browse?.optString("params"))?.takeIf { it in tabs }?.let { ShelfLink.Tab(it) }
            reel && ChannelTab.Shorts in tabs -> ShelfLink.Tab(ChannelTab.Shorts)
            else -> null
        }
        return ChannelShelf(title, videos.values.toList(), shorts.values.toList(), playlists.values.toList(), channels.values.toList(), link)
    }

    internal fun tabOfParams(params: String?): ChannelTab? {
        val raw = params?.let { java.net.URLDecoder.decode(it, "UTF-8") }?.ifBlank { null } ?: return null
        val bytes = runCatching { java.util.Base64.getDecoder().decode(raw.replace('-', '+').replace('_', '/').trimEnd('=').let { it + "=".repeat((4 - it.length % 4) % 4) }) }
            .getOrNull() ?: return null
        if (bytes.size < 2 || bytes[0] != 0x12.toByte() || bytes[1] + 2 > bytes.size) return null
        return when (String(bytes, 2, bytes[1].toInt())) {
            "videos" -> ChannelTab.Videos
            "shorts" -> ChannelTab.Shorts
            "playlists" -> ChannelTab.Playlists
            "featured" -> ChannelTab.Home
            else -> null
        }
    }

    internal fun parseChannelShorts(root: JSONObject): FeedPage {
        val shorts = LinkedHashMap<String, VideoItem>()
        root.walk { key, obj -> if (key == "shortsLockupViewModel" || key == "reelItemRenderer") parseShortLockup(obj)?.let { shorts.putIfAbsent(it.id, it) } }
        return FeedPage(shorts.values.toList(), parseFeed(root).next)
    }

    private fun parseShortLockup(o: JSONObject): VideoItem? {
        val reel = o.optJSONObject("onTap")?.optJSONObject("innertubeCommand")?.optJSONObject("reelWatchEndpoint")
        val id = (reel?.optString("videoId") ?: o.optString("videoId")).takeIf { it.length == 11 } ?: return null
        val meta = o.optJSONObject("overlayMetadata")
        val title = meta?.optJSONObject("primaryText")?.optString("content")?.ifBlank { null } ?: o.text("headline") ?: return null
        val views = meta?.optJSONObject("secondaryText")?.optString("content")?.ifBlank { null } ?: o.text("viewCountText")
        val frame = (o.optJSONObject("thumbnailViewModel") ?: o.optJSONObject("thumbnail"))?.collectStrings("url")?.firstOrNull()
        return VideoItem(
            id = id, title = title, channel = "", channelUrl = null,
            thumbnail = frame?.let(::absoluteUrl) ?: "https://i.ytimg.com/vi/$id/oar2.jpg",
            avatar = null, durationSec = 0, views = parseViews(views), uploaded = null,
        )
    }

    internal fun keepLive(o: JSONObject): Boolean = LiveSetting.show || !isLive(o)

    internal fun isUpcoming(o: JSONObject): Boolean =
        o.has("upcomingEventData") || o.collectStrings("style").any { it == "UPCOMING" } ||
            o.optJSONObject("contentImage")?.collectStrings("text")?.any { it.equals("UPCOMING", ignoreCase = true) } == true

    internal fun isLive(o: JSONObject): Boolean {
        if (o.has("upcomingEventData")) return true
        if (o.collectStrings("style").any { it == "BADGE_STYLE_TYPE_LIVE_NOW" || it == "LIVE" || it == "UPCOMING" }) return true
        val image = o.optJSONObject("contentImage") ?: return false
        return image.collectStrings("badgeStyle").any { it == "THUMBNAIL_OVERLAY_BADGE_STYLE_LIVE" } ||
            image.collectStrings("text").any { it.equals("UPCOMING", ignoreCase = true) }
    }

    internal fun isMembersOnly(o: JSONObject): Boolean =
        o.collectStrings("badgeStyle").any { it.contains("MEMBERS_ONLY") } ||
            o.collectStrings("style").any { it == "BADGE_STYLE_TYPE_MEMBERS_ONLY" }

    internal fun isMovie(o: JSONObject): Boolean {
        if (o.collectStrings("style").any { it == "BADGE_STYLE_TYPE_YPC" || it == "BADGE_STYLE_TYPE_MEDIA" }) return true
        var movie = false
        o.walk { key, badge ->
            if (key != "badgeViewModel") return@walk
            val text = badge.optString("badgeText")
            if (CONTENT_RATING.matches(text) ||
                (badge.optString("badgeStyle") == "BADGE_COMMERCE" && !text.equals("Fundraiser", ignoreCase = true))
            ) movie = true
        }
        return movie
    }

    private val COUNT_PART = Regex("^(?:[\\d.,]+\\s*[KMB]?|No)\\s+(?:views?|watching|waiting)\\b", RegexOption.IGNORE_CASE)
    private val BARE_COUNT = Regex("^[\\d.,]+\\s*[KMB]$", RegexOption.IGNORE_CASE)

    private val CONTENT_RATING = Regex("^(G|PG|PG-13|R|NC-17|NR|TV-(Y|Y7|G|PG|14|MA))$")

    private fun parseVideoRenderer(o: JSONObject): VideoItem? {
        val id = o.optString("videoId").ifBlank { return null }
        val live = isLive(o)
        val upcoming = live && isUpcoming(o)
        val byline = o.optJSONObject("ownerText") ?: o.optJSONObject("shortBylineText") ?: o.optJSONObject("longBylineText")
        val channelRun = byline?.optJSONArray("runs")?.optJSONObject(0)
        val channelId = channelRun?.optJSONObject("navigationEndpoint")?.optJSONObject("browseEndpoint")?.optString("browseId")
        val duration = o.text("lengthText")
            ?: o.optString("lengthSeconds").toLongOrNull()?.let { formatDuration(it * 1000) }
            ?: o.optJSONArray("thumbnailOverlays")?.let { arr ->
                (0 until arr.length()).firstNotNullOfOrNull { arr.optJSONObject(it)?.optJSONObject("thumbnailOverlayTimeStatusRenderer")?.let { r -> r.text("text") } }
            }

        val infoRuns = o.optJSONObject("videoInfo")?.optJSONArray("runs")?.let { runs ->
            (0 until runs.length()).map { runs.optJSONObject(it).optString("text") }.filter { it.isNotBlank() && it.trim() != "•" }
        }.orEmpty()
        val avatar = o.optJSONObject("channelThumbnailSupportedRenderers")
            ?.optJSONObject("channelThumbnailWithLinkRenderer")?.thumbnails()?.lastOrNull()
            ?: o.optJSONObject("channelThumbnail")?.thumbnails()?.lastOrNull()
        return VideoItem(
            id = id,
            title = o.text("title") ?: return null,
            channel = channelRun?.optString("text").orEmpty(),
            channelUrl = channelId?.takeIf { it.startsWith("UC") }?.let { "https://www.youtube.com/channel/$it" },
            thumbnail = "https://i.ytimg.com/vi/$id/hqdefault.jpg",
            avatar = avatar?.let(::absoluteUrl),
            durationSec = if (live) 0 else parseDuration(duration),
            views = parseViews(o.text("viewCountText") ?: o.text("shortViewCountText") ?: infoRuns.firstOrNull { it.contains("view") || it.contains("watching") || it.contains("waiting") }),
            uploaded = if (live) null else o.text("publishedTimeText") ?: infoRuns.firstOrNull { it.contains("ago") },
            feedback = feedbackOf(o),
            live = live && !upcoming,
            upcoming = upcoming,
            startsAt = o.optJSONObject("upcomingEventData")?.optString("startTime")?.toLongOrNull() ?: 0L,
            ai = isAiLabeled(o),
        )
    }

    private fun parseLockup(o: JSONObject): VideoItem? {
        val id = o.optString("contentId").ifBlank { return null }
        val meta = o.optJSONObject("metadata")?.optJSONObject("lockupMetadataViewModel") ?: return null
        val title = meta.optJSONObject("title")?.optString("content")?.ifBlank { null } ?: return null

        val parts = mutableListOf<String>()
        var a11yCount: String? = null
        meta.optJSONObject("metadata")?.optJSONObject("contentMetadataViewModel")?.optJSONArray("metadataRows")?.let { rows ->
            for (r in 0 until rows.length()) {
                val ps = rows.optJSONObject(r)?.optJSONArray("metadataParts") ?: continue
                for (p in 0 until ps.length()) {
                    val part = ps.optJSONObject(p) ?: continue
                    val raw = part.optJSONObject("text")?.optString("content").orEmpty()
                    val a11y = part.optString("accessibilityLabel")
                    val hasPlayIcon = part.optJSONObject("leadingIcon")?.optString("name") == "PLAY_ARROW_OUTLINED"
                    if (a11yCount == null && (hasPlayIcon || a11y.contains("view", ignoreCase = true) || a11y.contains("watching", ignoreCase = true) || a11y.contains("waiting", ignoreCase = true))) {
                        a11yCount = a11y.ifBlank { raw }
                    }
                    raw.split("•", "·").map { it.trim() }.filter { it.isNotEmpty() }.forEach(parts::add)
                }
            }
        }
        val avatar = meta.optJSONObject("image")?.collectStrings("url")?.firstOrNull()
        val duration = o.optJSONObject("contentImage")?.collectStrings("text")?.firstOrNull { DURATION.matches(it) }
        val live = isLive(o)
        val upcoming = live && isUpcoming(o)

        fun isCount(p: String) = COUNT_PART.containsMatchIn(p.trim()) || BARE_COUNT.matches(p.trim())
        fun isAge(p: String) = p.contains("ago", ignoreCase = true) || p.equals("just now", ignoreCase = true)
        val countText = parts.firstOrNull { isCount(it) } ?: a11yCount
        return VideoItem(
            id = id,
            title = title,
            channel = parts.firstOrNull { !isCount(it) && !isAge(it) && !it.startsWith("Scheduled for") && !it.startsWith("Premieres") }.orEmpty(),
            channelUrl = o.collectStrings("browseId").firstOrNull { it.startsWith("UC") }?.let { "https://www.youtube.com/channel/$it" },
            thumbnail = "https://i.ytimg.com/vi/$id/hqdefault.jpg",
            avatar = avatar?.let(::absoluteUrl),
            durationSec = if (live) 0 else parseDuration(duration),
            views = parseViews(countText),
            uploaded = if (live) null else parts.firstOrNull { isAge(it) },
            feedback = feedbackOf(o),
            live = live && !upcoming,
            upcoming = upcoming,
            ai = isAiLabeled(o),
        )
    }

    internal fun isAiLabeled(o: JSONObject): Boolean {
        var found = false
        o.walk { key, item ->
            if (found) return@walk
            if (key in AI_BADGE_KEYS) {
                val s = item.toString().lowercase(java.util.Locale.US)
                if (AI_MARKERS.any { s.contains(it) }) found = true
            }
        }
        return found
    }

    private val AI_BADGE_KEYS = setOf(
        "metadataBadgeRenderer", "thumbnailOverlayBadgeRenderer", "badgeRenderer",
        "thumbnailBadgeViewModel", "badgeViewModel", "metadataBadgeViewModel", "standaloneBadgeViewModel",
    )

    private val AI_MARKERS = listOf(
        "altered or synthetic", "ai-generated", "ai generated", "made with ai", "synthetic media", "generative ai",
        "\"label\":\"ai\"", "\"text\":\"ai\"", "\"content\":\"ai\"",
    )

    internal fun feedbackOf(o: JSONObject): CardFeedback? {
        var notInterested: String? = null
        var dontRecommend: String? = null
        o.walk { key, item ->
            val label: String?
            val icon: String?
            val endpoint: JSONObject?
            when (key) {
                "listItemViewModel" -> {
                    label = item.optJSONObject("title")?.optString("content")
                    icon = item.optJSONObject("leadingImage")?.collectStrings("imageName")?.firstOrNull()
                    endpoint = item.optJSONObject("rendererContext")?.optJSONObject("commandContext")?.optJSONObject("onTap")
                        ?.optJSONObject("innertubeCommand")?.optJSONObject("feedbackEndpoint")
                }
                "menuServiceItemRenderer" -> {
                    label = item.text("text")
                    icon = item.optJSONObject("icon")?.optString("iconType")
                    endpoint = item.optJSONObject("serviceEndpoint")?.optJSONObject("feedbackEndpoint")
                }
                else -> return@walk
            }
            val token = endpoint?.optString("feedbackToken")?.ifBlank { null } ?: return@walk
            val words = label.orEmpty().replace('\u2019', '\'')
            when {
                icon == "NOT_INTERESTED" || words.equals("Not interested", ignoreCase = true) -> if (notInterested == null) notInterested = token
                icon == "REMOVE" || words.startsWith("Don't recommend", ignoreCase = true) -> if (dontRecommend == null) dontRecommend = token
            }
        }
        return if (notInterested == null && dontRecommend == null) null else CardFeedback(notInterested, dontRecommend)
    }

    suspend fun sendFeedback(token: String) = withContext(Dispatchers.IO) {
        val answer = post(
            "feedback",
            JSONObject()
                .put("feedbackTokens", JSONArray().put(token))
                .put("isFeedbackTokenUnencrypted", false)
                .put("shouldMerge", false),
        )
        val processed = answer.optJSONArray("feedbackResponses")?.optJSONObject(0)?.optBoolean("isProcessed", true) ?: true
        check(processed) { "feedback not processed" }
    }

    private val DURATION = Regex("^\\d{1,2}(:\\d{2}){1,2}$")

    private fun parseDuration(text: String?): Long {
        val t = text?.trim() ?: return 0
        if (!DURATION.matches(t)) return 0
        return t.split(':').fold(0L) { acc, part -> acc * 60 + (part.toLongOrNull() ?: 0) }
    }

    internal fun parseViews(text: String?): Long {
        val t = text?.lowercase()?.replace(",", "")?.trim() ?: return -1
        if (t.startsWith("no ")) return 0
        val m = Regex("([\\d.]+)\\s*(thousand|million|billion|[kmb])?").find(t) ?: return -1
        val n = m.groupValues[1].toDoubleOrNull() ?: return -1
        val mult = when (m.groupValues[2]) {
            "k", "thousand" -> 1e3
            "m", "million" -> 1e6
            "b", "billion" -> 1e9
            else -> 1.0
        }
        return (n * mult).toLong()
    }

    private fun absoluteUrl(url: String) = if (url.startsWith("//")) "https:$url" else url
}

internal fun JSONObject.walk(visit: (key: String, obj: JSONObject) -> Unit) {
    val keys = keys()
    while (keys.hasNext()) {
        val k = keys.next()
        when (val v = opt(k)) {
            is JSONObject -> { visit(k, v); v.walk(visit) }
            is JSONArray -> v.walkArray(visit)
        }
    }
}

private fun JSONArray.walkArray(visit: (key: String, obj: JSONObject) -> Unit) {
    for (i in 0 until length()) {
        when (val v = opt(i)) {
            is JSONObject -> v.walk(visit)
            is JSONArray -> v.walkArray(visit)
        }
    }
}

internal fun JSONObject.forEachObject(visit: (JSONObject) -> Unit) {
    visit(this)
    val keys = keys()
    while (keys.hasNext()) {
        when (val v = opt(keys.next())) {
            is JSONObject -> v.forEachObject(visit)
            is JSONArray -> v.forEachObjectInArray(visit)
        }
    }
}

private fun JSONArray.forEachObjectInArray(visit: (JSONObject) -> Unit) {
    for (i in 0 until length()) {
        when (val v = opt(i)) {
            is JSONObject -> v.forEachObject(visit)
            is JSONArray -> v.forEachObjectInArray(visit)
        }
    }
}

internal fun JSONObject.findObject(key: String): JSONObject? {
    var found: JSONObject? = null
    walk { k, o -> if (found == null && k == key) found = o }
    return found
}

internal fun JSONObject.text(key: String): String? {
    val o = optJSONObject(key) ?: return optString(key).ifBlank { null }
    o.optString("simpleText").ifBlank { null }?.let { return it }
    o.optString("content").ifBlank { null }?.let { return it }
    val runs = o.optJSONArray("runs") ?: return null
    return (0 until runs.length()).joinToString("") { runs.optJSONObject(it)?.optString("text").orEmpty() }.ifBlank { null }
}

internal fun JSONObject.thumbnails(): List<String>? {
    val arr = optJSONObject("thumbnail")?.optJSONArray("thumbnails") ?: optJSONArray("thumbnails") ?: return null
    return (0 until arr.length()).mapNotNull { arr.optJSONObject(it)?.optString("url")?.ifBlank { null } }
}

private fun JSONObject.firstImageSource(): String? = collectStrings("url").firstOrNull { it.contains("ytimg") || it.contains("ggpht") }

internal fun JSONObject.collectStrings(field: String): List<String> {
    val out = mutableListOf<String>()
    fun visitObj(o: JSONObject) {
        val keys = o.keys()
        while (keys.hasNext()) {
            val k = keys.next()
            when (val v = o.opt(k)) {
                is String -> if (k == field && v.isNotBlank()) out += v
                is JSONObject -> visitObj(v)
                is JSONArray -> for (i in 0 until v.length()) (v.opt(i) as? JSONObject)?.let(::visitObj)
            }
        }
    }
    visitObj(this)
    return out
}

internal fun parseSaveChoices(answer: JSONObject): List<PlaylistChoice> {
    val out = LinkedHashMap<String, PlaylistChoice>()
    answer.walk { key, obj ->
        if (key != "playlistAddToOptionRenderer") return@walk
        val id = obj.optString("playlistId").ifBlank { return@walk }
        out.getOrPut(id) {
            PlaylistChoice(
                id = id,
                title = obj.text("title") ?: "",
                contains = when (obj.optString("containsSelectedVideos")) {
                    "ALL" -> true
                    "NONE" -> false
                    else -> null
                },
                privacy = obj.optString("privacy").ifBlank { null },
            )
        }
    }
    return out.values.toList()
}
