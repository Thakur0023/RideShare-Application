package com.ankit.rideshare.app.ui.screens

import android.graphics.Color
import android.view.MotionEvent
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Text
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.viewinterop.AndroidView
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import org.osmdroid.config.Configuration
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.BoundingBox
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import java.io.File

// Remembers whether the map has already been zoomed to fit the markers
private class FrameState {
    var base = false
    var withDriver = false
}

@Composable
fun RideMap(
    pickupLat: Double,
    pickupLng: Double,
    dropLat: Double,
    dropLng: Double,
    driverLat: Double?,
    driverLng: Double?,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val frame = remember { FrameState() }

    val mapView = remember {
        val config = Configuration.getInstance()
        config.userAgentValue = context.packageName
        val base = File(context.cacheDir, "osmdroid")
        config.osmdroidBasePath = base
        config.osmdroidTileCache = File(base, "tiles")

        MapView(context).apply {
            setTileSource(TileSourceFactory.MAPNIK)
            setMultiTouchControls(true)
            controller.setZoom(14.0)
            controller.setCenter(GeoPoint(pickupLat, pickupLng))
            // a drag that starts on the map pans the map instead of scrolling the page
            setOnTouchListener { view, event ->
                if (event.action == MotionEvent.ACTION_DOWN || event.action == MotionEvent.ACTION_MOVE) {
                    view.parent?.requestDisallowInterceptTouchEvent(true)
                }
                false
            }
        }
    }

    DisposableEffect(lifecycleOwner, mapView) {
        val observer = LifecycleEventObserver { _, event ->
            when (event) {
                Lifecycle.Event.ON_RESUME -> mapView.onResume()
                Lifecycle.Event.ON_PAUSE -> mapView.onPause()
                else -> {}
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose {
            lifecycleOwner.lifecycle.removeObserver(observer)
            mapView.onPause()
            mapView.onDetach()
        }
    }

    // clipToBounds stops the map from painting outside its own box
    Box(modifier = modifier.clipToBounds()) {
        AndroidView(
            factory = { mapView },
            modifier = Modifier.fillMaxSize(),
            update = { map ->
                val pickup = GeoPoint(pickupLat, pickupLng)
                val drop = GeoPoint(dropLat, dropLng)
                val driver =
                    if (driverLat != null && driverLng != null) GeoPoint(driverLat, driverLng) else null

                map.overlays.clear()
                map.overlays.add(makeMarker(map, pickup, "Pickup", Color.parseColor("#2E7D32")))
                map.overlays.add(makeMarker(map, drop, "Drop", Color.parseColor("#C62828")))
                if (driver != null) {
                    map.overlays.add(makeMarker(map, driver, "Driver", Color.parseColor("#1565C0")))
                }

                // zoom to fit pickup and drop once, then again the first time the driver appears
                if (!frame.base) {
                    frame.base = true
                    frameMap(map, listOf(pickup, drop))
                }
                if (driver != null && !frame.withDriver) {
                    frame.withDriver = true
                    frameMap(map, listOf(pickup, drop, driver))
                }
                map.invalidate()
            }
        )
        val links = LocalUriHandler.current
        Text("\u00A9 OpenStreetMap contributors",
            modifier = Modifier.align(Alignment.BottomCenter)
                .background(androidx.compose.ui.graphics.Color.White.copy(alpha = .9f))
                .clickable { links.openUri("https://www.openstreetmap.org/copyright") }
                .padding(horizontal = 6.dp),
            color = androidx.compose.ui.graphics.Color.Black, fontSize = 11.sp)
    }
}

private fun makeMarker(map: MapView, point: GeoPoint, title: String, color: Int): Marker {
    val marker = Marker(map)
    marker.position = point
    marker.title = title
    // copy the default icon first, so each marker gets its own colour
    val icon = marker.icon?.constantState?.newDrawable()?.mutate()
    if (icon != null) {
        icon.setTint(color)
        marker.icon = icon
    }
    return marker
}

private fun frameMap(map: MapView, points: List<GeoPoint>) {
    val box = BoundingBox.fromGeoPoints(points)
    // wait until the map has a size, or zooming to the box does nothing
    map.post { map.zoomToBoundingBox(box, false, (62 * map.resources.displayMetrics.density).toInt()) }
}