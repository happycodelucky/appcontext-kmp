# AppContext

A tiny, Android-focused Kotlin Multiplatform library that captures the Android `Application` `Context` once via AndroidX App Startup — plus an optional, opt-in `ActivityTracker` for observing the currently resumed `Activity`.

Built so KMP libraries (`reachable`, `ssdp-kmp`, `mdns-kmp`, `backgrounder`, …) can share **one** `androidx.startup.Initializer` (`AppContextInitializer`) instead of each registering its own independent startup component and risking ordering races.

## Install

Add the dependency to `androidMain` (in a KMP library) or your Android module:

```kotlin
// KMP library (androidMain)
androidMain.dependencies {
    implementation("com.happycodelucky.appcontext:appcontext:<version>")
}

// Unit tests (androidHostTest / testImplementation)
implementation("com.happycodelucky.appcontext:appcontext-testing:<version>")
```

## Usage

### Reading the Application `Context`

`AppContextInitializer` runs automatically during AndroidX App Startup (before `Application.onCreate`), so libraries and apps can read `AppContext` with zero setup:

```kotlin
val context = AppContext.context          // default for almost all Android APIs (getSystemService, filesDir, WorkManager, …)
val application = AppContext.application  // same instance typed as Application (for lifecycle/component callbacks)
```

If your own library runs an `androidx.startup.Initializer`, declare `AppContextInitializer` as a dependency so AndroidX guarantees `AppContext` is initialized first:

```kotlin
class MyLibraryInitializer : Initializer<Unit> {
    override fun create(context: Context) {
        // AppContext.context is guaranteed to be initialized here.
    }

    override fun dependencies(): List<Class<out Initializer<*>>> =
        listOf(AppContextInitializer::class.java)
}
```

### Opt-in `ActivityTracker`

`ActivityTracker` is **not** started automatically. Call `ActivityTracker.start()` once (typically in `Application.onCreate`) if you need to observe the resumed `Activity`:

```kotlin
ActivityTracker.start()

// Observe as StateFlow<Activity?>
ActivityTracker.currentActivity.collect { activity ->
    // Most recently resumed Activity, or null when paused/backgrounded
}
```

### Testing

Use `:appcontext-testing` to override `AppContext` or `ActivityTracker` cleanly in unit tests:

```kotlin
withAppContext(fakeContext) {
    assertSame(fakeContext, AppContext.context)
}

withCurrentActivity(fakeActivity) {
    assertSame(fakeActivity, ActivityTracker.currentActivityOrNull)
}
```

## Development

Uses [mise](https://mise.jdx.dev) as the task contract (`mise tasks`):

```bash
mise trust && mise install
mise run check          # ktlint + detekt + ABI check + unit tests
mise run build:samples  # Android Compose sample app
mise run docs:build     # Dokka + mkdocs strict build
```

## License

Apache License 2.0. See [LICENSE](LICENSE).
