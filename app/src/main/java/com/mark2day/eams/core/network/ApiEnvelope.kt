package com.mark2day.eams.core.network

import com.google.gson.JsonElement
import com.google.gson.annotations.SerializedName
import com.google.gson.reflect.TypeToken
import java.lang.reflect.Type

/**
 * The single response envelope used by every EAMS API endpoint, success or failure:
 * `{ "success": bool, "message": string, "data": any, "errors": [ {code, field, detail} ] }`.
 *
 * Every field is nullable on purpose: Gson does not honour Kotlin defaults or nullability,
 * so a non-null type that the server omits would surface as a NullPointerException later.
 */
data class BaseApiResponse<T>(
    @SerializedName("success") val success: Boolean? = null,
    @SerializedName("message") val message: String? = null,
    @SerializedName("data") val data: T? = null,
    @SerializedName("errors") val errors: List<ApiErrorItem>? = null
)

/** One entry of the `errors` array. Branch on [code], never on message text. */
data class ApiErrorItem(
    @SerializedName("code") val code: String? = null,
    @SerializedName("field") val field: String? = null,
    @SerializedName("detail") val detail: String? = null
)

/** Envelope used to read an error body, where `data` may carry extra context (e.g. distance_m). */
typealias ErrorEnvelope = BaseApiResponse<JsonElement>

/**
 * Full generic type of [ErrorEnvelope] for Gson. `ErrorEnvelope::class.java` erases `<JsonElement>`,
 * so Gson would build `data` as a LinkedTreeMap and the first read of `data` throws
 * ClassCastException (v1.0.0 crashed on every error response whose `data` is an object, e.g.
 * E_OUTSIDE_GEOFENCE, E_QR_TOO_SOON and the v4 shift rejections). Always parse with this type.
 */
val ErrorEnvelopeType: Type = object : TypeToken<ErrorEnvelope>() {}.type

/** `data` shape of paginated endpoints: `{ items: [...], pagination: {...} }`. */
data class Paginated<T>(
    @SerializedName("items") val items: List<T>? = null,
    @SerializedName("pagination") val pagination: Pagination? = null
)

data class Pagination(
    @SerializedName("page") val page: Int? = null,
    @SerializedName("per_page") val perPage: Int? = null,
    @SerializedName("total") val total: Int? = null,
    @SerializedName("total_pages") val totalPages: Int? = null
) {
    val hasMore: Boolean get() = (page ?: 1) < (totalPages ?: 0)
}

/** `data` shape of list endpoints that are not paginated: `{ items: [...] }`. */
data class ItemList<T>(
    @SerializedName("items") val items: List<T>? = null
)

data class CountResponse(
    @SerializedName("count") val count: Int? = null
)
