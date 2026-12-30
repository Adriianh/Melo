package com.github.adriianh.melo.ui.palette.providers

import com.github.adriianh.melo.ui.palette.Command
import com.github.adriianh.melo.ui.palette.PaletteIcon
import com.github.adriianh.melo.ui.palette.PaletteMatcher
import com.github.adriianh.melo.ui.palette.PaletteProvider
import com.github.adriianh.melo.ui.palette.PaletteResult
import com.github.adriianh.melo.ui.palette.PaletteScope
import com.github.adriianh.melo.ui.palette.ResultKind
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf

private const val COMMAND_SCOPE_BOOST = 20f
private const val DEFAULT_QUICK_ACTIONS_LIMIT = 5

class CommandsPaletteProvider(
    private val commands: () -> List<Command>,
    private val quickActionIds: List<String> = emptyList(),
) : PaletteProvider {
    override val id: String = "commands"

    override fun query(
        text: String,
        scope: PaletteScope,
    ): Flow<List<PaletteResult>> {
        if (!scope.allows(ResultKind.Command)) {
            return flowOf(emptyList())
        }
        val boost =
            if (scope == PaletteScope.COMMANDS_AND_SETTINGS || scope == PaletteScope.COMMANDS) {
                COMMAND_SCOPE_BOOST
            } else {
                0f
            }

        val matches =
            commands()
                .filter { it.visible() }
                .mapNotNull { command ->
                    val score =
                        PaletteMatcher.scoreMatch(
                            query = text,
                            title = command.title,
                            subtitle = command.shortcut,
                            keywords = command.keywords,
                            prefixBoost = boost,
                        )
                    score?.let { command.toPaletteResult(it) }
                }
        return flowOf(matches)
    }

    fun emptyStateQuickActions(): List<PaletteResult> {
        val visible = commands().filter { it.visible() }
        val selected =
            if (quickActionIds.isNotEmpty()) {
                val byId = visible.associateBy { it.id }
                quickActionIds.mapNotNull { byId[it] }
            } else {
                visible.take(DEFAULT_QUICK_ACTIONS_LIMIT)
            }
        return selected.map { it.toPaletteResult(score = 0f) }
    }

    private fun Command.toPaletteResult(score: Float): PaletteResult =
        PaletteResult(
            id = "cmd:$id",
            kind = ResultKind.Command,
            title = title,
            subtitle = if (actionId != null) null else shortcut,
            icon = PaletteIcon.Vector(icon),
            defaultAction = run,
            score = score,
            actionId = actionId,
        )
}
