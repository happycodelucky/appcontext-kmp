---
title: Changelog
# Changeset bodies are arbitrary Markdown; don't let mkdocs-macros read a
# `{{ … }}` in one as template syntax.
render_macros: false
---

# Changelog

Every release of AppContext, newest first. Each entry is assembled from
the changesets merged since the previous release, when its release PR is
opened.

<!-- changesets: the Release PR workflow inserts each new release below this line. Keep it. -->

## 0.1.0 — 2026-12-12

### Features

#### Initial AppContext, AppContextInitializer, ActivityTracker, and testing module ([#1](https://github.com/happycodelucky/appcontext-kmp/pull/1))

Initial release providing shared Android Application Context capture, opt-in ActivityTracker, and :appcontext-testing.

Initial release of `com.happycodelucky.appcontext:appcontext` and `com.happycodelucky.appcontext:appcontext-testing`:

- `AppContext`: thread-safe process-wide holder for Android `Context` and `Application`, with idempotent `AppContext.install(context)`.
- `AppContextInitializer`: public `androidx.startup.Initializer<Context>` registered via `AndroidManifest.xml` (`tools:node="merge"`) with bundled consumer R8/ProGuard keep rules (`consumer-rules.pro`), allowing downstream KMP libraries to declare `AppContextInitializer::class.java` in `Initializer.dependencies()`.
- `ActivityTracker`: separate, opt-in resumed-`Activity` tracker (`StateFlow<Activity?>`) backed by `Application.ActivityLifecycleCallbacks` with race-safe overlapping transition handling.
- `:appcontext-testing`: scoped `withAppContext`, `withUnsetAppContext`, `withCurrentActivity`, and `AppContextTesting` (`OverrideHandle`) helpers.
