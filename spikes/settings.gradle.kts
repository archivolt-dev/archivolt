// Prototypes of decision spikes. A separate build: nothing here is part of the product, it only reuses archivolt-core.
pluginManagement {
    includeBuild("../build-logic")
}

plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

dependencyResolutionManagement {
    repositoriesMode = RepositoriesMode.FAIL_ON_PROJECT_REPOS
    repositories {
        mavenCentral()
    }
    versionCatalogs {
        create("libs") {
            from(files("../gradle/libs.versions.toml"))
        }
        create("spikeLibs") {
            from(files("gradle/spike-libs.versions.toml"))
        }
    }
}

rootProject.name = "archivolt-spikes"

includeBuild("..")

include(
    "s2-harness",
    "s2-treesitter",
    "s2-javaparser",
    "s2-kotlinpsi",
    "s2-antlr",
)
