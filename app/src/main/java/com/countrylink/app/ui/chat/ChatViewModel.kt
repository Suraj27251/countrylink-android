package com.countrylink.app.ui.chat

import android.net.Uri
import androidx.lifecycle.SavedStateHandle
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.countrylink.app.core.common.ApiResult
import com.countrylink.app.core.common.AppError
import com.countrylink.app.core.common.userMessage
import com.countrylink.app.core.realtime.RealtimeEvent
import com.countrylink.app.data.model.Message
import com.countrylink.app.data.repository.ChatRepository
import com.countrylink.app.data.repository.MediaRepository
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
class ChatViewModel @Inject constructor(
    savedStateHandle: SavedStateHandle,
    private val repository: ChatRepository,
    private val mediaRepository: MediaRepository
) : ViewModel() {

    val conversationId: Long = checkNotNull(savedStateHandle["conversationId"])
    val customerName: String = savedStateHandle.get<String>("name").orEmpty()
    val phone: String = savedStateHandle.get<String>("phone").orEmpty()

    data class State(
        val messages: List<Message> = emptyList(),
        val draft: String = "",
        val loading: Boolean = false,
        val sending: Boolean = false,
        val uploading: Boolean = false,
        val error: String? = null,
        val aiEnabled: Boolean? = null,
        val humanTakeover: Boolean? = null,
        val toggling: Boolean = false,
        val connected: Boolean = false
    )

    private val _state = MutableStateFlow(State())
    val state: StateFlow<State> = _state.asStateFlow()

    private val _sessionExpired = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val sessionExpired: SharedFlow<Unit> = _sessionExpired.asSharedFlow()

    init {
        viewModelScope.launch {
            repository.observeCachedMessages(conversationId).collect { messages ->
                _state.update { it.copy(messages = messages) }
            }
        }
        viewModelScope.launch {
            repository.connected.collect { connected ->
                _state.update { it.copy(connected = connected) }
            }
        }
        viewModelScope.launch {
            repository.realtimeEvents.collect { event ->
                val matches = when (event) {
                    is RealtimeEvent.MessageNew -> event.conversationId == null || event.conversationId == conversationId
                    is RealtimeEvent.MessageStatus -> event.conversationId == null || event.conversationId == conversationId
                    is RealtimeEvent.ConversationUpdated -> event.conversationId == conversationId
                    is RealtimeEvent.ConversationRead -> event.conversationId == conversationId
                    else -> false
                }
                if (matches) {
                    refreshMessages()
                    loadConversationMeta()
                }
            }
        }
        repository.joinConversation(conversationId)
        refreshMessages()
        markRead()
        loadConversationMeta()
    }

    fun onDraftChange(value: String) = _state.update { it.copy(draft = value) }

    fun refreshMessages() {
        viewModelScope.launch {
            _state.update { it.copy(loading = true) }
            when (val result = repository.syncMessages(conversationId)) {
                is ApiResult.Success -> _state.update { it.copy(loading = false, error = null) }
                is ApiResult.Error -> {
                    handleError(result.throwable)
                    _state.update { it.copy(loading = false) }
                }
            }
        }
    }

    fun send() {
        val text = _state.value.draft.trim()
        if (text.isEmpty() || _state.value.sending) return
        viewModelScope.launch {
            _state.update { it.copy(sending = true, error = null) }
            when (val result = repository.sendText(conversationId, text)) {
                is ApiResult.Success -> {
                    _state.update { it.copy(sending = false, draft = "") }
                    refreshMessages()
                    loadConversationMeta()
                }
                is ApiResult.Error -> {
                    handleError(result.throwable)
                    _state.update { it.copy(sending = false) }
                }
            }
        }
    }

    fun setAiEnabled(enabled: Boolean) {
        if (_state.value.toggling) return
        val requestedTakeover = !enabled
        viewModelScope.launch {
            _state.update { it.copy(toggling = true, error = null) }
            when (val result = repository.toggleAi(conversationId, humanTakeover = requestedTakeover)) {
                is ApiResult.Success -> {
                    val applied = result.data
                    _state.update {
                        it.copy(toggling = false, humanTakeover = applied, aiEnabled = !applied)
                    }
                    if (applied == requestedTakeover) {
                        // Re-read the conversation so the switch shows the stored value.
                        loadConversationMeta()
                    } else {
                        _state.update {
                            it.copy(error = "The server did not change the AI setting for this conversation.")
                        }
                        loadConversationMeta()
                    }
                }
                is ApiResult.Error -> {
                    _state.update { it.copy(toggling = false) }
                    handleError(result.throwable)
                }
            }
        }
    }

    fun onAttachment(uri: Uri) {
        if (_state.value.uploading || _state.value.sending) return
        viewModelScope.launch {
            _state.update { it.copy(uploading = true, error = null) }
            when (val uploaded = mediaRepository.upload(uri)) {
                is ApiResult.Success -> {
                    val whatsappMediaId = uploaded.data.whatsappMediaId
                    if (whatsappMediaId.isNullOrBlank()) {
                        _state.update {
                            it.copy(
                                uploading = false,
                                error = "The server did not return a WhatsApp media ID. Please try again."
                            )
                        }
                        return@launch
                    }
                    val type = mimeToType(uploaded.data.mimeType)
                    when (val sent = repository.sendMedia(
                        conversationId,
                        whatsappMediaId,
                        uploaded.data.mediaUrl,
                        type
                    )) {
                        is ApiResult.Success -> {
                            _state.update { it.copy(uploading = false) }
                            refreshMessages()
                        }
                        is ApiResult.Error -> {
                            handleError(sent.throwable)
                            _state.update { it.copy(uploading = false) }
                        }
                    }
                }
                is ApiResult.Error -> {
                    handleError(uploaded.throwable)
                    _state.update { it.copy(uploading = false) }
                }
            }
        }
    }

    private fun markRead() {
        viewModelScope.launch {
            val result = repository.markRead(conversationId)
            if (result is ApiResult.Error && result.throwable is AppError.Unauthorized) {
                _sessionExpired.tryEmit(Unit)
            }
        }
    }

    private fun loadConversationMeta() {
        viewModelScope.launch {
            when (val result = repository.loadConversation(conversationId)) {
                is ApiResult.Success -> _state.update {
                    it.copy(aiEnabled = result.data.aiEnabled, humanTakeover = result.data.humanTakeover)
                }
                is ApiResult.Error -> handleError(result.throwable)
            }
        }
    }

    private fun handleError(throwable: Throwable) {
        if (throwable is AppError.Unauthorized) {
            _sessionExpired.tryEmit(Unit)
        } else {
            _state.update { it.copy(error = throwable.userMessage()) }
        }
    }

    private fun mimeToType(mimeType: String?): String = when {
        mimeType == null -> "document"
        mimeType.startsWith("image/") -> "image"
        mimeType.startsWith("video/") -> "video"
        mimeType.startsWith("audio/") -> "audio"
        else -> "document"
    }

    override fun onCleared() {
        repository.leaveConversation(conversationId)
        super.onCleared()
    }
}
