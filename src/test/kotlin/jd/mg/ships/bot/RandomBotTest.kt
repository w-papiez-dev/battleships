package jd.mg.ships.bot

import jd.mg.ships.game.fleetProblem
import jd.mg.ships.game.refereeRemainingSizes
import jd.mg.ships.tournament.api.Position
import jd.mg.ships.tournament.api.ShipPlacement
import kotlin.random.Random
import kotlin.test.Test
import kotlin.test.assertContains
import kotlin.test.assertNull

/** The baseline bot plays legally. */
class RandomBotTest {
    @Test
    fun `places a legal fleet and shoots only available cells`() {
        for (seed in 0 until GAMES) {
            val bot: RandomBot = RandomBot(Random(seed))
            val fleet: MutableList<ShipPlacement> = mutableListOf()
            while (fleet.size < FLEET_SIZES.size) {
                fleet.add(bot.placeShip(fleet.toList(), refereeRemainingSizes(fleet)))
            }
            assertNull(fleetProblem(fleet))
            val available: List<Position> = listOf(Position(1, 1), Position(7, 3))
            assertContains(available, bot.chooseShot(available))
        }
    }

    private companion object {
        private const val GAMES: Int = 100
    }
}
