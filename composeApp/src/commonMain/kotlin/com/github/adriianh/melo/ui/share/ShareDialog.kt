@file:Suppress(
    "FunctionNaming",
    "LongMethod",
    "ktlint:standard:function-naming",
)

package com.github.adriianh.melo.ui.share

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.share_dialog_title_default
import com.github.adriianh.melo.resources.share_dialog_title_entity
import com.github.adriianh.melo.resources.share_dialog_title_ranking
import com.github.adriianh.melo.resources.share_tab_card
import com.github.adriianh.melo.resources.share_tab_link
import com.github.adriianh.melo.resources.share_tab_qr
import com.github.adriianh.melo.ui.share.cards.EntityShareCard
import com.github.adriianh.melo.ui.share.cards.RankingShareCard
import com.github.adriianh.melo.ui.share.qr.QrSharePosterCard
import com.github.adriianh.melo.ui.share.tabs.ShareLinkTab
import com.github.adriianh.melo.ui.share.tabs.ShareQrTab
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

    val dynamicAccent = MaterialTheme.colorScheme.primary
    val resolvedCardTheme = state.cardThemeWithAccent(dynamicAccent)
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
            theme = resolvedCardTheme,
            artworks = state.preloadedArtworks,
            accountHandle = state.accountHandle,
            publicUrl = state.publicUrl,
            linkOverlay = state.effectiveLinkOverlay,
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
            cardTheme = resolvedCardTheme,
            entityCardContent = renderEntityCard,
            qrExportContent =
                state.publicUrl?.let { url ->
                    {
                        QrSharePosterCard(
                            url = url,
                            title = state.displayTitle,
                            subtitle = state.displaySubtitle,
                            includeLogo = state.qrIncludeLogo,
                            theme = resolvedCardTheme,
                            artwork = state.heroArtworkUrl?.let { state.preloadedArtworks[it] },
                            tab = state.selectedTab,
                        )
                    }
                },
        )
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val isCompact = maxWidth < COMPACT_BREAKPOINT
        val linkContent: @Composable () -> Unit = {
            ShareLinkTab(
                state = state,
                compact = isCompact,
                onCopyLink = handleCopyLink,
                onOpenLink = handleOpenLink,
                onShareLink = shareLinkHandler,
                onSwitchToCard = { viewModel.selectTab(ShareTab.CARD) },
            )
        }
        val qrContent: @Composable () -> Unit = {
            ShareQrTab(
                state = state,
                compact = isCompact,
                onToggleIncludeLogo = viewModel::toggleQrIncludeLogo,
                onSwitchToCard = { viewModel.selectTab(ShareTab.CARD) },
            )
        }
        val entityOptions: @Composable () -> Unit = {
            ShareEntityOptionsSection(
                state = state,
                compact = isCompact,
                onToggleField = viewModel::toggleEntityField,
            )
        }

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
                onSelectCustomColor = viewModel::selectCustomColor,
                onSelectLinkOverlay = viewModel::selectLinkOverlay,
                onExport = viewModel::requestExport,
                linkTabContent = linkContent,
                qrTabContent = qrContent,
                entityOptionsContent = entityOptions,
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
                onSelectCustomColor = viewModel::selectCustomColor,
                onSelectLinkOverlay = viewModel::selectLinkOverlay,
                onExport = viewModel::requestExport,
                linkTabContent = linkContent,
                qrTabContent = qrContent,
                entityOptionsContent = entityOptions,
                entityCardContent = renderEntityCard,
            )
        }
    }
}

@Composable
internal fun ShareTabBar(
    activeTab: ShareTab,
    onSelectTab: (ShareTab) -> Unit,
    fillWidth: Boolean,
    minHeight: Dp,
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

@Composable
internal fun ShareExportCardContent(
    state: ShareUiState,
    cardTheme: ShareCardTheme = state.cardThemeWithAccent(MaterialTheme.colorScheme.primary),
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
                theme = cardTheme,
                artworks = state.preloadedArtworks,
                username = if (state.rankingShowUsername) state.accountHandle else null,
            )
    }
}

@Composable
internal fun shareDialogTitle(state: ShareUiState): String =
    when {
        state.activeTab == ShareTab.CARD && state.cardMode == ShareCardMode.ENTITY ->
            stringResource(Res.string.share_dialog_title_entity)

        state.activeTab == ShareTab.CARD && state.cardMode == ShareCardMode.RANKING ->
            stringResource(Res.string.share_dialog_title_ranking)

        else ->
            stringResource(Res.string.share_dialog_title_default)
    }

@Composable
internal fun shareDialogSubtitle(state: ShareUiState): String =
    if (state.hasEntity) {
        state.displayTitle
    } else {
        sharePeriodDisplayLabel(state.period)
    }
