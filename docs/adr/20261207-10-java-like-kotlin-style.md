# Java-like Kotlin style

**Context.** The team reads Kotlin with a Java background. The owner reads and changes the code
live; the idiomatic Kotlin of ADR 05 (expression `if`, `when` and `try`, elvis, scope
functions, collection pipelines, `repeat`) packs several steps into one expression and was
harder for him to read and change.

**Decision.** The code uses a Java-like Kotlin style (`docs/agents/readability.md`); braces on
separate lines and block bodies stay from ADR 05.

- Explicit types on every local and lambda parameter: `val shot: Shot = ...`,
  `{ task: Runnable -> ... }`.
- `if`, `when` and `try` are statements. One that yields a value returns it or assigns a
  declared `val` in each branch (`val kind: String` + `kind = "shot"` in each `when` branch);
  branches of plain statements are allowed (`when (outcome)` in `Game.takeShot`).
- Explicit null checks instead of elvis: `if (largestRemaining != null) { ... } else { ... }`.
- Classic loops instead of collection pipelines and scope functions: `for (cell in cells)`
  instead of `cells.any { ... }`; `contains` instead of `in` and `!in`; a `while` loop with a
  manual counter instead of `repeat`.
- `try`/`finally` instead of `use {}`; `playOneGame` attaches a failing `close()` to the game's
  exception as suppressed, as `use {}` does.
- No redundant `public`; everything else in production code is `internal` or `private`
  (ADR 09); JUnit test classes stay public, without the modifier.

Rejected: the idiomatic Kotlin of ADR 05, because it was harder for the owner to read and change
live.

**Consequences.**

- The code is longer: a one-call pipeline becomes a loop with a mutable result list.
- detekt flags some forms this style needs; each is suppressed on its declaration with a
  comment naming ADR 10 (ADR 08):
  - `@Suppress("ReturnCount")` where each branch ends in a plain `return`;
  - `@Suppress("TooGenericExceptionCaught")` where `try`/`finally` stands in for `use {}`
    and catches `Throwable`;
  - `@Suppress("TooManyFunctions")` stays on `Game` for short functions (readability rule 5)
    and on `TargetingMap` for short functions and the fixed bot file list (ADR 04); the loops
    only added a few helpers in `TargetingMap`, such as `touchesOuterHit`.
- A `for` loop whose counter is never read fails detekt's `UnusedVariable`, so a loop that only
  counts attempts is a `while` loop with a manual counter (`FleetPlanner.completeLayout`,
  `TargetingMap.pow`).
