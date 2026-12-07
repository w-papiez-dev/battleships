package jd.mg.ships.game

import jd.mg.ships.tournament.api.Shot

/** Test listener that remembers every shot, invalid move, failed notification and the result. */
internal class RecordingListener : GameListener {
    private val _shots: MutableList<Pair<PlayerId, Shot>> = mutableListOf()
    private val _invalidMoves: MutableList<PlayerId> = mutableListOf()
    private val _shotResultFailures: MutableList<PlayerId> = mutableListOf()

    /** Shooter and shot of every valid shot, in order. */
    val shots: List<Pair<PlayerId, Shot>>
        get() {
            return _shots
        }

    /** Shooter of every valid shot, in order. */
    val shooters: List<PlayerId>
        get() {
            val shooters: MutableList<PlayerId> = mutableListOf()
            for (shooterAndShot in _shots) {
                shooters.add(shooterAndShot.first)
            }
            return shooters
        }

    /** Player of every invalid move, in order. */
    val invalidMoves: List<PlayerId>
        get() {
            return _invalidMoves
        }

    /** Player of every onShotResult that threw, in order. */
    val shotResultFailures: List<PlayerId>
        get() {
            return _shotResultFailures
        }

    /** The final result, null until the game is over. */
    var result: GameResult? = null
        private set

    /** Records the shooter and the shot. */
    override fun onShot(shooter: PlayerId, shot: Shot) {
        _shots.add(Pair(shooter, shot))
    }

    /** Records who made the invalid move. */
    override fun onInvalidMove(player: PlayerId, reason: String) {
        _invalidMoves.add(player)
    }

    /** Records whose result notification failed. */
    override fun onShotResultFailed(player: PlayerId, error: Throwable) {
        _shotResultFailures.add(player)
    }

    /** Records the result. */
    override fun onGameOver(result: GameResult) {
        this.result = result
    }
}
