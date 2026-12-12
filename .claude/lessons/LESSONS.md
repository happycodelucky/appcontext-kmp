# LESSONS — AppContext

Terse log of non-obvious things learned while building this library, one line each. IDs are stable, so append new ones and don't renumber.

- **D-NNN** — Decisions (load-bearing architecture choices).
- **B-NNN** — Bugs / gotchas (the thing that bit, and the fix).
- **N-NNN** — Notes (build-system / toolchain quirks).

## Decisions

- **D-001** — Releases are changeset-driven (`.changeset/`, `scripts/changeset.py`). `version=` in `gradle.properties` is the single source of the version, bumped only by the rolling release PR; `release.yml` publishes when a push to `main` changes it.
- **D-002** — Android-only KMP library (`com.android.kotlin.multiplatform.library` without Apple/JVM targets): `Application` and `Activity` only exist on Android, so downstream KMP libraries add `:appcontext` in `androidMain.dependencies` with zero SKIE/XCFramework overhead.
- **D-003** — `AppContext` and `ActivityTracker` are deliberately separate APIs, and `ActivityTracker` is opt-in: apps and libraries that only need the `Application` `Context` pay zero `ActivityLifecycleCallbacks` overhead and hold no `Activity` references.
- **D-004** — `androidx.startup:startup-runtime` is an `api` dependency of `:appcontext` (not `implementation`) because `public class AppContextInitializer : Initializer<Context>` exposes `androidx.startup.Initializer` in the public Android ABI, and downstream initializers reference `AppContextInitializer::class.java` in `dependencies()`.
- **D-005** — Every published jar and the AAR carry `llms.txt` + `llms-full.txt` under `META-INF/com.happycodelucky.appcontext/<artifactId>/` (generated from Dokka Markdown on publish builds only); `mise run llms:check` verifies the published set.
- **D-006** — `AppContextInitializer` uses `tools:node="merge"` on `androidx.startup.InitializationProvider` in `AndroidManifest.xml` AND publishes `consumer-rules.pro` (`optimization { consumerKeepRules.publish = true; consumerKeepRules.file("consumer-rules.pro") }`) so R8 never strips or renames the initializer.

## Bugs

- **B-001** — AGP stamps a library AAR's `minCompileSdk` with the `compileSdk` it was built with, which would force the sample app's API 37 floor onto every consumer. Fixed by `android { aarMetadata { minCompileSdk = <android-min-compile-sdk> } }` in the convention plugin.

## Notes

- **N-001** — Build JDK stays 21: detekt 1.23.8's embedded Kotlin compiler crashes on JDK 25 (detekt/detekt#8714) and is the remaining Gradle 10 blocker (`ReportingExtension.file(String)`). Revisit when detekt 2.x is stable.
- **N-002** — A git worktree doesn't carry the gitignored `local.properties`; copy it from `local.properties.example`.
- **N-003** — AGP's KMP Android target is a `DecoratedExternalKotlinTarget`, not a `KotlinJvmTarget`; unset, its `jvmTarget` follows the build JDK. Set `jvmTarget` explicitly on `android { compilerOptions {} }`.
- **N-004** — `mise run check` never builds the sample app; `mise run build:samples` does and catches AndroidX `aar-metadata` `minCompileSdk` floors.
- **N-005** — Kotlin 2.4.20+ supports ABI validation for `com.android.kotlin.multiplatform.library` (KT-85950), dumping `<module>/api/android/<module>.api`. `main.py` renders those dumps into `docs/reference.md`.
