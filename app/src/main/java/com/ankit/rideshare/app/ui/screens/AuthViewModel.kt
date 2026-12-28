package com.ankit.rideshare.app.ui.screens

import android.app.Application
import android.os.SystemClock
import kotlinx.coroutines.CancellationException
import com.ankit.rideshare.app.data.VerifyLoginRequest
import com.ankit.rideshare.app.data.LoginResponse
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.ankit.rideshare.app.RideShareApp
import com.ankit.rideshare.app.data.LoginRequest
import com.ankit.rideshare.app.data.RegisterRequest
import com.ankit.rideshare.app.data.toUserMessage
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch

data class OtpChallenge(
    val id: String,
    val maskedPhone: String,
    val resendAtMs: Long
)

data class AuthUiState(
    val challenge: OtpChallenge? = null,
    val loading: Boolean = false,
    val error: String? = null
)

class AuthViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as RideShareApp

    private val _state = MutableStateFlow(AuthUiState())
    val state: StateFlow<AuthUiState> = _state.asStateFlow()

    // Keep credentials in memory only while waiting for the challenge to finish.
    private var pendingLogin: LoginRequest? = null

    private suspend fun complete(result: LoginResponse, onSuccess: (String) -> Unit) {
        val token = result.token
        val user = result.user
        check(!token.isNullOrBlank() && user != null && result.challengeId == null) {
            "Sign-in could not be verified. Try again."
        }
        app.tokenStore.save(token, user.role, user.id)
        pendingLogin = null
        _state.value = AuthUiState()
        onSuccess(user.role)
    }

    private suspend fun beginLogin(request: LoginRequest, onSuccess: (String) -> Unit) {
        val result = app.api.login(request)
        val challengeId = result.challengeId
        if (challengeId == null) {
            check(!request.sms && _state.value.challenge == null) {
                "SMS verification is unavailable on this server."
            }
            complete(result, onSuccess)
            return
        }
        check(challengeId.isNotBlank()) { "Unable to send a code. Try again." }
        pendingLogin = request
        val seconds = result.retryAfterSeconds?.coerceAtLeast(0) ?: 300
        _state.value = AuthUiState(challenge = OtpChallenge(
            challengeId, result.maskedPhone ?: "your phone",
            SystemClock.elapsedRealtime() + seconds * 1000L
        ))
    }

    private fun submit(action: suspend () -> Unit) {
        if (_state.value.loading) return
        _state.value = _state.value.copy(loading = true, error = null)
        viewModelScope.launch {
            try {
                action()
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.value = _state.value.copy(loading = false, error = e.toUserMessage())
            }
        }
    }

    fun verify(code: String, onSuccess: (String) -> Unit) {
        val challenge = _state.value.challenge ?: return
        if (!validOtp(code)) return
        submit { complete(app.api.verify(VerifyLoginRequest(challenge.id, code)), onSuccess) }
    }

    fun resend(onSuccess: (String) -> Unit) {
        val challenge = _state.value.challenge ?: return
        val request = pendingLogin ?: return
        if (SystemClock.elapsedRealtime() < challenge.resendAtMs) return
        submit { beginLogin(request, onSuccess) }
    }

    fun cancelChallenge() {
        if (_state.value.loading) return
        pendingLogin = null
        _state.value = AuthUiState()
    }

    fun login(phone: String, password: String, sms: Boolean, onSuccess: (String) -> Unit) {
        if (phone.isBlank() || password.isBlank()) {
            _state.value = AuthUiState(error = "Enter your phone and password")
            return
        }
        submit { beginLogin(LoginRequest(phone.trim(), password, sms), onSuccess) }
    }

    fun register(
        name: String,
        phone: String,
        password: String,
        role: String,
        vehicleType: String,
        onSuccess: (String) -> Unit
    ) {
        if (name.isBlank() || phone.isBlank() || password.isBlank()) {
            _state.value = AuthUiState(error = "Fill in all the fields")
            return
        }
        if (password.length < 6 || password.toByteArray().size > 72) {
            _state.value = AuthUiState(error = "Use at least 6 characters and at most 72 bytes for your password")
            return
        }
        if (role == "DRIVER" && vehicleType.isBlank()) {
            _state.value = AuthUiState(error = "Enter your vehicle type")
            return
        }
        submit {
            app.api.register(
                RegisterRequest(
                    name = name.trim(),
                    phone = phone.trim(),
                    password = password,
                    role = role,
                    vehicleType = if (role == "DRIVER") vehicleType.trim() else null
                )
            )
            try {
                beginLogin(LoginRequest(phone.trim(), password), onSuccess)
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                _state.value = AuthUiState(error = "Account created. Return to log in. " + e.toUserMessage())
            }
        }
    }
}
