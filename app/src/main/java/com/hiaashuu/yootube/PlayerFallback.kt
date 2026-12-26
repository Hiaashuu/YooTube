package com.hiaashuu.yootube

import okhttp3.HttpUrl.Companion.toHttpUrlOrNull
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject

object PlayerFallback {
    private const val CLIENT_NAME = "VISIONOS"
    private const val CLIENT_ID = "101"
    private const val CLIENT_VERSION = "1.02"
    private const val USER_AGENT = "com.google.ios.youtube/1.02 (RealityDevice14,1; U; CPU visionOS 25_6_0 like Mac OS X)"

    private fun isReel(url: String) = "/youtubei/v1/reel/reel_item_watch" in url

    private fun isVisionOs(url: String) = "youtubei.googleapis.com/youtubei/v1/player" in url

    fun handles(url: String) = isReel(url) || isVisionOs(url)

    fun substitute(url: String, requestBody: ByteArray?, responseBody: String?): String? =
        if (isReel(url)) substituteReel(requestBody, responseBody) else substituteVisionOs(url, requestBody, responseBody)

    private fun substituteVisionOs(url: String, requestBody: ByteArray?, responseBody: String?): String? {
        val status = runCatching { JSONObject(responseBody.orEmpty()) }.getOrNull()?.optJSONObject("playabilityStatus")
        if (!isBotCheck(status)) return responseBody
        val videoId = url.toHttpUrlOrNull()?.queryParameter("id")?.ifBlank { null }
            ?: runCatching { requestBody?.let { JSONObject(String(it)).optString("videoId") } }.getOrNull()?.ifBlank { null }
            ?: return responseBody
        AppLog.w("MyTube", "bot check on VISIONOS for $videoId; retrying with fresh visitorData / session")
        val fresh = runCatching {
            Net.client.connectionPool.evictAll()
            if (Account.signedIn && !GuestMode.active) {
                val authed = runCatching { freshAnswer(videoId, authenticated = true) }.getOrNull()
                if (authed?.optJSONObject("playabilityStatus")?.optString("status") == "OK") authed
                else freshAnswer(videoId, authenticated = false)
            } else {
                freshAnswer(videoId, authenticated = false)
            }
        }.onFailure { AppLog.w("MyTube", "bot check on VISIONOS for $videoId; fresh retry failed", it) }
            .getOrNull()
        val freshStatus = fresh?.optJSONObject("playabilityStatus")
        if (fresh != null && freshStatus?.optString("status") == "OK") {
            AppLog.i("MyTube", "bot check on VISIONOS for $videoId recovered")
            return fresh.toString()
        }
        AppLog.w("MyTube", "bot check on VISIONOS for $videoId persisted (status=${freshStatus?.optString("status")}); no stream links this time")
        BotCheck.noteRefused(videoId)
        return responseBody
    }

    private fun substituteReel(requestBody: ByteArray?, responseBody: String?): String? {
        val reelStatus = runCatching { JSONObject(responseBody.orEmpty()) }.getOrNull()
            ?.optJSONObject("playerResponse")?.optJSONObject("playabilityStatus")
        if (requestBody == null || responseBody == null || !isBotCheck(reelStatus)) return responseBody
        val request = runCatching { JSONObject(String(requestBody)) }.getOrNull() ?: return responseBody
        val player = request.optJSONObject("playerRequest") ?: return responseBody
        val videoId = player.optString("videoId").ifEmpty { return responseBody }
        var answer = runCatching { ask(player, request.optJSONObject("context")?.optJSONObject("client")) }
            .onFailure { AppLog.w("MyTube", "bot check on ANDROID for $videoId; VISIONOS request failed", it) }
            .getOrNull()
        var status = answer?.optJSONObject("playabilityStatus")?.optString("status")
        if (status != "OK") {
            answer = runCatching {
                Net.client.connectionPool.evictAll()
                if (Account.signedIn && !GuestMode.active) {
                    val authed = runCatching { freshAnswer(videoId, authenticated = true) }.getOrNull()
                    if (authed?.optJSONObject("playabilityStatus")?.optString("status") == "OK") authed
                    else freshAnswer(videoId, authenticated = false)
                } else {
                    freshAnswer(videoId, authenticated = false)
                }
            }.onFailure { AppLog.w("MyTube", "bot check on ANDROID for $videoId; fresh VISIONOS request failed", it) }
                .getOrNull() ?: answer
            status = answer?.optJSONObject("playabilityStatus")?.optString("status")
        }
        if (answer == null || status != "OK") {
            AppLog.w("MyTube", "bot check on ANDROID for $videoId; VISIONOS said $status too")
            return responseBody
        }
        AppLog.i("MyTube", "bot check on ANDROID for $videoId; details from VISIONOS instead")
        answer.optJSONObject("streamingData")?.let { data ->
            listOf("formats", "adaptiveFormats").forEach { key -> data.optJSONArray(key)?.let(::dropUrls) }
        }
        return JSONObject().put("playerResponse", answer).toString()
    }

