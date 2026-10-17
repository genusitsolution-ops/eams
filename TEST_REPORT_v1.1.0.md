# EAMS Android 1.1.0 — test report (17 Oct 2026)

Every result below was actually run in the build workspace; raw output is in `test-results/`.
Nothing is reported as passed that was not executed.

## Environment
Linux workspace, kotlinc **2.3.21** (same Kotlin version as the project), JDK 17+, JUnit 4.13.2,
Gson 2.13.1, `android.jar` API 35 (type-checking only). **No Android SDK, no Gradle dependency
download (Google Maven, Maven Central, Gradle plugin portal and services.gradle.org are blocked),
no emulator (no KVM), no phone.** Backend: the v4 PHP code on PHP 8.3.6 + MariaDB 10.11 locally.

## Results

| # | Check | Result | Raw output |
|---|---|---|---|
| 1 | Unit tests: `AppLogicTest` (5, existing), `ShiftAndTrackingLogicTest` (20, new), `ExampleUnitTest` (1) — real compile with `-Werror`, real JUnit run | **PASS 26/26** | `01_unit_tests_kotlinc_junit.txt` |
| 2 | Error envelope through `safeApiCall` (409 `E_SHIFT_ENDED` body) | **PASS** | `01_…` (last lines) |
| 3 | Type-check of new Android code: `LocationTrackingService`, `TrackingStore`, `TrackingRepository`, `TrackingModels/Policy`, `LocationClient`, `DeviceInfo`, full `ApiService`, all models — against android.jar + library signature stubs | **0 errors** (2 warnings, pre-existing files) | `02_android_typecheck.txt` |
| 4 | Contract check: real responses from the v4 backend parsed by the app's models and logic (status at 21:02 / 07:00 / 09:40 on 09:00–18:00, real 409 rejection, late QR check-in, tracking-config off/on duty, ping, ping retry with the same `client_ref`, tracking-status) | **PASS 26/26**; the retry was stored once (DB count 1) | `03_backend_contract_check.txt`, `03a_…` |
| 5 | v1.0.0 crash reproduction (original `ApiResult.kt`, error body with a `data` object) | **Reproduced**: `ClassCastException` escapes `safeApiCall`. Fixed in 1.1.0 (rows 1, 2, 4) | `04_v1.0.0_error_envelope_crash_repro.txt` |
| 6 | Backend regression (v4 code, unchanged), fresh DB from schema + seed | API **167/167**, Web **145/145**, CR v2 + v4 **234/234** | `05_backend_suites.txt` |
| 7 | Parse of all 72 Kotlin sources (incl. every Compose screen) | **0 syntax errors**; the 3,720 resolution errors are the absent AndroidX/Compose/Hilt/Retrofit libraries | `06_all_sources_syntax_parse.txt` |

What the unit tests cover: the reported case (21:02 check-in on a 09:00–18:00 shift is blocked
with "closed at 06:00 PM"), not-yet-open, on time, late with minutes, overnight shift with
next-day times, approved exception, week-off / holiday, on leave, CHECK_OUT never blocked by an
ended window, DONE, CLOSED (no check-out, no breaks), unknown values, older servers without
`shift_window`; nested error data; the envelope regression; tracking interval (server value,
clamping), collect only when active, retry classification (queue / drop / stop), bounded,
de-duplicated, expiring queue that survives JSON with the same `client_ref`; status wording.

## Not done — and why
| Item | Status |
|---|---|
| Gradle build, KSP/Hilt code generation, resource merge, manifest merge, lint | **Not run** — dependencies and SDK cannot be downloaded here |
| APK | **Not produced.** No size or SHA-256 can be given. Build per `BUILD_AND_INSTALL.md` |
| Compose screens compiled / rendered | **Not possible** (no Compose libraries). Syntax-checked only; APIs reviewed by hand |
| Hilt wiring of the new service / injections | Not verifiable without KSP; follows the existing `@AndroidEntryPoint` / `@Inject` pattern |
| Emulator tests | **Not performed** (no emulator) |
| Physical-device tests (incl. background location, Doze, OEM battery managers, notification) | **Not performed** — checklist in `BUILD_AND_INSTALL.md` §7 |
| Instrumented tests (`ExampleInstrumentedTest`) | Not run (needs a device) |
| Live hosted server | Not called (no POST to production; nothing created there) |
| Real face recognition / liveness (D-01) | Pending provider; not tested. The contract capture used the QR path; no face result was simulated in the app |
| Real SMS delivery (D-02) | Pending provider; not tested |

## Verdict
Source-level work is complete and the testable logic passes. The app is **not** production-ready:
it still needs a successful Gradle build, a signed release APK, and the device checklist —
especially background-location behaviour on real phones — before release.

---

## Addendum — 1.1.1 (17 Oct 2026, same environment)
| Check | Result |
|---|---|
| Unit tests (`AppLogicTest` 5, `ShiftAndTrackingLogicTest` 20, `QrScanPolicyTest` 2, `ExampleUnitTest` 1), real compile + JUnit | **PASS 28/28** (`test-results/01_*`) |
| Type-check of tracking / API / models incl. `QrScanPolicy` | **0 errors** (`test-results/02_*`) |
| Parse of all 73 Kotlin sources | **0 syntax errors** (`test-results/06_*`) |
| Backend v5 behaviour the app relies on (refused QR scan keeps its fix; same reason on retry; `E_QR_WRONG_OFFICE`) | Verified in the backend v5 suite (54/54), not on a phone |
| Gradle build, APK, emulator, phone | **Not performed** — same environment limits as 1.1.0 |
