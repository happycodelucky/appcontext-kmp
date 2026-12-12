package com.happycodelucky.appcontext

/**
 * Marks internal test-override hooks exposed across module boundaries for
 * `:appcontext-testing`.
 *
 * Production code should use [AppContext.install] and [ActivityTracker.start] /
 * [ActivityTracker.stop]; tests should use the safe scoped helpers in
 * `com.happycodelucky.appcontext.testing`.
 */
@RequiresOptIn(
    level = RequiresOptIn.Level.ERROR,
    message = "Internal testing hook for :appcontext-testing. Use com.happycodelucky.appcontext.testing instead.",
)
@Retention(AnnotationRetention.BINARY)
@Target(AnnotationTarget.CLASS, AnnotationTarget.FUNCTION, AnnotationTarget.PROPERTY)
annotation class InternalAppContextApi
