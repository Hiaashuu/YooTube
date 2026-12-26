package com.hiaashuu.yootube

import org.json.JSONArray
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test

class InnerTubeParseTest {
    private fun fixture(name: String) = JSONObject(javaClass.classLoader!!.getResource("$name.json")!!.readText())

    @Test fun playlistPage() {
        val page = InnerTube.parseFeed(fixture("playlist"))
        assertTrue("expected ~100 videos, got ${page.videos.size}", page.videos.size >= 90)
        assertNotNull("playlist continuation token", page.next)
        page.videos.forEach { v ->
            assertEquals(11, v.id.length)
            assertTrue("title for ${v.id}", v.title.isNotBlank())
        }
        assertTrue("most items have a duration", page.videos.count { it.durationSec > 0 } >= page.videos.size * 0.9)
    }

    @Test fun searchResults() {
        val page = InnerTube.parseFeed(fixture("search"))
        assertTrue("got ${page.videos.size}", page.videos.size >= 10)
        assertNotNull("search continuation", page.next)
        assertTrue("channel names", page.videos.count { it.channel.isNotBlank() } >= page.videos.size * 0.8)
        assertTrue("view counts", page.videos.count { it.views > 0 } >= page.videos.size * 0.8)
    }

    @Test fun watchNextRelated() {
        val page = InnerTube.parseFeed(fixture("next"))
        assertTrue("got ${page.videos.size}", page.videos.size >= 10)
        assertTrue("channel names", page.videos.count { it.channel.isNotBlank() } >= page.videos.size * 0.8)

        assertTrue("fundraiser video kept", page.videos.any { it.id == "-7Gl-yKF6Y4" })
    }

    @Test fun channelVideosDropMembersOnly() {
        val page = InnerTube.parseFeed(fixture("channel_videos"))
        assertTrue("got ${page.videos.size}", page.videos.size >= 10)
        assertTrue("members-only leaked: ${page.videos.filter { "Insider Edition" in it.title }.map { it.title }}",
            page.videos.none { "Insider Edition" in it.title })
        assertNotNull("channel continuation", page.next)
    }

    @Test fun moviesDropped() {
        val page = InnerTube.parseFeed(fixture("movies"))
        assertTrue("movies leaked: ${page.videos.filter { "HBO Max" in it.channel }.map { it.title }}",
            page.videos.none { "HBO Max" in it.channel })
        assertEquals("ordinary videos kept", 4, page.videos.size)
    }

    @Test fun shortsSequence() {
        val page = InnerTube.parseShorts(fixture("reel_sequence"))
        assertEquals(listOf("6x4mqgyvCZ8", "0fgRDkGLIkA", "yLMNlEddt1E", "vtmR8DikTx0", "ylMTylT1Hdw", "R-74QNLTgxA"), page.videos.map { it.id })
        page.videos.forEach { assertTrue("first frame for ${it.id}", it.thumbnail!!.startsWith("https://i.ytimg.com/vi/${it.id}/")) }
        assertNotNull("sequence continuation", page.next)
    }

    @Test fun reelSequenceParams() {
        val bytes = java.util.Base64.getDecoder().decode(InnerTube.reelSequenceParams("m7fHuAcbD0A"))
        assertEquals(listOf(0x0A, 11) + "m7fHuAcbD0A".map { it.code } + listOf(0x2A, 0x02, 0x18, 0x05, 0x50, 25), bytes.map { it.toInt() })
    }

