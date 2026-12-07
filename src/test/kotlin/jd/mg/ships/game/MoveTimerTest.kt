package jd.mg.ships.game

import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertIs
import kotlin.time.Duration
import kotlin.time.Duration.Companion.milliseconds

/** Outcomes of a timed bot call and the spent state after a timeout. */
class MoveTimerTest {

    @Test
    fun `returns the value of a call within the limit`() {
        MoveTimer(GENEROUS_LIMIT, "test-bot").use { timer ->
            assertEquals(MoveOutcome.Completed(ANSWER), timer.call { ANSWER })
        }
    }

    @Test
    fun `returns the exception of a failing call`() {
        MoveTimer(GENEROUS_LIMIT, "test-bot").use { timer ->
            val outcome = timer.call {
                error("bot bug")
            }
            assertIs<MoveOutcome.Failed>(outcome)
            assertIs<IllegalStateException>(outcome.error)
        }
    }

    @Test
    fun `is spent after a timeout`() {
        // given
        MoveTimer(SHORT_LIMIT, "test-bot").use { timer ->
            // when
            val outcome = timer.call {
                sleepUntilInterrupted()
            }

            // then
            assertEquals(MoveOutcome.TimedOut, outcome)
            assertFailsWith<IllegalStateException> {
                timer.call { ANSWER }
            }
        }
    }

    private companion object {
        const val ANSWER: Int = 42
        val GENEROUS_LIMIT: Duration = 5_000.milliseconds
        val SHORT_LIMIT: Duration = 250.milliseconds
    }
}
