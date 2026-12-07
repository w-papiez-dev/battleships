# detekt and kover in the build, CI on every push

**Context.** ktlint checks only formatting; code smells (long functions, too many returns, magic
numbers) were caught only in review, and nothing measured which code the tests reach.

**Decision.** The build adds detekt `2.0.0-alpha.7` (plugin `dev.detekt`) and kover `0.9.11`;
since ADR 09 every module applies them through the convention plugin
`buildSrc/src/main/kotlin/battleships.kotlin-module.gradle.kts` (versions in
`buildSrc/build.gradle.kts`), and the root `build.gradle.kts` aggregates kover over all four
modules. detekt runs in `./gradlew build` on each module's `src/main/kotlin`, `src/test/kotlin`
and `src/testFixtures/kotlin` with its default rules plus `config/detekt/detekt.yml` (only
`MaxLineLength` 100); it excludes `tournament/api/Bot.kt`. `check` depends on `detektMain`,
`detektTest` and `detektTestFixtures` as well as `detekt`: the plain `detekt` task has no type
resolution, so rules such as `UnsafeCallOnNullableType` (`!!`) run only in the per-source-set
tasks, which resolve types against each source set.
A finding the documented style requires is suppressed on its declaration with `@Suppress` and a
comment naming the ADR. kover reports coverage through `./gradlew koverHtmlReport` with no
threshold. `.github/workflows/ci.yml` runs `./gradlew build` on Temurin 21 for every push and
pull request.
Rejected: detekt's ktlint wrapper, because ktlint already runs in the build. Rejected: the
stable detekt 1.23.8, because it is built on Kotlin 2.0 and the project uses Kotlin 2.4.21.

**Consequences.** Part of what was review-only now fails the build, and CI repeats the check
outside the laptop. The build depends on an alpha release of detekt; its rules or plugin API may
change before 2.0.0. Coverage is reported, never enforced.
