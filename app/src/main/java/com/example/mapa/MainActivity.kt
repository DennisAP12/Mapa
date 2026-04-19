package com.example.mapa

import android.Manifest
import android.annotation.SuppressLint
import android.content.pm.PackageManager
import android.os.Bundle
import android.view.MotionEvent
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import com.example.mapa.ui.theme.MapaTheme
import com.google.android.gms.location.LocationServices
import org.osmdroid.config.Configuration
import org.osmdroid.events.MapEventsReceiver
import org.osmdroid.tileprovider.tilesource.TileSourceFactory
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.MapEventsOverlay
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline

class MainActivity : ComponentActivity() {
    private val viewModel: MainViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Osmdroid configuration
        Configuration.getInstance().userAgentValue = packageName

        setContent {
            MapaTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    OsmMapScreen(viewModel)
                }
            }
        }
    }
}

@SuppressLint("MissingPermission")
@Composable
fun OsmMapScreen(viewModel: MainViewModel) {
    val context = LocalContext.current
    val fusedLocationClient = remember { LocationServices.getFusedLocationProviderClient(context) }
    
    var hasLocationPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_FINE_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        hasLocationPermission = isGranted
    }

    LaunchedEffect(Unit) {
        if (!hasLocationPermission) {
            permissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
        }
    }

    // Get current location
    LaunchedEffect(hasLocationPermission) {
        if (hasLocationPermission) {
            fusedLocationClient.lastLocation.addOnSuccessListener { location ->
                location?.let {
                    viewModel.userLocation = GeoPoint(it.latitude, it.longitude)
                }
            }
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        AndroidView(
            modifier = Modifier.fillMaxSize(),
            factory = { ctx ->
                MapView(ctx).apply {
                    setTileSource(TileSourceFactory.MAPNIK)
                    setMultiTouchControls(true)
                    controller.setZoom(15.0)
                    
                    val receiver = object : MapEventsReceiver {
                        override fun singleTapConfirmedHelper(p: GeoPoint?): Boolean = false
                        override fun longPressHelper(p: GeoPoint?): Boolean {
                            p?.let {
                                viewModel.homeLocation = it
                                Toast.makeText(ctx, "Casa configurada", Toast.LENGTH_SHORT).show()
                            }
                            return true
                        }
                    }
                    overlays.add(MapEventsOverlay(receiver))
                }
            },
            update = { mapView ->
                mapView.overlays.removeIf { it is Marker || it is Polyline }
                
                // Add User Marker
                viewModel.userLocation?.let {
                    val userMarker = Marker(mapView)
                    userMarker.position = it
                    userMarker.title = "Mi Ubicación"
                    mapView.overlays.add(userMarker)
                    if (mapView.tag == null) {
                        mapView.controller.setCenter(it)
                        mapView.tag = "centered"
                    }
                }

                // Add Home Marker
                viewModel.homeLocation?.let {
                    val homeMarker = Marker(mapView)
                    homeMarker.position = it
                    homeMarker.title = "Mi Casa"
                    homeMarker.icon = ContextCompat.getDrawable(context, org.osmdroid.library.R.drawable.osm_ic_follow_me)
                    mapView.overlays.add(homeMarker)
                }

                // Add Route Polyline
                if (viewModel.routePoints.isNotEmpty()) {
                    val line = Polyline()
                    line.setPoints(viewModel.routePoints)
                    line.outlinePaint.color = android.graphics.Color.BLUE
                    line.outlinePaint.strokeWidth = 10f
                    mapView.overlays.add(line)
                }
                
                mapView.invalidate()
            }
        )

        // UI Controls
        Column(
            modifier = Modifier
                .align(Alignment.TopCenter)
                .padding(16.dp)
                .fillMaxWidth()
                .background(Color.White.copy(alpha = 0.8f), MaterialTheme.shapes.medium)
                .padding(8.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Text(
                text = "Mantén presionado el mapa para marcar tu casa",
                style = MaterialTheme.typography.bodySmall,
                color = Color.Black
            )
            Spacer(modifier = Modifier.height(8.dp))
            Button(
                onClick = {
                    if (viewModel.userLocation == null) {
                        Toast.makeText(context, "Obteniendo tu ubicación...", Toast.LENGTH_SHORT).show()
                    } else if (viewModel.homeLocation == null) {
                        Toast.makeText(context, "Por favor marca tu casa en el mapa", Toast.LENGTH_SHORT).show()
                    } else {
                        viewModel.fetchRoute()
                    }
                },
                enabled = !viewModel.isLoading
            ) {
                if (viewModel.isLoading) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp), color = Color.White)
                } else {
                    Text("Trazar Ruta a Casa")
                }
            }
        }
        
        if (viewModel.homeLocation != null) {
            Card(
                modifier = Modifier
                    .align(Alignment.BottomStart)
                    .padding(16.dp)
            ) {
                Row(modifier = Modifier.padding(8.dp), verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Home, contentDescription = null)
                    Spacer(modifier = Modifier.width(4.dp))
                    Text("Casa configurada")
                }
            }
        }
    }
}
