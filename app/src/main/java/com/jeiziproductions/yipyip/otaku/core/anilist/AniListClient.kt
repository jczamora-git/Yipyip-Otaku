package com.jeiziproductions.yipyip.otaku.core.anilist

import com.jeiziproductions.yipyip.otaku.core.model.AnimeActor
import com.jeiziproductions.yipyip.otaku.core.model.AnimeNextAiring
import com.jeiziproductions.yipyip.otaku.core.network.NetworkErrorClassifier
import com.jeiziproductions.yipyip.otaku.core.network.NetworkRetryPolicy
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.delay
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Date
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

/**
 * Lightweight public, unauthenticated AniList GraphQL client.
 * - Uses existing app [OkHttpClient]
 * - Backed by persistent disk + memory [AniListPersistentCache]
 * - Centralized rate limiter (~30 req/min) honoring `X-RateLimit-Limit`,
 *   `X-RateLimit-Remaining`, `X-RateLimit-Reset`, `Retry-After`, and HTTP 429
 * - Deduplicates identical in-flight queries
 * - Preserves stale cached entries on network failure or rate limiting
 */
class AniListClient(
    private val okHttpClient: OkHttpClient,
    private val persistentCache: AniListPersistentCache? = null
) {
    private val inFlight = ConcurrentHashMap<String, CompletableDeferred<AniListResult<JSONObject>>>()
    private val rateMutex = Mutex()
    @Volatile
    private var nextAllowedRequestAtMs: Long = 0L
    @Volatile
    var lastFetchedAtMs: Long = 0L
        private set

    fun currentSeason(): AniListSeasonInfo {
        val cal = Calendar.getInstance()
        val month = cal.get(Calendar.MONTH) + 1
        val year = cal.get(Calendar.YEAR)
        val season = when (month) {
            1, 2, 3 -> "WINTER"
            4, 5, 6 -> "SPRING"
            7, 8, 9 -> "SUMMER"
            else -> "FALL"
        }
        return AniListSeasonInfo(season, year)
    }

    suspend fun fetchFeed(
        category: AniListCatalogCategory,
        page: Int = 1,
        perPage: Int = 20,
        genre: String? = null,
        genres: List<String> = emptyList(),
        forceRefresh: Boolean = false
    ): AniListResult<AniListPage<AniListMedia>> {
        val safePage = page.coerceAtLeast(1)
        if (category == AniListCatalogCategory.RECENTLY_AIRED) {
            val nowSec = System.currentTimeMillis() / 1000L
            val weekAgoSec = nowSec - (7L * 24L * 3600L)
            return when (
                val sched = fetchAiringSchedule(
                    startUnixSeconds = weekAgoSec,
                    endUnixSeconds = nowSec,
                    page = safePage,
                    perPage = perPage,
                    sortDesc = true,
                    forceRefresh = forceRefresh
                )
            ) {
                is AniListResult.Success -> {
                    val distinctMedia = sched.data.items
                        .map { it.media.copy(nextAiring = AnimeNextAiring(it.episode, it.airingAtUnixSeconds)) }
                        .distinctBy { it.id }
                    AniListResult.Success(
                        AniListPage(
                            items = distinctMedia,
                            currentPage = sched.data.currentPage,
                            hasNextPage = sched.data.hasNextPage
                        )
                    )
                }
                is AniListResult.Failure -> sched
            }
        }

        val seasonInfo = currentSeason()
        val normalizedGenres = (genres + listOfNotNull(genre?.takeIf { it.isNotBlank() }))
            .map { it.trim() }
            .filter { it.isNotEmpty() }
            .distinct()
            .sorted()
        val vars = JSONObject().apply {
            put("page", safePage)
            put("perPage", perPage)
            when (category) {
                AniListCatalogCategory.TRENDING -> put("sort", JSONArray().put("TRENDING_DESC"))
                AniListCatalogCategory.POPULAR -> put("sort", JSONArray().put("POPULARITY_DESC"))
                AniListCatalogCategory.TOP_RATED -> put("sort", JSONArray().put("SCORE_DESC"))
                AniListCatalogCategory.SEASONAL -> {
                    put("sort", JSONArray().put("POPULARITY_DESC"))
                    put("season", seasonInfo.season)
                    put("seasonYear", seasonInfo.year)
                }
                AniListCatalogCategory.GENRE -> {
                    put("sort", JSONArray().put("POPULARITY_DESC"))
                    if (normalizedGenres.isNotEmpty()) {
                        put("genreIn", JSONArray().apply { normalizedGenres.forEach { put(it) } })
                    }
                }
                AniListCatalogCategory.RECENTLY_AIRED -> Unit
            }
        }

        val query = """
            query (
              ${'$'}page: Int,
              ${'$'}perPage: Int,
              ${'$'}sort: [MediaSort],
              ${'$'}season: MediaSeason,
              ${'$'}seasonYear: Int,
              ${'$'}genreIn: [String]
            ) {
              Page(page: ${'$'}page, perPage: ${'$'}perPage) {
                pageInfo { currentPage hasNextPage }
                media(
                  type: ANIME,
                  isAdult: false,
                  sort: ${'$'}sort,
                  season: ${'$'}season,
                  seasonYear: ${'$'}seasonYear,
                  genre_in: ${'$'}genreIn
                ) {
                  id
                  title { romaji english native }
                  format
                  status
                  coverImage { large extraLarge }
                  bannerImage
                  genres
                  averageScore
                  season
                  seasonYear
                  episodes
                  duration
                  nextAiringEpisode { episode airingAt }
                }
              }
            }
        """.trimIndent()

        val genreKey = normalizedGenres.joinToString(",")
        val key = "feed:${category.name}:${seasonInfo.season}:${seasonInfo.year}:$genreKey:p$safePage:n$perPage"
        return when (val res = executeQuery(query, vars, TTL_FEED_MS, key, "feed", forceRefresh)) {
            is AniListResult.Success -> {
                val pageObj = res.data.optJSONObject("data")?.optJSONObject("Page")
                    ?: return AniListResult.Failure("Invalid AniList feed response")
                val info = pageObj.optJSONObject("pageInfo")
                val mediaArr = pageObj.optJSONArray("media") ?: JSONArray()
                AniListResult.Success(
                    AniListPage(
                        items = parseMediaArray(mediaArr),
                        currentPage = info?.optInt("currentPage", safePage) ?: safePage,
                        hasNextPage = info?.optBoolean("hasNextPage", false) ?: false
                    )
                )
            }
            is AniListResult.Failure -> res
        }
    }

    suspend fun fetchAiringSchedule(
        startUnixSeconds: Long,
        endUnixSeconds: Long,
        page: Int = 1,
        perPage: Int = 30,
        sortDesc: Boolean = false,
        forceRefresh: Boolean = false
    ): AniListResult<AniListPage<AniListAiringEntry>> {
        val safePage = page.coerceAtLeast(1)
        val sortToken = if (sortDesc) "TIME_DESC" else "TIME"
        val vars = JSONObject().apply {
            put("page", safePage)
            put("perPage", perPage)
            put("start", startUnixSeconds)
            put("end", endUnixSeconds)
            put("sort", JSONArray().put(sortToken))
        }
        val query = """
            query (
              ${'$'}page: Int,
              ${'$'}perPage: Int,
              ${'$'}start: Int,
              ${'$'}end: Int,
              ${'$'}sort: [AiringSort]
            ) {
              Page(page: ${'$'}page, perPage: ${'$'}perPage) {
                pageInfo { currentPage hasNextPage }
                airingSchedules(airingAt_greater: ${'$'}start, airingAt_lesser: ${'$'}end, sort: ${'$'}sort) {
                  id
                  airingAt
                  episode
                  media {
                    id
                    isAdult
                    title { romaji english native }
                    format
                    status
                    coverImage { large extraLarge }
                    bannerImage
                    genres
                    averageScore
                    season
                    seasonYear
                    episodes
                    duration
                  }
                }
              }
            }
        """.trimIndent()

        val dayBucket = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())
        val key = "airing:$dayBucket:${if (sortDesc) "desc" else "asc"}:p$safePage:n$perPage"
        return when (val res = executeQuery(query, vars, TTL_SCHEDULE_MS, key, "airing", forceRefresh)) {
            is AniListResult.Success -> {
                val pageObj = res.data.optJSONObject("data")?.optJSONObject("Page")
                    ?: return AniListResult.Failure("Invalid AniList airing schedule response")
                val info = pageObj.optJSONObject("pageInfo")
                val arr = pageObj.optJSONArray("airingSchedules") ?: JSONArray()
                val items = buildList {
                    for (i in 0 until arr.length()) {
                        val o = arr.optJSONObject(i) ?: continue
                        val mediaObj = o.optJSONObject("media") ?: continue
                        if (mediaObj.optBoolean("isAdult", false)) continue
                        val media = parseMedia(mediaObj) ?: continue
                        add(
                            AniListAiringEntry(
                                id = o.optInt("id"),
                                airingAtUnixSeconds = o.optLong("airingAt"),
                                episode = o.optInt("episode"),
                                media = media
                            )
                        )
                    }
                }
                AniListResult.Success(
                    AniListPage(
                        items = items,
                        currentPage = info?.optInt("currentPage", safePage) ?: safePage,
                        hasNextPage = info?.optBoolean("hasNextPage", false) ?: false
                    )
                )
            }
            is AniListResult.Failure -> res
        }
    }

    suspend fun searchSuggestions(
        queryText: String,
        page: Int = 1,
        perPage: Int = 8
    ): AniListResult<AniListPage<AniListMedia>> {
        val trimmed = queryText.trim()
        if (trimmed.length < 2) {
            return AniListResult.Success(AniListPage(emptyList(), 1, false))
        }
        val safePage = page.coerceAtLeast(1)
        val vars = JSONObject().apply {
            put("search", trimmed)
            put("page", safePage)
            put("perPage", perPage)
        }
        val query = """
            query (${'$'}search: String, ${'$'}page: Int, ${'$'}perPage: Int) {
              Page(page: ${'$'}page, perPage: ${'$'}perPage) {
                pageInfo { currentPage hasNextPage }
                media(type: ANIME, isAdult: false, search: ${'$'}search, sort: [SEARCH_MATCH, POPULARITY_DESC]) {
                  id
                  title { romaji english native }
                  synonyms
                  format
                  status
                  coverImage { large extraLarge }
                  bannerImage
                  genres
                  averageScore
                  season
                  seasonYear
                  episodes
                  duration
                }
              }
            }
        """.trimIndent()

        val key = "suggest:${trimmed.lowercase()}:p$safePage:n$perPage"
        return when (val res = executeQuery(query, vars, TTL_SUGGESTIONS_MS, key, "suggest", forceRefresh = false)) {
            is AniListResult.Success -> {
                val pageObj = res.data.optJSONObject("data")?.optJSONObject("Page")
                    ?: return AniListResult.Failure("Invalid AniList search response")
                val info = pageObj.optJSONObject("pageInfo")
                val arr = pageObj.optJSONArray("media") ?: JSONArray()
                AniListResult.Success(
                    AniListPage(
                        items = parseMediaArray(arr),
                        currentPage = info?.optInt("currentPage", safePage) ?: safePage,
                        hasNextPage = info?.optBoolean("hasNextPage", false) ?: false
                    )
                )
            }
            is AniListResult.Failure -> res
        }
    }

    /**
     * Full paginated AniList catalog search supporting Release Status, Season, Year,
     * multi-select Genres (`genre_in`), and multi-select Tags (`tag_in`) using typed variables.
     */
    suspend fun searchCatalog(
        queryText: String?,
        filters: AniListSearchFilters,
        page: Int = 1,
        perPage: Int = 20,
        forceRefresh: Boolean = false,
        sortOverride: List<String>? = null
    ): AniListResult<AniListPage<AniListMedia>> {
        val safePage = page.coerceAtLeast(1)
        val vars = filters.toGraphQLVariables(searchQuery = queryText, page = safePage, perPage = perPage)
        if (!sortOverride.isNullOrEmpty()) {
            vars.put("sort", JSONArray().apply { sortOverride.forEach { put(it) } })
        }
        val query = """
            query (
              ${'$'}page: Int,
              ${'$'}perPage: Int,
              ${'$'}search: String,
              ${'$'}sort: [MediaSort],
              ${'$'}status: MediaStatus,
              ${'$'}season: MediaSeason,
              ${'$'}seasonYear: Int,
              ${'$'}startDateGreater: FuzzyDateInt,
              ${'$'}startDateLesser: FuzzyDateInt,
              ${'$'}genreIn: [String],
              ${'$'}tagIn: [String]
            ) {
              Page(page: ${'$'}page, perPage: ${'$'}perPage) {
                pageInfo { currentPage hasNextPage }
                media(
                  type: ANIME,
                  isAdult: false,
                  search: ${'$'}search,
                  sort: ${'$'}sort,
                  status: ${'$'}status,
                  season: ${'$'}season,
                  seasonYear: ${'$'}seasonYear,
                  startDate_greater: ${'$'}startDateGreater,
                  startDate_lesser: ${'$'}startDateLesser,
                  genre_in: ${'$'}genreIn,
                  tag_in: ${'$'}tagIn
                ) {
                  id
                  title { romaji english native }
                  synonyms
                  format
                  status
                  coverImage { large extraLarge }
                  bannerImage
                  genres
                  averageScore
                  season
                  seasonYear
                  episodes
                  duration
                  nextAiringEpisode { episode airingAt }
                }
              }
            }
        """.trimIndent()

        val sortKey = sortOverride?.joinToString(",").orEmpty()
        val baseKey = filters.cacheKey(searchQuery = queryText, page = safePage, perPage = perPage)
        val key = if (sortKey.isNotEmpty()) "$baseKey|sort=$sortKey" else baseKey
        return when (val res = executeQuery(query, vars, TTL_FEED_MS, key, "catalog", forceRefresh)) {
            is AniListResult.Success -> {
                val pageObj = res.data.optJSONObject("data")?.optJSONObject("Page")
                    ?: return AniListResult.Failure("Invalid AniList catalog response")
                val info = pageObj.optJSONObject("pageInfo")
                val arr = pageObj.optJSONArray("media") ?: JSONArray()
                AniListResult.Success(
                    AniListPage(
                        items = parseMediaArray(arr).distinctBy { it.id },
                        currentPage = info?.optInt("currentPage", safePage) ?: safePage,
                        hasNextPage = info?.optBoolean("hasNextPage", false) ?: false
                    )
                )
            }
            is AniListResult.Failure -> res
        }
    }

    suspend fun fetchGenreCollection(forceRefresh: Boolean = false): AniListResult<List<String>> {
        val query = "query { GenreCollection }"
        val key = "meta:genres"
        return when (val res = executeQuery(query, JSONObject(), TTL_METADATA_MS, key, "genres", forceRefresh)) {
            is AniListResult.Success -> {
                val arr = res.data.optJSONObject("data")?.optJSONArray("GenreCollection") ?: JSONArray()
                val genres = arr.toStringList()
                    .filterNot { it.equals("Hentai", ignoreCase = true) }
                    .distinct()
                    .sorted()
                AniListResult.Success(genres)
            }
            is AniListResult.Failure -> res
        }
    }

    suspend fun fetchTagCollection(forceRefresh: Boolean = false): AniListResult<List<AniListTag>> {
        val query = """
            query {
              MediaTagCollection {
                name
                category
                isAdult
                isGeneralSpoiler
              }
            }
        """.trimIndent()
        val key = "meta:tags"
        return when (val res = executeQuery(query, JSONObject(), TTL_METADATA_MS, key, "tags", forceRefresh)) {
            is AniListResult.Success -> {
                val arr = res.data.optJSONObject("data")?.optJSONArray("MediaTagCollection") ?: JSONArray()
                val tags = buildList {
                    for (i in 0 until arr.length()) {
                        val o = arr.optJSONObject(i) ?: continue
                        val name = o.optString("name").trim()
                        if (name.isEmpty()) continue
                        val isAdult = o.optBoolean("isAdult", false)
                        if (isAdult) continue
                        add(
                            AniListTag(
                                name = name,
                                category = o.optString("category").trim(),
                                isAdult = false,
                                isGeneralSpoiler = o.optBoolean("isGeneralSpoiler", false)
                            )
                        )
                    }
                }.distinctBy { it.name.lowercase() }
                    .sortedWith(compareBy({ it.category.lowercase() }, { it.name.lowercase() }))
                AniListResult.Success(tags)
            }
            is AniListResult.Failure -> res
        }
    }

    suspend fun fetchMediaDetails(mediaId: Int, forceRefresh: Boolean = false): AniListResult<AniListMedia> {
        val vars = JSONObject().apply { put("id", mediaId) }
        val query = """
            query (${'$'}id: Int) {
              Media(id: ${'$'}id, type: ANIME) {
                id
                idMal
                title { romaji english native }
                synonyms
                description(asHtml: false)
                format
                status
                coverImage { large extraLarge }
                bannerImage
                genres
                averageScore
                season
                seasonYear
                episodes
                duration
                isAdult
                nextAiringEpisode { episode airingAt }
                studios(isMain: true) {
                  nodes { name }
                }
                characters(page: 1, perPage: 20, sort: [ROLE, RELEVANCE, ID]) {
                  edges {
                    role
                    node {
                      name { full }
                      image { large medium }
                    }
                    voiceActors(language: JAPANESE, sort: [RELEVANCE, ID]) {
                      name { full }
                      image { large medium }
                    }
                  }
                }
                relations {
                  edges {
                    relationType
                    node {
                      id
                      type
                      isAdult
                      title { romaji english native }
                      format
                      status
                      coverImage { large }
                      averageScore
                      seasonYear
                    }
                  }
                }
                recommendations(page: 1, perPage: 12, sort: [RATING_DESC]) {
                  nodes {
                    mediaRecommendation {
                      id
                      isAdult
                      title { romaji english native }
                      format
                      status
                      coverImage { large }
                      averageScore
                      seasonYear
                    }
                  }
                }
              }
            }
        """.trimIndent()

        val key = "details:$mediaId"
        val initial = executeQuery(query, vars, TTL_DETAILS_MS, key, "details", forceRefresh)
        val finalRes = if (!forceRefresh && initial is AniListResult.Success) {
            val cachedMedia = initial.data.optJSONObject("data")?.optJSONObject("Media")
            // Refresh pre-idMal cached entries once; preserve entries where "idMal" is explicitly null.
            if (cachedMedia != null && !cachedMedia.has("idMal")) {
                executeQuery(query, vars, TTL_DETAILS_MS, key, "details", forceRefresh = true)
            } else {
                initial
            }
        } else {
            initial
        }
        return when (finalRes) {
            is AniListResult.Success -> {
                val obj = finalRes.data.optJSONObject("data")?.optJSONObject("Media")
                    ?: return AniListResult.Failure("Anime metadata not found on AniList")
                val media = parseMedia(obj, includeDetails = true)
                    ?: return AniListResult.Failure("Failed to parse AniList media response")
                AniListResult.Success(media)
            }
            is AniListResult.Failure -> finalRes
        }
    }

    /**
     * Conservative matcher: searches AniList by title and only accepts a match when
     * normalized title matches strongly AND year/format do not conflict.
     */
    suspend fun findConservativeMatch(
        title: String,
        altTitles: List<String> = emptyList(),
        year: Int? = null,
        mediaType: String? = null
    ): AniListResult<AniListMedia?> {
        val searchTitle = title.trim()
        if (searchTitle.length < 2) return AniListResult.Success(null)
        val candidatesRes = searchSuggestions(searchTitle, page = 1, perPage = 8)
        val candidates = when (candidatesRes) {
            is AniListResult.Success -> candidatesRes.data.items
            is AniListResult.Failure -> return candidatesRes
        }
        val queryNorms = (listOf(searchTitle) + altTitles)
            .map(::normalizeTitle)
            .filter { it.isNotEmpty() }
            .toSet()

        val expectedFormat = normalizeFormat(mediaType)
        val scored = candidates.mapNotNull { candidate ->
            val candidateNorms = candidate.allTitles.map(::normalizeTitle).filter { it.isNotEmpty() }
            val exact = candidateNorms.any { it in queryNorms }
            val strongContains = candidateNorms.any { c ->
                queryNorms.any { q -> c.length >= 4 && q.length >= 4 && (c == q || (c.contains(q) && q.length >= c.length * 0.72)) }
            }
            if (!exact && !strongContains) return@mapNotNull null

            val yearOk = year == null || candidate.seasonYear == null || kotlin.math.abs(candidate.seasonYear - year) <= 1
            if (!yearOk) return@mapNotNull null

            val candFormat = normalizeFormat(candidate.format)
            val formatBonus = if (expectedFormat != null && candFormat == expectedFormat) 15 else 0
            val yearBonus = if (year != null && candidate.seasonYear == year) 20 else 0
            val exactBonus = if (exact) 50 else 20
            candidate to (exactBonus + yearBonus + formatBonus)
        }.sortedByDescending { it.second }

        val best = scored.firstOrNull() ?: return AniListResult.Success(null)
        return fetchMediaDetails(best.first.id).let { details ->
            when (details) {
                is AniListResult.Success -> AniListResult.Success(details.data)
                is AniListResult.Failure -> AniListResult.Success(best.first)
            }
        }
    }

    fun clearCache() {
        persistentCache?.clearAll()
    }

    private suspend fun executeQuery(
        query: String,
        variables: JSONObject,
        ttlMs: Long,
        cacheKey: String,
        queryType: String,
        forceRefresh: Boolean
    ): AniListResult<JSONObject> = withContext(Dispatchers.IO) {
        if (!forceRefresh) {
            persistentCache?.get(cacheKey, ttlMs)?.let { entry ->
                lastFetchedAtMs = maxOf(lastFetchedAtMs, entry.fetchedAtMs)
                return@withContext runCatching {
                    AniListResult.Success(JSONObject(entry.body))
                }.getOrElse {
                    persistentCache.delete(cacheKey)
                    AniListResult.Failure("Cached AniList response parse error")
                }
            }
        }

        // Deduplicate identical in-flight requests
        val existingDeferred = inFlight[cacheKey]
        if (existingDeferred != null) {
            return@withContext existingDeferred.await()
        }
        val deferred = CompletableDeferred<AniListResult<JSONObject>>()
        val race = inFlight.putIfAbsent(cacheKey, deferred)
        if (race != null) {
            return@withContext race.await()
        }

        val payload = JSONObject().apply {
            put("query", query)
            put("variables", variables)
        }.toString()

        try {
            rateMutex.withLock {
                val waitMs = nextAllowedRequestAtMs - System.currentTimeMillis()
                if (waitMs > 0L) {
                    delay(waitMs.coerceAtMost(8_000L))
                }
                nextAllowedRequestAtMs = System.currentTimeMillis() + MIN_REQUEST_INTERVAL_MS
            }

            val request = Request.Builder()
                .url(ENDPOINT)
                .header("Content-Type", "application/json")
                .header("Accept", "application/json")
                .post(payload.toRequestBody(JSON_MEDIA_TYPE))
                .build()

            val result: AniListResult<JSONObject> = NetworkRetryPolicy.executeWithRetry(
                maxRetries = 1
            ) {
                okHttpClient.newCall(request).execute().use { response ->
                    // Respect X-RateLimit-Remaining & X-RateLimit-Reset (AniList ~30 req/min limit)
                    val remaining = response.header("X-RateLimit-Remaining")?.toIntOrNull()
                    val resetSec = response.header("X-RateLimit-Reset")?.toLongOrNull()
                    if (remaining != null && remaining <= 1 && resetSec != null) {
                        val resetMs = resetSec * 1000L
                        nextAllowedRequestAtMs = maxOf(nextAllowedRequestAtMs, resetMs)
                    }

                    if (response.code == 429) {
                        val retryAfterSec = response.header("Retry-After")?.toLongOrNull() ?: 10L
                        nextAllowedRequestAtMs = maxOf(
                            nextAllowedRequestAtMs,
                            System.currentTimeMillis() + (retryAfterSec.coerceIn(1L, 90L) * 1000L)
                        )
                        // Serve stale cache if available rather than blanking the screen
                        persistentCache?.getStale(cacheKey)?.let { stale ->
                            runCatching { return@use AniListResult.Success(JSONObject(stale.body)) }
                        }
                        val classified = NetworkErrorClassifier.classifyHttpStatus(429, response.header("Retry-After"))
                        return@use AniListResult.Failure(
                            message = "${classified.title}. ${classified.message}",
                            isRateLimited = true
                        )
                    }

                    val body = response.body?.string().orEmpty()
                    if (!response.isSuccessful) {
                        persistentCache?.getStale(cacheKey)?.let { stale ->
                            runCatching { return@use AniListResult.Success(JSONObject(stale.body)) }
                        }
                        val classified = NetworkErrorClassifier.classifyHttpStatus(response.code, response.header("Retry-After"))
                        return@use AniListResult.Failure("${classified.title}. ${classified.message}")
                    }
                    val json = JSONObject(body)
                    if (json.has("errors") && !json.isNull("errors") && json.optJSONObject("data") == null) {
                        val firstErr = json.optJSONArray("errors")?.optJSONObject(0)?.optString("message")
                            ?: "Couldn't load right now. Please try again."
                        return@use AniListResult.Failure(firstErr)
                    }
                    persistentCache?.put(cacheKey, queryType, variables.toString(), body)
                    lastFetchedAtMs = System.currentTimeMillis()
                    AniListResult.Success(json)
                }
            }
            deferred.complete(result)
            result
        } catch (c: CancellationException) {
            deferred.cancel(c)
            throw c
        } catch (t: Throwable) {
            val classified = NetworkErrorClassifier.classifyThrowable(t)
            // Fall back to stale disk cache when offline or temporarily unreachable
            val fallback = persistentCache?.getStale(cacheKey)?.let { stale ->
                runCatching { AniListResult.Success(JSONObject(stale.body)) }.getOrNull()
            } ?: AniListResult.Failure("${classified.title}. ${classified.message}")
            deferred.complete(fallback)
            fallback
        } finally {
            inFlight.remove(cacheKey, deferred)
        }
    }

    private fun parseMediaArray(arr: JSONArray): List<AniListMedia> = buildList {
        for (i in 0 until arr.length()) {
            val obj = arr.optJSONObject(i) ?: continue
            parseMedia(obj)?.let(::add)
        }
    }

    private fun parseMedia(obj: JSONObject, includeDetails: Boolean = false): AniListMedia? {
        val id = obj.optInt("id", 0)
        if (id <= 0) return null
        val titleObj = obj.optJSONObject("title")
        val romaji = titleObj?.optString("romaji").orEmpty()
        val english = titleObj?.optString("english")?.takeIf { it.isNotBlank() && it != "null" }
        val native = titleObj?.optString("native")?.takeIf { it.isNotBlank() && it != "null" }
        val synonyms = obj.optJSONArray("synonyms").toStringList()
        val coverObj = obj.optJSONObject("coverImage")
        val coverUrl = coverObj?.optString("extraLarge")?.takeIf { it.isNotBlank() && it != "null" }
            ?: coverObj?.optString("large")?.takeIf { it.isNotBlank() && it != "null" }
        val bannerUrl = obj.optString("bannerImage").takeIf { it.isNotBlank() && it != "null" }
        val genres = obj.optJSONArray("genres").toStringList()
        val nextAiringObj = obj.optJSONObject("nextAiringEpisode")
        val nextAiring = nextAiringObj?.let { na ->
            val at = na.optLong("airingAt", 0L)
            if (at > 0L) AnimeNextAiring(episode = na.optInt("episode"), unixTimeSeconds = at) else null
        }

        val studios = if (includeDetails) {
            val nodes = obj.optJSONObject("studios")?.optJSONArray("nodes") ?: JSONArray()
            buildList {
                for (i in 0 until nodes.length()) {
                    val name = nodes.optJSONObject(i)?.optString("name")?.takeIf { it.isNotBlank() } ?: continue
                    add(name)
                }
            }
        } else emptyList()

        val characters = if (includeDetails) {
            val edges = obj.optJSONObject("characters")?.optJSONArray("edges") ?: JSONArray()
            buildList {
                for (i in 0 until edges.length()) {
                    val edge = edges.optJSONObject(i) ?: continue
                    val node = edge.optJSONObject("node") ?: continue
                    val charName = node.optJSONObject("name")?.optString("full")?.takeIf { it.isNotBlank() } ?: continue
                    val charImgObj = node.optJSONObject("image")
                    val charImg = charImgObj?.optString("large")?.takeIf { it.isNotBlank() && it != "null" }
                        ?: charImgObj?.optString("medium")?.takeIf { it.isNotBlank() && it != "null" }
                    val roleRaw = edge.optString("role").takeIf { it.isNotBlank() && it != "null" }
                    val roleNice = roleRaw?.lowercase()?.replaceFirstChar { it.uppercase() }
                    val vaObj = edge.optJSONArray("voiceActors")?.optJSONObject(0)
                    val vaName = vaObj?.optJSONObject("name")?.optString("full")?.takeIf { it.isNotBlank() }
                    val vaImgObj = vaObj?.optJSONObject("image")
                    val vaImg = vaImgObj?.optString("large")?.takeIf { it.isNotBlank() && it != "null" }
                        ?: vaImgObj?.optString("medium")?.takeIf { it.isNotBlank() && it != "null" }
                    add(
                        AnimeActor(
                            name = charName,
                            imageUrl = charImg,
                            role = roleNice,
                            roleString = roleNice,
                            voiceActorName = vaName,
                            voiceActorImageUrl = vaImg
                        )
                    )
                }
            }
        } else emptyList()

        val relations = if (includeDetails) {
            val edges = obj.optJSONObject("relations")?.optJSONArray("edges") ?: JSONArray()
            buildList {
                for (i in 0 until edges.length()) {
                    val edge = edges.optJSONObject(i) ?: continue
                    val relType = edge.optString("relationType")
                        .takeIf { it.isNotBlank() && it != "null" }
                        ?.replace('_', ' ')
                        ?.lowercase()
                        ?.replaceFirstChar { it.uppercase() }
                    val node = edge.optJSONObject("node") ?: continue
                    if (node.optString("type") != "ANIME") continue
                    if (node.optBoolean("isAdult", false)) continue
                    parseMedia(node, includeDetails = false)?.copy(relationType = relType)?.let(::add)
                }
            }.distinctBy { it.id }
        } else emptyList()

        val recommendations = if (includeDetails) {
            val nodes = obj.optJSONObject("recommendations")?.optJSONArray("nodes") ?: JSONArray()
            buildList {
                for (i in 0 until nodes.length()) {
                    val rec = nodes.optJSONObject(i)?.optJSONObject("mediaRecommendation") ?: continue
                    if (rec.optBoolean("isAdult", false)) continue
                    parseMedia(rec, includeDetails = false)?.let(::add)
                }
            }.distinctBy { it.id }
        } else emptyList()

        return AniListMedia(
            id = id,
            idMal = if (obj.has("idMal") && !obj.isNull("idMal")) obj.optInt("idMal").takeIf { it > 0 } else null,
            titleRomaji = romaji,
            titleEnglish = english,
            titleNative = native,
            synonyms = synonyms,
            description = obj.optString("description").takeIf { it.isNotBlank() && it != "null" },
            format = obj.optString("format").takeIf { it.isNotBlank() && it != "null" },
            status = obj.optString("status").takeIf { it.isNotBlank() && it != "null" },
            coverImageUrl = coverUrl,
            bannerImageUrl = bannerUrl,
            genres = genres,
            averageScore = if (obj.has("averageScore") && !obj.isNull("averageScore")) obj.optInt("averageScore") else null,
            season = obj.optString("season").takeIf { it.isNotBlank() && it != "null" },
            seasonYear = if (obj.has("seasonYear") && !obj.isNull("seasonYear")) obj.optInt("seasonYear") else null,
            episodes = if (obj.has("episodes") && !obj.isNull("episodes")) obj.optInt("episodes") else null,
            durationMinutes = if (obj.has("duration") && !obj.isNull("duration")) obj.optInt("duration") else null,
            isAdult = obj.optBoolean("isAdult", false),
            studios = studios,
            characters = characters,
            relations = relations,
            recommendations = recommendations,
            nextAiring = nextAiring
        )
    }

    private fun JSONArray?.toStringList(): List<String> {
        if (this == null) return emptyList()
        return buildList {
            for (i in 0 until length()) {
                val s = optString(i).trim()
                if (s.isNotEmpty() && s != "null") add(s)
            }
        }
    }

    private fun normalizeTitle(raw: String): String =
        raw.lowercase()
            .replace(Regex("[^a-z0-9\\s]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()

    private fun normalizeFormat(raw: String?): String? {
        if (raw.isNullOrBlank()) return null
        val upper = raw.uppercase()
        return when {
            upper.contains("MOVIE") -> "MOVIE"
            upper.contains("OVA") -> "OVA"
            upper.contains("ONA") -> "ONA"
            upper.contains("SPECIAL") -> "SPECIAL"
            upper.contains("ANIME") || upper.contains("TV") -> "TV"
            else -> null
        }
    }

    companion object {
        private const val ENDPOINT = "https://graphql.anilist.co"
        private val JSON_MEDIA_TYPE = "application/json; charset=utf-8".toMediaType()
        // Conservative ~28 req/min spacing aligned with AniList's reduced 30 req/min limit
        private const val MIN_REQUEST_INTERVAL_MS = 2_100L
        private const val TTL_FEED_MS = 60 * 60_000L
        private const val TTL_SCHEDULE_MS = 30 * 60_000L
        private const val TTL_DETAILS_MS = 6 * 60 * 60_000L
        private const val TTL_SUGGESTIONS_MS = 10 * 60_000L
        private const val TTL_METADATA_MS = 7 * 24 * 60 * 60_000L
    }
}
