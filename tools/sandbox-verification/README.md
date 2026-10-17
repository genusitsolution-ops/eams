# Sandbox verification harness (not part of the app build)

These files were used to verify v1.1.0 in a workspace **without** the Android SDK, Google Maven or
Maven Central. They are kept for transparency and reproducibility. Gradle never compiles anything
in `tools/` (only `app/src/**` is part of the build).

| File | What it does | Limits |
|---|---|---|
| `run_unit_tests.sh` | Compiles the app's Android-free logic (`ErrorCodes`, `ApiResult`, `ApiEnvelope`, `TimeUtils`, attendance models + `AttendanceActionState`, tracking models + `TrackingPolicy`, `HomeUiState`, `LeaveFormState`, profile/leave models) **with `-Werror`**, plus `src/test/**`, using kotlinc 2.3.21, then runs JUnit 4.13.2. Also runs `EnvelopeCheck.kt` | Real compilation and real test run. `ApiResult.kt` needs `retrofit2.Response`, supplied by the stub in `stubs-jvm/` |
| `run_android_typecheck.sh` | Compiles the new tracking service/store/repository, `LocationClient`, `DeviceInfo`, the full `ApiService` and all models against `android.jar` (API 35) | AndroidX / Hilt / Play-services / Retrofit are **hand-written signature stubs** (`stubs-android/`). Proves our code's types against those signatures, not runtime behaviour |
| `contract/capture.php` | Calls the **v4 backend** through its real Kernel on a local MariaDB built from the package's schema + seed: status at 21:02 / 07:00 / 09:40 on a 09:00–18:00 shift, a real 409 rejection, a late check-in (QR path), tracking-config, ping, ping retry, tracking-status | Local dev database only; never production. Fixtures saved in `contract/json/` (synthetic seed data) |
| `contract/ContractCheck.kt` | Parses those real responses with the app's own models and logic (`safeApiCall`, `AttendanceActionState`, `TrackingPolicy`) | Uses the JVM retrofit stub to feed `safeApiCall` |
| `OrigCheck.kt` | Runs the **original v1.0.0** `ApiResult.kt` against an error body whose `data` is an object | Reproduces the v1.0.0 crash fixed in v1.1.0 |

Paths inside the scripts point at the build workspace; adjust them to rerun elsewhere.
On a normal machine use Android Studio / `./gradlew test` instead (see `BUILD_AND_INSTALL.md`).
