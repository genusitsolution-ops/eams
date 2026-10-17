#!/bin/bash
# Real JVM compilation + JUnit run of the app's Android-free logic and unit tests.
set -e
S=${SANDBOX:-$(dirname "$0")}; KT=/tmp/claude-0/kt/kotlinc; CP=$(cat $S/cp.txt)
M=/home/claude/android/work/EAMS/app/src/main/java/com/mark2day/eams
T=/home/claude/android/work/EAMS/app/src/test/java/com/mark2day/eams
rm -rf $S/out $S/env/out; mkdir -p $S/out
$KT/bin/kotlinc -jvm-target 17 -Werror -cp $CP -d $S/out $S/stubs/*.kt \
 $M/core/network/ErrorCodes.kt $M/core/network/ApiResult.kt $M/core/network/ApiEnvelope.kt \
 $M/core/util/TimeUtils.kt \
 $M/feature/attendance/model/AttendanceModels.kt $M/feature/attendance/model/AttendanceActionState.kt $M/feature/attendance/model/QrScanPolicy.kt \
 $M/core/location/tracking/TrackingModels.kt $M/core/location/tracking/TrackingPolicy.kt \
 $M/feature/dashboard/presentation/HomeUiState.kt $M/feature/profile/data/ProfileModels.kt \
 $M/feature/leave/data/LeaveModels.kt $M/feature/leave/presentation/LeaveFormState.kt \
 $T/AppLogicTest.kt $T/ShiftAndTrackingLogicTest.kt $T/ExampleUnitTest.kt 2>&1 | grep -v JAVA_TOOL || true
java -cp $S/out:$CP:$KT/lib/kotlin-stdlib.jar org.junit.runner.JUnitCore \
 com.mark2day.eams.AppLogicTest com.mark2day.eams.ShiftAndTrackingLogicTest com.mark2day.eams.QrScanPolicyTest com.mark2day.eams.ExampleUnitTest 2>&1 | grep -v JAVA_TOOL
$KT/bin/kotlinc -jvm-target 17 -cp $S/out:$CP -d $S/env/out $S/env/EnvelopeCheck.kt 2>&1 | grep -v JAVA_TOOL || true
java -cp $S/env/out:$S/out:$CP:$KT/lib/kotlin-stdlib.jar EnvelopeCheckKt 2>&1 | grep -v JAVA_TOOL
