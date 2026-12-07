package jd.mg.ships.bot

import jd.mg.ships.tournament.api.Bot
import jd.mg.ships.tournament.api.Direction
import jd.mg.ships.tournament.api.Position
import jd.mg.ships.tournament.api.ShipPlacement
import jd.mg.ships.tournament.api.Shot
import kotlin.random.Random

/**
 * Tournament bot: random legal fleet, probability-density shooting.
 *
 * Every call falls back to a legal answer on any internal problem, because an exception
 * or an illegal move costs a strike in the tournament. [random] drives the fleet and the
 * shot choice; it is public because the app module seeds both bots to replay a game.
 */
class ProbabilityBot(private val random: Random) : Bot {

    /** Public no-argument constructor required by the tournament. */
    constructor() : this(Random.Default)

    private val planner: FleetPlanner = FleetPlanner(random)
    private val targeting: TargetingMap = TargetingMap()
    private var plannedFleet: List<ShipPlacement> = emptyList()
    private var lastProposal: ShipPlacement? = null

    /** Returns the next ship of the planned fleet, or any legal placement when planning fails. */
    override fun placeShip(
        ownFleet: List<ShipPlacement>,
        remainingShipSizes: List<Int>,
    ): ShipPlacement {
        val planned = try {
            proposePlacement(ownFleet, remainingShipSizes)
        } catch (_: RuntimeException) {
            null
        }
        val proposal = planned ?: anyPlacement(ownFleet, remainingShipSizes)
        lastProposal = proposal
        return proposal
    }

    /** Returns the most promising cell; a random available cell if targeting fails. */
    override fun chooseShot(availablePositions: List<Position>): Position {
        // An engine never asks with no cell left; if one does, an invalid answer costs a strike,
        // while random() on an empty list would throw.
        if (availablePositions.isEmpty()) {
            return Position(0, 0)
        }
        return try {
            targeting.bestTarget(availablePositions, random)
        } catch (_: RuntimeException) {
            availablePositions.random(random)
        }
    }

    /** Feeds the result of our own shot into the targeting map. */
    override fun onShotResult(shot: Shot) {
        try {
            targeting.record(shot)
        } catch (_: RuntimeException) {
            // Losing one observation only weakens targeting; it must never break the game.
        }
    }

    private fun proposePlacement(
        ownFleet: List<ShipPlacement>,
        remainingSizes: List<Int>,
    ): ShipPlacement? {
        val previous = lastProposal
        val rejected = previous != null && previous !in ownFleet
        if (rejected || !planFits(ownFleet, remainingSizes)) {
            val newPlan = planner.completeLayout(ownFleet, remainingSizes)
            if (newPlan == null) {
                return null
            }
            plannedFleet = newPlan
        }
        return plannedFleet.firstOrNull { ship ->
            ship !in ownFleet
        }
    }

    /**
     * The plan is still usable when it extends the accepted fleet with exactly the remaining sizes.
     */
    private fun planFits(ownFleet: List<ShipPlacement>, remainingSizes: List<Int>): Boolean {
        if (!plannedFleet.containsAll(ownFleet)) {
            return false
        }
        val pendingShips = plannedFleet.filter { ship ->
            ship !in ownFleet
        }
        val pendingSizes = pendingShips.map { it.size }.sorted()
        return pendingSizes == remainingSizes.sorted()
    }

    private fun anyPlacement(
        ownFleet: List<ShipPlacement>,
        remainingSizes: List<Int>,
    ): ShipPlacement {
        val size = remainingSizes.maxOrNull() ?: FLEET_SIZES.last()
        val legal = planner.legalPlacements(ownFleet, size)
        if (legal.isEmpty()) {
            return ShipPlacement(size, Position(0, 0), Direction.HORIZONTAL)
        }
        return legal.random(random)
    }
}
