package com.mark2day.eams.core.network

import com.google.gson.JsonElement
import com.mark2day.eams.core.constants.ApiConstants
import com.mark2day.eams.core.location.tracking.LocationPingRequest
import com.mark2day.eams.core.location.tracking.LocationPingResult
import com.mark2day.eams.core.location.tracking.TrackingConfig
import com.mark2day.eams.core.location.tracking.TrackingStatusRequest
import com.mark2day.eams.core.location.tracking.TrackingStatusResult
import com.mark2day.eams.feature.attendance.model.ApprovedLocation
import com.mark2day.eams.feature.attendance.model.AttendanceDay
import com.mark2day.eams.feature.attendance.model.AttendanceHistoryItem
import com.mark2day.eams.feature.attendance.model.AttendanceStatus
import com.mark2day.eams.feature.attendance.model.BreakEndRequest
import com.mark2day.eams.feature.attendance.model.BreakResult
import com.mark2day.eams.feature.attendance.model.BreakStartRequest
import com.mark2day.eams.feature.attendance.model.CheckInOutRequest
import com.mark2day.eams.feature.attendance.model.FaceEnrollResult
import com.mark2day.eams.feature.attendance.model.FaceVerifyResult
import com.mark2day.eams.feature.attendance.model.LivenessChallenge
import com.mark2day.eams.feature.attendance.model.LivenessChallengeRequest
import com.mark2day.eams.feature.attendance.model.LivenessResult
import com.mark2day.eams.feature.attendance.model.LocationVerifyRequest
import com.mark2day.eams.feature.attendance.model.LocationVerifyResult
import com.mark2day.eams.feature.attendance.model.QrScanRequest
import com.mark2day.eams.feature.auth.model.AppConfig
import com.mark2day.eams.feature.auth.model.DeviceStatusResponse
import com.mark2day.eams.feature.auth.model.RequestOtpRequest
import com.mark2day.eams.feature.auth.model.RequestOtpResponse
import com.mark2day.eams.feature.auth.model.ResendOtpRequest
import com.mark2day.eams.feature.auth.model.SecondDeviceRequest
import com.mark2day.eams.feature.auth.model.SecondDeviceResponse
import com.mark2day.eams.feature.auth.model.SessionResponse
import com.mark2day.eams.feature.auth.model.VerifyOtpRequest
import com.mark2day.eams.feature.auth.model.VerifyOtpResponse
import com.mark2day.eams.feature.auth.model.VersionCheckResponse
import com.mark2day.eams.feature.leave.data.LeaveApplyRequest
import com.mark2day.eams.feature.leave.data.LeaveApplyResult
import com.mark2day.eams.feature.leave.data.LeaveBalanceResponse
import com.mark2day.eams.feature.leave.data.LeaveCancelRequest
import com.mark2day.eams.feature.leave.data.LeaveItem
import com.mark2day.eams.feature.leave.data.LeaveType
import com.mark2day.eams.feature.notices.data.NoticeDetail
import com.mark2day.eams.feature.notices.data.NoticeItem
import com.mark2day.eams.feature.notices.data.NoticeReadRequest
import com.mark2day.eams.feature.notices.data.NotificationItem
import com.mark2day.eams.feature.profile.data.FaceEnrollStatus
import com.mark2day.eams.feature.profile.data.ProfileMe
import com.mark2day.eams.feature.auth.model.ChangePasswordRequest
import com.mark2day.eams.feature.auth.model.ChangePasswordResponse
import com.mark2day.eams.feature.auth.model.PasswordLoginRequest
import okhttp3.MultipartBody
import okhttp3.ResponseBody
import okhttp3.RequestBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.GET
import retrofit2.http.Multipart
import retrofit2.http.POST
import retrofit2.http.Part
import retrofit2.http.Path
import retrofit2.http.Query

/** Employee endpoints of the hosted EAMS API v1. Paths and fields follow the published contract. */
interface ApiService {

    // ------------------------------------------------------------ app
    @GET(ApiConstants.APP_CONFIG)
    suspend fun appConfig(): Response<BaseApiResponse<AppConfig>>

    @GET(ApiConstants.APP_VERSION_CHECK)
    suspend fun versionCheck(@Query("app_version") appVersion: String): Response<BaseApiResponse<VersionCheckResponse>>

