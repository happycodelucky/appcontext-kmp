@file:Suppress("UnstableApiUsage")

pluginManagement {
    // Convention plugins (`appcontext.kmp-library`, `appcontext.publish`)
    // live in gradle/plugins; versions still come from gradle/libs.versions.toml,
    // which gradle/plugins shares.
    includeBuild("gradle/plugins")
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

dependencyResolutionManagement {
    // Project-level repos win; subprojects must not redeclare.
    repositoriesMode = RepositoriesMode.FAIL_ON_PROJECT_REPOS
    repositories {
        google {
            content {
                includeGroupByRegex("com\\.android.*")
                includeGroupByRegex("com\\.google.*")
                includeGroupByRegex("androidx.*")
            }
        }
        mavenCentral()
        // mavenLocal lets a locally-published snapshot (mise run publish:local)
        // resolve ahead of Maven Central during cross-repo development. Listed
        // last so Central wins for everything that isn't an explicit local install.
        mavenLocal()
    }
}

rootProject.name = "appcontext"

// --- Published library modules ------------------------------------------------
include(":appcontext")

// :appcontext-testing — public test helpers for consumers of :appcontext
// (`withAppContext`, `withCurrentActivity`, `AppContextTesting`).
include(":appcontext-testing")

// --- Sample app ---------------------------------------------------------------
include(":androidApp")
project(":androidApp").projectDir = file("apps/android")
