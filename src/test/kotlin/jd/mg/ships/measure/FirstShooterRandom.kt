package jd.mg.ships.measure

import kotlin.random.Random

/**
 * The Random handed to `Game`, which draws only the first shooter from it: player 1 shoots
 * first when [player1First]. Any other draw fails loudly, because a measurement that silently
 * stopped alternating the first shooter would be biased.
 */
internal class FirstShooterRandom(private val player1First: Boolean) : Random() {

    /** Game.drawFirstShooter picks player 1 on true. */
    override fun nextBoolean(): Boolean {
        return player1First
    }

    /** Not used by Game; a new use must be thought through before the numbers are trusted. */
    override fun nextBits(bitCount: Int): Int {
        throw UnsupportedOperationException("Game drew more than the first shooter")
    }
}
