package com.finanza.presentation.auth

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.ArrowForward
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Email
import androidx.compose.material.icons.rounded.ErrorOutline
import androidx.compose.material.icons.rounded.Key
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MarkEmailRead
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PersonAddAlt1
import androidx.compose.material.icons.rounded.Phone
import androidx.compose.material.icons.rounded.VerifiedUser
import androidx.compose.material.icons.rounded.Visibility
import androidx.compose.material.icons.rounded.VisibilityOff
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.hilt.navigation.compose.hiltViewModel
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.finanza.core.designsystem.components.FinanzaLogoMark
import com.finanza.core.designsystem.theme.FinanzaDisplayFontFamily
import com.finanza.core.designsystem.theme.FinanzaTheme

private val AuthMidnightDeep = Color(0xFF02113B)
private val AuthMidnightNavy = Color(0xFF03236B)
private val AuthCobalt = Color(0xFF0047BA)
private val AuthAzure = Color(0xFF1F74E6)
private val AuthSkyGlow = Color(0xFF4CA2FF)
private val AuthInkTitle = Color(0xFF061B4E)
private val AuthInkMuted = Color(0xFF5E7196)
private val AuthCardBorder = Color(0xFFE2ECFA)
private val AuthFieldBg = Color(0xFFF6F9FF)
private val AuthFieldBorder = Color(0xFFDCE7FA)
private val AuthIceSurface = Color(0xFFEEF4FF)
private val AuthIceBorder = Color(0xFFCFE0FF)
private val AuthRoseBg = Color(0xFFFFF1F4)
private val AuthRoseBorder = Color(0xFFFECDD3)
private val AuthRoseText = Color(0xFFBE123C)
private val AuthEmerald = Color(0xFF059669)
private val AuthEmeraldBg = Color(0xFFECFDF5)

