---
title: Android
---

# Android

## Requirements

- `minSdk`: 30
- Consumer `compileSdk`: 34+ (`aarMetadata.minCompileSdk = 34`)
- JVM bytecode target: 21

## Manifest merging

`:appcontext` declares `AppContextInitializer` under
`androidx.startup.InitializationProvider` with `tools:node="merge"`, so it
merges cleanly alongside `WorkManager`, `Lifecycle`, and other libraries that
use AndroidX App Startup.

## R8 / ProGuard

`:appcontext` ships bundled consumer keep rules (`proguard.txt` inside the AAR)
that keep `com.happycodelucky.appcontext.AppContextInitializer` and its public
no-arg constructor. No manual keep rules are required in consuming apps.

## ActivityTracker caveats

- `ActivityTracker.currentActivity` emits the most recently **resumed**
  `Activity` and `null` when paused or backgrounded.
- In multi-window mode, it reflects whichever window resumed most recently.
- Do **not** register `ActivityResultLauncher` contracts from a resumed
  `Activity` obtained via `ActivityTracker`; Android requires result launchers
  to be registered before `STARTED`.
