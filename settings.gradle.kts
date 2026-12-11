pluginManagement {
    includeBuild("build-logic")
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
    }
}
rootProject.name = "party-games"

include(":core:model")
include(":core:text")
include(":core:content")
include(":core:engine")
include(":games:never-have-i-ever")
include(":games:question-deck")
include(":games:quick")
include(":games:roles")
include(":games:cards")
include(":games:writing")
include(":games:drawing")
include(":ui:designsystem")
include(":ui:app")
include(":apps:android")