@Composable
fun LoginScreen(
    onAuthenticated: () -> Unit,
    onNavigateToRegister: () -> Unit,
    onNavigateToForgotPassword: () -> Unit,
    onShowMessage: suspend (String) -> Unit,
    viewModel: AuthViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = FinanzaTheme.colors
    val focusManager = LocalFocusManager.current

    LaunchedEffect(Unit) {
        viewModel.effects.collect { effect ->
            when (effect) {
                AuthEffect.Authenticated -> onAuthenticated()
                is AuthEffect.ShowMessage -> onShowMessage(effect.message)
                else -> Unit
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .imePadding()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
    ) {
        // Cabecera arquitectónica Midnight Glass
        AuthMidnightHeroSurface(bottomContentPadding = 58.dp) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                FinanzaLogoMark(onDarkHeader = true)
                Surface(
                    shape = RoundedCornerShape(50),
                    color = Color.White.copy(alpha = 0.13f),
                    border = BorderStroke(1.dp, Color.White.copy(alpha = 0.22f))
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(5.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.VerifiedUser,
                            contentDescription = null,
                            tint = Color(0xFF7DD3FC),
                            modifier = Modifier.size(13.dp)
                        )
                        Text(
                            text = "Seguro",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.SemiBold,
                            color = Color.White
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.height(22.dp))

            Text(
                text = "Bienvenido de vuelta",
                fontFamily = FinanzaDisplayFontFamily,
                fontSize = 27.sp,
                fontWeight = FontWeight.ExtraBold,
                color = Color.White,
                letterSpacing = (-0.7).sp
            )
            Spacer(modifier = Modifier.height(6.dp))
            Text(
                text = "Controla tus cuentas, presupuestos y metas financieras en tiempo real.",
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.80f),
                lineHeight = 20.sp
            )
        }

        // Contenido flotante solapado elegantemente sobre el Hero
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .offset(y = (-34).dp)
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            AuthBentoCard {
                Text(
                    text = "INICIAR SESIÓN",
                    fontFamily = FinanzaDisplayFontFamily,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.2.sp,
                    color = AuthAzure
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Ingresa con tu correo registrado",
                    style = MaterialTheme.typography.titleMedium,
                    color = AuthInkTitle,
                    fontWeight = FontWeight.Bold
                )

                Spacer(modifier = Modifier.height(18.dp))

                AuthInputField(
                    value = state.email,
                    onValueChange = viewModel::onEmailChanged,
                    label = "Correo electrónico",
                    placeholder = "tu@correo.pe",
                    leadingIcon = Icons.Rounded.Email,
                    errorText = state.fieldErrors["email"],
                    keyboardType = KeyboardType.Email,
                    imeAction = ImeAction.Next,
                    onImeAction = { focusManager.moveFocus(FocusDirection.Down) }
                )

                Spacer(modifier = Modifier.height(14.dp))

                AuthPasswordInputField(
                    value = state.password,
                    onValueChange = viewModel::onPasswordChanged,
                    label = "Contraseña",
                    placeholder = "Ingresa tu contraseña",
                    errorText = state.fieldErrors["password"],
                    imeAction = ImeAction.Done,
                    onImeAction = {
                        focusManager.clearFocus()
                        viewModel.login()
                    }
                )

                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 6.dp),
                    horizontalArrangement = Arrangement.End
                ) {
                    Text(
                        text = "¿Olvidaste tu contraseña?",
                        style = MaterialTheme.typography.labelLarge,
                        fontWeight = FontWeight.Bold,
                        color = AuthCobalt,
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .clickable {
                                viewModel.clearErrors()
                                onNavigateToForgotPassword()
                            }
                            .padding(horizontal = 6.dp, vertical = 6.dp)
                    )
                }

                AnimatedVisibility(visible = !state.generalError.isNullOrBlank()) {
                    Column {
                        Spacer(modifier = Modifier.height(10.dp))
                        ErrorBanner(message = state.generalError.orEmpty())
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))

                AuthPrimaryPillButton(
                    text = "Iniciar sesión",
                    onClick = {
                        focusManager.clearFocus()
                        viewModel.login()
                    },
                    loading = state.isLoading,
                    showTrailingArrow = true
                )
            }

            // Tarjeta secundaria de registro rápido
            Surface(
                modifier = Modifier.fillMaxWidth(),
                shape = RoundedCornerShape(24.dp),
                color = Color.White,
                border = BorderStroke(1.dp, AuthCardBorder)
            ) {
                Column(
                    modifier = Modifier.padding(horizontal = 20.dp, vertical = 18.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = "¿Aún no tienes una cuenta?",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                        color = AuthInkTitle
                    )
                    Spacer(modifier = Modifier.height(3.dp))
                    Text(
                        text = "Empieza gratis y organiza todas tus finanzas en 1 minuto.",
                        style = MaterialTheme.typography.bodySmall,
                        color = AuthInkMuted,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(14.dp))
                    AuthSecondaryPillButton(
                        text = "Crear cuenta en Akafyn",
                        leadingIcon = Icons.Rounded.PersonAddAlt1,
                        onClick = {
                            viewModel.clearErrors()
                            onNavigateToRegister()
                        }
                    )
                }
            }

            // Sello discreto de seguridad
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(top = 2.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = AuthAzure.copy(alpha = 0.85f),
                    modifier = Modifier.size(13.dp)
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Sesión protegida con cifrado TLS y JWT",
                    fontSize = 11.5.sp,
                    fontWeight = FontWeight.Medium,
                    color = AuthInkMuted
                )
            }
        }
    }
}

