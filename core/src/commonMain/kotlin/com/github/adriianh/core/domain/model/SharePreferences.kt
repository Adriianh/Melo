package com.github.adriianh.core.domain.model

import kotlinx.datetime.TimeZone
import kotlinx.datetime.number
import kotlinx.datetime.toLocalDateTime
import kotlinx.serialization.Serializable
import kotlin.time.Clock
import kotlin.time.Instant

data class ShareDateParts(
    val year: Int,
    val month: Int,
    val day: Int,
)

fun resolveShareDateParts(
    epochMs: Long,
    useUtc: Boolean = false,
): ShareDateParts {
    val tz = if (useUtc) TimeZone.UTC else TimeZone.currentSystemDefault()
    val date = Instant.fromEpochMilliseconds(epochMs).toLocalDateTime(tz).date
    return ShareDateParts(year = date.year, month = date.month.number, day = date.day)
}

fun resolveShareCurrentDate(
    clock: Clock = Clock.System,
    useUtc: Boolean = false,
): CurrentStatsDate {
    val tz = if (useUtc) TimeZone.UTC else TimeZone.currentSystemDefault()
    val date = clock.now().toLocalDateTime(tz).date
    return CurrentStatsDate(year = date.year, monthNumber = date.month.number, dayOfMonth = date.day)
}

@Serializable
enum class ShareCardFormat(
    val widthPx: Int,
    val heightPx: Int,
    val widthDp: Int,
    val heightDp: Int,
    val slug: String,
) {
    STORY_9_16(widthPx = 1080, heightPx = 1920, widthDp = 360, heightDp = 640, slug = "9x16"),
    SQUARE_1_1(widthPx = 1080, heightPx = 1080, widthDp = 360, heightDp = 360, slug = "1x1"),
    LANDSCAPE_16_9(widthPx = 1920, heightPx = 1080, widthDp = 640, heightDp = 360, slug = "16x9"),
}

@Serializable
enum class ShareCardStyle {
    COVER,
    DARK,
    MINIMAL,
}

@Serializable
enum class ShareEntityField(
    val isPersonal: Boolean,
) {
    PLAYS(false),
    HOURS(false),
    RANK_POSITION(false),
    TOP_TRACKS(false),
    MONTHLY_CHART(false),
    SINCE_MONTH(false),
    ALBUM_COVERAGE(false),
    PLAYLIST_TRACK_COUNT(false),
    PLAYLIST_SHARE_PERCENT(false),
    SONG_COMPLETION(false),
    PLAYLIST_PEAK_DAYS(false),
    EXACT_DATE(true),
    RECORD_DAY(true),
    PEAK_HOUR(true),
    ARTIST_STREAK(true),
    USERNAME(true),
    ;

    companion object {
        fun availableFor(tab: RankingTab): List<ShareEntityField> =
            when (tab) {
                RankingTab.ARTISTS ->
                    listOf(
                        PLAYS,
                        HOURS,
                        RANK_POSITION,
                        TOP_TRACKS,
                        MONTHLY_CHART,
                        SINCE_MONTH,
                        EXACT_DATE,
                        RECORD_DAY,
                        PEAK_HOUR,
                        ARTIST_STREAK,
                        USERNAME,
                    )

                RankingTab.ALBUMS ->
                    listOf(
                        PLAYS,
                        HOURS,
                        ALBUM_COVERAGE,
                        TOP_TRACKS,
                        RANK_POSITION,
                        SINCE_MONTH,
                        EXACT_DATE,
                        RECORD_DAY,
                        USERNAME,
                    )

                RankingTab.SONGS ->
                    listOf(
                        PLAYS,
                        HOURS,
                        RANK_POSITION,
                        SONG_COMPLETION,
                        MONTHLY_CHART,
                        SINCE_MONTH,
                        EXACT_DATE,
                        RECORD_DAY,
                        PEAK_HOUR,
                        USERNAME,
                    )

                RankingTab.PLAYLISTS ->
                    listOf(
                        HOURS,
                        PLAYLIST_TRACK_COUNT,
                        TOP_TRACKS,
                        PLAYLIST_SHARE_PERCENT,
                        PLAYLIST_PEAK_DAYS,
                        RANK_POSITION,
                        USERNAME,
                    )
            }

        fun defaultSelectedFor(tab: RankingTab): Set<ShareEntityField> =
            availableFor(tab)
                .filterNot { it.isPersonal }
                .toSet()
    }
}

@Serializable
data class SharePreferences(
    val cardFormat: ShareCardFormat = ShareCardFormat.STORY_9_16,
    val cardStyle: ShareCardStyle = ShareCardStyle.COVER,
    val rankingTopCount: Int = 5,
    val rankingSort: RankingSort = RankingSort.MINUTES,
    val rankingShowUsername: Boolean = false,
    val qrIncludeLogo: Boolean = true,
    val entityFieldSelections: Map<String, Set<ShareEntityField>> = emptyMap(),
) {
    fun selectedFieldsFor(tab: RankingTab): Set<ShareEntityField> {
        val available = ShareEntityField.availableFor(tab).toSet()
        val stored = entityFieldSelections[tab.name]
        return if (stored != null) {
            stored.intersect(available)
        } else {
            ShareEntityField.defaultSelectedFor(tab)
        }
    }

    fun withSelectedFields(
        tab: RankingTab,
        fields: Set<ShareEntityField>,
    ): SharePreferences {
        val available = ShareEntityField.availableFor(tab).toSet()
        val updated = entityFieldSelections.toMutableMap()
        updated[tab.name] = fields.intersect(available)
        return copy(entityFieldSelections = updated)
    }
}
