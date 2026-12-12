/*
 * appcontext — :appcontext-testing module.
 *
 * Public test helpers (`withAppContext`, `withUnsetAppContext`,
 * `withCurrentActivity`, `AppContextTesting`) for consumers testing code that
 * reads `AppContext` or `ActivityTracker`.
 */

plugins {
    id("appcontext.kmp-library")
    id("appcontext.publish")
}

kotlin {
    sourceSets {
        androidMain.dependencies {
            // `api` so consumers adding `testImplementation(…:appcontext-testing)`
            // get :appcontext's public types transitively.
            api(project(":appcontext"))
            implementation(libs.kotlinx.atomicfu)
        }

        getByName("androidHostTest").dependencies {
            implementation(kotlin("test"))
            implementation(libs.kotlinx.coroutines.test)
            implementation(libs.turbine)
        }
    }
}

mavenPublishing {
    pom {
        name.set("AppContext Testing")
        description.set(
            "Test helpers for overriding AppContext and ActivityTracker in unit tests.",
        )
    }
}
