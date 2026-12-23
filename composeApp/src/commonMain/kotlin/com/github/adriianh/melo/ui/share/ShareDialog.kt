@file:Suppress(
    "FunctionNaming",
    "LongMethod",
    "LongParameterList",
    "TooManyFunctions",
    "ktlint:standard:function-naming",
)

package com.github.adriianh.melo.ui.share

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.VerifiedUser
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Density
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.github.adriianh.core.domain.model.RankingSort
import com.github.adriianh.core.domain.model.RankingTab
import com.github.adriianh.core.domain.model.ShareCardFormat
import com.github.adriianh.core.domain.model.ShareEntityField
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.share_a11y_card_preview
import com.github.adriianh.melo.resources.share_a11y_close
import com.github.adriianh.melo.resources.share_action_copy
import com.github.adriianh.melo.resources.share_action_save_image
import com.github.adriianh.melo.resources.share_action_share
import com.github.adriianh.melo.resources.share_dialog_title_default
import com.github.adriianh.melo.resources.share_dialog_title_entity
import com.github.adriianh.melo.resources.share_dialog_title_ranking
import com.github.adriianh.melo.resources.share_feedback_copy_failed
import com.github.adriianh.melo.resources.share_feedback_export_failed
import com.github.adriianh.melo.resources.share_feedback_image_copied
import com.github.adriianh.melo.resources.share_feedback_image_saved
import com.github.adriianh.melo.resources.share_feedback_image_shared
import com.github.adriianh.melo.resources.share_feedback_link_copied
import com.github.adriianh.melo.resources.share_feedback_link_open_failed
import com.github.adriianh.melo.resources.share_field_album_coverage
import com.github.adriianh.melo.resources.share_field_album_top_tracks
import com.github.adriianh.melo.resources.share_field_exact_date
import com.github.adriianh.melo.resources.share_field_hours
import com.github.adriianh.melo.resources.share_field_monthly_chart
import com.github.adriianh.melo.resources.share_field_monthly_chart_short
import com.github.adriianh.melo.resources.share_field_peak_hour
import com.github.adriianh.melo.resources.share_field_playlist_share
import com.github.adriianh.melo.resources.share_field_playlist_top_tracks
import com.github.adriianh.melo.resources.share_field_playlist_tracks
import com.github.adriianh.melo.resources.share_field_plays
import com.github.adriianh.melo.resources.share_field_rank
import com.github.adriianh.melo.resources.share_field_rank_short
import com.github.adriianh.melo.resources.share_field_record_day
import com.github.adriianh.melo.resources.share_field_since_month
import com.github.adriianh.melo.resources.share_field_since_month_short
import com.github.adriianh.melo.resources.share_field_song_plays
import com.github.adriianh.melo.resources.share_field_top_tracks
import com.github.adriianh.melo.resources.share_field_top_tracks_short
import com.github.adriianh.melo.resources.share_footer_local_notice
import com.github.adriianh.melo.resources.share_mode_entity
import com.github.adriianh.melo.resources.share_mode_ranking
import com.github.adriianh.melo.resources.share_option_metric_minutes
import com.github.adriianh.melo.resources.share_option_metric_plays
import com.github.adriianh.melo.resources.share_option_top_3
import com.github.adriianh.melo.resources.share_option_top_5
import com.github.adriianh.melo.resources.share_option_username
import com.github.adriianh.melo.resources.share_option_username_sign_in
import com.github.adriianh.melo.resources.share_preview_caption
import com.github.adriianh.melo.resources.share_ranking_cat_albums
import com.github.adriianh.melo.resources.share_ranking_cat_artists
import com.github.adriianh.melo.resources.share_ranking_cat_playlists
import com.github.adriianh.melo.resources.share_ranking_cat_songs
import com.github.adriianh.melo.resources.share_section_category
import com.github.adriianh.melo.resources.share_section_format
import com.github.adriianh.melo.resources.share_section_metric
import com.github.adriianh.melo.resources.share_section_personal_desktop
import com.github.adriianh.melo.resources.share_section_style
import com.github.adriianh.melo.resources.share_section_top_count
import com.github.adriianh.melo.resources.share_section_what_to_share
import com.github.adriianh.melo.resources.share_section_what_to_show
import com.github.adriianh.melo.resources.share_tab_card
import com.github.adriianh.melo.resources.share_tab_link
import com.github.adriianh.melo.resources.share_tab_qr
import com.github.adriianh.melo.resources.share_zero_fields_hint
import com.github.adriianh.melo.ui.share.cards.EntityShareCard
import com.github.adriianh.melo.ui.share.cards.RankingShareCard
import com.github.adriianh.melo.ui.share.qr.QrSharePosterCard
import com.github.adriianh.melo.ui.share.tabs.ShareLinkTab
import com.github.adriianh.melo.ui.share.tabs.ShareQrTab
import com.github.adriianh.melo.ui.share.tabs.shareEntityTypeLabel
import com.github.adriianh.melo.util.MeloType
import com.github.adriianh.melo.util.rememberPlatformImageExporter
import com.github.adriianh.melo.util.rememberPlatformShareHandler
import com.github.adriianh.melo.util.rememberPlatformTextClipboard
import com.github.adriianh.melo.util.rememberPlatformUrlOpener
import org.jetbrains.compose.resources.stringResource
import org.koin.compose.viewmodel.koinViewModel

