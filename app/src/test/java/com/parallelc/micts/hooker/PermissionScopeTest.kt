package com.parallelc.micts.hooker

import io.github.libxposed.api.XposedInterface.Chain
import java.lang.reflect.Proxy
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.fail
import org.junit.Test

/** Permission/provider overrides must never escape the module's own request. */
class PermissionScopeTest {
    private fun chain(): Chain = Proxy.newProxyInstance(
        Chain::class.java.classLoader, arrayOf(Chain::class.java)
    ) { _, method, _ ->
        check(method.name == "proceed") { "Unexpected call: ${method.name}" }
        "platform"
    } as Chain

    private fun assertPlatformChecks() {
        assertEquals("platform", CSMSHooker.Companion.EnforcePermissionHooker().intercept(chain()))
        assertEquals("platform", CSMSHooker.Companion.GetCSPackageNameHooker().intercept(chain()))
    }

    private fun assertModuleChecks() {
        assertNull(CSMSHooker.Companion.EnforcePermissionHooker().intercept(chain()))
        assertEquals(
            "com.google.android.googlequicksearchbox",
            CSMSHooker.Companion.GetCSPackageNameHooker().intercept(chain())
        )
    }

    @Test fun nestedRequestsRestorePlatformChecksAfterFailure() {
        assertPlatformChecks()
        CSMSHooker.withPermissionBypass {
            assertModuleChecks()
            try {
                CSMSHooker.withPermissionBypass { throw IllegalStateException("request failed") }
                fail("Expected request failure")
            } catch (_: IllegalStateException) {
                assertModuleChecks()
            }
        }
        assertPlatformChecks()
        try {
            CSMSHooker.withPermissionBypass { throw IllegalArgumentException("outer failure") }
            fail("Expected outer failure")
        } catch (_: IllegalArgumentException) {
            assertPlatformChecks()
        }
    }

    @Test fun concurrentPlatformRequestKeepsItsPermissionChecks() {
        val executor = Executors.newSingleThreadExecutor()
        try {
            CSMSHooker.withPermissionBypass {
                assertModuleChecks()
                executor.submit { assertPlatformChecks() }.get(5, TimeUnit.SECONDS)
                assertModuleChecks()
            }
            assertPlatformChecks()
        } finally {
            executor.shutdownNow()
        }
    }
}
