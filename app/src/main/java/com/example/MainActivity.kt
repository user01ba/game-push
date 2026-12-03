package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.audio.RetroSoundEngine
import com.example.data.GameRepository
import com.example.data.GoogleAuthHelper
import com.example.data.authStateFlow
import com.example.game.LevelCatalog
import com.example.game.LevelDefinition
import com.example.ui.GameHubViewModel
import com.example.ui.HubUiState
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.GameScreen
import com.example.ui.screens.VictoryScreen
import com.example.ui.screens.WorldHubScreen
import com.example.ui.theme.DevilTrapTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

sealed interface AppScreen {
    data object Hub : AppScreen
    data class Playing(val level: LevelDefinition) : AppScreen
    data object Victory : AppScreen
}

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        val repository = GameRepository(applicationContext)
        val soundEngine = RetroSoundEngine()

        setContent {
            DevilTrapTheme {
                AppContent(
                    repository = repository,
                    soundEngine = soundEngine,
                )
            }
        }
    }
}

@Composable
private fun AppContent(
    repository: GameRepository,
    soundEngine: RetroSoundEngine,
) {
    val currentUser by remember {
        Firebase.auth.authStateFlow()
    }.collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)

    val user = currentUser
    if (user == null) {
        AuthScreen()
    } else {
        key(user.uid) {
            AuthenticatedFlow(
                userId = user.uid,
                displayName = user.displayName,
                repository = repository,
                soundEngine = soundEngine,
            )
        }
    }
}

@Composable
private fun AuthenticatedFlow(
    userId: String,
    displayName: String?,
    repository: GameRepository,
    soundEngine: RetroSoundEngine,
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val viewModel: GameHubViewModel = viewModel(
        key = userId,
        factory = viewModelFactory {
            initializer {
                GameHubViewModel(
                    repository = repository,
                    userId = userId,
                    initialDisplayName = displayName,
                )
            }
        },
    )

    val hubState by viewModel.uiState.collectAsStateWithLifecycle()
    var screen by remember(userId) { mutableStateOf<AppScreen>(AppScreen.Hub) }

    val readyProfile = (hubState as? HubUiState.Ready)?.profile

    when (val activeScreen = screen) {
        is AppScreen.Hub -> {
            WorldHubScreen(
                uiState = hubState,
                onSelectLevel = { level -> screen = AppScreen.Playing(level) },
                onToggleSound = viewModel::toggleSound,
                onToggleHaptics = viewModel::toggleHaptics,
                onSignOut = {
                    scope.launch {
                        GoogleAuthHelper.signOut(context)
                    }
                },
                onRetrySync = viewModel::retryProfileInit,
            )
        }
        is AppScreen.Playing -> {
            GameScreen(
                level = activeScreen.level,
                soundEnabled = readyProfile?.soundEnabled ?: true,
                hapticsEnabled = readyProfile?.hapticsEnabled ?: true,
                soundEngine = soundEngine,
                onDeath = { lvl -> viewModel.recordDeath(lvl) },
                onLevelCleared = { lvl, elapsedMs, sessionDeaths ->
                    viewModel.recordLevelClear(lvl, elapsedMs, sessionDeaths)
                },
                onNextLevel = { lvl ->
                    val next = LevelCatalog.getNextLevel(lvl)
                    screen = if (next != null) AppScreen.Playing(next) else AppScreen.Victory
                },
                onFinaleCleared = {
                    screen = AppScreen.Victory
                },
                onBack = {
                    screen = AppScreen.Hub
                },
            )
        }
        is AppScreen.Victory -> {
            VictoryScreen(
                totalDeaths = readyProfile?.totalDeaths ?: 0,
                levelsCompleted = readyProfile?.levelsCompleted ?: LevelCatalog.allLevels.size,
                onBackToHub = { screen = AppScreen.Hub },
            )
        }
    }
}
