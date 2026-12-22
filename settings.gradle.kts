// Google's read-only Central mirror first: Maven Central rate-limits the shared CI IP.
// mavenCentral() stays as fallback (Gradle moves on after a 404).
val centralMirror = "https://maven-central.storage-download.googleapis.com/maven2"

pluginManagement {
    repositories {
        google()
        gradlePluginPortal()
        maven(url = "https://maven-central.storage-download.googleapis.com/maven2")
        mavenCentral()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        maven(url = centralMirror)
        mavenCentral()
    }
}
rootProject.name = "drpepper"
include(":app")