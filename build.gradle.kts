buildscript {
    repositories {
        gradlePluginPortal()
        maven("https://reposilite.slne.dev/releases")
    }
    dependencies {
        classpath("dev.slne.surf.api:surf-api-gradle-plugin:+")
        classpath("dev.slne.surf.microservice:surf-microservice-gradle-plugin:2.+")
    }
}

allprojects {
    group = "dev.slne.surf.stats"
    version = findProperty("version") as String

    // surf-api's withCore…() adds surf-core-api-* as "+"; pin the restructured 3.0 API.
    configurations.configureEach {
        resolutionStrategy.eachDependency {
            if (requested.group == "dev.slne.surf.core" && requested.name.startsWith("surf-core-api-")) {
                useVersion("3.0.0")
                because("surf-core 3.0.0 restructured the API (dev.slne.surf.core.api.*)")
            }
        }
    }
}