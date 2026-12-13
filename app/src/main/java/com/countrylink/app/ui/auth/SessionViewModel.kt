package com.countrylink.app.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.countrylink.app.data.model.User
import com.countrylink.app.data.repository.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class SessionViewModel @Inject constructor(
    private val authRepository: AuthRepository
) : ViewModel() {

    sealed interface State {
        data object Loading : State
        data class LoggedIn(val user: User) : State
        data object LoggedOut : State
    }

    private val _state = MutableStateFlow<State>(State.Loading)
    val state: StateFlow<State> = _state.asStateFlow()

    init {
        viewModelScope.launch {
            val user = authRepository.restoreSession()
            _state.value = if (user != null) State.LoggedIn(user) else State.LoggedOut
        }
    }

    fun onLoggedIn(user: User) {
        _state.value = State.LoggedIn(user)
    }

    fun logout() {
        viewModelScope.launch {
            authRepository.logout()
            _state.value = State.LoggedOut
        }
    }

    fun onSessionExpired() {
        _state.value = State.LoggedOut
    }
}
