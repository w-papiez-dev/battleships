package jd.mg.ships.measure

import jd.mg.ships.game.FleetValidator
import jd.mg.ships.game.Rules
import jd.mg.ships.game.cells
import jd.mg.ships.game.isOnBoard
import jd.mg.ships.tournament.api.Direction
import jd.mg.ships.tournament.api.Position
import jd.mg.ships.tournament.api.ShipPlacement
import kotlin.random.Random

/**
 * Random legal fleets for the test opponents, built with the engine's rules so the yardstick
 * does not move when the bot's own geometry changes.
 */
internal object FleetLayouts {

    // A dead end needs a restart only rarely, so this bound is never reached in practice.
    private const val MAX_ATTEMPTS: Int = 200

    private const val LAST_LINE: Int = Rules.BOARD_SIZE - 1

    /** A complete legal fleet, largest ship first; with [hugEdges] ships touch the board edge. */
    fun randomFleet(random: Random, hugEdges: Boolean): List<ShipPlacement> {
        var attempt: Int = 0
        while (attempt < MAX_ATTEMPTS) {
            val fleet: List<ShipPlacement>? = tryFleet(random, hugEdges)
            if (fleet != null) {
                return fleet
            }
            attempt++
        }
        error("no legal fleet after $MAX_ATTEMPTS attempts")
    }

    /** Every placement of a ship of [size] that lies fully on the board. */
    fun placementsOnBoard(size: Int): List<ShipPlacement> {
        val placements: MutableList<ShipPlacement> = mutableListOf()
        for (direction in Direction.entries) {
            for (y in 0 until Rules.BOARD_SIZE) {
                for (x in 0 until Rules.BOARD_SIZE) {
                    val placement: ShipPlacement = ShipPlacement(size, Position(x, y), direction)
                    if (liesOnBoard(placement)) {
                        placements.add(placement)
                    }
                }
            }
        }
        return placements
    }

    /** True when a cell of [ship] lies in the outer row or column of the board. */
    fun touchesBoardEdge(ship: ShipPlacement): Boolean {
        for (cell in ship.cells()) {
            val onOuterColumn: Boolean = cell.x == 0 || cell.x == LAST_LINE
            val onOuterRow: Boolean = cell.y == 0 || cell.y == LAST_LINE
            if (onOuterColumn || onOuterRow) {
                return true
            }
        }
        return false
    }

    private fun tryFleet(random: Random, hugEdges: Boolean): List<ShipPlacement>? {
        val fleet: MutableList<ShipPlacement> = mutableListOf()
        for (size in Rules.FLEET_SIZES) {
            val candidates: List<ShipPlacement> = candidatePlacements(fleet, size, hugEdges)
            if (candidates.isEmpty()) {
                return null
            }
            fleet.add(candidates.random(random))
        }
        return fleet
    }

    @Suppress("ReturnCount") // ADR 10: plain return in each branch
    private fun candidatePlacements(
        fleet: List<ShipPlacement>,
        size: Int,
        hugEdges: Boolean,
    ): List<ShipPlacement> {
        val legal: List<ShipPlacement> = legalPlacements(fleet, size)
        if (!hugEdges) {
            return legal
        }
        val onEdge: MutableList<ShipPlacement> = mutableListOf()
        for (placement in legal) {
            if (touchesBoardEdge(placement)) {
                onEdge.add(placement)
            }
        }
        if (onEdge.isEmpty()) {
            return legal
        }
        return onEdge
    }

    private fun legalPlacements(fleet: List<ShipPlacement>, size: Int): List<ShipPlacement> {
        val remaining: List<Int> = FleetValidator.remainingSizes(fleet)
        val legal: MutableList<ShipPlacement> = mutableListOf()
        for (placement in placementsOnBoard(size)) {
            if (FleetValidator.checkShip(fleet, placement, remaining) == null) {
                legal.add(placement)
            }
        }
        return legal
    }

    private fun liesOnBoard(placement: ShipPlacement): Boolean {
        for (cell in placement.cells()) {
            if (!cell.isOnBoard()) {
                return false
            }
        }
        return true
    }
}
