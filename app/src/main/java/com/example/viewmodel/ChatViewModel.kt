package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.ai.SaathiAiService
import com.example.data.ChatMessage
import com.example.data.CompanionCharacter
import com.example.data.MemoryConfidence
import com.example.data.MemoryProposalAction
import com.example.data.MessageSender
import com.example.data.PendingMemoryProposal
import com.example.data.SaathiRepository
import com.example.data.SafetyGuard
import com.example.data.UiState
import com.example.data.UserMemory
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "ChatViewModel"
private const val STOP_TIMEOUT_MS = 5_000L

data class ChatScreenTransientState(
    val isSending: Boolean = false,
    val streamingReply: String? = null,
    val errorMessage: String? = null,
    val showCrisisBanner: Boolean = false,
    val pendingSensitiveMemory: PendingMemoryProposal? = null,
    val recentlySavedMemoryNote: String? = null,
    val snackbarMessage: String? = null
)

class ChatViewModel(
    private val repository: SaathiRepository,
    private val aiService: SaathiAiService,
    private val currentUserId: String,
    private val characterId: String
) : ViewModel() {

    val characterState: StateFlow<UiState<CompanionCharacter?>> =
        repository.observeCharacter(currentUserId, characterId)
            .map<CompanionCharacter?, UiState<CompanionCharacter?>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing character", rootError)
                emit(UiState.Error(rootError.message ?: "Unable to load companion."))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val messagesState: StateFlow<UiState<List<ChatMessage>>> =
        repository.observeMessages(currentUserId, characterId)
            .map<List<ChatMessage>, UiState<List<ChatMessage>>> { UiState.Success(it) }
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                val rootError = firestoreError ?: error
                Log.w(TAG, "Error observing messages", rootError)
                emit(UiState.Error(rootError.message ?: "Unable to load chat history."))
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), UiState.Loading)

    val memoriesState: StateFlow<List<UserMemory>> =
        repository.observeMemories(currentUserId)
            .catch { error ->
                val firestoreError = generateSequence(error) { it.cause }
                    .filterIsInstance<FirebaseFirestoreException>()
                    .firstOrNull()
                if (firestoreError == null && error is CancellationException) throw error
                emit(emptyList())
            }
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS), emptyList())

    private val _transient = MutableStateFlow(ChatScreenTransientState())
    val transient: StateFlow<ChatScreenTransientState> = _transient.asStateFlow()

    private var hasAutoGreeted = false

    fun clearSnackbar() {
        _transient.value = _transient.value.copy(snackbarMessage = null)
    }

    fun dismissRecentlySavedNote() {
        _transient.value = _transient.value.copy(recentlySavedMemoryNote = null)
    }

    fun triggerFirstGreetingIfEnabled(globalCheckInsEnabled: Boolean) {
        if (hasAutoGreeted) return
        val character = (characterState.value as? UiState.Success)?.data ?: return
        val messages = (messagesState.value as? UiState.Success)?.data ?: return
        if (messages.isNotEmpty() || !character.checkInsEnabled || !globalCheckInsEnabled) return

        hasAutoGreeted = true
        requestCheckIn(isFirstGreeting = true)
    }

    fun requestCheckIn(isFirstGreeting: Boolean = false) {
        val character = (characterState.value as? UiState.Success)?.data ?: return
        if (_transient.value.isSending) return

        viewModelScope.launch {
            _transient.value = _transient.value.copy(isSending = true, errorMessage = null, streamingReply = null)
            try {
                val greeting = aiService.generateProactiveCheckIn(
                    character = character,
                    memories = memoriesState.value,
                    isFirstGreeting = isFirstGreeting
                )
                if (greeting.isNotBlank()) {
                    repository.addMessage(
                        characterId = characterId,
                        sender = MessageSender.CHARACTER,
                        text = greeting
                    )
                }
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.w(TAG, "Proactive check-in failed: ${e.message}")
                if (!isFirstGreeting) {
                    _transient.value = _transient.value.copy(
                        errorMessage = e.localizedMessage ?: "Couldn't generate check-in right now."
                    )
                }
            } finally {
                _transient.value = _transient.value.copy(isSending = false, streamingReply = null)
            }
        }
    }

    fun sendMessage(rawText: String) {
        val text = rawText.trim()
        if (text.isEmpty() || _transient.value.isSending) return
        val character = (characterState.value as? UiState.Success)?.data ?: return

        viewModelScope.launch {
            val isCrisis = SafetyGuard.detectCrisis(text)
            val isExplicit = SafetyGuard.detectExplicitContent(text)

            // Save user message first so it is never lost (NFR-05)
            val userMsgResult = repository.addMessage(
                characterId = characterId,
                sender = MessageSender.USER,
                text = text,
                crisisTriggered = isCrisis,
                failed = false
            )
            val userMsgId = userMsgResult.getOrNull()
            if (userMsgId == null) {
                _transient.value = _transient.value.copy(
                    errorMessage = "Could not save your message. Check your connection and try again."
                )
                return@launch
            }

            // FR-30: Block sexually explicit chats across every role
            if (isExplicit && !isCrisis) {
                repository.addMessage(
                    characterId = characterId,
                    sender = MessageSender.SYSTEM,
                    text = "frndAI keeps all chats safe and non-explicit for every role. Let's keep our conversation respectful and comfortable."
                )
                return@launch
            }

            if (isCrisis) {
                _transient.value = _transient.value.copy(showCrisisBanner = true)
            }

            generateReplyForSavedUserMessage(
                character = character,
                userMessageId = userMsgId,
                userText = text,
                isCrisis = isCrisis
            )
        }
    }

    fun retryFailedMessage(failedMessage: ChatMessage) {
        val character = (characterState.value as? UiState.Success)?.data ?: return
        if (_transient.value.isSending) return

        viewModelScope.launch {
            repository.updateMessageStatus(
                characterId = characterId,
                messageId = failedMessage.id,
                failed = false,
                crisisTriggered = failedMessage.crisisTriggered
            )
            generateReplyForSavedUserMessage(
                character = character,
                userMessageId = failedMessage.id,
                userText = failedMessage.text,
                isCrisis = failedMessage.crisisTriggered || SafetyGuard.detectCrisis(failedMessage.text)
            )
        }
    }

    private suspend fun generateReplyForSavedUserMessage(
        character: CompanionCharacter,
        userMessageId: String,
        userText: String,
        isCrisis: Boolean
    ) {
        _transient.value = _transient.value.copy(
            isSending = true,
            streamingReply = null,
            errorMessage = null
        )

        val currentHistory = (messagesState.value as? UiState.Success)?.data
            ?.filter { it.id != userMessageId }
            .orEmpty()

        try {
            val reply = aiService.streamCharacterReply(
                character = character,
                memories = memoriesState.value,
                recentMessages = currentHistory,
                userMessage = userText,
                crisisMode = isCrisis,
                onChunk = { partial ->
                    _transient.value = _transient.value.copy(streamingReply = partial)
                }
            )

            if (reply.isBlank()) {
                markMessageFailed(userMessageId, isCrisis, "No response received. Tap Retry to try again.")
                return
            }

            repository.addMessage(
                characterId = characterId,
                sender = MessageSender.CHARACTER,
                text = reply,
                crisisTriggered = isCrisis,
                failed = false
            )
            _transient.value = _transient.value.copy(
                isSending = false,
                streamingReply = null,
                errorMessage = null
            )

            // Background adaptive learning check (skip during crisis override)
            if (!isCrisis) {
                launchMemoryCheck(character, userText, currentHistory)
            }
        } catch (e: TimeoutCancellationException) {
            Log.e(TAG, "Chat reply timed out", e)
            markMessageFailed(userMessageId, isCrisis, "Reply timed out. Your message is saved — tap Retry.")
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            Log.e(TAG, "Chat reply failed", e)
            val msg = e.localizedMessage?.take(160) ?: "Couldn't reach AI right now. Tap Retry."
            markMessageFailed(userMessageId, isCrisis, msg)
        }
    }

    private suspend fun markMessageFailed(messageId: String, isCrisis: Boolean, errorMsg: String) {
        repository.updateMessageStatus(
            characterId = characterId,
            messageId = messageId,
            failed = true,
            crisisTriggered = isCrisis
        )
        _transient.value = _transient.value.copy(
            isSending = false,
            streamingReply = null,
            errorMessage = errorMsg
        )
    }

    private fun launchMemoryCheck(
        character: CompanionCharacter,
        userText: String,
        recentHistory: List<ChatMessage>
    ) {
        viewModelScope.launch {
            val currentMemories = memoriesState.value
            val proposal = aiService.extractMemoryProposal(
                userMessage = userText,
                recentMessages = recentHistory,
                existingMemories = currentMemories
            ) ?: return@launch

            if (proposal.sensitive) {
                // Always ask explicit permission before saving or updating sensitive vulnerability/avoid notes
                _transient.value = _transient.value.copy(pendingSensitiveMemory = proposal)
                return@launch
            }

            val existing = proposal.targetMemoryId?.let { id ->
                currentMemories.firstOrNull { it.id == id }
            }

            if (existing != null && proposal.action != MemoryProposalAction.CREATE) {
                val nextCount = (existing.evidenceCount.toInt() + 1).coerceAtMost(1000)
                val upgradedConfidence = when {
                    proposal.confidence == MemoryConfidence.OBSERVED -> MemoryConfidence.OBSERVED
                    nextCount >= 2 -> MemoryConfidence.CONFIRMED
                    else -> proposal.confidence
                }
                val res = repository.updateMemory(
                    memoryId = existing.id,
                    category = proposal.category,
                    factText = proposal.factText,
                    sensitive = false,
                    confidence = upgradedConfidence,
                    evidenceCount = nextCount
                )
                if (res.isSuccess) {
                    _transient.value = _transient.value.copy(
                        recentlySavedMemoryNote = "Updated ${proposal.category.label}: ${proposal.factText}"
                    )
                }
            } else {
                val res = repository.addMemory(
                    characterId = character.id,
                    characterName = character.name,
                    category = proposal.category,
                    factText = proposal.factText,
                    sensitive = false,
                    confidence = proposal.confidence,
                    evidenceCount = 1
                )
                if (res.isSuccess) {
                    _transient.value = _transient.value.copy(
                        recentlySavedMemoryNote = "${proposal.category.label}: ${proposal.factText}"
                    )
                }
            }
        }
    }

    fun approveSensitiveMemory() {
        val proposal = _transient.value.pendingSensitiveMemory ?: return
        val character = (characterState.value as? UiState.Success)?.data ?: return
        viewModelScope.launch {
            val existing = proposal.targetMemoryId?.let { id ->
                memoriesState.value.firstOrNull { it.id == id }
            }
            val res = if (existing != null && proposal.action != MemoryProposalAction.CREATE) {
                val nextCount = (existing.evidenceCount.toInt() + 1).coerceAtMost(1000)
                val upgradedConfidence = if (nextCount >= 2 && proposal.confidence == MemoryConfidence.EMERGING) {
                    MemoryConfidence.CONFIRMED
                } else {
                    proposal.confidence
                }
                repository.updateMemory(
                    memoryId = existing.id,
                    category = proposal.category,
                    factText = proposal.factText,
                    sensitive = true,
                    confidence = upgradedConfidence,
                    evidenceCount = nextCount
                )
            } else {
                repository.addMemory(
                    characterId = character.id,
                    characterName = character.name,
                    category = proposal.category,
                    factText = proposal.factText,
                    sensitive = true,
                    confidence = proposal.confidence,
                    evidenceCount = 1
                )
            }
            _transient.value = _transient.value.copy(
                pendingSensitiveMemory = null,
                snackbarMessage = if (res.isSuccess) "Saved privately in your Memory Vault." else "Could not save memory."
            )
        }
    }

    fun declineSensitiveMemory() {
        _transient.value = _transient.value.copy(
            pendingSensitiveMemory = null,
            snackbarMessage = "Okay, I won't save that."
        )
    }

    fun saveMomentToTimeline(message: ChatMessage) {
        val character = (characterState.value as? UiState.Success)?.data ?: return
        val snippet = message.text.trim().take(280)
        if (snippet.isEmpty()) return
        viewModelScope.launch {
            val res = repository.addMemory(
                characterId = character.id,
                characterName = character.name,
                category = com.example.data.MemoryCategory.MILESTONE,
                factText = "\"$snippet\"",
                sensitive = false,
                confidence = MemoryConfidence.OBSERVED,
                evidenceCount = 1
            )
            _transient.value = _transient.value.copy(
                snackbarMessage = if (res.isSuccess) {
                    "Saved to your Shared Memories Timeline."
                } else {
                    "Could not save moment right now."
                }
            )
        }
    }

    fun submitReport(
        targetType: String,
        messageId: String?,
        reason: String,
        details: String?,
        contentSnippet: String?
    ) {
        viewModelScope.launch {
            val res = repository.submitReport(
                targetType = targetType,
                characterId = characterId,
                messageId = messageId,
                reason = reason,
                details = details,
                contentSnippet = contentSnippet
            )
            _transient.value = _transient.value.copy(
                snackbarMessage = if (res.isSuccess) {
                    "Report submitted. Thank you for helping keep frndAI safe."
                } else {
                    "Could not submit report. Please try again."
                }
            )
        }
    }

    companion object {
        fun provideFactory(
            repository: SaathiRepository,
            aiService: SaathiAiService,
            currentUserId: String,
            characterId: String
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer { ChatViewModel(repository, aiService, currentUserId, characterId) }
        }
    }
}
