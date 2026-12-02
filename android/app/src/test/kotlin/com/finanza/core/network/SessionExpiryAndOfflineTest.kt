package com.finanza.core.network

import app.cash.turbine.test
import com.finanza.core.common.AppResult
import com.finanza.core.database.FinanzaDatabase
import com.finanza.core.security.SecureSessionStore
import com.finanza.core.security.SessionManager
import com.finanza.core.security.SessionModel
import com.finanza.data.remote.api.AuthApi
import com.finanza.data.remote.api.TransactionApi
import com.finanza.data.remote.dto.LoginRequestDto
import io.mockk.coEvery
import io.mockk.coVerify
import io.mockk.every
import io.mockk.mockk
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.test.runTest
import kotlinx.serialization.json.Json
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.logging.HttpLoggingInterceptor
import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import retrofit2.Retrofit
import retrofit2.converter.kotlinx.serialization.asConverterFactory
import java.util.concurrent.TimeUnit
import javax.inject.Provider

class SessionExpiryAndOfflineTest {

    private lateinit var server: MockWebServer
    private lateinit var secureStore: SecureSessionStore
    private lateinit var sessionManager: SessionManager
    private lateinit var database: FinanzaDatabase
    private lateinit var authApi: AuthApi
    private lateinit var txApi: TransactionApi
    private lateinit var sessionState: MutableStateFlow<SessionModel>
    private val capturedLogs = mutableListOf<String>()

    private val json = Json {
        ignoreUnknownKeys = true
        encodeDefaults = true
        explicitNulls = false
    }

    @Before
    fun setup() {
        server = MockWebServer()
        server.start()
        capturedLogs.clear()

        sessionState = MutableStateFlow(
            SessionModel(
                accessToken = "expired.access.token",
                refreshToken = "valid.refresh.token",
                userId = 7L,
                email = "ana@finanza.pe",
                fullName = "Ana Torres",
                defaultCurrency = "PEN",
                timezone = "America/Lima",
                deviceIdentifier = "dev-uuid-01"
            )
        )
        secureStore = mockk(relaxed = true)
        every { secureStore.sessionFlow } returns sessionState
        coEvery { secureStore.currentSession() } answers { sessionState.value }
        coEvery { secureStore.getOrCreateDeviceIdentifier() } returns "dev-uuid-01"
        coEvery { secureStore.saveSession(any()) } coAnswers {
            sessionState.value = firstArg()
        }
        coEvery { secureStore.clearSessionPreservingDevice() } coAnswers {
            sessionState.value = SessionModel(deviceIdentifier = "dev-uuid-01")
        }

        sessionManager = SessionManager(secureStore)
        database = mockk(relaxed = true)

        val logging = HttpLoggingInterceptor { line -> capturedLogs += line }.apply {
            redactHeader("Authorization")
            redactHeader("Cookie")
            level = HttpLoggingInterceptor.Level.HEADERS
        }

        val refreshRetrofit = Retrofit.Builder()
            .baseUrl(server.url("/api/v1/"))
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
        authApi = refreshRetrofit.create(AuthApi::class.java)

        val authenticator = TokenAuthenticator(
            sessionManager = sessionManager,
            authApiProvider = Provider { authApi },
            databaseProvider = Provider { database }
        )

        val okHttp = OkHttpClient.Builder()
            .addInterceptor(AuthInterceptor(sessionManager))
            .addInterceptor(logging)
            .authenticator(authenticator)
            .connectTimeout(2, TimeUnit.SECONDS)
            .readTimeout(2, TimeUnit.SECONDS)
            .build()

        val clientRetrofit = Retrofit.Builder()
            .baseUrl(server.url("/api/v1/"))
            .client(okHttp)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()

        txApi = clientRetrofit.create(TransactionApi::class.java)
    }

    @After
    fun tearDown() {
        runCatching { server.shutdown() }
    }

