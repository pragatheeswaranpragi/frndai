package com.example.viewmodel

import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.ai.FatherChildTarget
import com.example.ai.SaathiAiService
import com.example.data.AvatarCodec
import com.example.data.CharacterRole
import com.example.data.CompanionCharacter
import com.example.data.SaathiRepository
import com.example.data.SupportedLanguage
import com.google.firebase.ai.type.QuotaExceededException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val TAG = "CharacterEditorVM"
const val MAX_PORTRAIT_GENERATIONS = 3

sealed interface PortraitGenUiState {
    data object Idle : PortraitGenUiState
    data object Loading : PortraitGenUiState
    data class Success(val bitmap: Bitmap, val base64: String) : PortraitGenUiState
    data class Error(val message: String) : PortraitGenUiState
}

data class CharacterFormState(
    val editingCharacterId: String? = null,
    val name: String = "",
    val role: CharacterRole = CharacterRole.FRIEND,
    val language: SupportedLanguage = SupportedLanguage.TAMIL,
    val slangStyle: String = SupportedLanguage.TAMIL.slangStyles.first().id,
    val personality: String = CharacterRole.FRIEND.defaultPersonality,
    val speakingStyle: String = CharacterRole.FRIEND.defaultSpeakingStyle,
    val relationshipDetails: String = "",
    val fatherChildTarget: FatherChildTarget? = null,
    val checkInsEnabled: Boolean = true,
    val portraitGenCount: Int = 0,
    val existingAvatarBase64: String? = null,
    val isSaving: Boolean = false,
    val errorMessage: String? = null
)

