package com.ankit.rideshare.app.ui.screens

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.ankit.rideshare.app.RideShareApp
import com.ankit.rideshare.app.data.DriverStatus
import com.ankit.rideshare.app.data.StartRideRequest
import com.ankit.rideshare.app.data.LocationUpdate
import com.ankit.rideshare.app.data.Place
import com.ankit.rideshare.app.data.Ride
import com.ankit.rideshare.app.data.toPlace
import com.ankit.rideshare.app.data.toUserMessage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import retrofit2.HttpException

data class DriverUiState(
    val profile: DriverStatus? = null,
    val ride: Ride? = null,
    val finishedRide: Ride? = null,
    val locationGranted: Boolean = false,
    val gpsMode: String? = null,
    val busy: Boolean = false,
    val message: String? = null,
    val info: String? = null,
    val error: String? = null,
    val sessionExpired: Boolean = false
)

class DriverViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as RideShareApp

    private val _state = MutableStateFlow(DriverUiState())
    val state: StateFlow<DriverUiState> = _state.asStateFlow()

    private var gpsJob: Job? = null
    private var gpsKey: String? = null

    private var polling: Job? = null

    fun setVisible(visible: Boolean) {
        polling?.cancel()
        polling = null
        if (!visible) {
            updateGps()
            return
        }
        polling = viewModelScope.launch {
            while (true) {
                refresh()
                delay(3000)
            }
        }
    }

    private suspend fun refresh() {
        try {
            val response = app.api.activeRide()
            if (response.code() == 401) {
                _state.value = _state.value.copy(sessionExpired = true)
                return
            }
            if (!response.isSuccessful) throw retrofit2.HttpException(response)
            val active: Ride? = if (response.code() == 200) response.body() else null
            val profile = app.api.driverMe()
            val current = _state.value
            val currentRide = current.ride

            _state.value = when {
                active != null ->
                    current.copy(profile = profile, ride = active, finishedRide = null, error = null)
                currentRide != null -> {
                    // the ride just ended, so fetch its final state
                    val last = app.api.getRide(currentRide.id)
                    if (last.status !in setOf("CANCELLED", "COMPLETED")) return
                    _state.value.copy(profile = profile, ride = null, finishedRide = last, error = null)
                }
                else -> current.copy(profile = profile, error = null)
            }
            updateGps()
        } catch (e: CancellationException) {
            throw e
        } catch (e: HttpException) {
            _state.value = if (e.code() == 401) {
                _state.value.copy(sessionExpired = true)
            } else {
                _state.value.copy(error = e.toUserMessage())
            }
        } catch (e: Exception) {
            _state.value = _state.value.copy(error = e.toUserMessage())
        }
    }

    // The screen tells us whether the location permission was granted.
    fun setLocationGranted(granted: Boolean) {
        _state.value = _state.value.copy(locationGranted = granted)
        updateGps()
    }

    // Decides what GPS should be doing right now, and starts or stops it only when that changes:
    //   on a ride              -> send positions to the rider over the WebSocket
    //   online, no ride        -> send positions to the server every few seconds
    //   offline or no permission -> GPS off
    private fun updateGps() {
        val s = _state.value
        val ride = s.ride

        val key: String? = when {
            polling == null || !s.locationGranted -> null
            ride != null && ride.status in DRIVER_ACTIVE_STATUSES -> "ride:${ride.id}"
            s.profile?.available == true -> "online"
            else -> null
        }
        if (key == gpsKey) return

        gpsJob?.cancel()
        gpsKey = key
        _state.value = s.copy(
            gpsMode = when {
                key == null -> null
                key.startsWith("ride:") -> "ride"
                else -> "online"
            }
        )
        if (key == null) return

        val rideId: Long? = if (key.startsWith("ride:")) key.removePrefix("ride:").toLong() else null

        gpsJob = viewModelScope.launch {
            while (true) {
                try {
                    val token = app.tokenStore.token() ?: return@launch
                    if (rideId != null) {
                        app.locationSocket.sendLocations(rideId, token, app.gps.updates(2_000))
                    } else {
                        shareWhileOnline()
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    // the connection or GPS failed: wait, then try again
                }
                delay(3000)
            }
        }
    }

    private suspend fun shareWhileOnline() {
        app.gps.updates(8_000).collect { location ->
            try {
                app.api.updateLocation(location)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                // try again with the next fix
            }
        }
    }

    // Runs one driver action, then refreshes straight away so the screen updates at once.
    private fun action(block: suspend () -> Unit) {
        viewModelScope.launch {
            _state.value = _state.value.copy(busy = true, message = null, info = null)
            try {
                block()
                _state.value = _state.value.copy(busy = false)
                refresh()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.value = _state.value.copy(busy = false, message = e.toUserMessage())
            }
        }
    }

    fun setOnline(online: Boolean) = action {
        val response = app.api.setAvailability(online)
        if (!response.isSuccessful) throw HttpException(response)
    }

    fun shareLocation(place: Place?) {
        if (place == null) {
            _state.value = _state.value.copy(message = "Choose a place from the suggestions")
            return
        }
        action {
            val response = app.api.updateLocation(LocationUpdate(place.lat, place.lng))
            if (!response.isSuccessful) throw HttpException(response)
            _state.value = _state.value.copy(info = "Location shared: ${place.label}")
        }
    }

    fun advance(target: String, otp: String) {
        val ride = _state.value.ride ?: return
        if (_state.value.busy) return
        if (target == "IN_PROGRESS") {
            if (ride.status != "DRIVER_ARRIVED" || !validOtp(otp)) return
            action { app.api.startRide(ride.id, StartRideRequest(otp)) }
        } else {
            action { app.api.updateStatus(ride.id, target) }
        }
    }

    fun dismissFinished() {
        _state.value = _state.value.copy(finishedRide = null, message = null)
    }

    suspend fun searchPlaces(query: String): List<Place> {
        val response = app.places.search(query.trim(), 5, DRIVER_BIAS_LAT, DRIVER_BIAS_LNG)
        return response.features.orEmpty().mapNotNull { it.toPlace() }
    }
}

private val DRIVER_ACTIVE_STATUSES = setOf("ACCEPTED", "DRIVER_ARRIVED", "IN_PROGRESS")

private const val DRIVER_BIAS_LAT = 28.6139
private const val DRIVER_BIAS_LNG = 77.2090