package com.happycodelucky.appcontext

import android.app.Application
import android.content.Context
import kotlinx.atomicfu.atomic

/**
 * Process-wide holder for the Android application [Context] (and [Application]).
 *
 * Captured automatically before [Application.onCreate] by [AppContextInitializer]
 * via AndroidX App Startup, so downstream KMP libraries can share one startup
 * initializer instead of registering their own independent `androidx.startup`
 * components.
 *
 * ### Avoiding startup races across libraries
 * A library that also runs during `androidx.startup` can guarantee [AppContext]
 * is populated first by listing `AppContextInitializer::class.java` in its own
 * `Initializer.dependencies()`.
 *
 * ### Manual initialization
 * Apps that disable `androidx.startup.InitializationProvider` in their manifest
 * can either invoke `AppInitializer.getInstance(context).initializeComponent(AppContextInitializer::class.java)`
 * or call [install] from [Application.onCreate] before using libraries that
 * depend on [AppContext].
 */
object AppContext {
    private val contextRef = atomic<Context?>(null)

    /** `true` once [AppContextInitializer] or [install] has captured an application [Context]. */
    val isInitialized: Boolean
        get() = contextRef.value != null

    /** The captured application [Context], or `null` if [AppContext] has not been initialized yet. */
    val contextOrNull: Context?
        get() = contextRef.value

    /**
     * The captured application [Context].
     *
     * @throws IllegalStateException if neither [AppContextInitializer] nor [install] has run yet.
     */
    val context: Context
        get() = contextRef.value ?: error(UNINITIALIZED_MESSAGE)

    /**
     * The captured [Application] instance, or `null` if [AppContext] is not initialized
     * or was initialized with a non-[Application] [Context] (for example, in host unit tests).
     */
    val applicationOrNull: Application?
        get() = contextRef.value as? Application

    /**
     * The captured [Application] instance.
     *
     * @throws IllegalStateException if [AppContext] is not initialized, or if the captured
     *   [Context] is not an [Application].
     */
    val application: Application
        get() {
            val captured = contextRef.value ?: error(UNINITIALIZED_MESSAGE)
            return captured as? Application ?: error(
                "AppContext was initialized with ${captured::class.qualifiedName}, which is not an android.app.Application.",
            )
        }

    /**
     * Captures the application [Context] derived from [context] if [AppContext] is not
     * already initialized.
     *
     * Always unwraps [Context.getApplicationContext] (falling back to [context] when
     * `applicationContext` is `null`, such as in host-test stubs) so short-lived
     * `Activity` or `Service` contexts are never retained. Idempotent: once initialized,
     * subsequent calls return the previously captured [Context].
     */
    fun install(context: Context): Context {
        val candidate = normalize(context)
        while (true) {
            val existing = contextRef.value
            if (existing != null) return existing
            if (contextRef.compareAndSet(null, candidate)) return candidate
        }
    }

    /**
     * Unconditionally replaces the held [Context] for testing and returns the previous value.
     *
     * Prefer the scoped helpers in `:appcontext-testing` (`withAppContext`,
     * `withUnsetAppContext`, `AppContextTesting`).
     */
    @InternalAppContextApi
    fun replaceForTesting(context: Context?): Context? {
        val normalized = context?.let(::normalize)
        return contextRef.getAndSet(normalized)
    }

    private fun normalize(context: Context): Context = context.applicationContext ?: context

    private const val UNINITIALIZED_MESSAGE =
        "AppContext has not been initialized yet. Ensure androidx.startup.InitializationProvider " +
            "runs AppContextInitializer, or call AppContext.install(context) in Application.onCreate()."
}
