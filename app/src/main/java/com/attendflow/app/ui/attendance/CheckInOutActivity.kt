package com.attendflow.app.ui.attendance

import android.Manifest
import android.content.Intent
import android.os.Bundle
import android.view.View
import android.widget.Toast
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.appcompat.app.AlertDialog
import androidx.appcompat.app.AppCompatActivity
import com.attendflow.app.databinding.ActivityCheckInOutBinding
import com.attendflow.app.ui.auth.FaceVerificationActivity
import com.attendflow.app.utils.LocationUtils
import com.attendflow.app.utils.Resource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class CheckInOutActivity : AppCompatActivity() {

    private lateinit var binding: ActivityCheckInOutBinding
    private val viewModel: CheckInOutViewModel by viewModels()

    private var pendingAction: (() -> Unit)? = null

    private val locationPermissionLauncher = registerForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) { permissions ->
        val granted = permissions[Manifest.permission.ACCESS_FINE_LOCATION] == true ||
                permissions[Manifest.permission.ACCESS_COARSE_LOCATION] == true
        if (!granted) {
            Toast.makeText(this, "Location permission is required for attendance verification", Toast.LENGTH_LONG).show()
        }
    }

    private val faceVerificationLauncher = registerForActivityResult(
        ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == RESULT_OK) {
            Toast.makeText(this, "Face Verification Passed!", Toast.LENGTH_SHORT).show()
            pendingAction?.invoke()
        } else {
            Toast.makeText(this, "Face Verification Cancelled or Failed", Toast.LENGTH_SHORT).show()
        }
        pendingAction = null
    }

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        binding = ActivityCheckInOutBinding.inflate(layoutInflater)
        setContentView(binding.root)

        setupDate()
        setupObservers()
        setupListeners()
        checkLocationPermissions()

        viewModel.loadTodayAttendance()
    }

    private fun checkLocationPermissions() {
        if (!LocationUtils.hasLocationPermissions(this)) {
            locationPermissionLauncher.launch(
                arrayOf(
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.ACCESS_COARSE_LOCATION
                )
            )
        }
    }

    private fun setupDate() {
        val dateStr = SimpleDateFormat("EEEE, dd MMM yyyy", Locale.getDefault()).format(Date())
        binding.tvCurrentDate.text = "Date: $dateStr"
    }

    private fun setupObservers() {
        viewModel.attendanceState.observe(this) { resource ->
            when (resource) {
                is Resource.Loading -> {}
                is Resource.Success -> {
                    val attendance = resource.data
                    if (attendance == null) {
                        binding.tvStatusTitle.text = "Not Checked In Today"
                        binding.tvCheckInDetail.text = "Check-In Time: --"
                        binding.tvCheckOutDetail.text = "Check-Out Time: --"
                        binding.tvWorkingHoursDetail.text = "Working Hours: --"
                        binding.btnCheckIn.isEnabled = true
                        binding.btnCheckOut.isEnabled = false
                    } else {
                        binding.tvStatusTitle.text = "Status: ${attendance.status}"
                        binding.tvCheckInDetail.text = "Check-In Time: ${attendance.checkInTime}"
                        binding.tvCheckOutDetail.text = "Check-Out Time: ${if (attendance.checkOutTime.isBlank()) "--" else attendance.checkOutTime}"
                        binding.tvWorkingHoursDetail.text = "Working Hours: ${if (attendance.totalWorkingHours.isBlank()) "--" else attendance.totalWorkingHours}"

                        if (attendance.checkInTime.isNotBlank() && attendance.checkOutTime.isBlank()) {
                            binding.btnCheckIn.isEnabled = false
                            binding.btnCheckOut.isEnabled = true
                        } else if (attendance.checkOutTime.isNotBlank()) {
                            binding.btnCheckIn.isEnabled = false
                            binding.btnCheckOut.isEnabled = false
                            binding.tvStatusTitle.text = "Attendance Completed for Today"
                        }
                    }
                }
                is Resource.Error -> {
                    Toast.makeText(this, resource.message, Toast.LENGTH_SHORT).show()
                }
            }
        }

        viewModel.actionState.observe(this) { resource ->
            when (resource) {
                is Resource.Loading -> {
                    binding.progressBar.visibility = View.VISIBLE
                }
                is Resource.Success -> {
                    binding.progressBar.visibility = View.GONE
                    Toast.makeText(this, resource.data, Toast.LENGTH_SHORT).show()
                }
                is Resource.Error -> {
                    binding.progressBar.visibility = View.GONE
                    Toast.makeText(this, resource.message ?: "Action failed", Toast.LENGTH_LONG).show()
                }
            }
        }
    }

    private fun setupListeners() {
        binding.btnCheckIn.setOnClickListener {
            verifyLocationAndProceed { lat, lng ->
                pendingAction = { viewModel.checkIn(lat, lng) }
                launchFaceVerification()
            }
        }

        binding.btnCheckOut.setOnClickListener {
            verifyLocationAndProceed { lat, lng ->
                pendingAction = { viewModel.checkOut(lat, lng) }
                launchFaceVerification()
            }
        }
    }

    private fun launchFaceVerification() {
        val intent = Intent(this, FaceVerificationActivity::class.java).apply {
            putExtra(FaceVerificationActivity.EXTRA_MODE, FaceVerificationActivity.MODE_VERIFY)
        }
        faceVerificationLauncher.launch(intent)
    }

    private fun verifyLocationAndProceed(onVerified: (Double, Double) -> Unit) {
        if (!LocationUtils.hasLocationPermissions(this)) {
            Toast.makeText(this, "Location permission not granted", Toast.LENGTH_SHORT).show()
            checkLocationPermissions()
            return
        }

        binding.progressBar.visibility = View.VISIBLE
        CoroutineScope(Dispatchers.IO).launch {
            val location = LocationUtils.getCurrentLocation(this@CheckInOutActivity)
            val office = LocationUtils.fetchOfficeLocation()

            withContext(Dispatchers.Main) {
                binding.progressBar.visibility = View.GONE

                if (location == null) {
                    Toast.makeText(this@CheckInOutActivity, "Unable to get current GPS location. Please ensure GPS is enabled.", Toast.LENGTH_LONG).show()
                    return@withContext
                }

                val distance = LocationUtils.calculateDistance(
                    location.latitude,
                    location.longitude,
                    office.officeLat,
                    office.officeLng
                )

                if (distance > office.geofenceRadiusMeters) {
                    val distanceFormatted = String.format(Locale.getDefault(), "%.1f", distance)
                    AlertDialog.Builder(this@CheckInOutActivity)
                        .setTitle("Outside Workplace Geofence")
                        .setMessage("You are $distanceFormatted meters away from ${office.officeName}. You must be within ${office.geofenceRadiusMeters} meters to check-in/out.")
                        .setPositiveButton("OK") { dialog, _ -> dialog.dismiss() }
                        .show()
                } else {
                    onVerified(location.latitude, location.longitude)
                }
            }
        }
    }
}
