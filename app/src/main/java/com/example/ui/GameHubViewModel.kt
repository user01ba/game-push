package com.example.ui

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.data.GameRepository
import com.example.data.LevelProgress
import com.example.data.UserProfile
import com.example.game.LevelCatalog
import com.example.game.LevelDefinition
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch

sealed interface HubUiState {
    data object Loading : HubUiState
    data class Ready(
        val profile: UserProfile,
        val progressByLevelId: Map<String, LevelProgress>,
        val unlockedLevelIds: Set<String>,
        val nextRecommendedLevel: LevelDefinition,
        val syncWarning: String? = null,
    ) : HubUiState
    data class Error(val message: String) : HubUiState
}

class GameHubViewModel(
    private val repository: GameRepository,
    private val userId: String,
    private val initialDisplayName: String?,
) : ViewModel() {

    private val syncWarning = MutableStateFlow<String?>(null)

    init {
        viewModelScope.launch {
            repository.ensureUserProfile(userId, initialDisplayName)
                .onFailure { err ->
                    syncWarning.value = err.localizedMessage ?: "Impossible d'initialiser le profil"
                }
        }
    }

    val uiState: StateFlow<HubUiState> = combine(
        repository.observeUserProfile(userId),
        repository.observeLevelProgress(userId),
        syncWarning,
    ) { profile, progressMap, warning ->
        val safeProfile = profile ?: UserProfile(
            userId = userId,
            displayName = initialDisplayName?.trim().takeUnless { it.isNullOrEmpty() } ?: "Joueur",
        )
        val allLevels = LevelCatalog.allLevels
        val unlockedIds = buildSet {
            allLevels.forEachIndexed { idx, lvl ->
                if (idx == 0) {
                    add(lvl.id)
                } else {
                    val prev = allLevels[idx - 1]
                    if (progressMap[prev.id]?.completed == true || progressMap[lvl.id]?.completed == true) {
                        add(lvl.id)
                    }
                }
            }
        }
        val nextLevel = allLevels.firstOrNull { lvl ->
            unlockedIds.contains(lvl.id) && progressMap[lvl.id]?.completed != true
        } ?: allLevels.first()

        HubUiState.Ready(
            profile = safeProfile,
            progressByLevelId = progressMap,
            unlockedLevelIds = unlockedIds,
            nextRecommendedLevel = nextLevel,
            syncWarning = warning,
        ) as HubUiState
    }
        .catch { error ->
            val firestoreErr = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (firestoreErr == null && error is CancellationException) throw error
            val effective = firestoreErr ?: error
            emit(HubUiState.Error(effective.localizedMessage ?: "Erreur Firestore inconnue"))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5_000),
            initialValue = HubUiState.Loading,
        )

    fun toggleSound() {
        val current = (uiState.value as? HubUiState.Ready)?.profile ?: return
        viewModelScope.launch {
            repository.updatePreferences(
                userId = userId,
                soundEnabled = !current.soundEnabled,
                hapticsEnabled = current.hapticsEnabled,
            )
        }
    }

    fun toggleHaptics() {
        val current = (uiState.value as? HubUiState.Ready)?.profile ?: return
        viewModelScope.launch {
            repository.updatePreferences(
                userId = userId,
                soundEnabled = current.soundEnabled,
                hapticsEnabled = !current.hapticsEnabled,
            )
        }
    }

    fun recordDeath(level: LevelDefinition) {
        viewModelScope.launch {
            repository.recordDeath(userId, level)
        }
    }

    fun recordLevelClear(level: LevelDefinition, elapsedMs: Long, sessionDeaths: Int) {
        viewModelScope.launch {
            repository.recordLevelClear(userId, level, elapsedMs, sessionDeaths)
        }
    }

    fun retryProfileInit() {
        syncWarning.value = null
        viewModelScope.launch {
            repository.ensureUserProfile(userId, initialDisplayName)
                .onFailure { err ->
                    syncWarning.value = err.localizedMessage ?: "Erreur de connexion au profil"
                }
        }
    }
}
