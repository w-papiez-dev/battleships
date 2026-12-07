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
 * shot choice; the app and the tests seed it to replay a game.
 */
class ProbabilityBot internal constructor(private val random: Random) : Bot {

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
        var planned: ShipPlacement?
        try {
            planned = proposePlacement(ownFleet, remainingShipSizes)
        } catch (_: RuntimeException) {
            planned = null
        }
        val proposal: ShipPlacement
        if (planned != null) {
            proposal = planned
        } else {
            proposal = anyPlacement(ownFleet, remainingShipSizes)
        }
        lastProposal = proposal
        return proposal
    }

    /** Returns the most promising cell; a random available cell if targeting fails. */
    @Suppress("ReturnCount") // ADR 10: plain return in each branch
    override fun chooseShot(availablePositions: List<Position>): Position {
        // An engine never asks with no cell left; if one does, an invalid answer costs a strike,
        // while random() on an empty list would throw.
        if (availablePositions.isEmpty()) {
            return Position(0, 0)
        }
        try {
            return targeting.bestTarget(availablePositions, random)
        } catch (_: RuntimeException) {
            return availablePositions.random(random)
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

    @Suppress("ReturnCount") // ADR 10: plain return in each branch
    private fun proposePlacement(
        ownFleet: List<ShipPlacement>,
        remainingSizes: List<Int>,
    ): ShipPlacement? {
        val previous: ShipPlacement? = lastProposal
        val rejected: Boolean = previous != null && !ownFleet.contains(previous)
        if (rejected || !planFits(ownFleet, remainingSizes)) {
            val newPlan: List<ShipPlacement>? = planner.completeLayout(ownFleet, remainingSizes)
            if (newPlan == null) {
                return null
            }
            plannedFleet = newPlan
        }
        for (ship in plannedFleet) {
            if (!ownFleet.contains(ship)) {
                return ship
            }
        }
        return null
    }

    /**
     * The plan is still usable when it extends the accepted fleet with exactly the remaining sizes.
     */
    private fun planFits(ownFleet: List<ShipPlacement>, remainingSizes: List<Int>): Boolean {
        if (!plannedFleet.containsAll(ownFleet)) {
            return false
        }
        val pendingSizes: MutableList<Int> = mutableListOf()
        for (ship in plannedFleet) {
            if (!ownFleet.contains(ship)) {
                pendingSizes.add(ship.size)
            }
        }
        pendingSizes.sort()
        return pendingSizes == remainingSizes.sorted()
    }

    private fun anyPlacement(
        ownFleet: List<ShipPlacement>,
        remainingSizes: List<Int>,
    ): ShipPlacement {
        val largestRemaining: Int? = remainingSizes.maxOrNull()
        val size: Int
        if (largestRemaining != null) {
            size = largestRemaining
        } else {
            size = FLEET_SIZES.last()
        }
        val legal: List<ShipPlacement> = planner.legalPlacements(ownFleet, size)
        if (legal.isEmpty()) {
            return ShipPlacement(size, Position(0, 0), Direction.HORIZONTAL)
        }
        return legal.random(random)
    }
}
