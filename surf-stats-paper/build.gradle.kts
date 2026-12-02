import dev.slne.surf.api.gradle.util.registerRequired

plugins {
    id("dev.slne.surf.api.gradle.paper-plugin")
}

surfPaperPluginApi {
    mainClass("dev.slne.surf.stats.paper.SurfStatsPlugin")
    authors.add("SLNE Dev Team")
    generateLibraryLoader(false)
    foliaSupported(true)

    serverDependencies {
        registerRequired("surf-core-paper")
        registerRequired("surf-rabbitmq-paper")
    }
}

dependencies {
    api(projects.surfStatsCore.surfStatsCoreClient)
    compileOnly(libs.surf.core.api.paper)
}