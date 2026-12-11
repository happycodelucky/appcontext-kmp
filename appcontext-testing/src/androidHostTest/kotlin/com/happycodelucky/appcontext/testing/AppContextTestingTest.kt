package com.happycodelucky.appcontext.testing

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import com.happycodelucky.appcontext.ActivityTracker
import com.happycodelucky.appcontext.AppContext
import kotlin.test.Test
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertSame

class AppContextTestingTest {
    private class StubContext : ContextWrapper(null) {
        override fun getApplicationContext(): Context = this
    }

    private class StubActivity : Activity()

    @Test
    fun withAppContextInstallsAndRestoresEvenOnException() {
        val outer = StubContext()
        val inner = StubContext()

        withAppContext(outer) {
            assertSame(outer, AppContext.context)

            assertFailsWith<IllegalArgumentException> {
                withAppContext(inner) {
                    assertSame(inner, AppContext.context)
                    throw IllegalArgumentException("boom")
                }
            }

            assertSame(outer, AppContext.context)
        }
    }

    @Test
    fun withUnsetAppContextClearsAndRestores() {
        val outer = StubContext()
        withAppContext(outer) {
            withUnsetAppContext {
                assertFalse(AppContext.isInitialized)
                assertNull(AppContext.contextOrNull)
            }
            assertSame(outer, AppContext.context)
        }
    }

    @Test
    fun withCurrentActivitySetsAndRestoresEvenOnException() {
        val first = StubActivity()
        val second = StubActivity()

        withCurrentActivity(first) {
            assertSame(first, ActivityTracker.currentActivityOrNull)

            assertFailsWith<IllegalStateException> {
                withCurrentActivity(second) {
                    assertSame(second, ActivityTracker.currentActivityOrNull)
                    error("boom")
                }
            }

            assertSame(first, ActivityTracker.currentActivityOrNull)
        }
        assertNull(ActivityTracker.currentActivityOrNull)
    }

    @Test
    fun overrideHandleRestoreIsIdempotent() {
        val first = StubContext()
        val second = StubContext()

        val handle1 = AppContextTesting.install(first)
        assertSame(first, AppContext.context)
        handle1.restore()

        val handle2 = AppContextTesting.install(second)
        assertSame(second, AppContext.context)

        // Calling handle1.restore() a second time must NOT clobber handle2.
        handle1.restore()
        assertSame(second, AppContext.context)

        handle2.restore()
    }
}
