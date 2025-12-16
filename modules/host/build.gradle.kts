import org.gradle.kotlin.dsl.named

plugins {
    kotlin("jvm")
    kotlin("plugin.spring")
    id("org.springframework.boot")
    id("io.spring.dependency-management")
}

dependencies {
    // Module dependencies
    implementation(project(":http"))
    implementation(project(":services"))
    implementation(project(":repository-jdbi"))
    implementation(project(":domain"))
    implementation(project(":repository-data"))
    implementation(project(":repository"))

    implementation("org.springframework.boot:spring-boot-starter-web")
    implementation("com.fasterxml.jackson.module:jackson-module-kotlin")
    implementation("org.jetbrains.kotlin:kotlin-reflect")
    implementation("org.springframework.boot:spring-boot-starter-validation")

    // for JDBI and Postgres
    implementation("org.jdbi:jdbi3-core:3.37.1")
    implementation("org.postgresql:postgresql:42.7.2")

    // To use Kotlin specific date and time functions
    implementation("org.jetbrains.kotlinx:kotlinx-datetime:0.4.1")

    // To get password encode
    implementation("org.springframework.security:spring-security-core:6.5.4")

    // To use WebTestClient on tests
    testImplementation("org.springframework.boot:spring-boot-starter-test")
    testImplementation("org.springframework.boot:spring-boot-starter-webflux")
    testImplementation(kotlin("test"))
    testImplementation("org.testcontainers:junit-jupiter:1.26.0")
    testImplementation("org.testcontainers:postgresql:1.26.0")
    runtimeOnly("org.postgresql:postgresql")
}

tasks.bootRun {
    if (System.getenv("DB_URL") == null) {
        environment("DB_URL", "jdbc:postgresql://localhost:5432/mydb?user=myuser&password=mysecret")
    }
    dependsOn(":repository-jdbi:dbTestsWait")
    finalizedBy(":repository-jdbi:dbTestsDown")
}

kotlin {
    jvmToolchain(21)
}

/**
 * Docker related tasks
 */

val bootJar = tasks.named<org.springframework.boot.gradle.tasks.bundling.BootJar>("bootJar")


tasks.register<Copy>("extractUberJar") {
    dependsOn(bootJar)
    // opens the JAR containing everything...
    from({ zipTree(bootJar.get().archiveFile.get().asFile) })
    into("build/dependency")
}

val dockerImageTagJvm = "chepd-jvm"
val dockerImageTagNginx = "chepd-nginx"
val dockerImageTagPostgresTest = "chepd-postgres-test"
val dockerImageTagUbuntu = "chepd-ubuntu"
val dockerExe =
    when (
        org.gradle.internal.os.OperatingSystem
            .current()
    ) {
        org.gradle.internal.os.OperatingSystem.MAC_OS -> "/usr/local/bin/docker"
        org.gradle.internal.os.OperatingSystem.WINDOWS -> "docker"
        else -> "docker" // Linux and others
    }

tasks.register<Exec>("buildImageJvm") {
    dependsOn("extractUberJar")
    commandLine(dockerExe, "build", "-t", dockerImageTagJvm, "-f", "src/sql/docker/Dockerfile-jvm", ".")
}

tasks.register<Exec>("buildImageNginx") {
    commandLine(dockerExe, "build", "-t", dockerImageTagNginx, "-f", "src/sql/docker/Dockerfile-nginx", "../..")
}

tasks.register<Exec>("buildImagePostgresTest") {
    commandLine(
        dockerExe,
        "build",
        "-t",
        dockerImageTagPostgresTest,
        "-f",
        "src/sql/docker/Dockerfile-postgres",
        "../repository-jdbi",
    )
}

tasks.register<Exec>("buildImageUbuntu") {
    commandLine(dockerExe, "build", "-t", dockerImageTagUbuntu, "-f", "src/sql/docker/Dockerfile-ubuntu", ".")
}

tasks.register("buildImageAll") {
    dependsOn("buildImageJvm")
    dependsOn("buildImageNginx")
    dependsOn("buildImagePostgresTest")
    dependsOn("buildImageUbuntu")
}

tasks.register<Exec>("allUp") {
    dependsOn("buildImageAll")
    commandLine(dockerExe, "compose", "up", "--force-recreate", "-d")
}

tasks.register<Exec>("allDown") {
    commandLine(dockerExe, "compose", "down")
}
