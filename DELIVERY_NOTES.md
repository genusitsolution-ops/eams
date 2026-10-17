# EAMS Android — delivery notes (v1.1.1, 17 Oct 2026)
QR scanning fix on top of 1.1.0: `feature/attendance/presentation/{QrScanViewModel, QrScanActivity}.kt`,
new `feature/attendance/model/QrScanPolicy.kt`, `core/network/ErrorCodes.kt` (`E_QR_WRONG_OFFICE`),
`src/test/.../ShiftAndTrackingLogicTest.kt` (+ `QrScanPolicyTest`), `app/build.gradle.kts`
(1.1.1 / 3), docs. Needs backend v5 for the server half of the fix (older backends still work, but
a refused scan there may still use up the location fix). Root cause: `CHANGELOG.md`.

---

# EAMS Android — delivery notes (v1.1.0, 17 Oct 2026)

Upgrade of the uploaded v1.0.0 project (kept unchanged as the rollback copy). Details:
`CHANGELOG.md` (behaviour), `TEST_REPORT_v1.1.0.md` (what was and was not tested),
`BUILD_AND_INSTALL.md` (build / sign / install / configure / device checklist).

## Changed files (vs the uploaded v1.0.0 ZIP)
**Modified:** `app/build.gradle.kts` (version 1.1.0 / code 2), `AndroidManifest.xml`,
`res/values/{strings,colors,themes}.xml`, `core/constants/ApiConstants.kt`,
`core/network/{ApiService, ApiEnvelope, ApiResult, AuthInterceptor, ErrorCodes}.kt`,
`core/ui/{BaseActivity, Components}.kt`, `feature/attendance/model/AttendanceModels.kt`,
`feature/attendance/presentation/{CheckInScreen, CheckInViewModel, QrScanActivity, QrScanViewModel}.kt`,
`feature/dashboard/presentation/{HomeScreen, HomeViewModel, MainActivity}.kt`,
`feature/leave/presentation/LeaveViewModel.kt` (form state moved out, unchanged), `README.md`.

**New:** `core/location/tracking/{LocationTrackingService, TrackingStore, TrackingRepository,
TrackingModels, TrackingPolicy}.kt`, `feature/attendance/model/AttendanceActionState.kt`,
`feature/dashboard/presentation/HomeUiState.kt`, `feature/leave/presentation/LeaveFormState.kt`,
`res/anim/screen_{open,close}_{enter,exit}.xml`, `res/drawable/ic_stat_location.xml`,
`src/test/.../ShiftAndTrackingLogicTest.kt`, `CHANGELOG.md`, `BUILD_AND_INSTALL.md`,
`TEST_REPORT_v1.1.0.md`, `test-results/`, `tools/sandbox-verification/` (not part of the build).

**No new dependencies.** No backend, database, OpenAPI or web-panel change was needed: every
endpoint used already exists in the v4 backend (verified in `routes.php`, the backend suites and
the contract capture).

## Security review (manifest and permissions)
| Item | Finding |
|---|---|
| Permissions | INTERNET, ACCESS_NETWORK_STATE, ACCESS_FINE/COARSE_LOCATION (asked at use), CAMERA, and new FOREGROUND_SERVICE, FOREGROUND_SERVICE_LOCATION, POST_NOTIFICATIONS (optional). **No** ACCESS_BACKGROUND_LOCATION, no boot receiver, no storage, no contacts |
| Exported components | Only the launcher activity (required). All other activities and the new service: `exported="false"`. No deep links, no receivers, no providers |
| Network | HTTPS only (`cleartextTrafficPermitted=false`, system trust store); release build refuses a non-https base URL |
| Tokens | Encrypted with an Android Keystore key; refresh on 401; logout / expiry clears session **and** the tracking queue/state |
| Backup | `allowBackup=false`, data-extraction rules exclude everything (also the new tracking prefs) |
| Logging | No `Log.*` calls; HTTP logging only in debug builds at BASIC (method/URL/status — no bodies, no coordinates) |
| Location data on device | Only unsent captures (max 8, max 30 min old) in app-private storage; cleared when sent, on logout and on session/device rejection |
| Attendance integrity | Server decides shift window, geofence, face, liveness and lateness; client never sends a verdict; duplicate punches blocked by in-flight flags, a 1.5 s launch guard, and the server |
| Secrets | None in source, Gradle files or this ZIP (no keystore, no `keystore.properties`, no `local.properties`, no API keys) |

## D-01 / D-02 (unchanged, pending)
- **D-01 Face recognition / liveness:** pending provider. Agreed wording: face recognition will be
  checked manually, and liveness will be attempted subject to technical feasibility and device
  capabilities. The app shows face mode as unavailable when the server says so; no simulated pass.
- **D-02 SMS / OTP gateway:** provider-independent, pending selection. Not configured, not
  purchased; real SMS delivery not tested. Test login uses the server's TEMP-TEST-OTP only.

---

# Previous: delivery notes v1.0.0 (10 Oct 2026)

## What was found in the submitted project
- Only `POST auth/request-otp` was wired. OTP verification was a hard-coded local check (`123456`), and
  no token was ever stored.
- The error parser expected `errors` as strings, while the API sends objects
  (`{code, field, detail}`), so every server error surfaced as a generic message.
