package com.ankit.rideshare.app.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Switch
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
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.ankit.rideshare.app.data.DriverStatus
import com.ankit.rideshare.app.data.FareDetails
import com.ankit.rideshare.app.data.Place
import com.ankit.rideshare.app.data.Ride
import kotlin.math.round
import android.Manifest
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat

private fun driverStatusText(status: String) = when (status) {
    "ACCEPTED" -> "Go to the pickup point"
    "DRIVER_ARRIVED" -> "Waiting for the rider"
    "IN_PROGRESS" -> "Ride in progress"
    "COMPLETED" -> "Ride completed"
    "CANCELLED" -> "Ride cancelled"
    else -> status
}
private fun rupees(value: Double?) = if (value == null) "-" else "Rs. " + "%.2f".format(value)

@Composable
fun DriverScreen(
    onLogout: () -> Unit,
    viewModel: DriverViewModel = viewModel()
) {
    val state by viewModel.state.collectAsState()
    androidx.lifecycle.compose.LifecycleStartEffect(viewModel) {
        viewModel.setVisible(true)
        onStopOrDispose { viewModel.setVisible(false) }
    }
    val profile = state.profile
    val ride = state.ride
    val finished = state.finishedRide
    val context = LocalContext.current
    val permissions = arrayOf(
        Manifest.permission.ACCESS_FINE_LOCATION,
        Manifest.permission.ACCESS_COARSE_LOCATION
    )

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { results ->
        viewModel.setLocationGranted(results.values.any { it })
    }

    LaunchedEffect(Unit) {
        val granted = permissions.any {
            ContextCompat.checkSelfPermission(context, it) == PackageManager.PERMISSION_GRANTED
        }
        viewModel.setLocationGranted(granted)
        if (!granted) permissionLauncher.launch(permissions)
    }

    LaunchedEffect(state.sessionExpired) {
        if (state.sessionExpired) onLogout()
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .imePadding()
            .padding(horizontal = 24.dp, vertical = 16.dp)
    ) {
        TripHeader("Driver", onLogout)
        Spacer(Modifier.height(8.dp))

        if (ride != null) {
            key(ride.id) {
                RideMap(
                    pickupLat = ride.pickupLat,
                    pickupLng = ride.pickupLng,
                    dropLat = ride.dropLat,
                    dropLng = ride.dropLng,
                    driverLat = profile?.lat,
                    driverLng = profile?.lng,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height((androidx.compose.ui.platform.LocalConfiguration.current.screenHeightDp * 0.28f).dp.coerceAtMost(240.dp))
                        .then(Modifier.clip(androidx.compose.foundation.shape.RoundedCornerShape(20.dp)))
                )
            }
            Spacer(Modifier.height(12.dp))
        }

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

            if (profile == null) {
                if (state.error == null) CircularProgressIndicator()
                return@Column
            }

            if (ride == null && finished == null) {
                RouteBanner(if (profile.available) "On duty" else "Off duty",
                    if (profile.available) "Keep the app open to receive rides." else "Go online to receive nearby rides.")
                Spacer(Modifier.height(12.dp))
            }
            state.message?.takeIf { ride == null }?.let { Text(it, color = MaterialTheme.colorScheme.error) }
            if (ride == null) {
                ProfileCard(
                    profile = profile,
                    onRide = ride != null,
                    busy = state.busy,
                    onOnlineChange = viewModel::setOnline
                )
                Spacer(Modifier.height(8.dp))

                GpsStatus(
                    granted = state.locationGranted,
                    mode = state.gpsMode,
                    onAllow = { permissionLauncher.launch(permissions) }
                )
                Spacer(Modifier.height(16.dp))
            } else if (!state.locationGranted) {
                GpsStatus(false, null) { permissionLauncher.launch(permissions) }
            }

            state.info?.let {
                Text(it, color = MaterialTheme.colorScheme.primary)
                Spacer(Modifier.height(12.dp))
            }

            when {
                ride != null -> DriverRideCard(
                    ride = ride,
                    busy = state.busy,
                    message = state.message,
                    onAdvance = viewModel::advance
                )
                finished != null -> DriverFinishedCard(
                    ride = finished,
                    onDone = viewModel::dismissFinished
                )
                !state.locationGranted -> ShareLocationSection(
                    busy = state.busy,
                    message = null,
                    onSearch = viewModel::searchPlaces,
                    onShare = viewModel::shareLocation
                )
            }
            Spacer(Modifier.height(16.dp))
        }
    }
}
@Composable
private fun GpsStatus(granted: Boolean, mode: String?, onAllow: () -> Unit) {
    if (!granted) {
        Card(modifier = Modifier.fillMaxWidth()) {
            Column(Modifier.padding(16.dp)) {
                Text("Location permission is off, so the app can't share your GPS position.")
                Spacer(Modifier.height(8.dp))
                Button(onClick = onAllow) { Text("Allow location") }
            }
        }
    } else {
        Text(
            when (mode) {
                "ride" -> "GPS: sending your live position to the rider"
                "online" -> "GPS: sharing your position while you are online"
                else -> "GPS: starts when you go online"
            },
            style = MaterialTheme.typography.bodySmall
        )
    }
}
@Composable
private fun ProfileCard(
    profile: DriverStatus,
    onRide: Boolean,
    busy: Boolean,
    onOnlineChange: (Boolean) -> Unit
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(Modifier.weight(1f)) {
                    Text(profile.name ?: "Driver", style = MaterialTheme.typography.titleLarge)
                    Text("Vehicle: ${profile.vehicleType ?: "-"}")
                }
                Column(horizontalAlignment = Alignment.End) {
                    Text(
                        when {
                            onRide -> "On a ride"
                            profile.available -> "Online"
                            else -> "Offline"
                        }
                    )
                    Switch(
                        checked = profile.available,
                        onCheckedChange = onOnlineChange,
                        enabled = !busy && !onRide
                    )
                }
            }
            Spacer(Modifier.height(8.dp))

            val lat = profile.lat
            val lng = profile.lng
            Text(
                if (lat != null && lng != null) {
                    "Location: ${"%.4f".format(lat)}, ${"%.4f".format(lng)}"
                } else {
                    "Go online and share your location to receive rides."
                }
            )
        }
    }
}

