package com.nganya.driver.ui

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.nganya.driver.databinding.ActivitySetNameBinding
import com.nganya.driver.repository.VehicleRepository
import kotlinx.coroutines.launch

class SetNameActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySetNameBinding
    private val repo = VehicleRepository()
    private var isEditing = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySetNameBinding.inflate(layoutInflater)
        setContentView(binding.root)

        // Check if we're editing an existing name or setting for the first time
        isEditing = intent.getBooleanExtra("is_editing", false)

        if (isEditing) {
            // Pre-fill the current name so driver can see what they're changing
            lifecycleScope.launch {
                val currentName = repo.getSavedName()
                runOnUiThread {
                    if (!currentName.isNullOrBlank()) {
                        binding.etNganyaName.setText(currentName)
                        binding.etNganyaName.setSelection(currentName.length)
                    }
                }
            }
            binding.btnSaveName.text = "Update Name"
            supportActionBar?.setDisplayHomeAsUpEnabled(true)
        }

        binding.btnSaveName.setOnClickListener { saveName() }
    }

    private fun saveName() {
        val name = binding.etNganyaName.text.toString().trim()

        if (name.length < 2) {
            binding.etNganyaName.error = "Enter your nganya's name"
            return
        }

        binding.progressBar.visibility = View.VISIBLE
        binding.btnSaveName.isEnabled = false

        lifecycleScope.launch {
            runCatching {
                repo.registerVehicle(name)
            }.onSuccess {
                runOnUiThread {
                    Toast.makeText(
                        this@SetNameActivity,
                        "Name saved: $name",
                        Toast.LENGTH_SHORT
                    ).show()
                }
                if (isEditing) {
                    // Go back to dashboard, don't create a new stack
                    val intent = Intent(this@SetNameActivity, DashboardActivity::class.java)
                    intent.flags = Intent.FLAG_ACTIVITY_CLEAR_TOP
                    startActivity(intent)
                } else {
                    startActivity(Intent(this@SetNameActivity, DashboardActivity::class.java))
                }
                finish()
            }.onFailure { e ->
                runOnUiThread {
                    binding.progressBar.visibility = View.GONE
                    binding.btnSaveName.isEnabled = true
                    Toast.makeText(
                        this@SetNameActivity,
                        "Error saving name: ${e.message}",
                        Toast.LENGTH_LONG
                    ).show()
                }
            }
        }
    }

    override fun onSupportNavigateUp(): Boolean {
        onBackPressedDispatcher.onBackPressed()
        return true
    }
}