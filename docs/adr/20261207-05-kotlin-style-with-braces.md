# Idiomatic Kotlin with braces on separate lines

Status: superseded by [ADR 10](20261207-10-java-like-kotlin-style.md), which replaces the
idiomatic style with a Java-like one; braces on separate lines and block bodies stay.

**Context.** The team reads Kotlin with a Java background, and style drifts unless the build
checks it.

**Decision.** Idiomatic Kotlin with every branch and body in braces on separate lines
(`docs/agents/readability.md`). ktlint runs in `./gradlew build` with style `intellij_idea` and
max line length 100; its `function-expression-body` rule is disabled on purpose, because it
would rewrite block bodies into expression bodies.

**Consequences.** Formatting and line length fail the build; what ktlint cannot see (scope
functions, `!!`, KDoc) is checked in review. Since ADR 08 detekt checks part of that in the build
(for example `!!`, long functions, too many functions or returns); where this style needs a
finding, the declaration carries `@Suppress` with a comment naming the ADR.
`tournament/api/Bot.kt` is excluded from ktlint and detekt.