@Composable
fun RegisterScreen(
    onAuthenticated: () -> Unit,
    onBackToLogin: () -> Unit,
    viewModel: AuthViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = FinanzaTheme.colors
    val focusManager = LocalFocusManager.current

    LaunchedEffect(Unit) {
        viewModel.effects.collect { effect ->
            if (effect == AuthEffect.Authenticated) onAuthenticated()
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .imePadding()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
    ) {
        AuthMidnightHeroHeader(
            eyebrow = "NUEVA CUENTA",
            title = "Crear cuenta",
            subtitle = "Configura tu espacio financiero personal con Soles, Dólares o Euros.",
            onBack = onBackToLogin
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .offset(y = (-30).dp)
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            AuthBentoCard {
                Text(
                    text = "DATOS PERSONALES",
                    fontFamily = FinanzaDisplayFontFamily,
                    fontSize = 10.sp,
                    fontWeight = FontWeight.ExtraBold,
                    letterSpacing = 1.2.sp,
                    color = AuthAzure
                )
                Spacer(modifier = Modifier.height(14.dp))

                AuthInputField(
                    value = state.fullName,
                    onValueChange = viewModel::onFullNameChanged,
                    label = "Nombre completo",
                    placeholder = "Ej. Anthony Villalta",
                    leadingIcon = Icons.Rounded.Person,
                    errorText = state.fieldErrors["fullName"],
                    imeAction = ImeAction.Next,
                    onImeAction = { focusManager.moveFocus(FocusDirection.Down) }
                )

                Spacer(modifier = Modifier.height(14.dp))

                AuthInputField(
                    value = state.email,
                    onValueChange = viewModel::onEmailChanged,
                    label = "Correo electrónico",
                    placeholder = "usuario@correo.pe",
                    leadingIcon = Icons.Rounded.Email,
                    errorText = state.fieldErrors["email"],
                    keyboardType = KeyboardType.Email,
                    imeAction = ImeAction.Next,
                    onImeAction = { focusManager.moveFocus(FocusDirection.Down) }
                )

                Spacer(modifier = Modifier.height(14.dp))

                AuthInputField(
                    value = state.phone,
                    onValueChange = viewModel::onPhoneChanged,
                    label = "Teléfono (opcional)",
                    placeholder = "+51 999 000 000",
                    leadingIcon = Icons.Rounded.Phone,
                    keyboardType = KeyboardType.Phone,
                    imeAction = ImeAction.Next,
                    onImeAction = { focusManager.moveFocus(FocusDirection.Down) }
                )

                Spacer(modifier = Modifier.height(16.dp))

                Text(
                    text = "Moneda principal",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.SemiBold,
                    color = Color(0xFF1E325C)
                )
                Spacer(modifier = Modifier.height(8.dp))
                CurrencySegmentedSelector(
                    selectedCurrency = state.selectedCurrency,
                    onSelect = viewModel::onCurrencyChanged
                )

                Spacer(modifier = Modifier.height(16.dp))

                AuthPasswordInputField(
                    value = state.password,
                    onValueChange = viewModel::onPasswordChanged,
                    label = "Contraseña segura",
                    placeholder = "Crea una contraseña fuerte",
                    errorText = state.fieldErrors["password"],
                    imeAction = ImeAction.Done,
                    onImeAction = {
                        focusManager.clearFocus()
                        viewModel.register()
                    }
                )

                Spacer(modifier = Modifier.height(10.dp))
                PasswordRequirementPills(password = state.password)

                AnimatedVisibility(visible = !state.generalError.isNullOrBlank()) {
                    Column {
                        Spacer(modifier = Modifier.height(12.dp))
                        ErrorBanner(message = state.generalError.orEmpty())
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                AuthPrimaryPillButton(
                    text = "Crear mi cuenta",
                    onClick = {
                        focusManager.clearFocus()
                        viewModel.register()
                    },
                    loading = state.isLoading,
                    showTrailingArrow = true
                )
            }

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 8.dp),
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "¿Ya tienes una cuenta?",
                    style = MaterialTheme.typography.bodyMedium,
                    color = AuthInkMuted
                )
                Spacer(modifier = Modifier.width(6.dp))
                Text(
                    text = "Iniciar sesión",
                    style = MaterialTheme.typography.bodyMedium,
                    fontWeight = FontWeight.Bold,
                    color = AuthCobalt,
                    modifier = Modifier
                        .clip(RoundedCornerShape(8.dp))
                        .clickable { onBackToLogin() }
                        .padding(horizontal = 6.dp, vertical = 4.dp)
                )
            }
        }
    }
}

