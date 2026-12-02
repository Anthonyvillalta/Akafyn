package com.finanza.core.network

import com.finanza.core.common.AppResult
import kotlinx.serialization.json.Json
import retrofit2.Response
import java.io.IOException
import java.net.SocketTimeoutException

/**
 * Ejecuta llamadas Retrofit de forma segura mapeando errores HTTP, errores de contrato `ApiResponseDto`
 * y fallos de conectividad en mensajes legibles para el usuario.
 */
suspend fun <T> safeApiCall(
    json: Json,
    block: suspend () -> Response<ApiResponseDto<T>>
): AppResult<T> {
    return try {
        val response = block()
        val body = response.body()
        if (response.isSuccessful && body != null && body.success && body.data != null) {
            AppResult.Success(data = body.data, message = body.message)
        } else {
            val parsedError = parseErrorBody(json, response.errorBody()?.string())
            val message = parsedError?.message?.takeIf { it.isNotBlank() }
                ?: body?.message?.takeIf { it.isNotBlank() }
                ?: defaultMessageForHttp(response.code())
            AppResult.Error(
                message = message,
                errorCode = parsedError?.error?.code ?: body?.error?.code,
                fieldErrors = parsedError?.error?.fieldErrors ?: body?.error?.fieldErrors ?: emptyMap(),
                httpStatus = response.code()
            )
        }
    } catch (_: SocketTimeoutException) {
        AppResult.Error("El servidor tardó demasiado en responder. Verifica tu conexión.")
    } catch (_: IOException) {
        AppResult.Error("Sin conexión con el servidor. Verifica tu red o la configuración del backend.")
    } catch (ex: Exception) {
        AppResult.Error(ex.message ?: "Ocurrió un error inesperado.")
    }
}

fun parseErrorBody(json: Json, rawBody: String?): ApiResponseDto<Unit>? {
    if (rawBody.isNullOrBlank()) return null
    return runCatching {
        json.decodeFromString<ApiResponseDto<Unit>>(rawBody)
    }.getOrNull()
}

private fun defaultMessageForHttp(statusCode: Int): String = when (statusCode) {
    400 -> "Datos inválidos en la solicitud"
    401 -> "Sesión no válida o expirada"
    403 -> "No tienes permisos para realizar esta acción"
    404 -> "Recurso no encontrado"
    409 -> "Conflicto con el estado actual de la operación"
    422 -> "La operación incumple una regla financiera"
    423 -> "Cuenta bloqueada temporalmente por seguridad"
    429 -> "Demasiadas solicitudes. Intenta nuevamente en unos segundos"
    in 500..599 -> "Error interno del servidor. Inténtalo más tarde"
    else -> "Error de comunicación ($statusCode)"
}
