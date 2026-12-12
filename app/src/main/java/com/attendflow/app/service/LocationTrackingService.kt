package com.attendflow.app.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.Service
import android.content.Context
import android.content.Intent
import android.location.Location
import android.os.Build
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationCompat
import com.attendflow.app.data.model.RoutePoint
import com.attendflow.app.data.model.UserLocation
import com.attendflow.app.data.repository.FieldWorkRepository
import com.attendflow.app.utils.LocationUtils
import com.google.android.gms.location.FusedLocationProviderClient
import com.google.android.gms.location.LocationCallback
import com.google.android.gms.location.LocationRequest
import com.google.android.gms.location.LocationResult
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

class LocationTrackingService : Service() {

    private val serviceScope = CoroutineScope(Dispatchers.IO + SupervisorJob())
    private lateinit var fusedLocationClient: FusedLocationProviderClient
    private lateinit var locationCallback: LocationCallback
    private val fieldWorkRepository = FieldWorkRepository()

    private var activeFieldWorkId: String = ""
    private var currentUid: String = ""
    private var lastLocation: Location? = null

    companion object {
        const val ACTION_START = "ACTION_START_LOCATION_TRACKING"
        const val ACTION_STOP = "ACTION_STOP_LOCATION_TRACKING"
        const val EXTRA_FIELD_WORK_ID = "extra_field_work_id"
        const val EXTRA_UID = "extra_uid"
        
        const val ACTION_LOCATION_BROADCAST = "com.attendflow.app.LOCATION_UPDATE"
        const val EXTRA_LAT = "extra_lat"
        const val EXTRA_LNG = "extra_lng"

        private const val NOTIFICATION_ID = 1001
        private const val CHANNEL_ID = "attendflow_location_channel"

        fun startService(context: Context, fieldWorkId: String, uid: String) {
            val intent = Intent(context, LocationTrackingService::class.java).apply {
                action = ACTION_START
                putExtra(EXTRA_FIELD_WORK_ID, fieldWorkId)
                putExtra(EXTRA_UID, uid)
            }
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
                context.startForegroundService(intent)
            } else {
                context.startService(intent)
            }
        }

        fun stopService(context: Context) {
            val intent = Intent(context, LocationTrackingService::class.java).apply {
                action = ACTION_STOP
            }
            context.stopService(intent)
        }
    }

    override fun onCreate() {
        super.onCreate()
        fusedLocationClient = LocationServices.getFusedLocationProviderClient(this)

        locationCallback = object : LocationCallback() {
            override fun onLocationResult(locationResult: LocationResult) {
                locationResult.lastLocation?.let { location ->
                    handleNewLocation(location)
                }
            }
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> {
                activeFieldWorkId = intent.getStringExtra(EXTRA_FIELD_WORK_ID) ?: ""
                currentUid = intent.getStringExtra(EXTRA_UID) ?: ""
                startForegroundServiceWithNotification()
                requestLocationUpdates()
            }
            ACTION_STOP -> {
                stopForegroundAndService()
            }
        }
        return START_STICKY
    }

    private fun startForegroundServiceWithNotification() {
        val notificationManager = getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Field Work Tracking",
                NotificationManager.IMPORTANCE_LOW
            )
            notificationManager.createNotificationChannel(channel)
        }

        val notification: Notification = NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(android.R.drawable.ic_menu_compass)
            .setContentTitle("AttendFlow Tracking Active")
            .setContentText("Recording real-time GPS location for field work duty.")
            .setOngoing(true)
            .setPriority(NotificationCompat.PRIORITY_LOW)
            .build()

        startForeground(NOTIFICATION_ID, notification)
    }

    private fun requestLocationUpdates() {
        if (!LocationUtils.hasLocationPermissions(this)) return

        try {
            val locationRequest = LocationRequest.Builder(Priority.PRIORITY_HIGH_ACCURACY, 15000L)
                .setMinUpdateIntervalMillis(5000L)
                .setMinUpdateDistanceMeters(5.0f) // Only update if moved at least 5 meters
                .build()

            fusedLocationClient.requestLocationUpdates(
                locationRequest,
                locationCallback,
                Looper.getMainLooper()
            )
        } catch (e: SecurityException) {
            e.printStackTrace()
        }
    }

    private fun handleNewLocation(location: Location) {
        val isMock = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
            location.isMock
        } else {
            @Suppress("DEPRECATION")
            location.isFromMockProvider
        }

        val routePoint = RoutePoint(
            latitude = location.latitude,
            longitude = location.longitude,
            accuracy = location.accuracy,
            timestamp = location.time,
            provider = location.provider ?: "gps",
            isMock = isMock
        )

        // Filter duplicates if distance is less than 5 meters
        lastLocation?.let { prev ->
            val dist = LocationUtils.calculateDistance(prev.latitude, prev.longitude, location.latitude, location.longitude)
            if (dist < 5.0f && (System.currentTimeMillis() - prev.time < 30000)) {
                return
            }
        }
        lastLocation = location

        // Broadcast to Activity for UI Map updates
        val broadcastIntent = Intent(ACTION_LOCATION_BROADCAST).apply {
            putExtra(EXTRA_LAT, location.latitude)
            putExtra(EXTRA_LNG, location.longitude)
        }
        sendBroadcast(broadcastIntent)

        // Sync to Firestore asynchronously
        if (activeFieldWorkId.isNotBlank() && currentUid.isNotBlank()) {
            serviceScope.launch {
                fieldWorkRepository.appendRoutePoint(activeFieldWorkId, routePoint)

                val userLoc = UserLocation(
                    uid = currentUid,
                    latitude = location.latitude,
                    longitude = location.longitude,
                    accuracy = location.accuracy,
                    speed = location.speed,
                    timestamp = location.time,
                    provider = location.provider ?: "gps",
                    trackingStatus = "Tracking Active",
                    isMock = isMock,
                    activeFieldWorkId = activeFieldWorkId
                )
                fieldWorkRepository.updateLiveLocation(userLoc)
            }
        }
    }

    private fun stopForegroundAndService() {
        try {
            fusedLocationClient.removeLocationUpdates(locationCallback)
        } catch (e: Exception) {
            e.printStackTrace()
        }
        stopForeground(STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        super.onDestroy()
        serviceScope.cancel()
    }
}