@Composable
fun ForgotPasswordScreen(
    onBack: () -> Unit,
    onCodeSent: (String) -> Unit,
    viewModel: AuthViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = FinanzaTheme.colors
    val focusManager = LocalFocusManager.current

    LaunchedEffect(Unit) {
        viewModel.effects.collect { effect ->
            if (effect is AuthEffect.ResetCodeSent) onCodeSent(effect.email)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .imePadding()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
    ) {
        AuthMidnightHeroHeader(
            eyebrow = "RECUPERACIÓN SEGURA",
            title = "Recuperar contraseña",
            subtitle = "Te enviaremos un código de verificación de 6 dígitos a tu correo.",
            onBack = onBack
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .offset(y = (-30).dp)
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            AuthBentoCard {
                Surface(
                    shape = RoundedCornerShape(16.dp),
                    color = AuthIceSurface,
                    border = BorderStroke(1.dp, AuthIceBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.MarkEmailRead,
                            contentDescription = null,
                            tint = AuthCobalt,
                            modifier = Modifier.size(20.dp)
                        )
                        Text(
                            text = "Revisa tu bandeja de entrada o correo no deseado tras solicitar el código.",
                            style = MaterialTheme.typography.bodySmall,
                            color = AuthInkTitle,
                            fontWeight = FontWeight.Medium,
                            modifier = Modifier.weight(1f)
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                AuthInputField(
                    value = state.email,
                    onValueChange = viewModel::onEmailChanged,
                    label = "Correo electrónico",
                    placeholder = "tu@correo.pe",
                    leadingIcon = Icons.Rounded.Email,
                    errorText = state.fieldErrors["email"],
                    keyboardType = KeyboardType.Email,
                    imeAction = ImeAction.Done,
                    onImeAction = {
                        focusManager.clearFocus()
                        viewModel.requestResetCode()
                    }
                )

                AnimatedVisibility(visible = !state.generalError.isNullOrBlank()) {
                    Column {
                        Spacer(modifier = Modifier.height(12.dp))
                        ErrorBanner(message = state.generalError.orEmpty())
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                AuthPrimaryPillButton(
                    text = "Enviar código de verificación",
                    onClick = {
                        focusManager.clearFocus()
                        viewModel.requestResetCode()
                    },
                    loading = state.isLoading,
                    showTrailingArrow = true
                )
            }
        }
    }
}

@Composable
fun ResetPasswordScreen(
    email: String,
    onBack: () -> Unit,
    onPasswordResetSuccess: () -> Unit,
    onShowMessage: suspend (String) -> Unit,
    viewModel: AuthViewModel = hiltViewModel()
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val colors = FinanzaTheme.colors
    val focusManager = LocalFocusManager.current

    LaunchedEffect(email) {
        viewModel.setResetEmail(email)
    }

    LaunchedEffect(Unit) {
        viewModel.effects.collect { effect ->
            when (effect) {
                is AuthEffect.ShowMessage -> onShowMessage(effect.message)
                AuthEffect.PasswordResetSuccess -> onPasswordResetSuccess()
                else -> Unit
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(colors.background)
            .imePadding()
            .verticalScroll(rememberScrollState())
            .navigationBarsPadding()
    ) {
        AuthMidnightHeroHeader(
            eyebrow = "NUEVA CLAVE",
            title = "Restablecer contraseña",
            subtitle = "Valida tu código de 6 dígitos para definir una nueva contraseña.",
            onBack = onBack
        )

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .offset(y = (-30).dp)
                .padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            AuthBentoCard {
                Surface(
                    shape = RoundedCornerShape(14.dp),
                    color = AuthIceSurface,
                    border = BorderStroke(1.dp, AuthIceBorder),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Row(
                        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Email,
                            contentDescription = null,
                            tint = AuthCobalt,
                            modifier = Modifier.size(16.dp)
                        )
                        Text(
                            text = email,
                            style = MaterialTheme.typography.labelLarge,
                            color = AuthInkTitle,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                Spacer(modifier = Modifier.height(18.dp))

                AuthInputField(
                    value = state.otpCode,
                    onValueChange = viewModel::onOtpCodeChanged,
                    label = "Código de 6 dígitos",
                    placeholder = "000000",
                    leadingIcon = Icons.Rounded.Key,
                    errorText = state.fieldErrors["code"],
                    keyboardType = KeyboardType.Number,
                    imeAction = if (state.isCodeVerified) ImeAction.Next else ImeAction.Done,
                    textStyle = TextStyle(
                        fontFamily = FinanzaDisplayFontFamily,
                        fontSize = 18.sp,
                        fontWeight = FontWeight.Bold,
                        letterSpacing = 4.sp,
                        color = AuthInkTitle
                    ),
                    onImeAction = {
                        if (state.isCodeVerified) {
                            focusManager.moveFocus(FocusDirection.Down)
                        } else {
                            focusManager.clearFocus()
                            viewModel.verifyOtpAndProceed()
                        }
                    }
                )

                if (!state.isCodeVerified) {
                    AnimatedVisibility(visible = !state.generalError.isNullOrBlank()) {
                        Column {
                            Spacer(modifier = Modifier.height(12.dp))
                            ErrorBanner(message = state.generalError.orEmpty())
                        }
                    }
                    Spacer(modifier = Modifier.height(20.dp))
                    AuthPrimaryPillButton(
                        text = "Validar código",
                        onClick = {
                            focusManager.clearFocus()
                            viewModel.verifyOtpAndProceed()
                        },
                        loading = state.isLoading,
                        showTrailingArrow = true
                    )
                } else {
                    Spacer(modifier = Modifier.height(12.dp))
                    Surface(
                        shape = RoundedCornerShape(14.dp),
                        color = AuthEmeraldBg,
                        border = BorderStroke(1.dp, AuthEmerald.copy(alpha = 0.28f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 9.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.CheckCircle,
                                contentDescription = null,
                                tint = AuthEmerald,
                                modifier = Modifier.size(16.dp)
                            )
                            Text(
                                text = "Código verificado correctamente",
                                style = MaterialTheme.typography.labelMedium,
                                color = AuthEmerald,
                                fontWeight = FontWeight.Bold
                            )
                        }
                    }

                    Spacer(modifier = Modifier.height(16.dp))

                    AuthPasswordInputField(
                        value = state.newPassword,
                        onValueChange = viewModel::onNewPasswordChanged,
                        label = "Nueva contraseña",
                        placeholder = "Crea tu nueva contraseña",
                        errorText = state.fieldErrors["newPassword"],
                        imeAction = ImeAction.Done,
                        onImeAction = {
                            focusManager.clearFocus()
                            viewModel.confirmResetPassword()
                        }
                    )

                    Spacer(modifier = Modifier.height(10.dp))
                    PasswordRequirementPills(password = state.newPassword)

                    AnimatedVisibility(visible = !state.generalError.isNullOrBlank()) {
                        Column {
                            Spacer(modifier = Modifier.height(12.dp))
                            ErrorBanner(message = state.generalError.orEmpty())
                        }
                    }

                    Spacer(modifier = Modifier.height(20.dp))
                    AuthPrimaryPillButton(
                        text = "Guardar nueva contraseña",
                        onClick = {
                            focusManager.clearFocus()
                            viewModel.confirmResetPassword()
                        },
                        loading = state.isLoading
                    )
                }
            }
        }
    }
}

@Composable
private fun AuthMidnightHeroSurface(
    bottomContentPadding: Dp,
    content: @Composable ColumnScope.() -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(bottomStart = 36.dp, bottomEnd = 36.dp))
            .background(
                Brush.linearGradient(
                    colors = listOf(
                        AuthMidnightDeep,
                        AuthMidnightNavy,
                        AuthCobalt,
                        AuthAzure
                    )
                )
            )
    ) {
        Canvas(modifier = Modifier.matchParentSize()) {
            drawCircle(
                brush = Brush.radialGradient(
                    colors = listOf(
                        AuthSkyGlow.copy(alpha = 0.36f),
                        AuthAzure.copy(alpha = 0.10f),
                        Color.Transparent
                    ),
                    center = Offset(size.width * 0.88f, size.height * 0.92f),
                    radius = size.width * 0.72f
                ),
                center = Offset(size.width * 0.88f, size.height * 0.92f),
                radius = size.width * 0.72f
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.07f),
                radius = size.width * 0.42f,
                center = Offset(size.width * 0.96f, size.height * 0.14f),
                style = Stroke(width = 1.dp.toPx())
            )
            drawCircle(
                color = Color.White.copy(alpha = 0.045f),
                radius = size.width * 0.60f,
                center = Offset(size.width * 0.96f, size.height * 0.14f),
                style = Stroke(width = 1.dp.toPx())
            )
        }

        Column(
            modifier = Modifier
                .fillMaxWidth()
                .statusBarsPadding()
                .padding(start = 24.dp, end = 24.dp, top = 16.dp, bottom = bottomContentPadding),
            content = content
        )
    }
}

@Composable
private fun AuthMidnightHeroHeader(
    eyebrow: String,
    title: String,
    subtitle: String,
    onBack: () -> Unit
) {
    AuthMidnightHeroSurface(bottomContentPadding = 52.dp) {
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
            Text(
                text = eyebrow,
                fontFamily = FinanzaDisplayFontFamily,
                fontSize = 10.sp,
                fontWeight = FontWeight.ExtraBold,
                letterSpacing = 1.3.sp,
                color = Color(0xFFBAE6FD)
            )
        }

        Spacer(modifier = Modifier.height(18.dp))

        Text(
            text = title,
            fontFamily = FinanzaDisplayFontFamily,
            fontSize = 26.sp,
            fontWeight = FontWeight.ExtraBold,
            color = Color.White,
            letterSpacing = (-0.6).sp
        )
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            text = subtitle,
            style = MaterialTheme.typography.bodyMedium,
            color = Color.White.copy(alpha = 0.80f),
            lineHeight = 20.sp
        )
    }
}

@Composable
private fun AuthBentoCard(
    content: @Composable ColumnScope.() -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .shadow(
                elevation = 16.dp,
                shape = RoundedCornerShape(28.dp),
                ambientColor = AuthMidnightNavy.copy(alpha = 0.12f),
                spotColor = AuthMidnightNavy.copy(alpha = 0.16f)
            ),
        shape = RoundedCornerShape(28.dp),
        color = Color.White,
        border = BorderStroke(1.dp, AuthCardBorder)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 22.dp, vertical = 24.dp),
            content = content
        )
    }
}

