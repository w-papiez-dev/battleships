package jd.mg.ships.measure

import java.nio.file.Files
import java.nio.file.Path

// Defaults of the owner's acceptance rule: 1000 seeded games per pairing.
private const val DEFAULT_GAMES: Int = 1000

/**
 * Entry point of `./gradlew measureBot`: measures the candidate bot and the frozen baseline
 * against every opponent type and prints the report, also written to
 * `build/reports/measure-bot.md`. Arguments: `games=N` (default 1000) and `threads=N`
 * (default: all processors but one). Slow, so it is never part of `build`.
 */
fun main(args: Array<String>) {
    val games: Int = intArgument(args, "games", DEFAULT_GAMES)
    val processors: Int = Runtime.getRuntime().availableProcessors()
    val threads: Int = intArgument(args, "threads", maxOf(1, processors - 1))
    val parallel: ParallelGames = ParallelGames(threads)
    val solo: MutableList<SoloSummary> = mutableListOf()
    val matches: MutableList<MatchSummary> = mutableListOf()
    for (opponent in Opponent.entries) {
        for (measured in MeasuredBot.entries) {
            solo.add(SoloRunner(parallel).shoot(measured, opponent, games))
            System.err.println("solo ${measured.label} at ${opponent.label} fleets done")
            matches.add(MatchRunner(parallel).play(measured, opponent, games))
            System.err.println("${measured.label} vs ${opponent.label} done")
        }
    }
    val verdicts: List<Verdict> = Acceptance.verdicts(solo, matches)
    val report: String = MeasurementReport.markdown(solo, matches, verdicts)
    println(report)
    val reportFile: Path = Path.of("build", "reports", "measure-bot.md")
    Files.createDirectories(reportFile.parent)
    Files.writeString(reportFile, report)
}

/** The value of `name=N` among [args], or [default] when it is absent. */
private fun intArgument(args: Array<String>, name: String, default: Int): Int {
    for (argument in args) {
        if (argument.startsWith("$name=")) {
            return argument.substring(name.length + 1).toInt()
        }
    }
    return default
}
