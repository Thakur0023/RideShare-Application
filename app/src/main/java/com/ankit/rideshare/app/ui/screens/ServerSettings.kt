package com.ankit.rideshare.app.ui.screens

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import com.ankit.rideshare.app.RideShareApp
import com.ankit.rideshare.app.data.ApiClient
import java.io.IOException
import kotlinx.coroutines.launch

@Composable
fun ServerSettings(enabled: Boolean) {
    val app = LocalContext.current.applicationContext as RideShareApp
    var editing by remember { mutableStateOf(false) }
    TextButton(modifier = Modifier.fillMaxWidth(), onClick = { editing = true }, enabled = enabled) {
        Text("Server settings", style = MaterialTheme.typography.labelMedium)
    }
    if (!editing) return

    val scope = rememberCoroutineScope()
    var address by remember { mutableStateOf(app.serverUrl.trimEnd('/')) }
    var saving by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    val url = ApiClient.configuredUrl(address)
    AlertDialog(
        onDismissRequest = { if (!saving) editing = false },
        title = { Text("Connect to RideShare") },
        text = {
            Column(Modifier.verticalScroll(rememberScrollState())) {
                Text("Enter the HTTPS address of your RideShare server. The app will reconnect automatically when you open it.")
                OutlinedTextField(
                    value = address,
                    onValueChange = { address = it; failed = false },
                    modifier = Modifier.fillMaxWidth(),
                    label = { Text("Server address") },
                    singleLine = true,
                    enabled = !saving,
                    isError = url == null || failed,
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri),
                    supportingText = {
                        when {
                            failed -> Text("Unable to save. Try again.")
                            url == null -> Text("Enter an HTTPS address without a path.")
                            url.startsWith("http:") -> Text("Local HTTP connections are unencrypted.")
                        }
                    }
                )
                if (app.defaultServer.isNotBlank()) TextButton(enabled = !saving, onClick = { address = app.defaultServer.trimEnd('/') }) {
                    Text("Restore default")
                }
            }
        },
        confirmButton = {
            Button(enabled = !saving && url != null, onClick = {
                if (url != null) scope.launch {
                    saving = true
                    try {
                        app.changeServer(url)
                        editing = false
                    } catch (_: IOException) {
                        failed = true
                    } finally {
                        saving = false
                    }
                }
            }) { Text("Save") }
        },
        dismissButton = {
            TextButton(enabled = !saving, onClick = { editing = false }) { Text("Cancel") }
        }
    )
}
