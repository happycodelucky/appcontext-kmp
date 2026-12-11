package com.happycodelucky.appcontext.testing

/**
 * Handle returned by [AppContextTesting] overrides.
 *
 * Calling [restore] restores the value that was held before the override was
 * installed. Repeated calls to [restore] are safe no-ops.
 */
fun interface OverrideHandle {
    /** Restores the previously held value. Idempotent. */
    fun restore()
}
