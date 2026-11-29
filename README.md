# EAMS (TEAL) — Android employee app

Kotlin · Jetpack Compose · Hilt · Retrofit/OkHttp · CameraX · ML Kit (QR) · Google Maps.
Talks to the hosted EAMS REST API v1 (`https://mark2day.com/api/v1/` by default).

## 1. Build

Requirements: the Android Studio version that matches this project (AGP 9.4.1, Gradle 9.6.0,
compileSdk/targetSdk 37), JDK 17+, and internet access to Google Maven and Maven Central.

1. Open the `EAMS` folder in Android Studio and let Gradle sync.
2. Optional settings in `~/.gradle/gradle.properties` (or the project `gradle.properties`):
   ```properties
   # API base URL; must be https:// for release builds. Default: https://mark2day.com/api/v1/
   eamsApiBaseUrl=https://mark2day.com/api/v1/
   # Google Maps SDK for Android key. Leave unset to hide the map (coordinates are shown instead).
   mapsApiKey=YOUR_KEY
   ```
3. Debug APK: `./gradlew assembleDebug` → `app/build/outputs/apk/debug/app-debug.apk`
   (full step-by-step build, checksum, install and device-test guide: `BUILD_AND_INSTALL.md`)
4. Unit tests: `./gradlew test`
5. Signed release APK: create `keystore.properties` in the project root (it is git-ignored):
   ```properties
   storeFile=release.jks
   storePassword=...
   keyAlias=...
   keyPassword=...
   ```
   then `./gradlew assembleRelease` → `app/build/outputs/apk/release/app-release.apk`.
   Without `keystore.properties` the release APK is unsigned and cannot be installed.

`versionName` is `1.2.0`, `versionCode` 4 (three parts on purpose: the server compares it with PHP
`version_compare()` against `min_android_version`, and `1.0` would count as older than `1.0.0`).

## 2. What the app does (screen → API)

| Screen | API calls |
|---|---|
| Splash | `GET app/version-check` (forced-update dialog on 426), `GET auth/session` |
| Login — OTP or Password (v1.2.0 switch) | OTP: `POST auth/request-otp`, `POST auth/resend-otp` (cooldown timer), `POST auth/verify-otp`. Password: `POST auth/login-password` (same device metadata; generic `E_INVALID_CREDENTIALS`; `E_LOGIN_LOCKED` shows a countdown). Both send device metadata and root/emulator flags |
| Change / Set Password (v1.2.0) | `POST auth/change-password`. Forced (no back) after a temporary password from HR (`must_change_password`), or when any call answers 403 `E_PASSWORD_CHANGE_REQUIRED`; also from Profile → Change Password / Set a Password |
| Device Verification | `GET device/status` (polled every 30 s), `POST device/second-request`; after approval the user logs in again to get a full-scope token |
| Home | `GET profile/me`, `GET attendance/today`, `GET attendance/status`, `GET notifications/unread-count`, `POST break/start`, `POST break/end`. v1.1.0: the shift card and the main button come from `attendance/status` → `next_action` (`CHECK_IN`/`CHECK_OUT`/`DONE`/`CLOSED`) and `shift_window` (state, window times, lateness, approved exception); breaks only while `next_action = CHECK_OUT` |
| Location updates while on duty (v1.1.0) | Foreground service: `GET location/tracking-config` each cycle (stops when `tracking_active` is false), one fresh fix → `POST location/ping` with a per-capture `client_ref` (retries reuse it), `POST location/tracking-status` when permission / GPS / fix is unavailable. Interval = company setting `location.ping_interval_seconds` (set 600 for ~10 min) |
| Mark attendance — mode choice | `permitted_modes` / `verification_modes` from `attendance/status`; only permitted modes are offered, unavailable ones are shown disabled with the reason |
| Face Verification (face mode) | `POST face/liveness/challenge` → `POST face/liveness` (frame) → `POST face/verify` (selfie). Stops honestly on `E_FACE_PROVIDER_UNAVAILABLE`; offers enrollment on `E_FACE_NOT_ENROLLED` |
| Check-In / Check-Out | `GET location/approved-locations` (map), `POST location/verify` (fresh fix, mock flag), `POST attendance/check-in` or `check-out` with the three single-use event ids; 120 s countdown and "Verify again". v1.1.0: 409 `E_SHIFT_NOT_STARTED` / `E_SHIFT_ENDED` / `E_NON_WORKING_DAY` / `E_CHECKOUT_CLOSED` show the server's window times and end the flow with "Back to Home" |
| QR Scan (QR mode) | `POST location/verify`, then `POST attendance/qr-scan`; the server decides check-in vs check-out; face ids are added only when `qr.require_face`. 1.1.1: after a refusal the camera pauses (Scan Again); location refusals take a fresh fix first; `E_QR_WRONG_OFFICE` when the station is not at the employee's office (backend v5) |
| Face Enrollment | `GET face/enroll-status`, `POST face/enroll` |
| Attendance History | `GET attendance/history` (paged) |
| Apply Leave / My Leaves | `GET leave/types`, `GET leave/balance`, `POST leave/apply`, `GET leave/history`, `POST leave/{id}/cancel` |
| Notices & News | `GET notices?type=NOTICE|NEWS`, `GET notices/{id}`, `POST notices/{id}/read` (acknowledge when required); `Accept-Language` picks Marathi or English |
| Notifications | `GET notifications`, `POST notifications/read-all` |
| Profile | `GET profile/me` (details, face status, devices, v1.2.0 `photo` + `login`), `GET profile/photo` (bearer, image bytes; 404 → default avatar), `POST auth/logout` |
| Home header (v1.2.0) | Profile photo from `GET profile/photo` (in-memory only, re-fetched when `photo.version` changes), initials when there is none |

