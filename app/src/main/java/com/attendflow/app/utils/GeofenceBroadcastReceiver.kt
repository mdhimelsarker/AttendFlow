package com.attendflow.app.utils

import android.Manifest
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import androidx.core.app.NotificationCompat
import androidx.core.content.ContextCompat
import com.attendflow.app.data.model.GeofenceEvent
import com.attendflow.app.data.repository.AuthRepository
import com.attendflow.app.data.repository.GeofenceRepository
import com.google.android.gms.location.Geofence
import com.google.android.gms.location.GeofencingEvent
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch

class GeofenceBroadcastReceiver : BroadcastReceiver() {

    override fun onReceive(context: Context, intent: Intent) {
        if (intent.action == Intent.ACTION_BOOT_COMPLETED) {
            reRegisterGeofencesOnBoot(context)
            return
        }

        val geofencingEvent = GeofencingEvent.fromIntent(intent) ?: return
        if (geofencingEvent.hasError()) return

        val geofenceTransition = geofencingEvent.geofenceTransition

        if (geofenceTransition == Geofence.GEOFENCE_TRANSITION_ENTER ||
            geofenceTransition == Geofence.GEOFENCE_TRANSITION_EXIT
        ) {
            val triggeringGeofences = geofencingEvent.triggeringGeofences ?: emptyList()
            val triggeringLocation = geofencingEvent.triggeringLocation

            val transitionType = if (geofenceTransition == Geofence.GEOFENCE_TRANSITION_ENTER) "ENTER" else "EXIT"
            val transitionMessage = if (geofenceTransition == Geofence.GEOFENCE_TRANSITION_ENTER) {
                "You have entered the office workplace zone."
            } else {
                "You have exited the office workplace zone."
            }

            showNotification(context, "AttendFlow Geofence Alert", transitionMessage)

            // Log event to Firestore
            val authRepo = AuthRepository()
            val currentUser = authRepo.currentUser
            if (currentUser != null && triggeringGeofences.isNotEmpty()) {
                val geofenceId = triggeringGeofences[0].requestId
                val event = GeofenceEvent(
                    uid = currentUser.uid,
                    geofenceId = geofenceId,
                    workplaceName = "Workplace Zone",
                    eventType = transitionType,
                    timestamp = System.currentTimeMillis(),
                    latitude = triggeringLocation?.latitude ?: 0.0,
                    longitude = triggeringLocation?.longitude ?: 0.0
                )
                CoroutineScope(Dispatchers.IO).launch {
                    val geofenceRepo = GeofenceRepository()
                    geofenceRepo.logGeofenceEvent(event)
                }
            }
        }
    }

    private fun reRegisterGeofencesOnBoot(context: Context) {
        val authRepo = AuthRepository()
        val user = authRepo.currentUser ?: return
        CoroutineScope(Dispatchers.IO).launch {
            val geofenceRepo = GeofenceRepository()
            val workplacesResult = geofenceRepo.getAssignedWorkplaces(user.uid)
            if (workplacesResult.isSuccess) {
                val workplaces = workplacesResult.getOrDefault(emptyList())
                val geofenceHelper = GeofenceHelper(context)
                geofenceHelper.registerWorkplacesGeofences(workplaces)
            }
        }
    }

    private fun showNotification(context: Context, title: String, message: String) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val hasNotif = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!hasNotif) return
        }

        val channelId = "attendflow_geofence_channel"
        val notificationManager = context.getSystemService(Context.NOTIFICATION_SERVICE) as NotificationManager

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val channel = NotificationChannel(
                channelId,
                "Geofence Notifications",
                NotificationManager.IMPORTANCE_HIGH
            )
            notificationManager.createNotificationChannel(channel)
        }

        val notification = NotificationCompat.Builder(context, channelId)
            .setSmallIcon(android.R.drawable.ic_menu_mylocation)
            .setContentTitle(title)
            .setContentText(message)
            .setAutoCancel(true)
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .build()

        notificationManager.notify(System.currentTimeMillis().toInt(), notification)
    }
}
