# Battleships

A battleships game engine and a tournament bot in Kotlin. Every run plays one game between two
`ProbabilityBot`s and writes `ships-game-yyyyMMdd-HHmmss.log` from player 1's perspective.
The bot (`jd.mg.ships.bot.ProbabilityBot`) is copied into an external tournament engine.

## Commands

- JDK 21 through the Gradle toolchain; when no local JDK 21 is found, the foojay resolver in
  `settings.gradle.kts` downloads one. Gradle itself still starts on any suitable JVM;
  `JAVA_HOME` matters only when the JVM that starts Gradle is unsuitable.
- `./gradlew build`: compile, ktlint, detekt and all tests (JUnit 5 through `kotlin-test`).
- `./gradlew detekt detektMain detektTest`: detekt only (`config/detekt/detekt.yml`); reports in
  `build/reports/detekt/`. The per-source-set tasks use type resolution, so only they run rules
  such as `UnsafeCallOnNullableType` (`!!`).
- `./gradlew koverHtmlReport`: test coverage, `build/reports/kover/html/index.html`, no
  threshold.
- `./gradlew test`: tests only; `./gradlew test --tests '<class>'` for one class.
- `./gradlew run`: one game; the log is written to the project root.
- `./gradlew measureBot`: the seeded bot measurement of ADR 11 (slow, not part of `build`);
  `-PmeasureArgs="games=N threads=N"`; report in `build/reports/measure-bot.md`.

## Layout (ADR 09)

One Gradle project, one `build.gradle.kts` (Kotlin, ktlint, detekt, kover, `application`).
Production code is in `src/main/kotlin/jd/mg/ships/<package>/`, tests in the same packages
under `src/test/kotlin/jd/mg/ships/`, the sample log in `src/test/resources/`.

- `tournament.api`: the tournament contract `Bot.kt` (`Bot`, `Position`, `ShipPlacement`,
  `Shot`, ...).
- `game`: the engine: rules, geometry, fleet validation, boards under fire (`Ocean`), the
  per-move time limit (`MoveTimer`), the game loop (`Game`) and the log (`GameLogWriter`).
- `bot`: the tournament bot: `ProbabilityBot`, `TargetingMap`, `FleetPlanner`; uses only
  `tournament.api` and the Kotlin standard library.
- `app`: `Main.kt`, plays one game and writes one log.
- Shared test helpers are test files: `src/test/kotlin/jd/mg/ships/game/`
  (`TestClock.kt`, `FleetChecks.kt`, `RecordingListener.kt`, `RefereeChecks.kt`,
  `ScriptedBot.kt`, `TestFleets.kt`, `SlowCalls.kt`) and `src/test/kotlin/jd/mg/ships/bot/`
  (`RandomBot.kt`, `TimedBot.kt`, `SunkNeighbourGuard.kt`).
- The measurement harness (ADR 11) is test code in `src/test/kotlin/jd/mg/ships/measure/`:
  opponents `HuntTargetBot` and `EdgeDensityBot`, the runners, statistics and `Acceptance`;
  the frozen `BaselineBot` is in its subpackage `baseline/`.

## Hard constraints

- `src/main/kotlin/jd/mg/ships/tournament/api/Bot.kt` stays byte-identical to the organisers'
  file. Never edit it; ktlint and detekt exclude it on purpose.
- Production code of package `jd.mg.ships.bot` uses only `jd.mg.ships.tournament.api` and the
  Kotlin standard library; `BotBoundaryTest` enforces it, so an import of `jd.mg.ships.game`
  fails `./gradlew build`.
- `ProbabilityBot` keeps a public no-argument constructor; its methods never throw.
- Every bot call answers well below the 500 ms move time limit (`Rules.MOVE_TIME_LIMIT`).
- Every run plays exactly one game and writes exactly one `ships-game-yyyyMMdd-HHmmss.log`;
  the log format follows `src/test/resources/sample-ships-game.log`.
- ktlint (style `intellij_idea`, max line length 100, see `.editorconfig`) and detekt (defaults
  plus `MaxLineLength` 100) run in the build; a finding of either fails `./gradlew build`.
- A detekt finding the documented style requires is suppressed with `@Suppress` on its
  declaration and a comment naming the ADR (ADR 08).
- CI (`.github/workflows/ci.yml`) runs `./gradlew build` on JDK 21 for every push and pull
  request.

## Before changing code

- Read `GLOSSARY.md`, every file in `docs/adr/` and the rule files listed in
  `docs/agents/README.md`: `readability.md` (the Java-like Kotlin style of ADR 10),
  `engine-rules.md` (production code), `testing-rules.md` (tests) and `docs-rules.md`
  (documentation).
- Use the glossary terms in code, tests, comments and reports.
- If a change contradicts an ADR, stop and flag it; do not silently work around the ADR.
- Keep `README.md` true: the copy list of bot files, the rules and the project layout.

## Agents (`.claude/agents/`)

Four roles; the files in `.claude/agents/` are edited only by the project owner.

- `coder`: changes production code in `src/main` and the build configuration
  (`build.gradle.kts`, `settings.gradle.kts`, `gradle.properties`, `.editorconfig`, `config/`,
  `.github/workflows/`); never tests, `tournament/api/Bot.kt` or documentation.
- `tester`: writes tests in `src/test` only and runs the build.
- `documenter`: keeps `README.md`, `docs/adr/`, `GLOSSARY.md`, `CLAUDE.md` and `docs/agents/`
  true to the code; never code, tests, build files or `AI_USAGE.md`.
- `reviewer`: edits nothing; returns `APPROVE` or `REQUEST_CHANGES` with `file:line` remarks.

## Workflow

1. `coder` makes the change in `src/main` or the build configuration.
2. `tester` adds or updates tests in `src/test`.
3. `./gradlew build` must be green (compile, ktlint, detekt, tests).
4. `documenter` updates the docs when the change affects them.
5. `reviewer` reviews the changed files.
6. `REQUEST_CHANGES` goes back to the role that owns each file (`coder`, `tester` or
   `documenter`); repeat from step 3 until `APPROVE`.
