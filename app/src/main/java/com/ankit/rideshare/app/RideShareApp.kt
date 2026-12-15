package com.ankit.rideshare.app

import android.app.Application
import com.ankit.rideshare.app.data.ApiClient
import com.ankit.rideshare.app.data.ApiService
import com.ankit.rideshare.app.data.GpsClient
import com.ankit.rideshare.app.data.LocationSocket
import com.ankit.rideshare.app.data.PlaceClient
import com.ankit.rideshare.app.data.PlaceSearchApi
import com.ankit.rideshare.app.data.TokenStore

class RideShareApp : Application() {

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
        tokenStore = TokenStore(this)
        api = ApiClient.create(tokenStore)
        places = PlaceClient.create()
        locationSocket = LocationSocket()
        gps = GpsClient(this)
    }
}