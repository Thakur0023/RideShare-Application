package com.ankit.rideshare.app

import com.ankit.rideshare.app.data.*
import org.junit.Assert.*
import org.junit.Test

class ConnectionTest {
    @Test fun phoneAndEmulatorAddresses() {
        assertEquals("http://192.168.1.2:8080/", ApiClient.serverUrl("192.168.1.2:8080"))
        assertEquals("http://10.0.2.2:8080/", ApiClient.serverUrl("10.0.2.2:8080"))
        assertEquals("https://example.org/", ApiClient.serverUrl("https://example.org"))
        assertNull(ApiClient.serverUrl("http://example.org"))
        assertNull(ApiClient.serverUrl("https://example.org/api"))
    }

    @Test fun cloudEndpointPolicy() {
        assertEquals("https://demo.example.org/", ApiClient.configuredUrl("https://demo.example.org"))
        if (!BuildConfig.LOCAL_DEMO) assertNull(ApiClient.configuredUrl("http://10.0.2.2:8080"))
    }

    @Test fun startupRetriesAnUnavailableHost() = kotlinx.coroutines.runBlocking {
        var attempts = 0
        assertTrue(awaitBackend {
            if (++attempts == 1) throw java.io.IOException("starting")
            true
        })
        assertEquals(2, attempts)
    }

    @Test fun longitudeComesFirstInGeoJson() {
        val feature = PhotonFeature(PhotonProperties("Station", null, null, "Delhi", null),
            PhotonGeometry(listOf(77.2, 28.6)))
        assertEquals(Place("Station, Delhi", 28.6, 77.2), feature.toPlace())
    }
}
