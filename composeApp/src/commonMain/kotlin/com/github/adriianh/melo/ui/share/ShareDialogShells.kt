@file:Suppress(
    "FunctionNaming",
    "LongMethod",
    "LongParameterList",
    "ktlint:standard:function-naming",
)

package com.github.adriianh.melo.ui.share

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.BottomSheetDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.github.adriianh.core.domain.model.RankingSort
import com.github.adriianh.core.domain.model.RankingTab
import com.github.adriianh.core.domain.model.ShareCardFormat
import com.github.adriianh.core.domain.model.ShareCardLinkOverlay
import com.github.adriianh.core.domain.model.ShareCardStyle
import com.github.adriianh.melo.resources.Res
import com.github.adriianh.melo.resources.share_a11y_close
import com.github.adriianh.melo.resources.share_dialog_title_default
import com.github.adriianh.melo.resources.share_preview_caption
import com.github.adriianh.melo.shortcuts.meloModalKeyboardNavigation
import com.github.adriianh.melo.util.MeloColors
import com.github.adriianh.melo.util.MeloType
import org.jetbrains.compose.resources.stringResource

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
    onSelectStyle: (ShareCardStyle) -> Unit,
    onSelectCustomColor: (Long) -> Unit,
    onSelectLinkOverlay: (ShareCardLinkOverlay) -> Unit,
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
                    .heightIn(max = 720.dp)
                    .meloModalKeyboardNavigation(),
            shape = RoundedCornerShape(24.dp),
            color = ShareDialogColors.Surface,
            border = BorderStroke(MeloColors.surfaceBorderWidth, ShareDialogColors.Border),
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                DesktopShareHeader(
                    state = state,
                    onSelectTab = onSelectTab,
                    onDismiss = onDismiss,
                )

                HorizontalDivider(color = ShareDialogColors.Border)

                Box(modifier = Modifier.weight(1f, fill = false).fillMaxWidth()) {
                    when (state.activeTab) {
                        ShareTab.CARD ->
                            Row(
                                modifier = Modifier.fillMaxWidth().padding(24.dp),
                                horizontalArrangement = Arrangement.spacedBy(24.dp),
                            ) {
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
                                        onSelectCustomColor = onSelectCustomColor,
                                        onSelectLinkOverlay = onSelectLinkOverlay,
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

@Composable
private fun DesktopShareHeader(
    state: ShareUiState,
    onSelectTab: (ShareTab) -> Unit,
    onDismiss: () -> Unit,
) {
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
    onSelectStyle: (ShareCardStyle) -> Unit,
    onSelectCustomColor: (Long) -> Unit,
    onSelectLinkOverlay: (ShareCardLinkOverlay) -> Unit,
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
                            onSelectCustomColor = onSelectCustomColor,
                            onSelectLinkOverlay = onSelectLinkOverlay,
                            entityOptionsContent = entityOptionsContent,
                        )
                    }

                    ShareTab.LINK -> linkTabContent?.invoke()
                    ShareTab.QR -> qrTabContent?.invoke()
                }
            }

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