Session handling: bearer token on every call; on 401 the app rotates the token once with
`POST auth/refresh-token` and retries; a rejected refresh logs the user out. A 403
`E_DEVICE_NOT_APPROVED` on any call routes to Device Verification. Tokens are encrypted with an
Android Keystore key; backups and device transfer of app data are disabled.

Security rules the client follows: HTTPS only (cleartext blocked, no certificate shortcuts);
the server decides geofence, face, liveness and timing; the app never sends its own geofence
verdict, never uses cached coordinates, never fakes a face result, never stores or logs the QR
text, deletes selfies after upload, and logs no request bodies (debug builds log method/URL/status only).

## 3. External setup the app depends on

| Item | Status / action |
|---|---|
| **D-01 face / liveness provider** | Unconfigured on the live server (`GET app/config` → `face_available: false`). Face mode therefore stops with "Face verification is not available"; QR mode works. Configure the provider on the server to enable face mode — no app change needed |
| **D-02 SMS gateway** | Unconfigured. Only the server's test number (TEMP-TEST-OTP, e.g. `9657274053` with the fixed test OTP) can log in. The OTP field accepts 4–8 digits so the 5-digit test code works; set `TEST_OTP_ENABLED=false` before go-live |
| QR attendance | Company Admin must enable QR, create a station on an approved location and open its display link on a screen at the office |
| Device approval | First login creates a pending device; approve it in Company Panel → Devices, then log in again |
| Google Maps key | Optional (`mapsApiKey`). Restrict it to package `com.mark2day.eams` and your signing certificate SHA-1 |
| Release keystore | Yours to create and keep safe (`keystore.properties`) |

## 4. Not in this build (outside the requested scope)

- Client meetings (field visits) and attendance rewards (Change Request v2 screens A-25 to A-28).
  The server supports them; the app does not call them. (Periodic location while checked in was
  added in v1.1.0; it is started from the app only for a checked-in employee, so a meeting started
  outside the app is not tracked by the app.)
- Risk alerts / re-verification screen (A-18) — needs the face provider anyway.
- Push notifications (FCM): needs a Firebase project and `google-services.json`. In-app
  notifications are shown from `GET notifications`.

## 5. Testing status

**v1.2.0:** see `TEST_REPORT_v1.2.0.md` — 36/36 unit tests (real compile with `-Werror`), 0 syntax errors in 82 sources, backend v6 suite 181/181. No Gradle build / APK in this workspace.


See `TEST_REPORT_v1.1.0.md` (raw outputs in `test-results/`). In short: the app's decision logic
and unit tests (28) were compiled and passed with Kotlin 2.3.21 + JUnit 4.13.2; the new tracking
service, API client and models type-check against android.jar (API 35) + library stubs; the models
were checked against real JSON from the v4 backend (26/26). **No Gradle build or APK was produced
in this workspace, and nothing was run on an emulator or a phone** — see `BUILD_AND_INSTALL.md`.
