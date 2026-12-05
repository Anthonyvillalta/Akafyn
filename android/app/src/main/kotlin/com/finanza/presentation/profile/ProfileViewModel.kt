package com.finanza.presentation.profile

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.finanza.core.common.AppResult
import com.finanza.core.common.FinancialEventsBus
import com.finanza.core.common.UiState
import com.finanza.core.datastore.AppThemeMode
import com.finanza.core.datastore.UserPreferencesDataStore
import com.finanza.domain.model.Category
import com.finanza.domain.model.UserProfile
import com.finanza.domain.model.UserSessionDevice
import com.finanza.domain.usecase.auth.LogoutUseCase
import com.finanza.domain.usecase.financial.ManageCategoriesAndCatalogsUseCase
import com.finanza.domain.usecase.financial.ManageProfileUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

data class ProfileUiState(
    val profileState: UiState<UserProfile> = UiState.Loading,
    val sessions: List<UserSessionDevice> = emptyList(),
    val categories: List<Category> = emptyList(),
    val themeMode: AppThemeMode = AppThemeMode.LIGHT,
    val biometricLockEnabled: Boolean = false,
    val privacyScreenEnabled: Boolean = false,
    val isSubmitting: Boolean = false
)

sealed interface ProfileEffect {
    data class ShowMessage(val message: String) : ProfileEffect
}