private val COMPACT_BREAKPOINT = 600.dp

@Composable
fun ShareDialogHost(viewModel: ShareViewModel = koinViewModel()) {
    val state by viewModel.uiState.collectAsState()
    if (state.request == null) return

    val imageExporter = rememberPlatformImageExporter()
    val copyText = rememberPlatformTextClipboard()
    val openUrl = rememberPlatformUrlOpener()
    val shareLinkHandler = rememberPlatformShareHandler(onCopiedToClipboard = viewModel::onLinkCopied)

    val handleCopyLink: (String) -> Unit = { url ->
        if (copyText(url)) {
            viewModel.onLinkCopied()
        }
    }
    val handleOpenLink: (String) -> Unit = { url ->
        if (!openUrl(url)) {
            viewModel.onLinkOpenFailed()
        }
    }

    val renderEntityCard: @Composable () -> Unit = {
        EntityShareCard(
            detail = state.entityDetail,
            fallbackTitle = state.displayTitle,
            period = state.period,
            currentDate = state.currentDate,
            useUtcDates = state.useUtcDates,
            rank = state.entityRank,
            fields = state.effectiveSelectedFields,
            format = state.format,
            theme = state.cardTheme,
            artworks = state.preloadedArtworks,
            accountHandle = state.accountHandle,
        )
    }

    ShareCardCaptureHost(
        request = state.pendingExport,
        artworksReady = !state.artworksLoading,
        exporter = imageExporter,
        onCompleted = viewModel::onExportCompleted,
    ) {
        ShareExportCardContent(
            state = state,
            entityCardContent = renderEntityCard,
            qrExportContent =
                state.publicUrl?.let { url ->
                    {
                        QrSharePosterCard(
                            url = url,
                            title = state.displayTitle,
                            subtitle = state.displaySubtitle,
                            includeLogo = state.qrIncludeLogo,
                            theme = state.cardTheme,
                        )
                    }
                },
        )
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isCompact = maxWidth < COMPACT_BREAKPOINT
        if (isCompact) {
            CompactShareSheet(
                state = state,
                onDismiss = viewModel::dismiss,
                onSelectTab = viewModel::selectTab,
                onSelectCardMode = viewModel::selectCardMode,
                onSelectCategory = viewModel::selectRankingCategory,
                onSelectTopCount = viewModel::selectRankingTopCount,
                onSelectSort = viewModel::selectRankingSort,
                onToggleRankingUsername = viewModel::toggleRankingUsername,
                onSelectFormat = viewModel::selectFormat,
                onSelectStyle = viewModel::selectStyle,
                onExport = viewModel::requestExport,
                linkTabContent = {
                    ShareLinkTab(
                        state = state,
                        compact = true,
                        onCopyLink = handleCopyLink,
                        onOpenLink = handleOpenLink,
                        onShareLink = shareLinkHandler,
                        onSwitchToCard = { viewModel.selectTab(ShareTab.CARD) },
                    )
                },
                qrTabContent = {
                    ShareQrTab(
                        state = state,
                        compact = true,
                        onToggleIncludeLogo = viewModel::toggleQrIncludeLogo,
                        onSwitchToCard = { viewModel.selectTab(ShareTab.CARD) },
                    )
                },
                entityOptionsContent = {
                    ShareEntityOptionsSection(
                        state = state,
                        compact = true,
                        onToggleField = viewModel::toggleEntityField,
                    )
                },
                entityCardContent = renderEntityCard,
            )
        } else {
            DesktopShareDialog(
                state = state,
                onDismiss = viewModel::dismiss,
                onSelectTab = viewModel::selectTab,
                onSelectCardMode = viewModel::selectCardMode,
                onSelectCategory = viewModel::selectRankingCategory,
                onSelectTopCount = viewModel::selectRankingTopCount,
                onSelectSort = viewModel::selectRankingSort,
                onToggleRankingUsername = viewModel::toggleRankingUsername,
                onSelectFormat = viewModel::selectFormat,
                onSelectStyle = viewModel::selectStyle,
                onExport = viewModel::requestExport,
                linkTabContent = {
                    ShareLinkTab(
                        state = state,
                        compact = false,
                        onCopyLink = handleCopyLink,
                        onOpenLink = handleOpenLink,
                        onShareLink = shareLinkHandler,
                        onSwitchToCard = { viewModel.selectTab(ShareTab.CARD) },
                    )
                },
                qrTabContent = {
                    ShareQrTab(
                        state = state,
                        compact = false,
                        onToggleIncludeLogo = viewModel::toggleQrIncludeLogo,
                        onSwitchToCard = { viewModel.selectTab(ShareTab.CARD) },
                    )
                },
                entityOptionsContent = {
                    ShareEntityOptionsSection(
                        state = state,
                        compact = false,
                        onToggleField = viewModel::toggleEntityField,
                    )
                },
                entityCardContent = renderEntityCard,
            )
        }
    }
}

