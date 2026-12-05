package com.attendflow.app.ui.fieldwork

import android.Manifest
import android.content.pm.PackageManager
import android.location.Location
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import com.attendflow.app.databinding.ActivityFieldWorkBinding
import com.attendflow.app.utils.LocationUtils
import com.attendflow.app.utils.Resource
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import org.maplibre.android.MapLibre
import org.maplibre.android.annotations.MarkerOptions
import org.maplibre.android.camera.CameraUpdateFactory
import org.maplibre.android.geometry.LatLng
import org.maplibre.android.maps.MapView
import org.maplibre.android.maps.MapLibreMap
import org.maplibre.android.maps.Style
import com.attendflow.app.data.model.RoutePoint
import java.util.Locale

class FieldWorkActivity : AppCompatActivity() {

    private lateinit var binding: ActivityFieldWorkBinding
    private val viewModel: FieldWorkViewModel by viewModels()

    private var mapView: MapView? = null
    private var maplibreMap: MapLibreMap? = null

    private var activeFieldWorkId: String? = null
    private var isTracking = false
    private val routeCoords = mutableListOf<RoutePoint>()

    private var secondsElapsed = 0
    private val timerHandler = Handler(Looper.getMainLooper())
    private lateinit var timerRunnable: Runnable

    private val locationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (!granted) {
            Toast.makeText(this, "Location permission is required for field work tracking", Toast.LENGTH_LONG).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        MapLibre.getInstance(this)

        binding = ActivityFieldWorkBinding.inflate(layoutInflater)
        setContentView(binding.root)

        mapView = binding.mapView
        mapView?.onCreate(savedInstanceState)
        mapView?.getMapAsync { map ->
            maplibreMap = map
            map.uiSettings.isAttributionEnabled = false
            map.uiSettings.isLogoEnabled = false
            // Use open source OSM raster style with attribution
            map.setStyle(
                Style.Builder().fromUri("https://demotiles.maplibre.org/style.json")
            ) {
                fetchAndDisplayCurrentGpsLocation()
            }
        }

        checkPermission()
        setupObservers()
        setupListeners()
        setupTimer()
    }

    private fun checkPermission() {
        if (!LocationUtils.hasLocationPermissions(this)) {
            locationPermissionLauncher.launch(Manifest.permission.ACCESS_FINE_LOCATION)
        }
    }

    private fun showUserLocationOnMap(lat: Double, lng: Double, title: String = "Current Location") {
        maplibreMap?.let { map ->
            map.clear()
            map.addMarker(MarkerOptions().position(LatLng(lat, lng)).title(title))
            map.animateCamera(CameraUpdateFactory.newLatLngZoom(LatLng(lat, lng), 15.0))
        }
    }

