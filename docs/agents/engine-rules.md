# Engine rules

Rules for production code in `src/main/kotlin`; the style of every line is in `readability.md`.

## Tournament contract

- The contract, bot and log constraints are in `CLAUDE.md`, "Hard constraints".

## Game logic

- The board decides the game over the outcome of the notification: `Game.fireShot` checks
  `ocean.allSunk()` after `notifyShotResult`, so a shot that sinks the last ship wins even if
  the notification times out or throws; `onShotResult` is a notification, not a move (ADR 02).
- Every result of a sealed or enum type (such as `MoveOutcome`) is handled by an exhaustive
  `when (subject)` statement without `else`, so the compiler checks every case; no case is
  dropped silently. A `when` that yields a value returns it or assigns a declared `val` in
  each branch; branches of plain statements are allowed, as in `Game.takeShot` (ADR 10).
- Time and randomness are parameters with production defaults (`Clock.systemDefaultZone()`,
  `Random.Default`, as in `playOneGame`); logic never creates its own clock or an unseeded
  `Random` inside (ADR 06).

## Visibility

- Default visibility is `internal`, and `private` where nothing outside the class or file uses
  it; public are only `main` and `ProbabilityBot` with its no-argument constructor (ADR 09).
- Public is Kotlin's default, so the `public` modifier is never written (ADR 10).

## Scope of a change

- Change only what was asked; behaviour stays unchanged unless the task asks to change it.
- Remove the functions, parameters and constants the change leaves unused: no dead code.
