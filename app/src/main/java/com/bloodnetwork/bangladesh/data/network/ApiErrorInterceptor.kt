package com.bloodnetwork.bangladesh.data.network

import kotlinx.serialization.json.Json
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import okhttp3.Interceptor
import okhttp3.Response
import java.io.IOException

class ApiErrorInterceptor(private val json: Json) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val response = chain.proceed(chain.request())
        if (response.isSuccessful) return response

        val body = response.body?.string()
        val parsed = try {
            json.parseToJsonElement(body ?: "{}").jsonObject
        } catch (_: Exception) {
            null
        }
        val message = parsed?.get("message")?.let { runCatching { it.jsonPrimitive.content }.getOrNull() }
            ?: defaultMessage(response.code)
        val errorCode = parsed?.get("code")?.let { runCatching { it.jsonPrimitive.content }.getOrNull() }
        val data = parsed?.get("data")?.let { runCatching { it.jsonObject }.getOrNull() }

        response.close()
        throw ApiException(response.code, message, errorCode, data)
    }

    private fun defaultMessage(code: Int): String = when (code) {
        400 -> "Invalid request. Please check your input."
        401 -> "Session expired. Please log in again."
        403 -> "You don't have permission for this action."
        404 -> "Resource not found."
        408 -> "Connection timed out. Please try again."
        409 -> "This conflicts with existing data."
        422 -> "Invalid data. Please check your input."
        429 -> "Too many requests. Please wait a moment."
        in 500..599 -> "Server error. Please try again later."
        else -> "Something went wrong. Please try again."
    }
}

/**
 * [errorCode] is the API's machine-readable reason (e.g. "email_not_verified", "phone_required") and
 * [data] any extra fields it sent with it, so screens can react instead of only showing [message].
 */
class ApiException(
    val code: Int,
    override val message: String,
    val errorCode: String? = null,
    val data: kotlinx.serialization.json.JsonObject? = null,
) : IOException(message) {
    fun dataString(key: String): String? =
        data?.get(key)?.let { runCatching { it.jsonPrimitive.content }.getOrNull() }
}
