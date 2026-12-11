package com.happycodelucky.appcontext

import android.content.Context
import androidx.startup.Initializer

/**
 * AndroidX App Startup [Initializer] that populates [AppContext] before
 * `Application.onCreate`.
 *
 * Registered automatically via this library's merged `AndroidManifest.xml` and
 * preserved through R8 shrinking via the library's bundled consumer ProGuard
 * keep rules.
 *
 * Downstream libraries that initialize during AndroidX App Startup can declare
 * `listOf(AppContextInitializer::class.java)` in their [dependencies] so
 * AndroidX guarantees [AppContext] is ready before their `create()` runs.
 *
 * Apps that disable `androidx.startup.InitializationProvider` can either
 * initialize this component manually via
 * `AppInitializer.getInstance(context).initializeComponent(AppContextInitializer::class.java)`
 * or call [AppContext.install] directly.
 */
class AppContextInitializer : Initializer<Context> {
    override fun create(context: Context): Context = AppContext.install(context)

    override fun dependencies(): List<Class<out Initializer<*>>> = emptyList()
}
