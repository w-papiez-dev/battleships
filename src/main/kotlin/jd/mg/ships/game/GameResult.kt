package jd.mg.ships.game

import jd.mg.ships.tournament.api.ShipPlacement

/** Final state of a game: winner, reason, shots fired by each player and both fleets. */
internal data class GameResult(
    val winner: PlayerId,
    val reason: EndReason,
    val shots: Map<PlayerId, Int>,
    val fleets: Map<PlayerId, List<ShipPlacement>>,
)