    // ------------------------------------------------------------ auth
    @POST(ApiConstants.REQUEST_OTP)
    suspend fun requestOtp(@Body request: RequestOtpRequest): Response<BaseApiResponse<RequestOtpResponse>>

    @POST(ApiConstants.RESEND_OTP)
    suspend fun resendOtp(@Body request: ResendOtpRequest): Response<BaseApiResponse<RequestOtpResponse>>

    @POST(ApiConstants.VERIFY_OTP)
    suspend fun verifyOtp(@Body request: VerifyOtpRequest): Response<BaseApiResponse<VerifyOtpResponse>>

    @POST(ApiConstants.LOGIN_PASSWORD)
    suspend fun loginPassword(@Body request: PasswordLoginRequest): Response<BaseApiResponse<VerifyOtpResponse>>

    @POST(ApiConstants.CHANGE_PASSWORD)
    suspend fun changePassword(@Body request: ChangePasswordRequest): Response<BaseApiResponse<ChangePasswordResponse>>

    @GET(ApiConstants.SESSION)
    suspend fun session(): Response<BaseApiResponse<SessionResponse>>

    @POST(ApiConstants.LOGOUT)
    suspend fun logout(): Response<BaseApiResponse<JsonElement>>

    // ------------------------------------------------------------ profile & device
    @GET(ApiConstants.PROFILE_ME)
    suspend fun profile(): Response<BaseApiResponse<ProfileMe>>

    /** Raw JPEG bytes (not the JSON envelope). 404 means "no photo": show the default avatar. */
    @GET(ApiConstants.PROFILE_PHOTO)
    suspend fun profilePhoto(): Response<ResponseBody>

    @GET(ApiConstants.DEVICE_STATUS)
    suspend fun deviceStatus(@Query("device_uuid") deviceUuid: String): Response<BaseApiResponse<DeviceStatusResponse>>

    @POST(ApiConstants.DEVICE_SECOND_REQUEST)
    suspend fun requestDeviceAccess(@Body request: SecondDeviceRequest): Response<BaseApiResponse<SecondDeviceResponse>>

    // ------------------------------------------------------------ face & liveness
    @GET(ApiConstants.FACE_ENROLL_STATUS)
    suspend fun faceEnrollStatus(): Response<BaseApiResponse<FaceEnrollStatus>>

    @Multipart
    @POST(ApiConstants.FACE_ENROLL)
    suspend fun faceEnroll(@Part selfie: MultipartBody.Part): Response<BaseApiResponse<FaceEnrollResult>>

    @POST(ApiConstants.LIVENESS_CHALLENGE)
    suspend fun livenessChallenge(@Body request: LivenessChallengeRequest): Response<BaseApiResponse<LivenessChallenge>>

    @Multipart
    @POST(ApiConstants.LIVENESS_VERIFY)
    suspend fun livenessVerify(
        @Part("challenge_id") challengeId: RequestBody,
        @Part("device_time") deviceTime: RequestBody,
        @Part frames: MultipartBody.Part
    ): Response<BaseApiResponse<LivenessResult>>

    @Multipart
    @POST(ApiConstants.FACE_VERIFY)
    suspend fun faceVerify(
        @Part("purpose") purpose: RequestBody,
        @Part("liveness_event_id") livenessEventId: RequestBody,
        @Part("device_time") deviceTime: RequestBody,
        @Part selfie: MultipartBody.Part
    ): Response<BaseApiResponse<FaceVerifyResult>>

    // ------------------------------------------------------------ location
    @POST(ApiConstants.LOCATION_VERIFY)
    suspend fun verifyLocation(@Body request: LocationVerifyRequest): Response<BaseApiResponse<LocationVerifyResult>>

    @GET(ApiConstants.APPROVED_LOCATIONS)
    suspend fun approvedLocations(): Response<BaseApiResponse<ItemList<ApprovedLocation>>>

    @GET(ApiConstants.TRACKING_CONFIG)
    suspend fun trackingConfig(): Response<BaseApiResponse<TrackingConfig>>

    @POST(ApiConstants.LOCATION_PING)
    suspend fun locationPing(@Body request: LocationPingRequest): Response<BaseApiResponse<LocationPingResult>>

