plugins {
    kotlin("jvm")
}

dependencies {
    api(project(":domain"))
    api(project(":repository"))

    implementation("org.jdbi:jdbi3-core:3.37.1")
    implementation("org.jdbi:jdbi3-kotlin:3.37.1")
    implementation("org.jdbi:jdbi3-postgres:3.37.1")
    implementation("org.postgresql:postgresql:42.7.2")
    implementation("org.jetbrains.kotlin:kotlin-reflect")

    testImplementation(kotlin("test"))
}

tasks.test {
    useJUnitPlatform()
    if (System.getenv("DB_URL") == null) {
        environment("DB_URL", "jdbc:postgresql://localhost:5432/mydb?user=myuser&password=mysecret")
    }
    dependsOn(":repository-jdbi:dbTestsWait")
    finalizedBy(":repository-jdbi:dbTestsDown")
}

kotlin {
    jvmToolchain(21)
}

val dockerComposePath =
    rootProject.layout.projectDirectory
        .file("modules/host/docker-compose.yml")
        .asFile
        .absolutePath
println("dockerComposePath = $dockerComposePath")

val composeFile = rootProject.file("modules/host/docker-compose.yml")

tasks.register<Exec>("dbTestsUp") {
    workingDir = composeFile.parentFile
    commandLine(
        "docker", "compose",
        "-f", composeFile.absolutePath,
        "up", "--force-recreate", "-d", "chepd-postgres-tests"
    )
}

tasks.register<Exec>("dbTestsWait") {
    // usar o nome real do container definido em docker-compose.yml
    val containerName = "chepd-postgres-tests"
    commandLine("docker", "exec", containerName, "/app/bin/wait-for-postgres.sh", "localhost")
    dependsOn("dbTestsUp")
}

tasks.register<Exec>("dbTestsDown") {
    workingDir = composeFile.parentFile
    commandLine("docker", "compose", "-f", composeFile.absolutePath, "down")
}
