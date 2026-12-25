package com.ankit.rideshare.app

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.material3.Surface
import androidx.compose.ui.Modifier
import com.ankit.rideshare.app.ui.theme.RideShareTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val app = application as RideShareApp
        setContent {
            RideShareTheme {
                Surface(modifier = Modifier.fillMaxSize().systemBarsPadding()) {
                    ServerStartup(app)
                }
            }
        }
    }
}