@Composable
private fun AuthInputField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    leadingIcon: ImageVector,
    errorText: String? = null,
    keyboardType: KeyboardType = KeyboardType.Text,
    imeAction: ImeAction = ImeAction.Next,
    textStyle: TextStyle = MaterialTheme.typography.bodyLarge.copy(
        color = AuthInkTitle,
        fontWeight = FontWeight.Medium
    ),
    onImeAction: (() -> Unit)? = null
) {
    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = Color(0xFF1E325C),
            modifier = Modifier.padding(start = 2.dp, bottom = 7.dp)
        )
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            placeholder = {
                Text(
                    text = placeholder,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFF8FA0BE)
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = leadingIcon,
                    contentDescription = null,
                    tint = if (errorText != null) AuthRoseText else AuthCobalt,
                    modifier = Modifier.size(20.dp)
                )
            },
            isError = errorText != null,
            singleLine = true,
            textStyle = textStyle,
            keyboardOptions = KeyboardOptions(keyboardType = keyboardType, imeAction = imeAction),
            keyboardActions = KeyboardActions(
                onDone = { onImeAction?.invoke() },
                onNext = { onImeAction?.invoke() }
            ),
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = Color.White,
                unfocusedContainerColor = AuthFieldBg,
                errorContainerColor = AuthRoseBg.copy(alpha = 0.45f),
                focusedBorderColor = AuthCobalt,
                unfocusedBorderColor = AuthFieldBorder,
                errorBorderColor = Color(0xFFE11D48),
                cursorColor = AuthCobalt,
                focusedTextColor = AuthInkTitle,
                unfocusedTextColor = AuthInkTitle
            ),
            modifier = Modifier.fillMaxWidth()
        )
        if (!errorText.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(5.dp))
            Text(
                text = errorText,
                style = MaterialTheme.typography.labelSmall,
                color = AuthRoseText,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(start = 4.dp)
            )
        }
    }
}

