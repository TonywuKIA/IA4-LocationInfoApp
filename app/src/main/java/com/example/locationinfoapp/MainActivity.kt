package com.example.locationinfoapp

import android.Manifest
import android.annotation.SuppressLint
import android.content.Context
import android.content.pm.PackageManager
import android.location.Geocoder
import android.os.Build
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.locationinfoapp.ui.theme.LocationInfoAppTheme
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.android.gms.tasks.CancellationTokenSource
import com.google.android.gms.maps.CameraUpdateFactory
import com.google.android.gms.maps.model.LatLng
import com.google.maps.android.compose.CameraPositionState
import com.google.maps.android.compose.GoogleMap
import com.google.maps.android.compose.MapProperties
import com.google.maps.android.compose.MapUiSettings
import com.google.maps.android.compose.Marker
import com.google.maps.android.compose.MarkerState
import java.io.IOException
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            LocationInfoAppTheme {
                Surface(modifier = Modifier.fillMaxSize()) {
                    LocationMapScreen()
                }
            }
        }
    }
}

@Composable
fun LocationMapScreen() {
    val context = LocalContext.current

    var hasLocationPermission by remember { mutableStateOf(false) }
    var userLocation by remember { mutableStateOf<LatLng?>(null) }
    var addressText by remember { mutableStateOf("Address will appear here") }
    var isLoadingLocation by remember { mutableStateOf(false) }

    val customMarkers = remember { mutableStateListOf<LatLng>() }
    val cameraPositionState = remember { CameraPositionState() }

    fun loadLocation() {
        isLoadingLocation = true
        getCurrentLocation(
            context = context,
            onLocationResult = { latLng ->
                userLocation = latLng
                isLoadingLocation = false

                getAddressFromLocation(
                    context = context,
                    latLng = latLng,
                    onAddressFound = { address ->
                        addressText = address
                    }
                )

                cameraPositionState.move(
                    CameraUpdateFactory.newLatLngZoom(latLng, 16f)
                )
            },
            onFailure = { message ->
                isLoadingLocation = false
                addressText = message
                Toast.makeText(context, message, Toast.LENGTH_SHORT).show()
            }
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasLocationPermission = granted
        if (granted) {
            loadLocation()
        } else {
            addressText = "Location permission denied"
        }
    }

    LaunchedEffect(Unit) {
        hasLocationPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED

        if (hasLocationPermission) {
            loadLocation()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        Card(
            modifier = Modifier
                .fillMaxWidth()
                .padding(12.dp),
            shape = RoundedCornerShape(16.dp)
        ) {
            Column(
                modifier = Modifier.padding(16.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "Location Information",
                    style = MaterialTheme.typography.titleLarge
                )

                if (userLocation != null) {
                    Text(
                        text = "Latitude: ${userLocation!!.latitude}",
                        style = MaterialTheme.typography.bodyMedium
                    )
                    Text(
                        text = "Longitude: ${userLocation!!.longitude}",
                        style = MaterialTheme.typography.bodyMedium
                    )
                }

                HorizontalDivider()

                Text(
                    text = "Address:",
                    style = MaterialTheme.typography.titleMedium
                )
                Text(
                    text = addressText,
                    style = MaterialTheme.typography.bodyMedium
                )

                Spacer(modifier = Modifier.height(4.dp))

                if (!hasLocationPermission) {
                    Button(
                        onClick = {
                            permissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
                        }
                    ) {
                        Text("Grant Location Permission")
                    }
                } else {
                    Button(
                        onClick = { loadLocation() }
                    ) {
                        Text("Refresh My Location")
                    }
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxWidth()
                .weight(1f)
                .padding(horizontal = 12.dp, vertical = 4.dp)
        ) {
            GoogleMap(
                modifier = Modifier.fillMaxSize(),
                cameraPositionState = cameraPositionState,
                properties = MapProperties(
                    isMyLocationEnabled = hasLocationPermission
                ),
                uiSettings = MapUiSettings(
                    zoomControlsEnabled = true,
                    myLocationButtonEnabled = true,
                    compassEnabled = true
                ),
                onMapClick = { latLng ->
                    customMarkers.add(latLng)
                }
            ) {
                userLocation?.let { location ->
                    Marker(
                        state = MarkerState(position = location),
                        title = "My Location",
                        snippet = "Current user location"
                    )
                }

                customMarkers.forEachIndexed { index, marker ->
                    Marker(
                        state = MarkerState(position = marker),
                        title = "Custom Marker ${index + 1}",
                        snippet = "Added by tapping the map"
                    )
                }
            }

            if (isLoadingLocation) {
                Card(
                    modifier = Modifier
                        .align(Alignment.Center)
                        .padding(16.dp),
                    shape = RoundedCornerShape(16.dp)
                ) {
                    Box(
                        modifier = Modifier.padding(20.dp),
                        contentAlignment = Alignment.Center
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(36.dp))
                    }
                }
            }
        }
    }
}

@SuppressLint("MissingPermission")
fun getCurrentLocation(
    context: Context,
    onLocationResult: (LatLng) -> Unit,
    onFailure: (String) -> Unit
) {
    val fusedLocationClient = LocationServices.getFusedLocationProviderClient(context)

    fusedLocationClient.lastLocation
        .addOnSuccessListener { lastLocation ->
            if (lastLocation != null) {
                onLocationResult(LatLng(lastLocation.latitude, lastLocation.longitude))
            } else {
                fusedLocationClient.getCurrentLocation(
                    Priority.PRIORITY_HIGH_ACCURACY,
                    CancellationTokenSource().token
                ).addOnSuccessListener { currentLocation ->
                    if (currentLocation != null) {
                        onLocationResult(
                            LatLng(currentLocation.latitude, currentLocation.longitude)
                        )
                    } else {
                        onFailure("Unable to get current location")
                    }
                }.addOnFailureListener {
                    onFailure("Failed to get current location")
                }
            }
        }
        .addOnFailureListener {
            onFailure("Failed to get location")
        }
}

fun getAddressFromLocation(
    context: Context,
    latLng: LatLng,
    onAddressFound: (String) -> Unit
) {
    try {
        val geocoder = Geocoder(context, Locale.getDefault())

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            geocoder.getFromLocation(latLng.latitude, latLng.longitude, 1) { addresses ->
                val result = if (addresses.isNotEmpty()) {
                    addresses[0].getAddressLine(0) ?: "Address not found"
                } else {
                    "Address not found"
                }
                onAddressFound(result)
            }
        } else {
            @Suppress("DEPRECATION")
            val addresses = geocoder.getFromLocation(latLng.latitude, latLng.longitude, 1)
            val result = if (!addresses.isNullOrEmpty()) {
                addresses[0].getAddressLine(0) ?: "Address not found"
            } else {
                "Address not found"
            }
            onAddressFound(result)
        }
    } catch (e: IOException) {
        onAddressFound("Network or geocoder service unavailable")
    } catch (e: Exception) {
        onAddressFound("Unable to get address")
    }
}
