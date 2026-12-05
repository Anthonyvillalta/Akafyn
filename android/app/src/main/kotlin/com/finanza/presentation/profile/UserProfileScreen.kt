package com.finanza.presentation.profile

import android.app.Activity
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.rounded.Logout
import androidx.compose.material.icons.rounded.CalendarMonth
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Devices
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Fingerprint
import androidx.compose.material.icons.rounded.Info
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.Payments
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Smartphone
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalContext
import androidx.fragment.app.FragmentActivity
import com.finanza.core.security.BiometricLockManager
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.view.WindowCompat
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.finanza.BuildConfig
import com.finanza.core.common.DateTimeUtils
import com.finanza.core.common.UiState
import com.finanza.core.datastore.AppThemeMode
import com.finanza.core.designsystem.components.FinanzaErrorState
import com.finanza.core.designsystem.components.FinanzaLoadingState
import com.finanza.core.designsystem.theme.FinanzaDisplayFontFamily
import com.finanza.core.designsystem.theme.FinanzaTheme
import com.finanza.domain.model.UserProfile
import com.finanza.domain.model.UserSessionDevice

private val ProfileMidnightDeep = Color(0xFF02113B)
private val ProfileMidnightNavy = Color(0xFF03236B)
private val ProfileCobalt = Color(0xFF0047BA)
private val ProfileAzure = Color(0xFF1F74E6)
private val ProfileSkyGlow = Color(0xFF4CA2FF)
private val ProfileInkTitle = Color(0xFF061B4E)
private val ProfileInkMuted = Color(0xFF5E7196)
private val ProfileInkSubtle = Color(0xFF8FA0BE)
private val ProfileCardBorder = Color(0xFFE2ECFA)
private val ProfileSoftSurface = Color(0xFFF5F9FF)
private val ProfileSoftBorder = Color(0xFFE5EEFB)
private val ProfileIceBg = Color(0xFFEEF4FF)
private val ProfileIceBorder = Color(0xFFCFE0FF)
private val ProfileEmerald = Color(0xFF059669)
private val ProfileEmeraldBg = Color(0xFFE6F9F0)
private val ProfileEmeraldSurface = Color(0xFFF2FCF7)
private val ProfileEmeraldBorder = Color(0xFFBBEFD7)
private val ProfileRose = Color(0xFFE11D48)
private val ProfileRoseBg = Color(0xFFFFF0F3)
private val ProfileRoseBorder = Color(0xFFFECDD3)