    private fun fetchAndDisplayCurrentGpsLocation() {
        if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            val fusedClient = LocationServices.getFusedLocationProviderClient(this)
            fusedClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null)
                .addOnSuccessListener { loc: Location? ->
                    if (loc != null) {
                        showUserLocationOnMap(loc.latitude, loc.longitude, "Current Location")
                    } else {
                        fusedClient.lastLocation.addOnSuccessListener { lastLoc: Location? ->
                            if (lastLoc != null) {
                                showUserLocationOnMap(lastLoc.latitude, lastLoc.longitude, "Current Location")
                            }
                        }
                    }
                }
        }
    }

    private fun setupTimer() {
        timerRunnable = object : Runnable {
            override fun run() {
                if (isTracking) {
                    secondsElapsed++
                    val hours = secondsElapsed / 3600
                    val minutes = (secondsElapsed % 3600) / 60
                    val seconds = secondsElapsed % 60
                    binding.tvTimer.text = String.format(Locale.getDefault(), "Duration: %02d:%02d:%02d", hours, minutes, seconds)
                    
                    // Periodically record location every 30 seconds
                    if (secondsElapsed % 30 == 0) {
                        recordCurrentLocation()
                    }

                    timerHandler.postDelayed(this, 1000)
                }
            }
        }
    }

    private fun recordCurrentLocation() {
        if (!isTracking || activeFieldWorkId == null) return
        val context = this
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
            val fusedClient = LocationServices.getFusedLocationProviderClient(context)
            fusedClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null).addOnSuccessListener { loc: Location? ->
                if (loc != null) {
                    val lat = loc.latitude
                    val lng = loc.longitude
                    routeCoords.add(RoutePoint(lat, lng))
                    viewModel.updateRoute(activeFieldWorkId!!, routeCoords)
                    showUserLocationOnMap(lat, lng, "Tracking Location")
                }
            }
        }
    }

    private fun setupObservers() {
        viewModel.actionState.observe(this) { resource ->
            when (resource) {
                is Resource.Loading -> {}
                is Resource.Success -> {
                    val fieldWork = resource.data
                    if (fieldWork != null) {
                        if (fieldWork.status == "Active") {
                            activeFieldWorkId = fieldWork.fieldWorkId
                            isTracking = true
                            secondsElapsed = 0
                            timerHandler.post(timerRunnable)

                            binding.btnStart.isEnabled = false
                            binding.btnEnd.isEnabled = true
                            binding.etTaskDesc.isEnabled = false
                            Toast.makeText(this, "Field work started!", Toast.LENGTH_SHORT).show()
                        } else {
                            // Completed
                            isTracking = false
                            timerHandler.removeCallbacks(timerRunnable)
                            activeFieldWorkId = null

                            binding.btnStart.isEnabled = true
                            binding.btnEnd.isEnabled = false
                            binding.etTaskDesc.isEnabled = true
                            binding.etTaskDesc.text?.clear()
                            binding.tvTimer.text = "Duration: 00:00:00"
                            Toast.makeText(this, "Field work ended and saved!", Toast.LENGTH_SHORT).show()
                        }
                    }
                }
                is Resource.Error -> {
                    Toast.makeText(this, resource.message, Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun setupListeners() {
        binding.btnStart.setOnClickListener {
            val taskDesc = binding.etTaskDesc.text.toString().trim()
            if (taskDesc.isBlank()) {
                Toast.makeText(this, "Please enter task description", Toast.LENGTH_SHORT).show()
                return@setOnClickListener
            }

            if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
                val fusedClient = LocationServices.getFusedLocationProviderClient(this)
                fusedClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null)
                    .addOnSuccessListener { loc: Location? ->
                        val lat = loc?.latitude ?: 37.4220
                        val lng = loc?.longitude ?: -122.0841
                        showUserLocationOnMap(lat, lng, "Field Work Started")
                        routeCoords.clear()
                        routeCoords.add(RoutePoint(lat, lng))
                        viewModel.startFieldWork(taskDesc, lat, lng)
                    }
                    .addOnFailureListener {
                        Toast.makeText(this, "Failed to get current GPS location", Toast.LENGTH_SHORT).show()
                    }
            } else {
                Toast.makeText(this, "Location permission required", Toast.LENGTH_SHORT).show()
                checkPermission()
            }
        }

        binding.btnEnd.setOnClickListener {
            if (activeFieldWorkId != null) {
                val hours = secondsElapsed / 3600
                val minutes = (secondsElapsed % 3600) / 60
                val durationStr = "$hours hrs $minutes mins"
                viewModel.endFieldWork(activeFieldWorkId!!, routeCoords, durationStr)
            }
        }
    }

    override fun onStart() {
        super.onStart()
        mapView?.onStart()
    }

    override fun onResume() {
        super.onResume()
        mapView?.onResume()
    }

    override fun onPause() {
        super.onPause()
        mapView?.onPause()
    }

    override fun onStop() {
        super.onStop()
        mapView?.onStop()
    }

    override fun onDestroy() {
        super.onDestroy()
        mapView?.onDestroy()
        timerHandler.removeCallbacks(timerRunnable)
    }

    override fun onLowMemory() {
        super.onLowMemory()
        mapView?.onLowMemory()
    }
}
