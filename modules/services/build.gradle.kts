plugins {
    kotlin("jvm")
}

group = "PokerDice"
version = "0.0.1-SNAPSHOT"

dependencies {
    // api(project(":repository-data"))
    // api(project(":repository-jdbi"))
    implementation(project(":domain"))
    api(project(":repository"))
    testImplementation(kotlin("test"))
    // For dependency injection
    implementation("jakarta.inject:jakarta.inject-api:2.0.1")

    // To get password encode
    api("org.springframework.security:spring-security-core:6.5.5")
}

tasks.test {
    useJUnitPlatform()
}
