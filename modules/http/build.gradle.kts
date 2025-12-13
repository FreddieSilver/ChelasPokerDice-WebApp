plugins {
    id("org.springframework.boot") version "3.5.5"
    id("io.spring.dependency-management") version "1.1.7"
    kotlin("jvm")
    kotlin("plugin.spring") version "1.9.25"
}

group = "PokerDice"
version = "0.0.1-SNAPSHOT"

dependencies {
    api(project(":services"))

    implementation("org.springframework.boot:spring-boot-starter")
    implementation(kotlin("stdlib-jdk8"))

    // To use Spring MVC
    implementation("org.springframework:spring-webmvc:6.2.11")
    implementation("com.fasterxml.jackson.module:jackson-module-kotlin:2.17.0")

    // To use Servlet API
    implementation("jakarta.servlet:jakarta.servlet-api:6.1.0")

    implementation("org.jdbi:jdbi3-core:3.37.1")
    implementation("org.jdbi:jdbi3-kotlin:3.37.1")
    implementation("org.jdbi:jdbi3-postgres:3.37.1")

    // To get password encode
    api("org.springframework.security:spring-security-core:6.5.5")
    testImplementation(kotlin("test"))

    testImplementation(platform("org.junit:junit-bom:5.12.0"))
    testImplementation("org.jetbrains.kotlin:kotlin-test-junit5")
    testImplementation("org.springframework:spring-test:6.2.11")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

kotlin {
    jvmToolchain(21)
}

tasks.test {
    useJUnitPlatform()
}
