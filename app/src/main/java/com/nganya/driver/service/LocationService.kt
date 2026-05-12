package com.nganya.driver.service

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationCompat
import com.google.android.gms.location.*
import com.nganya.driver.R
import com.nganya.driver.repository.VehicleRepository
import com.nganya.driver.ui.DashboardActivity
import kotlinx.coroutines.*

/**
 * Foreground service that:
 *  1. Shows a persistent notification so Android doesn't kill it
 *  2. Requests GPS updates every 10 seconds via FusedLocationProviderClient
 *  3. Pushes each location to Firestore via VehicleRepository
 *
 * Why a foreground service?
 *  Android aggressively kills background processes to save battery.
 *  A foreground service with a visible notification is protected —
 *  the driver can lock their phone and GPS keeps running.
 */
class LocationService : Service() {

    companion object {
        const val ACTION_START = "ACTION_START"
        const val ACTION_STOP  = "ACTION_STOP"
        const val CHANNEL_ID   = "nganya_location"
        const val NOTIF_ID     = 1001
        const val INTERVAL_MS  = 10_000L   // push to Firestore every 10 seconds
    }

    private val repo = VehicleRepository()
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private lateinit var fusedClient: FusedLocationProviderClient
    private lateinit var locationCallback: LocationCallback

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        fusedClient = LocationServices.getFusedLocationProviderClient(this)
        createNotificationChannel()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> startTracking()
            ACTION_STOP  -> stopTracking()
        }
        return START_STICKY   // restart if killed by system
    }

    private fun startTracking() {
        startForeground(NOTIF_ID, buildNotification("Tracking active"))

        val request = LocationRequest.Builder(
            Priority.PRIORITY_HIGH_ACCURACY,
            INTERVAL_MS
        ).apply {
            setMinUpdateIntervalMillis(INTERVAL_MS)
            setWaitForAccurateLocation(false)
        }.build()

        locationCallback = object : LocationCallback() {
            override fun onLocationResult(result: LocationResult) {
                val loc = result.lastLocation ?: return
                scope.launch {
                    runCatching {
                        repo.updateLocation(loc.latitude, loc.longitude)
                    }.onFailure { e ->
                        // Log silently — driver UI doesn't need to see every Firestore error
                        android.util.Log.e("LocationService", "Failed to update location", e)
                    }
                }
            }
        }

        try {
            fusedClient.requestLocationUpdates(
                request,
                locationCallback,
                Looper.getMainLooper()
            )
        } catch (e: SecurityException) {
            android.util.Log.e("LocationService", "Location permission missing", e)
            stopSelf()
        }
    }

    private fun stopTracking() {
        fusedClient.removeLocationUpdates(locationCallback)
        scope.launch {
            repo.goOffline()
            withContext(Dispatchers.Main) { stopSelf() }
        }
    }

    override fun onDestroy() {
        super.onDestroy()
        scope.launch {
            repo.goOffline()
            scope.cancel()
        }
    }

    // ── Notification helpers ──────────────────────────────────────────────────

    private fun createNotificationChannel() {
        val channel = NotificationChannel(
            CHANNEL_ID,
            "Nganya location tracking",
            NotificationManager.IMPORTANCE_LOW   // LOW = no sound, but visible
        ).apply {
            description = "Keeps your location active while driving"
        }
        getSystemService(NotificationManager::class.java)
            .createNotificationChannel(channel)
    }

    private fun buildNotification(message: String): Notification {
        val openApp = PendingIntent.getActivity(
            this, 0,
            Intent(this, DashboardActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setContentTitle("Nganya Driver — Online")
            .setContentText(message)
            .setSmallIcon(R.drawable.ic_bus)
            .setContentIntent(openApp)
            .setOngoing(true)       // can't be swiped away
            .build()
    }
}
