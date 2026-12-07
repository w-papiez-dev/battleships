# Architecture Decision Records

An ADR records one decision that is hard to reverse and had a real trade-off: an alternative
was considered and rejected for a reason. Routine choices (a name, a constant, a helper) are not
ADRs.

- File name: `YYYYMMDD-NN-kebab-title.md`, where `NN` numbers the decisions of that day.
- Sections: Context, Decision, Consequences; a few lines each, written from the code.
- An optional `Status:` line says when a decision should be revisited.
- A change that contradicts an ADR is flagged in review; either the change or a new ADR wins,
  never a silent workaround.

## Decisions

- [01](20261207-01-move-timer-worker-thread.md): bot calls run on a worker thread with a timeout.
- [02](20261207-02-on-shot-result-is-a-notification.md): `onShotResult` is a notification.
- [03](20261207-03-one-game-per-run.md): one game per run, no benchmark mode.
- [04](20261207-04-bot-owns-its-geometry.md): the bot keeps its own board geometry.
- [05](20261207-05-kotlin-style-with-braces.md): idiomatic Kotlin, braces on separate lines;
  superseded by 10.
- [06](20261207-06-deterministic-tests.md): fixed clock and seeded randomness in tests.
- [07](20261207-07-probability-density-targeting.md): probability density map, not Monte Carlo.
- [08](20261207-08-static-analysis-and-coverage.md): detekt and kover in the build, CI on push.
- [09](20261207-09-single-module.md): one Gradle project; a test guards the bot boundary.
- [10](20261207-10-java-like-kotlin-style.md): Java-like Kotlin style, replacing 05.
- [11](20261207-11-bot-strength-by-measurement.md): bot changes accepted only by a seeded
  measurement (`./gradlew measureBot`); rejected candidates recorded.
