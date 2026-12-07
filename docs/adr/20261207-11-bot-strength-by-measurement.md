# Bot strength decided by measurement

**Context.** The bot plays a tournament against an unknown bot, so a change that looks
stronger on paper may lose games. Whether a change helps is measured, never predicted. ADR 03
keeps every run of the program to one game, so many games can only be played outside it.

**Decision.** Every bot change is accepted or rejected by a seeded measurement and a rule fixed
before the measurement (`Acceptance`).

- The acceptance rule; the candidate is the bot in `src/main`, the baseline the frozen bot:
  - (a) over 1000 seeded full games against the baseline the candidate wins clearly more than
    half: the lower bound of the 95% Wilson interval of its win rate is above 50%;
  - (b) against every opponent type its mean solo shots-to-sink and its win rate are not
    worse than the baseline's beyond noise: worse counts only when the two 95% intervals are
    apart;
  - (c) its slowest single call stays below 300 ms (`Acceptance.CALL_LIMIT`) and no game ends
    other than by a sunk fleet.
- A rejected candidate is reverted in `src/main` and recorded below with its numbers.
- Before the revert, the candidate's diff (a patch file or a commit hash) is kept and named
  in its section, so its numbers can be reproduced.
- The harness lives in the test source set, package `jd.mg.ships.measure`, and runs through
  `./gradlew measureBot` (`-PmeasureArgs="games=N threads=N"`, defaults 1000 games and all
  processors but one). It prints the report and writes `build/reports/measure-bot.md`.
- Measured bots (`MeasuredBot`): the candidate `ProbabilityBot` and `BaselineBot`, a frozen
  copy of `ProbabilityBot` at commit d5e42ee in `measure/baseline/`.
- Opponent types (`Opponent`): `RandomBot`, `HuntTargetBot` (checkerboard search, then shots
  around hits), `BaselineBot` and `EdgeDensityBot` (ships along the board edge, density with
  edge placements weighted 4x). Opponents build fleets with the frozen planner or the engine's
  rules, never with the bot's `FleetPlanner`, so a candidate does not move its yardstick.
- Solo shooting (`SoloRunner`): the bot shoots alone at a fleet placed by an opponent type
  until it is sunk. Full games (`MatchRunner`) go through `Game`.
- Seeds: run or game `i` seeds the measured bot with `Random(i)` and the opponent with
  `Random(i + 1_000_000)`, so the candidate and the baseline meet the same fleets and
  opponents. The measured bot's side alternates every game and the first shooter every two
  games (`FirstShooterRandom`). Games run in parallel (`ParallelGames`) but come back in game
  order, so only call times differ between runs.
- Rejected: predicting a change's effect from reasoning, and a benchmark mode in `main`
  (ADR 03).

**Consequences.**

- `./gradlew run` still plays one game; `measureBot` stays out of `check`, `build` and CI
  because 16 runs of 1000 games take minutes.
- `BaselineBot` and `BaselineFleetPlanner` never change; a new baseline needs a new ADR.
- So far no candidate has passed: the bot in `src/main` equals the baseline.

## Baseline: the unchanged bot

1000 seeded games per row, 95% intervals. The candidate and the frozen baseline gave identical
game numbers in every row; only call times differ, shown as candidate / frozen.

Solo shooting, shots to sink a fleet (lower is better):

| Fleet placed by | Shots to sink, mean [95% CI] | Slowest call |
|---|---|---|
| RandomBot | 51.09 [50.84, 51.34] | 26.4 / 14.8 ms |
| HuntTargetBot | 51.00 [50.74, 51.25] | 4.4 / 4.2 ms |
| BaselineBot | 50.85 [50.59, 51.10] | 7.0 / 4.7 ms |
| EdgeDensityBot | 57.29 [57.06, 57.52] | 3.4 / 3.6 ms |

Full games, sides and first shooter alternating:

| Opponent | Wins | Win rate % [95% CI] | Shots in won games | Forfeits | Slowest call |
|---|---|---|---|---|---|
| RandomBot | 1000 | 100.0 [99.6, 100.0] | 50.90 [50.65, 51.14] | 0 | 4.2 / 1.4 ms |
| HuntTargetBot | 816 | 81.6 [79.1, 83.9] | 50.10 [49.84, 50.36] | 0 | 4.6 / 3.2 ms |
| BaselineBot | 499 | 49.9 [46.8, 53.0] | 48.73 [48.46, 49.00] | 0 | 2.3 / 1.9 ms |
| EdgeDensityBot | 170 | 17.0 [14.8, 19.5] | 53.64 [53.19, 54.09] | 0 | 5.7 / 2.3 ms |

Acceptance of the unchanged bot, a sanity check that must fail rule (a):

| Rule | Result | Numbers |
|---|---|---|
| (a) beats the baseline | FAIL | win rate 49.9 [46.8, 53.0] % |
| (b) shots to sink and win rate, each opponent | pass (all 8) | identical to the baseline |
| (c) slowest call < 300 ms, no forfeit | pass | slowest 26.4 ms (second run 15.4 ms), 0 |

Verdict: REJECTED, as expected for a candidate equal to the baseline. Two runs gave identical
game numbers.

