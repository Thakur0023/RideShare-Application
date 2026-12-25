package com.ankit.rideshare.app.ui.screens

import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.unit.dp
import com.ankit.rideshare.app.data.Place
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.delay

@Composable
fun PlaceSearchField(
    label: String,
    onSearch: suspend (String) -> List<Place>,
    onPlaceSelected: (Place?) -> Unit,
    modifier: Modifier = Modifier
) {
    val focusManager = LocalFocusManager.current

    var text by remember { mutableStateOf("") }
    var selectedLabel by remember { mutableStateOf<String?>(null) }
    var suggestions by remember { mutableStateOf<List<Place>>(emptyList()) }
    var searching by remember { mutableStateOf(false) }
    var failed by remember { mutableStateOf(false) }
    var noResults by remember { mutableStateOf(false) }

    // Runs again whenever the text changes. The previous run is cancelled,
    // so delay() acts as a debounce: it only searches after typing pauses.
    LaunchedEffect(text) {
        failed = false
        suggestions = emptyList()
        noResults = false
        val query = text.trim()
        if (text == selectedLabel || query.length < 3) {
            suggestions = emptyList()
            noResults = false
            searching = false
            return@LaunchedEffect
        }
        val coordinates = query.split(',')
        val lat = coordinates.firstOrNull()?.trim()?.toDoubleOrNull()
        val lng = coordinates.getOrNull(1)?.trim()?.toDoubleOrNull()
        if (coordinates.size == 2 && lat != null && lng != null &&
            lat in -90.0..90.0 && lng in -180.0..180.0) {
            suggestions = listOf(Place(query, lat, lng))
            searching = false
            return@LaunchedEffect
        }
        delay(400)
        searching = true
        try {
            suggestions = onSearch(query)
            noResults = suggestions.isEmpty()
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            failed = true
            suggestions = emptyList()
            noResults = false
        }
        searching = false
    }

    Column(modifier) {
        OutlinedTextField(
            value = text,
            onValueChange = { newText ->
                text = newText
                if (selectedLabel != null && newText != selectedLabel) {
                    selectedLabel = null
                    onPlaceSelected(null)
                }
            },
            label = { Text(label) },
            singleLine = true,
            trailingIcon = {
                if (searching) {
                    CircularProgressIndicator(modifier = Modifier.size(18.dp), strokeWidth = 2.dp)
                } else if (selectedLabel != null) {
                    Text("OK", color = MaterialTheme.colorScheme.primary)
                }
            },
            modifier = Modifier.fillMaxWidth()
        )

        if (suggestions.isNotEmpty()) {
            Card(modifier = Modifier.fillMaxWidth()) {
                suggestions.forEachIndexed { index, place ->
                    Text(
                        text = place.label,
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                selectedLabel = place.label
                                text = place.label
                                suggestions = emptyList()
                                onPlaceSelected(place)
                                focusManager.clearFocus()
                            }
                            .padding(12.dp)
                    )
                    if (index < suggestions.lastIndex) HorizontalDivider()
                }
            }
        } else if (failed) {
            Text("Search unavailable. Try coordinates such as 28.61, 77.21.", color = MaterialTheme.colorScheme.error)
        } else if (noResults && !searching) {
            Text(
                "No places found",
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(start = 16.dp, top = 4.dp)
            )
        }
    }
}