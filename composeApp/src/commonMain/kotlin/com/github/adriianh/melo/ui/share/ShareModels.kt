@file:Suppress("TooManyFunctions")

package com.github.adriianh.melo.ui.share

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import com.github.adriianh.core.domain.model.AlbumStatsDetail
import com.github.adriianh.core.domain.model.ArtistStatsDetail
import com.github.adriianh.core.domain.model.CurrentStatsDate
import com.github.adriianh.core.domain.model.DEFAULT_SHARE_CUSTOM_COLOR_ARGB
import com.github.adriianh.core.domain.model.PlaylistStatsDetail
import com.github.adriianh.core.domain.model.RankingPageData
import com.github.adriianh.core.domain.model.RankingSort
import com.github.adriianh.core.domain.model.RankingTab
import com.github.adriianh.core.domain.model.RecordDayStat
import com.github.adriianh.core.domain.model.ShareCardFormat
import com.github.adriianh.core.domain.model.ShareCardLinkOverlay
import com.github.adriianh.core.domain.model.ShareCardStyle
import com.github.adriianh.core.domain.model.ShareEntityField
import com.github.adriianh.core.domain.model.SongStatsDetail
import com.github.adriianh.core.domain.model.StatsPeriod
import com.github.adriianh.core.domain.model.resolveShareDateParts
import com.github.adriianh.melo.ui.stats.formatGroupedInt
import com.github.adriianh.melo.util.AccentColorExtractor
import com.github.adriianh.melo.util.AccentPalette

enum class ShareTab {
    CARD,
    LINK,
    QR,
}

enum class ShareCardMode {
    RANKING,
    ENTITY,
}

enum class ShareExportAction {
    SHARE,
    SAVE,
    COPY,
}

sealed interface ShareDialogRequest {
    val period: StatsPeriod

    data class Ranking(
        val tab: RankingTab,
        override val period: StatsPeriod,
        val sort: RankingSort = RankingSort.MINUTES,
        val allowCategorySwitch: Boolean = false,
    ) : ShareDialogRequest

    data class Entity(
        val tab: RankingTab,
        val entityId: String,
        val title: String,
        val subtitle: String = "",
        val artworkUrl: String? = null,
        override val period: StatsPeriod,
        val rank: Int? = null,
        val totalAlbumTracks: Int? = null,
        val totalPlaylistTracks: Int? = null,
        val publicUrl: String? = null,
        val preferLinkTab: Boolean = false,
    ) : ShareDialogRequest
}

sealed interface ShareEntityDetail {
    val tab: RankingTab
    val title: String
    val subtitle: String
    val artworkUrl: String?

    data class Song(
        val detail: SongStatsDetail,
    ) : ShareEntityDetail {
        override val tab: RankingTab = RankingTab.SONGS
        override val title: String = detail.title
        override val subtitle: String = detail.artistName
        override val artworkUrl: String? = detail.artworkUrl
    }

    data class Album(
        val detail: AlbumStatsDetail,
    ) : ShareEntityDetail {
        override val tab: RankingTab = RankingTab.ALBUMS
        override val title: String = detail.title
        override val subtitle: String = detail.artistName
        override val artworkUrl: String? = detail.artworkUrl
    }

    data class Artist(
        val detail: ArtistStatsDetail,
    ) : ShareEntityDetail {
        override val tab: RankingTab = RankingTab.ARTISTS
        override val title: String = detail.artistName
        override val subtitle: String = ""
        override val artworkUrl: String? = detail.artworkUrl
    }

    data class Playlist(
        val detail: PlaylistStatsDetail,
        val fallbackTitle: String = "",
    ) : ShareEntityDetail {
        override val tab: RankingTab = RankingTab.PLAYLISTS
        override val title: String = detail.playlistName?.takeIf { it.isNotBlank() } ?: fallbackTitle
        override val subtitle: String = ""
        override val artworkUrl: String? = detail.artworkUrl
    }
}

