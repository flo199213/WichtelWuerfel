pluginManagement {
    repositories {
        google()
        mavenCentral()
        // Google's mirror of Maven Central: fallback when repo.maven.apache.org is not reachable
        // from CI (GitHub Actions runners got 404s from Maven Central)
        maven("https://maven-central.storage-download.googleapis.com/maven2/")
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        mavenCentral()
        // Google's mirror of Maven Central: fallback when repo.maven.apache.org is not reachable
        // from CI (GitHub Actions runners got 404s from Maven Central)
        maven("https://maven-central.storage-download.googleapis.com/maven2/")
    }
}
rootProject.name = "WichtelWuerfel"
include(":app")
