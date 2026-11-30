package tn.wakelni.courier

import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import tn.wakelni.courier.maps.MapboxCourierProvider
import tn.wakelni.courier.maps.TrackingFreshnessHelper

class CourierMapProviderTest {
    @Test
    fun `unconfigured MapboxCourierProvider does not claim routing is configured`() {
        val provider = MapboxCourierProvider(accessToken = "")
        assertFalse(provider.isRoutingConfigured())
    }

    @Test
    fun `TrackingFreshnessHelper marks null or old timestamps as stale`() {
        val now = 1_700_000_000_000L
        assertTrue(TrackingFreshnessHelper.isStale(null, now))
        assertTrue(TrackingFreshnessHelper.isStale(now - 60_000L, now))
        assertFalse(TrackingFreshnessHelper.isStale(now - 10_000L, now))
        assertNull(TrackingFreshnessHelper.ageSeconds(null, now))
    }
}

