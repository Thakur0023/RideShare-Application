package com.ankit.rideshare.app.data

import retrofit2.http.GET
import retrofit2.http.Query

data class PhotonResponse(val features: List<PhotonFeature>?)

data class PhotonFeature(val properties: PhotonProperties?, val geometry: PhotonGeometry?)

data class PhotonProperties(
    val name: String?,
    val street: String?,
    val district: String?,
    val city: String?,
    val state: String?
)

data class PhotonGeometry(val coordinates: List<Double>?)

// A place the rider picked: a readable name plus its coordinates
data class Place(val label: String, val lat: Double, val lng: Double)

interface PlaceSearchApi {
    @GET("api")
    suspend fun search(
        @Query("q") query: String,
        @Query("limit") limit: Int,
        @Query("lat") biasLat: Double,
        @Query("lon") biasLng: Double
    ): PhotonResponse
}

fun PhotonFeature.toPlace(): Place? {
    val coords = geometry?.coordinates
    if (coords == null || coords.size < 2) return null

    val p = properties ?: return null
    val label = listOfNotNull(p.name, p.street, p.district, p.city, p.state)
        .filter { it.isNotBlank() }
        .distinct()
        .joinToString(", ")
    if (label.isBlank()) return null

    // Photon uses GeoJSON order: [longitude, latitude]
    return Place(label = label, lat = coords[1], lng = coords[0])
}