/**
 * Módulo dedicado al perfil del usuario: identidad, datos personales, seguridad,
 * cambio de contraseña, sesiones activas y cierre de sesión.
 * Rediseñado en lenguaje Midnight Glass + Bento Blanco 2026 para Akafyn.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UserProfileScreen(
    onBack: () -> Unit,
    onShowMessage: suspend (String) -> Unit,
    viewModel: ProfileViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = FinanzaTheme.colors
    val view = LocalView.current
    val haptic = LocalHapticFeedback.current

    var showEditProfile by remember { mutableStateOf(false) }
    var showChangePassword by remember { mutableStateOf(false) }
    var showLogoutAllConfirm by remember { mutableStateOf(false) }
    var deviceToRevoke by remember { mutableStateOf<UserSessionDevice?>(null) }

    DisposableEffect(view) {
        val window = (view.context as? Activity)?.window
        val controller = window?.let { WindowCompat.getInsetsController(it, view) }
        controller?.isAppearanceLightStatusBars = false
        onDispose {}
    }

    LaunchedEffect(Unit) {
        viewModel.effects.collect { eff ->
            if (eff is ProfileEffect.ShowMessage) onShowMessage(eff.message)
        }
    }

    val currentProfile = (state.profileState as? UiState.Success)?.data

    // Bottom Sheet: Editar perfil
    if (showEditProfile && currentProfile != null) {
        val editSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { if (!state.isSubmitting) showEditProfile = false },
            sheetState = editSheetState,
            containerColor = Color.White,
            shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
            dragHandle = null
        ) {
            EditProfileSheetContent(
                profile = currentProfile,
                isSubmitting = state.isSubmitting,
                onDismiss = { if (!state.isSubmitting) showEditProfile = false },
                onSave = { name, phone, currency ->
                    viewModel.updateProfile(
                        fullName = name.trim(),
                        phone = phone?.trim()?.ifBlank { null },
                        defaultCurrency = currency,
                        themePreference = AppThemeMode.LIGHT
                    ) {
                        showEditProfile = false
                    }
                }
            )
        }
    }

    // Bottom Sheet: Cambiar contraseña
    if (showChangePassword) {
        val passwordSheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        ModalBottomSheet(
            onDismissRequest = { if (!state.isSubmitting) showChangePassword = false },
            sheetState = passwordSheetState,
            containerColor = Color.White,
            shape = RoundedCornerShape(topStart = 32.dp, topEnd = 32.dp),
            dragHandle = null
        ) {
            ChangePasswordSheetContent(
                isSubmitting = state.isSubmitting,
                onDismiss = { if (!state.isSubmitting) showChangePassword = false },
                onSubmit = { currentPwd, newPwd, confirmPwd ->
                    viewModel.changePassword(currentPwd, newPwd, confirmPwd) {
                        showChangePassword = false
                    }
                }
            )
        }
    }

    // Confirmación: Revocar sesión de otro dispositivo
    deviceToRevoke?.let { targetDevice ->
        ProfileDangerConfirmDialog(
            title = "Revocar dispositivo",
            message = "Se cerrará inmediatamente la sesión activa en \"${targetDevice.deviceName}\". Podrás volver a iniciar sesión cuando lo necesites.",
            confirmText = "Revocar acceso",
            onDismiss = { deviceToRevoke = null },
            onConfirm = {
                val id = targetDevice.deviceId
                deviceToRevoke = null
                viewModel.revokeSession(id)
            }
        )
    }

    // Confirmación: Cerrar todas las sesiones
    if (showLogoutAllConfirm) {
        ProfileDangerConfirmDialog(
            title = "Cerrar todas las sesiones",
            message = "Se revocarán todos los dispositivos autorizados en tu cuenta, incluyendo este teléfono.",
            confirmText = "Cerrar todas",
            onDismiss = { showLogoutAllConfirm = false },
            onConfirm = {
                showLogoutAllConfirm = false
                viewModel.logout(allDevices = true)
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
    ) {
        ProfileMidnightHero(
            profile = currentProfile,
            sessionsCount = state.sessions.size,
            onBack = onBack,
            onEditClick = if (currentProfile != null) {
                {
                    haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                    showEditProfile = true
                }
            } else {
                null
            }
        )

        when (val profileRes = state.profileState) {
            is UiState.Loading -> FinanzaLoadingState("Cargando perfil...")
            is UiState.Error -> FinanzaErrorState(profileRes.message, onRetry = viewModel::loadAll)
            is UiState.Empty -> Unit
            is UiState.Success -> {
                val profile = profileRes.data

                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    contentPadding = PaddingValues(start = 20.dp, end = 20.dp, top = 18.dp, bottom = 36.dp),
                    verticalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    item {
                        PersonalInfoBentoCard(
                            profile = profile,
                            onEditClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                showEditProfile = true
                            }
                        )
                    }

                    item {
                        val context = LocalContext.current
                        val biometricAvailable = remember(context) { BiometricLockManager.isAvailable(context) }
                        SecurityBentoCard(
                            biometricAvailable = biometricAvailable,
                            biometricLockEnabled = state.biometricLockEnabled,
                            privacyScreenEnabled = state.privacyScreenEnabled,
                            onChangePasswordClick = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                showChangePassword = true
                            },
                            onToggleBiometric = { wantEnable ->
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                if (!wantEnable) {
                                    viewModel.setBiometricLockEnabled(false)
                                } else {
                                    val activity = context as? FragmentActivity
                                    if (activity != null && biometricAvailable) {
                                        BiometricLockManager.authenticate(
                                            activity = activity,
                                            title = "Activar bloqueo biométrico",
                                            subtitle = "Confirma tu huella, rostro o PIN para proteger Akafyn",
                                            onSuccess = { viewModel.setBiometricLockEnabled(true) },
                                            onError = { /* cancelado o error temporal */ }
                                        )
                                    }
                                }
                            },
                            onTogglePrivacy = { enabled ->
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                viewModel.setPrivacyScreenEnabled(enabled)
                            }
                        )
                    }

                    item {
                        ActiveSessionsBentoCard(
                            sessions = state.sessions,
                            onRequestRevoke = { device ->
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                deviceToRevoke = device
                            }
                        )
                    }

                    item {
                        SessionActionsBentoCard(
                            isSubmitting = state.isSubmitting,
                            onLogoutCurrent = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                viewModel.logout(allDevices = false)
                            },
                            onLogoutAll = {
                                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                                showLogoutAllConfirm = true
                            }
                        )
                    }

                    item {
                        Text(
                            text = "AKAFYN · v${BuildConfig.VERSION_NAME}",
                            fontFamily = FinanzaDisplayFontFamily,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            letterSpacing = 1.2.sp,
                            color = ProfileInkSubtle,
                            textAlign = TextAlign.Center,
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(top = 4.dp, bottom = 8.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfileMidnightHero(
    profile: UserProfile?,
    sessionsCount: Int,
    onBack: () -> Unit,
    onEditClick: (() -> Unit)?
) {
    val heroShape = RoundedCornerShape(bottomStart = 34.dp, bottomEnd = 34.dp)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = 16.dp,
                shape = heroShape,
                ambientColor = ProfileMidnightDeep.copy(alpha = 0.24f),
                spotColor = ProfileCobalt.copy(alpha = 0.28f)
            )
            .clip(heroShape)
            .background(
                Brush.linearGradient(
                    colors = listOf(ProfileMidnightDeep, ProfileMidnightNavy, ProfileCobalt, ProfileAzure),
                    start = Offset(0f, 0f),
                    end = Offset(1100f, 700f)
                )
            )
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(ProfileSkyGlow.copy(alpha = 0.34f), Color.Transparent),
                    center = Offset(size.width * 0.90f, size.height * 0.14f),
                    radius = size.width * 0.62f
                ),
                radius = size.width * 0.62f,
                center = Offset(size.width * 0.90f, size.height * 0.14f)
            )
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(Color(0xFF7DD3FC).copy(alpha = 0.14f), Color.Transparent),
                    center = Offset(size.width * 0.10f, size.height * 0.88f),
                    radius = size.width * 0.45f
                ),
                radius = size.width * 0.45f,
                center = Offset(size.width * 0.10f, size.height * 0.88f)
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.08f),
                radius = size.width * 0.30f,
                center = Offset(size.width * 0.92f, size.height * 0.12f),
                style = Stroke(width = 1.dp.toPx())
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.05f),
                radius = size.width * 0.46f,
                center = Offset(size.width * 0.92f, size.height * 0.12f),
                style = Stroke(width = 1.dp.toPx())
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(start = 20.dp, end = 20.dp, top = 14.dp, bottom = 22.dp)
        ) {
            // Top Bar: Back + Eyebrow/Title + Frosted Edit
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.14f))
                        .border(1.dp, Color.White.copy(alpha = 0.24f), CircleShape)
                        .clickable(onClick = onBack),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                        contentDescription = "Volver",
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Spacer(modifier = Modifier.width(12.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "CUENTA Y SEGURIDAD",
                        fontFamily = FinanzaDisplayFontFamily,
                        fontSize = 9.5.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = 1.1.sp,
                        color = Color(0xFFBAE6FD)
                    )
                    Spacer(modifier = Modifier.height(1.dp))
                    Text(
                        text = "Mi perfil",
                        fontFamily = FinanzaDisplayFontFamily,
                        fontSize = 22.sp,
                        fontWeight = FontWeight.ExtraBold,
                        letterSpacing = (-0.5).sp,
                        color = Color.White
                    )
                }

                if (onEditClick != null) {
                    Box(
                        modifier = Modifier
                            .size(40.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.16f))
                            .border(1.dp, Color.White.copy(alpha = 0.28f), CircleShape)
                            .clickable(onClick = onEditClick),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Edit,
                            contentDescription = "Editar perfil",
                            tint = Color.White,
                            modifier = Modifier.size(19.dp)
                        )
                    }
                }
            }

            if (profile != null) {
                Spacer(modifier = Modifier.height(18.dp))

                val initials = remember(profile.fullName) {
                    profile.fullName
                        .split(" ")
                        .filter { it.isNotBlank() }
                        .take(2)
                        .joinToString("") { it.first().uppercase() }
                        .ifBlank { "AK" }
                }

                // Tarjeta translúcida integrada de identidad
                Surface(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(24.dp),
                    color = Color.White.copy(alpha = 0.11f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.20f))
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 16.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Avatar glass con halo luminoso y punto activo
                            Box(modifier = Modifier.size(68.dp)) {
                                Box(
                                    modifier = Modifier
                                        .fillMaxSize()
                                        .clip(CircleShape)
                                        .background(
                                            Brush.linearGradient(
                                                colors = listOf(
                                                    ProfileMidnightNavy,
                                                    ProfileCobalt,
                                                    ProfileSkyGlow
                                                )
                                            )
                                        )
                                        .border(
                                            width = 2.dp,
                                            brush = Brush.linearGradient(
                                                colors = listOf(
                                                    Color.White.copy(alpha = 0.65f),
                                                    Color.White.copy(alpha = 0.22f)
                                                )
                                            ),
                                            shape = CircleShape
                                        ),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Text(
                                        text = initials,
                                        fontFamily = FinanzaDisplayFontFamily,
                                        fontSize = 23.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        letterSpacing = (-0.5).sp,
                                        color = Color.White
                                    )
                                }
                                Box(
                                    modifier = Modifier
                                        .align(Alignment.BottomEnd)
                                        .padding(2.dp)
                                        .size(15.dp)
                                        .clip(CircleShape)
                                        .background(Color(0xFF34D399))
                                        .border(2.dp, ProfileMidnightNavy, CircleShape)
                                )
                            }

                            Spacer(modifier = Modifier.width(14.dp))

                            Column(modifier = Modifier.weight(1f)) {
                                Text(
                                    text = profile.fullName,
                                    fontFamily = FinanzaDisplayFontFamily,
                                    fontSize = 19.sp,
                                    fontWeight = FontWeight.ExtraBold,
                                    letterSpacing = (-0.4).sp,
                                    color = Color.White,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                                Spacer(modifier = Modifier.height(3.dp))
                                Text(
                                    text = profile.email,
                                    fontSize = 12.5.sp,
                                    fontWeight = FontWeight.Medium,
                                    color = Color.White.copy(alpha = 0.80f),
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }

                        Spacer(modifier = Modifier.height(14.dp))

                        // Píldoras de estado rápido
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Cuenta activa
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color(0xFF10B981).copy(alpha = 0.22f),
                                border = BorderStroke(1.dp, Color(0xFF6EE7B7).copy(alpha = 0.36f))
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(6.dp)
                                            .clip(CircleShape)
                                            .background(Color(0xFF6EE7B7))
                                    )
                                    Text(
                                        text = "Cuenta activa",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color.White
                                    )
                                }
                            }

                            // Moneda predeterminada
                            Surface(
                                shape = RoundedCornerShape(50),
                                color = Color.White.copy(alpha = 0.14f),
                                border = BorderStroke(1.dp, Color.White.copy(alpha = 0.20f))
                            ) {
                                Text(
                                    text = "Moneda: ${profile.defaultCurrency.uppercase()}",
                                    fontSize = 11.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = Color.White,
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                )
                            }

                            // Dispositivos conectados
                            if (sessionsCount > 0) {
                                Surface(
                                    shape = RoundedCornerShape(50),
                                    color = Color.White.copy(alpha = 0.14f),
                                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.20f))
                                ) {
                                    Text(
                                        text = if (sessionsCount == 1) "1 equipo" else "$sessionsCount equipos",
                                        fontSize = 11.sp,
                                        fontWeight = FontWeight.Bold,
                                        color = Color(0xFFBAE6FD),
                                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp)
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PersonalInfoBentoCard(
    profile: UserProfile,
    onEditClick: () -> Unit
) {
    val hasPhone = !profile.phone.isNullOrBlank()

    ProfileBentoSurface {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ProfileSectionMedallion(
                icon = Icons.Rounded.Person,
                gradient = listOf(ProfileMidnightDeep, ProfileCobalt, ProfileAzure)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "DATOS PERSONALES",
                    fontFamily = FinanzaDisplayFontFamily,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.0.sp,
                    color = ProfileCobalt
                )
                Text(
                    text = "Información personal",
                    fontFamily = FinanzaDisplayFontFamily,
                    fontSize = 16.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.3).sp,
                    color = ProfileInkTitle
                )
            }
            Surface(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .clickable(onClick = onEditClick),
                shape = RoundedCornerShape(50),
                color = ProfileIceBg,
                border = BorderStroke(1.dp, ProfileIceBorder)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(5.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = null,
                        tint = ProfileCobalt,
                        modifier = Modifier.size(14.dp)
                    )
                    Text(
                        text = "Editar",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = ProfileCobalt
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = ProfileSoftSurface,
            border = BorderStroke(1.dp, ProfileSoftBorder)
        ) {
            Column(modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)) {
                ProfileInfoRow(
                    icon = Icons.Rounded.Person,
                    label = "Nombre completo",
                    value = profile.fullName
                )
                HorizontalDivider(color = ProfileSoftBorder)
                ProfileInfoRow(
                    icon = Icons.Rounded.Email,
                    label = "Correo electrónico",
                    value = profile.email
                )
                HorizontalDivider(color = ProfileSoftBorder)
                ProfileInfoRow(
                    icon = Icons.Rounded.Phone,
                    label = "Teléfono",
                    value = profile.phone?.takeIf { it.isNotBlank() } ?: "No registrado",
                    mutedValue = !hasPhone
                )
                HorizontalDivider(color = ProfileSoftBorder)
                ProfileInfoRow(
                    icon = Icons.Rounded.Payments,
                    label = "Moneda predeterminada",
                    value = formatCurrencyLabel(profile.defaultCurrency)
                )
                HorizontalDivider(color = ProfileSoftBorder)
                ProfileInfoRow(
                    icon = Icons.Rounded.Schedule,
                    label = "Zona horaria",
                    value = profile.timezone
                )
                HorizontalDivider(color = ProfileSoftBorder)
                ProfileInfoRow(
                    icon = Icons.Rounded.CalendarMonth,
                    label = "Miembro desde",
                    value = DateTimeUtils.formatInstant(profile.createdAt)
                )
            }
        }
    }
}

