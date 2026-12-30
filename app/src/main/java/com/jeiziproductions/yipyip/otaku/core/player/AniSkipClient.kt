package com.jeiziproductions.yipyip.otaku.core.player

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONObject
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.TimeUnit

/**
 * Optional, lightweight client for the public AniSkip v2 API.
 * Queries GET /v2/skip-times/{malId}/{episodeNumber} for op, ed, mixed-op, mixed-ed.
 * Also resolves `idMal` directly from AniList when local cached metadata lacks it.
 * Only sends (malId, episodeNumber, episodeLength) — never uploads viewing history.
 */
object AniSkipClient {

    private const val BASE_URL = "https://api.aniskip.com/v2/skip-times"
    private const val ANILIST_ENDPOINT = "https://graphql.anilist.co"
    private const val TIMEOUT_SECONDS = 5L
    private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()

    private val cache = ConcurrentHashMap<String, AniSkipResult>()
    private val malIdCache = ConcurrentHashMap<Int, Int>()

    fun buildRequestUrl(
        malId: Int,
        episodeNumber: Int,
        episodeLengthSec: Double
    ): String {
        val durationParam = String.format(Locale.US, "%.3f", episodeLengthSec)
        return "$BASE_URL/$malId/$episodeNumber?types=op&types=ed&types=mixed-op&types=mixed-ed&episodeLength=$durationParam"
    }

    /**
     * Lightweight fallback lookup for MyAnimeList ID (`idMal`) from AniList when
     * older cached `AniListMedia` entries do not include `idMal`.
     */
    suspend fun resolveMalIdFromAniList(
        okHttpClient: OkHttpClient,
        aniListId: Int
    ): Int? {
        if (aniListId <= 0) return null
        malIdCache[aniListId]?.let { return it }

        return withContext(Dispatchers.IO) {
            val resolved = runCatching {
                val client = okHttpClient.newBuilder()
                    .connectTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
                    .readTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
                    .callTimeout(TIMEOUT_SECONDS + 1L, TimeUnit.SECONDS)
                    .build()

                val payload = JSONObject().apply {
                    put("query", "query (${'$'}id: Int) { Media(id: ${'$'}id, type: ANIME) { idMal } }")
                    put("variables", JSONObject().put("id", aniListId))
                }.toString()

                val request = Request.Builder()
                    .url(ANILIST_ENDPOINT)
                    .header("Accept", "application/json")
                    .post(payload.toRequestBody(JSON_MEDIA_TYPE))
                    .build()

                client.newCall(request).execute().use { response ->
                    if (!response.isSuccessful) return@use null
                    val body = response.body?.string().orEmpty()
                    val media = JSONObject(body).optJSONObject("data")?.optJSONObject("Media") ?: return@use null
                    if (media.has("idMal") && !media.isNull("idMal")) {
                        media.optInt("idMal").takeIf { it > 0 }
                    } else {
                        null
                    }
                }
            }.getOrNull()

            if (resolved != null && resolved > 0) {
                malIdCache[aniListId] = resolved
            }
            resolved
        }
    }

