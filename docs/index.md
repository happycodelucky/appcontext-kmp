---
title: Overview
---

# AppContext

A tiny, Android-focused Kotlin Multiplatform library that captures the Android
`Application` `Context` once via AndroidX App Startup, paired with an opt-in
`ActivityTracker` for observing the currently resumed `Activity`.

## Why it exists

When multiple KMP libraries each register their own `androidx.startup.Initializer`
with `dependencies() = emptyList()`, AndroidX App Startup makes no ordering
guarantee between them. If one library initializes another during startup, the
second library can read an uninitialized `Context`.

`AppContext` solves that with one shared, public `AppContextInitializer`:

- **Zero boilerplate for apps:** `AppContextInitializer` runs automatically
  before `Application.onCreate` and preserves itself under R8 via bundled
  consumer ProGuard rules.
- **Deterministic startup ordering:** downstream libraries that run their own
  `Initializer` declare `listOf(AppContextInitializer::class.java)` in
  `dependencies()`.
- **Opt-in `ActivityTracker`:** apps and libraries that only need the
  `Application` context pay zero `ActivityLifecycleCallbacks` overhead and
  never hold an `Activity` reference.
- **Ergonomic test overrides:** `:appcontext-testing` provides scoped
  `withAppContext`, `withUnsetAppContext`, and `withCurrentActivity` helpers.

## Next steps

- [Installation](installation.md) — add `:appcontext` and `:appcontext-testing`
- [Getting started](getting-started.md) — read `AppContext` and opt into `ActivityTracker`
- [Architecture](concepts/architecture.md) — startup ordering, R8 rules, and Activity lifecycle safety
- [API reference](reference.md) — full public surface
