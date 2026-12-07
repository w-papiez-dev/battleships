# Glossary

The project's domain language. Code, tests, comments and reviews use these terms with these
meanings. Types in backticks are the Kotlin types that carry the term.

## Participants

- **Player 1 / player 2:** the two sides of a game, `PlayerId.PLAYER_1` and `PlayerId.PLAYER_2`.
  The game log is written from player 1's perspective.

- **Bot:** a program that plays one side through the tournament contract `Bot`. The tournament
  bot is `ProbabilityBot`; tests also use `RandomBot` and `ScriptedBot`, and the measurement
  `HuntTargetBot`, `EdgeDensityBot` and `BaselineBot`.

- **Seat:** the engine's mutable state of one player during a game (fleet, invalid streak, shots),
  the private class `Game.Seat`.

## Board and fleet

- **Board:** a 10 x 10 grid per player (`Rules.BOARD_SIZE`). `(x,y)` is column and row, `(0,0)` is
  the top left corner.

- **Position:** one cell of the board, `Position(x, y)`.

- **Ship:** a straight line of 2 to 5 cells, described by its ship placement.

- **Fleet:** the ships of one player: one 5-cell, two 4-cell, three 3-cell and four 2-cell ships
  (`Rules.FLEET_SIZES`), held as `List<ShipPlacement>`.

- **Direction:** the way a ship extends from its first cell, `Direction.HORIZONTAL` (to the right)
  or `Direction.VERTICAL` (down).

- **Ship placement:** size, first cell and direction of one ship, `ShipPlacement`. Its cells come
  from `ShipPlacement.cells()`.

- **Ocean:** one player's board under the opponent's fire: which cells were shot and which ships
  are sunk, `Ocean`.

## Validity

- **Valid placement:** a ship placement whose size is still remaining, which lies fully on the
  board, does not overlap and shares no edge with an accepted ship; touching at corners is
  allowed. Checked by `FleetValidator.checkShip`; a rejection reason is a `PlacementViolation`.

- **Remaining ship sizes:** the sizes still to be placed, largest first
  (`FleetValidator.remainingSizes`, passed to `placeShip` as `remainingShipSizes`).

- **Available positions:** the cells not shot yet (`Ocean.availableTargets`, passed to
  `chooseShot` as `availablePositions`).

- **Invalid move:** a rejected placement, a shot at a cell that is off the board or already shot,
  or an exception in `placeShip` or `chooseShot`. The same player tries again; three invalid moves
  in a row (`Rules.MAX_CONSECUTIVE_INVALID_MOVES`) lose with `EndReason.TOO_MANY_INVALID_MOVES`.
  A valid move resets the streak.

## Play

- **Game:** one match between two bots from placement to game over, `Game`; its outcome is a
  `GameResult` with the winner, the `EndReason`, the shots of each player and both fleets.

- **Placement phase:** each player places its whole fleet through `placeShip`, one ship per call,
  before any shot is fired.

- **Move:** one bot answer that the engine judges: a ship placement (`placeShip`) or a shot
  (`chooseShot`).

- **Turn:** the right to shoot. The first shooter is drawn at random; the turn passes after every
  valid shot, also after a hit or a sink.

- **Shot:** a valid shot at a position and its result, `Shot`.

- **Shot result:** `ShotResult.MISS` (water), `ShotResult.HIT` (a ship cell) or `ShotResult.SUNK`
  (the last cell of a ship).

- **Sunk ship:** a ship with every cell hit. A `SUNK` shot carries its exact placement in
  `Shot.sunkShip`. The game ends when the last ship of a fleet is sunk (`EndReason.FLEET_SUNK`).

- **Notification:** `onShotResult`, which tells the shooter the result of its own valid shot. It is
  not a move: an exception there is reported (`GameListener.onShotResultFailed`) but never invalid
  and never losing.

## Limits

- **Move time limit:** 500 ms for every bot call, `Rules.MOVE_TIME_LIMIT`, enforced by
  `MoveTimer` on a worker thread.

- **Timeout:** a bot call that did not answer within the limit, `MoveOutcome.TimedOut`. It loses
  the game (`EndReason.MOVE_TIMEOUT`), except a notification timeout after the shot that sank the
  last ship, which still wins.

## Output

- **Game log:** the file `ships-game-yyyyMMdd-HHmmss.log` written by `GameLogWriter`, one
  `HH:mm:ss.SSS`-stamped line per event: `place-ship`, `shot`, `enemy-shot`, `game-over`,
  `enemy-ship`.

- **Seed:** the starting value of a seeded `Random(seed)`. The same seed replays the same game,
  which tests rely on.

## Measurement (ADR 11)

- **Candidate:** the bot in `src/main` whose change is being measured,
  `MeasuredBot.CANDIDATE`.

- **Baseline:** `BaselineBot`, a frozen copy of `ProbabilityBot` at commit d5e42ee that never
  changes, `MeasuredBot.BASELINE`.

- **Opponent type:** a bot the candidate and the baseline are both measured against,
  `Opponent`; it also places the fleets for solo shooting.

- **Solo shooting:** one bot shoots alone at a fleet placed by an opponent type until the fleet
  is sunk (`SoloRunner`); its number is the shots to sink.

- **Shots to sink:** the number of shots solo shooting needs to sink a whole fleet; lower is
  better.

- **Forfeit:** a measured game that ended other than by a sunk fleet (a timeout or too many
  invalid moves), `MatchSummary.forfeits`.

- **Acceptance rule:** the three conditions a candidate must pass to replace the bot, checked
  by `Acceptance`; a failed condition rejects the candidate.
