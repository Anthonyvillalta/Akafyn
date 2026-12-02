package com.finanza.security

import com.finanza.auth.controller.AuthController
import com.finanza.auth.repository.UserDeviceRepository
import com.finanza.auth.service.AuthService
import com.finanza.auth.service.PasswordResetService
import com.finanza.common.exception.GlobalExceptionHandler
import com.finanza.config.CorsConfig
import com.finanza.config.FinanzaProperties
import com.finanza.config.JacksonConfig
import com.finanza.config.SecurityConfig
import com.finanza.user.controller.UserController
import com.finanza.user.repository.UserRepository
import com.finanza.user.service.UserService
import com.ninjasquad.springmockk.MockkBean
import io.mockk.every
import io.mockk.just
import io.mockk.runs
import org.junit.jupiter.api.BeforeEach
import org.junit.jupiter.api.Test
import org.springframework.beans.factory.annotation.Autowired
import org.springframework.boot.context.properties.EnableConfigurationProperties
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest
import org.springframework.context.annotation.Import
import org.springframework.http.MediaType
import org.springframework.test.context.ActiveProfiles
import org.springframework.test.web.servlet.MockMvc
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get
import org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath
import org.springframework.test.web.servlet.result.MockMvcResultMatchers.status

@WebMvcTest(controllers = [AuthController::class, UserController::class])
@ActiveProfiles("test")
@Import(
    SecurityConfig::class,
    CorsConfig::class,
    JacksonConfig::class,
    GlobalExceptionHandler::class,
    JwtService::class,
    JwtAuthenticationFilter::class,
    RateLimitingFilter::class,
    FinanzaSecurityHandlers::class,
    CustomUserDetailsService::class
)
@EnableConfigurationProperties(FinanzaProperties::class)
class SecurityAndAuthControllerTest {

    @Autowired
    private lateinit var mockMvc: MockMvc

    @Autowired
    private lateinit var rateLimitingFilter: RateLimitingFilter

    @MockkBean
    private lateinit var authService: AuthService

    @MockkBean
    private lateinit var passwordResetService: PasswordResetService

    @MockkBean
    private lateinit var userService: UserService

    @MockkBean
    private lateinit var userRepository: UserRepository

    @MockkBean
    private lateinit var userDeviceRepository: UserDeviceRepository

    @BeforeEach
    fun clearRateLimiter() {
        rateLimitingFilter.clearBuckets()
    }

    @Test
    fun `protected auth and user endpoints should return 401 when unauthenticated`() {
        mockMvc.perform(get("/api/v1/users/me"))
            .andExpect(status().isUnauthorized)
            .andExpect(jsonPath("$.error.code").value("UNAUTHORIZED"))

        mockMvc.perform(get("/api/v1/auth/sessions"))
            .andExpect(status().isUnauthorized)

        mockMvc.perform(post("/api/v1/auth/logout"))
            .andExpect(status().isUnauthorized)
    }

    @Test
    fun `register should validate email and password complexity`() {
        mockMvc.perform(
            post("/api/v1/auth/register")
                .contentType(MediaType.APPLICATION_JSON)
                .content("""{"email":"bad-email","password":"weak","fullName":"A"}""")
        )
            .andExpect(status().isBadRequest)
            .andExpect(jsonPath("$.error.code").value("VALIDATION_ERROR"))
            .andExpect(jsonPath("$.error.fieldErrors.email").exists())
            .andExpect(jsonPath("$.error.fieldErrors.password").exists())
            .andExpect(jsonPath("$.error.fieldErrors.fullName").exists())
    }

    @Test
    fun `forgot-password endpoint should enforce strict rate limiting after 5 requests per minute`() {
        every { passwordResetService.requestPasswordReset(any(), any(), any()) } just runs

        val body = """{"email":"demo@finanza.pe"}"""
        repeat(5) {
            mockMvc.perform(
                post("/api/v1/auth/forgot-password")
                    .header("X-Forwarded-For", "10.10.10.50")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(body)
            ).andExpect(status().isOk)
        }

        mockMvc.perform(
            post("/api/v1/auth/forgot-password")
                .header("X-Forwarded-For", "10.10.10.50")
                .contentType(MediaType.APPLICATION_JSON)
                .content(body)
        )
            .andExpect(status().isTooManyRequests)
            .andExpect(jsonPath("$.success").value(false))
            .andExpect(jsonPath("$.error.code").value("RATE_LIMIT_EXCEEDED"))
    }
}
