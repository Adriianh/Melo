@file:Suppress(
    "FunctionNaming",
    "ktlint:standard:function-naming",
)

package com.github.adriianh.melo.ui.settings

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.relocation.BringIntoViewRequester
import androidx.compose.foundation.relocation.bringIntoViewRequester
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.stringResource

private const val SETTING_HIGHLIGHT_BG_ALPHA = 0.18f
private const val SETTING_HIGHLIGHT_ANIM_MS = 350

internal enum class SettingSearchDisplay {
    INLINE,
    LINK,
}

internal data class SettingEntry(
    val id: String,
    val category: SettingsCategory,
    val section: String?,
    val title: String,
    val description: String? = null,
    val keywords: List<String> = emptyList(),
    val categoryTitle: String = "",
    val visible: Boolean = true,
    val searchDisplay: SettingSearchDisplay = SettingSearchDisplay.INLINE,
    val content: @Composable () -> Unit,
)

internal data class SettingSectionContext(
    val category: SettingsCategory,
    val categoryTitle: String,
    val section: String?,
)

internal data class SettingTextRes(
    val title: StringResource,
    val description: StringResource,
    val keywords: StringResource,
)

internal val LocalHighlightedSettingId = compositionLocalOf<String?> { null }

@Composable
internal fun keywordsResource(res: StringResource): List<String> =
    stringResource(res).split(",").map { it.trim() }.filter { it.isNotEmpty() }

@Composable
internal fun MutableList<SettingEntry>.addEntry(
    context: SettingSectionContext,
    id: String,
    text: SettingTextRes,
    visible: Boolean = true,
    searchDisplay: SettingSearchDisplay = SettingSearchDisplay.INLINE,
    content: @Composable (title: String, description: String) -> Unit,
) {
    val title = stringResource(text.title)
    val description = stringResource(text.description)
    add(
        SettingEntry(
            id = id,
            category = context.category,
            section = context.section,
            title = title,
            description = description,
            keywords = keywordsResource(text.keywords),
            categoryTitle = context.categoryTitle,
            visible = visible,
            searchDisplay = searchDisplay,
        ) {
            content(title, description)
        },
    )
}

@Composable
internal fun MutableList<SettingEntry>.addToggleEntry(
    context: SettingSectionContext,
    id: String,
    text: SettingTextRes,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit,
    visible: Boolean = true,
) {
    addEntry(
        context = context,
        id = id,
        text = text,
        visible = visible,
    ) { title, desc ->
        SettingToggleRow(
            title = title,
            subtitle = desc,
            checked = checked,
            onCheckedChange = onCheckedChange,
        )
    }
}

@Composable
internal fun SettingsCategoryEntriesPane(
    entries: List<SettingEntry>,
    category: SettingsCategory,
    modifier: Modifier = Modifier,
) {
    val visibleEntries =
        remember(entries, category) {
            entries.filter { it.visible && it.category == category }
        }
    SettingsEntriesSections(entries = visibleEntries, modifier = modifier)
}

@Composable
internal fun SettingsEntriesSections(
    entries: List<SettingEntry>,
    modifier: Modifier = Modifier,
) {
    val sections = remember(entries) { entries.groupBy { it.section } }

    Column(
        modifier = modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(20.dp),
    ) {
        sections.forEach { (sectionCaption, sectionEntries) ->
            if (sectionCaption != null) {
                SettingsSection(caption = sectionCaption) {
                    sectionEntries.forEachIndexed { index, entry ->
                        if (index > 0) {
                            SettingsRowDivider()
                        }
                        HighlightableSettingEntryBox(entryId = entry.id) {
                            entry.content()
                        }
                    }
                }
            } else {
                sectionEntries.forEach { entry ->
                    HighlightableSettingEntryBox(entryId = entry.id) {
                        entry.content()
                    }
                }
            }
        }
    }
}

@Composable
private fun HighlightableSettingEntryBox(
    entryId: String,
    content: @Composable () -> Unit,
) {
    val highlightedId = LocalHighlightedSettingId.current
    val isHighlighted = highlightedId == entryId
    val bringIntoViewRequester = remember { BringIntoViewRequester() }
    val highlightColor by animateColorAsState(
        targetValue =
            if (isHighlighted) {
                MaterialTheme.colorScheme.primary.copy(alpha = SETTING_HIGHLIGHT_BG_ALPHA)
            } else {
                Color.Transparent
            },
        animationSpec = tween(durationMillis = SETTING_HIGHLIGHT_ANIM_MS),
        label = "settingEntryHighlight",
    )

    LaunchedEffect(isHighlighted) {
        if (isHighlighted) {
            bringIntoViewRequester.bringIntoView()
        }
    }

    Box(
        modifier =
            Modifier
                .fillMaxWidth()
                .bringIntoViewRequester(bringIntoViewRequester)
                .clip(RoundedCornerShape(12.dp))
                .background(highlightColor),
    ) {
        content()
    }
}
