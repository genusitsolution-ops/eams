# EAMS Android 1.1.1 — build, install and configuration

No APK is included in this delivery: the workspace it was prepared in cannot download the Android
SDK or any Gradle/Maven dependency. Build it on a machine with Android Studio as below. The first
build downloads ~1–2 GB (Gradle 9.6.0, AGP 9.4.1, SDK 37, libraries).

## 1. Requirements
- Android Studio with support for AGP 9.4.1 / Gradle 9.6.0 and the **Android SDK Platform 37**.
- JDK 17 or newer (Android Studio's bundled JBR is fine).
- Internet access to `dl.google.com`, `maven.google.com`, `repo1.maven.org`, `plugins.gradle.org`,
  `services.gradle.org`.

## 2. Configure the API base URL (no secrets in the source)
`~/.gradle/gradle.properties` (per machine) or the project's `gradle.properties`:
```properties
# Must end with /api/v1/ and be https:// for release builds (a release build refuses http://).
eamsApiBaseUrl=https://mark2day.com/api/v1/
# Optional Google Maps key; unset = map hidden, coordinates shown instead.
# mapsApiKey=...
```
For a staging server, pass it per build instead: `./gradlew assembleDebug -PeamsApiBaseUrl=https://staging.example.com/api/v1/`.
The value is compiled into `BuildConfig.API_BASE_URL`; rebuild after changing it.

## 3. Build
```bash
cd EAMS
./gradlew clean test            # unit tests (28 expected to pass)
./gradlew assembleDebug         # → app/build/outputs/apk/debug/app-debug.apk
./gradlew lintDebug             # optional: manifest / permission / API-level lint
```
Windows: `gradlew.bat …`. In Android Studio: *File ▸ Open* the `EAMS` folder, wait for sync, then
*Build ▸ Build App Bundle(s) / APK(s) ▸ Build APK(s)*.

**Debug APK** = test build, signed with the machine's auto-generated debug key. Fine for internal
testing; not for Play Store or wide distribution. Label it as such when you share it.

### Release (signed) APK
No release key exists in this project, and none was created. To produce one:
1. Create a keystore once and keep it safe (losing it means you cannot update the app):
   `keytool -genkeypair -v -keystore eams-release.jks -keyalg RSA -keysize 2048 -validity 10000 -alias eams`
2. In the project root create `keystore.properties` (git-ignored, never zip it):
   ```properties
   storeFile=eams-release.jks
   storePassword=…
   keyAlias=eams
   keyPassword=…
   ```
3. `./gradlew assembleRelease` → `app/build/outputs/apk/release/app-release.apk`.
   Without `keystore.properties` the release APK is **unsigned** and will not install.

## 4. Record the artifact details
```bash
APK=app/build/outputs/apk/debug/app-debug.apk        # or the release APK
ls -l "$APK"                                          # size
sha256sum "$APK"                                      # macOS: shasum -a 256 "$APK"
$ANDROID_HOME/build-tools/<ver>/aapt2 dump badging "$APK" | head -1   # package, versionCode, versionName
$ANDROID_HOME/build-tools/<ver>/apksigner verify --print-certs "$APK" # signing status / certificate
```
Expected: package `com.mark2day.eams`, versionCode `3`, versionName `1.1.1`, minSdk 29, targetSdk 37.

## 5. Install
- USB: enable *Developer options ▸ USB debugging*, then `adb install -r app/build/outputs/apk/debug/app-debug.apk`.
- Or copy the APK to the phone and open it (allow "Install unknown apps" for the file manager).
- Upgrading from 1.0.0 keeps the login only if both builds are signed with the same key.

## 6. Server settings this version relies on
| Setting (Company Settings / Super Admin) | For |
|---|---|
| `attendance.shift_enforcement` = 1, employee has a shift | Shift-window card and rejections (v4 backend) |
| `location.ping_interval_seconds` = **600** | ~10-minute location updates (the seed value is 900 = 15 min) |
| QR enabled + a station display, or a configured face provider (D-01) | Being able to check in at all |
| `TEST_OTP_ENABLED` | Test login while D-02 (SMS) is pending; must be **false** in production |

## 7. Device test checklist for 1.1.x (not yet performed — record results)
Use the test number with the server's test OTP, a phone on Android 10+ and ideally one on 14+.
1. **Shift rejection** — employee with 09:00–18:00 shift: open Home after 18:00 → shift card
   "Window closed", button disabled, note "…closed at 06:00 PM…". Before 08:00 → "opens at 08:00 AM".
2. **Late** — between 09:15 and 18:00 → button enabled, note "will be marked late (N min)"; check
   in (QR) → success; Today card shows Late.
3. **Exception** — approve an attendance exception in the web panel → Home shows "Exception
   approved" and allows check-in outside the window.
4. **Overnight** — a 22:00–06:00 shift: check in 22:05, check out next morning; times show the day.
5. **Closed session** — let auto-checkout mark MISSING_CHECKOUT → Home shows "Session Closed",
   no Check Out, no breaks.
6. **Duplicate taps** — double-tap Check In → only one verification screen opens.
7. **Location permission** — deny location → check-in screen explains and offers "Allow"; Home
   tracking row shows "permission is off" with "Allow"; the web day timeline shows the
   PERMISSION_DENIED report.
8. **Periodic location** — checked in, location allowed, notification allowed: the "EAMS · On duty"
   notification appears; leave the app in the background for 40–60 minutes; the web day timeline
   should show points about every `ping_interval_seconds`. Repeat with battery saver on and note
   delays/gaps. Check out → the notification disappears and points stop.
9. **Offline** — airplane mode for ~20 minutes while on duty, then back online → queued points
   arrive (flagged "sent late" in the timeline), none duplicated.
10. **Accessibility** — *Remove animations* on: screens change without motion, nothing breaks;
    TalkBack reads the shift card, button note and banners; font size 200 %: no clipped text.
11. **QR refused (1.1.1)** — stand outside the office (BLOCK geofence) and scan: the reason and
    distance stay on screen, the camera pauses, nothing is re-sent; walk inside, tap **Scan Again**
    (a new fix is taken) → success. Scan another office's station → "belongs to another office".
12. Airplane mode on each screen → error with retry, last status kept, no crash.
