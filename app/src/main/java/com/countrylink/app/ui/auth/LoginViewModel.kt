package com.countrylink.app.ui.auth

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.countrylink.app.core.common.ApiResult
import com.countrylink.app.core.common.userMessage
import com.countrylink.app.data.model.User
import com.countrylink.app.data.repository.AuthRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asSharedFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import javax.inject.Inject

@HiltViewModel
class LoginViewModel @Inject constructor(
    private val authRepository: AuthRepository
) : ViewModel() {

    data class State(
        val identifier: String = "",
        val password: String = "",
        val remember: Boolean = true,
        val loading: Boolean = false,
        val error: String? = null
    )

    private val _state = MutableStateFlow(State())
    val state: StateFlow<State> = _state.asStateFlow()

    private val _loggedIn = MutableSharedFlow<User>(extraBufferCapacity = 1)
    val loggedIn: SharedFlow<User> = _loggedIn.asSharedFlow()

    fun onIdentifierChange(value: String) = _state.update { it.copy(identifier = value, error = null) }

    fun onPasswordChange(value: String) = _state.update { it.copy(password = value, error = null) }

    fun onRememberChange(value: Boolean) = _state.update { it.copy(remember = value) }

    fun submit() {
        val current = _state.value
        if (current.loading) return
        if (current.identifier.isBlank() || current.password.isBlank()) {
            _state.update { it.copy(error = "Enter your email/mobile and password.") }
            return
        }
        viewModelScope.launch {
            _state.update { it.copy(loading = true, error = null) }
            when (val result = authRepository.login(current.identifier, current.password, current.remember)) {
                is ApiResult.Success -> {
                    _state.update { it.copy(loading = false) }
                    _loggedIn.emit(result.data)
                }
                is ApiResult.Error -> _state.update {
                    it.copy(loading = false, error = result.throwable.userMessage())
                }
            }
        }
    }
}
