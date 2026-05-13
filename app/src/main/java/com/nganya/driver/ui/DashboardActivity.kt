package com.nganya.driver.ui

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.appcompat.app.AppCompatActivity
import androidx.core.content.ContextCompat
import androidx.lifecycle.lifecycleScope
import com.google.firebase.auth.FirebaseAuth
import com.nganya.driver.databinding.ActivityDashboardBinding
import com.nganya.driver.repository.VehicleRepository
import com.nganya.driver.service.LocationService
import kotlinx.coroutines.launch

/**
 * The driver's main screen after login.
 *
 * Shows:
 *  - Their nganya name
 *  - A big "Go Online / Go Offline" button
 *  - Current status (online/offline)
 *  - Option to change their nganya name
 *
 * When the driver taps "Go Online":
 *  1. We check/request location permission
 *  2. We start LocationService as a foreground service
 *  3. The service posts GPS every 10 seconds to Firestore
 *
 * When they tap "Go Offline":
 *  1. We stop the service
 *  2. Service calls repo.goOffline() → sets isActive = false in Firestore
 *  3. Passenger app instantly stops showing this nganya on the map
 */
class DashboardActivity : AppCompatActivity() {

    private lateinit var binding: ActivityDashboardBinding
    private val repo = VehicleRepository()
    private val auth = FirebaseAuth.getInstance()

    private var isOnline = false

    private val locationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val granted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true
        if (granted) {
            startLocationService()
        } else {
            Toast.makeText(this, "Location permission is required to go online", Toast.LENGTH_LONG).show()
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityDashboardBinding.inflate(layoutInflater)
        setContentView(binding.root)

        loadNganyaName()

        binding.btnToggleOnline.setOnClickListener {
            if (isOnline) goOffline() else requestLocationAndGoOnline()
        }

        binding.btnChangeName.setOnClickListener {
            val intent = Intent(this, SetNameActivity::class.java)
            intent.putExtra("is_editing", true)
            startActivity(intent)
        }

        binding.btnLogout.setOnClickListener {
            goOffline()
            auth.signOut()
            startActivity(Intent(this, LoginActivity::class.java))
            finish()
        }
    }

    private fun loadNganyaName() {
        lifecycleScope.launch {
            val name = repo.getSavedName()
            binding.tvNganyaName.text = name ?: "Unknown nganya"
        }
    }

    private fun requestLocationAndGoOnline() {
        val fineLocation = Manifest.permission.ACCESS_FINE_LOCATION
        val coarseLocation = Manifest.permission.ACCESS_COARSE_LOCATION

        if (ContextCompat.checkSelfPermission(this, fineLocation) == PackageManager.PERMISSION_GRANTED) {
            startLocationService()
        } else {
            locationPermissionLauncher.launch(arrayOf(fineLocation, coarseLocation))
        }
    }

    private fun startLocationService() {
        val intent = Intent(this, LocationService::class.java).apply {
            action = LocationService.ACTION_START
        }
        // On Android 8+, use startForegroundService so the system
        // gives us 5 seconds to call startForeground() inside the service
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            startForegroundService(intent)
        } else {
            startService(intent)
        }
        setOnlineState(true)
    }

    private fun goOffline() {
        val intent = Intent(this, LocationService::class.java).apply {
            action = LocationService.ACTION_STOP
        }
        startService(intent)
        setOnlineState(false)
    }

    private fun setOnlineState(online: Boolean) {
        isOnline = online
        binding.btnToggleOnline.text = if (online) "Go Offline" else "Go Online"
        binding.tvStatus.text = if (online) "Online — passengers can see you" else "Offline"
        binding.tvStatus.setTextColor(
            if (online) getColor(android.R.color.holo_green_dark)
            else getColor(android.R.color.darker_gray)
        )
        binding.statusDot.setBackgroundResource(
            if (online) com.nganya.driver.R.drawable.dot_green
            else com.nganya.driver.R.drawable.dot_gray
        )
    }
}
