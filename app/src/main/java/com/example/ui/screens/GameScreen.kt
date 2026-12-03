package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowLeft
import androidx.compose.material.icons.automirrored.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.Dangerous
import androidx.compose.material.icons.filled.Refresh
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.runtime.withFrameNanos
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.hapticfeedback.HapticFeedbackType
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalHapticFeedback
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.audio.RetroSoundEngine
import com.example.audio.SoundEffect
import com.example.game.GameEngine
import com.example.game.GamePhase
import com.example.game.InputState
import com.example.game.LevelCatalog
import com.example.game.LevelDefinition
import com.example.ui.theme.DevilCrimsonDark
import com.example.ui.theme.DevilCrimsonSurface
import com.example.ui.theme.DevilEmerald
import com.example.ui.theme.DevilEyesOrange
import com.example.ui.theme.DevilTextPrimary
import com.example.ui.theme.DevilTextSecondary
import kotlinx.coroutines.delay
import java.util.Locale

@Composable
fun GameScreen(
    level: LevelDefinition,
    soundEnabled: Boolean,
    hapticsEnabled: Boolean,
    soundEngine: RetroSoundEngine,
    onDeath: (LevelDefinition) -> Unit,
    onLevelCleared: (LevelDefinition, Long, Int) -> Unit,
    onNextLevel: (LevelDefinition) -> Unit,
    onFinaleCleared: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier,
) {
    BackHandler(onBack = onBack)

    val world = remember(level.worldId) { LevelCatalog.getWorldForLevel(level) }
    val haptic = LocalHapticFeedback.current

    val currentLevel by rememberUpdatedState(level)
    val currentHaptics by rememberUpdatedState(hapticsEnabled)
    val currentOnDeath by rememberUpdatedState(onDeath)
    val currentOnCleared by rememberUpdatedState(onLevelCleared)
    val currentOnNext by rememberUpdatedState(onNextLevel)
    val currentOnFinale by rememberUpdatedState(onFinaleCleared)

    LaunchedEffect(soundEnabled) {
        soundEngine.enabled = soundEnabled
    }

    val touchLeft = remember { mutableStateOf(false) }
    val touchRight = remember { mutableStateOf(false) }
    val touchJumpHeld = remember { mutableStateOf(false) }
    val touchJumpJustPressed = remember { mutableStateOf(false) }

    val keyLeft = remember { mutableStateOf(false) }
    val keyRight = remember { mutableStateOf(false) }
    val keyJumpHeld = remember { mutableStateOf(false) }

    var engineHolder by remember { mutableStateOf<GameEngine?>(null) }
    val engine = remember {
        GameEngine(
            onSound = { fx ->
                soundEngine.play(fx)
                if (currentHaptics && (fx == SoundEffect.DEATH || fx == SoundEffect.TRAP_SPRING)) {
                    haptic.performHapticFeedback(HapticFeedbackType.LongPress)
                }
            },
            onDeath = {
                currentOnDeath(currentLevel)
            },
            onLevelCleared = { elapsedMs ->
                val deaths = engineHolder?.snapshot()?.sessionDeaths ?: 0
                currentOnCleared(currentLevel, elapsedMs, deaths)
            },
        ).also { engineHolder = it }
    }

    var snapshot by remember(level.id) {
        engine.loadLevel(level, resetSessionDeaths = true)
        mutableStateOf(engine.snapshot())
    }

    // Reload level whenever level.id changes
    LaunchedEffect(level.id) {
        touchLeft.value = false
        touchRight.value = false
        touchJumpHeld.value = false
        touchJumpJustPressed.value = false
        engine.loadLevel(level, resetSessionDeaths = true)
        snapshot = engine.snapshot()
    }

    // Main 60fps+ fixed-dt physics loop
    LaunchedEffect(level.id) {
        var lastNanos = 0L
        while (true) {
            withFrameNanos { frameNanos ->
                if (lastNanos == 0L) {
                    lastNanos = frameNanos
                }
                val dt = ((frameNanos - lastNanos) / 1_000_000_000f).coerceIn(0.001f, 0.032f)
                lastNanos = frameNanos

                val justPressed = touchJumpJustPressed.value
                touchJumpJustPressed.value = false

                val input = InputState(
                    left = touchLeft.value || keyLeft.value,
                    right = touchRight.value || keyRight.value,
                    jumpHeld = touchJumpHeld.value || keyJumpHeld.value,
                    jumpJustPressed = justPressed,
                )
                snapshot = engine.step(dt, input)
            }
        }
    }

    // Auto-advance after LEVEL_CLEARED chomp transition
    LaunchedEffect(snapshot.phase, level.id) {
        if (snapshot.phase == GamePhase.LEVEL_CLEARED) {
            delay(560L)
            if (level.isFinaleDoor) {
                currentOnFinale()
            } else {
                currentOnNext(level)
            }
        }
    }

    BoxWithConstraints(
        modifier = modifier
            .fillMaxSize()
            .background(DevilCrimsonDark)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .onPreviewKeyEvent { event ->
                val isDown = event.type == KeyEventType.KeyDown
                val isUp = event.type == KeyEventType.KeyUp
                if (!isDown && !isUp) return@onPreviewKeyEvent false
                when (event.key) {
                    Key.DirectionLeft, Key.A -> {
                        keyLeft.value = isDown
                        true
                    }
                    Key.DirectionRight, Key.D -> {
                        keyRight.value = isDown
                        true
                    }
                    Key.Spacebar, Key.W, Key.DirectionUp -> {
                        if (isDown && !keyJumpHeld.value) {
                            touchJumpJustPressed.value = true
                        }
                        keyJumpHeld.value = isDown
                        true
                    }
                    Key.R -> {
                        if (isDown) {
                            engine.resetAttempt()
                            snapshot = engine.snapshot()
                        }
                        true
                    }
                    else -> false
                }
            },
    ) {
        val isLandscape = maxWidth >= maxHeight

        if (isLandscape) {
            // Landscape: Full arena centered + compact top bar + bottom corner pads
            Box(modifier = Modifier.fillMaxSize()) {
                GameArenaCanvas(
                    snapshot = snapshot,
                    palette = world.palette,
                    modifier = Modifier.fillMaxSize(),
                )

                CompactHudBar(
                    level = level,
                    sessionDeaths = snapshot.sessionDeaths,
                    elapsedMs = snapshot.elapsedMs,
                    onBack = onBack,
                    onRestart = {
                        engine.resetAttempt()
                        snapshot = engine.snapshot()
                    },
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 6.dp),
                )

                StatusOverlayPill(
                    banner = snapshot.statusBanner,
                    gravityInverted = snapshot.gravityInverted,
                    controlsReversed = snapshot.controlsReversed,
                    modifier = Modifier
                        .align(Alignment.TopCenter)
                        .padding(top = 58.dp),
                )

                Row(
                    modifier = Modifier
                        .align(Alignment.BottomCenter)
                        .fillMaxWidth()
                        .padding(horizontal = 20.dp, vertical = 14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.Bottom,
                ) {
                    DirectionalPad(
                        leftPressed = touchLeft.value,
                        rightPressed = touchRight.value,
                        onDirectionChanged = { l, r ->
                            touchLeft.value = l
                            touchRight.value = r
                        },
                        translucent = true,
                    )
                    JumpPad(
                        pressed = touchJumpHeld.value,
                        onJumpStateChanged = { held, justPressed ->
                            touchJumpHeld.value = held
                            if (justPressed) touchJumpJustPressed.value = true
                        },
                        translucent = true,
                    )
                }
            }
        } else {
            // Portrait: Top HUD + 16:9 Arena + Dedicated Ergonomic Arcade Deck
            Column(
                modifier = Modifier.fillMaxSize(),
                verticalArrangement = Arrangement.SpaceBetween,
            ) {
                CompactHudBar(
                    level = level,
                    sessionDeaths = snapshot.sessionDeaths,
                    elapsedMs = snapshot.elapsedMs,
                    onBack = onBack,
                    onRestart = {
                        engine.resetAttempt()
                        snapshot = engine.snapshot()
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 12.dp, vertical = 8.dp),
                )

                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .weight(1f),
                    contentAlignment = Alignment.Center,
                ) {
                    Box(
                        modifier = Modifier
                            .fillMaxWidth()
                            .aspectRatio(16f / 9f)
                            .clip(RoundedCornerShape(8.dp)),
                    ) {
                        GameArenaCanvas(
                            snapshot = snapshot,
                            palette = world.palette,
                            modifier = Modifier.fillMaxSize(),
                        )
                        StatusOverlayPill(
                            banner = snapshot.statusBanner,
                            gravityInverted = snapshot.gravityInverted,
                            controlsReversed = snapshot.controlsReversed,
                            modifier = Modifier
                                .align(Alignment.TopCenter)
                                .padding(top = 10.dp),
                        )
                    }
                }

                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(DevilCrimsonSurface)
                        .padding(horizontal = 18.dp, vertical = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(14.dp),
                ) {
                    Text(
                        text = level.hint,
                        style = MaterialTheme.typography.bodyMedium,
                        color = DevilTextSecondary,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                    )

                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(bottom = 8.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically,
                    ) {
                        DirectionalPad(
                            leftPressed = touchLeft.value,
                            rightPressed = touchRight.value,
                            onDirectionChanged = { l, r ->
                                touchLeft.value = l
                                touchRight.value = r
                            },
                            translucent = false,
                        )
                        JumpPad(
                            pressed = touchJumpHeld.value,
                            onJumpStateChanged = { held, justPressed ->
                                touchJumpHeld.value = held
                                if (justPressed) touchJumpJustPressed.value = true
                            },
                            translucent = false,
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun CompactHudBar(
    level: LevelDefinition,
    sessionDeaths: Int,
    elapsedMs: Long,
    onBack: () -> Unit,
    onRestart: () -> Unit,
    modifier: Modifier = Modifier,
) {
    Surface(
        color = DevilCrimsonSurface.copy(alpha = 0.90f),
        shape = RoundedCornerShape(14.dp),
        modifier = modifier,
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 6.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            IconButton(
                onClick = onBack,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("back_to_hub_button"),
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = stringResource(R.string.game_back_desc),
                    tint = DevilTextPrimary,
                )
            }

            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = "NIV. ${level.levelNumber} · ${level.name}",
                    style = MaterialTheme.typography.titleSmall,
                    color = DevilTextPrimary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                )
                Text(
                    text = String.format(Locale.US, "%.1fs", elapsedMs / 1000f),
                    style = MaterialTheme.typography.labelSmall,
                    color = DevilTextSecondary,
                )
            }

            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(4.dp),
                modifier = Modifier.padding(end = 4.dp),
            ) {
                Icon(
                    imageVector = Icons.Filled.Dangerous,
                    contentDescription = null,
                    tint = DevilEyesOrange,
                    modifier = Modifier.size(16.dp),
                )
                Text(
                    text = "$sessionDeaths",
                    style = MaterialTheme.typography.titleSmall,
                    color = DevilEyesOrange,
                )
            }

            IconButton(
                onClick = onRestart,
                modifier = Modifier
                    .size(48.dp)
                    .testTag("restart_level_button"),
            ) {
                Icon(
                    imageVector = Icons.Filled.Refresh,
                    contentDescription = stringResource(R.string.game_restart_desc),
                    tint = DevilTextPrimary,
                )
            }
        }
    }
}

@Composable
private fun StatusOverlayPill(
    banner: String?,
    gravityInverted: Boolean,
    controlsReversed: Boolean,
    modifier: Modifier = Modifier,
) {
    val activeText = banner ?: when {
        gravityInverted && controlsReversed -> "GRAVITÉ + CONTRÔLES INVERSÉS"
        gravityInverted -> stringResource(R.string.game_gravity_inverted)
        controlsReversed -> stringResource(R.string.game_controls_reversed)
        else -> null
    }
    if (activeText != null) {
        Surface(
            color = DevilCrimsonDark.copy(alpha = 0.85f),
            border = BorderStroke(1.dp, DevilEyesOrange),
            shape = RoundedCornerShape(999.dp),
            modifier = modifier,
        ) {
            Text(
                text = activeText,
                style = MaterialTheme.typography.labelLarge,
                color = DevilEyesOrange,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 14.dp, vertical = 5.dp),
            )
        }
    }
}

