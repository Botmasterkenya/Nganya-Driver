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

/**
 * One-time screen for new drivers.
 *
 * The driver types their nganya's street name — "Nganya wa Kanairo",
 * "Double M", "Kiambu Bomba", whatever passengers know them by.
 *
 * This name is saved to Firestore and is the only public identity
 * shown to passengers. It can be changed later from the Dashboard.
 */
class SetNameActivity : AppCompatActivity() {

    private lateinit var binding: ActivitySetNameBinding
    private val repo = VehicleRepository()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivitySetNameBinding.inflate(layoutInflater)
        setContentView(binding.root)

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
                startActivity(Intent(this@SetNameActivity, DashboardActivity::class.java))
                finish()
            }.onFailure { e ->
                binding.progressBar.visibility = View.GONE
                binding.btnSaveName.isEnabled = true
                Toast.makeText(this@SetNameActivity, "Error: ${e.message}", Toast.LENGTH_LONG).show()
            }
        }
    }
}