@Composable
internal fun DesktopShareDialog(
    state: ShareUiState,
    onDismiss: () -> Unit,
    onSelectTab: (ShareTab) -> Unit,
    onSelectCardMode: (ShareCardMode) -> Unit,
    onSelectCategory: (RankingTab) -> Unit,
    onSelectTopCount: (Int) -> Unit,
    onSelectSort: (RankingSort) -> Unit,
    onToggleRankingUsername: () -> Unit,
    onSelectFormat: (ShareCardFormat) -> Unit,
    onSelectStyle: (com.github.adriianh.core.domain.model.ShareCardStyle) -> Unit,
    onExport: (ShareExportAction) -> Unit,
    linkTabContent: (@Composable () -> Unit)? = null,
    qrTabContent: (@Composable () -> Unit)? = null,
    entityOptionsContent: (@Composable () -> Unit)? = null,
    entityCardContent: (@Composable () -> Unit)? = null,
) {
    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(usePlatformDefaultWidth = false),
    ) {
        Surface(
            modifier =
                Modifier
                    .widthIn(max = 960.dp)
                    .fillMaxWidth(0.92f)
                    .heightIn(max = 720.dp),
            shape = RoundedCornerShape(24.dp),
            color = ShareDialogColors.Surface,
            border = BorderStroke(1.dp, ShareDialogColors.Border),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                // Header
                Row(
                    modifier =
                        Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 24.dp, vertical = 18.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween,
                ) {
                    Column(
                        modifier = Modifier.weight(1f),
                        verticalArrangement = Arrangement.spacedBy(2.dp),
                    ) {
                        Text(
                            text = shareDialogTitle(state),
                            style = MeloType.titleLarge.copy(fontSize = 20.sp),
                            fontWeight = FontWeight.Bold,
                            color = ShareDialogColors.TextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        val subtitle = shareDialogSubtitle(state)
                        if (subtitle.isNotBlank()) {
                            Text(
                                text = subtitle,
                                style = MeloType.body.copy(fontSize = 13.sp),
                                color = ShareDialogColors.TextMuted,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp),
                    ) {
                        if (state.hasEntity) {
                            ShareTabBar(
                                activeTab = state.activeTab,
                                onSelectTab = onSelectTab,
                                fillWidth = false,
                                minHeight = 40.dp,
                            )
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier.size(44.dp),
                        ) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = stringResource(Res.string.share_a11y_close),
                                tint = ShareDialogColors.TextSecondary,
                            )
                        }
                    }
                }

                HorizontalDivider(color = ShareDialogColors.Border)

                // Body
                Box(modifier = Modifier.weight(1f, fill = false).fillMaxWidth()) {
                    when (state.activeTab) {
                        ShareTab.CARD ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(24.dp),
                                horizontalArrangement = Arrangement.spacedBy(24.dp),
                            ) {
                                // Left preview column
                                Column(
                                    modifier =
                                        Modifier
                                            .width(340.dp)
                                            .clip(RoundedCornerShape(20.dp))
                                            .background(ShareDialogColors.SurfacePreviewWell)
                                            .padding(18.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally,
                                    verticalArrangement = Arrangement.spacedBy(12.dp),
                                ) {
                                    ShareCardPreviewStage(
                                        state = state,
                                        modifier = Modifier.fillMaxWidth().height(440.dp),
                                        entityCardContent = entityCardContent,
                                    )
                                    Text(
                                        text =
                                            stringResource(
                                                Res.string.share_preview_caption,
                                                state.format.widthPx,
                                                state.format.heightPx,
                                            ),
                                        style = MeloType.labelSmall.copy(fontSize = 11.sp),
                                        color = ShareDialogColors.TextMuted,
                                    )
                                }

                                // Right scrollable options column
                                Column(
                                    modifier =
                                        Modifier
                                            .weight(1f)
                                            .heightIn(max = 500.dp)
                                            .verticalScroll(rememberScrollState()),
                                    verticalArrangement = Arrangement.spacedBy(16.dp),
                                ) {
                                    ShareCardOptionsPanel(
                                        state = state,
                                        compact = false,
                                        onSelectCardMode = onSelectCardMode,
                                        onSelectCategory = onSelectCategory,
                                        onSelectTopCount = onSelectTopCount,
                                        onSelectSort = onSelectSort,
                                        onToggleRankingUsername = onToggleRankingUsername,
                                        onSelectFormat = onSelectFormat,
                                        onSelectStyle = onSelectStyle,
                                        entityOptionsContent = entityOptionsContent,
                                    )
                                }
                            }

                        ShareTab.LINK ->
                            Box(modifier = Modifier.fillMaxWidth().padding(24.dp)) {
                                linkTabContent?.invoke()
                            }

                        ShareTab.QR ->
                            Box(modifier = Modifier.fillMaxWidth().padding(24.dp)) {
                                qrTabContent?.invoke()
                            }
                    }
                }

                // Footer (visible on Card & QR tabs when exportable; Link tab shows feedback if any)
                val showExportFooter =
                    state.activeTab == ShareTab.CARD ||
                        (state.activeTab == ShareTab.QR && !state.publicUrl.isNullOrBlank())
                if (showExportFooter) {
                    HorizontalDivider(color = ShareDialogColors.Border)
                    DesktopShareFooter(
                        state = state,
                        onExport = onExport,
                    )
                } else if (state.feedback != null) {
                    HorizontalDivider(color = ShareDialogColors.Border)
                    Box(modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 14.dp)) {
                        ShareFooterStatus(state = state)
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
internal fun CompactShareSheet(
    state: ShareUiState,
    onDismiss: () -> Unit,
    onSelectTab: (ShareTab) -> Unit,
    onSelectCardMode: (ShareCardMode) -> Unit,
    onSelectCategory: (RankingTab) -> Unit,
    onSelectTopCount: (Int) -> Unit,
    onSelectSort: (RankingSort) -> Unit,
    onToggleRankingUsername: () -> Unit,
    onSelectFormat: (ShareCardFormat) -> Unit,
    onSelectStyle: (com.github.adriianh.core.domain.model.ShareCardStyle) -> Unit,
    onExport: (ShareExportAction) -> Unit,
    linkTabContent: (@Composable () -> Unit)? = null,
    qrTabContent: (@Composable () -> Unit)? = null,
    entityOptionsContent: (@Composable () -> Unit)? = null,
    entityCardContent: (@Composable () -> Unit)? = null,
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
        containerColor = ShareDialogColors.Surface,
        dragHandle = {
            BottomSheetDefaults.DragHandle(color = ShareDialogColors.Border)
        },
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().navigationBarsPadding(),
        ) {
            // Header
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
            ) {
                Text(
                    text = stringResource(Res.string.share_dialog_title_default),
                    style = MeloType.titleLarge.copy(fontSize = 22.sp),
                    fontWeight = FontWeight.Bold,
                    color = ShareDialogColors.TextPrimary,
                )
                IconButton(
                    onClick = onDismiss,
                    modifier = Modifier.size(48.dp),
                ) {
                    Icon(
                        imageVector = Icons.Default.Close,
                        contentDescription = stringResource(Res.string.share_a11y_close),
                        tint = ShareDialogColors.TextSecondary,
                    )
                }
            }

            if (state.hasEntity) {
                ShareTabBar(
                    activeTab = state.activeTab,
                    onSelectTab = onSelectTab,
                    fillWidth = true,
                    minHeight = 46.dp,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 8.dp),
                )
            }

            // Scrollable content
            Column(
                modifier =
                    Modifier
                        .weight(1f, fill = false)
                        .fillMaxWidth()
                        .verticalScroll(rememberScrollState())
                        .padding(horizontal = 20.dp, vertical = 12.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
            ) {
                when (state.activeTab) {
                    ShareTab.CARD -> {
                        ShareCardPreviewStage(
                            state = state,
                            modifier = Modifier.fillMaxWidth().height(264.dp),
                            entityCardContent = entityCardContent,
                        )
                        ShareCardOptionsPanel(
                            state = state,
                            compact = true,
                            onSelectCardMode = onSelectCardMode,
                            onSelectCategory = onSelectCategory,
                            onSelectTopCount = onSelectTopCount,
                            onSelectSort = onSelectSort,
                            onToggleRankingUsername = onToggleRankingUsername,
                            onSelectFormat = onSelectFormat,
                            onSelectStyle = onSelectStyle,
                            entityOptionsContent = entityOptionsContent,
                        )
                    }

                    ShareTab.LINK -> linkTabContent?.invoke()
                    ShareTab.QR -> qrTabContent?.invoke()
                }
            }

            // Sticky bottom action bar
            val showCompactExportFooter =
                state.activeTab == ShareTab.CARD ||
                    (state.activeTab == ShareTab.QR && !state.publicUrl.isNullOrBlank())
            if (showCompactExportFooter) {
                HorizontalDivider(color = ShareDialogColors.Border)
                CompactShareActionBar(
                    state = state,
                    onExport = onExport,
                )
            } else if (state.feedback != null) {
                HorizontalDivider(color = ShareDialogColors.Border)
                Box(modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp)) {
                    ShareFooterStatus(state = state)
                }
            }
        }
    }
}

