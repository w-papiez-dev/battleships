package jd.mg.ships.measure

import jd.mg.ships.bot.ProbabilityBot
import jd.mg.ships.measure.baseline.BaselineBot
import jd.mg.ships.tournament.api.Bot
import kotlin.random.Random

/** The bots whose play is measured: the candidate (the bot in src/main) and the frozen baseline. */
internal enum class MeasuredBot(val label: String) {
    CANDIDATE("ProbabilityBot (candidate)"),
    BASELINE("BaselineBot (frozen)"),
    ;

    /** A new bot of this kind driven by [random]. */
    fun create(random: Random): Bot {
        when (this) {
            CANDIDATE -> {
                return ProbabilityBot(random)
            }

            BASELINE -> {
                return BaselineBot(random)
            }
        }
    }
}
