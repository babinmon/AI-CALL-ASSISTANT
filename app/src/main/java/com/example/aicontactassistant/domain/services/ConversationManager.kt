package com.example.aicontactassistant.domain.services

import com.example.aicontactassistant.data.models.Command
import com.example.aicontactassistant.data.models.Contact
import com.example.aicontactassistant.domain.usecase.CallUseCase
import com.example.aicontactassistant.domain.usecase.GetContactsUseCase
import com.example.aicontactassistant.domain.usecase.MessageUseCase
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import android.util.Log
import javax.inject.Inject
import javax.inject.Singleton

// ── Conversation States ─────────────────────────────────────────────────────

enum class ConversationStateType {
    IDLE,
    WAITING_FOR_COMMAND,
    WAITING_FOR_CONTACT_SELECTION,
    WAITING_FOR_CONFIRMATION,
    EXECUTING_ACTION
}

data class ConversationState(
    val type: ConversationStateType = ConversationStateType.IDLE,
    val pendingCommand: Command? = null,
    val candidateContacts: List<Contact> = emptyList(),
    val resolvedContact: Contact? = null,
    val messages: List<ChatMessage> = emptyList()
)

data class ChatMessage(
    val id: String = java.util.UUID.randomUUID().toString(),
    val text: String,
    val isUser: Boolean,
    val isError: Boolean = false
)

// ── Action result broadcast ─────────────────────────────────────────────────

sealed class ActionResult {
    data class CallIntent(val contact: Contact, val intent: android.content.Intent) : ActionResult()
    /** Carry the pre-filled SMS Intent to be dispatched by the Activity/NavHost */
    data class SmsIntent(val contact: Contact, val message: String, val intent: android.content.Intent) : ActionResult()
    data class Failure(val reason: String) : ActionResult()
    object None : ActionResult()
}

// ── Manager ─────────────────────────────────────────────────────────────────

/**
 * Drives the full conversation state machine.
 *
 * Flow:
 *   IDLE → WAITING_FOR_COMMAND → (WAITING_FOR_CONTACT_SELECTION) →
 *   WAITING_FOR_CONFIRMATION → EXECUTING_ACTION → IDLE
 */
