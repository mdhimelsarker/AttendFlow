package com.attendflow.app.utils

import android.Manifest
import android.content.Context
import android.content.pm.PackageManager
import android.location.Location
import androidx.core.content.ContextCompat
import com.attendflow.app.data.model.OfficeLocation
import com.google.android.gms.location.LocationServices
import com.google.android.gms.location.Priority
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.tasks.await

object LocationUtils {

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

    suspend fun getCurrentLocation(context: Context): Location? {
        if (!hasLocationPermissions(context)) return null
        return try {
            val fusedLocationClient = LocationServices.getFusedLocationProviderClient(context)
            // Get last known location or current high accuracy location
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
        val results = FloatArray(1)
        Location.distanceBetween(startLat, startLng, endLat, endLng, results)
        return results[0] // distance in meters
    }
}
