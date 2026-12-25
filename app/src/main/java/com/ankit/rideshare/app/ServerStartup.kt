package com.ankit.rideshare.app

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.repeatOnLifecycle
import com.ankit.rideshare.app.ui.screens.RouteBanner
import com.ankit.rideshare.app.ui.screens.ServerSettings
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay
import kotlinx.coroutines.withTimeoutOrNull

// Only the read-only readiness request is retried, never a booking or registration.
internal suspend fun awaitBackend(check: suspend () -> Boolean): Boolean =
    withTimeoutOrNull(90_000L) {
        var wait = 1000L
        var available = false
        while (!available) {
            try {
                available = check()
            } catch (cancelled: CancellationException) {
                throw cancelled
            } catch (_: Exception) {
                // The platform may still be provisioning the web process.
            }
            if (!available) delay(wait)
            wait = (wait * 2).coerceAtMost(8000L)
        }
        available
    } ?: false

@Composable
fun ServerStartup(app: RideShareApp) {
    val url = app.serverUrl
    val lifecycle = LocalLifecycleOwner.current.lifecycle
    var ready by remember(url) { mutableStateOf(false) }
    var failed by remember(url) { mutableStateOf(false) }
    var attempt by remember(url) { mutableIntStateOf(0) }

    LaunchedEffect(url, lifecycle, attempt) {
        if (url.isBlank()) return@LaunchedEffect
        lifecycle.repeatOnLifecycle(Lifecycle.State.STARTED) {
            failed = false
            val api = app.api
            val up = awaitBackend { api.health().body()?.status == "UP" }
            if (up) ready = true else failed = true
        }
    }

    if (ready) {
        key(url) { AppNavigation(app.tokenStore) }
        return
    }
    Column(
        Modifier.fillMaxSize().padding(24.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        RouteBanner("RideShare", when {
            url.isBlank() -> "Add your server address to get started."
            failed -> "Unable to connect. Check your internet or server address."
            else -> "Connecting to your ride service..."
        })
        Spacer(Modifier.height(24.dp))
        if (failed) {
            Button(onClick = { attempt++ }) { Text("Try again") }
        } else if (url.isNotBlank()) {
            CircularProgressIndicator()
            Spacer(Modifier.height(12.dp))
            Text("Starting the server may take a minute.")
        }
        ServerSettings(enabled = true)
    }
}
