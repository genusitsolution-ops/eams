# EAMS Android architecture

Package `com.mark2day.eams`: a shared `core` plus one package per feature, single-Activity per
flow, Compose UI, Hilt for DI, `ViewModel` + `StateFlow` for screen state.

```text
com.mark2day.eams/
├── core/
│   ├── camera/          # CameraX selfie preview/capture, ML Kit QR scanner, JPEG preparation
│   ├── constants/       # API paths (ApiConstants) and base URL from BuildConfig
│   ├── device/          # Device metadata, root/emulator signals, battery, network type
│   ├── extensions/      # Activity helpers
│   ├── location/        # Single fresh high-accuracy fix (no cached positions), mock detection
│   ├── network/         # ApiService, envelope models, ApiResult/safeApiCall, ErrorCodes,
│   │                    #   AuthInterceptor (bearer, locale, device/update events), TokenAuthenticator (refresh)
│   ├── preferences/     # Session store; tokens encrypted by core/security
│   ├── security/        # Android Keystore AES-GCM token cipher
│   ├── session/         # App-wide session events (expired, device not approved, force update)
│   ├── theme/           # TEAL palette, brushes, typography
│   ├── ui/              # BaseActivity (routes session events), shared components, paging
│   └── util/            # Date/time formatting
├── feature/
│   ├── auth/            # Splash routing, OTP login, device verification
│   ├── attendance/      # Models, repository, Check-In/Out, QR scan, geofence map/status
│   ├── verification/    # Liveness + face verification, face enrollment
│   ├── dashboard/       # MainActivity (tabs), Home, History
│   ├── leave/           # Apply leave, my leaves, cancel
│   ├── notices/         # Notices & news, notifications
│   └── profile/         # Profile models/repository/screen
├── di/                  # NetworkModule
├── FlashScreenActivity.kt
└── TealApp.kt
```

Every API response uses one envelope `{success, message, data, errors[{code, field, detail}]}`.
`safeApiCall` turns it (and transport failures) into `ApiResult.Success` / `ApiResult.Failure`,
and screens branch on `ApiError.code`, never on message text.

Attendance flow:

```
Home ── attendance/status ──► permitted & available modes
  ├─ FACE: FaceVerificationActivity (liveness challenge → liveness → face verify)
  │        └─► CheckInActivity (location/verify → check-in | check-out)   ids valid 120 s
  └─ QR:   QrScanActivity (location/verify → scan → attendance/qr-scan)   server picks in/out
           (with face first when qr.require_face)
```

v1.1.0 — shift window and periodic location:

```
attendance/status ─► next_action + shift_window ─► AttendanceActionState (pure)
                                                   └─► Home button / note / shift card
punch 409 E_SHIFT_* ─► shiftRejectionText(ApiError.data.window …) ─► "Back to Home"

Home (visible, server says CHECK_OUT, permission granted)
  └─► LocationTrackingService (foreground, type=location, notification)
        loop: tracking-config ─(inactive)─► stop
              flush queue (same client_ref) ─► fresh fix ─► location/ping
              no permission / GPS off / no fix ─► location/tracking-status (no coordinates)
              wait interval_seconds (company setting; ~600 s)
        state ─► TrackingStore ─► HomeUiState.tracking ─► Home status row
```
The server stays authoritative for every decision; the client never computes shift windows.
