package com.ankit.rideshare.app.data

import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.PATCH
import retrofit2.http.POST
import retrofit2.http.Path
import retrofit2.http.Query

data class Health(val status: String)

interface ApiService {
    @GET("api/health")
    suspend fun health(): Response<Health>


    @POST("api/auth/register")
    suspend fun register(@Body body: RegisterRequest): UserResponse

    @POST("api/auth/login")
    suspend fun login(@Body body: LoginRequest): LoginResponse

    @POST("api/auth/verify")
    suspend fun verify(@Body body: VerifyLoginRequest): LoginResponse

    @POST("api/rides/estimate")
    suspend fun estimate(@Body body: RideRequest): FareEstimate

    @POST("api/rides")
    suspend fun requestRide(@Body body: RideRequest): Ride

    @GET("api/rides/active")
    suspend fun activeRide(): Response<Ride>

    @GET("api/rides/{id}")
    suspend fun getRide(@Path("id") id: Long): Ride

    @PATCH("api/rides/{id}/status")
    suspend fun updateStatus(
        @Path("id") id: Long,
        @Query("target") target: String
    ): Ride

    @PATCH("api/rides/{id}/status?target=IN_PROGRESS")
    suspend fun startRide(@Path("id") id: Long, @Body body: StartRideRequest): Ride

    @GET("api/drivers/me")
    suspend fun driverMe(): DriverStatus

    @PATCH("api/drivers/me/availability")
    suspend fun setAvailability(@Query("available") available: Boolean): Response<Unit>

    @PATCH("api/drivers/me/location")
    suspend fun updateLocation(@Body body: LocationUpdate): Response<Unit>
}