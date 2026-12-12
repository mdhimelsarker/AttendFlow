package com.attendflow.app.ui.profile

import android.net.Uri
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.attendflow.app.databinding.ActivityProfileBinding
import com.attendflow.app.databinding.DialogChangePasswordBinding
import com.attendflow.app.utils.Resource
import com.bumptech.glide.Glide

class ProfileActivity : AppCompatActivity() {

    private lateinit var binding: ActivityProfileBinding
    private val viewModel: ProfileViewModel by viewModels()
    private var selectedImageUri: Uri? = null

    private val getContent = registerForActivityResult(ActivityResultContracts.GetContent()) { uri: Uri? ->
        if (uri != null) {
            selectedImageUri = uri
            Glide.with(this).load(uri).circleCrop().into(binding.ivProfile)
        }
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityProfileBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupObservers()
        setupListeners()

        viewModel.loadProfile()
    }

    private fun setupObservers() {
        viewModel.userState.observe(this) { resource ->
            when (resource) {
                is Resource.Loading -> {
                    binding.progressBar.visibility = View.VISIBLE
                }
                is Resource.Success -> {
                    binding.progressBar.visibility = View.GONE
                    val user = resource.data
                    if (user != null) {
                        binding.etFullName.setText(user.name)
                        binding.etPhone.setText(user.phone)
                        binding.etEmail.setText(user.email)
                        binding.etEmployeeId.setText(user.employeeId)
                        binding.etDepartment.setText(user.department)
                        binding.etDesignation.setText(user.role.replaceFirstChar { it.uppercase() })
                        binding.etJoiningDate.setText(if (user.joiningDate.isNotBlank()) user.joiningDate else "N/A")

                        binding.tvHeaderName.text = user.name
                        binding.tvHeaderSub.text = "ID: ${user.employeeId} | Dept: ${user.department}"

                        if (user.profileImageUrl.isNotBlank()) {
                            Glide.with(this)
                                .load(user.profileImageUrl)
                                .circleCrop()
                                .into(binding.ivProfile)
                        }
                    }
                }
                is Resource.Error -> {
                    binding.progressBar.visibility = View.GONE
                    Toast.makeText(this, resource.message, Toast.LENGTH_SHORT).show()
                }
            }
        }

        viewModel.updateState.observe(this) { resource ->
            when (resource) {
                is Resource.Loading -> binding.progressBar.visibility = View.VISIBLE
                is Resource.Success -> {
                    binding.progressBar.visibility = View.GONE
                    Toast.makeText(this, resource.data, Toast.LENGTH_SHORT).show()
                }
                is Resource.Error -> {
                    binding.progressBar.visibility = View.GONE
                    Toast.makeText(this, resource.message, Toast.LENGTH_LONG).show()
                }
            }
        }

        viewModel.passwordState.observe(this) { resource ->
            when (resource) {
                is Resource.Loading -> binding.progressBar.visibility = View.VISIBLE
                is Resource.Success -> {
                    binding.progressBar.visibility = View.GONE
                    Toast.makeText(this, resource.data, Toast.LENGTH_SHORT).show()
                }
                is Resource.Error -> {
                    binding.progressBar.visibility = View.GONE
                    Toast.makeText(this, resource.message, Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun setupListeners() {
        binding.tvChangePhoto.setOnClickListener {
            getContent.launch("image/*")
        }

        binding.ivProfile.setOnClickListener {
            getContent.launch("image/*")
        }

        binding.btnSaveProfile.setOnClickListener {
            val name = binding.etFullName.text.toString().trim()
            val phone = binding.etPhone.text.toString().trim()
            val email = binding.etEmail.text.toString().trim()
            val department = binding.etDepartment.text.toString().trim()
            viewModel.updateProfile(name, phone, email, department, selectedImageUri)
        }

        binding.btnChangePassword.setOnClickListener {
            showChangePasswordDialog()
        }
    }

    private fun showChangePasswordDialog() {
        val dialogBinding = DialogChangePasswordBinding.inflate(layoutInflater)
        val dialog = AlertDialog.Builder(this)
            .setView(dialogBinding.root)
            .create()

        dialog.window?.setBackgroundDrawableResource(android.R.color.transparent)

        dialogBinding.btnCancel.setOnClickListener {
            dialog.dismiss()
        }

        dialogBinding.btnConfirm.setOnClickListener {
            val currentPass = dialogBinding.etCurrentPassword.text.toString().trim()
            val newPass = dialogBinding.etNewPassword.text.toString().trim()
            viewModel.changePassword(currentPass, newPass)
            dialog.dismiss()
        }

        dialog.show()
    }
}
