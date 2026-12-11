package com.happycodelucky.appcontext.testing

import android.app.Activity
import android.content.Context
import com.happycodelucky.appcontext.ActivityTracker
import com.happycodelucky.appcontext.AppContext
import com.happycodelucky.appcontext.InternalAppContextApi
import kotlinx.atomicfu.atomic

/**
 * Manual test-override helpers for [AppContext] and [ActivityTracker].
 *
 * Use these in test lifecycle hooks (`@BeforeTest` / `@AfterTest`) when a
 * scoped block ([withAppContext], [withUnsetAppContext], [withCurrentActivity])
 * is not convenient. Always call [OverrideHandle.restore] in tear-down.
 */
@OptIn(InternalAppContextApi::class) // :appcontext-testing owns the public test-override API
object AppContextTesting {
    /**
     * Replaces the [Context] held by [AppContext] with [context] (unwrapping
     * `applicationContext` when non-null) and returns an idempotent
     * [OverrideHandle] that restores the previous value.
     */
    fun install(context: Context): OverrideHandle {
        val previous = AppContext.replaceForTesting(context)
        return idempotentHandle { AppContext.replaceForTesting(previous) }
    }

    /**
     * Clears [AppContext] so uninitialized error paths can be tested, and
     * returns an idempotent [OverrideHandle] that restores the previous value.
     */
    fun clear(): OverrideHandle {
        val previous = AppContext.replaceForTesting(null)
        return idempotentHandle { AppContext.replaceForTesting(previous) }
    }

    /**
     * Replaces [ActivityTracker.currentActivity] with [activity] and returns an
     * idempotent [OverrideHandle] that restores the previous value.
     */
    fun setCurrentActivity(activity: Activity?): OverrideHandle {
        val previous = ActivityTracker.setCurrentActivityForTesting(activity)
        return idempotentHandle { ActivityTracker.setCurrentActivityForTesting(previous) }
    }

    private fun idempotentHandle(onRestore: () -> Unit): OverrideHandle {
        val restored = atomic(false)
        return OverrideHandle {
            if (restored.compareAndSet(expect = false, update = true)) {
                onRestore()
            }
        }
    }
}

/**
 * Temporarily installs [context] in [AppContext] for the duration of [block],
 * restoring the previous value even if [block] throws.
 */
inline fun <T> withAppContext(context: Context, block: () -> T): T {
    val handle = AppContextTesting.install(context)
    return try {
        block()
    } finally {
        handle.restore()
    }
}

/**
 * Temporarily clears [AppContext] for the duration of [block], restoring the
 * previous value even if [block] throws.
 */
inline fun <T> withUnsetAppContext(block: () -> T): T {
    val handle = AppContextTesting.clear()
    return try {
        block()
    } finally {
        handle.restore()
    }
}

/**
 * Temporarily sets [ActivityTracker.currentActivity] to [activity] for the
 * duration of [block], restoring the previous value even if [block] throws.
 */
inline fun <T> withCurrentActivity(activity: Activity?, block: () -> T): T {
    val handle = AppContextTesting.setCurrentActivity(activity)
    return try {
        block()
    } finally {
        handle.restore()
    }
}
