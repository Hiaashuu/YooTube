package com.hiaashuu.yootube

import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test

class PersonalFeedTest {
    private fun video(id: String, title: String, channel: String) = VideoItem(
        id = id,
        title = title,
        channel = channel,
        channelUrl = null,
        thumbnail = null,
        avatar = null,
        durationSec = 300,
        views = 1000,
        uploaded = null,
    )

    @Before
    fun setUp() {
        SafeFeedFilter.resetForTest()
        PersonalFeed.resetForTest()
    }

    @After
    fun tearDown() {
        SafeFeedFilter.resetForTest()
        PersonalFeed.resetForTest()
    }

    @Test
    fun safeFeedBlocksExplicitTermsWithoutFalsePositives() {
        assertTrue(SafeFeedFilter.isBlocked(video("1", "Hot Dance 18+ Special", "ClubX")))
        assertTrue(SafeFeedFilter.isBlocked(video("2", "NSFW viral clip", "Random")))
        assertTrue(SafeFeedFilter.isBlocked(video("3", "Adult web series uncensored", "Ullu Shows")))
        assertTrue(SafeFeedFilter.isBlocked(video("4", "Online Betting Tips Today", "Casino King")))

        assertFalse(SafeFeedFilter.isBlocked(video("5", "Hanuman Chalisa Morning Bhajan", "T-Series Bhakti Sagar")))
        assertFalse(SafeFeedFilter.isBlocked(video("6", "Passion Fruit Juice Recipe", "Healthy Kitchen")))
        assertFalse(SafeFeedFilter.isBlocked(video("7", "Class 10 Science Chapter 1", "Study Hub")))
        assertFalse(SafeFeedFilter.isBlocked(video("8", "भगवद् गीता अध्याय 2 प्रवचन", "Spiritual India")))

        SafeFeedFilter.choose(false)
        assertFalse(SafeFeedFilter.isBlocked(video("1", "Hot Dance 18+ Special", "ClubX")))
    }

    @Test
    fun interestQueriesReflectLikesSubscriptionsSavesAndHistory() {
        val liked = listOf(
            PersonalFeed.Signal("v1", "Hanuman Chalisa Morning Bhajan", "T-Series Bhakti Sagar"),
            PersonalFeed.Signal("v2", "Shiv Tandav Stotram Bhajan", "T-Series Bhakti Sagar"),
        )
        val subs = listOf(PersonalFeed.SubSignal("UC1", "Bageshwar Dham Sarkar"))
        val saved = listOf(video("v3", "Morning Aarti Krishna Bhajan", "ISKCON Vrindavan"))
        val recent = listOf(video("v4", "भगवद् गीता प्रवचन", "Gita Press"))

        val queries = PersonalFeed.interestQueries(maxCount = 8, liked = liked, subs = subs, saved = saved, recent = recent)
        assertTrue("Expected non-empty personalized queries", queries.isNotEmpty())
        assertTrue(queries.any { it.contains("Bhakti", ignoreCase = true) || it.contains("Bageshwar", ignoreCase = true) })
        assertTrue(queries.any { it.contains("Hanuman", ignoreCase = true) || it.contains("Bhajan", ignoreCase = true) })
    }

    @Test
    fun emptyProfileFallsBackToSafeDefaults() {
        assertEquals(ExploreMix.queriesFor("IN", 0), PersonalFeed.homeQueries("IN", 0))
        val seed = PersonalFeed.shortsSeedQuery(round = 0)
        assertTrue(seed in PersonalFeed.safeDefaultShortsSeeds)
        assertFalse(seed.equals("shorts", ignoreCase = true))
    }

    @Test
    fun rankVideosBoostsFavoriteChannelsAndTopics() {
        val liked = listOf(PersonalFeed.Signal("v1", "Hanuman Chalisa Bhajan", "T-Series Bhakti Sagar"))
        val mixed = listOf(
            video("a", "Top 10 Gaming Fails", "GamerZone"),
            video("b", "Morning Krishna Bhajan", "T-Series Bhakti Sagar"),
            video("c", "Evening Hanuman Aarti", "Temple Live"),
        )
        val ranked = PersonalFeed.rankVideos(mixed, liked = liked, subs = emptyList(), saved = emptyList(), recent = emptyList())
        assertEquals("b", ranked.first().id)
        assertEquals("c", ranked[1].id)
        assertEquals("a", ranked.last().id)
    }
}
