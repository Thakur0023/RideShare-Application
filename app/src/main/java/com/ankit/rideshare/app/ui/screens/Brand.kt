package com.ankit.rideshare.app.ui.screens

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp

@Composable
fun RouteBanner(title: String, subtitle: String) {
    val mint = Color(0xFF80EBC5)
    Box(Modifier.fillMaxWidth().clip(RoundedCornerShape(24.dp)).background(Color(0xFF073E3C))) {
        Canvas(Modifier.matchParentSize()) {
            val w = size.width
            val h = size.height
            val road = Color(0xFF205451)
            for (i in 0..6) {
                val x = w * (.65f + i * .1f)
                drawLine(road, Offset(x, 0f), Offset(x - w * .14f, h), 3.dp.toPx())
                drawLine(road, Offset(w*.55f, h*i/4), Offset(w, h*(i-1)/4), 3.dp.toPx())
            }
            val start = Offset(w*.68f, h*.78f)
            val end = Offset(w*.88f, h*.27f)
            val route = Path().apply {
                moveTo(start.x, start.y)
                cubicTo(w*.67f, h*.35f, w*.89f, h*.72f, end.x, end.y)
            }
            drawPath(route, mint, style = Stroke(5.dp.toPx(), cap = StrokeCap.Round))
            drawCircle(Color.White, 8.dp.toPx(), start)
            drawCircle(Color(0xFF073E3C), 4.dp.toPx(), start)
            drawCircle(Color(0xFFFFCA64), 12.dp.toPx(), end)
            drawCircle(Color(0xFF073E3C), 5.dp.toPx(), end)
        }
        Column(Modifier.fillMaxWidth(.65f).padding(start = 20.dp, top = 24.dp, bottom = 24.dp)) {
            Text(title, color = Color.White, style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold)
            Spacer(Modifier.height(6.dp))
            Text(subtitle, color = mint, style = MaterialTheme.typography.bodyMedium)
        }
    }
}

@Composable
fun TripHeader(role: String, onLogout: () -> Unit) {
    Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
        Text("RideShare", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold)
        Spacer(Modifier.width(10.dp))
        Text(role, Modifier.background(MaterialTheme.colorScheme.primaryContainer, RoundedCornerShape(16.dp))
            .padding(horizontal = 10.dp, vertical = 4.dp),
            color = MaterialTheme.colorScheme.onPrimaryContainer, style = MaterialTheme.typography.labelMedium)
        Spacer(Modifier.weight(1f))
        TextButton(onClick = onLogout) { Text("Log out") }
    }
}

@Composable
fun CancelRideButton(busy: Boolean, cancel: () -> Unit) {
    var confirming by androidx.compose.runtime.remember { androidx.compose.runtime.mutableStateOf(false) }
    OutlinedButton(onClick = { confirming = true }, enabled = !busy, modifier = Modifier.fillMaxWidth()) {
        Text("Cancel ride")
    }
    if (confirming) {
        AlertDialog(
            onDismissRequest = { confirming = false },
            title = { Text("Cancel this ride?") },
            text = { Text("This ends the trip for both the rider and the driver.") },
            confirmButton = {
                TextButton(enabled = !busy, onClick = { confirming = false; cancel() }) {
                    Text("Cancel ride", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = { TextButton(onClick = { confirming = false }) { Text("Keep ride") } }
        )
    }
}
