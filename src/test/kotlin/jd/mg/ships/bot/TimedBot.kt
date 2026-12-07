package jd.mg.ships.bot

import jd.mg.ships.tournament.api.Bot
import jd.mg.ships.tournament.api.Position
import jd.mg.ships.tournament.api.ShipPlacement
import jd.mg.ships.tournament.api.Shot
import kotlin.time.Duration
import kotlin.time.TimeSource

/** Wraps a bot and remembers its slowest call. */
internal class TimedBot(private val bot: Bot) : Bot {

    /** The longest time any single call took so far. */
    var slowestCall: Duration = Duration.ZERO
        private set

    /** Delegates and measures. */
    override fun placeShip(
        ownFleet: List<ShipPlacement>,
        remainingShipSizes: List<Int>,
    ): ShipPlacement {
        val start: TimeSource.Monotonic.ValueTimeMark = TimeSource.Monotonic.markNow()
        val placement: ShipPlacement = bot.placeShip(ownFleet, remainingShipSizes)
        recordCall(start.elapsedNow())
        return placement
    }

    /** Delegates and measures. */
    override fun chooseShot(availablePositions: List<Position>): Position {
        val start: TimeSource.Monotonic.ValueTimeMark = TimeSource.Monotonic.markNow()
        val position: Position = bot.chooseShot(availablePositions)
        recordCall(start.elapsedNow())
        return position
    }

    /** Delegates and measures. */
    override fun onShotResult(shot: Shot) {
        val start: TimeSource.Monotonic.ValueTimeMark = TimeSource.Monotonic.markNow()
        bot.onShotResult(shot)
        recordCall(start.elapsedNow())
    }

    private fun recordCall(duration: Duration) {
        if (duration > slowestCall) {
            slowestCall = duration
        }
    }
}
