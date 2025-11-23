plugins {
    kotlin("jvm")
}

group = "PokerDice"
version = "0.0.1-SNAPSHOT"

dependencies {
    // Module dependencies
    api(project(":domain"))

    testImplementation(kotlin("test"))
}

kotlin {
    jvmToolchain(21)
}

tasks.test {
    useJUnitPlatform()
}
