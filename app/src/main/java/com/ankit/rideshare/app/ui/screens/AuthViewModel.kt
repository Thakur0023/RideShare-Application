package com.ankit.rideshare.app.ui.screens

import android.app.Application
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

data class AuthUiState(
    val loading: Boolean = false,
    val error: String? = null
)

class AuthViewModel(application: Application) : AndroidViewModel(application) {

    private val app = application as RideShareApp

    private val _state = MutableStateFlow(AuthUiState())
    val state: StateFlow<AuthUiState> = _state.asStateFlow()

    private suspend fun loginAndSave(phone: String, password: String): String {
        val response = app.api.login(LoginRequest(phone.trim(), password))
        app.tokenStore.save(response.token, response.user.role, response.user.id)
        return response.user.role
    }

    fun login(phone: String, password: String, onSuccess: (String) -> Unit) {
        if (phone.isBlank() || password.isBlank()) {
            _state.value = AuthUiState(error = "Enter your phone and password")
            return
        }
        viewModelScope.launch {
            _state.value = AuthUiState(loading = true)
            try {
                val role = loginAndSave(phone, password)
                _state.value = AuthUiState()
                onSuccess(role)
            } catch (e: Exception) {
                _state.value = AuthUiState(error = e.toUserMessage())
            }
        }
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
        viewModelScope.launch {
            _state.value = AuthUiState(loading = true)
            try {
                app.api.register(
                    RegisterRequest(
                        name = name.trim(),
                        phone = phone.trim(),
                        password = password,
                        role = role,
                        vehicleType = if (role == "DRIVER") vehicleType.trim() else null
                    )
                )
                val savedRole = loginAndSave(phone, password)
                _state.value = AuthUiState()
                onSuccess(savedRole)
            } catch (e: Exception) {
                _state.value = AuthUiState(error = e.toUserMessage())
            }
        }
    }
}