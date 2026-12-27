pluginManagement {
  repositories {
    google {
      content {
        includeGroupByRegex("androidx.*")
        includeGroupByRegex("com\\.android.*")
        includeGroupByRegex("com\\.google.*")
      }
    }
    mavenCentral()
    gradlePluginPortal()
  }
}

dependencyResolutionManagement {
  repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
  repositories {
    google {
      content {
        includeGroupByRegex("androidx.*")
        includeGroupByRegex("com\\.android.*")
        includeGroupByRegex("com\\.google.*")
      }
    }
    mavenCentral()
  }
}

plugins {
  id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

rootProject.name = "AHU Dash Launcher"

include(":app")
include(":core:contracts")
include(":core:designsystem")
include(":core:data")
include(":feature:speedometer")
include(":feature:trip")
include(":feature:weather")
include(":feature:gps")
include(":feature:compass")
include(":feature:obd2")
include(":feature:mp3")
include(":feature:radio")
include(":feature:phone")
include(":feature:inclinometer")
include(":feature:maintenance")
