package com.nganya.driver.repository

import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.firestore.FirebaseFirestore
import com.nganya.driver.model.GeoHash
import com.nganya.driver.model.Vehicle
import kotlinx.coroutines.tasks.await

/**
 * Single source of truth for all Firestore operations in the driver app.
 *
 * Collection: /vehicles
 * Document ID: driver's Firebase Auth UID  (one doc per driver, always overwritten)
 */
class VehicleRepository {

    private val db = FirebaseFirestore.getInstance()
    private val auth = FirebaseAuth.getInstance()

    private val uid get() = auth.currentUser?.uid
        ?: throw IllegalStateException("Driver not logged in")

    /** Called once when the driver sets their nganya name and starts tracking. */
    suspend fun registerVehicle(name: String) {
        db.collection("vehicles").document(uid)
            .set(mapOf("name" to name, "isActive" to false))
            .await()
    }

    /**
     * Called every 10 seconds by the LocationService.
     * Overwrites lat, lng, geohash, isActive, and updatedAt on the existing doc.
     * The name field is NOT overwritten — set once at registration, stays forever.
     */
    suspend fun updateLocation(lat: Double, lng: Double) {
        db.collection("vehicles").document(uid)
            .update(
                mapOf(
                    "lat"       to lat,
                    "lng"       to lng,
                    "geohash"   to GeoHash.encode(lat, lng),
                    "isActive"  to true,
                    "updatedAt" to com.google.firebase.firestore.FieldValue.serverTimestamp()
                )
            )
            .await()
    }

    /** Called when the driver taps "Go Offline" or the app is destroyed. */
    suspend fun goOffline() {
        runCatching {
            db.collection("vehicles").document(uid)
                .update("isActive", false)
                .await()
        }
        // Swallow errors — if we're offline anyway, the document will
        // expire via a Cloud Function TTL on the passenger side.
    }

    /** Returns the saved nganya name, or null if not yet registered. */
    suspend fun getSavedName(): String? {
        return runCatching {
            db.collection("vehicles").document(uid).get().await()
                .getString("name")
        }.getOrNull()
    }
}
