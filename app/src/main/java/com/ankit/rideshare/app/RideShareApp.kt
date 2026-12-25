package com.ankit.rideshare.app

import android.app.Application
import android.os.Build
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.runtime.mutableStateOf
import com.ankit.rideshare.app.data.ApiClient
import com.ankit.rideshare.app.data.ApiService
import com.ankit.rideshare.app.data.GpsClient
import com.ankit.rideshare.app.data.LocationSocket
import com.ankit.rideshare.app.data.PlaceClient
import com.ankit.rideshare.app.data.PlaceSearchApi
import com.ankit.rideshare.app.data.TokenStore

class RideShareApp : Application() {
    private val settings by lazy { getSharedPreferences("connection", MODE_PRIVATE) }
    val defaultServer: String
        get() = if (!BuildConfig.LOCAL_DEMO) BuildConfig.BACKEND_URL else if (Build.HARDWARE in listOf("goldfish", "ranchu") ||
            Build.PRODUCT.contains("sdk") || Build.MODEL.contains("Emulator")
        ) "http://10.0.2.2:8080/" else "http://127.0.0.1:8080/"

    var serverUrl by mutableStateOf("")
        private set

    private fun connect(url: String) {
        serverUrl = url
        api = ApiClient.create(tokenStore, url)
        locationSocket = LocationSocket(url)
    }

    suspend fun changeServer(url: String) {
        val validated = requireNotNull(ApiClient.configuredUrl(url))
        if (validated == serverUrl) return
        tokenStore.clear()
        settings.edit().putString("server", validated).apply()
        connect(validated)
    }

    lateinit var tokenStore: TokenStore
        private set
    lateinit var api: ApiService
        private set
    lateinit var places: PlaceSearchApi
        private set
    lateinit var locationSocket: LocationSocket
        private set
    lateinit var gps: GpsClient
        private set

    override fun onCreate() {
        super.onCreate()
        tokenStore = TokenStore(this, BuildConfig.LOCAL_DEMO)
        val url = settings.getString("server", null)?.let(ApiClient::configuredUrl)
            ?: ApiClient.configuredUrl(defaultServer)
        if (url != null) connect(url)
        places = PlaceClient.create()
        gps = GpsClient(this)
    }
}
