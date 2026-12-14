package com.example.viewmodel

import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.ai.CuratedCompanionPreset
import com.example.data.CompanionCharacter
import com.example.data.MemoryCategory
import com.example.data.SaathiRepository
import com.example.data.SupportedLanguage
import com.example.data.UiState
import com.example.data.UserMemory
import com.example.data.UserProfile
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

private const val TAG = "MainViewModel"
private const val STOP_TIMEOUT_MS = 5_000L

class MainViewModel(
    private val repository: SaathiRepository,
    val currentUserId: String
) : ViewModel() {

    val userProfileState: StateFlow<UiState<UserProfile?>> = repository.observeUserProfile(currentUserId)
        .map<UserProfile?, UiState<UserProfile?>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing profile", rootError)
            emit(UiState.Error(rootError.message ?: "Unable to load your profile."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UiState.Loading
        )

    val charactersState: StateFlow<UiState<List<CompanionCharacter>>> = repository.observeCharacters(currentUserId)
        .map<List<CompanionCharacter>, UiState<List<CompanionCharacter>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing characters", rootError)
            emit(UiState.Error(rootError.message ?: "Unable to load your companions."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UiState.Loading
        )

    val memoriesState: StateFlow<UiState<List<UserMemory>>> = repository.observeMemories(currentUserId)
        .map<List<UserMemory>, UiState<List<UserMemory>>> { UiState.Success(it) }
        .catch { error ->
            val firestoreError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreError == null && error is CancellationException) throw error
            val rootError = firestoreError ?: error
            Log.w(TAG, "Error observing memories", rootError)
            emit(UiState.Error(rootError.message ?: "Unable to load memories."))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(STOP_TIMEOUT_MS),
            initialValue = UiState.Loading
        )

    private val _actionMessage = MutableStateFlow<String?>(null)
    val actionMessage: StateFlow<String?> = _actionMessage.asStateFlow()

    private val _isBusy = MutableStateFlow(false)
    val isBusy: StateFlow<Boolean> = _isBusy.asStateFlow()

    init {
        viewModelScope.launch {
            val user = Firebase.auth.currentUser
            if (user != null) {
                repository.ensureUserProfile(
                    displayName = user.displayName ?: "Friend",
                    email = user.email
                )
            }
        }
    }

    fun clearActionMessage() {
        _actionMessage.value = null
    }

    fun completeOnboarding(
        preferredLanguage: SupportedLanguage,
        proactiveCheckInsEnabled: Boolean
    ) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.completeOnboarding(preferredLanguage, proactiveCheckInsEnabled)
            _isBusy.value = false
            result.onFailure {
                _actionMessage.value = it.localizedMessage ?: "Could not save onboarding choices."
            }
        }
    }

    fun updatePreferences(
        proactiveCheckInsEnabled: Boolean,
        preferredLanguage: SupportedLanguage
    ) {
        viewModelScope.launch {
            val result = repository.updateGlobalPreferences(proactiveCheckInsEnabled, preferredLanguage)
            result.onSuccess {
                _actionMessage.value = "Preferences saved."
            }.onFailure {
                _actionMessage.value = it.localizedMessage ?: "Failed to update preferences."
            }
        }
    }

    fun selectOrCreatePreset(
        preset: CuratedCompanionPreset,
        onReady: (String) -> Unit
    ) {
        val currentList = (charactersState.value as? UiState.Success)?.data.orEmpty()
        val existing = currentList.firstOrNull { char ->
            char.roleEnum() == preset.role &&
                char.languageEnum() == preset.language &&
                char.name.equals(preset.name, ignoreCase = true)
        }
        if (existing != null) {
            onReady(existing.id)
            return
        }
        if (_isBusy.value) return
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.createCharacter(
                name = preset.name,
                role = preset.role,
                language = preset.language,
                slangStyle = preset.slangStyle,
                personality = preset.personality,
                speakingStyle = preset.speakingStyle,
                relationshipDetails = preset.relationshipDetails,
                avatarBase64 = null,
                portraitGenCount = 0,
                checkInsEnabled = true
            )
            _isBusy.value = false
            result.onSuccess { newId ->
                onReady(newId)
            }.onFailure { err ->
                _actionMessage.value = err.localizedMessage ?: "Could not start ${preset.title}."
            }
        }
    }

    fun deleteCharacter(characterId: String) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.deleteCharacter(characterId)
            _isBusy.value = false
            result.onSuccess {
                _actionMessage.value = "Companion deleted."
            }.onFailure {
                _actionMessage.value = it.localizedMessage ?: "Could not delete companion."
            }
        }
    }

    fun addManualMemory(
        characterId: String,
        characterName: String,
        category: MemoryCategory,
        factText: String,
        sensitive: Boolean
    ) {
        viewModelScope.launch {
            val result = repository.addMemory(characterId, characterName, category, factText, sensitive)
            result.onSuccess {
                _actionMessage.value = "Memory saved."
            }.onFailure {
                _actionMessage.value = it.localizedMessage ?: "Could not save memory."
            }
        }
    }

    fun updateMemory(
        memoryId: String,
        category: MemoryCategory,
        factText: String,
        sensitive: Boolean
    ) {
        viewModelScope.launch {
            val result = repository.updateMemory(memoryId, category, factText, sensitive)
            result.onSuccess {
                _actionMessage.value = "Memory updated."
            }.onFailure {
                _actionMessage.value = it.localizedMessage ?: "Could not update memory."
            }
        }
    }

    fun deleteMemory(memoryId: String) {
        viewModelScope.launch {
            val result = repository.deleteMemory(memoryId)
            result.onSuccess {
                _actionMessage.value = "Memory removed."
            }.onFailure {
                _actionMessage.value = it.localizedMessage ?: "Could not remove memory."
            }
        }
    }

    fun deleteAllMemories() {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.deleteAllMemories()
            _isBusy.value = false
            result.onSuccess {
                _actionMessage.value = "All memories cleared."
            }.onFailure {
                _actionMessage.value = it.localizedMessage ?: "Could not clear memories."
            }
        }
    }

    fun submitReport(
        targetType: String,
        characterId: String,
        messageId: String?,
        reason: String,
        details: String?,
        contentSnippet: String?
    ) {
        viewModelScope.launch {
            val result = repository.submitReport(
                targetType = targetType,
                characterId = characterId,
                messageId = messageId,
                reason = reason,
                details = details,
                contentSnippet = contentSnippet
            )
            result.onSuccess {
                _actionMessage.value = "Thank you. Your report has been submitted for safety review."
            }.onFailure {
                _actionMessage.value = it.localizedMessage ?: "Failed to submit report."
            }
        }
    }

    fun deleteAccount(onDeleted: () -> Unit) {
        viewModelScope.launch {
            _isBusy.value = true
            val result = repository.deleteAccountAndAllData()
            _isBusy.value = false
            result.onSuccess {
                onDeleted()
            }.onFailure { error ->
                val msg = if (error.message?.contains("recent", ignoreCase = true) == true) {
                    "For security, please sign out and sign back in with Google before deleting your account."
                } else {
                    error.localizedMessage ?: "Unable to delete account right now."
                }
                _actionMessage.value = msg
            }
        }
    }

    companion object {
        fun provideFactory(
            repository: SaathiRepository,
            currentUserId: String
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer { MainViewModel(repository, currentUserId) }
        }
    }
}
