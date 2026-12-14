package com.countrylink.app.ui.conversations

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.countrylink.app.core.common.ApiResult
import com.countrylink.app.core.common.AppError
import com.countrylink.app.core.common.userMessage
import com.countrylink.app.core.realtime.RealtimeEvent
import com.countrylink.app.data.model.Conversation
import com.countrylink.app.data.repository.ChatRepository
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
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
class ConversationListViewModel @Inject constructor(
    private val repository: ChatRepository
) : ViewModel() {

    enum class Filter(val apiValue: String, val label: String) {
        ALL("all", "All"),
        UNREAD("unread", "Unread"),
        NEEDS_HUMAN("needs_human", "Needs human")
    }

    data class State(
        val items: List<Conversation> = emptyList(),
        val query: String = "",
        val filter: Filter = Filter.ALL,
        val loading: Boolean = false,
        val error: String? = null,
        val page: Int = 1,
        val pages: Int = 1,
        val usingCache: Boolean = false
    )

    private val _state = MutableStateFlow(State())
    val state: StateFlow<State> = _state.asStateFlow()

    private val _sessionExpired = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val sessionExpired: SharedFlow<Unit> = _sessionExpired.asSharedFlow()

    private var searchJob: Job? = null
    private var refreshJob: Job? = null
    private var inFlight = false
    private var skipFirstResume = true

    init {
        viewModelScope.launch {
            repository.observeCachedConversations().collect { cached ->
                if (_state.value.items.isEmpty() && cached.isNotEmpty()) {
                    _state.update { it.copy(items = cached, usingCache = true) }
                }
            }
        }
        viewModelScope.launch {
            repository.realtimeEvents.collect { event ->
                when (event) {
                    is RealtimeEvent.MessageNew,
                    is RealtimeEvent.ConversationUpdated,
                    is RealtimeEvent.ConversationRead -> scheduleRefresh()
                    else -> Unit
                }
            }
        }
        load(reset = true)
    }

    fun onQueryChange(value: String) {
        _state.update { it.copy(query = value) }
        searchJob?.cancel()
        searchJob = viewModelScope.launch {
            delay(350)
            load(reset = true)
        }
    }

    fun onFilterChange(filter: Filter) {
        if (_state.value.filter == filter) return
        _state.update { it.copy(filter = filter) }
        load(reset = true)
    }

    fun refresh() = load(reset = true)

    /**
     * Called when the list screen is shown again, for example after leaving a chat where a
     * message was sent. It reloads so the inbox shows the new last message and order.
     */
    fun onScreenResumed() {
        if (skipFirstResume) {
            skipFirstResume = false
            return
        }
        load(reset = true)
    }

    fun loadMore() {
        val snapshot = _state.value
        if (snapshot.loading || snapshot.page >= snapshot.pages) return
        load(reset = false)
    }

    private fun scheduleRefresh() {
        refreshJob?.cancel()
        refreshJob = viewModelScope.launch {
            delay(600)
            load(reset = true)
        }
    }

    private fun load(reset: Boolean) {
        if (inFlight) return
        inFlight = true
        viewModelScope.launch {
            val snapshot = _state.value
            val page = if (reset) 1 else snapshot.page + 1
            _state.update { it.copy(loading = true, error = null) }
            when (val result = repository.loadConversations(page = page, search = snapshot.query, filter = snapshot.filter.apiValue)) {
                is ApiResult.Success -> _state.update { current ->
                    val items = if (reset) result.data.items else (current.items + result.data.items).distinctBy { it.id }
                    current.copy(
                        loading = false,
                        items = items,
                        page = result.data.page,
                        pages = result.data.pages,
                        error = null,
                        usingCache = false
                    )
                }
                is ApiResult.Error -> {
                    val unauthorized = result.throwable is AppError.Unauthorized
                    _state.update {
                        it.copy(loading = false, error = if (unauthorized) null else result.throwable.userMessage())
                    }
                    if (unauthorized) _sessionExpired.tryEmit(Unit)
                }
            }
            inFlight = false
        }
    }
}