@Composable
private fun DirectionalPad(
    leftPressed: Boolean,
    rightPressed: Boolean,
    onDirectionChanged: (left: Boolean, right: Boolean) -> Unit,
    translucent: Boolean,
) {
    val leftDesc = stringResource(R.string.game_left_desc)
    val rightDesc = stringResource(R.string.game_right_desc)

    Row(
        modifier = Modifier
            .width(172.dp)
            .height(76.dp)
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        val halfW = size.width * 0.5f
                        var left = false
                        var right = false
                        for (change in event.changes) {
                            if (change.pressed) {
                                if (change.position.x < halfW) {
                                    left = true
                                } else {
                                    right = true
                                }
                                change.consume()
                            }
                        }
                        onDirectionChanged(left, right)
                    }
                }
            },
        horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Surface(
            color = when {
                leftPressed -> DevilEyesOrange
                translucent -> DevilCrimsonDark.copy(alpha = 0.58f)
                else -> Color(0xFF3E1810)
            },
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.5.dp, if (leftPressed) DevilTextPrimary else DevilEyesOrange.copy(alpha = 0.5f)),
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .semantics { contentDescription = leftDesc }
                .testTag("dpad_left"),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowLeft,
                    contentDescription = leftDesc,
                    tint = if (leftPressed) DevilCrimsonDark else DevilTextPrimary,
                    modifier = Modifier.size(38.dp),
                )
            }
        }

        Surface(
            color = when {
                rightPressed -> DevilEyesOrange
                translucent -> DevilCrimsonDark.copy(alpha = 0.58f)
                else -> Color(0xFF3E1810)
            },
            shape = RoundedCornerShape(18.dp),
            border = BorderStroke(1.5.dp, if (rightPressed) DevilTextPrimary else DevilEyesOrange.copy(alpha = 0.5f)),
            modifier = Modifier
                .weight(1f)
                .fillMaxHeight()
                .semantics { contentDescription = rightDesc }
                .testTag("dpad_right"),
        ) {
            Box(contentAlignment = Alignment.Center) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.KeyboardArrowRight,
                    contentDescription = rightDesc,
                    tint = if (rightPressed) DevilCrimsonDark else DevilTextPrimary,
                    modifier = Modifier.size(38.dp),
                )
            }
        }
    }
}

