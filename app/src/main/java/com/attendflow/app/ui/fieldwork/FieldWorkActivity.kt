package com.attendflow.app.ui.fieldwork

import android.Manifest
import android.annotation.SuppressLint
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.PackageManager
import android.graphics.Color
import android.location.Location
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.provider.Settings
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.recyclerview.widget.LinearLayoutManager
import com.attendflow.app.data.model.RoutePoint
import com.attendflow.app.databinding.ActivityFieldWorkBinding
import com.attendflow.app.service.LocationTrackingService
import com.attendflow.app.utils.LocationUtils
import com.attendflow.app.utils.Resource
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import org.osmdroid.config.Configuration
import org.osmdroid.util.GeoPoint
import org.osmdroid.views.MapView
import org.osmdroid.views.overlay.Marker
import org.osmdroid.views.overlay.Polyline
import java.util.Locale

class FieldWorkActivity : AppCompatActivity() {

    private lateinit var binding: ActivityFieldWorkBinding
    private val viewModel: FieldWorkViewModel by viewModels()

    private var mapView: MapView? = null

    private var activeFieldWorkId: String? = null
    private var isTracking = false
    private val routeCoords = mutableListOf<RoutePoint>()

    private var secondsElapsed = 0
    private val timerHandler = Handler(Looper.getMainLooper())
    private lateinit var timerRunnable: Runnable

    private lateinit var historyAdapter: FieldWorkAdapter

    private val locationReceiver = object : BroadcastReceiver() {
        override fun onReceive(context: Context?, intent: Intent?) {
            if (intent?.action == LocationTrackingService.ACTION_LOCATION_BROADCAST) {
                val lat = intent.getDoubleExtra(LocationTrackingService.EXTRA_LAT, 0.0)
                val lng = intent.getDoubleExtra(LocationTrackingService.EXTRA_LNG, 0.0)
                if (lat != 0.0 && lng != 0.0) {
                    val point = RoutePoint(lat, lng, timestamp = System.currentTimeMillis())
                    routeCoords.add(point)
                    showUserLocationOnMap(lat, lng, "Live Tracking Location")
                }
            }
        }
    }

    private val locationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val fineGranted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true
        val coarseGranted = permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (!fineGranted && !coarseGranted) {
            Toast.makeText(this, "Location permission is required for field work tracking", Toast.LENGTH_LONG).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // Initialize OSMDroid configuration
        Configuration.getInstance().load(this, getSharedPreferences("osmdroid", Context.MODE_PRIVATE))
        Configuration.getInstance().userAgentValue = packageName

        binding = ActivityFieldWorkBinding.inflate(layoutInflater)
        setContentView(binding.root)

        mapView = binding.mapView
        mapView?.setMultiTouchControls(true)
        mapView?.controller?.setZoom(15.0)
        mapView?.controller?.setCenter(GeoPoint(23.774403, 90.424728)) // BRAC University default center

        fetchAndDisplayCurrentGpsLocation()

        checkPermission()
        setupRecyclerView()
        setupObservers()
        setupListeners()
        setupTimer()

        viewModel.loadData()
    }

    private fun setupRecyclerView() {
        historyAdapter = FieldWorkAdapter(listOf())
        binding.recyclerViewHistory.layoutManager = LinearLayoutManager(this)
        binding.recyclerViewHistory.adapter = historyAdapter
    }

