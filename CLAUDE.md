# Battleships

A battleships game engine and a tournament bot in Kotlin. Every run plays one game between two
`ProbabilityBot`s and writes `ships-game-yyyyMMdd-HHmmss.log` from player 1's perspective.
The bot (`jd.mg.ships.bot.ProbabilityBot`) is copied into an external tournament engine.

## Commands

- JDK 21 through the Gradle toolchain; when no local JDK 21 is found, the foojay resolver in
  `settings.gradle.kts` downloads one. Gradle itself still starts on any suitable JVM;
  `JAVA_HOME` matters only when the JVM that starts Gradle is unsuitable.
- `./gradlew build`: compile, ktlint, detekt and all tests (JUnit 5 through `kotlin-test`).
- `./gradlew detekt detektMain detektTest detektTestFixtures`: detekt only
  (`config/detekt/detekt.yml`); reports in `<module>/build/reports/detekt/`. The per-source-set
  tasks use type resolution, so only they run rules such as `UnsafeCallOnNullableType` (`!!`).
- `./gradlew koverHtmlReport`: test coverage of all modules in one report,
  `build/reports/kover/html/index.html`, no threshold.
- `./gradlew test`: tests only; `./gradlew :<module>:test --tests '<class>'` for one class.
- `./gradlew run`: one game (`:app:run`); the log is written to the project root.

## Modules (ADR 09)

Every module keeps its code in `<module>/src/main/kotlin/jd/mg/ships/<package>/` and its tests
in `<module>/src/test/kotlin/...`. The shared build (Kotlin, ktlint, detekt, kover) is the
convention plugin `buildSrc/src/main/kotlin/battleships.kotlin-module.gradle.kts`.

- `tournament-api` (package `tournament.api`): the tournament contract `Bot.kt` (`Bot`,
  `Position`, `ShipPlacement`, `Shot`, ...); depends on nothing.
- `engine` (package `game`): rules, geometry, fleet validation, boards under fire (`Ocean`), the
  per-move time limit (`MoveTimer`), the game loop (`Game`) and the log (`GameLogWriter`);
  depends on `tournament-api` as `api`.
- `bot` (package `bot`): the tournament bot: `ProbabilityBot`, `TargetingMap`, `FleetPlanner`;
  depends on `tournament-api` only.
- `app` (package `app`): `Main.kt`, plays one game and writes one log; depends on `engine` and
  `bot`.
- Test helpers shared between modules live in `engine/src/testFixtures/kotlin/jd/mg/ships/game/`
  (`TestClock.kt`, `FleetChecks.kt`, `RecordingListener.kt`, `RefereeChecks.kt`); `bot` and
  `app` tests use them through `testFixtures(project(":engine"))`.
- `bot` tests also depend on `engine`, which referees them; `engine` tests depend on `bot`.

## Hard constraints

- `tournament-api/src/main/kotlin/jd/mg/ships/tournament/api/Bot.kt` stays byte-identical to the
  organisers' file. Never edit it; ktlint and detekt exclude it on purpose.
- Production code of the `bot` module depends only on `tournament-api` and the Kotlin standard
  library; the build enforces it (`bot/build.gradle.kts`), so an import of `jd.mg.ships.game`
  does not compile.
- `ProbabilityBot` keeps a public no-argument constructor; its methods never throw.
- Every bot call answers well below the 500 ms move time limit.
- Every run plays exactly one game and writes exactly one `ships-game-yyyyMMdd-HHmmss.log`;
  the log format follows `engine/src/test/resources/sample-ships-game.log`.
- ktlint (style `intellij_idea`, max line length 100, see `.editorconfig`) and detekt (defaults
  plus `MaxLineLength` 100) run in the build; a finding of either fails `./gradlew build`.
- A detekt finding the documented style requires is suppressed with `@Suppress` on its
  declaration and a comment naming the ADR (ADR 08).
- CI (`.github/workflows/ci.yml`) runs `./gradlew build` on JDK 21 for every push and pull
  request.

## Before changing code

- Read `GLOSSARY.md`, every file in `docs/adr/` and `docs/agents/readability.md`.
- Use the glossary terms in code, tests, comments and reports.
- If a change contradicts an ADR, stop and flag it; do not silently work around the ADR.
- Keep `README.md` true: the copy list of bot files, the rules and the project layout.

## Agents (`.claude/agents/`)

Four roles:

- `coder`: changes production code in `*/src/main` and the build configuration
  (`build.gradle.kts` of the root and of each module, `settings.gradle.kts`, `buildSrc/`,
  `gradle.properties`, `.editorconfig`, `config/`, `.github/workflows/`); never tests,
  `tournament/api/Bot.kt` or documentation.
- `tester`: writes tests in `*/src/test` and `engine/src/testFixtures` only and runs the build.
- `documenter`: keeps `README.md`, `docs/adr/`, `GLOSSARY.md`, `CLAUDE.md` and `docs/agents/`
  true to the code; never code, tests, build files or `AI_USAGE.md`.
- `reviewer`: edits nothing; returns `APPROVE` or `REQUEST_CHANGES` with `file:line` remarks.

## Workflow

1. `coder` makes the change in `*/src/main` or the build configuration.
2. `tester` adds or updates tests in `*/src/test` or `engine/src/testFixtures`.
3. `./gradlew build` must be green (compile, ktlint, detekt, tests).
4. `documenter` updates the docs when the change affects them.
5. `reviewer` reviews the changed files.
6. `REQUEST_CHANGES` goes back to the role that owns each file (`coder`, `tester` or
   `documenter`); repeat from step 3 until `APPROVE`.