@Singleton
class ConversationManager @Inject constructor(
    private val commandParser: CommandParser,
    private val contactMatcher: ContactMatcher,
    private val getContactsUseCase: GetContactsUseCase,
    private val callUseCase: CallUseCase,
    private val messageUseCase: MessageUseCase,
    private val voiceManager: VoiceManager
) {
    private val _state = MutableStateFlow(ConversationState())
    val state: StateFlow<ConversationState> = _state

    private val _actionResult = MutableStateFlow<ActionResult>(ActionResult.None)
    val actionResult: StateFlow<ActionResult> = _actionResult

    // ── Positive / Negative confirmation words ─────────────────────────────

    private val positiveWords = setOf(
        "yes", "yeah", "okay", "ok", "proceed", "call", "message",
        "do it", "yep", "sure", "confirm", "go", "alright", "fine"
    )
    private val negativeWords = setOf(
        "no", "cancel", "stop", "never mind", "nope",
        "abort", "quit", "don't", "negative"
    )

    // ── Public API ─────────────────────────────────────────────────────────

    /** Process any text input from the user */
    suspend fun processInput(input: String) {
        val current = _state.value
        when (current.type) {
            ConversationStateType.IDLE,
            ConversationStateType.WAITING_FOR_COMMAND -> handleCommand(input)

            ConversationStateType.WAITING_FOR_CONTACT_SELECTION -> handleSelection(input)

            ConversationStateType.WAITING_FOR_CONFIRMATION -> handleConfirmation(input)

            ConversationStateType.EXECUTING_ACTION -> {
                // Ignore input while executing
            }
        }
    }

    fun reset() {
        _state.value = ConversationState()
        _actionResult.value = ActionResult.None
    }

    /** Call after the Activity has handled a CallIntent or SmsIntent to prevent re-dispatch */
    fun clearActionResult() {
        _actionResult.value = ActionResult.None
    }

    // ── Internal handlers ──────────────────────────────────────────────────

    private suspend fun handleCommand(input: String) {
        addUserMessage(input)
        val command = commandParser.parse(input)

        when (command) {
            is Command.Unknown -> {
                val errorMsg = "I didn't understand that. Try saying \"Call Rahul\" or \"Message Rahul I'm late\"."
                addAssistantMessage(errorMsg)
                voiceManager.speak(errorMsg)
                updateState(ConversationStateType.WAITING_FOR_COMMAND, pendingCommand = null)
            }
            else -> resolveContact(command)
        }
    }

    private suspend fun resolveContact(command: Command) {
        val query = when (command) {
            is Command.CallContact  -> command.query
            is Command.SendMessage  -> command.query
            else                   -> return
        }

        val contacts = getContactsUseCase()
        val result   = contactMatcher.match(query, contacts)

        when (result) {
            is MatchResult.NoMatch -> {
                val noMatchMsg = "I couldn't find anyone matching \"$query\". Try a different name or nickname."
                addAssistantMessage(noMatchMsg)
                voiceManager.speak(noMatchMsg)
                updateState(ConversationStateType.WAITING_FOR_COMMAND, pendingCommand = null)
            }
            is MatchResult.SingleMatch -> {
                val contact = result.contact
                val confirmText = confirmationText(command, contact)
                addAssistantMessage(confirmText)
                voiceManager.speak(confirmText, isExpectConfirmation = true)
                updateState(
                    ConversationStateType.WAITING_FOR_CONFIRMATION,
                    pendingCommand   = command,
                    resolvedContact  = contact,
                    candidateContacts = emptyList()
                )
            }
            is MatchResult.MultipleMatches -> {
                val list = result.contacts.take(5)
                val listText = list.mapIndexed { i, c -> "${i + 1}. ${c.name}" }.joinToString("\n")
                val msg = "I found multiple contacts:\n$listText\n\nWhich one? (say \"first one\", \"second one\", or the name)"
                addAssistantMessage(msg)
                voiceManager.speak("I found multiple contacts. Which one did you mean?", isExpectConfirmation = true)
                updateState(
                    ConversationStateType.WAITING_FOR_CONTACT_SELECTION,
                    pendingCommand    = command,
                    candidateContacts = list
                )
            }
        }
    }

    private fun handleSelection(input: String) {
        val current = _state.value
        val candidates = current.candidateContacts

        // Try ordinal: "first one", "second one", "1", "2" ...
        val ordinalMap = mapOf(
            "first" to 0, "1" to 0, "one" to 0,
            "second" to 1, "2" to 1, "two" to 1,
            "third" to 2, "3" to 2, "three" to 2,
            "fourth" to 3, "4" to 3, "four" to 3,
            "fifth" to 4, "5" to 4, "five" to 4
        )
        val lowered = input.lowercase().trim()
        val ordinalIndex = ordinalMap.entries.firstOrNull { (k, _) -> lowered.contains(k) }?.value

        val selected: Contact? = if (ordinalIndex != null && ordinalIndex < candidates.size) {
            candidates[ordinalIndex]
        } else {
            // Try name match in candidates
            candidates.firstOrNull { it.name.lowercase().contains(lowered) }
                ?: candidates.firstOrNull { lowered.contains(it.name.lowercase().split(" ").first()) }
        }

        addUserMessage(input)
        if (selected == null) {
            val retryMsg = "I didn't catch that. Please say the number or name of the contact."
            addAssistantMessage(retryMsg)
            voiceManager.speak(retryMsg, isExpectConfirmation = true)
            return
        }

        val command = current.pendingCommand ?: return
        val confirmText = confirmationText(command, selected)
        addAssistantMessage(confirmText)
        voiceManager.speak(confirmText, isExpectConfirmation = true)
        updateState(
            ConversationStateType.WAITING_FOR_CONFIRMATION,
            pendingCommand  = command,
            resolvedContact = selected,
            candidateContacts = emptyList()
        )
    }

    private fun handleConfirmation(input: String) {
        addUserMessage(input)
        val lowered = input.lowercase().trim()

        // More precise matching for confirmation words
        fun String.containsWord(word: String): Boolean {
            val regex = Regex("\\b${Regex.escape(word)}\\b", RegexOption.IGNORE_CASE)
            return regex.containsMatchIn(this)
        }

        val isNegative = negativeWords.any { lowered.containsWord(it) }
        val isPositive = positiveWords.any { lowered.containsWord(it) }

        Log.d("ConversationManager", "Confirmation input: \"$lowered\", isPositive: $isPositive, isNegative: $isNegative")

        when {
            isNegative -> {
                addAssistantMessage("Got it, cancelled. What would you like to do?")
                voiceManager.speak("Cancelled. What would you like to do?")
                updateState(ConversationStateType.IDLE, pendingCommand = null, resolvedContact = null)
            }
            isPositive -> {
                val current = _state.value
                val contact = current.resolvedContact ?: run {
                    Log.e("ConversationManager", "Positive confirmation but resolvedContact is null")
                    addAssistantMessage("Something went wrong. Please try again.")
                    voiceManager.speak("Something went wrong. Please try again.")
                    updateState(ConversationStateType.IDLE, pendingCommand = null, resolvedContact = null)
                    return
                }
                executeAction(current.pendingCommand, contact)
            }
            else -> {
                val retryMsg = "I didn't catch that. Please say Yes to confirm or No to cancel."
                addAssistantMessage(retryMsg)
                voiceManager.speak(retryMsg, isExpectConfirmation = true)
                // Stay in WAITING_FOR_CONFIRMATION state
            }
        }
    }

    private fun executeAction(command: Command?, contact: Contact) {
        Log.d("ConversationManager", "Executing action: $command for contact: ${contact.name}")
        updateState(ConversationStateType.EXECUTING_ACTION, resolvedContact = contact)

        try {
            when (command) {
                is Command.CallContact -> {
                    val result = callUseCase(contact)
                    result.fold(
                        onSuccess = { intent ->
                            Log.d("ConversationManager", "Call intent created successfully")
                            addAssistantMessage("Calling ${contact.name}…")
                            voiceManager.speak("Calling ${contact.name}")
                            _actionResult.value = ActionResult.CallIntent(contact, intent)
                            updateState(ConversationStateType.IDLE, pendingCommand = null, resolvedContact = null)
                        },
                        onFailure = {
                            Log.e("ConversationManager", "Failed to create call intent", it)
                            val failMsg = "Failed to place call: ${it.message}"
                            addAssistantMessage(failMsg)
                            voiceManager.speak(failMsg)
                            updateState(ConversationStateType.IDLE, pendingCommand = null, resolvedContact = null)
                        }
                    )
                }
                is Command.SendMessage -> {
                    val result = messageUseCase(contact, command.message)
                    result.fold(
                        onSuccess = { smsIntent ->
                            Log.d("ConversationManager", "SMS intent created successfully")
                            addAssistantMessage("Opening SMS app to message ${contact.name}…")
                            voiceManager.speak("Opening messages for ${contact.name}")
                            _actionResult.value = ActionResult.SmsIntent(contact, command.message, smsIntent)
                            updateState(ConversationStateType.IDLE, pendingCommand = null, resolvedContact = null)
                        },
                        onFailure = {
                            Log.e("ConversationManager", "Failed to create SMS intent", it)
                            val failMsg = "Couldn't prepare message: ${it.message ?: "Unknown error"}. Please try again."
                            addAssistantMessage(failMsg)
                            voiceManager.speak(failMsg)
                            _actionResult.value = ActionResult.Failure(it.message ?: "Unknown error")
                            updateState(ConversationStateType.IDLE, pendingCommand = null, resolvedContact = null)
                        }
                    )
                }
                else -> {
                    Log.w("ConversationManager", "Attempted to execute unknown command: $command")
                    updateState(ConversationStateType.IDLE, pendingCommand = null, resolvedContact = null)
                }
            }
        } catch (e: Exception) {
            Log.e("ConversationManager", "Critical error during action execution", e)
            addAssistantMessage("An unexpected error occurred: ${e.message}")
            updateState(ConversationStateType.IDLE, pendingCommand = null, resolvedContact = null)
        }
    }

    // ── State helpers ──────────────────────────────────────────────────────

    private fun updateState(
        type: ConversationStateType,
        pendingCommand: Command? = _state.value.pendingCommand,
        resolvedContact: Contact? = _state.value.resolvedContact,
        candidateContacts: List<Contact> = _state.value.candidateContacts
    ) {
        _state.value = _state.value.copy(
            type              = type,
            pendingCommand    = pendingCommand,
            resolvedContact   = resolvedContact,
            candidateContacts = candidateContacts
        )
    }

    private fun addUserMessage(text: String) {
        val current = _state.value
        _state.value = current.copy(
            messages = current.messages + ChatMessage(text = text, isUser = true)
        )
    }

    private fun addAssistantMessage(text: String, isError: Boolean = false) {
        val current = _state.value
        _state.value = current.copy(
            messages = current.messages + ChatMessage(text = text, isUser = false, isError = isError)
        )
    }

    private fun confirmationText(command: Command, contact: Contact): String = when (command) {
        is Command.CallContact  -> "Do you want me to call ${contact.name}?"
        is Command.SendMessage  -> "Do you want me to send a message to ${contact.name} saying: ${command.message}?"
        else                   -> "Shall I proceed?"
    }
}