    private fun checkPermission() {
        if (!LocationUtils.hasLocationPermissions(this)) {
            val permissions = mutableListOf(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION
            )
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                permissions.add(Manifest.permission.POST_NOTIFICATIONS)
            }
            locationPermissionLauncher.launch(permissions.toTypedArray())
        }
    }

    private fun checkGpsEnabled(): Boolean {
        if (!LocationUtils.isGpsEnabled(this)) {
            AlertDialog.Builder(this)
                .setTitle("GPS Disabled")
                .setMessage("GPS is currently turned off. Please enable GPS location services to start field work tracking.")
                .setPositiveButton("Open Settings") { _, _ ->
                    startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS))
                }
                .setNegativeButton("Cancel", null)
                .show()
            return false
        }
        return true
    }

    private fun showUserLocationOnMap(lat: Double, lng: Double, title: String = "Current Location") {
        mapView?.let { map ->
            val point = GeoPoint(lat, lng)
            map.controller.animateTo(point)

            // Remove existing markers
            map.overlays.removeAll { it is Marker }
            val marker = Marker(map).apply {
                position = point
                setAnchor(Marker.ANCHOR_CENTER, Marker.ANCHOR_BOTTOM)
                this.title = title
            }
            map.overlays.add(marker)

            // Draw route polyline
            if (routeCoords.isNotEmpty()) {
                map.overlays.removeAll { it is Polyline }
                val polyline = Polyline().apply {
                    setPoints(routeCoords.map { GeoPoint(it.latitude, it.longitude) })
                    outlinePaint.color = Color.parseColor("#2878D0")
                    outlinePaint.strokeWidth = 8f
                }
                map.overlays.add(polyline)
            }
            map.invalidate()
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
                    timerHandler.postDelayed(this, 1000)
                }
            }
        }
    }

    private fun setupObservers() {
        viewModel.activeSessionState.observe(this) { resource ->
            when (resource) {
                is Resource.Success -> {
                    val activeSession = resource.data
                    if (activeSession != null && activeSession.status == "Active") {
                        activeFieldWorkId = activeSession.fieldWorkId
                        isTracking = true
                        
                        if (activeSession.startTimestamp > 0) {
                            secondsElapsed = ((System.currentTimeMillis() - activeSession.startTimestamp) / 1000).toInt()
                            if (secondsElapsed < 0) secondsElapsed = 0
                        }
                        timerHandler.removeCallbacks(timerRunnable)
                        timerHandler.post(timerRunnable)

                        binding.btnStart.isEnabled = false
                        binding.btnEnd.isEnabled = true
                        binding.etTaskDesc.isEnabled = false
                        binding.etTaskDesc.setText(activeSession.taskDescription)

                        if (activeSession.routeCoordinates.isNotEmpty()) {
                            routeCoords.clear()
                            routeCoords.addAll(activeSession.routeCoordinates)
                            val last = activeSession.routeCoordinates.last()
                            showUserLocationOnMap(last.latitude, last.longitude, "Active Session")
                        }
                    } else {
                        isTracking = false
                        timerHandler.removeCallbacks(timerRunnable)
                        activeFieldWorkId = null
                        binding.btnStart.isEnabled = true
                        binding.btnEnd.isEnabled = false
                        binding.etTaskDesc.isEnabled = true
                        binding.tvTimer.text = "Duration: 00:00:00"
                    }
                }
                else -> {}
            }
        }

        viewModel.historyState.observe(this) { resource ->
            when (resource) {
                is Resource.Loading -> {
                    binding.progressBar?.visibility = View.VISIBLE
                }
                is Resource.Success -> {
                    binding.progressBar?.visibility = View.GONE
                    historyAdapter.updateList(resource.data ?: listOf())
                }
                is Resource.Error -> {
                    binding.progressBar?.visibility = View.GONE
                    Toast.makeText(this, resource.message, Toast.LENGTH_SHORT).show()
                }
            }
        }

        viewModel.actionState.observe(this) { resource ->
            when (resource) {
                is Resource.Loading -> {
                    binding.progressBar?.visibility = View.VISIBLE
                }
                is Resource.Success -> {
                    binding.progressBar?.visibility = View.GONE
                    val fieldWork = resource.data
                    if (fieldWork != null) {
                        if (fieldWork.status == "Active") {
                            activeFieldWorkId = fieldWork.fieldWorkId
                            isTracking = true
                            secondsElapsed = 0
                            timerHandler.post(timerRunnable)

                            val uid = viewModel.currentUser?.uid ?: ""
                            LocationTrackingService.startService(this, fieldWork.fieldWorkId, uid)

                            binding.btnStart.isEnabled = false
                            binding.btnEnd.isEnabled = true
                            binding.etTaskDesc.isEnabled = false
                            Toast.makeText(this, "Field work tracking started!", Toast.LENGTH_SHORT).show()
                        } else {
                            isTracking = false
                            timerHandler.removeCallbacks(timerRunnable)
                            
                            LocationTrackingService.stopService(this)

                            activeFieldWorkId = null
                            binding.btnStart.isEnabled = true
                            binding.btnEnd.isEnabled = false
                            binding.etTaskDesc.isEnabled = true
                            binding.etTaskDesc.text?.clear()
                            binding.tvTimer.text = "Duration: 00:00:00"
                            Toast.makeText(this, "Field work ended and route saved!", Toast.LENGTH_SHORT).show()
                        }
                    }
                }
                is Resource.Error -> {
                    binding.progressBar?.visibility = View.GONE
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

            if (!checkGpsEnabled()) return@setOnClickListener

            if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
                val fusedClient = LocationServices.getFusedLocationProviderClient(this)
                fusedClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null)
                    .addOnSuccessListener { loc: Location? ->
                        val lat = loc?.latitude ?: 23.774403
                        val lng = loc?.longitude ?: 90.424728
                        showUserLocationOnMap(lat, lng, "Field Work Started")
                        routeCoords.clear()
                        routeCoords.add(RoutePoint(lat, lng, timestamp = System.currentTimeMillis()))
                        viewModel.startFieldWork("Field Duty Visit", taskDesc, "", lat, lng)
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
                if (ContextCompat.checkSelfPermission(this, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED) {
                    val fusedClient = LocationServices.getFusedLocationProviderClient(this)
                    fusedClient.getCurrentLocation(Priority.PRIORITY_HIGH_ACCURACY, null)
                        .addOnSuccessListener { loc: Location? ->
                            val lat = loc?.latitude ?: (routeCoords.lastOrNull()?.latitude ?: 23.774403)
                            val lng = loc?.longitude ?: (routeCoords.lastOrNull()?.longitude ?: 90.424728)
                            viewModel.endFieldWork(activeFieldWorkId!!, routeCoords, lat, lng)
                        }
                        .addOnFailureListener {
                            val last = routeCoords.lastOrNull()
                            viewModel.endFieldWork(activeFieldWorkId!!, routeCoords, last?.latitude ?: 23.774403, last?.longitude ?: -122.0841)
                        }
                } else {
                    val last = routeCoords.lastOrNull()
                    viewModel.endFieldWork(activeFieldWorkId!!, routeCoords, last?.latitude ?: 23.774403, last?.longitude ?: -122.0841)
                }
            }
        }
    }

    @SuppressLint("UnspecifiedRegisterReceiverFlag")
    override fun onStart() {
        super.onStart()
        val filter = IntentFilter(LocationTrackingService.ACTION_LOCATION_BROADCAST)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            registerReceiver(locationReceiver, filter, RECEIVER_NOT_EXPORTED)
        } else {
            registerReceiver(locationReceiver, filter)
        }
    }

    override fun onResume() {
        super.onResume()
        mapView?.onResume()
        viewModel.loadActiveSession()
    }

    override fun onPause() {
        super.onPause()
        mapView?.onPause()
    }

    override fun onStop() {
        super.onStop()
        try {
            unregisterReceiver(locationReceiver)
        } catch (e: Exception) {
            // Receiver might not be registered
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        mapView?.onDetach()
    }

    override fun onLowMemory() {
        super.onLowMemory()
        mapView?.onDetach()
    }
}