@Composable
private fun AuthPasswordInputField(
    value: String,
    onValueChange: (String) -> Unit,
    label: String,
    placeholder: String,
    errorText: String? = null,
    imeAction: ImeAction = ImeAction.Done,
    onImeAction: (() -> Unit)? = null
) {
    var visible by remember { mutableStateOf(false) }

    Column(modifier = Modifier.fillMaxWidth()) {
        Text(
            text = label,
            style = MaterialTheme.typography.labelMedium,
            fontWeight = FontWeight.SemiBold,
            color = Color(0xFF1E325C),
            modifier = Modifier.padding(start = 2.dp, bottom = 7.dp)
        )
        OutlinedTextField(
            value = value,
            onValueChange = onValueChange,
            placeholder = {
                Text(
                    text = placeholder,
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color(0xFF8FA0BE)
                )
            },
            leadingIcon = {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = null,
                    tint = if (errorText != null) AuthRoseText else AuthCobalt,
                    modifier = Modifier.size(20.dp)
                )
            },
            trailingIcon = {
                IconButton(onClick = { visible = !visible }) {
                    Icon(
                        imageVector = if (visible) Icons.Rounded.VisibilityOff else Icons.Rounded.Visibility,
                        contentDescription = if (visible) "Ocultar contraseña" else "Mostrar contraseña",
                        tint = AuthInkMuted,
                        modifier = Modifier.size(20.dp)
                    )
                }
            },
            visualTransformation = if (visible) VisualTransformation.None else PasswordVisualTransformation(),
            isError = errorText != null,
            singleLine = true,
            textStyle = MaterialTheme.typography.bodyLarge.copy(
                color = AuthInkTitle,
                fontWeight = FontWeight.Medium
            ),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = imeAction),
            keyboardActions = KeyboardActions(
                onDone = { onImeAction?.invoke() },
                onNext = { onImeAction?.invoke() }
            ),
            shape = RoundedCornerShape(16.dp),
            colors = OutlinedTextFieldDefaults.colors(
                focusedContainerColor = Color.White,
                unfocusedContainerColor = AuthFieldBg,
                errorContainerColor = AuthRoseBg.copy(alpha = 0.45f),
                focusedBorderColor = AuthCobalt,
                unfocusedBorderColor = AuthFieldBorder,
                errorBorderColor = Color(0xFFE11D48),
                cursorColor = AuthCobalt,
                focusedTextColor = AuthInkTitle,
                unfocusedTextColor = AuthInkTitle
            ),
            modifier = Modifier.fillMaxWidth()
        )
        if (!errorText.isNullOrBlank()) {
            Spacer(modifier = Modifier.height(5.dp))
            Text(
                text = errorText,
                style = MaterialTheme.typography.labelSmall,
                color = AuthRoseText,
                fontWeight = FontWeight.Medium,
                modifier = Modifier.padding(start = 4.dp)
            )
        }
    }
}

