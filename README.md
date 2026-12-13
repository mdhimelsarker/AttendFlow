# AttendFlow Enterprise

**AttendFlow Enterprise** is an advanced, professional workforce and attendance management Android application developed by **NEXORA TECHNOLOGIES**. It provides secure employee authentication, biometric face recognition with liveness detection, GPS geofenced workplace validation, real-time field work tracking with OpenStreetMap, leave management, and personal attendance reporting.

---

## Key Features

### 1. Authentication & Session Management
- **Firebase Authentication:** Secure email and password login, registration, and password recovery.
- **Session Persistence:** Automatic session maintenance ensuring employees remain logged in and retain biometric registration states across app sessions.

### 2. Biometric Face Recognition & Liveness Detection
- **Google ML Kit & CameraX:** Real-time facial landmark detection and processing.
- **Liveness Verification:** Eye-blink detection to prevent photo spoofing during face registration and verification.
- **Cloud Firestore Feature Vector Storage:** Stores 8-dimensional geometric facial feature vectors directly in Cloud Firestore (`users/{uid}`), eliminating Firebase Storage biometric dependencies.

### 3. GPS Geofencing & Location Validation
- **Office Geofence:** Configured for **BRAC University - Main Campus** (Lat: 23.774403, Lng: 90.424728, Radius: 150m).
- **Haversine Distance Calculation:** Validates employee location accuracy and proximity before permitting attendance check-in and check-out.

### 4. Attendance Check-In / Check-Out
- **Sequential Validation:** Geofence verification and face verification prior to attendance logging.
- **Automated Calculations:** Automatically records check-in and check-out timestamps, detects late arrivals and early departures, and computes total working hours and overtime.

### 5. Attendance History & Filtering
- **Flexible Date Filtering:** Supports `All`, `This Week`, and `This Month` views.
- **Timezone Standardization:** Standardized using the `Asia/Dhaka` timezone with Monday start-of-week boundaries.

### 6. Field Work Tracking & OpenStreetMap (OSMDroid)
- **OSMDroid Integration:** Real interactive OpenStreetMap rendering with official OSM raster tiles and attribution.
- **Live Route Tracking:** Records route points (`RoutePoint`) during active field duties with foreground service support and displays path polylines and markers on the map.

### 7. Leave Management
- **Leave Application:** Apply for Sick, Casual, Annual, or Emergency leave with start/end dates and reasons.
- **Balance & History Tracking:** Tracks leave balances and application statuses (`Pending`, `Approved`, `Rejected`, `Cancelled`) with automatic balance refunds on cancellation.
- **Spark Plan Optimized:** Operates without Firebase Storage attachments to comply with free-tier limitations.

### 8. Employee Profile Management
- **Profile Details:** View and edit personal information (Full Name, Phone Number, Department) and inspect employment details (Employee ID, Designation, Joining Date).
- **Security:** Secure password update using Firebase Authentication.

### 9. NEXORA Enterprise Design System
- **Corporate Styling:** Built with a professional NEXORA palette (Primary Navy `#142B4A`, Primary Blue `#2878D0`, Background `#F4F6FA`, Surface White `#FFFFFF`, Border `#D5DCE7`).
- **Material 3 Design:** Consistent typography, rounded cards (14dp - 20dp radii), and accessible contrast for inputs, dropdowns, and buttons.

### 10. Web Admin Dashboard (Future Work / Partially Developed)
- **Admin Portal:** A companion web administration panel ([NEXORA Admin Dashboard](https://nexora-admin-himel15.vercel.app/)) currently under partial development. Designed to provide HR and administrators with centralized monitoring of employee attendance, leave requests, and field work tracking.

---

## Tech Stack & Architecture

- **Language:** Kotlin
- **Architecture:** MVVM (Model-View-ViewModel) + Repository Pattern
- **UI Components:** ViewBinding, Material Design 3, ConstraintLayout, RecyclerView, Glide
- **Asynchronous Programming:** Kotlin Coroutines & Flow
- **Firebase Services:**
  - Firebase Authentication
  - Cloud Firestore
- **Camera & AI:** CameraX, Google ML Kit Face Detection
- **Location & Maps:** Google Play Services Location, OSMDroid (OpenStreetMap)

---

## Project Structure

```text
com.attendflow.app
├── data
│   ├── model          # User, Attendance, Leave, FieldWork, RoutePoint, OfficeLocation, LeaveBalance
│   └── repository     # AuthRepository, UserRepository, AttendanceRepository, LeaveRepository, FieldWorkRepository
├── service            # LocationTrackingService
├── ui
│   ├── attendance     # CheckInOutActivity, AttendanceHistoryActivity, AttendanceAdapter
│   ├── auth           # LoginActivity, RegisterActivity, ForgotPasswordActivity, FaceVerificationActivity
│   ├── dashboard      # DashboardActivity, DashboardViewModel
│   ├── fieldwork      # FieldWorkActivity, FieldWorkViewModel, FieldWorkAdapter
│   ├── leave          # LeaveManagementActivity, LeaveManagementViewModel, LeaveAdapter
│   └── profile        # ProfileActivity, ProfileViewModel
└── utils              # GeofenceHelper, GeofenceBroadcastReceiver, LocationUtils, FaceEmbeddingUtils, ValidationUtils, Resource
```

---

## Getting Started & Setup

1. **Clone the repository:**
   ```bash
   git clone https://github.com/mdhimelsarker/AttendFlow.git
   ```
2. **Open in Android Studio:**
   - Open Android Studio (Ladybug / Jellyfish or newer).
   - Select **Open an existing project** and select the `AttendFlow` folder.
3. **Firebase Configuration:**
   - Create a project on [Firebase Console](https://console.firebase.google.com/).
   - Add an Android app with package name `com.attendflow.app`.
   - Download `google-services.json` and place it inside the `app/` folder.
   - Enable **Authentication (Email/Password)** and **Cloud Firestore**.
4. **Build & Run:**
   - Sync Gradle and run the app on an Android device or Emulator (Android 7.0+ / API 24+).

---

## License

This project is proprietary software developed for **NEXORA TECHNOLOGIES**.
