/*
 * Convention plugin: the shared module shape for this library's published
 * Android-focused KMP modules (`:appcontext`, `:appcontext-testing`).
 *
 * Owns everything the modules would otherwise duplicate (CLAUDE.md §4): the
 * Android KMP library target, compiler options, explicit JVM bytecode target,
 * AAR minCompileSdk floor, and KGP ABI validation. Per-module Android namespace
 * is derived from the project name:
 *
 *   appcontext          → namespace com.happycodelucky.appcontext
 *   appcontext-testing  → namespace com.happycodelucky.appcontext.testing
 */

import org.gradle.api.artifacts.VersionCatalogsExtension
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.dsl.KotlinVersion
import org.jetbrains.kotlin.gradle.dsl.abi.ExperimentalAbiValidation

plugins {
    id("org.jetbrains.kotlin.multiplatform")
    id("com.android.kotlin.multiplatform.library")
    id("org.jetbrains.dokka")
}

// Typed `libs` accessors aren't generated inside precompiled script plugins;
// the named-lookup API reads the same catalog the main build uses.
val libs = the<VersionCatalogsExtension>().named("libs")

val moduleNamespace = "com.happycodelucky." + name.replace("-", ".")

// Bytecode level for the Android target — a consumer contract, deliberately
// independent of the JDK that runs the build.
val jvmBytecodeTarget =
    JvmTarget.fromTarget(
        libs
            .findVersion("jvm-target")
            .get()
            .requiredVersion,
    )

kotlin {
    // --- Android target (CLAUDE.md §4) --------------------------------------
    // Android-focused KMP library: Android `Application` / `Activity` APIs only
    // exist on Android, so no Apple or desktop JVM targets are published.
    android {
        namespace = moduleNamespace
        compileSdk =
            libs
                .findVersion("android-compile-sdk")
                .get()
                .requiredVersion
                .toInt()
        minSdk =
            libs
                .findVersion("android-min-sdk")
                .get()
                .requiredVersion
                .toInt()

        withHostTestBuilder { /* enables the androidHostTest source set */ }

        // What CONSUMERS must compile against, declared rather than inherited
        // (LESSONS B-001). Decoupled from android-compile-sdk above so the
        // sample app's Compose floor isn't forced onto every consumer.
        aarMetadata {
            minCompileSdk =
                libs
                    .findVersion("android-min-compile-sdk")
                    .get()
                    .requiredVersion
                    .toInt()
        }

        // Explicit, never inherited (LESSONS N-003).
        compilerOptions {
            jvmTarget.set(jvmBytecodeTarget)
        }
    }

    // --- Compiler options (CLAUDE.md §3) ------------------------------------
    compilerOptions {
        // K2 stable APIs only. Keep in lockstep with the `kotlin` pin in
        // gradle/libs.versions.toml.
        languageVersion.set(KotlinVersion.KOTLIN_2_4)
        apiVersion.set(KotlinVersion.KOTLIN_2_4)
        allWarningsAsErrors.set(true)
    }

    // --- Public-API / ABI validation (CLAUDE.md §8) -------------------------
    // Tracks the Android public API surface in `<module>/api/android/<module>.api`
    // (Kotlin 2.4.20+, KT-85950). `mise run api:check` (wired into `check`)
    // fails CI if the public surface changes without an explicit `mise run api:dump`.
    @OptIn(ExperimentalAbiValidation::class)
    abiValidation { }
}
