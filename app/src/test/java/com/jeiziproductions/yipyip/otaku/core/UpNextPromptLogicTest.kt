package com.jeiziproductions.yipyip.otaku.core

import com.jeiziproductions.yipyip.otaku.core.model.AnimeEpisode
import com.jeiziproductions.yipyip.otaku.core.player.AniSkipInterval
import com.jeiziproductions.yipyip.otaku.core.player.UpNextPromptLogic
import com.jeiziproductions.yipyip.otaku.core.player.UpNextTriggerSource
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UpNextPromptLogicTest {

    private fun ep(id: String, num: Int?, title: String? = null) = AnimeEpisode(
        id = id,
        url = "https://example.com/$id",
        name = title ?: if (num != null) "Episode $num" else "",
        displayTitle = title,
        episodeNumber = num?.toFloat()
    )

    @Test
    fun `fallback trigger uses 90s remaining for standard 23m40s episode`() {
        val durationMs = (23 * 60 + 40) * 1000L // 1,420,000 ms
        val trigger = UpNextPromptLogic.computeFallbackTriggerMs(durationMs)
        assertEquals((22 * 60 + 10) * 1000L, trigger) // 1,330,000 ms
    }

    @Test
    fun `fallback trigger uses 93 percent for short episodes`() {
        val durationMs = 60_000L
        assertEquals(55_800L, UpNextPromptLogic.computeFallbackTriggerMs(durationMs))
    }

    @Test
    fun `fallback trigger returns null for invalid or zero duration`() {
        assertNull(UpNextPromptLogic.computeFallbackTriggerMs(0L))
        assertNull(UpNextPromptLogic.computeFallbackTriggerMs(-5_000L))
    }

    @Test
    fun `valid AniSkip ed interval overrides fallback`() {
        val json = """
            {
              "found": true,
              "results": [
                {
                  "skipType": "mixed-ed",
                  "interval": { "startTime": 1300.0, "endTime": 1390.0, "episodeLength": 1420.0 }
                },
                {
                  "skipType": "ed",
                  "interval": { "startTime": 1310.5, "endTime": 1400.0, "episodeLength": 1420.0 }
                }
              ]
            }
        """.trimIndent()
        val interval = UpNextPromptLogic.parseAndSelectEndingInterval(json, 1420.0)
        assertNotNull(interval)
        assertEquals("ed", interval?.skipType)
        assertEquals(1310.5, interval?.startTimeSec ?: 0.0, 0.001)

        val resolved = UpNextPromptLogic.resolveTrigger(1_420_000L, interval)
        assertEquals(UpNextTriggerSource.ANISKIP_ED, resolved?.source)
        assertEquals(1_310_500L, resolved?.triggerPositionMs)
    }

    @Test
    fun `missing or mismatched duration AniSkip falls back safely`() {
        val missingJson = """{"found": false, "results": []}"""
        assertNull(UpNextPromptLogic.parseAndSelectEndingInterval(missingJson, 1420.0))

        val mismatchedJson = """
            {
              "found": true,
              "results": [
                {
                  "skipType": "ed",
                  "interval": { "startTime": 1300.0, "endTime": 1390.0, "episodeLength": 1800.0 }
                }
              ]
            }
        """.trimIndent()
        assertNull(UpNextPromptLogic.parseAndSelectEndingInterval(mismatchedJson, 1420.0))

        val resolved = UpNextPromptLogic.resolveTrigger(
            1_420_000L,
            AniSkipInterval("ed", 1300.0, 1390.0, 1800.0)
        )
        assertEquals(UpNextTriggerSource.DURATION_FALLBACK, resolved?.source)
        assertEquals(1_330_000L, resolved?.triggerPositionMs)
    }

    @Test
    fun `early bogus ending timestamp in first half is rejected`() {
        val bogusJson = """
            {
              "found": true,
              "results": [
                {
                  "skipType": "ed",
                  "interval": { "startTime": 90.0, "endTime": 180.0, "episodeLength": 1420.0 }
                }
              ]
            }
        """.trimIndent()
        assertNull(UpNextPromptLogic.parseAndSelectEndingInterval(bogusJson, 1420.0))
    }

    @Test
    fun `shouldShowPrompt respects dismissal, ads, final episode, and seek hysteresis`() {
        val trigger = UpNextPromptLogic.resolveTrigger(1_420_000L, null)!!
        assertFalse(
            UpNextPromptLogic.shouldShowPrompt(
                positionMs = 1_329_000L,
                durationMs = 1_420_000L,
                trigger = trigger,
                hasNextEpisode = true,
                dismissedForEpisode = false,
                currentlyVisible = false
            )
        )
        assertTrue(
            UpNextPromptLogic.shouldShowPrompt(
                positionMs = 1_330_000L,
                durationMs = 1_420_000L,
                trigger = trigger,
                hasNextEpisode = true,
                dismissedForEpisode = false,
                currentlyVisible = false
            )
        )
        // Small backward seek keeps prompt visible (no flicker)
        assertTrue(
            UpNextPromptLogic.shouldShowPrompt(
                positionMs = 1_327_000L,
                durationMs = 1_420_000L,
                trigger = trigger,
                hasNextEpisode = true,
                dismissedForEpisode = false,
                currentlyVisible = true
            )
        )
        // Seeking sufficiently backward hides prompt
        assertFalse(
            UpNextPromptLogic.shouldShowPrompt(
                positionMs = 1_320_000L,
                durationMs = 1_420_000L,
                trigger = trigger,
                hasNextEpisode = true,
                dismissedForEpisode = false,
                currentlyVisible = true
            )
        )
        // Dismissed or ad or no next episode -> hidden
        assertFalse(
            UpNextPromptLogic.shouldShowPrompt(
                positionMs = 1_350_000L,
                durationMs = 1_420_000L,
                trigger = trigger,
                hasNextEpisode = true,
                dismissedForEpisode = true,
                currentlyVisible = true
            )
        )
        assertFalse(
            UpNextPromptLogic.shouldShowPrompt(
                positionMs = 1_350_000L,
                durationMs = 1_420_000L,
                trigger = trigger,
                hasNextEpisode = false,
                dismissedForEpisode = false,
                currentlyVisible = false
            )
        )
        assertFalse(
            UpNextPromptLogic.shouldShowPrompt(
                positionMs = 1_350_000L,
                durationMs = 1_420_000L,
                trigger = trigger,
                hasNextEpisode = true,
                dismissedForEpisode = false,
                currentlyVisible = false,
                isPlayingAd = true
            )
        )
    }

    @Test
    fun `resolveNextEpisode and label formatting handle final episode and duplicate titles`() {
        val list = listOf(
            ep("e1", 1, "Episode 1"),
            ep("e2", 2, "The Awakening"),
            ep("e3", 3, null)
        )
        assertEquals("e2", UpNextPromptLogic.resolveNextEpisode(list, list[0])?.id)
        assertEquals("Episode 2 — The Awakening", UpNextPromptLogic.formatNextEpisodeLabel(list[1]))
        assertEquals("Episode 3", UpNextPromptLogic.formatNextEpisodeLabel(list[2]))
        assertEquals("Episode 1", UpNextPromptLogic.formatNextEpisodeLabel(list[0]))
        assertNull(UpNextPromptLogic.resolveNextEpisode(list, list[2]))
        assertNull(UpNextPromptLogic.resolveNextEpisode(emptyList(), list[0]))
    }

    @Test
    fun `parseAndSelectIntervals handles op mixed-op ed mixed-ed and active range lookup`() {
        val json = """
            {
              "found": true,
              "results": [
                {
                  "skipType": "mixed-op",
                  "interval": { "startTime": 60.0, "endTime": 145.0, "episodeLength": 1420.0 }
                },
                {
                  "skipType": "op",
                  "interval": { "startTime": 90.0, "endTime": 180.0, "episodeLength": 1420.0 }
                },
                {
                  "skipType": "mixed-ed",
                  "interval": { "startTime": 1300.0, "endTime": 1390.0, "episodeLength": 1420.0 }
                }
              ]
            }
        """.trimIndent()

        val result = UpNextPromptLogic.parseAndSelectIntervals(json, 1420.0, malId = 21, episodeNumber = 5)
        assertEquals(com.jeiziproductions.yipyip.otaku.core.player.AniSkipStatus.MATCHED, result.status)
        assertEquals("op", result.opening?.skipType)
        assertEquals("mixed-ed", result.ending?.skipType)
        assertEquals("01:30 - 03:00", UpNextPromptLogic.formatSecondsRange(result.opening!!))

        // Inside OP
        assertEquals("op", UpNextPromptLogic.findActiveSkipInterval(100_000L, 1_420_000L, result)?.skipType)
        // Outside OP/ED
        assertNull(UpNextPromptLogic.findActiveSkipInterval(500_000L, 1_420_000L, result))
        // Inside mixed-ed
        assertEquals("mixed-ed", UpNextPromptLogic.findActiveSkipInterval(1_320_000L, 1_420_000L, result)?.skipType)
    }

    @Test
    fun `parseAndSelectIntervals reports mismatch and no timestamps accurately`() {
        val mismatched = """
            {
              "found": true,
              "results": [
                {
                  "skipType": "op",
                  "interval": { "startTime": 90.0, "endTime": 180.0, "episodeLength": 2000.0 }
                }
              ]
            }
        """.trimIndent()
        assertEquals(
            com.jeiziproductions.yipyip.otaku.core.player.AniSkipStatus.TIMESTAMP_MISMATCH,
            UpNextPromptLogic.parseAndSelectIntervals(mismatched, 1420.0).status
        )
        assertEquals(
            com.jeiziproductions.yipyip.otaku.core.player.AniSkipStatus.NO_TIMESTAMPS,
            UpNextPromptLogic.parseAndSelectIntervals("""{"found":false,"results":[]}""", 1420.0).status
        )
    }

    @Test
    fun `AniSkipClient request url includes all four types and duration in seconds`() {
        val url = com.jeiziproductions.yipyip.otaku.core.player.AniSkipClient.buildRequestUrl(
            malId = 5114,
            episodeNumber = 1,
            episodeLengthSec = 1420.5
        )
        assertTrue(url.startsWith("https://api.aniskip.com/v2/skip-times/5114/1?"))
        assertTrue(url.contains("types=op"))
        assertTrue(url.contains("types=ed"))
        assertTrue(url.contains("types=mixed-op"))
        assertTrue(url.contains("types=mixed-ed"))
        assertTrue(url.contains("episodeLength=1420.500"))
    }

    @Test
    fun `PlayerOverlayCorner defaults safely for unknown stored values`() {
        assertEquals(
            com.jeiziproductions.yipyip.otaku.core.player.PlayerOverlayCorner.BOTTOM_RIGHT,
            com.jeiziproductions.yipyip.otaku.core.player.PlayerOverlayCorner.fromNameOrDefault("UNKNOWN")
        )
        assertEquals(
            com.jeiziproductions.yipyip.otaku.core.player.PlayerOverlayCorner.TOP_LEFT,
            com.jeiziproductions.yipyip.otaku.core.player.PlayerOverlayCorner.fromNameOrDefault("TOP_LEFT")
        )
    }

    @Test
    fun `computeSeekBarMarkers returns accurate sorted proportional OP and ED ranges`() {
        val result = com.jeiziproductions.yipyip.otaku.core.player.AniSkipResult(
            status = com.jeiziproductions.yipyip.otaku.core.player.AniSkipStatus.MATCHED,
            opening = AniSkipInterval("op", 80.0, 170.0, 1440.0),
            ending = AniSkipInterval("ed", 1300.0, 1390.0, 1440.0),
            returnedCount = 2,
            acceptedCount = 2
        )
        val markers = UpNextPromptLogic.computeSeekBarMarkers(1_440_000L, result)
        assertEquals(2, markers.size)
        assertTrue(markers[0].isOpening)
        assertEquals(80f / 1440f, markers[0].startFraction, 0.0001f)
        assertEquals(170f / 1440f, markers[0].endFraction, 0.0001f)
        assertFalse(markers[1].isOpening)
        assertEquals(1300f / 1440f, markers[1].startFraction, 0.0001f)
        assertEquals(1390f / 1440f, markers[1].endFraction, 0.0001f)

        // Invalid duration or unmatched status produces zero markers
        assertTrue(UpNextPromptLogic.computeSeekBarMarkers(0L, result).isEmpty())
        assertTrue(
            UpNextPromptLogic.computeSeekBarMarkers(
                1_440_000L,
                com.jeiziproductions.yipyip.otaku.core.player.AniSkipResult(
                    status = com.jeiziproductions.yipyip.otaku.core.player.AniSkipStatus.NO_TIMESTAMPS
                )
            ).isEmpty()
        )
    }

    @Test
    fun `23m40s fallback triggers at 22m10s and stays eligible at 22m20s and 22m53s without AniSkip`() {
        val durationMs = (23 * 60 + 40) * 1000L // 23:40
        val trigger = UpNextPromptLogic.resolveTrigger(durationMs, endingInterval = null)!!
        assertEquals((22 * 60 + 10) * 1000L, trigger.triggerPositionMs)
        assertEquals(UpNextTriggerSource.DURATION_FALLBACK, trigger.source)

        val next = ep("e9", 9, "Next Battle")
        val diag2220 = UpNextPromptLogic.buildDiagnostics(
            positionMs = (22 * 60 + 20) * 1000L,
            durationMs = durationMs,
            trigger = trigger,
            nextEpisode = next,
            dismissedForEpisode = false
        )
        assertTrue(diag2220.eligible)
        assertEquals("Ready", diag2220.statusLabel)
        assertEquals("22:10", diag2220.showAtLabel)
        assertEquals("22:20", diag2220.positionLabel)
        assertEquals("23:40", diag2220.durationLabel)
        assertEquals("Duration fallback", diag2220.triggerSourceLabel)

        val diag2253 = UpNextPromptLogic.buildDiagnostics(
            positionMs = (22 * 60 + 53) * 1000L,
            durationMs = durationMs,
            trigger = trigger,
            nextEpisode = next,
            dismissedForEpisode = false
        )
        assertTrue(diag2253.eligible)
        assertEquals("Ready", diag2253.statusLabel)

        // Final episode reports Unavailable clearly
        val noNext = UpNextPromptLogic.buildDiagnostics(
            positionMs = (22 * 60 + 53) * 1000L,
            durationMs = durationMs,
            trigger = trigger,
            nextEpisode = null,
            dismissedForEpisode = false
        )
        assertFalse(noNext.eligible)
        assertEquals("Unavailable", noNext.statusLabel)
        assertEquals("No next episode in selected source", noNext.reason)
    }

    @Test
    fun `resolveEpisodeNumber prefers explicit number and parses only unambiguous titles`() {
        val explicit = ep("e7", 7, "Battle")
        val resolvedExplicit = UpNextPromptLogic.resolveEpisodeNumber(explicit)
        assertEquals(7, resolvedExplicit?.number)
        assertFalse(resolvedExplicit?.inferredFromTitle ?: true)

        val inferredEp = AnimeEpisode(
            id = "e_inf",
            url = "https://example.com/e_inf",
            name = "[Subbed] Episode 07",
            displayTitle = "Episode 07 — The Turn",
            episodeNumber = null
        )
        val resolvedInferred = UpNextPromptLogic.resolveEpisodeNumber(inferredEp)
        assertEquals(7, resolvedInferred?.number)
        assertTrue(resolvedInferred?.inferredFromTitle == true)

        val ambiguous = AnimeEpisode(
            id = "e_amb",
            url = "https://example.com/e_amb",
            name = "7th Heaven",
            displayTitle = "7th Heaven",
            episodeNumber = null
        )
        assertNull(UpNextPromptLogic.resolveEpisodeNumber(ambiguous))

        val special = AnimeEpisode(
            id = "e_sp",
            url = "https://example.com/e_sp",
            name = "Recap 12.5",
            displayTitle = "Recap",
            episodeNumber = 12.5f
        )
        assertNull(UpNextPromptLogic.resolveEpisodeNumber(special))

        val epZero = ep("e0", 0, "Prologue")
        assertNull(UpNextPromptLogic.resolveEpisodeNumber(epZero))
    }

    @Test
    fun `parseCandidateDiagnostics reports exact duration diff and rejection reasons`() {
        val json = """
            {
              "found": true,
              "results": [
                {
                  "skipType": "op",
                  "interval": { "startTime": 90.0, "endTime": 180.0, "episodeLength": 1600.0 }
                },
                {
                  "skipType": "ed",
                  "interval": { "startTime": 1300.0, "endTime": 1390.0, "episodeLength": 1420.0 }
                }
              ]
            }
        """.trimIndent()
        val diagnostics = UpNextPromptLogic.parseCandidateDiagnostics(
            json = json,
            actualDurationSec = 1420.0,
            fromUnfilteredProbe = true
        )
        assertEquals(2, diagnostics.size)
        val op = diagnostics[0]
        assertFalse(op.accepted)
        assertEquals(180.0, op.diffSec, 0.001)
        assertEquals(180.0 / 1420.0 * 100.0, op.diffPercent, 0.01)
        assertTrue(op.reason!!.contains("Length diff"))
        assertTrue(op.fromUnfilteredProbe)

        val ed = diagnostics[1]
        assertTrue(ed.accepted)
        assertEquals(0.0, ed.diffSec, 0.001)
    }

    @Test
    fun `verified real AniSkip v2 response with top-level episodeLength parses and matches Overgeared Ep 10`() {
        val realJson = """
            {
              "found": true,
              "results": [
                {
                  "interval": {
                    "startTime": 57.491,
                    "endTime": 147.491
                  },
                  "skipType": "op",
                  "skipId": "36e04e05-8f42-461f-b83c-cbbf0c835569",
                  "episodeLength": 1420.043
                },
                {
                  "interval": {
                    "startTime": 1330.159,
                    "endTime": 1420.2125
                  },
                  "skipType": "ed",
                  "skipId": "feb08c47-bf5e-4cae-b018-234709b3c51a",
                  "episodeLength": 1420.2717
                }
              ],
              "message": "Successfully found skip times",
              "statusCode": 200
            }
        """.trimIndent()

        val result = UpNextPromptLogic.parseAndSelectIntervals(
            json = realJson,
            actualDurationSec = 1420.0,
            malId = 64340,
            episodeNumber = 10
        )
        assertEquals(com.jeiziproductions.yipyip.otaku.core.player.AniSkipStatus.MATCHED, result.status)
        assertEquals(2, result.returnedCount)
        assertEquals(2, result.acceptedCount)
        assertNotNull(result.opening)
        assertNotNull(result.ending)
        assertEquals(57.491, result.opening!!.startTimeSec, 0.001)
        assertEquals(147.491, result.opening!!.endTimeSec, 0.001)
        assertEquals(1420.043, result.opening!!.episodeLengthSec, 0.001)
        assertEquals(1330.159, result.ending!!.startTimeSec, 0.001)
        assertEquals(1420.2125, result.ending!!.endTimeSec, 0.001)
        assertEquals(1420.2717, result.ending!!.episodeLengthSec, 0.001)

        // Seekbar markers must be clamped safely within [0f, 1f]
        val markers = UpNextPromptLogic.computeSeekBarMarkers(1_420_000L, result)
        assertEquals(2, markers.size)
        assertTrue(markers[0].isOpening)
        assertFalse(markers[1].isOpening)
        assertEquals(1f, markers[1].endFraction, 0.0001f)

        // Active buttons appear inside real OP and ED intervals
        assertEquals("op", UpNextPromptLogic.findActiveSkipInterval(90_000L, 1_420_000L, result)?.skipType)
        assertEquals("ed", UpNextPromptLogic.findActiveSkipInterval(1_350_000L, 1_420_000L, result)?.skipType)
        assertNull(UpNextPromptLogic.findActiveSkipInterval(500_000L, 1_420_000L, result))
    }
}
