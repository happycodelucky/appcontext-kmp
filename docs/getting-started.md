---
title: Getting started
---

# Getting started

## 1. Read the Application `Context`

Once `:appcontext` is on your Android classpath, `AppContextInitializer` captures
the application `Context` automatically before `Application.onCreate`:

```kotlin
import com.happycodelucky.appcontext.AppContext

// Default for almost all Android APIs (getSystemService, filesDir, WorkManager, …):
val context = AppContext.context

// Same underlying object typed as Application (only needed for Application-specific APIs
// like registerActivityLifecycleCallbacks or AndroidViewModel):
val application = AppContext.application
```

For defensive code (such as unit tests that didn't install a context), use the
nullable accessors:

```kotlin
val context = AppContext.contextOrNull
val application = AppContext.applicationOrNull
```

## 2. Declare a startup dependency (library authors)

If your library registers its own `androidx.startup.Initializer` and reads
`AppContext` during `create()`, declare `AppContextInitializer` in
`dependencies()` so AndroidX always initializes `AppContext` first:

```kotlin
import android.content.Context
import androidx.startup.Initializer
import com.happycodelucky.appcontext.AppContext
import com.happycodelucky.appcontext.AppContextInitializer

class MyLibraryInitializer : Initializer<Unit> {
    override fun create(context: Context) {
        val appContext = AppContext.context
        // Safe: AppContextInitializer is guaranteed to have run already.
    }

    override fun dependencies(): List<Class<out Initializer<*>>> =
        listOf(AppContextInitializer::class.java)
}
```

## 3. Opt in to `ActivityTracker` (optional)

`ActivityTracker` is off by default. Call `ActivityTracker.start()` once from
`Application.onCreate` if you need to observe the resumed `Activity`:

```kotlin
import com.happycodelucky.appcontext.ActivityTracker

ActivityTracker.start()

ActivityTracker.currentActivity.collect { activity ->
    // Most recently resumed Activity, or null when paused/backgrounded.
}
```

## 4. Override cleanly in unit tests

Use `:appcontext-testing` so every test restores the prior state automatically:

```kotlin
import com.happycodelucky.appcontext.AppContext
import com.happycodelucky.appcontext.testing.withAppContext

withAppContext(fakeContext) {
    // AppContext.context returns fakeContext here.
}
```
