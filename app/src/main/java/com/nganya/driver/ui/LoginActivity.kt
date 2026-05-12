package com.nganya.driver.ui

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.appcompat.app.AppCompatActivity
import androidx.lifecycle.lifecycleScope
import com.google.firebase.auth.FirebaseAuth
import com.nganya.driver.databinding.ActivityLoginBinding
import com.nganya.driver.repository.VehicleRepository
import kotlinx.coroutines.launch

class LoginActivity : AppCompatActivity() {

    private lateinit var binding: ActivityLoginBinding
    private lateinit var auth: FirebaseAuth
    private lateinit var repo: VehicleRepository

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityLoginBinding.inflate(layoutInflater)
        setContentView(binding.root)

        auth = FirebaseAuth.getInstance()
        repo = VehicleRepository()

        // Already logged in? Skip to dashboard
        if (auth.currentUser != null) {
            goToDashboard()
            return
        }

        binding.btnSendOtp.text = "Sign In"
        binding.btnRegister.visibility = View.VISIBLE

        binding.btnSendOtp.setOnClickListener { signIn() }
        binding.btnRegister.setOnClickListener { register() }
    }

    private fun signIn() {
        val email = binding.etPhone.text.toString().trim()
        val password = binding.etPassword.text.toString().trim()

        if (email.isEmpty() || password.isEmpty()) {
            Toast.makeText(this, "Enter email and password", Toast.LENGTH_SHORT).show()
            return
        }

        setLoading(true)
        auth.signInWithEmailAndPassword(email, password)
            .addOnSuccessListener {
                lifecycleScope.launch {
                    val savedName = repo.getSavedName()
                    if (savedName.isNullOrBlank()) {
                        startActivity(Intent(this@LoginActivity, SetNameActivity::class.java))
                    } else {
                        goToDashboard()
                    }
                    finish()
                }
            }
            .addOnFailureListener { e ->
                setLoading(false)
                Toast.makeText(this, "Error: ${e.message}", Toast.LENGTH_LONG).show()
            }
    }

    private fun register() {
        val email = binding.etPhone.text.toString().trim()
        val password = binding.etPassword.text.toString().trim()

        if (email.isEmpty() || password.length < 6) {
            Toast.makeText(this, "Enter email and a password of at least 6 characters", Toast.LENGTH_SHORT).show()
            return
        }

        setLoading(true)
        auth.createUserWithEmailAndPassword(email, password)
            .addOnSuccessListener {
                startActivity(Intent(this@LoginActivity, SetNameActivity::class.java))
                finish()
            }
            .addOnFailureListener { e ->
                setLoading(false)
                Toast.makeText(this, "Error: ${e.message}", Toast.LENGTH_LONG).show()
            }
    }

    private fun goToDashboard() {
        startActivity(Intent(this, DashboardActivity::class.java))
        finish()
    }

    private fun setLoading(loading: Boolean) {
        binding.progressBar.visibility = if (loading) View.VISIBLE else View.GONE
        binding.btnSendOtp.isEnabled = !loading
        binding.btnRegister.isEnabled = !loading
    }
}