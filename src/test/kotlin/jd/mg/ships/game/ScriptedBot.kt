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
    private val place: (List<ShipPlacement>) -> ShipPlacement = { ownFleet: List<ShipPlacement> ->
        fleet[ownFleet.size]
    },
    private val afterResult: (Shot) -> Unit = { _: Shot ->
        // Accepts every result silently.
    },
    private val shoot: (List<Position>) -> Position = { available: List<Position> ->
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
    afterResult: (Shot) -> Unit = { _: Shot ->
        // Accepts every result silently.
    },
): ScriptedBot {
    val targets: MutableList<Position> = mutableListOf()
    for (ship in FIXED_FLEET) {
        targets.addAll(ship.cells())
    }
    return ScriptedBot(
        afterResult = afterResult,
        shoot = { available: List<Position> ->
            firstTargetLeft(targets, available)
        },
    )
}

/** The first of [targets] still in [available], or the first available cell when none is. */
private fun firstTargetLeft(targets: List<Position>, available: List<Position>): Position {
    for (target in targets) {
        if (available.contains(target)) {
            return target
        }
    }
    return available.first()
}