data class ShareCardTheme(
    val gradientTop: Color,
    val gradientMid: Color,
    val gradientBottom: Color,
    val glowColor: Color,
    val onSurface: Color,
    val onSurfaceSecondary: Color,
    val onSurfaceMuted: Color,
    val accent: Color,
    val onAccent: Color,
    val cardSurface: Color,
    val barTrack: Color,
    val border: Color,
    val isLight: Boolean,
)

enum class ShareFeedbackKind {
    INFO,
    ERROR,
}

enum class ShareFeedbackMessage {
    IMAGE_SHARED,
    IMAGE_SAVED,
    IMAGE_COPIED,
    IMAGE_COPY_FAILED,
    IMAGE_EXPORT_FAILED,
    LINK_COPIED,
    LINK_OPEN_FAILED,
}

data class ShareFeedback(
    val message: ShareFeedbackMessage,
    val kind: ShareFeedbackKind = ShareFeedbackKind.INFO,
)

data class ShareExportRequest(
    val id: Long,
    val action: ShareExportAction,
    val targetTab: ShareTab,
    val fileName: String,
    val format: ShareCardFormat,
)

data class ShareUiState(
    val request: ShareDialogRequest? = null,
    val activeTab: ShareTab = ShareTab.CARD,
    val cardMode: ShareCardMode = ShareCardMode.RANKING,
    val selectedTab: RankingTab = RankingTab.ARTISTS,
    val allowCategorySwitch: Boolean = false,
    val period: StatsPeriod = StatsPeriod.AllTime,
    val currentDate: CurrentStatsDate = CurrentStatsDate(2026, 1, 1),
    val useUtcDates: Boolean = false,
    val format: ShareCardFormat = ShareCardFormat.STORY_9_16,
    val style: ShareCardStyle = ShareCardStyle.COVER,
    val customColorArgb: Long = DEFAULT_SHARE_CUSTOM_COLOR_ARGB,
    val linkOverlay: ShareCardLinkOverlay = ShareCardLinkOverlay.NONE,
    val rankingTopCount: Int = 5,
    val rankingSort: RankingSort = RankingSort.MINUTES,
    val rankingShowUsername: Boolean = false,
    val qrIncludeLogo: Boolean = true,
    val selectedEntityFields: Set<ShareEntityField> = emptySet(),
    val rankingPage: RankingPageData? = null,
    val entityDetail: ShareEntityDetail? = null,
    val entityRank: Int? = null,
    val accountHandle: String? = null,
    val preloadedArtworks: Map<String, ImageBitmap> = emptyMap(),
    val artworksLoading: Boolean = false,
    val coverPalette: AccentPalette = AccentColorExtractor.fallback,
    val isLoading: Boolean = false,
    val isExporting: Boolean = false,
    val pendingExport: ShareExportRequest? = null,
    val feedback: ShareFeedback? = null,
    val reduceMotion: Boolean = false,
) {
    val hasEntity: Boolean
        get() = request is ShareDialogRequest.Entity

    val entityRequest: ShareDialogRequest.Entity?
        get() = request as? ShareDialogRequest.Entity

    val publicUrl: String?
        get() = entityRequest?.publicUrl?.takeIf { it.isNotBlank() }

    val displayTitle: String
        get() =
            entityDetail?.title?.takeIf { it.isNotBlank() }
                ?: entityRequest?.title.orEmpty()

    val displaySubtitle: String
        get() =
            entityDetail?.subtitle?.takeIf { it.isNotBlank() }
                ?: entityRequest?.subtitle.orEmpty()

    val heroArtworkUrl: String?
        get() =
            when {
                cardMode == ShareCardMode.ENTITY ->
                    entityDetail?.artworkUrl ?: entityRequest?.artworkUrl
                else ->
                    rankingPage?.entries?.firstOrNull()?.artworkUrl
            }

    val availableEntityFields: List<ShareEntityField>
        get() = ShareEntityField.availableFor(tab = selectedTab, format = format)

    val disabledEntityFields: Set<ShareEntityField>
        get() = computeDisabledFields()

    val effectiveSelectedFields: Set<ShareEntityField>
        get() = selectedEntityFields.intersect(availableEntityFields.toSet()) - disabledEntityFields

    val isZeroFieldsSelected: Boolean
        get() =
            activeTab == ShareTab.CARD &&
                cardMode == ShareCardMode.ENTITY &&
                !isLoading &&
                effectiveSelectedFields.isEmpty()

    val canExport: Boolean
        get() =
            when {
                isLoading || isExporting -> false
                activeTab == ShareTab.QR -> publicUrl != null
                activeTab == ShareTab.LINK -> publicUrl != null
                cardMode == ShareCardMode.RANKING ->
                    rankingPage?.entries?.isNotEmpty() == true
                else ->
                    entityDetail != null && effectiveSelectedFields.isNotEmpty()
            }

    val effectiveLinkOverlay: ShareCardLinkOverlay
        get() =
            if (cardMode == ShareCardMode.ENTITY && !publicUrl.isNullOrBlank()) {
                linkOverlay
            } else {
                ShareCardLinkOverlay.NONE
            }

    val cardTheme: ShareCardTheme
        get() =
            ShareCardPalette.resolve(
                style = style,
                coverPalette = coverPalette,
                customColor = Color(customColorArgb),
            )

    fun cardThemeWithAccent(dynamicAccent: Color): ShareCardTheme =
        ShareCardPalette.resolve(
            style = style,
            coverPalette = coverPalette,
            dynamicAccent = dynamicAccent,
            customColor = Color(customColorArgb),
        )

    private fun computeDisabledFields(): Set<ShareEntityField> {
        val disabled = mutableSetOf<ShareEntityField>()
        if (entityRank == null) disabled += ShareEntityField.RANK_POSITION
        if (accountHandle.isNullOrBlank()) disabled += ShareEntityField.USERNAME
        when (val detail = entityDetail) {
            is ShareEntityDetail.Artist -> addArtistDisabledFields(detail, disabled)
            is ShareEntityDetail.Album -> addAlbumDisabledFields(detail, disabled)
            is ShareEntityDetail.Song -> addSongDisabledFields(detail, disabled)
            is ShareEntityDetail.Playlist -> addPlaylistDisabledFields(detail, disabled)
            null -> Unit
        }
        return disabled
    }
}

