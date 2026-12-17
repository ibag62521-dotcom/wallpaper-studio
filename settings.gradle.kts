pluginManagement { repositories { google(); mavenCentral(); gradlePluginPortal() } }
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        if (System.getenv("GITHUB_ACTIONS") == "true") {
            maven("https://maven-central.storage-download.googleapis.com/maven2/") {
                content {
                    includeGroup("org.jetbrains.kotlinx")
                    includeGroup("com.squareup")
                    includeGroup("org.hamcrest")
                    includeGroup("com.google.code.findbugs")
                }
            }
        }
        mavenCentral()
    }
}
rootProject.name = "WallpaperStudio"
include(":app")