    @Test fun homeChips() {
        val root = fixture("home_chips")
        val chips = InnerTube.parseHomeChips(root)
        assertEquals("All", chips.first().title)
        assertEquals("the selected chip is the plain feed", null, chips.first().token)
        assertEquals("21 captured, all kept (live streams play since 0.6.8)", 21, chips.size)
        assertTrue(chips.drop(1).all { it.token != null })
        assertTrue(chips.map { it.title }.containsAll(listOf("Music", "Gaming", "Rhythm & Blues", "Recently uploaded", "Live")))

        LiveSetting.set(false)
        try { assertTrue(InnerTube.parseHomeChips(root).none { it.title == "Live" }) } finally { LiveSetting.set(true) }
        val page = InnerTube.parseFeed(root)
        assertEquals(8, page.videos.size)
        assertNotNull("feed continuation", page.next)
        assertTrue("a chip token taken for the next page", chips.none { it.token == page.next })

        assertTrue(InnerTube.parseHomeChips(fixture("search")).isEmpty())
    }

    @Test fun promptChipDropped() {
        val root = fixture("home_chips")
        val bar = root.findObject("feedFilterChipBarRenderer")!!.getJSONArray("contents")
        bar.put(JSONObject(bar.getJSONObject(1).toString()).apply {
            getJSONObject("chipCloudChipRenderer").put("text", JSONObject().put("runs", JSONArray().put(JSONObject().put("text", "Your custom feed"))))
        })
        val chips = InnerTube.parseHomeChips(root)
        assertEquals("21 captured (Live kept), the prompt one dropped", 21, chips.size)
        assertTrue(chips.none { it.title == "Your custom feed" })
    }

    private fun liveRules() {
        val lockups = mutableListOf<JSONObject>()
        fixture("movies").walk { key, o -> if (key == "lockupViewModel") lockups += o }
        val badged = lockups.filter { "THUMBNAIL_OVERLAY_BADGE_STYLE_LIVE" in it.toString() }
        assertEquals(4, badged.size)
        assertTrue(badged.all { InnerTube.isLive(it) })
        val feed = mutableListOf<JSONObject>()
        fixture("home_chip_feed").walk { key, o -> if (key == "lockupViewModel") feed += o }
        assertEquals("channel live now, video isn't", 2, feed.count { "liveData" in it.toString() })
        assertTrue(feed.none { InnerTube.isLive(it) })

        fun renderer(extra: JSONObject.() -> Unit) = JSONObject().put("videoId", "abcdefghijk")
            .put("title", JSONObject().put("simpleText", "A stream")).apply(extra)
        val page = InnerTube.parseFeed(JSONObject().put("items", JSONArray()
            .put(JSONObject().put("videoRenderer", renderer {
                put("badges", JSONArray().put(JSONObject().put("metadataBadgeRenderer", JSONObject().put("style", "BADGE_STYLE_TYPE_LIVE_NOW"))))
            }))
            .put(JSONObject().put("videoRenderer", renderer {
                put("thumbnailOverlays", JSONArray().put(JSONObject().put("thumbnailOverlayTimeStatusRenderer", JSONObject().put("style", "LIVE"))))
            }))
            .put(JSONObject().put("videoRenderer", renderer { put("upcomingEventData", JSONObject().put("startTime", "1793700000")) }))
            .put(JSONObject().put("videoRenderer", renderer { put("videoId", "kept_video1") }))))
        assertEquals(listOf("kept_video1"), page.videos.map { it.id })
    }

    @Test fun liveDropped() {

        LiveSetting.set(false)
        try { liveRules() } finally { LiveSetting.set(true) }
    }

    @Test fun homeChipFeed() {
        val page = InnerTube.parseFeed(fixture("home_chip_feed"))
        assertEquals(8, page.videos.size)
        assertTrue(page.next!!.startsWith("4qmFsgK"))
        page.videos.forEach { assertTrue("title for ${it.id}", it.title.isNotBlank()) }
    }

    @Test fun viewCounts() {
        assertEquals(1_234_567L, InnerTube.parseViews("1,234,567 views"))
        assertEquals(1_200_000L, InnerTube.parseViews("1.2M views"))
        assertEquals(36_000L, InnerTube.parseViews("36K views"))
        assertEquals(0L, InnerTube.parseViews("No views"))
        assertEquals(-1L, InnerTube.parseViews(null))
    }
}
