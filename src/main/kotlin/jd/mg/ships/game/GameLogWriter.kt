package jd.mg.ships.game

import jd.mg.ships.tournament.api.Direction
import jd.mg.ships.tournament.api.ShipPlacement
import jd.mg.ships.tournament.api.Shot
import jd.mg.ships.tournament.api.ShotResult
import java.time.Clock
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/**
 * Writes the game log from player 1's perspective, one timestamped line per event.
 * Invalid moves are not logged: the log format has no line type for them.
 */
internal class GameLogWriter(private val out: Appendable, private val clock: Clock) : GameListener {

    /** Logs player 1's placements only. */
    override fun onShipPlaced(player: PlayerId, ship: ShipPlacement) {
        if (player == PlayerId.PLAYER_1) {
            write("place-ship: ${describe(ship)}")
        }
    }

    /** Logs a shot as `shot` (player 1) or `enemy-shot` (player 2). */
    override fun onShot(shooter: PlayerId, shot: Shot) {
        val kind: String
        when (shooter) {
            PlayerId.PLAYER_1 -> {
                kind = "shot"
            }

            PlayerId.PLAYER_2 -> {
                kind = "enemy-shot"
            }
        }
        val position: String = describe(shot.position.x, shot.position.y)
        write("$kind: pos=$position result=${describeResult(shot)}")
    }

    /** Logs the outcome for player 1, then reveals the enemy fleet. */
    override fun onGameOver(result: GameResult) {
        val outcome: String
        when (result.winner) {
            PlayerId.PLAYER_1 -> {
                outcome = "win"
            }

            PlayerId.PLAYER_2 -> {
                outcome = "loss"
            }
        }
        val ownShots: Int = result.shots.getValue(PlayerId.PLAYER_1)
        val enemyShots: Int = result.shots.getValue(PlayerId.PLAYER_2)
        write("game-over: result=$outcome total-shots=$ownShots enemy-total-shots=$enemyShots")
        for (ship in result.fleets.getValue(PlayerId.PLAYER_2)) {
            write("enemy-ship: ${describe(ship)}")
        }
    }

    private fun write(line: String) {
        val time: String = LocalDateTime.now(clock).format(TIME_FORMAT)
        out.append(time)
        out.append(' ')
        out.append(line)
        out.append('\n')
    }

    private fun describe(ship: ShipPlacement): String {
        val direction: String
        when (ship.direction) {
            Direction.HORIZONTAL -> {
                direction = "horizontal"
            }

            Direction.VERTICAL -> {
                direction = "vertical"
            }
        }
        return "size=${ship.size} pos=${describe(ship.position.x, ship.position.y)} dir=$direction"
    }

    private fun describe(x: Int, y: Int): String {
        return "($x,$y)"
    }

    private fun describeResult(shot: Shot): String {
        val description: String
        when (shot.result) {
            ShotResult.MISS -> {
                description = "miss"
            }

            ShotResult.HIT -> {
                description = "hit"
            }

            ShotResult.SUNK -> {
                val sunkShip: ShipPlacement = checkNotNull(shot.sunkShip) {
                    "SUNK shot at ${shot.position} carries no sunk ship"
                }
                description = "sunk ship-size=${sunkShip.size}"
            }
        }
        return description
    }

    /** Formats shared by the log lines and the log file name. */
    companion object {
        private val TIME_FORMAT: DateTimeFormatter = DateTimeFormatter.ofPattern("HH:mm:ss.SSS")
        private val FILE_STAMP: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss")

        /** File name required by the task: `ships-game-yyyyMMdd-HHmmss.log`. */
        fun fileName(clock: Clock): String {
            val stamp: String = LocalDateTime.now(clock).format(FILE_STAMP)
            return "ships-game-$stamp.log"
        }
    }
}
