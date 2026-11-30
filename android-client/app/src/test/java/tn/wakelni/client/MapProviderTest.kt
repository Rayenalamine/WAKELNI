package tn.wakelni.client

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import tn.wakelni.client.data.model.GeoLocation
import tn.wakelni.client.maps.MapboxMapProvider
import tn.wakelni.client.maps.ServiceAreaValidator

class MapProviderTest {

    @Test
    fun serviceAreaValidator_acceptsDjerbaAndRejectsOutside() {
        val houmtSouk = GeoLocation(33.8758, 10.8575)
        val midoun = GeoLocation(33.8081, 10.9923)
        val tozeur = GeoLocation(33.91775, 8.12738)

        assertTrue(ServiceAreaValidator.isInsideDjerbaServiceArea(houmtSouk))
        assertTrue(ServiceAreaValidator.isInsideDjerbaServiceArea(midoun))
        assertFalse(ServiceAreaValidator.isInsideDjerbaServiceArea(tozeur))
    }

    @Test
    fun mapboxProvider_reportsUnconfiguredWhenTokenMissing() {
        assertFalse(MapboxMapProvider("").isRoutingConfigured())
        assertTrue(MapboxMapProvider("pk.test_token").isRoutingConfigured())
    }
}

