package com.ankit.rideshare.app.data

data class RegisterRequest(
    val name: String,
    val phone: String,
    val password: String,
    val role: String,
    val vehicleType: String? = null
)

data class LoginRequest(val phone: String, val password: String, val sms: Boolean = false)

data class UserResponse(val id: Long, val name: String, val phone: String, val role: String)

data class LoginResponse(
    val token: String?,
    val user: UserResponse?,
    val challengeId: String?,
    val retryAfterSeconds: Int?,
    val maskedPhone: String?
)

data class VerifyLoginRequest(val challengeId: String, val otp: String)

data class StartRideRequest(val otp: String)

data class RideRequest(
    val pickupLat: Double,
    val pickupLng: Double,
    val dropLat: Double,
    val dropLng: Double,
    val pickupName: String?,
    val dropName: String?
)

data class LocationUpdate(val lat: Double, val lng: Double)

data class FareDetails(
    val baseFare: Double,
    val distanceKm: Double,
    val perKmRate: Double,
    val surgeMultiplier: Double,
    val distanceCharge: Double,
    val total: Double
)

data class Ride(
    val id: Long,
    val riderId: Long,
    val riderName: String?,
    val driverId: Long?,
    val driverName: String?,
    val pickupName: String?,
    val dropName: String?,
    val pickupLat: Double,
    val pickupLng: Double,
    val dropLat: Double,
    val dropLng: Double,
    val status: String,
    val estimatedFare: Double?,
    val finalFare: Double?,
    val requestedAt: String?,
    val completedAt: String?,
    val startOtp: String?,
    val fare: FareDetails?
)

data class DriverStatus(
    val name: String?,
    val vehicleType: String?,
    val available: Boolean,
    val lat: Double?,
    val lng: Double?
)
data class FareEstimate(val distanceKm: Double, val total: Double)
