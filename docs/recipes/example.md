---
title: Manual startup & testing recipes
---

# Manual startup & testing recipes

## Apps that disable `InitializationProvider`

If your app removes `androidx.startup.InitializationProvider` in its manifest,
initialize `AppContext` explicitly in `Application.onCreate()`:

```kotlin
import android.app.Application
import com.happycodelucky.appcontext.AppContext

class MyApplication : Application() {
    override fun onCreate() {
        super.onCreate()
        AppContext.install(this)
    }
}
```

Or trigger the component via `AppInitializer`:

```kotlin
import androidx.startup.AppInitializer
import com.happycodelucky.appcontext.AppContextInitializer

AppInitializer.getInstance(this)
    .initializeComponent(AppContextInitializer::class.java)
```

## Testing uninitialized and active states

```kotlin
import com.happycodelucky.appcontext.AppContext
import com.happycodelucky.appcontext.testing.withAppContext
import com.happycodelucky.appcontext.testing.withUnsetAppContext
import kotlin.test.assertFailsWith
import kotlin.test.assertSame

withUnsetAppContext {
    assertFailsWith<IllegalStateException> { AppContext.context }
}

withAppContext(fakeContext) {
    assertSame(fakeContext, AppContext.context)
}
```