    @Test
    fun `authenticator should refresh expired JWT transparently and retry private request`() = runTest {
        server.enqueue(MockResponse().setResponseCode(401).setBody("""{"success":false,"message":"Expirado"}"""))
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """
                {
                  "success": true,
                  "message": "Token renovado",
                  "data": {
                    "accessToken": "fresh.access.jwt",
                    "refreshToken": "fresh.refresh.opaque",
                    "tokenType": "Bearer",
                    "expiresInSeconds": 900,
                    "user": {
                      "id": 7,
                      "email": "ana@finanza.pe",
                      "fullName": "Ana Torres",
                      "defaultCurrency": "PEN",
                      "timezone": "America/Lima",
                      "themePreference": "DARK"
                    }
                  }
                }
                """.trimIndent()
            )
        )
        server.enqueue(
            MockResponse().setResponseCode(200).setBody(
                """
                {
                  "success": true,
                  "message": "OK",
                  "data": { "content": [], "page": 0, "size": 20, "totalElements": 0, "totalPages": 0, "hasNext": false, "hasPrevious": false }
                }
                """.trimIndent()
            )
        )

        val result = safeApiCall(json) { txApi.listTransactions() }
        assertTrue(result is AppResult.Success)
        assertEquals("fresh.access.jwt", sessionState.value.accessToken)
        assertEquals("fresh.refresh.opaque", sessionState.value.refreshToken)

        val req1 = server.takeRequest()
        assertEquals("Bearer expired.access.token", req1.getHeader("Authorization"))
        assertEquals("dev-uuid-01", req1.getHeader("X-Device-Id"))

        val refreshReq = server.takeRequest()
        assertTrue(refreshReq.path!!.endsWith("/auth/refresh"))

        val retryReq = server.takeRequest()
        assertEquals("Bearer fresh.access.jwt", retryReq.getHeader("Authorization"))

        // Auditoría de logs: ningún token JWT ni refresh token debe aparecer en texto plano en HttpLoggingInterceptor
        assertFalse(capturedLogs.any { it.contains("expired.access.token") || it.contains("fresh.access.jwt") })
    }

    @Test
    fun `revoked refresh token should clear encrypted session, purge Room cache and emit expiration reason`() = runTest {
        server.enqueue(MockResponse().setResponseCode(401).setBody("""{"success":false,"message":"Unauthorized"}"""))
        server.enqueue(
            MockResponse().setResponseCode(401).setBody(
                """{"success":false,"message":"Refresh token revocado","error":{"code":"REFRESH_TOKEN_REVOKED"}}"""
            )
        )

        sessionManager.sessionExpiredEvents.test {
            val res = safeApiCall(json) { txApi.listTransactions() }
            assertTrue(res is AppResult.Error)
            assertEquals(401, (res as AppResult.Error).httpStatus)
            assertEquals("Tu sesión ha expirado. Inicia sesión nuevamente.", awaitItem())
        }

        assertFalse(sessionState.value.isAuthenticated)
        coVerify(exactly = 1) { database.clearAllUserCaches() }
    }

    @Test
    fun `network outage during refresh should return offline error without destroying valid local refresh credentials`() = runTest {
        // Simular que la app no tiene red al intentar operar
        server.shutdown()

        val result = safeApiCall(json) { txApi.listTransactions() }
        assertTrue(result is AppResult.Error)
        val err = result as AppResult.Error
        assertTrue(err.message.contains("Sin conexión", ignoreCase = true) || err.httpStatus == null)
        // La sesión no debe borrarse solo porque el usuario perdió internet temporalmente
        assertTrue(sessionState.value.isAuthenticated)
        assertEquals("valid.refresh.token", sessionState.value.refreshToken)
        coVerify(exactly = 0) { database.clearAllUserCaches() }
    }

    @Test
    fun `authInterceptor should never attach Authorization header on public login endpoint`() = runTest {
        server.enqueue(
            MockResponse().setResponseCode(401).setBody("""{"success":false,"message":"Credenciales inválidas"}""")
        )
        val publicOkHttp = OkHttpClient.Builder()
            .addInterceptor(AuthInterceptor(sessionManager))
            .build()
        val api = Retrofit.Builder()
            .baseUrl(server.url("/api/v1/"))
            .client(publicOkHttp)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
            .create(AuthApi::class.java)

        safeApiCall(json) { api.login(LoginRequestDto("ana@finanza.pe", "WrongPass1")) }
        val recorded = server.takeRequest()
        assertNull(recorded.getHeader("Authorization"))
        assertEquals("dev-uuid-01", recorded.getHeader("X-Device-Id"))
    }
}