    private fun isBotCheck(status: JSONObject?): Boolean =
        status != null && status.optString("status").equals("LOGIN_REQUIRED", ignoreCase = true) &&
            "a bot" in status.optString("reason")

    private fun dropUrls(formats: JSONArray) {
        for (i in 0 until formats.length()) {
            formats.optJSONObject(i)?.run { remove("url"); remove("signatureCipher"); remove("cipher") }
        }
    }

    internal fun freshAnswer(videoId: String, authenticated: Boolean = false): JSONObject {
        val useAuth = authenticated && Account.signedIn && !GuestMode.active
        val authVisitor = if (useAuth) runCatching { Account.visitorData() }.getOrNull().orEmpty() else ""
        val context = JSONObject().put(
            "client",
            JSONObject().put("clientName", CLIENT_NAME).put("clientVersion", CLIENT_VERSION).put("hl", "en").put("gl", CountryPreference.resolvedGl),
        )
        val visitorData = authVisitor.ifEmpty {
            val visitor = okhttp3.Request.Builder()
                .url("https://www.youtube.com/youtubei/v1/visitor_id?prettyPrint=false")
                .post(JSONObject().put("context", context).toString().toRequestBody("application/json".toMediaType()))
                .header("User-Agent", USER_AGENT)
                .header("X-YouTube-Client-Name", CLIENT_ID)
                .header("X-YouTube-Client-Version", CLIENT_VERSION)
                .build()
            Net.extractorClient.newCall(visitor).execute().use { response ->
                if (!response.isSuccessful) null
                else runCatching { JSONObject(response.body!!.string()).optJSONObject("responseContext")?.optString("visitorData") }.getOrNull()
            }.orEmpty()
        }
        return ask(
            JSONObject().put("videoId", videoId),
            JSONObject().put("visitorData", visitorData).put("gl", CountryPreference.resolvedGl),
            authenticated = useAuth,
        )
    }

    private fun ask(player: JSONObject, original: JSONObject?, authenticated: Boolean = false): JSONObject {
        val visitorData = original?.optString("visitorData").orEmpty()
        val auth = if (authenticated) runCatching { Account.authorization() }.getOrNull() else null
        val cookie = if (auth != null) runCatching { Account.cookieHeader() }.getOrNull().orEmpty() else ""
        val client = JSONObject()
            .put("clientName", CLIENT_NAME)
            .put("clientVersion", CLIENT_VERSION)
            .put("clientScreen", "WATCH")
            .put("platform", "MOBILE")
            .put("deviceMake", "Apple")
            .put("deviceModel", "RealityDevice14,1")
            .put("osName", "visionOS")
            .put("osVersion", "25.6.0.23O471")
            .put("hl", original?.optString("hl")?.ifEmpty { null } ?: "en")
            .put("gl", original?.optString("gl")?.ifEmpty { null } ?: CountryPreference.resolvedGl)
            .apply { if (visitorData.isNotEmpty()) put("visitorData", visitorData) }
        val body = JSONObject()
            .put("context", JSONObject().put("client", client))
            .put("videoId", player.getString("videoId"))
            .put("contentCheckOk", true)
            .put("racyCheckOk", true)
        val request = okhttp3.Request.Builder()
            .url("https://www.youtube.com/youtubei/v1/player?prettyPrint=false")
            .post(body.toString().toRequestBody("application/json".toMediaType()))
            .header("User-Agent", USER_AGENT)
            .header("X-Goog-Api-Format-Version", "2")
            .header("X-YouTube-Client-Name", CLIENT_ID)
            .header("X-YouTube-Client-Version", CLIENT_VERSION)
            .apply {
                if (visitorData.isNotEmpty()) header("X-Goog-Visitor-Id", visitorData)
                if (auth != null && cookie.isNotEmpty()) {
                    header("Cookie", cookie)
                    header("Authorization", auth)
                    header("Origin", Account.ORIGIN)
                    header("X-Origin", Account.ORIGIN)
                    header("Referer", Account.ORIGIN + "/")
                    header("X-Goog-AuthUser", "0")
                }
            }
            .build()
        Net.extractorClient.newCall(request).execute().use { response ->
            check(response.isSuccessful) { "HTTP ${response.code}" }
            return JSONObject(response.body!!.string())
        }
    }
}
