plugins {
    id("battleships.kotlin-module")
    `java-test-fixtures`
}

dependencies {
    api(project(":tournament-api"))

    // Real games in engine tests (for example the game log) need a real bot.
    testImplementation(project(":bot"))
}
