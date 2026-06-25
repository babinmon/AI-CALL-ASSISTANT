package com.example.aicontactassistant.presentation

import android.content.Intent
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.aicontactassistant.data.models.Contact
import com.example.aicontactassistant.domain.services.ActionResult
import com.example.aicontactassistant.domain.services.ConversationManager
import com.example.aicontactassistant.domain.services.ConversationState
import com.example.aicontactassistant.domain.services.VoiceManager
import com.example.aicontactassistant.domain.services.VoiceState
import com.example.aicontactassistant.domain.usecase.GetContactsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.launchIn
import kotlinx.coroutines.flow.onEach
import kotlinx.coroutines.launch
import javax.inject.Inject

data class MainUiState(
    val isLoading: Boolean = false,
    val contacts: List<Contact> = emptyList(),
    val permissionsGranted: Boolean = false,
    val errorMessage: String? = null
)

@HiltViewModel
class MainViewModel @Inject constructor(
    private val conversationManager: ConversationManager,
    private val voiceManager: VoiceManager,
    private val getContactsUseCase: GetContactsUseCase
) : ViewModel() {

    val conversationState: StateFlow<ConversationState> = conversationManager.state
    val voiceState: StateFlow<VoiceState>               = voiceManager.voiceState
    val actionResult: StateFlow<ActionResult>           = conversationManager.actionResult

    private val _uiState = MutableStateFlow(MainUiState())
    val uiState: StateFlow<MainUiState> = _uiState

    init {
        // Safe init — VoiceManager guards against unavailable recognizer internally
        try { 
            voiceManager.init() 
        } catch (e: Exception) {
            Log.e("MainViewModel", "VoiceManager init failed", e)
        }
        observeVoiceResults()
    }

    fun onPermissionsGranted() {
        if (_uiState.value.permissionsGranted && _uiState.value.contacts.isNotEmpty()) {
            // Already initialized and has contacts, just start listening if needed
            if (voiceState.value == VoiceState.Idle) {
                startListening()
            }
            return
        }

        _uiState.value = _uiState.value.copy(permissionsGranted = true)
        loadContacts()
        
        // Start listening automatically for a hands-free experience
        // Use a delay to ensure the system and UI are fully ready
        viewModelScope.launch {
            kotlinx.coroutines.delay(1000)
            if (voiceState.value == VoiceState.Idle) {
                startListening()
            }
        }
    }

    fun loadContacts() {
        viewModelScope.launch {
            _uiState.value = _uiState.value.copy(isLoading = true)
            try {
                val contacts = getContactsUseCase(forceRefresh = false)
                _uiState.value = _uiState.value.copy(contacts = contacts, isLoading = false, errorMessage = null)
            } catch (e: Exception) {
                _uiState.value = _uiState.value.copy(
                    isLoading    = false,
                    errorMessage = "Could not load contacts: ${e.message}"
                )
            }
        }
    }

    fun processTextInput(input: String) {
        if (input.isBlank()) return
        viewModelScope.launch {
            try {
                conversationManager.processInput(input)
            } catch (e: Exception) {
                Log.e("MainViewModel", "Error processing input: $input", e)
                _uiState.value = _uiState.value.copy(
                    errorMessage = "Failed to process command. Please try again."
                )
            }
        }
    }

    fun toggleListening() {
        if (voiceState.value == VoiceState.Listening) {
            stopListening()
        } else {
            startListening()
        }
    }

    fun startListening() {
        val isConfirmation = conversationState.value.type == com.example.aicontactassistant.domain.services.ConversationStateType.WAITING_FOR_CONFIRMATION
        try { voiceManager.startListening(isLongTimeout = isConfirmation) } catch (_: Exception) {}
    }

    fun stopListening() {
        try { voiceManager.stopListening() } catch (_: Exception) {}
    }

    fun resetConversation() {
        conversationManager.reset()
    }

    fun clearError() {
        _uiState.value = _uiState.value.copy(errorMessage = null)
    }

    /**
     * Called from Navigation after an action intent has been dispatched.
     * Resets the action result so it is not dispatched again on recomposition.
     */
    fun onActionDispatched() {
        conversationManager.clearActionResult()
    }

    private fun observeVoiceResults() {
        voiceManager.voiceState.onEach { state ->
            if (state is VoiceState.Result) {
                val text = state.text
                // Reset state to Idle immediately so we don't overwrite any subsequent 
                // state changes (like 'Listening' from a TTS auto-restart)
                voiceManager.resetState()
                processTextInput(text)
            }
        }.launchIn(viewModelScope)
    }

    override fun onCleared() {
        super.onCleared()
        try { voiceManager.shutdown() } catch (_: Exception) {}
    }
}

sealed class MainEvent {
    data class StartActivity(val intent: Intent) : MainEvent()
}
