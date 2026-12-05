package com.attendflow.app.ui.auth

import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.attendflow.app.databinding.ActivityForgotPasswordBinding
import com.attendflow.app.utils.Resource

class ForgotPasswordActivity : AppCompatActivity() {

    private lateinit var binding: ActivityForgotPasswordBinding
    private val viewModel: ForgotPasswordViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityForgotPasswordBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupObservers()
        setupListeners()
    }

    private fun setupObservers() {
        viewModel.resetState.observe(this) { resource ->
            when (resource) {
                is Resource.Loading -> {
                    binding.progressBar.visibility = View.VISIBLE
                    binding.btnSendResetLink.isEnabled = false
                }
                is Resource.Success -> {
                    binding.progressBar.visibility = View.GONE
                    binding.btnSendResetLink.isEnabled = true
                    
                    AlertDialog.Builder(this)
                        .setTitle("Reset Email Sent")
                        .setMessage("Password reset instructions have been sent to your email address. Please check your inbox or spam folder.")
                        .setPositiveButton("OK") { dialog, _ ->
                            dialog.dismiss()
                            finish()
                        }
                        .setCancelable(false)
                        .show()
                }
                is Resource.Error -> {
                    binding.progressBar.visibility = View.GONE
                    binding.btnSendResetLink.isEnabled = true
                    Toast.makeText(this, resource.message ?: "An error occurred", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun setupListeners() {
        binding.btnSendResetLink.setOnClickListener {
            val email = binding.etEmail.text.toString().trim()
            viewModel.sendPasswordReset(email)
        }

        binding.tvBackToLogin.setOnClickListener {
            finish()
        }
    }
}