@Composable
private fun SecurityBentoCard(
    biometricAvailable: Boolean,
    biometricLockEnabled: Boolean,
    privacyScreenEnabled: Boolean,
    onChangePasswordClick: () -> Unit,
    onToggleBiometric: (Boolean) -> Unit,
    onTogglePrivacy: (Boolean) -> Unit
) {
    val interactionSource = remember { MutableInteractionSource() }
    val pressed by interactionSource.collectIsPressedAsState()
    val scale by animateFloatAsState(
        targetValue = if (pressed) 0.985f else 1f,
        animationSpec = tween(120),
        label = "securityRowScale"
    )

    ProfileBentoSurface {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ProfileSectionMedallion(
                icon = Icons.Rounded.Shield,
                gradient = listOf(Color(0xFF047857), ProfileEmerald, Color(0xFF10B981))
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "PROTECCIÓN DE ACCESO",
                    fontFamily = FinanzaDisplayFontFamily,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.0.sp,
                    color = ProfileEmerald
                )
                Text(
                    text = "Seguridad y privacidad",
                    fontFamily = FinanzaDisplayFontFamily,
                    fontSize = 16.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.3).sp,
                    color = ProfileInkTitle
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // 1. Bloqueo biométrico (Huella / Rostro / PIN)
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = ProfileSoftSurface,
            border = BorderStroke(1.dp, ProfileSoftBorder)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(if (biometricLockEnabled) ProfileEmeraldBg else ProfileIceBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Fingerprint,
                        contentDescription = null,
                        tint = if (biometricLockEnabled) ProfileEmerald else ProfileCobalt,
                        modifier = Modifier.size(21.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Bloqueo biométrico",
                        fontFamily = FinanzaDisplayFontFamily,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = ProfileInkTitle
                    )
                    Text(
                        text = if (biometricAvailable) {
                            "Pide huella, rostro o PIN al volver a Akafyn"
                        } else {
                            "Configura huella o PIN en tu dispositivo"
                        },
                        fontSize = 11.5.sp,
                        color = ProfileInkMuted,
                        maxLines = 2
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Switch(
                    checked = biometricLockEnabled,
                    onCheckedChange = onToggleBiometric,
                    enabled = biometricAvailable || biometricLockEnabled,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = ProfileEmerald
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // 2. Privacidad en multitarea (FLAG_SECURE)
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(20.dp),
            color = ProfileSoftSurface,
            border = BorderStroke(1.dp, ProfileSoftBorder)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 12.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(13.dp))
                        .background(if (privacyScreenEnabled) ProfileEmeraldBg else ProfileIceBg),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.VisibilityOff,
                        contentDescription = null,
                        tint = if (privacyScreenEnabled) ProfileEmerald else ProfileCobalt,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(modifier = Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Ocultar en multitarea",
                        fontFamily = FinanzaDisplayFontFamily,
                        fontSize = 14.sp,
                        fontWeight = FontWeight.Bold,
                        color = ProfileInkTitle
                    )
                    Text(
                        text = "Protege tus saldos en apps recientes y capturas",
                        fontSize = 11.5.sp,
                        color = ProfileInkMuted,
                        maxLines = 2
                    )
                }
                Spacer(modifier = Modifier.width(8.dp))
                Switch(
                    checked = privacyScreenEnabled,
                    onCheckedChange = onTogglePrivacy,
                    colors = SwitchDefaults.colors(
                        checkedThumbColor = Color.White,
                        checkedTrackColor = ProfileCobalt
                    )
                )
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                }
                .clip(RoundedCornerShape(20.dp))
                .clickable(
                    interactionSource = interactionSource,
                    indication = LocalIndication.current,
                    onClick = onChangePasswordClick
                ),
            shape = RoundedCornerShape(20.dp),
            color = ProfileSoftSurface,
            border = BorderStroke(1.dp, ProfileSoftBorder)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 14.dp, vertical = 14.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(42.dp)
                        .clip(RoundedCornerShape(14.dp))
                        .background(
                            Brush.linearGradient(
                                colors = listOf(ProfileMidnightDeep, ProfileCobalt, ProfileAzure)
                            )
                        ),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Lock,
                        contentDescription = null,
                        tint = Color.White,
                        modifier = Modifier.size(20.dp)
                    )
                }

                Spacer(modifier = Modifier.width(13.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Cambiar contraseña",
                        fontFamily = FinanzaDisplayFontFamily,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = ProfileInkTitle
                    )
                    Spacer(modifier = Modifier.height(2.dp))
                    Text(
                        text = "Actualiza tu clave de acceso periódicamente",
                        fontSize = 12.sp,
                        color = ProfileInkMuted,
                        maxLines = 2,
                        overflow = TextOverflow.Ellipsis
                    )
                }

                Spacer(modifier = Modifier.width(10.dp))

                Box(
                    modifier = Modifier
                        .size(32.dp)
                        .clip(CircleShape)
                        .background(ProfileIceBg)
                        .border(1.dp, ProfileIceBorder, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.KeyboardArrowRight,
                        contentDescription = null,
                        tint = ProfileCobalt,
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun ActiveSessionsBentoCard(
    sessions: List<UserSessionDevice>,
    onRequestRevoke: (UserSessionDevice) -> Unit
) {
    ProfileBentoSurface {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ProfileSectionMedallion(
                icon = Icons.Rounded.Devices,
                gradient = listOf(Color(0xFF0C4A6E), Color(0xFF0284C7), Color(0xFF38BDF8))
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "CONTROL DE SESIONES",
                    fontFamily = FinanzaDisplayFontFamily,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.0.sp,
                    color = Color(0xFF0284C7)
                )
                Text(
                    text = "Dispositivos activos",
                    fontFamily = FinanzaDisplayFontFamily,
                    fontSize = 16.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.3).sp,
                    color = ProfileInkTitle
                )
            }
            Surface(
                shape = RoundedCornerShape(50),
                color = ProfileIceBg,
                border = BorderStroke(1.dp, ProfileIceBorder)
            ) {
                Text(
                    text = sessions.size.toString(),
                    fontFamily = FinanzaDisplayFontFamily,
                    fontSize = 12.sp,
                    fontWeight = FontWeight.ExtraBold,
                    color = ProfileCobalt,
                    modifier = Modifier.padding(horizontal = 11.dp, vertical = 4.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        if (sessions.isEmpty()) {
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(18.dp),
                color = ProfileSoftSurface,
                border = BorderStroke(1.dp, ProfileSoftBorder)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 14.dp, vertical = 14.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Devices,
                        contentDescription = null,
                        tint = ProfileInkSubtle,
                        modifier = Modifier.size(18.dp)
                    )
                    Text(
                        text = "No hay dispositivos registrados actualmente.",
                        fontSize = 13.sp,
                        color = ProfileInkMuted
                    )
                }
            }
        } else {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                sessions.forEach { device ->
                    SessionDeviceBentoTile(
                        device = device,
                        onRevokeClick = { onRequestRevoke(device) }
                    )
                }
            }
        }
    }
}

