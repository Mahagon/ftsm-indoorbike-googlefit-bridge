pluginManagement {
    repositories {
        google()
        // Mirror of Maven Central, tried first because Central limits downloads.
        maven("https://maven-central.storage-download.googleapis.com/maven2/")
        mavenCentral()
        gradlePluginPortal()
    }
}

dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        // Mirror of Maven Central, tried first because Central limits downloads.
        maven("https://maven-central.storage-download.googleapis.com/maven2/")
        mavenCentral()
    }
}

rootProject.name = "FtmsIndoorBikeBridge"
include(":app")