class CharacterEditorViewModel(
    private val repository: SaathiRepository,
    private val aiService: SaathiAiService
) : ViewModel() {

    private val _form = MutableStateFlow(CharacterFormState())
    val form: StateFlow<CharacterFormState> = _form.asStateFlow()

    private val _portraitState = MutableStateFlow<PortraitGenUiState>(PortraitGenUiState.Idle)
    val portraitState: StateFlow<PortraitGenUiState> = _portraitState.asStateFlow()

    private var loadedForKey: String? = null

    fun initialize(existing: CompanionCharacter?, defaultLanguage: SupportedLanguage) {
        val key = existing?.id ?: "new_${defaultLanguage.name}"
        if (loadedForKey == key) return
        loadedForKey = key

        if (existing != null) {
            val lang = existing.languageEnum()
            val role = existing.roleEnum()
            val detectedTarget = if (role == CharacterRole.FATHER) {
                FatherChildTarget.detectFrom(existing.relationshipDetails)
            } else null
            _form.value = CharacterFormState(
                editingCharacterId = existing.id,
                name = existing.name,
                role = role,
                language = lang,
                slangStyle = existing.slangStyle.ifBlank { lang.slangStyles.first().id },
                personality = existing.personality,
                speakingStyle = existing.speakingStyle,
                relationshipDetails = if (role == CharacterRole.FATHER) {
                    FatherChildTarget.stripTag(existing.relationshipDetails)
                } else existing.relationshipDetails,
                fatherChildTarget = detectedTarget,
                checkInsEnabled = existing.checkInsEnabled,
                portraitGenCount = existing.portraitGenCount.toInt().coerceIn(0, MAX_PORTRAIT_GENERATIONS),
                existingAvatarBase64 = existing.avatarBase64
            )
            val decoded = AvatarCodec.decodePortrait(existing.avatarBase64)
            _portraitState.value = if (decoded != null && !existing.avatarBase64.isNullOrBlank()) {
                PortraitGenUiState.Success(decoded, existing.avatarBase64)
            } else {
                PortraitGenUiState.Idle
            }
        } else {
            _form.value = CharacterFormState(
                language = defaultLanguage,
                slangStyle = defaultLanguage.slangStyles.first().id
            )
            _portraitState.value = PortraitGenUiState.Idle
        }
    }

    fun updateName(value: String) {
        _form.value = _form.value.copy(name = value.take(50), errorMessage = null)
    }

    fun updateRole(role: CharacterRole) {
        val current = _form.value
        val shouldReplaceDefaults = current.editingCharacterId == null &&
            (current.personality.isBlank() || current.personality == current.role.defaultPersonality)
        _form.value = current.copy(
            role = role,
            personality = if (shouldReplaceDefaults) role.defaultPersonality else current.personality,
            speakingStyle = if (shouldReplaceDefaults) role.defaultSpeakingStyle else current.speakingStyle,
            errorMessage = null
        )
    }

    fun updateLanguage(language: SupportedLanguage) {
        _form.value = _form.value.copy(
            language = language,
            slangStyle = language.slangStyles.first().id,
            errorMessage = null
        )
    }

    fun updateSlangStyle(slangStyle: String) {
        _form.value = _form.value.copy(slangStyle = slangStyle, errorMessage = null)
    }

    fun updatePersonality(value: String) {
        _form.value = _form.value.copy(personality = value.take(600), errorMessage = null)
    }

    fun updateSpeakingStyle(value: String) {
        _form.value = _form.value.copy(speakingStyle = value.take(400), errorMessage = null)
    }

    fun updateRelationshipDetails(value: String) {
        _form.value = _form.value.copy(relationshipDetails = value.take(600), errorMessage = null)
    }

    fun updateFatherChildTarget(target: FatherChildTarget) {
        _form.value = _form.value.copy(fatherChildTarget = target, errorMessage = null)
    }

    fun updateCheckInsEnabled(enabled: Boolean) {
        _form.value = _form.value.copy(checkInsEnabled = enabled)
    }

    fun generatePortrait() {
        val current = _form.value
        if (current.portraitGenCount >= MAX_PORTRAIT_GENERATIONS) {
            _portraitState.value = PortraitGenUiState.Error(
                "You've reached the $MAX_PORTRAIT_GENERATIONS-portrait generation limit for this companion."
            )
            return
        }
        if (_portraitState.value is PortraitGenUiState.Loading) return

        viewModelScope.launch {
            _portraitState.value = PortraitGenUiState.Loading
            try {
                val bitmap = aiService.generateCharacterPortrait(
                    name = current.name.ifBlank { current.role.displayName },
                    role = current.role,
                    language = current.language,
                    personality = current.personality
                )
                if (bitmap != null) {
                    val base64 = withContext(Dispatchers.Default) {
                        AvatarCodec.encodePortrait(bitmap)
                    }
                    _form.value = _form.value.copy(
                        portraitGenCount = (current.portraitGenCount + 1).coerceAtMost(MAX_PORTRAIT_GENERATIONS),
                        existingAvatarBase64 = base64
                    )
                    _portraitState.value = PortraitGenUiState.Success(bitmap, base64)
                } else {
                    _portraitState.value = PortraitGenUiState.Error(
                        "No portrait image was returned. You can try again or continue without a portrait."
                    )
                }
            } catch (e: TimeoutCancellationException) {
                Log.e(TAG, "Portrait generation timed out", e)
                _portraitState.value = PortraitGenUiState.Error(
                    "Portrait generation timed out after 60 seconds. Please try again."
                )
            } catch (e: QuotaExceededException) {
                Log.e(TAG, "Portrait generation quota exceeded", e)
                _portraitState.value = PortraitGenUiState.Error(
                    "Image generation quota reached. Please try again later or save without a portrait."
                )
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Portrait generation failed", e)
                _portraitState.value = PortraitGenUiState.Error(
                    e.localizedMessage ?: "Portrait generation failed. You can retry or save without one."
                )
            }
        }
    }

    fun saveCharacter(onSaved: (String) -> Unit) {
        val current = _form.value
        val trimmedName = current.name.trim()
        if (trimmedName.isEmpty()) {
            _form.value = current.copy(errorMessage = "Please give your companion a name.")
            return
        }

        val avatarBase64 = (_portraitState.value as? PortraitGenUiState.Success)?.base64
            ?: current.existingAvatarBase64

        val finalRelationshipDetails = if (current.role == CharacterRole.FATHER) {
            FatherChildTarget.applyTag(current.relationshipDetails, current.fatherChildTarget)
        } else {
            current.relationshipDetails
        }

        viewModelScope.launch {
            _form.value = _form.value.copy(isSaving = true, errorMessage = null)
            if (current.editingCharacterId == null) {
                val res = repository.createCharacter(
                    name = trimmedName,
                    role = current.role,
                    language = current.language,
                    slangStyle = current.slangStyle,
                    personality = current.personality,
                    speakingStyle = current.speakingStyle,
                    relationshipDetails = finalRelationshipDetails,
                    avatarBase64 = avatarBase64,
                    portraitGenCount = current.portraitGenCount,
                    checkInsEnabled = current.checkInsEnabled
                )
                _form.value = _form.value.copy(isSaving = false)
                res.onSuccess { newId ->
                    onSaved(newId)
                }.onFailure { err ->
                    _form.value = _form.value.copy(
                        errorMessage = err.localizedMessage ?: "Could not create companion."
                    )
                }
            } else {
                val res = repository.updateCharacter(
                    characterId = current.editingCharacterId,
                    name = trimmedName,
                    role = current.role,
                    language = current.language,
                    slangStyle = current.slangStyle,
                    personality = current.personality,
                    speakingStyle = current.speakingStyle,
                    relationshipDetails = finalRelationshipDetails,
                    avatarBase64 = avatarBase64,
                    portraitGenCount = current.portraitGenCount,
                    checkInsEnabled = current.checkInsEnabled
                )
                _form.value = _form.value.copy(isSaving = false)
                res.onSuccess {
                    onSaved(current.editingCharacterId)
                }.onFailure { err ->
                    _form.value = _form.value.copy(
                        errorMessage = err.localizedMessage ?: "Could not update companion."
                    )
                }
            }
        }
    }

    companion object {
        fun provideFactory(
            repository: SaathiRepository,
            aiService: SaathiAiService
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer { CharacterEditorViewModel(repository, aiService) }
        }
    }
}
