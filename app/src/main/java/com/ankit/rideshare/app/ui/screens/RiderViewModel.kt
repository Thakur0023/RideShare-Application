package com.ankit.rideshare.app.ui.screens

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.ankit.rideshare.app.RideShareApp
import com.ankit.rideshare.app.data.LocationUpdate
import com.ankit.rideshare.app.data.Place
import com.ankit.rideshare.app.data.Ride
import com.ankit.rideshare.app.data.RideRequest
import com.ankit.rideshare.app.data.toPlace
import com.ankit.rideshare.app.data.toUserMessage
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class RiderUiState(
    val ride: Ride? = null,
    val finishedRide: Ride? = null,
    val driverLocation: LocationUpdate? = null,
    val busy: Boolean = false,
    val message: String? = null,
    val error: String? = null,
    val sessionExpired: Boolean = false
)

class RiderViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as RideShareApp

    private val _state = MutableStateFlow(RiderUiState())
    val state: StateFlow<RiderUiState> = _state.asStateFlow()

    private var trackingJob: Job? = null
    private var trackedRideId: Long? = null

    private var polling: Job? = null

    fun setVisible(visible: Boolean) {
        polling?.cancel()
        polling = null
        if (!visible) {
            updateTracking(null)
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
            val current = _state.value
            val currentRide = current.ride

            _state.value = when {
                active != null ->
                    current.copy(ride = active, finishedRide = null, error = null)
                currentRide != null -> {
                    // the ride just ended, so fetch its final state
                    val last = app.api.getRide(currentRide.id)
                    if (last.status !in setOf("CANCELLED", "COMPLETED")) return
                    _state.value.copy(ride = null, finishedRide = last, error = null)
                }
                else -> current.copy(error = null)
            }
            updateTracking(_state.value.ride)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            _state.value = _state.value.copy(error = e.toUserMessage())
        }
    }

    // Opens the live location connection while a ride is active, and closes it when the ride ends.
    private fun updateTracking(ride: Ride?) {
        val wantedId = if (polling != null && ride != null && ride.status in TRACKED_STATUSES) ride.id else null
        if (wantedId == trackedRideId) return

        trackingJob?.cancel()
        trackedRideId = wantedId
        _state.value = _state.value.copy(driverLocation = null)
        if (wantedId == null) return

        trackingJob = viewModelScope.launch {
            while (true) {
                try {
                    val token = app.tokenStore.token() ?: return@launch
                    app.locationSocket.locations(wantedId, token).collect { location ->
                        _state.value = _state.value.copy(driverLocation = location)
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    // the connection failed or dropped: wait, then try again
                }
                delay(3000)
            }
        }
    }

    suspend fun searchPlaces(query: String): List<Place> {
        val response = app.places.search(query.trim(), 5, BIAS_LAT, BIAS_LNG)
        return response.features.orEmpty().mapNotNull { it.toPlace() }
    }

    suspend fun estimate(pickup: Place, drop: Place) = app.api.estimate(
        RideRequest(pickup.lat, pickup.lng, drop.lat, drop.lng, pickup.label, drop.label)
    )

    fun requestRide(pickup: Place?, drop: Place?) {
        if (pickup == null || drop == null) {
            _state.value = _state.value.copy(message = "Choose pickup and drop from the suggestions")
            return
        }
        if (pickup.lat == drop.lat && pickup.lng == drop.lng) {
            _state.value = _state.value.copy(message = "Pickup and drop are the same place")
            return
        }

        viewModelScope.launch {
            _state.value = _state.value.copy(busy = true, message = null)
            try {
                val ride = app.api.requestRide(
                    RideRequest(pickup.lat, pickup.lng, drop.lat, drop.lng, pickup.label, drop.label)
                )
                _state.value = if (ride.status == "NO_DRIVER_FOUND") {
                    _state.value.copy(busy = false, message = "No driver found nearby. Try again in a moment.")
                } else {
                    _state.value.copy(busy = false, ride = ride, finishedRide = null)
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.value = _state.value.copy(busy = false, message = e.toUserMessage())
            }
        }
    }

    fun cancelRide() {
        val ride = _state.value.ride ?: return
        viewModelScope.launch {
            _state.value = _state.value.copy(busy = true, message = null)
            try {
                app.api.updateStatus(ride.id, "CANCELLED")
                _state.value = _state.value.copy(busy = false)
                refresh()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.value = _state.value.copy(busy = false, message = e.toUserMessage())
            }
        }
    }

    fun dismissFinished() {
        _state.value = _state.value.copy(finishedRide = null, message = null)
    }
}

private val TRACKED_STATUSES = setOf("ACCEPTED", "DRIVER_ARRIVED", "IN_PROGRESS")

// Search results near central Delhi rank first. Real GPS replaces this later.
private const val BIAS_LAT = 28.6139
private const val BIAS_LNG = 77.2090