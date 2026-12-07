plugins {
    id("battleships.kotlin-module")
}

dependencies {
    // The bot is copied into the organisers' engine with only Bot.kt (ADR 04).
    implementation(project(":tournament-api"))

    // The engine referees bot tests; production bot code never sees it.
    testImplementation(project(":engine"))
    testImplementation(testFixtures(project(":engine")))
}
