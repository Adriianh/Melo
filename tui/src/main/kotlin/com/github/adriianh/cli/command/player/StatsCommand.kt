package com.github.adriianh.cli.command.player

import com.github.adriianh.cli.di.appModule
import com.github.adriianh.core.domain.interactor.StatsInteractors
import com.github.adriianh.core.domain.model.StatsPeriod
import com.github.ajalt.clikt.core.CliktCommand
import com.github.ajalt.clikt.core.Context
import com.github.ajalt.clikt.parameters.options.default
import com.github.ajalt.clikt.parameters.options.option
import com.github.ajalt.mordant.rendering.TextColors.cyan
import com.github.ajalt.mordant.rendering.TextColors.gray
import com.github.ajalt.mordant.rendering.TextColors.green
import com.github.ajalt.mordant.rendering.TextColors.yellow
import com.github.ajalt.mordant.terminal.Terminal
import kotlinx.coroutines.runBlocking
import org.koin.core.component.KoinComponent
import org.koin.core.component.inject
import org.koin.core.context.GlobalContext
import org.koin.core.context.startKoin
import org.koin.core.context.stopKoin
import java.time.Year

class StatsCommand :
    CliktCommand(name = "stats"),
    KoinComponent {
    private val terminal = Terminal()
    private val periodRaw by option(
        "-p",
        "--period",
        help = "Time range for statistics: 4W, 6M, YEAR, ALL_TIME (default: 4W)",
    ).default("4W")

    override fun help(context: Context): String = "View listening statistics, top tracks, and top artists by period."

    override fun helpEpilog(context: Context): String =
        "Examples:\n" +
            "  melo stats\n" +
            "  melo stats --period MONTH\n" +
            "  melo stats -p ALL_TIME"

    override fun run() {
        if (GlobalContext.getOrNull() == null) {
            startKoin { modules(appModule) }
        }
        try {
            runBlocking {
                val stats: StatsInteractors by inject()
                val period = StatsPeriod.fromCliName(periodRaw, Year.now().value)

                terminal.println(cyan("=== Listening Stats (${period.labelShort}) ==="))

                val topTracks = stats.getTopTracks(period, limit = 5)
                if (topTracks.isNotEmpty()) {
                    terminal.println(green("\nTop Tracks:"))
                    topTracks.forEachIndexed { i, t ->
                        terminal.println("${gray("${i + 1}.")} ${t.track.title} - ${t.track.artist} (${t.playCount} plays)")
                    }
                }

                val topArtists = stats.getTopArtists(period, limit = 5)
                if (topArtists.isNotEmpty()) {
                    terminal.println(green("\nTop Artists:"))
                    topArtists.forEachIndexed { i, a ->
                        terminal.println("${gray("${i + 1}.")} ${a.artist} (${a.playCount} plays)")
                    }
                }

                val general = stats.getListeningStats(period)
                terminal.println(green("\nSummary:"))
                terminal.println("Total Tracks Played: ${yellow(general.totalPlays.toString())}")
                terminal.println("Unique Artists: ${yellow(general.uniqueArtists.toString())}")

                val totalMin = general.totalMs / 1000 / 60
                terminal.println("Total Listening Time: ${yellow("$totalMin min")}")
            }
        } finally {
            stopKoin()
        }
    }
}
