plugins {
    kotlin("jvm")
}

group = "PokerDice"
version = "0.0.1-SNAPSHOT"

dependencies {
    implementation(project(":domain"))
    api(project(":repository"))
    testImplementation(kotlin("test"))
}

tasks.test {
    useJUnitPlatform()
}
