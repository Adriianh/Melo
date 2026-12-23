@file:Suppress(
    "FunctionNaming",
    "LongMethod",
    "LongParameterList",
    "TooManyFunctions",
    "ktlint:standard:function-naming",
)

package com.github.adriianh.melo.ui.share

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.github.adriianh.core.domain.model.RankingSort
import com.github.adriianh.core.domain.model.RankingTab
import com.github.adriianh.core.domain.model.ShareCardFormat
import com.github.adriianh.core.domain.model.ShareCardLinkOverlay
import com.github.adriianh.core.domain.model.ShareCardStyle
import com.github.adriianh.core.domain.model.ShareEntityField
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.share_field_album_coverage
import com.github.adriianh.melo.resources.share_field_album_top_tracks
import com.github.adriianh.melo.resources.share_field_artist_streak
import com.github.adriianh.melo.resources.share_field_exact_date
import com.github.adriianh.melo.resources.share_field_hours
import com.github.adriianh.melo.resources.share_field_monthly_chart
import com.github.adriianh.melo.resources.share_field_monthly_chart_short
import com.github.adriianh.melo.resources.share_field_peak_hour
import com.github.adriianh.melo.resources.share_field_playlist_peak_days
import com.github.adriianh.melo.resources.share_field_playlist_share
import com.github.adriianh.melo.resources.share_field_playlist_top_tracks
import com.github.adriianh.melo.resources.share_field_playlist_tracks
import com.github.adriianh.melo.resources.share_field_plays
import com.github.adriianh.melo.resources.share_field_rank
import com.github.adriianh.melo.resources.share_field_rank_short
import com.github.adriianh.melo.resources.share_field_record_day
import com.github.adriianh.melo.resources.share_field_since_month
import com.github.adriianh.melo.resources.share_field_since_month_short
import com.github.adriianh.melo.resources.share_field_song_completion
import com.github.adriianh.melo.resources.share_field_song_plays
import com.github.adriianh.melo.resources.share_field_top_tracks
import com.github.adriianh.melo.resources.share_field_top_tracks_short
import com.github.adriianh.melo.resources.share_mode_entity
import com.github.adriianh.melo.resources.share_mode_ranking
import com.github.adriianh.melo.resources.share_option_metric_minutes
import com.github.adriianh.melo.resources.share_option_metric_plays
import com.github.adriianh.melo.resources.share_option_top_3
import com.github.adriianh.melo.resources.share_option_top_5
import com.github.adriianh.melo.resources.share_option_username
import com.github.adriianh.melo.resources.share_option_username_sign_in
import com.github.adriianh.melo.resources.share_ranking_cat_albums
import com.github.adriianh.melo.resources.share_ranking_cat_artists
import com.github.adriianh.melo.resources.share_ranking_cat_playlists
import com.github.adriianh.melo.resources.share_ranking_cat_songs
import com.github.adriianh.melo.resources.share_section_category
import com.github.adriianh.melo.resources.share_section_format
import com.github.adriianh.melo.resources.share_section_link_overlay
import com.github.adriianh.melo.resources.share_section_metric
import com.github.adriianh.melo.resources.share_section_personal_desktop
import com.github.adriianh.melo.resources.share_section_style
import com.github.adriianh.melo.resources.share_section_top_count
import com.github.adriianh.melo.resources.share_section_what_to_share
import com.github.adriianh.melo.resources.share_section_what_to_show
import com.github.adriianh.melo.ui.share.cards.ShareCardArtworkTile
import com.github.adriianh.melo.ui.share.cards.rankingCategoryShape
import com.github.adriianh.melo.ui.share.tabs.shareEntityTypeLabel
import com.github.adriianh.melo.util.MeloType
import org.jetbrains.compose.resources.stringResource

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ShareCardOptionsPanel(
    state: ShareUiState,
    compact: Boolean,
    onSelectCardMode: (ShareCardMode) -> Unit,
    onSelectCategory: (RankingTab) -> Unit,
    onSelectTopCount: (Int) -> Unit,
    onSelectSort: (RankingSort) -> Unit,
    onToggleRankingUsername: () -> Unit,
    onSelectFormat: (ShareCardFormat) -> Unit,
    onSelectStyle: (ShareCardStyle) -> Unit,
    onSelectCustomColor: (Long) -> Unit,
    onSelectLinkOverlay: (ShareCardLinkOverlay) -> Unit,
    entityOptionsContent: (@Composable () -> Unit)? = null,
) {
    val minTouch = if (compact) 48.dp else 44.dp

    if (state.hasEntity) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            if (!compact) {
                ShareSectionLabel(text = stringResource(Res.string.share_section_what_to_share))
            }
            ShareSegmentedControl(
                options =
                    listOf(
                        ShareSegmentOption(ShareCardMode.RANKING, stringResource(Res.string.share_mode_ranking)),
                        ShareSegmentOption(ShareCardMode.ENTITY, stringResource(Res.string.share_mode_entity)),
                    ),
                selected = state.cardMode,
                onSelect = onSelectCardMode,
                modifier = Modifier.fillMaxWidth(),
                minHeight = minTouch,
            )
        }
    }

    if (state.cardMode == ShareCardMode.RANKING) {
        RankingOptionsSection(
            state = state,
            compact = compact,
            minTouch = minTouch,
            onSelectCategory = onSelectCategory,
            onSelectTopCount = onSelectTopCount,
            onSelectSort = onSelectSort,
            onToggleRankingUsername = onToggleRankingUsername,
        )
    } else {
        entityOptionsContent?.invoke()
    }

    ShareFormatAndStyleRow(
        format = state.format,
        style = state.style,
        compact = compact,
        minTouch = minTouch,
        onSelectFormat = onSelectFormat,
        onSelectStyle = onSelectStyle,
    )

    if (state.style == ShareCardStyle.CUSTOM) {
        ShareCustomColorPicker(
            selectedArgb = state.customColorArgb,
            onSelectColor = onSelectCustomColor,
        )
    }

    if (state.cardMode == ShareCardMode.ENTITY && !state.publicUrl.isNullOrBlank()) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            ShareSectionLabel(text = stringResource(Res.string.share_section_link_overlay))
            ShareLinkOverlaySelector(
                selected = state.linkOverlay,
                onSelect = onSelectLinkOverlay,
                modifier = Modifier.fillMaxWidth(),
                minHeight = minTouch,
            )
        }
    }
}