@Composable
private fun SessionDeviceBentoTile(
    device: UserSessionDevice,
    onRevokeClick: () -> Unit
) {
    val isMobile = remember(device.platform) {
        val lower = device.platform.lowercase()
        lower.contains("android") || lower.contains("ios") || lower.contains("mobile")
    }
    val deviceIcon = if (isMobile) Icons.Rounded.Smartphone else Icons.Rounded.Devices

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        color = if (device.currentSession) ProfileEmeraldSurface else ProfileSoftSurface,
        border = BorderStroke(
            width = 1.dp,
            color = if (device.currentSession) ProfileEmeraldBorder else ProfileSoftBorder
        )
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 13.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(13.dp))
                    .background(
                        if (device.currentSession) {
                            Brush.linearGradient(
                                colors = listOf(Color(0xFF047857), ProfileEmerald, Color(0xFF10B981))
                            )
                        } else {
                            Brush.linearGradient(
                                colors = listOf(ProfileIceBg, Color(0xFFDCE9FF))
                            )
                        }
                    ),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = deviceIcon,
                    contentDescription = null,
                    tint = if (device.currentSession) Color.White else ProfileCobalt,
                    modifier = Modifier.size(20.dp)
                )
            }

            Spacer(modifier = Modifier.width(12.dp))

            Column(modifier = Modifier.weight(1f)) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    Text(
                        text = device.deviceName,
                        fontFamily = FinanzaDisplayFontFamily,
                        fontSize = 13.5.sp,
                        fontWeight = if (device.currentSession) FontWeight.ExtraBold else FontWeight.Bold,
                        color = ProfileInkTitle,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (device.currentSession) {
                        Surface(
                            shape = RoundedCornerShape(50),
                            color = ProfileEmeraldBg,
                            border = BorderStroke(1.dp, ProfileEmeraldBorder)
                        ) {
                            Text(
                                text = "Este equipo",
                                fontSize = 10.sp,
                                fontWeight = FontWeight.ExtraBold,
                                color = ProfileEmerald,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 2.dp)
                            )
                        }
                    }
                }
                Spacer(modifier = Modifier.height(3.dp))
                Text(
                    text = "${device.platform} · ${device.lastIpAddress ?: "IP local"}",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = ProfileInkMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "Última actividad: ${DateTimeUtils.formatInstant(device.lastSeenAt)}",
                    fontSize = 11.sp,
                    color = ProfileInkSubtle,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }

            if (!device.currentSession) {
                Spacer(modifier = Modifier.width(8.dp))
                Surface(
                    modifier = Modifier
                        .clip(RoundedCornerShape(50))
                        .clickable(onClick = onRevokeClick),
                    shape = RoundedCornerShape(50),
                    color = ProfileRoseBg,
                    border = BorderStroke(1.dp, ProfileRoseBorder)
                ) {
                    Text(
                        text = "Revocar",
                        fontSize = 11.5.sp,
                        fontWeight = FontWeight.Bold,
                        color = ProfileRose,
                        modifier = Modifier.padding(horizontal = 11.dp, vertical = 6.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun SessionActionsBentoCard(
    isSubmitting: Boolean,
    onLogoutCurrent: () -> Unit,
    onLogoutAll: () -> Unit
) {
    ProfileBentoSurface {
        Text(
            text = "GESTIÓN DE ACCESO",
            fontFamily = FinanzaDisplayFontFamily,
            fontSize = 9.5.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = 1.0.sp,
            color = ProfileRose
        )
        Spacer(modifier = Modifier.height(2.dp))
        Text(
            text = "Cerrar sesión",
            fontFamily = FinanzaDisplayFontFamily,
            fontSize = 16.5.sp,
            fontWeight = FontWeight.ExtraBold,
            letterSpacing = (-0.3).sp,
            color = ProfileInkTitle
        )
        Spacer(modifier = Modifier.height(3.dp))
        Text(
            text = "Finaliza tu sesión actual o revoca el acceso en todos tus equipos vinculados.",
            fontSize = 12.sp,
            color = ProfileInkMuted
        )

        Spacer(modifier = Modifier.height(14.dp))

        // CTA principal suave de cierre en este dispositivo
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .clip(RoundedCornerShape(50))
                .clickable(enabled = !isSubmitting, onClick = onLogoutCurrent),
            shape = RoundedCornerShape(50),
            color = ProfileRoseBg,
            border = BorderStroke(1.dp, ProfileRoseBorder)
        ) {
            Box(
                modifier = Modifier.fillMaxSize(),
                contentAlignment = Alignment.Center
            ) {
                if (isSubmitting) {
                    CircularProgressIndicator(
                        modifier = Modifier.size(20.dp),
                        color = ProfileRose,
                        strokeWidth = 2.2.dp
                    )
                } else {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Rounded.Logout,
                            contentDescription = null,
                            tint = ProfileRose,
                            modifier = Modifier.size(18.dp)
                        )
                        Text(
                            text = "Cerrar sesión en este dispositivo",
                            fontFamily = FinanzaDisplayFontFamily,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Bold,
                            color = ProfileRose
                        )
                    }
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Acción secundaria: cerrar todas las sesiones
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .clip(RoundedCornerShape(50))
                .clickable(enabled = !isSubmitting, onClick = onLogoutAll),
            shape = RoundedCornerShape(50),
            color = ProfileSoftSurface,
            border = BorderStroke(1.dp, ProfileCardBorder)
        ) {
            Row(
                modifier = Modifier.fillMaxSize(),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Devices,
                    contentDescription = null,
                    tint = ProfileInkMuted,
                    modifier = Modifier.size(17.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Text(
                    text = "Cerrar sesión en todos los dispositivos",
                    fontFamily = FinanzaDisplayFontFamily,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = ProfileInkMuted
                )
            }
        }
    }
}

@Composable
private fun ProfileBentoSurface(
    content: @Composable () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = 10.dp,
                shape = RoundedCornerShape(28.dp),
                ambientColor = ProfileMidnightDeep.copy(alpha = 0.06f),
                spotColor = ProfileCobalt.copy(alpha = 0.08f)
            ),
        shape = RoundedCornerShape(28.dp),
        color = Color.White,
        border = BorderStroke(1.dp, ProfileCardBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 18.dp, vertical = 18.dp)
        ) {
            content()
        }
    }
}

@Composable
private fun ProfileSectionMedallion(
    icon: ImageVector,
    gradient: List<Color>
) {
    Box(
        modifier = Modifier
            .size(40.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(Brush.linearGradient(gradient)),
        contentAlignment = Alignment.Center
    ) {
        Icon(
            imageVector = icon,
            contentDescription = null,
            tint = Color.White,
            modifier = Modifier.size(20.dp)
        )
    }
}

@Composable
private fun ProfileInfoRow(
    icon: ImageVector,
    label: String,
    value: String,
    mutedValue: Boolean = false
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 11.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(
            modifier = Modifier
                .size(34.dp)
                .clip(RoundedCornerShape(11.dp))
                .background(ProfileIceBg)
                .border(1.dp, ProfileIceBorder.copy(alpha = 0.7f), RoundedCornerShape(11.dp)),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = ProfileCobalt,
                modifier = Modifier.size(17.dp)
            )
        }
        Spacer(modifier = Modifier.width(12.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = label,
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold,
                color = ProfileInkMuted
            )
            Spacer(modifier = Modifier.height(1.dp))
            Text(
                text = value,
                fontSize = 14.sp,
                fontWeight = if (mutedValue) FontWeight.Medium else FontWeight.SemiBold,
                color = if (mutedValue) ProfileInkSubtle else ProfileInkTitle,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

private fun formatCurrencyLabel(code: String): String = when (code.uppercase()) {
    "PEN" -> "PEN — Sol peruano (S/)"
    "USD" -> "USD — Dólar estadounidense ($)"
    "EUR" -> "EUR — Euro (€)"
    else -> code.uppercase()
}

@Composable
private fun EditProfileSheetContent(
    profile: UserProfile,
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onSave: (String, String?, String) -> Unit
) {
    val focusManager = LocalFocusManager.current
    val haptic = LocalHapticFeedback.current

    var fullName by remember(profile) { mutableStateOf(profile.fullName) }
    var phone by remember(profile) { mutableStateOf(profile.phone.orEmpty()) }
    var currency by remember(profile) { mutableStateOf(profile.defaultCurrency.uppercase()) }

    val canSubmit = !isSubmitting && fullName.trim().isNotEmpty()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(horizontal = 22.dp, vertical = 14.dp)
    ) {
        // Drag handle
        Box(
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .width(42.dp)
                .height(4.dp)
                .clip(RoundedCornerShape(50))
                .background(ProfileCardBorder)
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ProfileSectionMedallion(
                icon = Icons.Rounded.Edit,
                gradient = listOf(ProfileMidnightDeep, ProfileCobalt, ProfileAzure)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "ACTUALIZAR DATOS",
                    fontFamily = FinanzaDisplayFontFamily,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.0.sp,
                    color = ProfileCobalt
                )
                Text(
                    text = "Editar perfil",
                    fontFamily = FinanzaDisplayFontFamily,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.4).sp,
                    color = ProfileInkTitle
                )
            }
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(ProfileSoftSurface)
                    .border(1.dp, ProfileCardBorder, CircleShape)
                    .clickable(enabled = !isSubmitting, onClick = onDismiss),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Cerrar",
                    tint = ProfileInkMuted,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(20.dp))

        ProfileSheetTextField(
            value = fullName,
            onValueChange = { fullName = it },
            label = "Nombre completo",
            placeholder = "Tu nombre y apellido",
            leadingIcon = Icons.Rounded.Person,
            imeAction = ImeAction.Next
        )

        Spacer(modifier = Modifier.height(14.dp))

        ProfileSheetTextField(
            value = phone,
            onValueChange = { phone = it },
            label = "Teléfono (opcional)",
            placeholder = "Ej. +51 999 888 777",
            leadingIcon = Icons.Rounded.Phone,
            keyboardType = KeyboardType.Phone,
            imeAction = ImeAction.Done,
            onImeAction = { focusManager.clearFocus() }
        )

        Spacer(modifier = Modifier.height(16.dp))

        Text(
            text = "Moneda predeterminada",
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Bold,
            color = ProfileInkTitle,
            modifier = Modifier.padding(start = 2.dp, bottom = 8.dp)
        )

        ProfileCurrencySegmentedSelector(
            selectedCurrency = currency,
            onSelect = { code ->
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                currency = code
            }
        )

        Spacer(modifier = Modifier.height(24.dp))

        ProfilePrimaryPillCta(
            text = "Guardar cambios",
            loading = isSubmitting,
            enabled = canSubmit,
            onClick = {
                focusManager.clearFocus()
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onSave(fullName, phone, currency)
            }
        )

        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
private fun ChangePasswordSheetContent(
    isSubmitting: Boolean,
    onDismiss: () -> Unit,
    onSubmit: (String, String, String) -> Unit
) {
    val focusManager = LocalFocusManager.current
    val haptic = LocalHapticFeedback.current

    var currentPwd by remember { mutableStateOf("") }
    var newPwd by remember { mutableStateOf("") }
    var confirmPwd by remember { mutableStateOf("") }

    val hasMinLength = newPwd.length >= 8
    val hasUpper = newPwd.any { it.isUpperCase() }
    val hasLower = newPwd.any { it.isLowerCase() }
    val hasDigit = newPwd.any { it.isDigit() }
    val passwordsMatch = confirmPwd.isNotEmpty() && newPwd == confirmPwd
    val canSubmit = !isSubmitting &&
        currentPwd.isNotBlank() &&
        newPwd.isNotBlank() &&
        confirmPwd.isNotBlank()

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .imePadding()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
            .padding(horizontal = 22.dp, vertical = 14.dp)
    ) {
        // Drag handle
        Box(
            modifier = Modifier
                .align(Alignment.CenterHorizontally)
                .width(42.dp)
                .height(4.dp)
                .clip(RoundedCornerShape(50))
                .background(ProfileCardBorder)
        )

        Spacer(modifier = Modifier.height(16.dp))

        // Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            ProfileSectionMedallion(
                icon = Icons.Rounded.Lock,
                gradient = listOf(ProfileMidnightDeep, ProfileCobalt, ProfileAzure)
            )
            Spacer(modifier = Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "SEGURIDAD DE CUENTA",
                    fontFamily = FinanzaDisplayFontFamily,
                    fontSize = 9.5.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.0.sp,
                    color = ProfileCobalt
                )
                Text(
                    text = "Cambiar contraseña",
                    fontFamily = FinanzaDisplayFontFamily,
                    fontSize = 19.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = (-0.4).sp,
                    color = ProfileInkTitle
                )
            }
            Box(
                modifier = Modifier
                    .size(34.dp)
                    .clip(CircleShape)
                    .background(ProfileSoftSurface)
                    .border(1.dp, ProfileCardBorder, CircleShape)
                    .clickable(enabled = !isSubmitting, onClick = onDismiss),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Close,
                    contentDescription = "Cerrar",
                    tint = ProfileInkMuted,
                    modifier = Modifier.size(18.dp)
                )
            }
        }

        Spacer(modifier = Modifier.height(14.dp))

        // Nota informativa de seguridad
        Surface(
            modifier = Modifier.fillMaxWidth(),
            shape = RoundedCornerShape(16.dp),
            color = ProfileIceBg,
            border = BorderStroke(1.dp, ProfileIceBorder)
        ) {
            Row(
                modifier = Modifier.padding(horizontal = 13.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                Icon(
                    imageVector = Icons.Rounded.Info,
                    contentDescription = null,
                    tint = ProfileCobalt,
                    modifier = Modifier.size(18.dp)
                )
                Text(
                    text = "Por tu seguridad, tras actualizar la contraseña deberás iniciar sesión nuevamente.",
                    fontSize = 12.sp,
                    fontWeight = FontWeight.Medium,
                    color = ProfileInkTitle,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        Spacer(modifier = Modifier.height(16.dp))

        ProfileSheetPasswordField(
            value = currentPwd,
            onValueChange = { currentPwd = it },
            label = "Contraseña actual",
            placeholder = "Ingresa tu clave actual",
            imeAction = ImeAction.Next
        )

        Spacer(modifier = Modifier.height(13.dp))

        ProfileSheetPasswordField(
            value = newPwd,
            onValueChange = { newPwd = it },
            label = "Nueva contraseña",
            placeholder = "Mínimo 8 caracteres",
            imeAction = ImeAction.Next
        )

        Spacer(modifier = Modifier.height(10.dp))

        // Píldoras de requisitos en vivo (2x2)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PasswordRuleChip(label = "8+ caracteres", satisfied = hasMinLength, modifier = Modifier.weight(1f))
            PasswordRuleChip(label = "Mayúscula", satisfied = hasUpper, modifier = Modifier.weight(1f))
        }
        Spacer(modifier = Modifier.height(6.dp))
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            PasswordRuleChip(label = "Minúscula", satisfied = hasLower, modifier = Modifier.weight(1f))
            PasswordRuleChip(label = "Número", satisfied = hasDigit, modifier = Modifier.weight(1f))
        }

        Spacer(modifier = Modifier.height(13.dp))

        ProfileSheetPasswordField(
            value = confirmPwd,
            onValueChange = { confirmPwd = it },
            label = "Confirmar nueva contraseña",
            placeholder = "Repite la nueva clave",
            imeAction = ImeAction.Done,
            onImeAction = {
                focusManager.clearFocus()
                if (canSubmit) onSubmit(currentPwd, newPwd, confirmPwd)
            }
        )

        AnimatedVisibility(visible = confirmPwd.isNotEmpty()) {
            Surface(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 10.dp),
                shape = RoundedCornerShape(14.dp),
                color = if (passwordsMatch) ProfileEmeraldBg else ProfileRoseBg,
                border = BorderStroke(
                    width = 1.dp,
                    color = if (passwordsMatch) ProfileEmeraldBorder else ProfileRoseBorder
                )
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(7.dp)
                ) {
                    Icon(
                        imageVector = if (passwordsMatch) Icons.Rounded.CheckCircle else Icons.Rounded.ErrorOutline,
                        contentDescription = null,
                        tint = if (passwordsMatch) ProfileEmerald else ProfileRose,
                        modifier = Modifier.size(16.dp)
                    )
                    Text(
                        text = if (passwordsMatch) "Las contraseñas coinciden" else "Las contraseñas no coinciden",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.Bold,
                        color = if (passwordsMatch) ProfileEmerald else ProfileRose
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(22.dp))

        ProfilePrimaryPillCta(
            text = "Actualizar contraseña",
            loading = isSubmitting,
            enabled = canSubmit,
            onClick = {
                focusManager.clearFocus()
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onSubmit(currentPwd, newPwd, confirmPwd)
            }
        )

        Spacer(modifier = Modifier.height(8.dp))
    }
}

@Composable
private fun PasswordRuleChip(
    label: String,
    satisfied: Boolean,
    modifier: Modifier = Modifier
) {
    val bg by animateColorAsState(
        targetValue = if (satisfied) ProfileEmeraldBg else ProfileSoftSurface,
        animationSpec = tween(180),
        label = "pwdRuleBg"
    )
    val border by animateColorAsState(
        targetValue = if (satisfied) ProfileEmeraldBorder else ProfileSoftBorder,
        animationSpec = tween(180),
        label = "pwdRuleBorder"
    )
    val fg by animateColorAsState(
        targetValue = if (satisfied) ProfileEmerald else ProfileInkMuted,
        animationSpec = tween(180),
        label = "pwdRuleFg"
    )

    Surface(
        modifier = modifier,
        shape = RoundedCornerShape(50),
        color = bg,
        border = BorderStroke(1.dp, border)
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp)
        ) {
            Box(
                modifier = Modifier
                    .size(6.dp)
                    .clip(CircleShape)
                    .background(if (satisfied) ProfileEmerald else ProfileInkSubtle)
            )
            Text(
                text = label,
                fontSize = 11.5.sp,
                fontWeight = if (satisfied) FontWeight.Bold else FontWeight.Medium,
                color = fg,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }
    }
}

