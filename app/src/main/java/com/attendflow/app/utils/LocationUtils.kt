package com.attendflow.app.utils

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.Build
import androidx.core.content.ContextCompat
import com.attendflow.app.data.model.OfficeLocation
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await
import java.util.Locale
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

object LocationUtils {

    data class GeofenceValidationResult(
        val isInside: Boolean,
        val closestWorkplace: OfficeLocation?,
        val distanceMeters: Float,
        val message: String
    )

    fun hasLocationPermissions(context: Context): Boolean {
        val fineLocation = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_FINE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        val coarseLocation = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.ACCESS_COARSE_LOCATION
        ) == PackageManager.PERMISSION_GRANTED
        return fineLocation || coarseLocation
    }

    fun hasBackgroundLocationPermission(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.ACCESS_BACKGROUND_LOCATION
            ) == PackageManager.PERMISSION_GRANTED
        } else {
            true
        }
    }

    fun isGpsEnabled(context: Context): Boolean {
        val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as? LocationManager
        return locationManager?.isProviderEnabled(LocationManager.GPS_PROVIDER) == true
    }

    fun isStaleLocation(location: Location, maxAgeMillis: Long = 60000): Boolean {
        return System.currentTimeMillis() - location.time > maxAgeMillis
    }

    suspend fun fetchOfficeLocation(): OfficeLocation {
        return try {
            val firestore = FirebaseFirestore.getInstance()
            val doc = firestore.collection("settings").document("office_location").get().await()
            val office = doc.toObject(OfficeLocation::class.java)
            office ?: OfficeLocation()
        } catch (e: Exception) {
            OfficeLocation()
        }
    }

    fun validateLocationInWorkplaces(
        userLat: Double,
        userLng: Double,
        workplaces: List<OfficeLocation>
    ): GeofenceValidationResult {
        val activeWorkplaces = workplaces.ifEmpty { listOf(OfficeLocation()) }

        var closestOffice: OfficeLocation? = null
        var minDistance = Float.MAX_VALUE

        for (office in activeWorkplaces) {
            if (!office.isActive && !office.active) continue
            val dist = calculateDistance(userLat, userLng, office.officeLat, office.officeLng)
            if (dist < minDistance) {
                minDistance = dist
                closestOffice = office
            }
        }

        val target = closestOffice ?: activeWorkplaces[0]
        val isInside = minDistance <= target.geofenceRadiusMeters
        val distanceFormatted = String.format(Locale.getDefault(), "%.1f", minDistance)

        val message = if (isInside) {
            "Verified inside workplace: ${target.officeName} ($distanceFormatted meters away)"
        } else {
            "Outside workplace geofence! You are $distanceFormatted meters away from ${target.officeName} (Required within ${target.geofenceRadiusMeters.toInt()}m)."
        }

        return GeofenceValidationResult(isInside, target, minDistance, message)
    }

    suspend fun getCurrentLocation(context: Context): Location? {
        if (!hasLocationPermissions(context)) return null
        return try {
            val fusedLocationClient = LocationServices.getFusedLocationProviderClient(context)
            val location = fusedLocationClient.getCurrentLocation(
                Priority.PRIORITY_HIGH_ACCURACY,
                null
            ).await()
            location ?: fusedLocationClient.lastLocation.await()
        } catch (e: Exception) {
            null
        }
    }

    fun calculateDistance(startLat: Double, startLng: Double, endLat: Double, endLng: Double): Float {
        val earthRadius = 6371000.0 // meters
        val dLat = Math.toRadians(endLat - startLat)
        val dLng = Math.toRadians(endLng - startLng)
        val a = sin(dLat / 2) * sin(dLat / 2) +
                cos(Math.toRadians(startLat)) * cos(Math.toRadians(endLat)) *
                sin(dLng / 2) * sin(dLng / 2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return (earthRadius * c).toFloat()
    }
}