@Composable
private fun JumpPad(
    pressed: Boolean,
    onJumpStateChanged: (held: Boolean, justPressed: Boolean) -> Unit,
    translucent: Boolean,
) {
    val jumpDesc = stringResource(R.string.game_jump_desc)
    val wasPressedState = remember { mutableStateOf(false) }

    Surface(
        color = when {
            pressed -> DevilEmerald
            translucent -> DevilCrimsonDark.copy(alpha = 0.58f)
            else -> Color(0xFF3E1810)
        },
        shape = CircleShape,
        border = BorderStroke(2.dp, if (pressed) DevilTextPrimary else DevilEyesOrange),
        modifier = Modifier
            .size(84.dp)
            .semantics { contentDescription = jumpDesc }
            .testTag("jump_button")
            .pointerInput(Unit) {
                awaitPointerEventScope {
                    while (true) {
                        val event = awaitPointerEvent()
                        val nowPressed = event.changes.any { it.pressed }
                        event.changes.forEach { if (it.pressed) it.consume() }
                        val justPressed = !wasPressedState.value && nowPressed
                        wasPressedState.value = nowPressed
                        onJumpStateChanged(nowPressed, justPressed)
                    }
                }
            },
    ) {
        Box(contentAlignment = Alignment.Center) {
            Icon(
                imageVector = Icons.Filled.ArrowUpward,
                contentDescription = jumpDesc,
                tint = if (pressed) DevilCrimsonDark else DevilTextPrimary,
                modifier = Modifier.size(36.dp),
            )
        }
    }
}
