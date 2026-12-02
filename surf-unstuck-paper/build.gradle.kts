import dev.slne.surf.api.gradle.util.registerRequired

plugins {
    id("dev.slne.surf.api.gradle.paper-plugin")
}

surfPaperPluginApi {
    mainClass("dev.slne.surf.unstuck.paper.PaperMain")
    foliaSupported(true)
    generateLibraryLoader(false)

    serverDependencies {
        registerRequired("surf-core-paper")
        registerRequired("WorldGuard")
    }
}

dependencies {
    api(projects.surfUnstuckCore.surfUnstuckCoreClient)
    compileOnly(libs.surf.core.api.paper)

    compileOnly(libs.worldguard) {
        exclude(group = "com.google.guava", module = "guava")
        exclude(group = "com.google.code.gson", module = "gson")
        exclude(group = "it.unimi.dsi", module = "fastutil")
    }

    testImplementation(libs.surf.core.i18n)
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.test {
    useJUnitPlatform()
}