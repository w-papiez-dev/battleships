package jd.mg.ships.bot

import jd.mg.ships.tournament.api.Bot
import jd.mg.ships.tournament.api.Position
import jd.mg.ships.tournament.api.ShipPlacement
import jd.mg.ships.tournament.api.Shot
import kotlin.time.Duration
import kotlin.time.measureTimedValue

/** Wraps a bot and remembers its slowest call. */
internal class TimedBot(private val bot: Bot) : Bot by bot {

    /** The longest time any single call took so far. */
    var slowestCall: Duration = Duration.ZERO
        private set

    /** Delegates and measures. */
    override fun placeShip(
        ownFleet: List<ShipPlacement>,
        remainingShipSizes: List<Int>,
    ): ShipPlacement {
        return timed {
            bot.placeShip(ownFleet, remainingShipSizes)
        }
    }

    /** Delegates and measures. */
    override fun chooseShot(availablePositions: List<Position>): Position {
        return timed {
            bot.chooseShot(availablePositions)
        }
    }

    /** Delegates and measures. */
    override fun onShotResult(shot: Shot) {
        timed {
            bot.onShotResult(shot)
        }
    }

    private fun <T> timed(action: () -> T): T {
        val (result, duration) = measureTimedValue(action)
        slowestCall = maxOf(slowestCall, duration)
        return result
    }
}