@Composable
private fun ProfileCurrencySegmentedSelector(
    selectedCurrency: String,
    onSelect: (String) -> Unit
) {
    val options = listOf(
        Triple("PEN", "S/", "Soles"),
        Triple("USD", "$", "Dólares"),
        Triple("EUR", "€", "Euros")
    )

    Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        color = ProfileSoftSurface,
        border = BorderStroke(1.dp, ProfileCardBorder)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            options.forEach { (code, symbol, name) ->
                val selected = selectedCurrency.equals(code, ignoreCase = true)
                val bg by animateColorAsState(
                    targetValue = if (selected) ProfileCobalt else Color.Transparent,
                    animationSpec = tween(180),
                    label = "profileCurrencyBg"
                )
                val fg by animateColorAsState(
                    targetValue = if (selected) Color.White else ProfileInkTitle,
                    animationSpec = tween(180),
                    label = "profileCurrencyFg"
                )

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(bg)
                        .clickable { onSelect(code) }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        Text(
                            text = "$symbol  $code",
                            fontFamily = FinanzaDisplayFontFamily,
                            fontSize = 13.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = fg
                        )
                        Text(
                            text = name,
                            fontSize = 10.5.sp,
                            fontWeight = FontWeight.Medium,
                            color = if (selected) Color(0xFFBAE6FD) else ProfileInkMuted
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ProfileSheetTextField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    leadingIcon: ImageVector,
    keyboardType: KeyboardType = KeyboardType.Text,
    imeAction: ImeAction = ImeAction.Next,
    onImeAction: (() -> Unit)? = null
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Bold,
            color = ProfileInkTitle,
            modifier = Modifier.padding(start = 2.dp, bottom = 7.dp)
        )
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            placeholder = {
                Text(
                    text = placeholder,
                    style = MaterialTheme.typography.bodyMedium,
                    color = ProfileInkSubtle
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = ProfileCobalt,
                    modifier = Modifier.size(20.dp)
                )
            },
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyLarge.copy(
                color = ProfileInkTitle,
                fontWeight = FontWeight.Medium
            ),
            keyboardOptions = KeyboardOptions(
                keyboardType = keyboardType,
                imeAction = imeAction
            ),
            keyboardActions = KeyboardActions(
                onDone = { onImeAction?.invoke() },
                onNext = { onImeAction?.invoke() }
            ),
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = Color.White,
                unfocusedContainerColor = ProfileSoftSurface,
                focusedBorderColor = ProfileCobalt,
                unfocusedBorderColor = ProfileCardBorder,
                cursorColor = ProfileCobalt,
                focusedTextColor = ProfileInkTitle,
                unfocusedTextColor = ProfileInkTitle
            ),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun ProfileSheetPasswordField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    imeAction: ImeAction = ImeAction.Next,
    onImeAction: (() -> Unit)? = null
) {
    var visible by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            fontSize = 12.5.sp,
            fontWeight = FontWeight.Bold,
            color = ProfileInkTitle,
            modifier = Modifier.padding(start = 2.dp, bottom = 7.dp)
        )
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            placeholder = {
                Text(
                    text = placeholder,
                    style = MaterialTheme.typography.bodyMedium,
                    color = ProfileInkSubtle
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = ProfileCobalt,
                    modifier = Modifier.size(20.dp)
                )
            },
            trailingIcon = {
                IconButton(onClick = { visible = !visible }) {
                    Icon(
                        imageVector = if (visible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                        contentDescription = if (visible) "Ocultar contraseña" else "Mostrar contraseña",
                        tint = ProfileInkMuted,
                        modifier = Modifier.size(20.dp)
                    )
                }
            },
            visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyLarge.copy(
                color = ProfileInkTitle,
                fontWeight = FontWeight.Medium
            ),
            keyboardOptions = KeyboardOptions(
                keyboardType = KeyboardType.Password,
                imeAction = imeAction
            ),
            keyboardActions = KeyboardActions(
                onDone = { onImeAction?.invoke() },
                onNext = { onImeAction?.invoke() }
            ),
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = Color.White,
                unfocusedContainerColor = ProfileSoftSurface,
                focusedBorderColor = ProfileCobalt,
                unfocusedBorderColor = ProfileCardBorder,
                cursorColor = ProfileCobalt,
                focusedTextColor = ProfileInkTitle,
                unfocusedTextColor = ProfileInkTitle
            ),
            modifier = Modifier.fillMaxWidth()
        )
    }
}

