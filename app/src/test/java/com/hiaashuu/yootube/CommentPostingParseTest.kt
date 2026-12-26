package com.hiaashuu.yootube

import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Test

class CommentPostingParseTest {
    private val page = JSONObject(javaClass.classLoader!!.getResource("comments.json")!!.readText())

    @Test fun threadsMapToToolbarEntities() {
        val parsed = CommentPosting.parsePage(page)
        assertEquals(20, parsed.threadsWithToolbar.size)

        assertEquals(0, parsed.replyParams.size)
        assertNull(parsed.createComment)
    }

    @Test fun nextPageToken() {
        assertNotNull(CommentPosting.parsePage(page).next)
    }

    @Test fun nestedLikeAndUnlikeActionsParseFromToolbarPayload() {
        val signedIn = JSONObject(
            """
            {
              "contents": {
                "commentViewModel": {
                  "commentId": "cmt1",
                  "toolbarSurfaceKey": "tb1"
                }
              },
              "frameworkUpdates": {
                "entityBatchUpdate": {
                  "mutations": [
                    {
                      "entityKey": "tb1",
                      "payload": {
                        "engagementToolbarSurfaceEntityPayload": {
                          "likeCommand": {
                            "innertubeCommand": {
                              "performCommentActionEndpoint": {
                                "action": "LIKE_ACTION_TOKEN"
                              }
                            }
                          },
                          "unlikeCommand": {
                            "innertubeCommand": {
                              "performCommentActionEndpoint": {
                                "action": "UNLIKE_ACTION_TOKEN"
                              }
                            }
                          }
                        }
                      }
                    }
                  ]
                }
              }
            }
            """.trimIndent(),
        )
        val parsed = CommentPosting.parsePage(signedIn)
        assertEquals("LIKE_ACTION_TOKEN" to "UNLIKE_ACTION_TOKEN", parsed.likeActions["cmt1"])
    }
}
