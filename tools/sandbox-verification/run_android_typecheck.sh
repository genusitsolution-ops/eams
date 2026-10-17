#!/bin/bash
# Type-check (real kotlinc 2.3.21 compile) of the Android-dependent tracking/network files against
# android.jar (API 35) + hand-written library stubs. Proves types/signatures of OUR code only.
S=${SANDBOX:-$(dirname "$0")}; KT=/tmp/claude-0/kt/kotlinc; M=/home/claude/android/work/EAMS/app/src/main/java/com/mark2day/eams
rm -rf $S/aout; mkdir -p $S/aout
$KT/bin/kotlinc -jvm-target 17 -cp /tmp/claude-0/androidjar/android.jar:$(cat $S/cp.txt) -d $S/aout \
  $S/astubs/*.kt $S/stubs/RetrofitStub.kt \
  $M/core/location/tracking/*.kt $M/core/location/LocationClient.kt $M/core/device/DeviceInfo.kt \
  $M/core/network/ApiService.kt $M/core/network/ApiEnvelope.kt $M/core/network/ApiResult.kt $M/core/network/ErrorCodes.kt \
  $M/core/constants/ApiConstants.kt $M/core/util/TimeUtils.kt \
  $M/feature/attendance/model/*.kt $M/feature/auth/model/AuthModels.kt $M/feature/leave/data/LeaveModels.kt \
  $M/feature/notices/data/NoticeModels.kt $M/feature/profile/data/ProfileModels.kt 2>&1 | grep -v JAVA_TOOL
echo "exit=${PIPESTATUS[0]}"
