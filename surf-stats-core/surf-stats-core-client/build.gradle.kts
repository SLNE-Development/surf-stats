import dev.slne.surf.microservice.gradle.plugin.rabbit.RabbitModule

plugins {
    id("dev.slne.surf.api.gradle.core")
    id("dev.slne.surf.microservice")
}

surfMicroservice {
    withRabbitModule(RabbitModule.CLIENT_API)
}

dependencies {
    api(projects.surfStatsCore.surfStatsCoreCommon)

    compileOnly(libs.surf.core.api.common)
    testImplementation(libs.surf.core.api.common)

    // The `dev.slne.surf.api.gradle.core` convention plugin puts surf-api-core on
    // `compileOnly` only, so it never reaches the test classpath. Tests need it for
    // `key()` and, at runtime, for `logger()`. Same coordinate and version spec the
    // convention plugin itself uses.
    testImplementation("dev.slne.surf.api:surf-api-core:+")

    testImplementation("com.google.flogger:flogger:0.9")
    testRuntimeOnly("com.google.flogger:flogger-system-backend:0.9")
    // surf-api logs through slf4j; java.util.logging lets tests check the log level.
    testRuntimeOnly("org.slf4j:slf4j-jdk14:2.0.19")

    testImplementation(libs.junit.jupiter)
    testImplementation(libs.kotlinx.serialization.json)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation("net.kyori:adventure-api:4.26.1")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.test {
    useJUnitPlatform()
    // Gradle's own slf4j provider would otherwise win inside the test JVM.
    systemProperty("slf4j.provider", "org.slf4j.jul.JULServiceProvider")
}