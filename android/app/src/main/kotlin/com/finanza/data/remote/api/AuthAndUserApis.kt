package com.finanza.data.remote.api

import com.finanza.core.network.ApiResponseDto
import com.finanza.data.remote.dto.AuthResponseDto
import com.finanza.data.remote.dto.ChangePasswordRequestDto
import com.finanza.data.remote.dto.ForgotPasswordRequestDto
import com.finanza.data.remote.dto.LoginRequestDto
import com.finanza.data.remote.dto.LogoutRequestDto
import com.finanza.data.remote.dto.RefreshTokenRequestDto
import com.finanza.data.remote.dto.RegisterRequestDto
import com.finanza.data.remote.dto.ResetPasswordRequestDto
import com.finanza.data.remote.dto.UpdateProfileRequestDto
import com.finanza.data.remote.dto.UserProfileDto
import com.finanza.data.remote.dto.UserSessionDto
import com.finanza.data.remote.dto.VerifyResetCodeRequestDto
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.DELETE
import retrofit2.http.GET
import retrofit2.http.POST
import retrofit2.http.PUT
import retrofit2.http.Path

interface AuthApi {
    @POST("auth/register")
    suspend fun register(@Body request: RegisterRequestDto): Response<ApiResponseDto<AuthResponseDto>>

    @POST("auth/login")
    suspend fun login(@Body request: LoginRequestDto): Response<ApiResponseDto<AuthResponseDto>>

    @POST("auth/refresh")
    suspend fun refreshToken(@Body request: RefreshTokenRequestDto): Response<ApiResponseDto<AuthResponseDto>>

    @POST("auth/logout")
    suspend fun logout(@Body request: LogoutRequestDto): Response<ApiResponseDto<Unit>>

    @POST("auth/logout-all")
    suspend fun logoutAll(): Response<ApiResponseDto<Unit>>

    @POST("auth/forgot-password")
    suspend fun forgotPassword(@Body request: ForgotPasswordRequestDto): Response<ApiResponseDto<Unit>>

    @POST("auth/verify-reset-code")
    suspend fun verifyResetCode(@Body request: VerifyResetCodeRequestDto): Response<ApiResponseDto<Unit>>

    @POST("auth/reset-password")
    suspend fun resetPassword(@Body request: ResetPasswordRequestDto): Response<ApiResponseDto<Unit>>

    @GET("auth/sessions")
    suspend fun getSessions(): Response<ApiResponseDto<List<UserSessionDto>>>

    @DELETE("auth/sessions/{deviceId}")
    suspend fun revokeSession(@Path("deviceId") deviceId: Long): Response<ApiResponseDto<Unit>>
}

interface UserApi {
    @GET("users/me")
    suspend fun getProfile(): Response<ApiResponseDto<UserProfileDto>>

    @PUT("users/me")
    suspend fun updateProfile(@Body request: UpdateProfileRequestDto): Response<ApiResponseDto<UserProfileDto>>

    @PUT("users/me/password")
    suspend fun changePassword(@Body request: ChangePasswordRequestDto): Response<ApiResponseDto<Unit>>
}
