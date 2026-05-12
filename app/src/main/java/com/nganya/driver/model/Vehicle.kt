package com.nganya.driver.model

import com.google.firebase.firestore.ServerTimestamp
import java.util.Date

/**
 * Represents one active nganya in Firestore.
 *
 * Document path: /vehicles/{driverUid}
 *
 * Using the driver's UID as the document ID means:
 *  - Each driver always overwrites their own document (no duplicates)
 *  - Easy cleanup: when driver goes offline, just set isActive = false
 *  - No plate number stored — the nganya name is the public identity
 */
data class Vehicle(
    val name: String = "",          // e.g. "Nganya wa Kanairo"
    val lat: Double = 0.0,
    val lng: Double = 0.0,
    val geohash: String = "",       // for city-wide geo queries on passenger side
    val isActive: Boolean = false,
    @ServerTimestamp
    val updatedAt: Date? = null     // Firestore sets this automatically
)
