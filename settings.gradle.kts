pluginManagement {
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
        gradlePluginPortal()
    }
}
plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
    }
}

rootProject.name = "LiasseApp"
include(":app")
include(":ui")
include(":data")
include(":api")
include(":sync")
include(":sharedapp")
include(":data:model")
include(":data:database")
include(":ui:core")
include(":ui:library")
include(":ui:home")
include("ui:preferences")
include(":ui:stats")
include(":ui:game")
include(":ui:guide")
include(":ui:scanner")
include(":ui:widget")
