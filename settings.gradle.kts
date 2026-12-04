pluginManagement {
    repositories {
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
        // NewPipeExtractor (YouTube stream resolution) is published via JitPack.
        maven("https://jitpack.io")
    }
}

rootProject.name = "AracMuzik"
// Only what the head-unit app needs: the shared core and the new lean app.
include(":core")
include(":headunit")