@Composable
private fun AuthPrimaryPillButton(
    text: String,
    onClick: () -> Unit,
    loading: Boolean = false,
    showTrailingArrow: Boolean = false
) {
    val haptic = LocalHapticFeedback.current
    val enabled = !loading

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .height(54.dp)
            .shadow(
                elevation = if (enabled) 12.dp else 2.dp,
                shape = RoundedCornerShape(50),
                ambientColor = AuthCobalt.copy(alpha = 0.30f),
                spotColor = AuthCobalt.copy(alpha = 0.36f)
            )
            .clip(RoundedCornerShape(50))
            .background(
                Brush.horizontalGradient(
                    colors = if (enabled) {
                        listOf(AuthMidnightDeep, AuthCobalt, AuthAzure)
                    } else {
                        listOf(
                            AuthMidnightDeep.copy(alpha = 0.65f),
                            AuthCobalt.copy(alpha = 0.65f),
                            AuthAzure.copy(alpha = 0.65f)
                        )
                    }
                )
            )
            .border(
                width = 1.dp,
                color = Color.White.copy(alpha = 0.18f),
                shape = RoundedCornerShape(50)
            )
            .clickable(enabled = enabled) {
                haptic.performHapticFeedback(HapticFeedbackType.TextHandleMove)
                onClick()
            },
        contentAlignment = Alignment.Center
    ) {
        if (loading) {
            CircularProgressIndicator(
                modifier = Modifier.size(22.dp),
                color = Color.White,
                strokeWidth = 2.4.dp
            )
        } else {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.Center
            ) {
                Text(
                    text = text,
                    fontFamily = FinanzaDisplayFontFamily,
                    fontSize = 15.sp,
                    fontWeight = FontWeight.Bold,
                    color = Color.White
                )
                if (showTrailingArrow) {
                    Spacer(modifier = Modifier.width(8.dp))
                    Icon(
                        imageVector = Icons.AutoMirrored.Rounded.ArrowForward,
                        contentDescription = null,
                        tint = Color(0xFFBAE6FD),
                        modifier = Modifier.size(18.dp)
                    )
                }
            }
        }
    }
}