@Composable
private fun ShareLocationSection(
    busy: Boolean,
    message: String?,
    onSearch: suspend (String) -> List<Place>,
    onShare: (Place?) -> Unit
) {
    var place by remember { mutableStateOf<Place?>(null) }

    Text("Update your location", style = MaterialTheme.typography.titleMedium)
    Text(
        "Search for a place or enter latitude, longitude. Riders within about 5 km of it can be matched to you.",
        style = MaterialTheme.typography.bodySmall
    )
    Spacer(Modifier.height(8.dp))

    PlaceSearchField(
        label = "Your location",
        onSearch = onSearch,
        onPlaceSelected = { place = it }
    )
    Spacer(Modifier.height(12.dp))

    message?.let {
        Text(it, color = MaterialTheme.colorScheme.error)
        Spacer(Modifier.height(12.dp))
    }

    Button(
        onClick = { onShare(place) },
        enabled = !busy && place != null,
        modifier = Modifier.fillMaxWidth()
    ) {
        Text("Share this location")
    }
}

@Composable
private fun DriverRideCard(
    ride: Ride,
    busy: Boolean,
    message: String?,
    onAdvance: (String, String) -> Unit
) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Text(driverStatusText(ride.status), style = MaterialTheme.typography.headlineSmall)
            Spacer(Modifier.height(8.dp))
            Text("Rider: ${ride.riderName ?: "-"}")
            Text("Driver: ${ride.driverName ?: "-"}")
            Spacer(Modifier.height(8.dp))
            Text("Pickup: ${ride.pickupName ?: "-"}")
            Text("Drop: ${ride.dropName ?: "-"}")
        }
    }
    Spacer(Modifier.height(12.dp))

    message?.let {
        Text(it, color = MaterialTheme.colorScheme.error)
        Spacer(Modifier.height(12.dp))
    }

    val needsCode = ride.status == "DRIVER_ARRIVED"
    var otp by remember(ride.id, ride.status) { mutableStateOf("") }
    if (needsCode) {
        Text("Ask the rider for the start OTP shown on their ride screen.",
            style = MaterialTheme.typography.bodyMedium)
        OtpField("Ride start OTP", otp, !busy) { otp = it }
        Spacer(Modifier.height(12.dp))
    }
    val next = when (ride.status) {
        "ACCEPTED" -> "DRIVER_ARRIVED" to "I've arrived"
        "DRIVER_ARRIVED" -> "IN_PROGRESS" to "Start ride"
        "IN_PROGRESS" -> "COMPLETED" to "Complete ride"
        else -> null
    }
    if (next != null) {
        Button(
            onClick = { onAdvance(next.first, otp) },
            enabled = !busy && (!needsCode || validOtp(otp)),
            modifier = Modifier.fillMaxWidth()
        ) {
            Text(next.second)
        }
        Spacer(Modifier.height(8.dp))
    }

    CancelRideButton(busy) { onAdvance("CANCELLED", "") }
    Spacer(Modifier.height(12.dp))
    val fare = ride.fare
    if (fare != null) {
        FareBreakdownCard(fare)
    } else {
        Text("Fare: ${rupees(ride.estimatedFare)}")
    }
    Spacer(Modifier.height(16.dp))
}
@Composable
private fun DriverFinishedCard(ride: Ride, onDone: () -> Unit) {
    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Text(driverStatusText(ride.status), style = MaterialTheme.typography.headlineSmall)
            Spacer(Modifier.height(8.dp))
            Text("Rider: ${ride.riderName ?: "-"}")
            Text("Driver: ${ride.driverName ?: "-"}")
            Spacer(Modifier.height(8.dp))
            Text("Pickup: ${ride.pickupName ?: "-"}")
            Text("Drop: ${ride.dropName ?: "-"}")
        }
    }
    Spacer(Modifier.height(12.dp))

    val fare = ride.fare
    if (ride.status == "COMPLETED" && fare != null) {
        FareBreakdownCard(fare)
        Spacer(Modifier.height(12.dp))
    }

    Button(onClick = onDone, modifier = Modifier.fillMaxWidth()) {
        Text("Done")
    }
}