@Composable
private fun ShareFormatAndStyleRow(
    format: ShareCardFormat,
    style: ShareCardStyle,
    compact: Boolean,
    minTouch: Dp,
    onSelectFormat: (ShareCardFormat) -> Unit,
    onSelectStyle: (ShareCardStyle) -> Unit,
) {
    if (compact) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ShareSectionLabel(text = stringResource(Res.string.share_section_format))
                ShareFormatSelector(
                    selected = format,
                    onSelect = onSelectFormat,
                    modifier = Modifier.fillMaxWidth(),
                    minHeight = minTouch,
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ShareSectionLabel(text = stringResource(Res.string.share_section_style))
                ShareStyleSelector(
                    selected = style,
                    onSelect = onSelectStyle,
                    modifier = Modifier.fillMaxWidth(),
                    minHeight = minTouch,
                )
            }
        }
    } else {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(
                modifier = Modifier.weight(0.36f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ShareSectionLabel(text = stringResource(Res.string.share_section_format))
                ShareFormatSelector(
                    selected = format,
                    onSelect = onSelectFormat,
                    modifier = Modifier.fillMaxWidth(),
                    minHeight = minTouch,
                )
            }
            Column(
                modifier = Modifier.weight(0.64f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ShareSectionLabel(text = stringResource(Res.string.share_section_style))
                ShareStyleSelector(
                    selected = style,
                    onSelect = onSelectStyle,
                    modifier = Modifier.fillMaxWidth(),
                    minHeight = minTouch,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RankingOptionsSection(
    state: ShareUiState,
    compact: Boolean,
    minTouch: Dp,
    onSelectCategory: (RankingTab) -> Unit,
    onSelectTopCount: (Int) -> Unit,
    onSelectSort: (RankingSort) -> Unit,
    onToggleRankingUsername: () -> Unit,
) {
    var personalExpanded by remember { mutableStateOf(false) }
    val hasAccount = !state.accountHandle.isNullOrBlank()

    if (state.allowCategorySwitch) {
        RankingCategorySelector(
            selected = state.selectedTab,
            compact = compact,
            minTouch = minTouch,
            onSelectCategory = onSelectCategory,
        )
    }

    if (compact) {
        Column(
            modifier = Modifier.fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ShareSectionLabel(text = stringResource(Res.string.share_section_top_count))
                ShareSegmentedControl(
                    options =
                        listOf(
                            ShareSegmentOption(3, stringResource(Res.string.share_option_top_3)),
                            ShareSegmentOption(5, stringResource(Res.string.share_option_top_5)),
                        ),
                    selected = state.rankingTopCount,
                    onSelect = onSelectTopCount,
                    modifier = Modifier.fillMaxWidth(),
                    minHeight = minTouch,
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ShareSectionLabel(text = stringResource(Res.string.share_section_metric))
                ShareSegmentedControl(
                    options =
                        listOf(
                            ShareSegmentOption(
                                RankingSort.MINUTES,
                                stringResource(Res.string.share_option_metric_minutes),
                            ),
                            ShareSegmentOption(
                                RankingSort.PLAYS,
                                stringResource(Res.string.share_option_metric_plays),
                            ),
                        ),
                    selected = state.rankingSort,
                    onSelect = onSelectSort,
                    modifier = Modifier.fillMaxWidth(),
                    minHeight = minTouch,
                    showCheckmark = false,
                )
            }
        }
    } else {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Column(
                modifier = Modifier.weight(0.38f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ShareSectionLabel(text = stringResource(Res.string.share_section_top_count))
                ShareSegmentedControl(
                    options =
                        listOf(
                            ShareSegmentOption(3, stringResource(Res.string.share_option_top_3)),
                            ShareSegmentOption(5, stringResource(Res.string.share_option_top_5)),
                        ),
                    selected = state.rankingTopCount,
                    onSelect = onSelectTopCount,
                    modifier = Modifier.fillMaxWidth(),
                    minHeight = minTouch,
                    showCheckmark = false,
                )
            }
            Column(
                modifier = Modifier.weight(0.62f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ShareSectionLabel(text = stringResource(Res.string.share_section_metric))
                ShareSegmentedControl(
                    options =
                        listOf(
                            ShareSegmentOption(
                                RankingSort.MINUTES,
                                stringResource(Res.string.share_option_metric_minutes),
                            ),
                            ShareSegmentOption(
                                RankingSort.PLAYS,
                                stringResource(Res.string.share_option_metric_plays),
                            ),
                        ),
                    selected = state.rankingSort,
                    onSelect = onSelectSort,
                    modifier = Modifier.fillMaxWidth(),
                    minHeight = minTouch,
                    showCheckmark = false,
                )
            }
        }
    }

    if (compact) {
        CompactPersonalAccordion(
            selectedCount = if (state.rankingShowUsername && hasAccount) 1 else 0,
            totalCount = 1,
            expanded = personalExpanded,
            onToggleExpanded = { personalExpanded = !personalExpanded },
        ) {
            ShareToggleChip(
                label = stringResource(Res.string.share_option_username),
                checked = state.rankingShowUsername && hasAccount,
                enabled = hasAccount,
                helperSuffix = if (!hasAccount) stringResource(Res.string.share_option_username_sign_in) else null,
                onToggle = onToggleRankingUsername,
                minHeight = minTouch,
            )
        }
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            ShareSectionLabel(text = stringResource(Res.string.share_section_personal_desktop))
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ShareToggleChip(
                    label = stringResource(Res.string.share_option_username),
                    checked = state.rankingShowUsername && hasAccount,
                    enabled = hasAccount,
                    helperSuffix = if (!hasAccount) stringResource(Res.string.share_option_username_sign_in) else null,
                    onToggle = onToggleRankingUsername,
                    minHeight = minTouch,
                )
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RankingCategorySelector(
    selected: RankingTab,
    compact: Boolean,
    minTouch: Dp,
    onSelectCategory: (RankingTab) -> Unit,
) {
    val options =
        listOf(
            ShareSegmentOption(RankingTab.SONGS, stringResource(Res.string.share_ranking_cat_songs)),
            ShareSegmentOption(RankingTab.ALBUMS, stringResource(Res.string.share_ranking_cat_albums)),
            ShareSegmentOption(RankingTab.ARTISTS, stringResource(Res.string.share_ranking_cat_artists)),
            ShareSegmentOption(RankingTab.PLAYLISTS, stringResource(Res.string.share_ranking_cat_playlists)),
        )
    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ShareSectionLabel(text = stringResource(Res.string.share_section_category))
        if (compact) {
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                options.forEach { option ->
                    ShareToggleChip(
                        label = option.label,
                        checked = option.value == selected,
                        onToggle = { onSelectCategory(option.value) },
                        minHeight = minTouch,
                    )
                }
            }
        } else {
            ShareSegmentedControl(
                options = options,
                selected = selected,
                onSelect = onSelectCategory,
                modifier = Modifier.fillMaxWidth(),
                minHeight = minTouch,
                showCheckmark = false,
            )
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun ShareEntityOptionsSection(
    state: ShareUiState,
    compact: Boolean,
    onToggleField: (ShareEntityField) -> Unit,
) {
    val minTouch = if (compact) 48.dp else 44.dp
    val available = state.availableEntityFields
    val disabled = state.disabledEntityFields
    val normalFields = available.filterNot { it.isPersonal }
    val personalFields = available.filter { it.isPersonal }
    val selectedPersonalCount = personalFields.count { it in state.effectiveSelectedFields }
    var personalExpanded by remember(state.selectedTab) { mutableStateOf(false) }

    if (!compact && state.hasEntity) {
        ShareEntityContextRow(state = state)
    }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ShareSectionLabel(text = stringResource(Res.string.share_section_what_to_show))
        FlowRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            normalFields.forEach { field ->
                val isEnabled = field !in disabled
                ShareToggleChip(
                    label = shareEntityFieldLabel(field = field, tab = state.selectedTab, compact = compact),
                    checked = field in state.selectedEntityFields && isEnabled,
                    enabled = isEnabled,
                    onToggle = { onToggleField(field) },
                    minHeight = minTouch,
                )
            }
        }
    }

    if (personalFields.isNotEmpty()) {
        if (compact) {
            CompactPersonalAccordion(
                selectedCount = selectedPersonalCount,
                totalCount = personalFields.size,
                expanded = personalExpanded,
                onToggleExpanded = { personalExpanded = !personalExpanded },
            ) {
                PersonalFieldChips(
                    fields = personalFields,
                    state = state,
                    compact = true,
                    minTouch = minTouch,
                    onToggleField = onToggleField,
                )
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ShareSectionLabel(text = stringResource(Res.string.share_section_personal_desktop))
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    verticalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                    PersonalFieldChips(
                        fields = personalFields,
                        state = state,
                        compact = false,
                        minTouch = minTouch,
                        onToggleField = onToggleField,
                    )
                }
            }
        }
    }
}

@Composable
private fun ShareEntityContextRow(state: ShareUiState) {
    Surface(
        shape = RoundedCornerShape(14.dp),
        color = ShareDialogColors.SurfaceCard,
        border = BorderStroke(1.dp, ShareDialogColors.Border),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Row(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            ShareCardArtworkTile(
                bitmap = state.heroArtworkUrl?.let { state.preloadedArtworks[it] },
                title = state.displayTitle,
                theme = state.cardTheme,
                size = 38.dp,
                shape = rankingCategoryShape(state.selectedTab),
            )
            Column(modifier = Modifier.weight(1f), verticalArrangement = Arrangement.spacedBy(1.dp)) {
                Text(
                    text = state.displayTitle,
                    style = MeloType.labelMedium.copy(fontSize = 14.sp),
                    fontWeight = FontWeight.Bold,
                    color = ShareDialogColors.TextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = "${shareEntityTypeLabel(state.selectedTab)} · ${sharePeriodDisplayLabel(state.period)}",
                    style = MeloType.labelSmall.copy(fontSize = 12.sp),
                    color = ShareDialogColors.TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun PersonalFieldChips(
    fields: List<ShareEntityField>,
    state: ShareUiState,
    compact: Boolean,
    minTouch: Dp,
    onToggleField: (ShareEntityField) -> Unit,
) {
    val disabled = state.disabledEntityFields
    fields.forEach { field ->
        val isEnabled = field !in disabled
        val helper =
            if (field == ShareEntityField.USERNAME && !isEnabled) {
                stringResource(Res.string.share_option_username_sign_in)
            } else {
                null
            }
        ShareToggleChip(
            label = shareEntityFieldLabel(field = field, tab = state.selectedTab, compact = compact),
            checked = field in state.selectedEntityFields && isEnabled,
            enabled = isEnabled,
            helperSuffix = helper,
            onToggle = { onToggleField(field) },
            minHeight = minTouch,
        )
    }
}

@Composable
private fun shareEntityFieldLabel(
    field: ShareEntityField,
    tab: RankingTab,
    compact: Boolean,
): String =
    if (field.isPersonal) {
        sharePersonalFieldLabel(field)
    } else {
        shareNormalFieldLabel(field, tab, compact)
    }

@Composable
private fun shareNormalFieldLabel(
    field: ShareEntityField,
    tab: RankingTab,
    compact: Boolean,
): String {
    val compactSensitive =
        when (field) {
            ShareEntityField.PLAYS ->
                stringResource(
                    if (tab == RankingTab.SONGS) Res.string.share_field_song_plays else Res.string.share_field_plays,
                )

            ShareEntityField.RANK_POSITION ->
                stringResource(if (compact) Res.string.share_field_rank_short else Res.string.share_field_rank)

            ShareEntityField.TOP_TRACKS -> shareTopTracksFieldLabel(tab, compact)
            ShareEntityField.MONTHLY_CHART ->
                stringResource(
                    if (compact) Res.string.share_field_monthly_chart_short else Res.string.share_field_monthly_chart,
                )

            ShareEntityField.SINCE_MONTH ->
                stringResource(
                    if (compact) Res.string.share_field_since_month_short else Res.string.share_field_since_month,
                )

            else -> null
        }
    return compactSensitive ?: shareStaticNormalFieldLabel(field)
}

@Composable
private fun shareStaticNormalFieldLabel(field: ShareEntityField): String =
    when (field) {
        ShareEntityField.HOURS -> stringResource(Res.string.share_field_hours)
        ShareEntityField.ALBUM_COVERAGE -> stringResource(Res.string.share_field_album_coverage)
        ShareEntityField.PLAYLIST_TRACK_COUNT -> stringResource(Res.string.share_field_playlist_tracks)
        ShareEntityField.SONG_COMPLETION -> stringResource(Res.string.share_field_song_completion)
        ShareEntityField.PLAYLIST_PEAK_DAYS -> stringResource(Res.string.share_field_playlist_peak_days)
        else -> stringResource(Res.string.share_field_playlist_share)
    }

@Composable
private fun shareTopTracksFieldLabel(
    tab: RankingTab,
    compact: Boolean,
): String =
    when {
        compact -> stringResource(Res.string.share_field_top_tracks_short)
        tab == RankingTab.ALBUMS -> stringResource(Res.string.share_field_album_top_tracks)
        tab == RankingTab.PLAYLISTS -> stringResource(Res.string.share_field_playlist_top_tracks)
        else -> stringResource(Res.string.share_field_top_tracks)
    }

@Composable
private fun sharePersonalFieldLabel(field: ShareEntityField): String =
    when (field) {
        ShareEntityField.EXACT_DATE -> stringResource(Res.string.share_field_exact_date)
        ShareEntityField.RECORD_DAY -> stringResource(Res.string.share_field_record_day)
        ShareEntityField.PEAK_HOUR -> stringResource(Res.string.share_field_peak_hour)
        ShareEntityField.ARTIST_STREAK -> stringResource(Res.string.share_field_artist_streak)
        else -> stringResource(Res.string.share_option_username)
    }