@Composable
private fun AuthSecondaryPillButton(
    text: String,
    leadingIcon: ImageVector,
    onClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .height(50.dp)
            .clip(RoundedCornerShape(50))
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(50),
        color = AuthIceSurface,
        border = BorderStroke(1.dp, AuthIceBorder)
    ) {
        Row(
            modifier = Modifier.fillMaxSize(),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Icon(
                imageVector = leadingIcon,
                contentDescription = null,
                tint = AuthCobalt,
                modifier = Modifier.size(18.dp)
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = text,
                fontFamily = FinanzaDisplayFontFamily,
                fontSize = 14.sp,
                fontWeight = FontWeight.Bold,
                color = AuthMidnightNavy
            )
        }
    }
}

@Composable
private fun CurrencySegmentedSelector(
    selectedCurrency: String,
    onSelect: (String) -> Unit
) {
    val options = listOf(
        Triple("PEN", "S/", "Soles"),
        Triple("USD", "$", "Dólares"),
        Triple("EUR", "€", "Euros")
    )
    Surface(
        shape = RoundedCornerShape(18.dp),
        color = AuthFieldBg,
        border = BorderStroke(1.dp, AuthFieldBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(4.dp),
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            options.forEach { (code, symbol, name) ->
                val selected = selectedCurrency == code
                val bgColor by animateColorAsState(
                    targetValue = if (selected) AuthCobalt else Color.Transparent,
                    animationSpec = tween(220),
                    label = "currencyBg"
                )
                val textColor by animateColorAsState(
                    targetValue = if (selected) Color.White else AuthInkMuted,
                    animationSpec = tween(220),
                    label = "currencyText"
                )
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .clip(RoundedCornerShape(14.dp))
                        .background(bgColor)
                        .clickable { onSelect(code) }
                        .padding(vertical = 10.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "$symbol $name",
                        style = MaterialTheme.typography.labelMedium,
                        fontWeight = if (selected) FontWeight.Bold else FontWeight.SemiBold,
                        color = textColor,
                        maxLines = 1
                    )
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun PasswordRequirementPills(password: String) {
    val rules = listOf(
        "8+ caracteres" to (password.length >= 8),
        "Mayúscula" to password.any { it.isUpperCase() },
        "Minúscula" to password.any { it.isLowerCase() },
        "Número" to password.any { it.isDigit() }
    )
    FlowRow(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        rules.forEach { (label, met) ->
            val bg by animateColorAsState(
                targetValue = if (met) AuthEmeraldBg else AuthFieldBg,
                animationSpec = tween(200),
                label = "ruleBg"
            )
            val border by animateColorAsState(
                targetValue = if (met) AuthEmerald.copy(alpha = 0.30f) else AuthFieldBorder,
                animationSpec = tween(200),
                label = "ruleBorder"
            )
            val textColor by animateColorAsState(
                targetValue = if (met) AuthEmerald else AuthInkMuted,
                animationSpec = tween(200),
                label = "ruleText"
            )
            Surface(
                shape = RoundedCornerShape(50),
                color = bg,
                border = BorderStroke(1.dp, border)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 9.dp, vertical = 4.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    if (met) {
                        Icon(
                            imageVector = Icons.Rounded.CheckCircle,
                            contentDescription = null,
                            tint = AuthEmerald,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                    Text(
                        text = label,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = textColor
                    )
                }
            }
        }
    }
}

@Composable
private fun ErrorBanner(message: String) {
    Surface(
        shape = RoundedCornerShape(16.dp),
        color = AuthRoseBg,
        border = BorderStroke(1.dp, AuthRoseBorder),
        modifier = Modifier.fillMaxWidth()
    ) {
        Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Icon(
                imageVector = Icons.Rounded.ErrorOutline,
                contentDescription = null,
                tint = Color(0xFFE11D48),
                modifier = Modifier.size(18.dp)
            )
            Text(
                text = message,
                style = MaterialTheme.typography.bodySmall,
                color = AuthRoseText,
                fontWeight = FontWeight.SemiBold,
                modifier = Modifier.weight(1f)
            )
        }
    }
}
