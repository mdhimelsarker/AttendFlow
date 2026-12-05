# AttendFlow 📱

**AttendFlow** is a modern, feature-rich Android application designed for smart attendance tracking, face verification with liveness detection, geofenced workplace validation, leave management, and field work GPS tracking.

---

## 🚀 Key Features

### 🔐 1. Authentication & Security
- **Email & Password Authentication:** Secure login and registration powered by **Firebase Authentication**.
- **Forgot Password:** Self-service password reset via email link.
- **Persistent Session:** Auto-login for authenticated users across app sessions.

### 👤 2. Face Verification & Liveness Detection
- **ML Kit & CameraX:** Powered by **Google ML Kit Face Detection** and **CameraX**.
- **Liveness Detection (Anti-Spoofing):** Real-time eye-blink detection to prevent photo spoofing before attendance or face registration.
- **Firebase Storage:** Secure profile face image storage.

### 📍 3. Geofencing & Workplace Validation
- **GPS Distance Validation:** Validates that employees are within a 100-meter radius of the office before allowing check-in/out.
- **Background Geofence Alerts:** Uses **Google Play Services Geofencing API** to send push notifications when entering or exiting the office zone.

### ⏱️ 4. Attendance Check-In / Check-Out
- **Real-Time Logging:** Automatic check-in and check-out time logging.
- **Late Detection:** Automatically flags attendance as **Late** if checked in after office start time (e.g., 09:30 AM).
- **Working Hours Calculator:** Automatically calculates total working hours.
- **Attendance History:** Searchable history of past attendance records.

### 🗺️ 5. Field Work Tracking & OpenStreetMap
- **MapLibre Native Integration:** OpenStreetMap integration via **MapLibre Android SDK**.
- **Live GPS Route Recording:** Periodically records user coordinates every 30 seconds during active field duties and syncs to Cloud Firestore.

### 📝 6. Leave Management
- **Apply for Leave:** Submit leave requests with types (*Sick, Casual, Annual, Emergency*), date picker ranges, and reasons.
- **Status Filter Chips:** Filter leave applications by status (*All, Pending, Approved, Rejected*).

### 👤 7. User Profile Management
- View and update **Full Name**, **Phone Number**, **Email Address**, and **Department**.
- View read-only company details: **Employee ID**, **Designation/Role**, and **Joining Date**.
- Upload and change **Profile Picture** stored in Firebase Storage.
- **Change Password:** Secure re-authentication and password update.

### 🎨 8. Navigation Drawer & Material 3 UI
- **Side Navigation Drawer:** Material 3 `DrawerLayout` + `NavigationView` with a hamburger toggle button (`☰`).
- **Dynamic Header:** Live user profile picture, name, employee ID, and department displayed in the drawer header.

---

## 🛠️ Tech Stack & Architecture

- **Language:** Kotlin
- **Architecture:** MVVM (Model-View-ViewModel) + Repository Pattern
- **UI Components:** ViewBinding, Material Design 3, ConstraintLayout, RecyclerView, Glide
- **Asynchronous Programming:** Kotlin Coroutines & Flow
- **Firebase Services:**
  - Firebase Authentication
  - Cloud Firestore
  - Firebase Storage
- **Camera & AI:** CameraX, Google ML Kit Face Detection
- **Location & Maps:** Google Play Services Location & Geofencing, MapLibre Native Android SDK (OpenStreetMap)

---

## 📂 Project Structure

```text
com.attendflow.app
├── data
│   ├── model          # User, Attendance, Leave, FieldWork, RoutePoint, OfficeLocation
│   └── repository     # AuthRepository, UserRepository, AttendanceRepository, LeaveRepository, FieldWorkRepository
├── ui
│   ├── attendance     # CheckInOutActivity, AttendanceHistoryActivity
│   ├── auth           # LoginActivity, RegisterActivity, ForgotPasswordActivity, FaceVerificationActivity
│   ├── dashboard      # DashboardActivity, DashboardViewModel
│   ├── fieldwork      # FieldWorkActivity, FieldWorkViewModel
│   ├── leave          # LeaveManagementActivity, LeaveManagementViewModel
│   └── profile        # ProfileActivity, ProfileViewModel
└── utils              # GeofenceHelper, GeofenceBroadcastReceiver, LocationUtils, ValidationUtils, Resource
```

---

## ⚡ Getting Started & Setup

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
   - Enable **Authentication (Email/Password)**, **Cloud Firestore**, and **Firebase Storage**.
4. **Build & Run:**
   - Sync Gradle and run the app on an Android device or Emulator (Android 7.0+ / API 24+).

---

## 📜 License

This project is open source and available under the [MIT License](LICENSE).