@Composable
private fun ShareTabBar(
    activeTab: ShareTab,
    onSelectTab: (ShareTab) -> Unit,
    fillWidth: Boolean,
    minHeight: androidx.compose.ui.unit.Dp,
    modifier: Modifier = Modifier,
) {
    val options =
        listOf(
            ShareSegmentOption(ShareTab.CARD, stringResource(Res.string.share_tab_card)),
            ShareSegmentOption(ShareTab.LINK, stringResource(Res.string.share_tab_link)),
            ShareSegmentOption(ShareTab.QR, stringResource(Res.string.share_tab_qr)),
        )
    ShareSegmentedControl(
        options = options,
        selected = activeTab,
        onSelect = onSelectTab,
        modifier = modifier,
        minHeight = minHeight,
        fillWidth = fillWidth,
        useTabRole = true,
    )
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ShareCardOptionsPanel(
    state: ShareUiState,
    compact: Boolean,
    onSelectCardMode: (ShareCardMode) -> Unit,
    onSelectCategory: (RankingTab) -> Unit,
    onSelectTopCount: (Int) -> Unit,
    onSelectSort: (RankingSort) -> Unit,
    onToggleRankingUsername: () -> Unit,
    onSelectFormat: (ShareCardFormat) -> Unit,
    onSelectStyle: (com.github.adriianh.core.domain.model.ShareCardStyle) -> Unit,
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

    // Format & Style selectors
    if (compact) {
        Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ShareSectionLabel(text = stringResource(Res.string.share_section_format))
                ShareFormatSelector(
                    selected = state.format,
                    onSelect = onSelectFormat,
                    modifier = Modifier.fillMaxWidth(),
                    minHeight = minTouch,
                )
            }
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                ShareSectionLabel(text = stringResource(Res.string.share_section_style))
                ShareStyleSelector(
                    selected = state.style,
                    onSelect = onSelectStyle,
                    modifier = Modifier.fillMaxWidth(),
                    minHeight = minTouch,
                )
            }
        }
    } else {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ShareSectionLabel(text = stringResource(Res.string.share_section_format))
                ShareFormatSelector(
                    selected = state.format,
                    onSelect = onSelectFormat,
                    modifier = Modifier.fillMaxWidth(),
                    minHeight = minTouch,
                )
            }
            Column(
                modifier = Modifier.weight(1f),
                verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                ShareSectionLabel(text = stringResource(Res.string.share_section_style))
                ShareStyleSelector(
                    selected = state.style,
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
    minTouch: androidx.compose.ui.unit.Dp,
    onSelectCategory: (RankingTab) -> Unit,
    onSelectTopCount: (Int) -> Unit,
    onSelectSort: (RankingSort) -> Unit,
    onToggleRankingUsername: () -> Unit,
) {
    var personalExpanded by remember { mutableStateOf(false) }
    val hasAccount = !state.accountHandle.isNullOrBlank()

    if (state.allowCategorySwitch) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            ShareSectionLabel(text = stringResource(Res.string.share_section_category))
            ShareSegmentedControl(
                options =
                    listOf(
                        ShareSegmentOption(RankingTab.SONGS, stringResource(Res.string.share_ranking_cat_songs)),
                        ShareSegmentOption(RankingTab.ALBUMS, stringResource(Res.string.share_ranking_cat_albums)),
                        ShareSegmentOption(RankingTab.ARTISTS, stringResource(Res.string.share_ranking_cat_artists)),
                        ShareSegmentOption(
                            RankingTab.PLAYLISTS,
                            stringResource(Res.string.share_ranking_cat_playlists),
                        ),
                    ),
                selected = state.selectedTab,
                onSelect = onSelectCategory,
                modifier = Modifier.fillMaxWidth(),
                minHeight = minTouch,
                showCheckmark = false,
            )
        }
    }

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Column(
            modifier = Modifier.weight(1f),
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
            )
        }
        Column(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
            ShareSectionLabel(text = stringResource(Res.string.share_section_metric))
            ShareSegmentedControl(
                options =
                    listOf(
                        ShareSegmentOption(RankingSort.MINUTES, stringResource(Res.string.share_option_metric_minutes)),
                        ShareSegmentOption(RankingSort.PLAYS, stringResource(Res.string.share_option_metric_plays)),
                    ),
                selected = state.rankingSort,
                onSelect = onSelectSort,
                modifier = Modifier.fillMaxWidth(),
                minHeight = minTouch,
                showCheckmark = false,
            )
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

@Composable
internal fun ShareCardPreviewStage(
    state: ShareUiState,
    modifier: Modifier = Modifier,
    entityCardContent: (@Composable () -> Unit)? = null,
) {
    val hostDensity = LocalDensity.current
    val previewDescription =
        stringResource(
            Res.string.share_a11y_card_preview,
            state.displayTitle.ifBlank { shareDialogTitle(state) },
            state.format.widthPx,
            state.format.heightPx,
        )

    BoxWithConstraints(
        modifier =
            modifier.semantics(mergeDescendants = true) {
                contentDescription = previewDescription
            },
        contentAlignment = Alignment.Center,
    ) {
        if (state.isLoading) {
            CircularProgressIndicator(
                color = ShareDialogColors.Accent,
                modifier = Modifier.size(32.dp),
                strokeWidth = 3.dp,
            )
        } else {
            val availW = with(hostDensity) { maxWidth.toPx() }.coerceAtLeast(1f)
            val availH = with(hostDensity) { maxHeight.toPx() }.coerceAtLeast(1f)
            val scalePxPerDp =
                minOf(
                    availW / state.format.widthDp.toFloat(),
                    availH / state.format.heightDp.toFloat(),
                ).coerceAtLeast(0.1f)
            val renderedW = with(hostDensity) { (state.format.widthDp * scalePxPerDp).toDp() }
            val renderedH = with(hostDensity) { (state.format.heightDp * scalePxPerDp).toDp() }

            Box(
                modifier =
                    Modifier
                        .size(width = renderedW, height = renderedH)
                        .clip(RoundedCornerShape(16.dp))
                        .border(1.dp, ShareDialogColors.Border, RoundedCornerShape(16.dp)),
            ) {
                CompositionLocalProvider(LocalDensity provides Density(density = scalePxPerDp, fontScale = 1f)) {
                    Box(
                        modifier =
                            Modifier.requiredSize(
                                width = state.format.widthDp.dp,
                                height = state.format.heightDp.dp,
                            ),
                    ) {
                        if (state.cardMode == ShareCardMode.ENTITY && entityCardContent != null) {
                            entityCardContent()
                        } else {
                            RankingShareCard(
                                tab = state.selectedTab,
                                period = state.period,
                                page = state.rankingPage,
                                topCount = state.rankingTopCount,
                                sort = state.rankingSort,
                                format = state.format,
                                theme = state.cardTheme,
                                artworks = state.preloadedArtworks,
                                username = if (state.rankingShowUsername) state.accountHandle else null,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
internal fun ShareExportCardContent(
    state: ShareUiState,
    entityCardContent: (@Composable () -> Unit)? = null,
    qrExportContent: (@Composable () -> Unit)? = null,
) {
    when {
        state.pendingExport?.targetTab == ShareTab.QR && qrExportContent != null -> qrExportContent()
        state.cardMode == ShareCardMode.ENTITY && entityCardContent != null -> entityCardContent()
        else ->
            RankingShareCard(
                tab = state.selectedTab,
                period = state.period,
                page = state.rankingPage,
                topCount = state.rankingTopCount,
                sort = state.rankingSort,
                format = state.format,
                theme = state.cardTheme,
                artworks = state.preloadedArtworks,
                username = if (state.rankingShowUsername) state.accountHandle else null,
            )
    }
}

@Composable
private fun DesktopShareFooter(
    state: ShareUiState,
    onExport: (ShareExportAction) -> Unit,
) {
    Row(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp, vertical = 16.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
    ) {
        ShareFooterStatus(
            state = state,
            modifier = Modifier.weight(1f),
        )
        Spacer(modifier = Modifier.width(12.dp))
        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            OutlinedButton(
                onClick = { onExport(ShareExportAction.SAVE) },
                enabled = state.canExport,
                shape = RoundedCornerShape(999.dp),
                border = BorderStroke(1.dp, ShareDialogColors.Border),
                colors =
                    ButtonDefaults.outlinedButtonColors(
                        contentColor = ShareDialogColors.TextPrimary,
                        disabledContentColor = ShareDialogColors.TextMuted,
                    ),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                modifier = Modifier.heightIn(min = 44.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.Download,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(Res.string.share_action_save_image),
                    style = MeloType.labelMedium,
                )
            }

            OutlinedButton(
                onClick = { onExport(ShareExportAction.COPY) },
                enabled = state.canExport,
                shape = RoundedCornerShape(999.dp),
                border = BorderStroke(1.dp, ShareDialogColors.Border),
                colors =
                    ButtonDefaults.outlinedButtonColors(
                        contentColor = ShareDialogColors.TextPrimary,
                        disabledContentColor = ShareDialogColors.TextMuted,
                    ),
                contentPadding = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
                modifier = Modifier.heightIn(min = 44.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.ContentCopy,
                    contentDescription = null,
                    modifier = Modifier.size(16.dp),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(Res.string.share_action_copy),
                    style = MeloType.labelMedium,
                )
            }

            Button(
                onClick = { onExport(ShareExportAction.SHARE) },
                enabled = state.canExport,
                shape = RoundedCornerShape(999.dp),
                colors =
                    ButtonDefaults.buttonColors(
                        containerColor = ShareDialogColors.Accent,
                        contentColor = ShareDialogColors.OnAccent,
                        disabledContainerColor = ShareDialogColors.SurfaceTrack,
                        disabledContentColor = ShareDialogColors.TextMuted,
                    ),
                contentPadding = PaddingValues(horizontal = 20.dp, vertical = 10.dp),
                modifier = Modifier.heightIn(min = 44.dp),
            ) {
                if (state.isExporting) {
                    CircularProgressIndicator(
                        color = ShareDialogColors.OnAccent,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(16.dp),
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.Share,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp),
                    )
                }
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = stringResource(Res.string.share_action_share),
                    style = MeloType.labelMedium,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
private fun CompactShareActionBar(
    state: ShareUiState,
    onExport: (ShareExportAction) -> Unit,
) {
    Column(
        modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        if (state.isZeroFieldsSelected || state.feedback != null) {
            ShareFooterStatus(state = state)
        }
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Surface(
                onClick = { onExport(ShareExportAction.SAVE) },
                enabled = state.canExport,
                shape = CircleShape,
                color = ShareDialogColors.SurfaceTrack,
                border = BorderStroke(1.dp, ShareDialogColors.Border),
                modifier = Modifier.size(52.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.Download,
                        contentDescription = stringResource(Res.string.share_action_save_image),
                        tint = if (state.canExport) ShareDialogColors.TextPrimary else ShareDialogColors.TextMuted,
                        modifier = Modifier.size(22.dp),
                    )
                }
            }

            Surface(
                onClick = { onExport(ShareExportAction.COPY) },
                enabled = state.canExport,
                shape = CircleShape,
                color = ShareDialogColors.SurfaceTrack,
                border = BorderStroke(1.dp, ShareDialogColors.Border),
                modifier = Modifier.size(52.dp),
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = Icons.Default.ContentCopy,
                        contentDescription = stringResource(Res.string.share_action_copy),
                        tint = if (state.canExport) ShareDialogColors.TextPrimary else ShareDialogColors.TextMuted,
                        modifier = Modifier.size(20.dp),
                    )
                }
            }

            Button(
                onClick = { onExport(ShareExportAction.SHARE) },
                enabled = state.canExport,
                shape = RoundedCornerShape(999.dp),
                colors =
                    ButtonDefaults.buttonColors(
                        containerColor = ShareDialogColors.Accent,
                        contentColor = ShareDialogColors.OnAccent,
                        disabledContainerColor = ShareDialogColors.SurfaceTrack,
                        disabledContentColor = ShareDialogColors.TextMuted,
                    ),
                modifier = Modifier.weight(1f).height(52.dp),
            ) {
                if (state.isExporting) {
                    CircularProgressIndicator(
                        color = ShareDialogColors.OnAccent,
                        strokeWidth = 2.dp,
                        modifier = Modifier.size(18.dp),
                    )
                } else {
                    Icon(
                        imageVector = Icons.Default.Share,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp),
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = stringResource(Res.string.share_action_share),
                    style = MeloType.titleSmall,
                    fontWeight = FontWeight.Bold,
                )
            }
        }
    }
}

@Composable
private fun ShareFooterStatus(
    state: ShareUiState,
    modifier: Modifier = Modifier,
) {
    val feedback = state.feedback
    when {
        feedback != null -> {
            Text(
                text = shareFeedbackText(feedback.message),
                style = MeloType.labelMedium,
                color =
                    if (feedback.kind == ShareFeedbackKind.ERROR) {
                        ShareDialogColors.ErrorText
                    } else {
                        ShareDialogColors.Accent
                    },
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = modifier,
            )
        }

        state.isZeroFieldsSelected -> {
            Text(
                text = stringResource(Res.string.share_zero_fields_hint),
                style = MeloType.labelMedium,
                color = ShareDialogColors.Accent,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis,
                modifier = modifier,
            )
        }

        else -> {
            Row(
                modifier = modifier,
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp),
            ) {
                Icon(
                    imageVector = Icons.Default.VerifiedUser,
                    contentDescription = null,
                    tint = ShareDialogColors.TextMuted,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = stringResource(Res.string.share_footer_local_notice),
                    style = MeloType.body.copy(fontSize = 12.sp),
                    color = ShareDialogColors.TextMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
            }
        }
    }
}

@Composable
private fun shareDialogTitle(state: ShareUiState): String =
    when {
        state.activeTab == ShareTab.CARD && state.cardMode == ShareCardMode.ENTITY ->
            stringResource(Res.string.share_dialog_title_entity)

        state.activeTab == ShareTab.CARD && state.cardMode == ShareCardMode.RANKING ->
            stringResource(Res.string.share_dialog_title_ranking)

        else ->
            stringResource(Res.string.share_dialog_title_default)
    }

@Composable
private fun shareDialogSubtitle(state: ShareUiState): String =
    if (state.hasEntity) {
        state.displayTitle
    } else {
        sharePeriodDisplayLabel(state.period)
    }

@Composable
private fun shareFeedbackText(message: ShareFeedbackMessage): String =
    when (message) {
        ShareFeedbackMessage.IMAGE_SHARED -> stringResource(Res.string.share_feedback_image_shared)
        ShareFeedbackMessage.IMAGE_SAVED -> stringResource(Res.string.share_feedback_image_saved)
        ShareFeedbackMessage.IMAGE_COPIED -> stringResource(Res.string.share_feedback_image_copied)
        ShareFeedbackMessage.IMAGE_COPY_FAILED -> stringResource(Res.string.share_feedback_copy_failed)
        ShareFeedbackMessage.IMAGE_EXPORT_FAILED -> stringResource(Res.string.share_feedback_export_failed)
        ShareFeedbackMessage.LINK_COPIED -> stringResource(Res.string.share_feedback_link_copied)
        ShareFeedbackMessage.LINK_OPEN_FAILED -> stringResource(Res.string.share_feedback_link_open_failed)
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
    minTouch: androidx.compose.ui.unit.Dp,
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
): String =
    when (field) {
        ShareEntityField.PLAYS ->
            stringResource(
                if (tab == RankingTab.SONGS) Res.string.share_field_song_plays else Res.string.share_field_plays,
            )

        ShareEntityField.HOURS -> stringResource(Res.string.share_field_hours)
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

        ShareEntityField.ALBUM_COVERAGE -> stringResource(Res.string.share_field_album_coverage)
        ShareEntityField.PLAYLIST_TRACK_COUNT -> stringResource(Res.string.share_field_playlist_tracks)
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
        else -> stringResource(Res.string.share_option_username)
    }