    suspend fun fetchSkipTimes(
        okHttpClient: OkHttpClient,
        malId: Int,
        episodeNumber: Int,
        episodeLengthSec: Double,
        forceRefresh: Boolean = false
    ): AniSkipResult {
        if (malId <= 0) {
            return AniSkipResult(status = AniSkipStatus.MISSING_MAL_ID)
        }
        if (episodeNumber <= 0) {
            return AniSkipResult(
                status = AniSkipStatus.EPISODE_MAPPING_UNAVAILABLE,
                malId = malId,
                durationSec = episodeLengthSec.takeIf { it > 0.0 && it.isFinite() }
            )
        }
        if (episodeLengthSec <= 0.0 || !episodeLengthSec.isFinite()) {
            return AniSkipResult(
                status = AniSkipStatus.WAITING_DURATION,
                malId = malId,
                episodeNumber = episodeNumber
            )
        }

        val roundedDuration = episodeLengthSec.toInt()
        val cacheKey = "$malId:$episodeNumber:$roundedDuration"
        if (!forceRefresh) {
            cache[cacheKey]?.let { return it.copy(fromCache = true) }
        }

        return withContext(Dispatchers.IO) {
            val result = try {
                val client = okHttpClient.newBuilder()
                    .connectTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
                    .readTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
                    .callTimeout(TIMEOUT_SECONDS + 1L, TimeUnit.SECONDS)
                    .build()

                val request = Request.Builder()
                    .url(buildRequestUrl(malId, episodeNumber, episodeLengthSec))
                    .header("Accept", "application/json")
                    .get()
                    .build()

                client.newCall(request).execute().use { response ->
                    when (response.code) {
                        in 200..299 -> {
                            val body = response.body?.string().orEmpty()
                            UpNextPromptLogic.parseAndSelectIntervals(
                                json = body,
                                actualDurationSec = episodeLengthSec,
                                malId = malId,
                                episodeNumber = episodeNumber
                            ).copy(
                                httpStatus = response.code,
                                primaryHttpStatus = response.code,
                                fromCache = false
                            )
                        }
                        404 -> AniSkipResult(
                            status = AniSkipStatus.NO_TIMESTAMPS,
                            malId = malId,
                            episodeNumber = episodeNumber,
                            durationSec = episodeLengthSec,
                            httpStatus = 404,
                            primaryHttpStatus = 404,
                            detail = "HTTP 404"
                        )
                        429 -> AniSkipResult(
                            status = AniSkipStatus.RATE_LIMITED,
                            malId = malId,
                            episodeNumber = episodeNumber,
                            durationSec = episodeLengthSec,
                            httpStatus = 429,
                            primaryHttpStatus = 429,
                            detail = "HTTP 429"
                        )
                        else -> AniSkipResult(
                            status = AniSkipStatus.REQUEST_FAILED,
                            malId = malId,
                            episodeNumber = episodeNumber,
                            durationSec = episodeLengthSec,
                            httpStatus = response.code,
                            primaryHttpStatus = response.code,
                            detail = "HTTP ${response.code}"
                        )
                    }
                }
            } catch (e: Exception) {
                AniSkipResult(
                    status = AniSkipStatus.REQUEST_FAILED,
                    malId = malId,
                    episodeNumber = episodeNumber,
                    durationSec = episodeLengthSec,
                    detail = e.javaClass.simpleName
                )
            }

            if (result.status != AniSkipStatus.REQUEST_FAILED && result.status != AniSkipStatus.RATE_LIMITED) {
                val enriched = if (result.status == AniSkipStatus.NO_TIMESTAMPS) {
                    var diagHttp: Int? = null
                    val diagCandidates = runCatching {
                        val probeReq = Request.Builder()
                            .url(buildRequestUrl(malId, episodeNumber, 0.0))
                            .header("Accept", "application/json")
                            .get()
                            .build()
                        val probeClient = okHttpClient.newBuilder()
                            .connectTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
                            .readTimeout(TIMEOUT_SECONDS, TimeUnit.SECONDS)
                            .callTimeout(TIMEOUT_SECONDS + 1L, TimeUnit.SECONDS)
                            .build()
                        probeClient.newCall(probeReq).execute().use { resp ->
                            diagHttp = resp.code
                            if (!resp.isSuccessful) return@use emptyList()
                            val body = resp.body?.string().orEmpty()
                            UpNextPromptLogic.parseCandidateDiagnostics(
                                json = body,
                                actualDurationSec = episodeLengthSec,
                                fromUnfilteredProbe = true
                            )
                        }
                    }.getOrDefault(emptyList())
                    if (diagCandidates.isNotEmpty()) {
                        result.copy(
                            status = AniSkipStatus.TIMESTAMP_MISMATCH,
                            diagnosticHttpStatus = diagHttp,
                            diagnosticReturnedCount = diagCandidates.size,
                            returnedCount = diagCandidates.size,
                            acceptedCount = 0,
                            candidates = diagCandidates,
                            detail = "Primary lookup returned 0 matches; unfiltered probe returned ${diagCandidates.size} candidate(s)"
                        )
                    } else {
                        result.copy(
                            diagnosticHttpStatus = diagHttp,
                            diagnosticReturnedCount = 0,
                            detail = result.detail ?: "No AniSkip entries for this episode"
                        )
                    }
                } else {
                    result
                }
                cache[cacheKey] = enriched
                return@withContext enriched
            }
            result
        }
    }

    suspend fun fetchEndingInterval(
        okHttpClient: OkHttpClient,
        malId: Int,
        episodeNumber: Int,
        episodeLengthSec: Double
    ): AniSkipInterval? = fetchSkipTimes(okHttpClient, malId, episodeNumber, episodeLengthSec).ending
}
