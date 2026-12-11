# CLAUDE.md — AppContext Project Guide

Android-focused Kotlin Multiplatform library providing a single shared `Application` `Context` holder (`AppContext` + `AppContextInitializer`) and an opt-in resumed-`Activity` tracker (`ActivityTracker`). Start here, then `gradle/libs.versions.toml`, then `.claude/lessons/LESSONS.md`.

`mise.toml` is the task contract — every build/test/lint/publish action is a `mise run <task>`. Run `mise tasks` to see them.

## 1. Scope

- **Shared (in `:appcontext`):**
  - `AppContext`: thread-safe process-wide holder for Android `Context` / `Application`, populated before `Application.onCreate` by `AppContextInitializer` (via `androidx.startup`) with an idempotent `AppContext.install(context)` escape hatch.
  - `AppContextInitializer`: public `androidx.startup.Initializer<Context>` registered in `AndroidManifest.xml` (`tools:node="merge"`) and protected from R8 shrinking via bundled `consumer-rules.pro`.
  - `ActivityTracker`: separate, opt-in resumed-`Activity` tracker (`StateFlow<Activity?>`) backed by `Application.ActivityLifecycleCallbacks`. Never auto-started by `AppContextInitializer`.
- **Testing helpers (in `:appcontext-testing`):** `withAppContext`, `withUnsetAppContext`, `withCurrentActivity`, and `AppContextTesting` (`OverrideHandle`).
- **Not in scope:** Apple/JVM targets (Android `Context` and `Activity` only exist on Android; no SKIE/KMMBridge/XCFramework), Compose Multiplatform, DI containers, or `ActivityResultLauncher` wrappers.

## 2. Decisions (load-bearing)

Record non-obvious, load-bearing decisions in `.claude/lessons/LESSONS.md` as you make them (terse, one line each), and reference them here.

## 3. Versions

Latest stable only — no EAP/RC/Beta on `main`. K2 only. Single source of truth: `gradle/libs.versions.toml`. **Before bumping anything, web-search the latest stable.** Keep the Kotlin pin aligned with the sibling KMP libraries (`reachable`, `ssdp-kmp`, `mdns-kmp`, `wake-kmp`, `backgrounder`) so they can consume this artifact's metadata without raising their own Kotlin floor. JVM bytecode target 21 (`jvm-target`, set explicitly on the Android target — LESSONS N-003); build JDK 21 (not 25 until detekt 2.x is stable — N-001).

## 4. Targets & module layout

- Target: Android (`com.android.kotlin.multiplatform.library`, `arm64-v8a`, `androidHostTest`). No Apple or desktop JVM targets.
- Module shape lives in `appcontext.kmp-library` (`gradle/plugins/`). Namespace is derived from the module name (`appcontext` → `com.happycodelucky.appcontext`, `appcontext-testing` → `com.happycodelucky.appcontext.testing`).
- Adding a module = apply `appcontext.kmp-library` + `appcontext.publish`.

## 5. Libraries — Kotlin-first

`kotlinx-coroutines-core` (`api` on `:appcontext` because `ActivityTracker.currentActivity` exposes `StateFlow`), `kotlinx-atomicfu`, `androidx.startup:startup-runtime` (`api` on `:appcontext` because `AppContextInitializer` implements `androidx.startup.Initializer` in the public ABI). Testing: `kotlin.test` + Turbine + `kotlinx-coroutines-test`. No DI containers; no logger forced onto consumers.

## 6. Concurrency

- `kotlinx.coroutines` only. No `GlobalScope`.
- `StateFlow` over callbacks for public state (`ActivityTracker.currentActivity`), using an explicit backing field (stable since Kotlin 2.4).
- Non-suspending critical sections use `kotlinx.atomicfu.locks.synchronized` (`SynchronizedObject`) or `kotlinx.atomicfu.atomic`. Never `kotlin.synchronized`, `@Synchronized`, `java.util.concurrent.locks.*`, `volatile`.
- Never hold a strong `Activity` reference after pause, destroy, or `ActivityTracker.stop()`.

## 7. Android consumer contracts

- **Consumer ProGuard/R8 rules:** `:appcontext` publishes `consumer-rules.pro` (`optimization { consumerKeepRules.publish = true; consumerKeepRules.file("consumer-rules.pro") }`) so R8 preserves `AppContextInitializer` and its public no-arg constructor.
- **`minCompileSdk`:** Consumers compile against at least `android-min-compile-sdk` (`34`, LESSONS B-001) — decoupled from our sample app's `android-compile-sdk` (`37`).
- **Startup manifest merge:** `AndroidManifest.xml` keeps `tools:node="merge"` on `androidx.startup.InitializationProvider` (LESSONS D-006).

## 8. Distribution

- **Maven Central** (`appcontext.publish` / vanniktech): Android AAR + KMP metadata + sources/javadoc jars. `mise run publish:local` installs the next `X.Y.Z-SNAPSHOT` to `~/.m2`.
- **llms.txt for AI tools:** every published jar and the AAR carry `llms.txt` + `llms-full.txt` under `META-INF/com.happycodelucky.appcontext/<artifactId>/` (LESSONS D-005). `mise run llms:check` verifies a local publish.
- **Releases are changeset-driven** (`.changeset/README.md`, `.github/PUBLISHING.md`; LESSONS D-001). Every PR that reaches consumers adds a changeset (`mise run changeset`).
- **Public-API stability:** committed dumps under `<module>/api/android/<module>.api` (Kotlin 2.4.20+, KT-85950). `mise run check` runs `api:check` and fails on any unintended change. Run `mise run api:dump` after intentional public API changes and commit the diff.

## 9. Testing

All logic gets `androidHostTest` coverage (no Robolectric needed — subclass `Application` / `Activity` / `ContextWrapper` stubs directly). Turbine for `StateFlow` assertions with `runTest`. The done gate is `mise run check` + `mise run build:samples` + `mise run llms:check`.

## 10. Task workflow (mise)

1. Read this file, then `gradle/libs.versions.toml`, then `.claude/lessons/LESSONS.md`.
2. Drive build/test/lint/publish through `mise run <task>` (`mise tasks`).
3. Changed public API intentionally? Run `mise run api:dump` and commit the `api/` diff.
4. Add a changeset (`mise run changeset`) when the change reaches consumers.
5. Done when `mise run check`, `mise run build:samples`, `mise run llms:check`, and `mise run docs:build` pass.
6. Opening a PR or filing an issue? Build the body from `.github/PULL_REQUEST_TEMPLATE.md` / `.github/ISSUE_TEMPLATE/` and pass with `--body-file`; agent PRs open as `--draft`.

## 11. Hard rules

No Compose Multiplatform in the library. No CocoaPods. No `GlobalScope`, no `!!` in production, no `kotlin.synchronized`/`@Synchronized`/`volatile`. No callback-based public APIs. No EAP/RC/Beta on `main`. Never auto-start `ActivityTracker` inside `AppContextInitializer`.
