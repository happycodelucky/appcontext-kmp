/*
 * appcontext — :appcontext module.
 *
 * Shared Android Application Context holder (captured via a single public
 * androidx.startup Initializer with consumer ProGuard keep rules) and an
 * opt-in resumed-Activity tracker (`ActivityTracker`). Headless — no UI
 * dependencies.
 */

plugins {
    id("appcontext.kmp-library")
    id("appcontext.publish")
}

kotlin {
    android {
        // Ship consumer ProGuard/R8 rules in the published AAR so R8 never
        // strips or renames AppContextInitializer, which androidx.startup
        // instantiates by reflection from the merged manifest.
        optimization {
            consumerKeepRules.publish = true
            consumerKeepRules.file("consumer-rules.pro")
        }
    }

    sourceSets {
        androidMain.dependencies {
            // `api` because AppContextInitializer extends androidx.startup.Initializer
            // in the public Android ABI, and downstream KMP libraries declare
            // AppContextInitializer::class.java in their Initializer.dependencies().
            api(libs.androidx.startup.runtime)
            // `api` because ActivityTracker.currentActivity exposes StateFlow<Activity?>.
            api(libs.kotlinx.coroutines.core)
            implementation(libs.kotlinx.atomicfu)
        }

        getByName("androidHostTest").dependencies {
            implementation(kotlin("test"))
            implementation(libs.kotlinx.coroutines.test)
            implementation(libs.turbine)
            implementation(project(":appcontext-testing"))
        }
    }
}

mavenPublishing {
    pom {
        name.set("AppContext")
        description.set(
            "Shared Android Application Context holder and opt-in resumed-Activity " +
                "tracker for Kotlin Multiplatform libraries.",
        )
    }
}
