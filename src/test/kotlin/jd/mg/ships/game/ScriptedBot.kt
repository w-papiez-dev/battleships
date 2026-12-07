package jd.mg.ships.game

import jd.mg.ships.tournament.api.Bot
import jd.mg.ships.tournament.api.Position
import jd.mg.ships.tournament.api.ShipPlacement
import jd.mg.ships.tournament.api.Shot

/**
 * Test bot: places ships as [place] says (by default [fleet] in order), shoots wherever [shoot]
 * says, records every shot result and then hands it to [afterResult].
 */
internal class ScriptedBot(
    private val fleet: List<ShipPlacement> = FIXED_FLEET,
    private val place: (List<ShipPlacement>) -> ShipPlacement = { ownFleet ->
        fleet[ownFleet.size]
    },
    private val afterResult: (Shot) -> Unit = { _ ->
        // Accepts every result silently.
    },
    private val shoot: (List<Position>) -> Position = { available ->
        available.first()
    },
) : Bot {
    private val _results: MutableList<Shot> = mutableListOf()

    /** Every shot result received, in order. */
    val results: List<Shot>
        get() {
            return _results
        }

    /** Delegates the placement to [place]. */
    override fun placeShip(
        ownFleet: List<ShipPlacement>,
        remainingShipSizes: List<Int>,
    ): ShipPlacement {
        return place(ownFleet)
    }

    /** Delegates the choice to [shoot]. */
    override fun chooseShot(availablePositions: List<Position>): Position {
        return shoot(availablePositions)
    }

    /** Records the result, then runs [afterResult]. */
    override fun onShotResult(shot: Shot) {
        _results.add(shot)
        afterResult(shot)
    }
}

/**
 * Shoots the enemy's ship cells first (it knows [FIXED_FLEET]), so it wins in the minimum
 * number of shots; [afterResult] runs after every recorded result.
 */
internal fun sniper(
    afterResult: (Shot) -> Unit = { _ ->
        // Accepts every result silently.
    },
): ScriptedBot {
    val targets = FIXED_FLEET.flatMap { ship ->
        ship.cells()
    }
    return ScriptedBot(afterResult = afterResult) { available ->
        targets.firstOrNull { cell ->
            cell in available
        } ?: available.first()
    }
}
