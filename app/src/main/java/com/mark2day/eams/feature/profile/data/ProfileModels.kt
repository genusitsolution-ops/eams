package com.mark2day.eams.feature.profile.data

import com.google.gson.annotations.SerializedName

/** `GET /profile/me`. */
data class ProfileMe(
    @SerializedName("employee_id") val employeeId: Long? = null,
    @SerializedName("employee_code") val employeeCode: String? = null,
    @SerializedName("full_name") val fullName: String? = null,
    @SerializedName("mobile") val mobile: String? = null,
    @SerializedName("email") val email: String? = null,
    @SerializedName("department") val department: String? = null,
    @SerializedName("designation") val designation: String? = null,
    @SerializedName("date_of_joining") val dateOfJoining: String? = null,
    @SerializedName("company") val company: ProfileCompany? = null,
    @SerializedName("office") val office: ProfileOffice? = null,
    @SerializedName("shift") val shift: ProfileShift? = null,
    @SerializedName("face") val face: FaceEnrollStatus? = null,
    @SerializedName("devices") val devices: List<ProfileDevice>? = null,
    @SerializedName("account_status") val accountStatus: String? = null,
    @SerializedName("approval_status") val approvalStatus: String? = null,
    /** v1.2.0 — photo availability and a version that changes whenever HR replaces it. */
    @SerializedName("photo") val photo: ProfilePhotoInfo? = null,
    /** v1.2.0 — sign-in options of this account. */
    @SerializedName("login") val login: ProfileLoginInfo? = null
)

data class ProfilePhotoInfo(
    @SerializedName("available") val available: Boolean? = null,
    @SerializedName("version") val version: String? = null,
    @SerializedName("path") val path: String? = null
)

data class ProfileLoginInfo(
    @SerializedName("otp") val otp: Boolean? = null,
    @SerializedName("password_enabled") val passwordEnabled: Boolean? = null,
    @SerializedName("must_change_password") val mustChangePassword: Boolean? = null
)

data class ProfileCompany(
    @SerializedName("id") val id: Long? = null,
    @SerializedName("name") val name: String? = null,
    @SerializedName("timezone") val timezone: String? = null,
    @SerializedName("default_locale") val defaultLocale: String? = null
)

data class ProfileOffice(
    @SerializedName("id") val id: Long? = null,
    @SerializedName("name") val name: String? = null
)

data class ProfileShift(
    @SerializedName("start") val start: String? = null,
    @SerializedName("end") val end: String? = null,
    @SerializedName("grace_minutes") val graceMinutes: Int? = null,
    @SerializedName("week_offs") val weekOffs: String? = null
)

/** Also returned by `GET /face/enroll-status`. */
data class FaceEnrollStatus(
    @SerializedName("enrolled") val enrolled: Boolean? = null,
    /** `NOT_ENROLLED`, `PENDING`, `ACTIVE` or `REJECTED`. */
    @SerializedName("status") val status: String? = null,
    @SerializedName("rejection_reason") val rejectionReason: String? = null,
    @SerializedName("provider_available") val providerAvailable: Boolean? = null
)

data class ProfileDevice(
    @SerializedName("device_uuid") val deviceUuid: String? = null,
    @SerializedName("device_name") val deviceName: String? = null,
    @SerializedName("model") val model: String? = null,
    @SerializedName("status") val status: String? = null,
    @SerializedName("is_primary") val isPrimary: Boolean? = null,
    @SerializedName("last_seen_at") val lastSeenAt: String? = null
)
