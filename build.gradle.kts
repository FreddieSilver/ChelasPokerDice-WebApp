plugins {
	id("org.springframework.boot") version "3.5.5"
	id("io.spring.dependency-management") version "1.1.7"
	kotlin("jvm") version "2.0.10"
	kotlin("plugin.spring") version "1.9.25"
}
subprojects {
	apply(plugin = "org.jlleitschuh.gradle.ktlint")
	repositories {
		mavenCentral()
	}
}
tasks.bootJar {
    mainClass.set("chepd.host.ChepdApplicationKt")
}

dependencies {
	implementation("org.springframework.boot:spring-boot-starter")
	implementation(kotlin("stdlib-jdk8"))
}
repositories {
	mavenCentral()
}
kotlin {
	jvmToolchain(21)
}