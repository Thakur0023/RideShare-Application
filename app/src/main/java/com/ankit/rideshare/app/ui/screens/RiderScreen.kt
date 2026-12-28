package com.ankit.rideshare.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ankit.rideshare.app.data.Place
import com.ankit.rideshare.app.data.Ride

private fun statusText(status: String) = when (status) {
    "ACCEPTED" -> "Driver assigned"
    "DRIVER_ARRIVED" -> "Your driver has arrived"
    "IN_PROGRESS" -> "Ride in progress"
    "COMPLETED" -> "Ride completed"
    "CANCELLED" -> "Ride cancelled"
    else -> status
}

private fun money(value: Double?) = if (value == null) "-" else "Rs. " + "%.2f".format(value)

@Composable
fun RiderScreen(
    onLogout: () -> Unit,
    viewModel: RiderViewModel = viewModel()
) {
    val state by viewModel.state.collectAsState()
    androidx.lifecycle.compose.LifecycleStartEffect(viewModel) {
        viewModel.setVisible(true)
        onStopOrDispose { viewModel.setVisible(false) }
    }
    val ride = state.ride
    val finished = state.finishedRide

    LaunchedEffect(state.sessionExpired) {
        if (state.sessionExpired) onLogout()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 24.dp, vertical = 16.dp)
    ) {
        // fixed header
        TripHeader("Rider", onLogout)
        Spacer(Modifier.height(8.dp))

        // fixed map, outside the scrolling area, shown only during a ride
        if (ride != null) {
            key(ride.id) {
                RideMap(
                    pickupLat = ride.pickupLat,
                    pickupLng = ride.pickupLng,
                    dropLat = ride.dropLat,
                    dropLng = ride.dropLng,
                    driverLat = state.driverLocation?.lat,
                    driverLng = state.driverLocation?.lng,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height((androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp * 0.28f).dp.coerceAtMost(240.dp))
                        .then(Modifier.clip(androidx.compose.foundation.shape.RoundedCornerShape(20.dp)))
                )
            }
            Spacer(Modifier.height(4.dp))
            Text(
                if (state.driverLocation == null) {
                    "Waiting for the driver's location..."
                } else {
                    "Driver location is live"
                },
                style = MaterialTheme.typography.bodySmall
            )
            Spacer(Modifier.height(12.dp))
        }

        // scrolling area: takes all the remaining height
        Column(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
        ) {
            state.error?.let {
                Text(it, color = MaterialTheme.colorScheme.error)
                Spacer(Modifier.height(12.dp))
            }

            when {
                ride != null -> ActiveRideCard(
                    ride = ride,
                    busy = state.busy,
                    message = state.message,
                    onCancel = viewModel::cancelRide
                )
                finished != null -> FinishedRideCard(
                    ride = finished,
                    onDone = viewModel::dismissFinished
                )
                else -> RequestForm(
                    busy = state.busy,
                    message = state.message,
                    onSearch = viewModel::searchPlaces,
                    estimate = viewModel::estimate,
                    onRequest = viewModel::requestRide
                )
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}

@Composable
private fun RequestForm(
    busy: Boolean,
    message: String?,
    onSearch: suspend (String) -> List<Place>,
    estimate: suspend (Place, Place) -> com.ankit.rideshare.app.data.FareEstimate,
    onRequest: (Place?, Place?) -> Unit
) {
    var pickup by remember { mutableStateOf<Place?>(null) }
    var drop by remember { mutableStateOf<Place?>(null) }

    RouteBanner("Where to?", "Choose a pickup and destination.")
    Spacer(Modifier.height(16.dp))
    Text("Select a suggestion or enter latitude, longitude.", style = MaterialTheme.typography.bodySmall)
    Spacer(Modifier.height(12.dp))

    PlaceSearchField(
        label = "Pickup location",
        onSearch = onSearch,
        onPlaceSelected = { pickup = it }
    )
    Spacer(Modifier.height(12.dp))

    PlaceSearchField(
        label = "Destination",
        onSearch = onSearch,
        onPlaceSelected = { drop = it }
    )
    Spacer(Modifier.height(16.dp))

    val from = pickup
    val to = drop
    val same = from != null && to != null && from.lat == to.lat && from.lng == to.lng
    if (same) {
        Text("Choose a different destination.", color = MaterialTheme.colorScheme.error)
    } else if (from != null && to != null) {
        var quote by remember(from, to) { mutableStateOf("Getting fare estimate...") }
        LaunchedEffect(from, to) {
            quote = try {
                val fare = estimate(from, to)
                "Estimated fare  " + money(fare.total) + "   \u00B7   %.1f km".format(fare.distanceKm)
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (e: Exception) {
                "Estimate unavailable. You can still request a ride."
            }
        }
        Card(Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                Text(quote, style = MaterialTheme.typography.titleMedium)
                Text("Based on straight-line distance and nearby driver availability.", style = MaterialTheme.typography.bodySmall)
            }
        }
        Spacer(Modifier.height(16.dp))
    }
    message?.let {
        Text(it, color = MaterialTheme.colorScheme.error)
        Spacer(Modifier.height(12.dp))
    }

    Button(
        onClick = { onRequest(pickup, drop) },
        enabled = !busy && !same && pickup != null && drop != null,
        modifier = Modifier.fillMaxWidth().height(54.dp)
    ) {
        if (busy) {
            CircularProgressIndicator(modifier = Modifier.size(20.dp), strokeWidth = 2.dp)
        } else {
            Text("Request ride")
        }
    }
}

@Composable
private fun ActiveRideCard(
    ride: Ride,
    busy: Boolean,
    message: String?,
    onCancel: () -> Unit
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Text(statusText(ride.status), style = MaterialTheme.typography.headlineSmall)
            Spacer(Modifier.height(8.dp))
            Text("Driver: ${ride.driverName ?: "-"}")
            if (ride.status == "ACCEPTED" || ride.status == "DRIVER_ARRIVED") {
                ride.startOtp?.takeIf(::validOtp)?.let { code ->
                    Spacer(Modifier.height(12.dp))
                    RideStartCode(code)
                }
            }
            Spacer(Modifier.height(8.dp))
            Text("Rider: ${ride.riderName ?: "-"}")
            Spacer(Modifier.height(8.dp))
            Text("From: ${ride.pickupName ?: "-"}")
            Text("To: ${ride.dropName ?: "-"}")
            Spacer(Modifier.height(8.dp))
            Text("Estimated fare: ${money(ride.estimatedFare)}")
        }
    }
    Spacer(Modifier.height(16.dp))

    message?.let {
        Text(it, color = MaterialTheme.colorScheme.error)
        Spacer(Modifier.height(12.dp))
    }

    CancelRideButton(busy, onCancel)
}

@Composable
private fun FinishedRideCard(ride: Ride, onDone: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Text(statusText(ride.status), style = MaterialTheme.typography.headlineSmall)
            Spacer(Modifier.height(8.dp))
            Text("Rider: ${ride.riderName ?: "-"}")
            Text("Driver: ${ride.driverName ?: "-"}")
            Spacer(Modifier.height(8.dp))
            Text("From: ${ride.pickupName ?: "-"}")
            Text("To: ${ride.dropName ?: "-"}")
            if (ride.status == "COMPLETED") {
                Spacer(Modifier.height(8.dp))
                Text("Fare: ${money(ride.finalFare ?: ride.estimatedFare)}")
            }
        }
    }
    Spacer(Modifier.height(16.dp))
    Button(onClick = onDone, modifier = Modifier.fillMaxWidth()) {
        Text("Book another ride")
    }
}