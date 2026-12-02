package com.finanza.data.repository

import com.finanza.core.common.AppResult
import com.finanza.core.network.safeApiCall
import com.finanza.data.remote.api.AuthApi
import com.finanza.data.remote.dto.LoginRequestDto
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory

class AuthNetworkContractTest {

    private lateinit var server: MockWebServer
    private lateinit var authApi: AuthApi
    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        explicitNulls = false
    }

    @Before
    fun setup() {
        server = MockWebServer()
        server.start()
        authApi = Retrofit.Builder()
            .baseUrl(server.url("/api/v1/"))
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(AuthApi::class.java)
    }

    @After
    fun tearDown() {
        server.shutdown()
    }

    @Test
    fun `should deserialize backend ApiResponse AuthResponseDto contract`() = runTest {
        server.enqueue(
            MockResponse()
                .setResponseCode(200)
                .setBody(
                    """
                    {
                      "success": true,
                      "message": "Inicio de sesión exitoso",
                      "data": {
                        "accessToken": "jwt.access.token",
                        "refreshToken": "refresh.opaque.token",
                        "tokenType": "Bearer",
                        "expiresInSeconds": 900,
                        "user": {
                          "id": 7,
                          "email": "peru@finanza.pe",
                          "fullName": "Anthony",
                          "defaultCurrency": "PEN",
                          "timezone": "America/Lima",
                          "themePreference": "DARK"
                        }
                      },
                      "error": null
                    }
                    """.trimIndent()
                )
        )

        val result = safeApiCall(json) {
            authApi.login(LoginRequestDto("peru@finanza.pe", "Finanza123"))
        }

        assertTrue(result is AppResult.Success)
        val data = (result as AppResult.Success).data
        assertEquals(7L, data.user.id)
        assertEquals("PEN", data.user.defaultCurrency)
        assertEquals("jwt.access.token", data.accessToken)
    }

    @Test
    fun `should map backend 401 ApiErrorDto cleanly`() = runTest {
        server.enqueue(
            MockResponse()
                .setResponseCode(401)
                .setBody(
                    """
                    {
                      "success": false,
                      "message": "Correo electrónico o contraseña incorrectos",
                      "data": null,
                      "error": {
                        "code": "INVALID_CREDENTIALS",
                        "details": [],
                        "fieldErrors": {}
                      }
                    }
                    """.trimIndent()
                )
        )

        val result = safeApiCall(json) {
            authApi.login(LoginRequestDto("peru@finanza.pe", "WrongPass1"))
        }

        assertTrue(result is AppResult.Error)
        val err = result as AppResult.Error
        assertEquals(401, err.httpStatus)
        assertEquals("INVALID_CREDENTIALS", err.errorCode)
        assertEquals("Correo electrónico o contraseña incorrectos", err.message)
    }
}