@Composable
private fun ProfilePrimaryPillCta(
    text: String,
    loading: Boolean,
    enabled: Boolean,
    onClick: () -> Unit
) {
    val active = enabled && !loading
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(54.dp)
            .shadow(
                elevation = if (active) 12.dp else 2.dp,
                shape = RoundedCornerShape(50),
                ambientColor = ProfileCobalt.copy(alpha = 0.28f),
                spotColor = ProfileCobalt.copy(alpha = 0.34f)
            )
            .clip(RoundedCornerShape(50))
            .background(
                Brush.horizontalGradient(
                    colors = if (active) {
                        listOf(ProfileMidnightDeep, ProfileCobalt, ProfileAzure)
                    } else {
                        listOf(
                            ProfileMidnightDeep.copy(alpha = 0.45f),
                            ProfileCobalt.copy(alpha = 0.45f),
                            ProfileAzure.copy(alpha = 0.45f)
                        )
                    }
                )
            )
            .border(1.dp, Color.White.copy(alpha = 0.18f), RoundedCornerShape(50))
            .clickable(enabled = active, onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(22.dp),
                color = Color.White,
                strokeWidth = 2.4.dp
            )
        } else {
            Text(
                text = text,
                fontFamily = FinanzaDisplayFontFamily,
                fontSize = 15.sp,
                fontWeight = FontWeight.Bold,
                color = Color.White
            )
        }
    }
}

