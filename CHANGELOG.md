# EAMS Android — changelog

## 1.2.0 (versionCode 4) — 24 Oct 2026 · needs backend v6 (API 1.3.0)
- **Password sign-in** as an alternative to OTP: OTP / Password switch on the login screen,
  `POST auth/login-password`, password field with show/hide, lockout countdown on `E_LOGIN_LOCKED`.
  OTP sign-in is unchanged and stays the default.
- **Change / Set Password** screen (`POST auth/change-password`): forced after a temporary password
  from HR (no back button; Log out offered), routed from any `E_PASSWORD_CHANGE_REQUIRED`, and
  available from Profile. Local rule check mirrors the server (8–64, letter + digit, not the mobile).
- **Profile photo** on Home (header avatar) and Profile from `GET profile/photo` with the bearer
  token; kept in memory only, re-fetched when `profile/me` → `photo.version` changes; initials /
  person icon when there is no photo or it cannot be loaded.
- Department-targeted notices need no app change: the server lists only the employee's notices.
- New error codes: `E_INVALID_CREDENTIALS`, `E_LOGIN_LOCKED`, `E_PASSWORD_CHANGE_REQUIRED`, `E_PASSWORD_POLICY`.
- Unit tests: `PasswordLoginLogicTest` (8).
- Compatible with older servers for OTP; password sign-in and the photo need backend v6.

## 1.1.1 (versionCode 3) — 17 Oct 2026

Rollback copies: 1.1.0 and the uploaded 1.0.0 ZIP are unchanged.

### Fixed — QR "This verification was already used. Please start again."
- Root cause (app side): after any refused scan the scanner re-armed at once while the QR code was
  still in view, so the same request (same `location_event_id`) was sent again; its answer
  (`E_VERIFICATION_CONSUMED`) replaced the real reason, a new fix was taken ("Checking your
  location before scanning…") and the cycle repeated. The server side (fix used up before the
  geofence / replay checks) is fixed in backend v5.
- Now: after a refusal the camera pauses, the real reason stays on screen, and **Scan Again**
  continues. Location refusals (outside geofence — with the distance —, expired / used fix, low
  accuracy, mock) take a fresh fix before the next scan. Late camera frames after a refusal are
  ignored. Final refusals (shift window, already checked out, on leave) end with "Back to Home".
- New error `E_QR_WRONG_OFFICE` (backend v5, assigned-office QR station) with plain text.
- `QrScanPolicy` (pure) + `QrScanPolicyTest` (2 tests).

## 1.1.0 (versionCode 2) — 17 Oct 2026

Rollback copy: the uploaded `EAMS_Android_v1.0.0_source.zip` is unchanged.

### Fixed
- **Crash on error responses that carry a `data` object** (root cause in v1.0.0). Error bodies were
  parsed with `ErrorEnvelope::class.java`; Java erasure dropped `<JsonElement>`, so Gson built
  `data` as a `LinkedTreeMap` and the first read threw `ClassCastException`, which `safeApiCall`
  did not catch. Affected every error with details, e.g. `E_OUTSIDE_GEOFENCE` (distance),
  `E_QR_TOO_SOON` and all v4 shift rejections. Now parsed with the full generic type
  (`ErrorEnvelopeType`), also in `AuthInterceptor` (the forced-update `min_version` was silently
  lost), and `safeApiCall` additionally maps `ClassCastException` to a "bad response" error.
  Reproduced on the original code and verified fixed (`test-results/04_*`, `01_*`).

### Shift-based attendance (backend v4, server-authoritative)
- New models: `AttendanceStatus.shift_window` (`ShiftWindow`, `ShiftInfo`, `ShiftWindowTimes`,
  `ShiftException`), `NextAction.CLOSED`, `ShiftState`, `AttendanceDay.check_in_shift_state`,
  `attendance_exception_id`, `location_ping_interval_seconds`.
- New error codes `E_SHIFT_NOT_STARTED`, `E_SHIFT_ENDED`, `E_NON_WORKING_DAY`,
  `E_CHECKOUT_CLOSED` with plain-language text; `ApiError.dataPath()` reads nested `data`.
- `AttendanceActionState` (pure, unit-tested): the main button and its note come only from the
  server's `next_action` + `shift_window` — Check In (on time / late with minutes / approved
  exception), Check Out, Attendance Complete, Session Closed (`CLOSED`, no check-out offered),
  Blocked (not started → opening time; ended → closing time; week-off / holiday; on leave).
  No client-side time arithmetic: overnight shifts, grace, early-open minutes and exceptions are
  whatever the backend decided. Older servers without `shift_window` behave as before.
- Home: shift card (name, times, overnight, grace, window opens / on-time-until / closes, state
  chip, approved exception). Breaks only while `next_action = CHECK_OUT`. Status is re-read after
  breaks and every time Home is shown (app restart / return from a flow).
- Check-In and QR: a 409 shift rejection shows the server's window times and ends the flow with
  "Back to Home" (no pointless retry, countdown stopped); already-punched / on-leave are final too.
- Duplicate-tap protection: 1.5 s launch guard on the main button + existing in-flight flags.

### Periodic location while on duty (approved policy only)
- `LocationTrackingService`: foreground service of type `location` with an ongoing notification.
  Started only from Home when the server shows the employee checked in and location permission is
  granted; asks `GET location/tracking-config` every cycle and stops when `tracking_active` is false
  (check-out), on logout, session expiry or permission loss. Interval = the company's
  `location.ping_interval_seconds` (clamped 300–3600 s; set 600 on the server for ~10 minutes).
- One fresh fix per cycle → `POST location/ping` with a per-capture `client_ref`. Network / 5xx /
  429 failures are queued (max 8, max 30 min old) and resent with the **same** `client_ref`, so a
  retry is never stored twice (verified against the backend). 4xx answers are final. 401/403 stop.
- `POST location/tracking-status` (no coordinates) for PERMISSION_DENIED, SERVICES_DISABLED,
  TIMEOUT and BATTERY_RESTRICTED, once per problem.
- Home shows the honest status: on (last sent N min ago), delayed (N waiting), permission off
  (with "Allow"), GPS off, no fix, stopped.
- **No** `ACCESS_BACKGROUND_LOCATION`. Not restarted by the OS after the process is killed
  (`START_NOT_STICKY`; Android 14+ forbids it) — it resumes when the app is opened. No location is
  ever estimated for a missed cycle.
- Manifest: `FOREGROUND_SERVICE`, `FOREGROUND_SERVICE_LOCATION`, `POST_NOTIFICATIONS`; service
  `exported="false"`.

### UI / motion
- Shared components: press-scale feedback and label/progress cross-fade on the gradient button,
  `AnimatedBanner` (expand/fade, announced to screen readers), `SkeletonBlock` first-load
  placeholder, `MotionTokens` (150 / 250 ms), `rememberReducedMotion()`.
- Home: skeleton on first load, animated status chip / action note / break and tracking sections,
  headings for screen readers, errors keep the last confirmed state on screen ("Showing the last
  status received").
- Bottom-navigation / sub-screen cross-fade; activity fade + small slide (220 ms) via the theme;
  dark-teal window background removes the white flash between screens.
- Motion follows the system animation scale ("Remove animations" turns it off; the skeleton
  shimmer is disabled too). No animation implies success: results appear only after the server's
  answer, and no action waits for an animation.

### Internal
- `HomeUiState` moved to `HomeUiState.kt`, `LeaveFormState` to `LeaveFormState.kt` (unchanged
  behaviour; makes them JVM-testable).
- New unit tests: `ShiftAndTrackingLogicTest` (20 tests).
