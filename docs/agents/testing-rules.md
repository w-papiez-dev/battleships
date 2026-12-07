# Testing rules

Rules for tests in `src/test/kotlin` and `src/test/resources`; tests also follow `readability.md`.

## Form

- Use `kotlin.test` (`@Test`, `assertEquals`, `assertTrue`, `assertNull`, `assertContains`,
  `assertFailsWith`) on JUnit 5.
- A test name is in backticks, in English, and states a behaviour
  (`` `three invalid shots in a row lose the game` ``).
- `// given`, `// when`, `// then` comments are welcome when a test is longer than a few lines.
- Named constants instead of magic numbers.
- A `when` on an enum or sealed type is exhaustive, without an `else` branch, so the compiler
  checks every case.

## Replayable tests

- Randomness is always seeded (`Random(seed)`) and time comes from `testClock()`, so a failure
  can be replayed.
- Every full game in tests is seeded; a new entry point that plays a game gets a test that the
  same seed replays the same game.

## Helpers

- Reuse the shared test helpers listed in `CLAUDE.md` (Layout) before writing new ones.
- Test helpers are `internal` (ADR 09).
- Remove a test helper no test uses any more.

## What to test

- A test must prove something: it covers the change and fails when the behaviour it names
  breaks.
- For a bug, first write a test that reproduces it and fails, then report it for the coder.
- Test every rule of the task for every bot method it applies to: a timeout or an exception
  can happen in `placeShip`, `chooseShot` and `onShotResult`, so each gets its own test.
- These edge cases always have tests:
  - the shot that sinks the last ship wins even with a slow or throwing `onShotResult`;
  - board edges: `(9,9)` is on the board, `(10,0)`, `(0,10)` and `(-1,0)` are off it;
  - the third invalid move in a row loses, and a valid move resets the streak.

## Timing tests

- Timing tests must not depend on machine speed: use a generous margin over the time they
  measure (far below the 500 ms limit only where the contract needs it), never a tight limit
  of a few dozen milliseconds.
- A slow bot sleeps until interrupted (`sleepUntilInterrupted`) instead of for a fixed time.

## Measurement (ADR 11)

- The measurement stays in `src/test/kotlin/jd/mg/ships/measure/` and runs only through
  `./gradlew measureBot`; never from `app/Main.kt`, the `run` task or `build`.
- Never change `measure/baseline/`; the baseline is the fixed yardstick.
- Test opponents never use the bot's `FleetPlanner` or `TargetingMap`, so a candidate does not
  change the opponents it is measured against.
- Every measured game and solo run is replayable from its index alone.
