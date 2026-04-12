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
    }
}

rootProject.name = "RecallKit"

include(
    ":app",
    ":core:model",
    ":core:content",
    ":core:database",
    ":core:designsystem",
    ":core:preferences",
    ":feature-home",
    ":feature-decks",
    ":feature-search",
    ":feature-study",
    ":feature-review",
    ":feature-progress",
    ":feature-settings"
)
