package com.attendflow.app.utils

import android.Manifest
import android.annotation.SuppressLint
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import androidx.core.content.ContextCompat
import com.attendflow.app.data.model.OfficeLocation
import com.google.android.gms.location.Geofence
import com.google.android.gms.location.GeofencingRequest
import com.google.android.gms.location.LocationServices

class GeofenceHelper(private val context: Context) {

    private val geofencingClient = LocationServices.getGeofencingClient(context)
    private var pendingIntent: PendingIntent? = null

    private fun getGeofencePendingIntent(): PendingIntent {
        if (pendingIntent != null) {
            return pendingIntent!!
        }
        val intent = Intent(context, GeofenceBroadcastReceiver::class.java)
        pendingIntent = PendingIntent.getBroadcast(
            context,
            0,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_MUTABLE
        )
        return pendingIntent!!
    }

    @SuppressLint("MissingPermission")
    fun registerOfficeGeofence(office: OfficeLocation) {
        registerWorkplacesGeofences(listOf(office))
    }

    @SuppressLint("MissingPermission")
    fun registerWorkplacesGeofences(workplaces: List<OfficeLocation>) {
        try {
            val hasFine = ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
            if (!hasFine) return

            val activeWorkplaces = workplaces.filter { it.isActive || it.active }
            if (activeWorkplaces.isEmpty()) return

            val geofenceList = activeWorkplaces.map { office ->
                Geofence.Builder()
                    .setRequestId(if (office.geofenceId.isNotBlank()) office.geofenceId else "BRAC_UNIVERSITY_MAIN_GEOFENCE")
                    .setCircularRegion(
                        office.officeLat,
                        office.officeLng,
                        office.geofenceRadiusMeters.toFloat()
                    )
                    .setExpirationDuration(Geofence.NEVER_EXPIRE)
                    .setTransitionTypes(Geofence.GEOFENCE_TRANSITION_ENTER or Geofence.GEOFENCE_TRANSITION_EXIT)
                    .setNotificationResponsiveness(1000)
                    .build()
            }

            val geofencingRequest = GeofencingRequest.Builder()
                .setInitialTrigger(GeofencingRequest.INITIAL_TRIGGER_ENTER)
                .addGeofences(geofenceList)
                .build()

            // Remove existing geofences first to prevent duplicates
            geofencingClient.removeGeofences(getGeofencePendingIntent()).run {
                addOnCompleteListener {
                    geofencingClient.addGeofences(geofencingRequest, getGeofencePendingIntent()).run {
                        addOnSuccessListener {
                            // Geofences added successfully
                        }
                        addOnFailureListener { e ->
                            e.printStackTrace()
                        }
                    }
                }
            }
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    fun removeGeofences() {
        try {
            geofencingClient.removeGeofences(getGeofencePendingIntent())
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }
}
