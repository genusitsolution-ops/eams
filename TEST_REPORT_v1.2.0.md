# EAMS Android 1.2.0 — test report (24 Oct 2026)

Everything below was actually run; raw output in `test-results/07_*` and `08_*`.

| # | Check | Result |
|---|---|---|
| 1 | Unit tests — `AppLogicTest` 5, `ShiftAndTrackingLogicTest` 20, `QrScanPolicyTest` 2, `ExampleUnitTest` 1, **new `PasswordLoginLogicTest` 8** — real compile with `-Werror` (Kotlin 2.0.21 embedded compiler, JUnit 4.13.2, Gson) | **PASS 36/36** |
| 2 | Parse of all 82 Kotlin sources, including every Compose screen and the new `ChangePasswordActivity`, `EmployeeAvatar`, login switch | **0 syntax errors** (resolution errors only, from the absent AndroidX/Compose/Hilt/Retrofit libraries) |
| 3 | Server side of every new call (`auth/login-password`, `auth/change-password`, `profile/photo`, `profile/me` new fields, department notice visibility) | Backend v6 suite **181/181** on PHP 8.3 + MariaDB 10.11 (see the web package release report) |

## Not done — and why
| Item | Status |
|---|---|
| Gradle build, KSP/Hilt generation, lint, APK | **Not run / not produced** — Google Maven, Maven Central and the Gradle distribution are blocked in this workspace. Build per `BUILD_AND_INSTALL.md` (`./gradlew test assembleDebug`). |
| Compose screens compiled or rendered | Not possible without the libraries; APIs reviewed by hand against Compose BOM 2026.02 (`KeyboardOptions(autoCorrectEnabled)`, `Modifier.clickable(role)`, `semantics { selected }`). Fix any compile message the first Gradle build reports. |
| Emulator / phone tests | **Not performed.** Device checklist for 1.2.0: §"Device checks" below. |

## Device checks to run after the first build (v1.2.0)
1. OTP sign-in exactly as before (switch left on OTP).
2. HR sets a temporary password → Password tab → sign in → forced Change Password (back blocked) → own password → dashboard (or Device Verification on a new phone).
3. Wrong password ×5 → lock countdown; OTP still works.
4. Profile → Change Password; other phone is signed out.
5. Employee with no password: Profile → Set a Password (from an OTP session).
6. Photo uploaded in the panel → pull to refresh → appears on Home and Profile; removed → initials; airplane mode → initials, no crash.
7. Department notice: visible only to that department's employees.
