package com.nganya.driver.model

/**
 * Lightweight GeoHash encoder (no external library needed).
 *
 * A geohash turns a (lat, lng) pair into a short string like "kznhud".
 * Nearby locations share a common prefix — so the passenger app can do
 * a Firestore range query on geohash to find all vehicles in an area
 * without loading every single vehicle document.
 *
 * Precision 7 (~150m accuracy) is enough for city-level tracking.
 */
object GeoHash {

    private const val BASE32 = "0123456789bcdefghjkmnpqrstuvwxyz"
    private const val PRECISION = 7

    fun encode(lat: Double, lng: Double): String {
        var minLat = -90.0; var maxLat = 90.0
        var minLng = -180.0; var maxLng = 180.0
        val hash = StringBuilder()
        var bits = 0; var bitsTotal = 0; var hashValue = 0

        while (hash.length < PRECISION) {
            if (bitsTotal % 2 == 0) {
                val mid = (minLng + maxLng) / 2
                if (lng > mid) { hashValue = (hashValue shl 1) or 1; minLng = mid }
                else           { hashValue = hashValue shl 1;         maxLng = mid }
            } else {
                val mid = (minLat + maxLat) / 2
                if (lat > mid) { hashValue = (hashValue shl 1) or 1; minLat = mid }
                else           { hashValue = hashValue shl 1;         maxLat = mid }
            }
            bits++; bitsTotal++
            if (bits == 5) {
                hash.append(BASE32[hashValue])
                bits = 0; hashValue = 0
            }
        }
        return hash.toString()
    }
}