@Composable
private fun FareBreakdownCard(fare: FareDetails) {
    // distanceCharge already includes surge, so split it into two readable lines
    val distancePart = round(fare.distanceKm * fare.perKmRate * 100.0) / 100.0
    val surgePart = fare.distanceCharge - distancePart

    Card(modifier = Modifier.fillMaxWidth()) {
        Column(Modifier.padding(16.dp)) {
            Text("Fare breakdown", style = MaterialTheme.typography.titleMedium)
            Spacer(Modifier.height(8.dp))

            FareRow("Base fare", rupees(fare.baseFare))
            FareRow(
                "Distance (${"%.2f".format(fare.distanceKm)} km x ${rupees(fare.perKmRate)})",
                rupees(distancePart)
            )
            if (fare.surgeMultiplier > 1.0) {
                FareRow("Surge (${"%.1f".format(fare.surgeMultiplier)}x)", rupees(surgePart))
            }

            HorizontalDivider(Modifier.padding(vertical = 8.dp))
            FareRow("Total fare", rupees(fare.total), bold = true)
        }
    }
}
@Composable
private fun FareRow(label: String, amount: String, bold: Boolean = false) {
    val weight = if (bold) FontWeight.Bold else FontWeight.Normal
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, fontWeight = weight, modifier = Modifier.weight(1f))
        Text(amount, fontWeight = weight)
    }
}