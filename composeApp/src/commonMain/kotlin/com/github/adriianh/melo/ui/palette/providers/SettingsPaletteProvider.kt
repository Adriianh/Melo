package com.github.adriianh.melo.ui.palette.providers

import com.github.adriianh.melo.ui.palette.PaletteIcon
import com.github.adriianh.melo.ui.palette.PaletteMatcher
import com.github.adriianh.melo.ui.palette.PaletteProvider
import com.github.adriianh.melo.ui.palette.PaletteResult
import com.github.adriianh.melo.ui.palette.PaletteScope
import com.github.adriianh.melo.ui.palette.ResultKind
import com.github.adriianh.melo.ui.settings.SettingEntry
import com.github.adriianh.melo.ui.settings.SettingsCategory
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

private const val SETTINGS_SCOPE_BOOST = 18f

internal class SettingsPaletteProvider(
    private val entries: () -> List<SettingEntry>,
    private val onOpenSetting: (category: SettingsCategory, settingId: String) -> Unit,
) : PaletteProvider {
    override val id: String = "settings"

    override fun query(
        text: String,
        scope: PaletteScope,
    ): Flow<List<PaletteResult>> {
        if (!scope.allows(ResultKind.Setting)) {
            return flowOf(emptyList())
        }
        val boost =
            if (scope == PaletteScope.COMMANDS_AND_SETTINGS || scope == PaletteScope.SETTINGS) {
                SETTINGS_SCOPE_BOOST
            } else {
                0f
            }

        val matches =
            entries()
                .filter { it.visible }
                .mapNotNull { entry ->
                    val keywords =
                        buildList {
                            addAll(entry.keywords)
                            if (!entry.description.isNullOrBlank()) add(entry.description)
                            if (!entry.section.isNullOrBlank()) add(entry.section)
                            if (entry.categoryTitle.isNotBlank()) add(entry.categoryTitle)
                        }
                    val score =
                        PaletteMatcher.scoreMatch(
                            query = text,
                            title = entry.title,
                            subtitle = entry.section ?: entry.categoryTitle.ifBlank { null },
                            keywords = keywords,
                            prefixBoost = boost,
                        )
                    score?.let {
                        PaletteResult(
                            id = "setting:${entry.id}",
                            kind = ResultKind.Setting,
                            title = entry.title,
                            subtitle = entry.section ?: entry.categoryTitle.ifBlank { null },
                            icon = PaletteIcon.Vector(entry.category.icon),
                            defaultAction = { onOpenSetting(entry.category, entry.id) },
                            score = it,
                        )
                    }
                }
        return flowOf(matches)
    }
}
