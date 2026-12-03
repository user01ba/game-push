package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Logout
import androidx.compose.material.icons.automirrored.filled.VolumeOff
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Dangerous
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.Vibration
import androidx.compose.material.icons.outlined.Vibration
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.LevelProgress
import com.example.game.LevelCatalog
import com.example.game.LevelDefinition
import com.example.game.WorldDefinition
import com.example.ui.HubUiState
import com.example.ui.theme.DevilAmberLight
import com.example.ui.theme.DevilCrimsonCard
import com.example.ui.theme.DevilCrimsonDark
import com.example.ui.theme.DevilCrimsonSurface
import com.example.ui.theme.DevilEmerald
import com.example.ui.theme.DevilEyesOrange
import com.example.ui.theme.DevilGold
import com.example.ui.theme.DevilOutline
import com.example.ui.theme.DevilTextPrimary
import com.example.ui.theme.DevilTextSecondary
import java.util.Locale

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun WorldHubScreen(
    uiState: HubUiState,
    onSelectLevel: (LevelDefinition) -> Unit,
    onToggleSound: () -> Unit,
    onToggleHaptics: () -> Unit,
    onSignOut: () -> Unit,
    onRetrySync: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val profile = (uiState as? HubUiState.Ready)?.profile

    Scaffold(
        modifier = modifier.fillMaxSize(),
        containerColor = MaterialTheme.colorScheme.background,
        contentWindowInsets = WindowInsets.safeDrawing,
        topBar = {
            TopAppBar(
                title = {
                    Column {
                        Text(
                            text = stringResource(R.string.auth_title),
                            style = MaterialTheme.typography.titleLarge,
                            color = DevilTextPrimary,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                        )
                        if (profile != null) {
                            Text(
                                text = profile.displayName,
                                style = MaterialTheme.typography.labelLarge,
                                color = DevilTextSecondary,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = DevilCrimsonSurface,
                ),
                actions = {
                    if (profile != null) {
                        IconButton(
                            onClick = onToggleSound,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("toggle_sound_button"),
                        ) {
                            Icon(
                                imageVector = if (profile.soundEnabled) {
                                    Icons.AutoMirrored.Filled.VolumeUp
                                } else {
                                    Icons.AutoMirrored.Filled.VolumeOff
                                },
                                contentDescription = stringResource(
                                    if (profile.soundEnabled) R.string.hub_sound_on else R.string.hub_sound_off
                                ),
                                tint = if (profile.soundEnabled) DevilEyesOrange else DevilTextSecondary,
                            )
                        }
                        IconButton(
                            onClick = onToggleHaptics,
                            modifier = Modifier
                                .size(48.dp)
                                .testTag("toggle_haptics_button"),
                        ) {
                            Icon(
                                imageVector = if (profile.hapticsEnabled) {
                                    Icons.Filled.Vibration
                                } else {
                                    Icons.Outlined.Vibration
                                },
                                contentDescription = stringResource(
                                    if (profile.hapticsEnabled) R.string.hub_haptics_on else R.string.hub_haptics_off
                                ),
                                tint = if (profile.hapticsEnabled) DevilEyesOrange else DevilTextSecondary,
                            )
                        }
                    }
                    IconButton(
                        onClick = onSignOut,
                        modifier = Modifier
                            .size(48.dp)
                            .testTag("sign_out_button"),
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Logout,
                            contentDescription = stringResource(R.string.hub_sign_out),
                            tint = DevilTextSecondary,
                        )
                    }
                },
            )
        },
    ) { innerPadding ->
        when (uiState) {
            is HubUiState.Loading -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                    contentAlignment = Alignment.Center,
                ) {
                    CircularProgressIndicator(color = DevilEyesOrange)
                }
            }
            is HubUiState.Error -> {
                Box(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding)
                        .padding(24.dp),
                    contentAlignment = Alignment.Center,
                ) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = DevilCrimsonCard),
                        shape = RoundedCornerShape(16.dp),
                        modifier = Modifier.widthIn(max = 420.dp),
                    ) {
                        Column(
                            modifier = Modifier.padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.spacedBy(12.dp),
                        ) {
                            Text(
                                text = uiState.message,
                                style = MaterialTheme.typography.bodyLarge,
                                color = DevilAmberLight,
                            )
                            Button(
                                onClick = onRetrySync,
                                modifier = Modifier.testTag("retry_hub_button"),
                            ) {
                                Icon(Icons.Filled.Refresh, contentDescription = null)
                                Spacer(Modifier.width(8.dp))
                                Text("Réessayer")
                            }
                        }
                    }
                }
            }
            is HubUiState.Ready -> {
                BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(innerPadding),
                ) {
                    val isWide = maxWidth >= 700.dp
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 960.dp)
                            .align(Alignment.TopCenter),
                        contentPadding = PaddingValues(16.dp),
                        verticalArrangement = Arrangement.spacedBy(16.dp),
                    ) {
                        if (uiState.syncWarning != null) {
                            item {
                                Surface(
                                    color = MaterialTheme.colorScheme.error.copy(alpha = 0.16f),
                                    shape = RoundedCornerShape(12.dp),
                                    modifier = Modifier.fillMaxWidth(),
                                ) {
                                    Row(
                                        modifier = Modifier.padding(12.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                    ) {
                                        Text(
                                            text = uiState.syncWarning,
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = DevilAmberLight,
                                            modifier = Modifier.weight(1f),
                                        )
                                        IconButton(onClick = onRetrySync) {
                                            Icon(
                                                Icons.Filled.Refresh,
                                                contentDescription = "Réessayer",
                                                tint = DevilAmberLight,
                                            )
                                        }
                                    }
                                }
                            }
                        }

                        item {
                            HeroStatsCard(
                                state = uiState,
                                onContinue = { onSelectLevel(uiState.nextRecommendedLevel) },
                            )
                        }

                        item {
                            Text(
                                text = stringResource(R.string.hub_worlds_title),
                                style = MaterialTheme.typography.titleMedium,
                                color = DevilGold,
                                modifier = Modifier.padding(top = 4.dp),
                            )
                        }

                        items(LevelCatalog.worlds, key = { it.id }) { world ->
                            WorldSectionCard(
                                world = world,
                                progressByLevelId = uiState.progressByLevelId,
                                unlockedLevelIds = uiState.unlockedLevelIds,
                                isWide = isWide,
                                onSelectLevel = onSelectLevel,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun HeroStatsCard(
    state: HubUiState.Ready,
    onContinue: () -> Unit,
) {
    val totalLevels = LevelCatalog.allLevels.size
    Card(
        colors = CardDefaults.cardColors(containerColor = DevilCrimsonCard),
        border = BorderStroke(1.dp, DevilOutline),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(18.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp),
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
            ) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(24.dp),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    StatBadge(
                        value = "${state.profile.levelsCompleted}/$totalLevels",
                        label = stringResource(R.string.hub_cleared_label),
                        tint = DevilEmerald,
                    )
                    StatBadge(
                        value = "${state.profile.totalDeaths}",
                        label = stringResource(R.string.hub_deaths_label),
                        tint = DevilEyesOrange,
                    )
                }

                Button(
                    onClick = onContinue,
                    colors = ButtonDefaults.buttonColors(
                        containerColor = DevilEyesOrange,
                        contentColor = DevilCrimsonDark,
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier
                        .heightIn(min = 48.dp)
                        .testTag("continue_button"),
                ) {
                    Icon(
                        imageVector = Icons.Filled.PlayArrow,
                        contentDescription = null,
                        modifier = Modifier.size(20.dp),
                    )
                    Spacer(Modifier.width(6.dp))
                    Text(
                        text = stringResource(R.string.hub_continue),
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }

            Text(
                text = "Prochain défi : Niv. ${state.nextRecommendedLevel.levelNumber} — ${state.nextRecommendedLevel.name}",
                style = MaterialTheme.typography.bodyMedium,
                color = DevilTextSecondary,
            )
        }
    }
}

@Composable
private fun StatBadge(
    value: String,
    label: String,
    tint: Color,
) {
    Column {
        Text(
            text = value,
            style = MaterialTheme.typography.headlineMedium,
            color = tint,
        )
        Text(
            text = label,
            style = MaterialTheme.typography.labelSmall,
            color = DevilTextSecondary,
        )
    }
}

@Composable
private fun WorldSectionCard(
    world: WorldDefinition,
    progressByLevelId: Map<String, LevelProgress>,
    unlockedLevelIds: Set<String>,
    isWide: Boolean,
    onSelectLevel: (LevelDefinition) -> Unit,
) {
    Card(
        colors = CardDefaults.cardColors(containerColor = DevilCrimsonSurface),
        border = BorderStroke(1.dp, world.palette.wallColor.copy(alpha = 0.7f)),
        shape = RoundedCornerShape(18.dp),
        modifier = Modifier.fillMaxWidth(),
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
            ) {
                Box(
                    modifier = Modifier
                        .size(40.dp)
                        .clip(RoundedCornerShape(10.dp))
                        .background(world.palette.wallColor),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .size(18.dp)
                            .clip(CircleShape)
                            .background(world.palette.arenaColor),
                    )
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "MONDE ${world.number} · ${world.title}",
                        style = MaterialTheme.typography.titleMedium,
                        color = DevilTextPrimary,
                    )
                    Text(
                        text = world.subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = DevilTextSecondary,
                    )
                }
            }

            if (isWide) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                    world.levels.forEach { lvl ->
                        LevelItemTile(
                            level = lvl,
                            world = world,
                            progress = progressByLevelId[lvl.id],
                            unlocked = unlockedLevelIds.contains(lvl.id),
                            onClick = { onSelectLevel(lvl) },
                            modifier = Modifier.weight(1f),
                        )
                    }
                }
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    world.levels.forEach { lvl ->
                        LevelItemTile(
                            level = lvl,
                            world = world,
                            progress = progressByLevelId[lvl.id],
                            unlocked = unlockedLevelIds.contains(lvl.id),
                            onClick = { onSelectLevel(lvl) },
                            modifier = Modifier.fillMaxWidth(),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun LevelItemTile(
    level: LevelDefinition,
    world: WorldDefinition,
    progress: LevelProgress?,
    unlocked: Boolean,
    onClick: () -> Unit,
    modifier: Modifier = Modifier,
) {
    val completed = progress?.completed == true
    Surface(
        color = if (completed) {
            DevilEmerald.copy(alpha = 0.12f)
        } else {
            DevilCrimsonCard
        },
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(
            width = 1.dp,
            color = when {
                completed -> DevilEmerald.copy(alpha = 0.65f)
                unlocked -> world.palette.accentColor.copy(alpha = 0.55f)
                else -> DevilOutline.copy(alpha = 0.35f)
            },
        ),
        modifier = modifier
            .heightIn(min = 64.dp)
            .alpha(if (unlocked) 1f else 0.52f)
            .clip(RoundedCornerShape(12.dp))
            .clickable(enabled = unlocked, onClick = onClick)
            .testTag("level_card_${level.id}"),
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .clip(RoundedCornerShape(10.dp))
                    .background(
                        if (unlocked) world.palette.arenaColor else DevilCrimsonDark
                    ),
                contentAlignment = Alignment.Center,
            ) {
                if (!unlocked) {
                    Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = "Niveau verrouillé",
                        tint = DevilTextSecondary,
                        modifier = Modifier.size(18.dp),
                    )
                } else {
                    Text(
                        text = "${level.levelNumber}",
                        style = MaterialTheme.typography.titleMedium,
                        color = world.palette.wallColor,
                        fontWeight = FontWeight.Bold,
                    )
                }
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = level.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = DevilTextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                ) {
                    repeat(level.complexityStars.coerceIn(1, 5)) {
                        Icon(
                            imageVector = Icons.Filled.Star,
                            contentDescription = null,
                            tint = DevilGold,
                            modifier = Modifier.size(13.dp),
                        )
                    }
                    if (progress != null && progress.deaths > 0) {
                        Spacer(Modifier.width(6.dp))
                        Icon(
                            imageVector = Icons.Filled.Dangerous,
                            contentDescription = null,
                            tint = DevilTextSecondary,
                            modifier = Modifier.size(13.dp),
                        )
                        Text(
                            text = "${progress.deaths}",
                            style = MaterialTheme.typography.labelSmall,
                            color = DevilTextSecondary,
                        )
                    }
                    if (completed && progress.bestTimeMs > 0L) {
                        Spacer(Modifier.width(6.dp))
                        Text(
                            text = String.format(Locale.US, "%.1fs", progress.bestTimeMs / 1000f),
                            style = MaterialTheme.typography.labelSmall,
                            color = DevilEmerald,
                        )
                    }
                }
            }

            if (completed) {
                Icon(
                    imageVector = Icons.Filled.CheckCircle,
                    contentDescription = "Niveau terminé",
                    tint = DevilEmerald,
                    modifier = Modifier.size(22.dp),
                )
            } else if (unlocked) {
                Icon(
                    imageVector = Icons.Filled.PlayArrow,
                    contentDescription = stringResource(R.string.hub_play),
                    tint = DevilEyesOrange,
                    modifier = Modifier.size(22.dp),
                )
            }
        }
    }
}
