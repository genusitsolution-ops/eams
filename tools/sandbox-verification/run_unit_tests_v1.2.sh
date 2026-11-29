#!/bin/bash
# v1.2.0: real JVM compile (-Werror) + JUnit run of the Android-free logic and every unit test, using the
# Kotlin 2.0.21 compiler embedded in Gradle 8.14.3 (/opt/gradle/lib) — the workspace had no kotlinc / SDK.
L=${GRADLE_LIB:-/opt/gradle/lib}; R=$(cd "$(dirname "$0")/../.." && pwd); M=$R/app/src/main/java/com/mark2day/eams; T=$R/app/src/test/java/com/mark2day/eams
KC="java -cp $L/kotlin-compiler-embeddable-2.0.21.jar:$L/kotlin-stdlib-2.0.21.jar:$L/kotlin-reflect-2.0.21.jar:$L/kotlin-script-runtime-2.0.21.jar:$L/trove4j-1.0.20200330.jar:$L/annotations-24.0.1.jar:$L/kotlinx-coroutines-core-jvm-1.6.4.jar org.jetbrains.kotlin.cli.jvm.K2JVMCompiler"
CP=$L/kotlin-stdlib-2.0.21.jar:$L/gson-2.10.jar:$L/junit-4.13.2.jar:$L/hamcrest-core-1.3.jar:$L/kotlinx-coroutines-core-jvm-1.6.4.jar
O=$(mktemp -d)
$KC -no-stdlib -no-reflect -Werror -jvm-target 17 -classpath $CP -d $O $R/tools/sandbox-verification/stubs-jvm/*.kt \
 $M/core/network/ErrorCodes.kt $M/core/network/ApiResult.kt $M/core/network/ApiEnvelope.kt $M/core/util/TimeUtils.kt \
 $M/feature/attendance/model/AttendanceModels.kt $M/feature/attendance/model/AttendanceActionState.kt $M/feature/attendance/model/QrScanPolicy.kt \
 $M/core/location/tracking/TrackingModels.kt $M/core/location/tracking/TrackingPolicy.kt $M/feature/dashboard/presentation/HomeUiState.kt \
 $M/feature/profile/data/ProfileModels.kt $M/feature/leave/data/LeaveModels.kt $M/feature/leave/presentation/LeaveFormState.kt \
 $M/feature/auth/model/AuthModels.kt $M/feature/auth/model/PasswordPolicy.kt $M/feature/auth/presentation/LoginUiState.kt $T/*.kt || exit 1
java -cp $O:$CP org.junit.runner.JUnitCore com.mark2day.eams.AppLogicTest com.mark2day.eams.ShiftAndTrackingLogicTest \
 com.mark2day.eams.QrScanPolicyTest com.mark2day.eams.ExampleUnitTest com.mark2day.eams.PasswordLoginLogicTest