@Composable
private fun ProfileDangerConfirmDialog(
    title: String,
    message: String,
    confirmText: String,
    onDismiss: () -> Unit,
    onConfirm: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = Color.White,
        shape = RoundedCornerShape(26.dp),
        icon = {
            Box(
                modifier = Modifier
                    .size(46.dp)
                    .clip(CircleShape)
                    .background(ProfileRoseBg)
                    .border(1.dp, ProfileRoseBorder, CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.WarningAmber,
                    contentDescription = null,
                    tint = ProfileRose,
                    modifier = Modifier.size(24.dp)
                )
            }
        },
        title = {
            Text(
                text = title,
                fontFamily = FinanzaDisplayFontFamily,
                fontSize = 18.sp,
                fontWeight = FontWeight.ExtraBold,
                color = ProfileInkTitle,
                textAlign = TextAlign.Center
            )
        },
        text = {
            Text(
                text = message,
                fontSize = 13.5.sp,
                color = ProfileInkMuted,
                textAlign = TextAlign.Center
            )
        },
        confirmButton = {
            Surface(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .clickable(onClick = onConfirm),
                shape = RoundedCornerShape(50),
                color = ProfileRose
            ) {
                Text(
                    text = confirmText,
                    fontFamily = FinanzaDisplayFontFamily,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
                )
            }
        },
        dismissButton = {
            Surface(
                modifier = Modifier
                    .clip(RoundedCornerShape(50))
                    .clickable(onClick = onDismiss),
                shape = RoundedCornerShape(50),
                color = ProfileSoftSurface,
                border = BorderStroke(1.dp, ProfileCardBorder)
            ) {
                Text(
                    text = "Cancelar",
                    fontFamily = FinanzaDisplayFontFamily,
                    fontSize = 13.sp,
                    fontWeight = FontWeight.Bold,
                    color = ProfileInkMuted,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 9.dp)
                )
            }
        }
    )
}
