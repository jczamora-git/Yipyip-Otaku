package com.jeiziproductions.yipyip.otaku.core.provider

import com.jeiziproductions.yipyip.otaku.core.model.AnimeDetails
import com.jeiziproductions.yipyip.otaku.core.model.AnimeEpisode
import com.jeiziproductions.yipyip.otaku.core.model.AnimeSummary
import com.jeiziproductions.yipyip.otaku.core.model.MediaPage
import com.jeiziproductions.yipyip.otaku.core.model.SourceDescriptor
import com.jeiziproductions.yipyip.otaku.core.model.StreamCandidate

/**
 * Independent anime provider contract used by [com.jeiziproductions.yipyip.otaku.core.routing.SourceRouter].
 */
interface AnimeSourceProvider {
    val descriptor: SourceDescriptor

    suspend fun searchAnime(query: String, page: Int = 1): MediaPage<AnimeSummary>

    suspend fun quickSearchAnime(query: String): List<AnimeSummary> = emptyList()

    suspend fun getPopularAnime(page: Int = 1): MediaPage<AnimeSummary> {
        throw UnsupportedOperationException("${descriptor.name} does not support popular listings")
    }

    suspend fun getLatestAnime(page: Int = 1): MediaPage<AnimeSummary> {
        throw UnsupportedOperationException("${descriptor.name} does not support latest listings")
    }

    suspend fun getAnimeDetails(anime: AnimeSummary): AnimeDetails

    suspend fun getEpisodes(anime: AnimeSummary): List<AnimeEpisode>

    suspend fun getEpisodeInfo(episode: AnimeEpisode): AnimeEpisode = episode

    suspend fun resolveStreams(episode: AnimeEpisode): List<StreamCandidate>
}