private fun addArtistDisabledFields(
    artist: ShareEntityDetail.Artist,
    target: MutableSet<ShareEntityField>,
) {
    val d = artist.detail
    if (d.topTracks.isEmpty()) target += ShareEntityField.TOP_TRACKS
    if (d.timeByMonth.none { it.totalMs > 0L }) target += ShareEntityField.MONTHLY_CHART
    if (d.discoveryDateUtc == null) {
        target += ShareEntityField.SINCE_MONTH
        target += ShareEntityField.EXACT_DATE
    }
    if (d.recordDay == null) target += ShareEntityField.RECORD_DAY
    if (d.peakHour == null) target += ShareEntityField.PEAK_HOUR
    if (d.longestStreak.days < 2) target += ShareEntityField.ARTIST_STREAK
}

private fun addAlbumDisabledFields(
    album: ShareEntityDetail.Album,
    target: MutableSet<ShareEntityField>,
) {
    val d = album.detail
    if (d.topTracks.isEmpty()) target += ShareEntityField.TOP_TRACKS
    if (d.firstPlayedUtc == null) {
        target += ShareEntityField.SINCE_MONTH
        target += ShareEntityField.EXACT_DATE
    }
    if (d.recordDay == null) target += ShareEntityField.RECORD_DAY
    if (d.listenedTrackCount <= 0) target += ShareEntityField.ALBUM_COVERAGE
}

