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
        // surf-core-paper (clans, server names) is registered by withCorePaper().
        registerRequired("surf-rabbitmq-paper")
    }

    withCorePaper()
}

dependencies {
    api(projects.surfStatsCore.surfStatsCoreClient)
}