    @POST(ApiConstants.TRACKING_STATUS)
    suspend fun trackingStatus(@Body request: TrackingStatusRequest): Response<BaseApiResponse<TrackingStatusResult>>

    // ------------------------------------------------------------ attendance
    @GET(ApiConstants.ATTENDANCE_STATUS)
    suspend fun attendanceStatus(@Query("device_uuid") deviceUuid: String): Response<BaseApiResponse<AttendanceStatus>>

    @GET(ApiConstants.ATTENDANCE_TODAY)
    suspend fun attendanceToday(): Response<BaseApiResponse<AttendanceDay>>

    @POST(ApiConstants.CHECK_IN)
    suspend fun checkIn(@Body request: CheckInOutRequest): Response<BaseApiResponse<AttendanceDay>>

    @POST(ApiConstants.CHECK_OUT)
    suspend fun checkOut(@Body request: CheckInOutRequest): Response<BaseApiResponse<AttendanceDay>>

    @POST(ApiConstants.QR_SCAN)
    suspend fun qrScan(@Body request: QrScanRequest): Response<BaseApiResponse<AttendanceDay>>

    @GET(ApiConstants.ATTENDANCE_HISTORY)
    suspend fun attendanceHistory(
        @Query("page") page: Int,
        @Query("per_page") perPage: Int = ApiConstants.PAGE_SIZE
    ): Response<BaseApiResponse<Paginated<AttendanceHistoryItem>>>

    @POST(ApiConstants.BREAK_START)
    suspend fun breakStart(@Body request: BreakStartRequest): Response<BaseApiResponse<BreakResult>>

    @POST(ApiConstants.BREAK_END)
    suspend fun breakEnd(@Body request: BreakEndRequest): Response<BaseApiResponse<BreakResult>>

    // ------------------------------------------------------------ leave
    @GET(ApiConstants.LEAVE_TYPES)
    suspend fun leaveTypes(): Response<BaseApiResponse<ItemList<LeaveType>>>

    @GET(ApiConstants.LEAVE_BALANCE)
    suspend fun leaveBalance(): Response<BaseApiResponse<LeaveBalanceResponse>>

    @POST(ApiConstants.LEAVE_APPLY)
    suspend fun applyLeave(@Body request: LeaveApplyRequest): Response<BaseApiResponse<LeaveApplyResult>>

    @GET(ApiConstants.LEAVE_HISTORY)
    suspend fun leaveHistory(
        @Query("page") page: Int,
        @Query("per_page") perPage: Int = ApiConstants.PAGE_SIZE
    ): Response<BaseApiResponse<Paginated<LeaveItem>>>

    @POST(ApiConstants.LEAVE_CANCEL)
    suspend fun cancelLeave(
        @Path("id") leaveId: Long,
        @Body request: LeaveCancelRequest
    ): Response<BaseApiResponse<JsonElement>>

    // ------------------------------------------------------------ notices & notifications
    @GET(ApiConstants.NOTICES)
    suspend fun notices(
        @Query("type") type: String,
        @Query("page") page: Int,
        @Query("per_page") perPage: Int = ApiConstants.PAGE_SIZE
    ): Response<BaseApiResponse<Paginated<NoticeItem>>>

    @GET(ApiConstants.NOTICE_DETAIL)
    suspend fun noticeDetail(@Path("id") noticeId: Long): Response<BaseApiResponse<NoticeDetail>>

    @POST(ApiConstants.NOTICE_READ)
    suspend fun markNoticeRead(
        @Path("id") noticeId: Long,
        @Body request: NoticeReadRequest
    ): Response<BaseApiResponse<JsonElement>>

    @GET(ApiConstants.NOTIFICATIONS)
    suspend fun notifications(
        @Query("page") page: Int,
        @Query("per_page") perPage: Int = ApiConstants.PAGE_SIZE
    ): Response<BaseApiResponse<Paginated<NotificationItem>>>

    @GET(ApiConstants.NOTIFICATIONS_UNREAD)
    suspend fun notificationsUnread(): Response<BaseApiResponse<CountResponse>>

    @POST(ApiConstants.NOTIFICATIONS_READ_ALL)
    suspend fun markAllNotificationsRead(): Response<BaseApiResponse<JsonElement>>
}
