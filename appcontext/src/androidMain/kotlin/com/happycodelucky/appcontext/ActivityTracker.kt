package com.happycodelucky.appcontext

import android.app.Activity
import android.app.Application
import android.os.Bundle
import kotlinx.atomicfu.atomic
import kotlinx.atomicfu.locks.SynchronizedObject
import kotlinx.atomicfu.locks.synchronized
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/**
 * Opt-in tracker for the currently resumed Android [Activity].
 *
 * Deliberately **not** started automatically by [AppContextInitializer]: apps
 * and libraries that only need the [Application] context pay zero lifecycle
 * overhead and hold no [Activity] references. Call [start] once (typically from
 * `Application.onCreate`) if a feature needs to observe the foreground [Activity].
 *
 * ### Semantics and caveats
 * - [currentActivity] emits the most recently **resumed** [Activity], and `null`
 *   when that activity pauses, is destroyed, or [stop] is called.
 * - During an Activity A → Activity B transition, `onActivityPaused(A)` and
 *   `onActivityDestroyed(A)` only clear [currentActivity] when A is still the
 *   active reference (`===`), so an overlapping `onActivityResumed(B)` is never
 *   overwritten with `null`.
 * - In multi-window / split-screen mode, [currentActivity] reflects whichever
 *   window resumed most recently.
 * - Do **not** use [currentActivity] to register `ActivityResultLauncher`
 *   contracts (those must be registered before the `Activity` reaches `STARTED`).
 */
object ActivityTracker {
    // Guards registration state and currentActivity transitions.
    // MUST NOT call suspend functions inside this block.
    private val lock = SynchronizedObject()
    private val startedRef = atomic(false)
    private var registeredApplication: Application? = null
    private var activeCallbacks: TrackerCallbacks? = null

    /**
     * Live stream of the currently resumed [Activity], or `null` when no
     * tracked [Activity] is resumed or tracking is stopped.
     */
    val currentActivity: StateFlow<Activity?>
        field = MutableStateFlow<Activity?>(null)

    /** Snapshot of the currently resumed [Activity], or `null` if none. */
    val currentActivityOrNull: Activity?
        get() = currentActivity.value

    /** `true` while lifecycle callbacks are registered on an [Application]. */
    val isStarted: Boolean
        get() = startedRef.value

    /**
     * Begins tracking resumed activities on [application].
     *
     * Idempotent: returns `true` if this call registered the lifecycle
     * callbacks, or `false` if tracking was already active.
     *
     * @param application The [Application] to observe; defaults to [AppContext.application].
     * @throws IllegalStateException if [application] is omitted and [AppContext.application]
     *   is not available.
     */
    fun start(application: Application = AppContext.application): Boolean =
        synchronized(lock) {
            if (registeredApplication != null) return@synchronized false
            val callbacks = TrackerCallbacks()
            application.registerActivityLifecycleCallbacks(callbacks)
            registeredApplication = application
            activeCallbacks = callbacks
            startedRef.value = true
            true
        }

    /**
     * Stops tracking, unregisters the lifecycle callbacks, and clears
     * [currentActivity] to `null` so no [Activity] reference is retained.
     *
     * Idempotent: returns `true` if this call stopped an active tracker, or
     * `false` if tracking was already stopped.
     */
    fun stop(): Boolean =
        synchronized(lock) {
            val app = registeredApplication ?: return@synchronized false
            val callbacks = activeCallbacks
            registeredApplication = null
            activeCallbacks = null
            startedRef.value = false
            currentActivity.value = null
            if (callbacks != null) {
                app.unregisterActivityLifecycleCallbacks(callbacks)
            }
            true
        }

    /**
     * Unconditionally sets [currentActivity] for testing and returns the previous value.
     *
     * Prefer the scoped helpers in `:appcontext-testing` (`withCurrentActivity`,
     * `AppContextTesting.setCurrentActivity`).
     */
    @InternalAppContextApi
    fun setCurrentActivityForTesting(activity: Activity?): Activity? =
        synchronized(lock) {
            val previous = currentActivity.value
            currentActivity.value = activity
            previous
        }

    private class TrackerCallbacks : Application.ActivityLifecycleCallbacks {
        override fun onActivityCreated(activity: Activity, savedInstanceState: Bundle?) = Unit

        override fun onActivityStarted(activity: Activity) = Unit

        override fun onActivityResumed(activity: Activity) {
            synchronized(lock) {
                if (activeCallbacks === this) {
                    currentActivity.value = activity
                }
            }
        }

        override fun onActivityPaused(activity: Activity) {
            synchronized(lock) {
                if (activeCallbacks === this && currentActivity.value === activity) {
                    currentActivity.value = null
                }
            }
        }

        override fun onActivityStopped(activity: Activity) = Unit

        override fun onActivitySaveInstanceState(activity: Activity, outState: Bundle) = Unit

        override fun onActivityDestroyed(activity: Activity) {
            synchronized(lock) {
                if (activeCallbacks === this && currentActivity.value === activity) {
                    currentActivity.value = null
                }
            }
        }
    }
}
