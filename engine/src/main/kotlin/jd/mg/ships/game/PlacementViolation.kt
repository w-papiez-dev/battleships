package jd.mg.ships.game

/** Why a ship placement was rejected. */
internal enum class PlacementViolation {
    SIZE_NOT_REMAINING,
    OUT_OF_BOUNDS,
    OVERLAP,
    TOUCHES_EDGE,
}
