---
title: Architecture
---

# Architecture

## One shared `androidx.startup.Initializer`

`AppContextInitializer` is a public `androidx.startup.Initializer<Context>`
registered inside `AppContext`'s merged `AndroidManifest.xml` using
`tools:node="merge"` on `androidx.startup.InitializationProvider`.

1. During Android process startup (before `Application.onCreate`),
   `InitializationProvider` invokes `AppContextInitializer.create(context)`.
2. `AppContext.install(context)` unwraps `context.applicationContext` (never
   retaining a short-lived `Activity` or `Service` `Context`) and stores it in a
   lock-free `kotlinx.atomicfu.atomic` reference using first-writer-wins CAS.
3. Bundled consumer ProGuard rules (`consumer-rules.pro`) keep
   `AppContextInitializer` and its public no-arg constructor intact through R8
   minification.

## Why `ActivityTracker` is separate and opt-in

Holding a process-wide reference to an `Activity` comes with real trade-offs
(lifecycle transitions, multi-window ambiguity, and memory leak risk if not
cleared promptly). Keeping `ActivityTracker` separate from `AppContext` means:

- Consumers that only need `Application` `Context` (for `ConnectivityManager`,
  `WifiManager`, `NsdManager`, `WorkManager`, etc.) never register
  `ActivityLifecycleCallbacks`.
- When started via `ActivityTracker.start()`, `onActivityPaused` and
  `onActivityDestroyed` clear `currentActivity` only when the callback's
  `Activity` is still the active reference (`===`), preventing overlapping
  A → B resume/pause transitions from clobbering Activity B with `null`.
- Calling `ActivityTracker.stop()` unregisters the callbacks, clears
  `currentActivity` to `null`, and ignores any late stale callbacks.
