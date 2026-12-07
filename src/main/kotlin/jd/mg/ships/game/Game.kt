package jd.mg.ships.game

import jd.mg.ships.tournament.api.Bot
import jd.mg.ships.tournament.api.Position
import jd.mg.ships.tournament.api.ShipPlacement
import jd.mg.ships.tournament.api.Shot
import kotlin.random.Random
import kotlin.time.Duration

/**
 * One game between two bots: placement phase, random first shooter, then alternating shots
 * until a fleet is sunk or a player forfeits (three invalid moves in a row, or a move over the
 * time limit). A Game is single-use: [play] runs once.
 */
@Suppress("TooManyFunctions") // ADR 10: readability rule 5 keeps functions short
internal class Game(
    player1: Bot,
    player2: Bot,
    private val listener: GameListener = object : GameListener {},
    private val random: Random = Random.Default,
    private val moveTimeLimit: Duration = Rules.MOVE_TIME_LIMIT,
) {
    private val bots: Map<PlayerId, Bot> = mapOf(
        PlayerId.PLAYER_1 to player1,
        PlayerId.PLAYER_2 to player2,
    )
    private var started: Boolean = false

    init {
        require(moveTimeLimit.isPositive()) {
            "moveTimeLimit must be positive, was $moveTimeLimit"
        }
    }

    /** Plays the whole game and returns its result; the bot threads are stopped afterwards. */
    fun play(): GameResult {
        check(!started) {
            "This game was already played; create a new Game"
        }
        started = true
        val timers: MutableMap<PlayerId, MoveTimer> = mutableMapOf()
        for (id in PlayerId.entries) {
            timers[id] = MoveTimer(moveTimeLimit, "bot-$id")
        }
        try {
            val seats: MutableMap<PlayerId, Seat> = mutableMapOf()
            for (id in PlayerId.entries) {
                seats[id] = Seat(id, bots.getValue(id), timers.getValue(id))
            }
            return playPhases(seats)
        } finally {
            for (timer in timers.values) {
                timer.close()
            }
        }
    }

    private fun playPhases(seats: Map<PlayerId, Seat>): GameResult {
        for (seat in seats.values) {
            val forfeitReason: EndReason? = placeFleet(seat)
            if (forfeitReason != null) {
                return finish(seats, seat.id.opponent(), forfeitReason)
            }
        }
        // Oceans exist only once both fleets are complete, so the shooting phase cannot start
        // on a half-placed board.
        val oceans: MutableMap<PlayerId, Ocean> = mutableMapOf()
        for (seat in seats.values) {
            oceans[seat.id] = Ocean(seat.fleet.toList())
        }
        return playShots(seats, oceans)
    }

    private fun playShots(seats: Map<PlayerId, Seat>, oceans: Map<PlayerId, Ocean>): GameResult {
        var shooterId: PlayerId = drawFirstShooter()
        while (true) {
            val shooter: Seat = seats.getValue(shooterId)
            val endReason: EndReason? = takeShot(shooter, oceans.getValue(shooterId.opponent()))
            if (endReason != null) {
                return finish(seats, winnerFor(shooterId, endReason), endReason)
            }
            shooterId = shooterId.opponent()
        }
    }

    private fun drawFirstShooter(): PlayerId {
        if (random.nextBoolean()) {
            return PlayerId.PLAYER_1
        } else {
            return PlayerId.PLAYER_2
        }
    }

    /** Sinking the fleet wins for the shooter; any other ending is the shooter's forfeit. */
    private fun winnerFor(shooter: PlayerId, endReason: EndReason): PlayerId {
        when (endReason) {
            EndReason.FLEET_SUNK -> {
                return shooter
            }

            EndReason.TOO_MANY_INVALID_MOVES, EndReason.MOVE_TIMEOUT -> {
                return shooter.opponent()
            }
        }
    }

    /**
     * Returns the forfeit reason when the bot fails to place its fleet,
     * null when the fleet is complete.
     */
    @Suppress("ReturnCount") // ADR 10: plain return in each branch
    private fun placeFleet(seat: Seat): EndReason? {
        while (seat.fleet.size < Rules.FLEET_SIZES.size) {
            val remaining: List<Int> = FleetValidator.remainingSizes(seat.fleet)
            val accepted: List<ShipPlacement> = seat.fleet.toList()
            val outcome: MoveOutcome<ShipPlacement> = seat.timer.call {
                seat.bot.placeShip(accepted, remaining)
            }
            when (outcome) {
                MoveOutcome.TimedOut -> {
                    return EndReason.MOVE_TIMEOUT
                }

                is MoveOutcome.Failed -> {
                    registerInvalid(seat, "placeShip threw ${outcome.error}")
                }

                is MoveOutcome.Completed -> {
                    acceptOrRejectShip(seat, accepted, remaining, outcome.value)
                }
            }
            if (seat.invalidStreak >= Rules.MAX_CONSECUTIVE_INVALID_MOVES) {
                return EndReason.TOO_MANY_INVALID_MOVES
            }
        }
        return null
    }

    private fun acceptOrRejectShip(
        seat: Seat,
        accepted: List<ShipPlacement>,
        remaining: List<Int>,
        ship: ShipPlacement,
    ) {
        val violation: PlacementViolation? = FleetValidator.checkShip(accepted, ship, remaining)
        if (violation != null) {
            registerInvalid(seat, "placement $ship rejected: $violation")
            return
        }
        seat.fleet.add(ship)
        seat.invalidStreak = 0
        listener.onShipPlaced(seat.id, ship)
    }

    /**
     * Lets [shooter] shoot until it makes a valid shot; returns a reason when this ends the game.
     */
    @Suppress("ReturnCount") // ADR 10: plain return in each branch
    private fun takeShot(shooter: Seat, ocean: Ocean): EndReason? {
        while (true) {
            val available: List<Position> = ocean.availableTargets()
            val outcome: MoveOutcome<Position> = shooter.timer.call {
                shooter.bot.chooseShot(available)
            }
            when (outcome) {
                MoveOutcome.TimedOut -> {
                    return EndReason.MOVE_TIMEOUT
                }

                is MoveOutcome.Failed -> {
                    registerInvalid(shooter, "chooseShot threw ${outcome.error}")
                }

                is MoveOutcome.Completed -> {
                    val position: Position = outcome.value
                    if (ocean.canBeShot(position)) {
                        return fireShot(shooter, ocean, position)
                    }
                    registerInvalid(shooter, "shot at $position is not available")
                }
            }
            if (shooter.invalidStreak >= Rules.MAX_CONSECUTIVE_INVALID_MOVES) {
                return EndReason.TOO_MANY_INVALID_MOVES
            }
        }
    }

    /**
     * Applies a valid shot and tells the shooter the result;
     * returns a reason when this ends the game.
     */
    private fun fireShot(shooter: Seat, ocean: Ocean, position: Position): EndReason? {
        val shot: Shot = ocean.receiveShot(position)
        shooter.invalidStreak = 0
        shooter.shots++
        listener.onShot(shooter.id, shot)
        val notificationEnd: EndReason? = notifyShotResult(shooter, shot)
        // The sinking shot has already won: a slow or failing onShotResult afterwards cannot
        // turn that win into a forfeit.
        if (ocean.allSunk()) {
            return EndReason.FLEET_SUNK
        }
        return notificationEnd
    }

    /**
     * The result notification shares the move's time limit. An exception there is not a shot
     * and does not undo the valid shot, so it is only reported, never counted as invalid.
     */
    private fun notifyShotResult(shooter: Seat, shot: Shot): EndReason? {
        val notification: MoveOutcome<Unit> = shooter.timer.call {
            shooter.bot.onShotResult(shot)
        }
        val endReason: EndReason?
        when (notification) {
            MoveOutcome.TimedOut -> {
                endReason = EndReason.MOVE_TIMEOUT
            }

            is MoveOutcome.Failed -> {
                listener.onShotResultFailed(shooter.id, notification.error)
                endReason = null
            }

            is MoveOutcome.Completed -> {
                endReason = null
            }
        }
        return endReason
    }

    private fun finish(
        seats: Map<PlayerId, Seat>,
        winner: PlayerId,
        reason: EndReason,
    ): GameResult {
        val shots: MutableMap<PlayerId, Int> = mutableMapOf()
        val fleets: MutableMap<PlayerId, List<ShipPlacement>> = mutableMapOf()
        for (seat in seats.values) {
            shots[seat.id] = seat.shots
            fleets[seat.id] = seat.fleet.toList()
        }
        val result: GameResult = GameResult(
            winner = winner,
            reason = reason,
            shots = shots,
            fleets = fleets,
        )
        listener.onGameOver(result)
        return result
    }

    private fun registerInvalid(seat: Seat, reason: String) {
        seat.invalidStreak++
        listener.onInvalidMove(seat.id, reason)
    }

    /** Mutable state of one player during the game; its board under fire lives in an Ocean. */
    private class Seat(val id: PlayerId, val bot: Bot, val timer: MoveTimer) {
        val fleet: MutableList<ShipPlacement> = mutableListOf()
        var invalidStreak: Int = 0
        var shots: Int = 0
    }
}
