plugins {
    // Versions come from buildSrc; the root aggregates coverage and checks its own scripts.
    // `base` gives the root `check`, `build` and `clean`, so `./gradlew build` reaches ktlintCheck.
    base
    id("org.jetbrains.kotlinx.kover")
    id("org.jlleitschuh.gradle.ktlint")
}

repositories {
    mavenCentral()
}

ktlint {
    version.set(BuildVersions.KTLINT)
}

tasks.named("check") {
    // Without this the root's ktlintCheck (settings.gradle.kts, build.gradle.kts) never runs.
    dependsOn("ktlintCheck")
}

dependencies {
    // One report for the whole project: ./gradlew koverHtmlReport at the root.
    kover(project(":tournament-api"))
    kover(project(":engine"))
    kover(project(":bot"))
    kover(project(":app"))
}