- Device verification showed a fixed "Android-123456789"; face verification had no camera; check-in
  used a fixed Mumbai location and a simulated success; Home, History, Leave, Notices and Profile
  showed static sample data; leave Submit and most menu items did nothing.
- `MapProperties(isMyLocationEnabled = true)` was set without checking the permission (crash risk).
- `versionName "1.0"` would be treated by the server as older than `min_android_version 1.0.0`.

All of these are fixed. The approved TEAL design (dark-teal header, white rounded sheet, cyan
gradient buttons, splash art, reticle, checklists, geofence card, grid, bottom navigation) is kept.

## Files
**Rewritten / modified:** `app/build.gradle.kts`, `gradle/libs.versions.toml`,
`app/src/main/AndroidManifest.xml`, `res/xml/backup_rules.xml`, `res/xml/data_extraction_rules.xml`,
`FlashScreenActivity.kt`, `core/constants/ApiConstants.kt`, `core/network/ApiService.kt`,
`core/network/AuthInterceptor.kt`, `core/preferences/PreferenceManager.kt`, `core/theme/*`,
`di/NetworkModule.kt`, `feature/auth/presentation/*` (Login, Device Verification),
`feature/attendance/presentation/CheckIn*`, `feature/verification/presentation/FaceVerification*`,
`feature/dashboard/presentation/MainActivity.kt`, `.gitignore`, `ARCHITECTURE.md`.

**New:** `core/network/{ApiEnvelope, ApiResult, ErrorCodes, TokenAuthenticator}.kt`,
`core/{security/TokenCipher, session/SessionEvents, device/DeviceInfo, location/LocationClient,
camera/CameraPreview, camera/ImageUtils, ui/BaseActivity, ui/Components, ui/Paging, util/TimeUtils}.kt`,
`feature/auth/{data/AuthRepository, model/AuthModels, presentation/SplashViewModel,
presentation/DeviceVerificationViewModel}.kt`, `feature/attendance/{data/AttendanceRepository,
model/AttendanceModels, presentation/AttendanceComponents, presentation/QrScan*}.kt`,
`feature/verification/presentation/{FaceEnrollmentActivity, FaceVerificationViewModel}.kt`,
`feature/dashboard/presentation/{Home*, History*}.kt`, `feature/leave/**`, `feature/notices/**`,
`feature/profile/**`, `res/xml/network_security_config.xml`, `src/test/.../AppLogicTest.kt`, `README.md`.

**Removed (replaced):** the mock `OfficeLocationRepository`, `NetworkResult`/`SafeApiCall`/
`ApiErrorResponse`/`BaseApiResponse` (merged into the new network layer), the auth `domain`/`model`
sub-packages and `AuthRepositoryModule` (replaced by `AuthRepository`).

**New dependencies:** CameraX 1.4.2 (core, camera2, lifecycle, view), ML Kit barcode-scanning 17.3.0
(bundled, offline), lifecycle-runtime-compose (version already in the catalog). Nothing else.

## Testing — what was and was not done
| Check | Result |
|---|---|
| Gradle build / APK | **Not run.** This workspace cannot reach Google Maven, Maven Central or the Gradle distribution server, and has no Android SDK. Build in Android Studio (README §1) |
| Kotlin syntax, all 67 Kotlin sources + 3 Gradle scripts | Parsed with a Kotlin grammar: 0 errors (one real error found and fixed: a nested `/*` inside a comment) |
| Network, session, security, repositories, all view models | Type-checked with the Kotlin 2.2 compiler against API stubs of Android/Retrofit/OkHttp/coroutines: 0 errors |
| Decision logic (`AppLogicTest`) | Passed: mode selection incl. today's live state (face unavailable, QR available), error wording, leave day count/validation, time formatting |
| Compose screens and activities | Syntax- and import-checked only; Compose libraries were not available to compile them |
| Live API | Only `GET app/config` reachable from here (confirmed live; face and SMS providers unavailable). No POST call was made, so nothing was created or rate-limited on the server |
| On a phone | Not possible here |

### Device test checklist (test number 9657274053 with the server test OTP)
1. Launch → Login → Get OTP shows "Test mode is on"; enter the test OTP → Device Verification shows
   this phone's real ID and "Pending".
2. Request Access with a reason; approve the device in Company Panel → Devices; Check Status shows
   Approved → Log In Again → Home.
3. Home shows name, today's status, Check-In button; the mode dialog shows Face disabled
   ("Face verification is currently unavailable") and QR enabled.
4. QR: allow camera + location → geofence card → scan the station display → success panel with
   server time, station and "Face check: Not performed". Scan again within 10 min → "too soon".
5. Start / end a break; History lists today; apply a leave, see it in My Leaves, cancel it.
6. Notices (Marathi phone language → Marathi content where published), Notifications, Profile,
   Logout. Turn airplane mode on at each screen: an error with Retry, no crash.
7. Release: install the signed APK and repeat 1 and 4.

## Server-side items to raise (not changed here)
- **Liveness with a real provider (D-01).** `POST face/liveness` takes one uploaded `frames` image.
  Providers such as AWS Rekognition *Face Liveness* use their own streaming session/SDK rather than a
  single image; when the provider is chosen, confirm its liveness input matches this contract, or the
  API and the app's capture step will need a change.
- A device-pending token keeps its scope after approval, so the employee must log in again after
  the admin approves the device (the app handles this). If a seamless upgrade is preferred, the
  server would need to re-issue a full token on `device/status` once approved.
