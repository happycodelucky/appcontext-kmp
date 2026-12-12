package com.happycodelucky.appcontext

import android.app.Application
import android.content.Context
import android.content.ContextWrapper
import com.happycodelucky.appcontext.testing.withAppContext
import com.happycodelucky.appcontext.testing.withUnsetAppContext
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFailsWith
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertSame
import kotlin.test.assertTrue

class AppContextTest {
    private class TestApplication : Application() {
        override fun getApplicationContext(): Context = this
    }

    private class ActivityLikeContext(private val app: Context) : ContextWrapper(null) {
        override fun getApplicationContext(): Context = app
    }

    private class PlainContextWrapper : ContextWrapper(null) {
        override fun getApplicationContext(): Context = this
    }

    private class NullAppContextWrapper : ContextWrapper(null) {
        override fun getApplicationContext(): Context? = null
    }

    @Test
    fun uninitializedStateReportsNullAndThrows() {
        withUnsetAppContext {
            assertFalse(AppContext.isInitialized)
            assertNull(AppContext.contextOrNull)
            assertNull(AppContext.applicationOrNull)
            assertFailsWith<IllegalStateException> { AppContext.context }
            assertFailsWith<IllegalStateException> { AppContext.application }
        }
    }

    @Test
    fun initializerHasNoDependenciesAndUnwrapsApplicationContext() {
        withUnsetAppContext {
            val initializer = AppContextInitializer()
            assertEquals(emptyList(), initializer.dependencies())

            val app = TestApplication()
            val returned = initializer.create(ActivityLikeContext(app))

            assertSame(app, returned)
            assertTrue(AppContext.isInitialized)
            assertSame(app, AppContext.context)
            assertSame(app, AppContext.contextOrNull)
            assertSame(app, AppContext.application)
            assertSame(app, AppContext.applicationOrNull)
        }
    }

    @Test
    fun installIsIdempotentFirstWriterWins() {
        withUnsetAppContext {
            val first = TestApplication()
            val second = TestApplication()

            assertSame(first, AppContext.install(ActivityLikeContext(first)))
            assertSame(first, AppContext.install(second))
            assertSame(first, AppContext.context)
        }
    }

    @Test
    fun installFallsBackToContextWhenApplicationContextIsNull() {
        withUnsetAppContext {
            val stub = NullAppContextWrapper()
            assertSame(stub, AppContext.install(stub))
            assertSame(stub, AppContext.context)
        }
    }

    @Test
    fun nonApplicationContextProvidesContextButNotApplication() {
        val plain = PlainContextWrapper()
        withAppContext(plain) {
            assertTrue(AppContext.isInitialized)
            assertSame(plain, AppContext.context)
            assertNull(AppContext.applicationOrNull)
            val error = assertFailsWith<IllegalStateException> { AppContext.application }
            assertTrue(error.message.orEmpty().contains("not an android.app.Application"))
        }
    }
}
