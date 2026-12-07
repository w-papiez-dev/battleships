plugins {
    // Downloads a JDK 21 for the toolchain when the machine has no local one.
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

rootProject.name = "battleships"

// The organisers' contract, the engine (referee), the tournament bot and the program.
include("tournament-api", "engine", "bot", "app")
