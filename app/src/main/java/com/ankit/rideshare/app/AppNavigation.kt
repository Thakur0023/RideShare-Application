package com.ankit.rideshare.app

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import com.ankit.rideshare.app.data.TokenStore
import com.ankit.rideshare.app.ui.screens.HomeScreen
import com.ankit.rideshare.app.ui.screens.LoginScreen
import com.ankit.rideshare.app.ui.screens.RegisterScreen
import com.ankit.rideshare.app.ui.screens.RiderScreen
import kotlinx.coroutines.launch
import com.ankit.rideshare.app.ui.screens.DriverScreen

private fun homeRoute(role: String) = if (role == "DRIVER") "driver" else "rider"

@Composable
fun AppNavigation(tokenStore: TokenStore) {
    val navController: NavHostController = rememberNavController()
    val scope = rememberCoroutineScope()
    var startDestination by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        val role = tokenStore.role()
        startDestination = if (tokenStore.token() != null && role != null) homeRoute(role) else "login"
    }

    val start = startDestination
    if (start == null) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator()
        }
        return
    }

    val goHome: (String) -> Unit = { role ->
        navController.navigate(homeRoute(role)) {
            popUpTo(0) { inclusive = true }
        }
    }

    val logout: () -> Unit = {
        scope.launch {
            tokenStore.clear()
            navController.navigate("login") {
                popUpTo(0) { inclusive = true }
            }
        }
    }

    NavHost(navController = navController, startDestination = start) {
        composable("login") {
            LoginScreen(
                onLoggedIn = goHome,
                onGoRegister = { navController.navigate("register") }
            )
        }
        composable("register") {
            RegisterScreen(
                onRegistered = goHome,
                onBack = { navController.popBackStack() }
            )
        }
        composable("rider") { RiderScreen(onLogout = logout) }
        composable("driver") { DriverScreen(onLogout = logout) }    }
}