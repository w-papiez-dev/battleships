package jd.mg.ships.measure

import jd.mg.ships.bot.RandomBot
import jd.mg.ships.measure.baseline.BaselineBot
import jd.mg.ships.tournament.api.Bot
import kotlin.random.Random

/** The opponent types of the measurement; each also lends its fleet placement to solo shooting. */
internal enum class Opponent(val label: String) {
    RANDOM("RandomBot"),
    HUNT_TARGET("HuntTargetBot"),
    BASELINE("BaselineBot"),
    EDGE_DENSITY("EdgeDensityBot"),
    ;

    /** A new bot of this type driven by [random]. */
    @Suppress("ReturnCount") // ADR 10: plain return in each branch
    fun create(random: Random): Bot {
        when (this) {
            RANDOM -> {
                return RandomBot(random)
            }

            HUNT_TARGET -> {
                return HuntTargetBot(random)
            }

            BASELINE -> {
                return BaselineBot(random)
            }

            EDGE_DENSITY -> {
                return EdgeDensityBot(random)
            }
        }
    }
}
