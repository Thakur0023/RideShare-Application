package com.ankit.rideshare.app.data

import com.google.gson.Gson
import retrofit2.HttpException
import java.io.IOException

private data class ErrorBody(val error: String?)

fun Throwable.toUserMessage(): String = when (this) {
    is HttpException -> {
        val body = response()?.errorBody()?.string()
        val message = try {
            Gson().fromJson(body, ErrorBody::class.java)?.error
        } catch (e: Exception) {
            null
        }
        message ?: "Server error (${code()})"
    }
    is IOException -> "Cannot reach the server."
    else -> message ?: "Something went wrong"
}