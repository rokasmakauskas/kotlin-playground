plugins {
    kotlin("jvm") version "2.4.21"
    application
}

dependencies {
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.11.0")

    testImplementation(kotlin("test"))
    testImplementation(platform("org.junit:junit-bom:6.0.3"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.11.0")
}

kotlin {
    jvmToolchain(21)

    // Trainer switch:  ./gradlew test -Psolutions
    // compiles and runs the solved files from /solutions instead of the exercises in src/test/kotlin
    val useSolutions = providers.gradleProperty("solutions").isPresent
    sourceSets.named("test") {
        kotlin.setSrcDirs(listOf(if (useSolutions) "solutions" else "src/test/kotlin"))
    }
}

// ./gradlew run  -> runs src/main/kotlin/playground/Playground.kt
application {
    mainClass = "playground.PlaygroundKt"
}

// ./gradlew carConsole -Pworkshop=w13_car_warmup --console=plain   (add -Psolutions for the solved version)
tasks.register<JavaExec>("carConsole") {
    val workshop = providers.gradleProperty("workshop").orElse("w13_car_warmup")
    classpath = sourceSets["test"].runtimeClasspath
    mainClass = workshop.map { "$it.CarConsoleKt" }
    standardInput = System.`in`
}

tasks.test {
    useJUnitPlatform()
    testLogging {
        events("passed", "failed", "skipped")
        exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.SHORT
        showStandardStreams = true
    }
}