## Candidate 1: edge-weighted placement (ring weights 3/2/1), rejected

- What changed: the bot's own fleet placement only (`FleetPlanner`, used by
  `ProbabilityBot.placeShip`); each placement was weighted by the board ring its cells lie on,
  weights 3, 2 and 1 by ring. The exact ring boundaries were not recorded before the revert.
- The candidate's code was not kept, so the candidate numbers below cannot be reproduced;
  only the baseline numbers can.
- Targeting did not change: solo shots against the three fleets not built by `FleetPlanner`
  equal the baseline's to the second decimal.

Solo shooting, shots to sink (lower is better):

| Fleet placed by | Baseline (before) | Candidate (after) |
|---|---|---|
| RandomBot | 51.09 [50.84, 51.34] (*) | 51.49 [51.23, 51.75] (*) |
| HuntTargetBot | 51.00 [50.74, 51.25] | 51.00 [50.74, 51.25] |
| BaselineBot | 50.85 [50.59, 51.10] | 50.85 [50.59, 51.10] |
| EdgeDensityBot | 57.29 [57.06, 57.52] | 57.29 [57.06, 57.52] |

(*) `RandomBot` then built its fleets with the bot's `FleetPlanner`, so its fleets changed with
the candidate; in that run both shooters needed 51.49 at them. Since then `RandomBot` uses
`BaselineFleetPlanner`.

Full games, win rate % [95% CI, Wilson]:

| Opponent | Baseline (before) | Candidate (after) | Shots in won games, candidate |
|---|---|---|---|
| RandomBot | 100.0 [99.6, 100.0] | 100.0 [99.6, 100.0] | 51.72 [51.46, 51.98] |
| HuntTargetBot | 81.6 [79.1, 83.9] | 81.5 [79.0, 83.8] | 50.04 [49.79, 50.30] |
| BaselineBot | 49.9 [46.8, 53.0] | 55.6 [52.5, 58.7] | 48.87 [48.61, 49.13] |
| EdgeDensityBot | 17.0 [14.8, 19.5] | 12.3 [10.4, 14.5] | 53.56 [53.01, 54.11] |

| Rule | Result | Numbers |
|---|---|---|
| (a) beats the baseline | pass | 556/1000, 55.6 [52.5, 58.7] % |
| (b) shots to sink, all 4 fleet types | pass | identical to the baseline at the same fleets (*) |
| (b) win rate vs RandomBot, HuntTargetBot, BaselineBot | pass | see the table above |
| (b) win rate vs EdgeDensityBot | FAIL | 12.3 [10.4, 14.5] % vs 17.0 [14.8, 19.5] % |
| (c) slowest call < 300 ms, no forfeit | pass | slowest 24.1 ms, forfeits 0 |

Verdict: REJECTED. The `src/main` change was reverted; the build is green after the revert.

## Candidate 2: endgame, rejected

- What changed: shot choice in the endgame (`TargetingMap`, reached through
  `ProbabilityBot.chooseShot`); fleet placement was unchanged. The exact endgame rule and the
  number of ships left that switched it on were not recorded before the revert.
- The candidate's code was not kept, so the candidate numbers below cannot be reproduced;
  only the baseline numbers can.
- Shots to sink moved against every fleet type, so the change reached targeting. The slowest
  call rose to 192.4 ms from about 20 ms, so the endgame rule cost far more time per call than
  density scoring.

Solo shooting, shots to sink (lower is better):

| Fleet placed by | Baseline (before) | Candidate 2 (after) |
|---|---|---|
| RandomBot | 51.09 [50.84, 51.34] | 50.94 [50.69, 51.19] |
| HuntTargetBot | 51.00 [50.74, 51.25] | 50.81 [50.56, 51.05] |
| BaselineBot | 50.85 [50.59, 51.10] | 50.77 [50.52, 51.01] |
| EdgeDensityBot | 57.29 [57.06, 57.52] | 56.99 [56.77, 57.22] |

Full games, win rate % [95% CI, Wilson]:

| Opponent | Baseline (before) | Candidate 2 (after) | Shots in won games, candidate 2 |
|---|---|---|---|
| RandomBot | 100.0 [99.6, 100.0] | 100.0 [99.6, 100.0] | 50.87 [50.63, 51.11] |
| HuntTargetBot | 81.6 [79.1, 83.9] | 82.6 [80.1, 84.8] | 50.12 [49.88, 50.37] |
| BaselineBot | 49.9 [46.8, 53.0] | 48.9 [45.8, 52.0] | 48.88 [48.60, 49.17] |
| EdgeDensityBot | 17.0 [14.8, 19.5] | 18.4 [16.1, 20.9] | 53.47 [53.05, 53.90] |

| Rule | Result | Numbers |
|---|---|---|
| (a) beats the baseline | FAIL | 489/1000, 48.9 [45.8, 52.0] % |
| (b) shots to sink, all 4 fleet types | pass | all slightly better, intervals overlap |
| (b) win rate, all 4 opponents | pass | see the table above |
| (c) slowest call < 300 ms, no forfeit | pass | slowest 192.4 ms (baseline about 20 ms), 0 |

Verdict: REJECTED. The `src/main` change was reverted; the build is green after the revert.
