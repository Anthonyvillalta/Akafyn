package com.finanza.presentation.splash

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.finanza.core.datastore.UserPreferencesDataStore
import com.finanza.core.security.SessionManager
import com.finanza.presentation.navigation.FinanzaRoutes
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SplashViewModel @Inject constructor(
    private val preferencesDataStore: UserPreferencesDataStore,
    private val sessionManager: SessionManager
) : ViewModel() {

    private val _destination = MutableSharedFlow<String>(replay = 1)
    val destination: SharedFlow<String> = _destination.asSharedFlow()

    init {
        resolveInitialDestination()
    }

    private fun resolveInitialDestination() {
        viewModelScope.launch {
            delay(1150)
            val prefs = preferencesDataStore.preferences.first()
            val session = sessionManager.currentSession()
            val route = when {
                !prefs.onboardingCompleted -> FinanzaRoutes.ONBOARDING
                session.isAuthenticated -> FinanzaRoutes.DASHBOARD
                else -> FinanzaRoutes.LOGIN
            }
            _destination.emit(route)
        }
    }
}
