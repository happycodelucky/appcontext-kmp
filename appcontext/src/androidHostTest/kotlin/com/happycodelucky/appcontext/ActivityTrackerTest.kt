package com.happycodelucky.appcontext

import android.app.Activity
import android.app.Application
import android.content.Context
import app.cash.turbine.test
import com.happycodelucky.appcontext.testing.withAppContext
import com.happycodelucky.appcontext.testing.withUnsetAppContext
import kotlinx.coroutines.test.runTest
import kotlin.test.AfterTest
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

class ActivityTrackerTest {
    private class FakeActivity : Activity()

    private class FakeApplication(private val failOnRegister: Boolean = false) : Application() {
        val registeredCallbacks = mutableListOf<ActivityLifecycleCallbacks>()
        var registerCount = 0
        var unregisterCount = 0

        override fun getApplicationContext(): Context = this

        override fun registerActivityLifecycleCallbacks(callback: ActivityLifecycleCallbacks) {
            if (failOnRegister) error("simulated registration failure")
            registerCount++
            registeredCallbacks.add(callback)
        }

        override fun unregisterActivityLifecycleCallbacks(callback: ActivityLifecycleCallbacks) {
            unregisterCount++
            registeredCallbacks.remove(callback)
        }
    }

    @AfterTest
    fun tearDown() {
        ActivityTracker.stop()
    }

    @Test
    fun startAndStopAreIdempotent() {
        val app = FakeApplication()
        assertFalse(ActivityTracker.isStarted)
        assertNull(ActivityTracker.currentActivityOrNull)

        assertTrue(ActivityTracker.start(app))
        assertTrue(ActivityTracker.isStarted)
        assertEquals(1, app.registerCount)

        // Second start is a no-op.
        assertFalse(ActivityTracker.start(app))
        assertEquals(1, app.registerCount)

        assertTrue(ActivityTracker.stop())
        assertFalse(ActivityTracker.isStarted)
        assertEquals(1, app.unregisterCount)
        assertTrue(app.registeredCallbacks.isEmpty())

        // Second stop is a no-op.
        assertFalse(ActivityTracker.stop())
        assertEquals(1, app.unregisterCount)
    }

    @Test
    fun startWithDefaultArgUsesAppContextApplication() {
        val app = FakeApplication()
        withAppContext(app) {
            assertTrue(ActivityTracker.start())
            assertEquals(1, app.registerCount)
        }
    }

    @Test
    fun startWithDefaultArgThrowsWhenAppContextUnset() =
        withUnsetAppContext {
            assertFailsWith<IllegalStateException> { ActivityTracker.start() }
            assertFalse(ActivityTracker.isStarted)
        }

    @Test
    fun tracksResumedActivityAndSurvivesOverlappingTransition() =
        runTest {
            val app = FakeApplication()
            ActivityTracker.start(app)
            val callbacks = app.registeredCallbacks.single()
            val activityA = FakeActivity()
            val activityB = FakeActivity()

            ActivityTracker.currentActivity.test {
                assertNull(awaitItem())

                callbacks.onActivityResumed(activityA)
                assertSame(activityA, awaitItem())
                assertSame(activityA, ActivityTracker.currentActivityOrNull)

                // Overlapping handover: B resumes before A pauses/destroys.
                callbacks.onActivityResumed(activityB)
                assertSame(activityB, awaitItem())

                callbacks.onActivityPaused(activityA)
                callbacks.onActivityDestroyed(activityA)
                expectNoEvents()
                assertSame(activityB, ActivityTracker.currentActivityOrNull)

                // Pausing B clears the current activity.
                callbacks.onActivityPaused(activityB)
                assertNull(awaitItem())
                assertNull(ActivityTracker.currentActivityOrNull)
            }
        }

    @Test
    fun onActivityDestroyedClearsActiveActivityIfPauseWasSkipped() {
        val app = FakeApplication()
        ActivityTracker.start(app)
        val callbacks = app.registeredCallbacks.single()
        val activity = FakeActivity()

        callbacks.onActivityResumed(activity)
        assertSame(activity, ActivityTracker.currentActivityOrNull)

        callbacks.onActivityDestroyed(activity)
        assertNull(ActivityTracker.currentActivityOrNull)
    }

    @Test
    fun stopClearsActivityAndIgnoresLateStaleCallbacks() {
        val app = FakeApplication()
        ActivityTracker.start(app)
        val staleCallbacks = app.registeredCallbacks.single()
        val activity = FakeActivity()

        staleCallbacks.onActivityResumed(activity)
        assertSame(activity, ActivityTracker.currentActivityOrNull)

        assertTrue(ActivityTracker.stop())
        assertNull(ActivityTracker.currentActivityOrNull)

        // Even if Android dispatches a queued callback after unregister, ignore it.
        staleCallbacks.onActivityResumed(activity)
        assertNull(ActivityTracker.currentActivityOrNull)
    }

    @Test
    fun failedRegistrationDoesNotLeaveTrackerStuckStarted() {
        val failingApp = FakeApplication(failOnRegister = true)
        assertFailsWith<IllegalStateException> { ActivityTracker.start(failingApp) }
        assertFalse(ActivityTracker.isStarted)

        val goodApp = FakeApplication()
        assertTrue(ActivityTracker.start(goodApp))
        assertTrue(ActivityTracker.isStarted)
    }
}
