package jd.mg.ships.measure

import java.util.Locale
import kotlin.time.Duration

/** Formats the measurement as markdown tables. */
internal object MeasurementReport {

    private const val MICROS_PER_MILLI: Double = 1000.0

    /** The whole report: solo shooting, full games and the acceptance verdicts. */
    fun markdown(
        solo: List<SoloSummary>,
        matches: List<MatchSummary>,
        verdicts: List<Verdict>,
    ): String {
        val text: StringBuilder = StringBuilder()
        text.append("## Solo shooting: shots to sink a fleet (mean [95% CI])\n\n")
        text.append("| Fleet placed by | Shooter | Runs | Shots to sink | Slowest call |\n")
        text.append("|---|---|---|---|---|\n")
        for (summary in solo) {
            text.append("| ${summary.placement.label} | ${summary.shooter.label} | ")
            text.append("${summary.games} | ${summary.shotsToSink.format(2)} | ")
            text.append("${millis(summary.slowestCall)} |\n")
        }
        text.appendLine()
        text.appendLine("## Full games: alternating sides and first shooter")
        text.appendLine()
        text.append("| Measured bot | Opponent | Games | Wins | Win rate % [95% CI] ")
        text.append("| Shots in won games [95% CI] | Forfeits | Slowest call |\n")
        text.append("|---|---|---|---|---|---|---|---|\n")
        for (summary in matches) {
            appendMatchRow(text, summary)
        }
        text.appendLine()
        text.appendLine("## Acceptance")
        text.appendLine()
        text.appendLine("| Rule | Result | Numbers |")
        text.appendLine("|---|---|---|")
        var accepted: Boolean = true
        for (verdict in verdicts) {
            text.append("| ${verdict.rule} | ${passText(verdict.passed)} | ${verdict.detail} |\n")
            if (!verdict.passed) {
                accepted = false
            }
        }
        text.append("\nCandidate: ${acceptedText(accepted)}\n")
        return text.toString()
    }

    /** [duration] in milliseconds with one decimal. */
    fun millis(duration: Duration): String {
        val milliseconds: Double = duration.inWholeMicroseconds / MICROS_PER_MILLI
        return String.format(Locale.ROOT, "%.1f ms", milliseconds)
    }

    private fun appendMatchRow(text: StringBuilder, summary: MatchSummary) {
        val shots: Interval? = summary.shotsInWins
        val shotsText: String
        if (shots != null) {
            shotsText = shots.format(2)
        } else {
            shotsText = "-"
        }
        text.append("| ${summary.measured.label} | ${summary.opponent.label} | ")
        text.append("${summary.games} | ${summary.wins} | ")
        text.append("${summary.winRate.asPercent().format(1)} | $shotsText | ")
        text.append("${summary.forfeits} | ${millis(summary.slowestCall)} |\n")
    }

    private fun passText(passed: Boolean): String {
        if (passed) {
            return "pass"
        }
        return "FAIL"
    }

    private fun acceptedText(accepted: Boolean): String {
        if (accepted) {
            return "ACCEPTED"
        }
        return "REJECTED"
    }
}
