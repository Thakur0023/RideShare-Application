package com.ankit.rideshare.app.ui.screens

import android.os.SystemClock
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.delay

internal fun validOtp(value: String) = value.length == 6 && value.all { it in '0'..'9' }

internal fun secondsLeft(deadline: Long, now: Long): Long =
    ((deadline - now).coerceAtLeast(0) + 999) / 1000

@Composable
internal fun OtpField(label: String, code: String, enabled: Boolean, onChange: (String) -> Unit) {
    OutlinedTextField(
        value = code,
        onValueChange = { text ->
            val digits = text.filter { it in '0'..'9' }
            if (digits.length <= 6) onChange(digits)
        },
        label = { Text(label) },
        enabled = enabled,
        singleLine = true,
        textStyle = MaterialTheme.typography.titleLarge.copy(letterSpacing = 4.sp),
        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
        modifier = Modifier.fillMaxWidth()
    )
}

@Composable
internal fun RideStartCode(code: String) {
    Surface(
        shape = MaterialTheme.shapes.medium,
        color = MaterialTheme.colorScheme.primaryContainer,
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(Modifier.padding(16.dp)) {
            Text("Your ride start OTP", style = MaterialTheme.typography.labelLarge)
            Text(code, style = MaterialTheme.typography.headlineLarge,
                fontWeight = FontWeight.Bold, letterSpacing = 5.sp)
            Text("Share only this code with your driver when you are ready to leave.",
                style = MaterialTheme.typography.bodySmall)
        }
    }
}

@Composable
internal fun LoginCodeScreen(
    challenge: OtpChallenge,
    state: AuthUiState,
    viewModel: AuthViewModel,
    onSuccess: (String) -> Unit,
    onBack: () -> Unit
) {
    BackHandler { if (!state.loading) onBack() }
    var code by remember(challenge) { mutableStateOf("") }
    var remaining by remember(challenge) {
        mutableLongStateOf(secondsLeft(challenge.resendAtMs, SystemClock.elapsedRealtime()))
    }
    LaunchedEffect(challenge) {
        while (remaining > 0) {
            delay(500)
            remaining = secondsLeft(challenge.resendAtMs, SystemClock.elapsedRealtime())
        }
    }
    Column(
        Modifier.fillMaxSize().imePadding().verticalScroll(rememberScrollState()).padding(24.dp),
        verticalArrangement = Arrangement.Center
    ) {
        RouteBanner("Verify phone", "Enter the six-digit code sent by SMS.")
        Spacer(Modifier.height(24.dp))
        Text("Sent to ${challenge.maskedPhone}", style = MaterialTheme.typography.titleMedium)
        Spacer(Modifier.height(12.dp))
        OtpField("Login OTP", code, !state.loading) { code = it }
        Text("Keep your login OTP private, even during a ride.",
            style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(vertical = 12.dp))
        state.error?.let {
            Text(it, color = MaterialTheme.colorScheme.error)
            Spacer(Modifier.height(12.dp))
        }
        Button(
            enabled = !state.loading && validOtp(code),
            modifier = Modifier.fillMaxWidth().height(54.dp),
            onClick = { viewModel.verify(code, onSuccess) }
        ) { Text(if (state.loading) "Please wait..." else "Verify and log in") }
        TextButton(
            enabled = !state.loading && remaining == 0L,
            onClick = { viewModel.resend(onSuccess) },
            modifier = Modifier.fillMaxWidth()
        ) {
            val clock = "${remaining / 60}:${(remaining % 60).toString().padStart(2, '0')}"
            Text(if (remaining > 0) "Resend in $clock" else "Resend OTP")
        }
        TextButton(enabled = !state.loading, onClick = onBack, modifier = Modifier.fillMaxWidth()) {
            Text("Back to log in")
        }
    }
}
