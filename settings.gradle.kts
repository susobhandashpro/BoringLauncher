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
rootProject.name = "BoringLauncher"
include(":app", ":utility:usage-intelligence", ":utility:status-pill", ":utility:buddy", ":utility:link-contract", ":boring-link")
include(":boring-widgets")
