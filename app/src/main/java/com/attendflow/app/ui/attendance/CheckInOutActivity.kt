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
import com.attendflow.app.data.model.OfficeLocation
import com.attendflow.app.data.repository.GeofenceRepository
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
                    } else {
                        binding.tvStatusTitle.text = "Status: ${attendance.status}"
                        binding.tvCheckInDetail.text = "Check-In Time: ${attendance.checkInTime}"
                        binding.tvCheckOutDetail.text = "Check-Out Time: ${if (attendance.checkOutTime.isBlank()) "--" else attendance.checkOutTime}"
                        binding.tvWorkingHoursDetail.text = "Working Hours: ${if (attendance.totalWorkingHours.isBlank()) "--" else attendance.totalWorkingHours}"

                        if (attendance.checkOutTime.isNotBlank()) {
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
                    viewModel.loadTodayAttendance()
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
            val attendance = viewModel.attendanceState.value?.data
            if (attendance != null && attendance.checkInTime.isNotBlank()) {
                val message = if (attendance.checkOutTime.isNotBlank()) {
                    "Attendance for today is already completed."
                } else {
                    "You have already checked in for today. Please check out when ready."
                }
                Toast.makeText(this, message, Toast.LENGTH_LONG).show()
                return@setOnClickListener
            }

            verifyLocationAndProceed { lat, lng, acc, workplace ->
                pendingAction = { viewModel.checkIn(lat, lng, accuracy = acc, workplaceId = workplace.workplaceId, workplaceName = workplace.officeName) }
                launchFaceVerification()
            }
        }

        binding.btnCheckOut.setOnClickListener {
            val attendance = viewModel.attendanceState.value?.data
            if (attendance == null || attendance.checkInTime.isBlank()) {
                Toast.makeText(this, "Please check in first before checking out.", Toast.LENGTH_LONG).show()
                return@setOnClickListener
            }
            if (attendance.checkOutTime.isNotBlank()) {
                Toast.makeText(this, "Attendance for today is already completed.", Toast.LENGTH_LONG).show()
                return@setOnClickListener
            }

            verifyLocationAndProceed { lat, lng, acc, _ ->
                pendingAction = { viewModel.checkOut(lat, lng, accuracy = acc) }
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

    private fun verifyLocationAndProceed(onVerified: (Double, Double, Float, OfficeLocation) -> Unit) {
        if (!LocationUtils.hasLocationPermissions(this)) {
            Toast.makeText(this, "Location permission not granted", Toast.LENGTH_SHORT).show()
            checkLocationPermissions()
            return
        }

        if (!LocationUtils.isGpsEnabled(this)) {
            AlertDialog.Builder(this)
                .setTitle("GPS Disabled")
                .setMessage("Please enable GPS / Location services to perform attendance check-in or check-out.")
                .setPositiveButton("OK") { dialog, _ -> dialog.dismiss() }
                .show()
            return
        }

        binding.progressBar.visibility = View.VISIBLE
        CoroutineScope(Dispatchers.IO).launch {
            val location = LocationUtils.getCurrentLocation(this@CheckInOutActivity)
            val uid = viewModel.currentUser?.uid ?: ""
            val geofenceRepo = GeofenceRepository()
            val workplaces = geofenceRepo.getAssignedWorkplaces(uid).getOrDefault(emptyList())

            withContext(Dispatchers.Main) {
                binding.progressBar.visibility = View.GONE

                if (location == null) {
                    Toast.makeText(this@CheckInOutActivity, "Unable to get current GPS location. Please ensure GPS is enabled.", Toast.LENGTH_LONG).show()
                    return@withContext
                }

                if (LocationUtils.isStaleLocation(location, 120000)) {
                    Toast.makeText(this@CheckInOutActivity, "GPS location is stale. Please wait for a fresh GPS fix.", Toast.LENGTH_LONG).show()
                    return@withContext
                }

                val validation = LocationUtils.validateLocationInWorkplaces(
                    location.latitude,
                    location.longitude,
                    workplaces
                )

                if (!validation.isInside) {
                    AlertDialog.Builder(this@CheckInOutActivity)
                        .setTitle("Outside Workplace Geofence")
                        .setMessage(validation.message)
                        .setPositiveButton("OK") { dialog, _ -> dialog.dismiss() }
                        .show()
                } else {
                    val targetWorkplace = validation.closestWorkplace ?: OfficeLocation()
                    onVerified(location.latitude, location.longitude, location.accuracy, targetWorkplace)
                }
            }
        }
    }
}