@HiltViewModel
class ProfileViewModel @Inject constructor(
    private val manageProfileUseCase: ManageProfileUseCase,
    private val manageCategoriesUseCase: ManageCategoriesAndCatalogsUseCase,
    private val logoutUseCase: LogoutUseCase,
    private val preferencesDataStore: UserPreferencesDataStore,
    private val eventsBus: FinancialEventsBus
) : ViewModel() {

    private val _uiState = MutableStateFlow(ProfileUiState())
    val uiState: StateFlow<ProfileUiState> = _uiState.asStateFlow()

    private val _effects = MutableSharedFlow<ProfileEffect>()
    val effects: SharedFlow<ProfileEffect> = _effects.asSharedFlow()

    init {
        viewModelScope.launch {
            preferencesDataStore.preferences.collect { prefs ->
                _uiState.update {
                    it.copy(
                        themeMode = prefs.themeMode,
                        biometricLockEnabled = prefs.biometricLockEnabled,
                        privacyScreenEnabled = prefs.privacyScreenEnabled
                    )
                }
            }
        }
        loadAll()
    }

    fun loadAll() {
        viewModelScope.launch {
            if (_uiState.value.profileState !is UiState.Success) {
                _uiState.update { it.copy(profileState = UiState.Loading) }
            }
            val profileRes = manageProfileUseCase.getProfile()
            val sessionsRes = manageProfileUseCase.getSessions()
            val categoriesRes = manageCategoriesUseCase.categories(flowType = null)

            _uiState.update { current ->
                current.copy(
                    profileState = when (profileRes) {
                        is AppResult.Success -> UiState.Success(profileRes.data)
                        is AppResult.Error -> UiState.Error(profileRes.message)
                    },
                    sessions = (sessionsRes as? AppResult.Success)?.data ?: current.sessions,
                    categories = (categoriesRes as? AppResult.Success)?.data ?: current.categories
                )
            }
        }
    }

    fun setBiometricLockEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesDataStore.setBiometricLockEnabled(enabled)
            _effects.emit(
                ProfileEffect.ShowMessage(
                    if (enabled) "Bloqueo biométrico activado" else "Bloqueo biométrico desactivado"
                )
            )
        }
    }

    fun setPrivacyScreenEnabled(enabled: Boolean) {
        viewModelScope.launch {
            preferencesDataStore.setPrivacyScreenEnabled(enabled)
            _effects.emit(
                ProfileEffect.ShowMessage(
                    if (enabled) "Privacidad en multitarea activada" else "Privacidad en multitarea desactivada"
                )
            )
        }
    }

    fun toggleTheme() {
        viewModelScope.launch {
            val currentTheme = preferencesDataStore.preferences.first().themeMode
            val next = if (currentTheme == AppThemeMode.DARK) AppThemeMode.LIGHT else AppThemeMode.DARK
            preferencesDataStore.setThemeMode(next)
            val profile = (_uiState.value.profileState as? UiState.Success)?.data
            if (profile != null) {
                when (val res = manageProfileUseCase.updateProfile(
                    fullName = profile.fullName,
                    phone = profile.phone,
                    defaultCurrency = profile.defaultCurrency,
                    themePreference = next
                )) {
                    is AppResult.Success -> _uiState.update { it.copy(profileState = UiState.Success(res.data)) }
                    is AppResult.Error -> Unit
                }
            }
        }
    }

    fun updateProfile(
        fullName: String,
        phone: String?,
        defaultCurrency: String,
        themePreference: AppThemeMode,
        onSuccess: () -> Unit
    ) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true) }
            when (val res = manageProfileUseCase.updateProfile(fullName, phone, defaultCurrency, themePreference)) {
                is AppResult.Success -> {
                    _uiState.update { it.copy(isSubmitting = false, profileState = UiState.Success(res.data)) }
                    eventsBus.notifyDataChanged()
                    _effects.emit(ProfileEffect.ShowMessage("Perfil actualizado"))
                    onSuccess()
                }
                is AppResult.Error -> {
                    _uiState.update { it.copy(isSubmitting = false) }
                    _effects.emit(ProfileEffect.ShowMessage(res.message))
                }
            }
        }
    }

    fun changePassword(
        currentPassword: String,
        newPassword: String,
        confirmPassword: String,
        onSuccess: () -> Unit
    ) {
        if (newPassword != confirmPassword) {
            viewModelScope.launch { _effects.emit(ProfileEffect.ShowMessage("Las contraseñas no coinciden")) }
            return
        }
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true) }
            when (val res = manageProfileUseCase.changePassword(currentPassword, newPassword)) {
                is AppResult.Success -> {
                    _uiState.update { it.copy(isSubmitting = false) }
                    _effects.emit(ProfileEffect.ShowMessage("Contraseña actualizada. Inicia sesión nuevamente."))
                    onSuccess()
                }
                is AppResult.Error -> {
                    _uiState.update { it.copy(isSubmitting = false) }
                    _effects.emit(ProfileEffect.ShowMessage(res.message))
                }
            }
        }
    }

    fun revokeSession(deviceId: Long) {
        viewModelScope.launch {
            when (val res = manageProfileUseCase.revokeSession(deviceId)) {
                is AppResult.Success -> {
                    _effects.emit(ProfileEffect.ShowMessage("Sesión revocada"))
                    loadAll()
                }
                is AppResult.Error -> _effects.emit(ProfileEffect.ShowMessage(res.message))
            }
        }
    }

    fun createCategory(name: String, flowType: String, colorHex: String, onSuccess: () -> Unit) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true) }
            when (val res = manageCategoriesUseCase.createCategory(name, flowType, colorHex)) {
                is AppResult.Success -> {
                    _uiState.update { it.copy(isSubmitting = false) }
                    _effects.emit(ProfileEffect.ShowMessage("Categoría '${res.data.name}' creada"))
                    onSuccess()
                    loadAll()
                }
                is AppResult.Error -> {
                    _uiState.update { it.copy(isSubmitting = false) }
                    _effects.emit(ProfileEffect.ShowMessage(res.message))
                }
            }
        }
    }

    fun deleteCategory(category: Category) {
        if (category.isSystem) return
        viewModelScope.launch {
            when (val res = manageCategoriesUseCase.deleteCategory(category.id)) {
                is AppResult.Success -> {
                    _effects.emit(ProfileEffect.ShowMessage("Categoría eliminada"))
                    loadAll()
                }
                is AppResult.Error -> _effects.emit(ProfileEffect.ShowMessage(res.message))
            }
        }
    }

    fun logout(allDevices: Boolean) {
        viewModelScope.launch {
            _uiState.update { it.copy(isSubmitting = true) }
            logoutUseCase(allDevices = allDevices)
            _uiState.update { it.copy(isSubmitting = false) }
        }
    }
}
