package com.attendflow.app.ui.dashboard

import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.ImageView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import androidx.core.view.GravityCompat
import com.attendflow.app.R
import com.attendflow.app.databinding.ActivityDashboardBinding
import com.attendflow.app.ui.attendance.AttendanceHistoryActivity
import com.attendflow.app.ui.attendance.CheckInOutActivity
import com.attendflow.app.ui.auth.FaceVerificationActivity
import com.attendflow.app.ui.auth.LoginActivity
import com.attendflow.app.ui.fieldwork.FieldWorkActivity
import com.attendflow.app.ui.leave.LeaveManagementActivity
import com.attendflow.app.ui.profile.ProfileActivity
import com.attendflow.app.utils.GeofenceHelper
import com.attendflow.app.utils.LocationUtils
import com.attendflow.app.utils.Resource
import com.bumptech.glide.Glide
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@androidx.camera.core.ExperimentalGetImage
class DashboardActivity : AppCompatActivity() {

    private lateinit var binding: ActivityDashboardBinding
    private val viewModel: DashboardViewModel by viewModels()
    private var hasPromptedFaceRegistration = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        if (viewModel.currentUser == null) {
            navigateToLogin()
            return
        }

        try {
            binding = ActivityDashboardBinding.inflate(layoutInflater)
            setContentView(binding.root)

            setupNavigationDrawer()
            setupDateTime()
            setupObservers()
            setupListeners()
        } catch (e: Exception) {
            e.printStackTrace()
            Toast.makeText(this, "Error initializing dashboard: ${e.message}", Toast.LENGTH_LONG).show()
        }
    }

    private fun setupNavigationDrawer() {
        try {
            binding.navigationView.inflateHeaderView(R.layout.nav_header_dashboard)
            binding.navigationView.inflateMenu(R.menu.nav_menu_dashboard)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    override fun onResume() {
        super.onResume()
        viewModel.loadDashboardData()
        registerGeofence()
    }

    private fun registerGeofence() {
        CoroutineScope(Dispatchers.IO).launch {
            try {
                val office = LocationUtils.fetchOfficeLocation()
                withContext(Dispatchers.Main) {
                    val geofenceHelper = GeofenceHelper(this@DashboardActivity)
                    geofenceHelper.registerOfficeGeofence(office)
                }
            } catch (e: Exception) {
                e.printStackTrace()
            }
        }
    }

    private fun setupDateTime() {
        try {
            val currentDateTime = SimpleDateFormat("EEEE, dd MMM yyyy", Locale.getDefault()).format(Date())
            binding.tvDateTime.text = "Date: $currentDateTime"
        } catch (e: Exception) {
            e.printStackTrace()
        }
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
                        binding.tvWelcomeName.text = "Welcome, ${user.name}"
                        binding.tvEmployeeDetails.text = "ID: ${user.employeeId} | Dept: ${user.department}"

                        // Update Navigation Drawer Header safely
                        try {
                            if (binding.navigationView.headerCount > 0) {
                                val headerView = binding.navigationView.getHeaderView(0)
                                val navHeaderName = headerView.findViewById<TextView>(R.id.navHeaderName)
                                val navHeaderDetails = headerView.findViewById<TextView>(R.id.navHeaderDetails)
                                val navHeaderImage = headerView.findViewById<ImageView>(R.id.navHeaderImage)

                                navHeaderName?.text = user.name
                                navHeaderDetails?.text = "ID: ${user.employeeId} | Dept: ${user.department}"
                                if (user.profileImageUrl.isNotBlank() && navHeaderImage != null) {
                                    Glide.with(this)
                                        .load(user.profileImageUrl)
                                        .circleCrop()
                                        .into(navHeaderImage)
                                }
                            }
                        } catch (e: Exception) {
                            e.printStackTrace()
                        }

                        // If face is not registered yet, prompt face registration dialog once per session
                        if (!user.isFaceRegistered && !hasPromptedFaceRegistration) {
                            hasPromptedFaceRegistration = true
                            if (!isFinishing && !isDestroyed) {
                                try {
                                    AlertDialog.Builder(this)
                                        .setTitle("Face Registration Required")
                                        .setMessage("You have not registered your face yet. Would you like to register now for face-verified attendance?")
                                        .setPositiveButton("Register Now") { _, _ ->
                                            val intent = Intent(this, FaceVerificationActivity::class.java).apply {
                                                putExtra(FaceVerificationActivity.EXTRA_MODE, FaceVerificationActivity.MODE_REGISTER)
                                            }
                                            startActivity(intent)
                                        }
                                        .setNegativeButton("Later") { dialog, _ ->
                                            dialog.dismiss()
                                        }
                                        .show()
                                } catch (e: Exception) {
                                    e.printStackTrace()
                                }
                            }
                        }
                    }
                }
                is Resource.Error -> {
                    binding.progressBar.visibility = View.GONE
                    Toast.makeText(this, resource.message ?: "Failed to load profile", Toast.LENGTH_SHORT).show()
                }
            }
        }

        viewModel.attendanceState.observe(this) { resource ->
            when (resource) {
                is Resource.Loading -> {}
                is Resource.Success -> {
                    val attendance = resource.data
                    if (attendance == null) {
                        binding.tvAttendanceStatus.text = "Status: Not Checked In"
                        binding.tvCheckInTime.text = "Check-In: --"
                        binding.tvCheckOutTime.text = "Check-Out: --"
                        binding.tvWorkingHours.text = "Working Hours: --"
                    } else {
                        binding.tvAttendanceStatus.text = "Status: ${attendance.status} (${if (attendance.checkOutTime.isBlank()) "Checked In" else "Completed"})"
                        binding.tvCheckInTime.text = "Check-In: ${attendance.checkInTime}"
                        binding.tvCheckOutTime.text = "Check-Out: ${if (attendance.checkOutTime.isBlank()) "--" else attendance.checkOutTime}"
                        binding.tvWorkingHours.text = "Working Hours: ${if (attendance.totalWorkingHours.isBlank()) "--" else attendance.totalWorkingHours}"
                    }
                }
                is Resource.Error -> {
                    binding.tvAttendanceStatus.text = "Status: Error loading attendance"
                }
            }
        }
    }

    private fun setupListeners() {
        // Open Navigation Drawer on Top Left Hamburger Icon Click
        binding.toolbar.setNavigationOnClickListener {
            binding.drawerLayout.openDrawer(GravityCompat.START)
        }

        // Navigation Drawer Item Selection
        binding.navigationView.setNavigationItemSelectedListener { menuItem ->
            binding.drawerLayout.closeDrawer(GravityCompat.START)
            when (menuItem.itemId) {
                R.id.nav_check_in_out -> {
                    startActivity(Intent(this, CheckInOutActivity::class.java))
                    true
                }
                R.id.nav_attendance_history -> {
                    startActivity(Intent(this, AttendanceHistoryActivity::class.java))
                    true
                }
                R.id.nav_leave -> {
                    startActivity(Intent(this, LeaveManagementActivity::class.java))
                    true
                }
                R.id.nav_field_work -> {
                    startActivity(Intent(this, FieldWorkActivity::class.java))
                    true
                }
                R.id.nav_profile -> {
                    startActivity(Intent(this, ProfileActivity::class.java))
                    true
                }
                R.id.nav_logout -> {
                    viewModel.logout()
                    Toast.makeText(this, "Logged out successfully", Toast.LENGTH_SHORT).show()
                    navigateToLogin()
                    true
                }
                else -> false
            }
        }

        // Main Screen Grid Quick Buttons
        binding.btnCheckInOut.setOnClickListener {
            startActivity(Intent(this, CheckInOutActivity::class.java))
        }

        binding.btnAttendanceHistory.setOnClickListener {
            startActivity(Intent(this, AttendanceHistoryActivity::class.java))
        }

        binding.btnProfile.setOnClickListener {
            startActivity(Intent(this, ProfileActivity::class.java))
        }

        binding.btnLeaveManagement.setOnClickListener {
            startActivity(Intent(this, LeaveManagementActivity::class.java))
        }

        binding.btnFieldWork.setOnClickListener {
            startActivity(Intent(this, FieldWorkActivity::class.java))
        }

        binding.btnLogout.setOnClickListener {
            viewModel.logout()
            Toast.makeText(this, "Logged out successfully", Toast.LENGTH_SHORT).show()
            navigateToLogin()
        }
    }

    private fun navigateToLogin() {
        val intent = Intent(this, LoginActivity::class.java)
        intent.flags = Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_CLEAR_TASK
        startActivity(intent)
        finish()
    }
}