private fun addSongDisabledFields(
    song: ShareEntityDetail.Song,
    target: MutableSet<ShareEntityField>,
) {
    val d = song.detail
    if (d.timeByMonth.none { it.totalMs > 0L }) target += ShareEntityField.MONTHLY_CHART
    if (d.firstPlayedUtc == null) {
        target += ShareEntityField.SINCE_MONTH
        target += ShareEntityField.EXACT_DATE
    }
    if (d.recordDay == null) target += ShareEntityField.RECORD_DAY
    if (d.peakHour == null) target += ShareEntityField.PEAK_HOUR
    if (d.completionRate <= 0f) target += ShareEntityField.SONG_COMPLETION
}

private fun addPlaylistDisabledFields(
    playlist: ShareEntityDetail.Playlist,
    target: MutableSet<ShareEntityField>,
) {
    val d = playlist.detail
    if (d.topTracks.isEmpty()) target += ShareEntityField.TOP_TRACKS
    if (d.totalPlaylistTracks <= 0 && d.distinctTracksPlayed <= 0) {
        target += ShareEntityField.PLAYLIST_TRACK_COUNT
    }
    if (d.peakWeekdays.isEmpty()) target += ShareEntityField.PLAYLIST_PEAK_DAYS
}

internal fun sanitizeShareFileSlug(raw: String): String {
    val lowered = raw.trim().lowercase()
    val mapped =
        buildString {
            lowered.forEach { ch ->
                when (ch) {
                    'á', 'à', 'ä', 'â' -> append('a')
                    'é', 'è', 'ë', 'ê' -> append('e')
                    'í', 'ì', 'ï', 'î' -> append('i')
                    'ó', 'ò', 'ö', 'ô' -> append('o')
                    'ú', 'ù', 'ü', 'û' -> append('u')
                    'ñ' -> append('n')
                    in 'a'..'z', in '0'..'9' -> append(ch)
                    else -> append('-')
                }
            }
        }
    val collapsed = mapped.replace(Regex("-+"), "-").trim('-')
    return collapsed.take(36).ifBlank { "melo" }
}

internal fun formatShareSinceMonth(
    epochMs: Long,
    useUtc: Boolean,
    shortMonths: List<String>,
): String {
    val parts = resolveShareDateParts(epochMs, useUtc)
    val monthLabel = shortMonths.getOrNull(parts.month - 1)?.lowercase().orEmpty()
    return if (monthLabel.isNotBlank()) "$monthLabel ${parts.year}" else parts.year.toString()
}

internal fun formatShareExactDate(
    epochMs: Long,
    useUtc: Boolean,
    shortMonths: List<String>,
): String {
    val parts = resolveShareDateParts(epochMs, useUtc)
    val monthLabel = shortMonths.getOrNull(parts.month - 1)?.lowercase().orEmpty()
    return if (monthLabel.isNotBlank()) {
        "${parts.day} $monthLabel ${parts.year}"
    } else {
        "${parts.year}-${parts.month.toString().padStart(2, '0')}-${parts.day.toString().padStart(2, '0')}"
    }
}

internal fun formatShareRecordDayDate(
    recordDay: RecordDayStat,
    shortMonths: List<String>,
): String {
    val parts = recordDay.localDateIso.split("-")
    if (parts.size < 3) return recordDay.localDateIso
    val monthIdx = (parts[1].toIntOrNull() ?: 1) - 1
    val day = parts[2].toIntOrNull() ?: 1
    val month = shortMonths.getOrNull(monthIdx)?.lowercase().orEmpty()
    return if (month.isNotBlank()) "$day $month" else recordDay.localDateIso
}

internal fun formatShareHours(totalMs: Long): String {
    val safeMs = totalMs.coerceAtLeast(0L)
    val totalMinutes = safeMs / 60_000L
    val hours = totalMinutes / 60L
    return when {
        hours >= 10L -> "${formatGroupedInt(hours.toInt())} h"
        hours >= 1L -> {
            val tenths = ((safeMs * 10L) / 3_600_000L).toInt()
            val whole = tenths / 10
            val frac = tenths % 10
            if (frac == 0) "$whole h" else "$whole.$frac h"
        }
        else -> "${totalMinutes.coerceAtLeast(if (safeMs > 0L) 1L else 0L)} min"
    }
}
