package com.example.game

import com.example.audio.SoundEffect
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.max
import kotlin.math.min
import kotlin.math.sin
import kotlin.math.sqrt
import kotlin.random.Random

data class InputState(
    val left: Boolean = false,
    val right: Boolean = false,
    val jumpHeld: Boolean = false,
    val jumpJustPressed: Boolean = false,
)

data class RuntimeBlock(
    val def: BlockDef,
    var x: Float = def.x,
    var y: Float = def.y,
    var w: Float = def.w,
    var h: Float = def.h,
    var visible: Boolean = def.kind != BlockKind.APPEAR_ON_TRIGGER,
    var solid: Boolean = def.kind != BlockKind.APPEAR_ON_TRIGGER && def.phaseGroup == 0,
    var targetX: Float = def.x,
    var targetY: Float = def.y,
    var moveSpeed: Float = def.moveSpeed,
    var loopForward: Boolean = true,
    var crumbleTimer: Float = -1f,
    var crumbled: Boolean = false,
)

data class RuntimeSpike(
    val def: SpikeDef,
    var x: Float = def.x,
    var y: Float = def.y,
    var visible: Boolean = !def.initiallyHidden,
    var targetX: Float = def.x,
    var targetY: Float = def.y,
    var moveSpeed: Float = 240f,
)

data class RuntimeSaw(
    val def: SawDef,
    var x: Float = def.x,
    var y: Float = def.y,
    var active: Boolean = def.initiallyActive,
    var visible: Boolean = !def.initiallyHidden,
    var forward: Boolean = true,
    var angleRad: Float = 0f,
)

data class RuntimeCoin(
    val def: CoinDef,
    var x: Float = def.x,
    var y: Float = def.y,
    var collected: Boolean = false,
    var hazardActive: Boolean = false,
    var vy: Float = 0f,
)

data class RuntimeSpring(
    val def: SpringDef,
    var x: Float = def.x,
    var y: Float = def.y,
    var compressedTimer: Float = 0f,
)

data class RuntimeFakeDoor(
    val def: FakeDoorDef,
    var visible: Boolean = true,
)

data class Particle(
    var x: Float,
    var y: Float,
    var vx: Float,
    var vy: Float,
    var size: Float,
    var life: Float,
    val maxLife: Float,
    val isDark: Boolean = true,
)

enum class GamePhase {
    PLAYING,
    DYING_TRANSITION,
    LEVEL_CLEARED,
}

data class GameSnapshot(
    val level: LevelDefinition,
    val phase: GamePhase,
    val transitionProgress: Float, // 0..1 during chomp/eyes death or win transition
    val playerX: Float,
    val playerY: Float,
    val playerW: Float,
    val playerH: Float,
    val facingRight: Boolean,
    val walkCycle: Float,
    val isGrounded: Boolean,
    val gravityInverted: Boolean,
    val controlsReversed: Boolean,
    val doorX: Float,
    val doorY: Float,
    val doorW: Float,
    val doorH: Float,
    val blocks: List<RuntimeBlock>,
    val spikes: List<RuntimeSpike>,
    val saws: List<RuntimeSaw>,
    val coins: List<RuntimeCoin>,
    val springs: List<RuntimeSpring>,
    val portals: List<PortalDef>,
    val fakeDoors: List<RuntimeFakeDoor>,
    val particles: List<Particle>,
    val elapsedMs: Long,
    val sessionDeaths: Int,
    val jumpPhaseParity: Int,
    val statusBanner: String?,
)

class GameEngine(
    private val onSound: (SoundEffect) -> Unit,
    private val onDeath: () -> Unit,
    private val onLevelCleared: (elapsedMs: Long) -> Unit,
) {
    private lateinit var level: LevelDefinition

    var phase: GamePhase = GamePhase.PLAYING
        private set
    private var transitionTimer = 0f
    private val deathTransitionDuration = 0.68f
    private val clearTransitionDuration = 0.55f

    private var playerX = 0f
    private var playerY = 0f
    private var vx = 0f
    private var vy = 0f
    private var scaleX = 1f
    private var scaleY = 1f
    private var facingRight = true
    private var walkCycle = 0f
    private var isGrounded = false
    private var coyoteTimer = 0f
    private var jumpBufferTimer = 0f
    private var gravityInverted = false
    private var controlsReversed = false
    private var jumpPhaseParity = 0
    private var jumpCount = 0

    private var doorX = 0f
    private var doorY = 0f
    private var doorTargetX = 0f
    private var doorTargetY = 0f
    private var doorSpeed = 300f

    private var elapsedSec = 0f
    private var sessionDeaths = 0
    private var portalCooldown = 0f
    private var statusBanner: String? = null
    private var statusBannerTimer = 0f

    private var blocks = mutableListOf<RuntimeBlock>()
    private var spikes = mutableListOf<RuntimeSpike>()
    private var saws = mutableListOf<RuntimeSaw>()
    private var coins = mutableListOf<RuntimeCoin>()
    private var springs = mutableListOf<RuntimeSpring>()
    private var fakeDoors = mutableListOf<RuntimeFakeDoor>()
    private val firedTriggers = mutableSetOf<String>()
    private val particles = mutableListOf<Particle>()

    private val baseW = 20f
    private val baseH = 30f

    private val currentW: Float get() = baseW * scaleX
    private val currentH: Float get() = baseH * scaleY

    fun loadLevel(def: LevelDefinition, resetSessionDeaths: Boolean = true) {
        level = def
        if (resetSessionDeaths) {
            sessionDeaths = 0
        }
        resetAttempt()
    }

    fun resetAttempt() {
        phase = GamePhase.PLAYING
        transitionTimer = 0f
        scaleX = level.initialScaleX
        scaleY = level.initialScaleY
        playerX = level.spawnX
        playerY = level.spawnY
        vx = 0f
        vy = 0f
        facingRight = true
        walkCycle = 0f
        isGrounded = false
        coyoteTimer = 0f
        jumpBufferTimer = 0f
        gravityInverted = level.initialGravityInverted
        controlsReversed = level.initialControlsReversed
        jumpPhaseParity = 0
        jumpCount = 0
        portalCooldown = 0f
        elapsedSec = 0f
        statusBanner = null
        statusBannerTimer = 0f

        doorX = level.doorX
        doorY = level.doorY
        doorTargetX = level.doorX
        doorTargetY = level.doorY

        blocks = level.blocks.map { RuntimeBlock(it) }.toMutableList()
        spikes = level.spikes.map { RuntimeSpike(it) }.toMutableList()
        saws = level.saws.map { RuntimeSaw(it) }.toMutableList()
        coins = level.coins.map { RuntimeCoin(it) }.toMutableList()
        springs = level.springs.map { RuntimeSpring(it) }.toMutableList()
        fakeDoors = level.fakeDoors.map { RuntimeFakeDoor(it) }.toMutableList()
        firedTriggers.clear()
        particles.clear()
    }

    fun step(rawDt: Float, input: InputState): GameSnapshot {
        val dt = rawDt.coerceIn(0.001f, 0.032f)

        // Update particles regardless of phase
        updateParticles(dt)

        if (statusBannerTimer > 0f) {
            statusBannerTimer -= dt
            if (statusBannerTimer <= 0f) statusBanner = null
        }

        when (phase) {
            GamePhase.DYING_TRANSITION -> {
                transitionTimer += dt
                if (transitionTimer >= deathTransitionDuration) {
                    resetAttempt()
                }
            }
            GamePhase.LEVEL_CLEARED -> {
                transitionTimer += dt
            }
            GamePhase.PLAYING -> {
                val subSteps = 2
                val subDt = dt / subSteps
                var firstSubStep = true
                repeat(subSteps) {
                    val subInput = if (firstSubStep) input else input.copy(jumpJustPressed = false)
                    firstSubStep = false
                    if (phase == GamePhase.PLAYING) {
                        stepPhysics(subDt, subInput)
                    }
                }
            }
        }

        return snapshot()
    }

    private fun stepPhysics(dt: Float, input: InputState) {
        elapsedSec += dt
        if (portalCooldown > 0f) portalCooldown -= dt

        // Evaluate time-based triggers
        for (trig in level.triggers) {
            if (trig.condition == TriggerCondition.DELAY_SECONDS && elapsedSec >= trig.threshold) {
                fireTrigger(trig)
            }
        }

        // Update moving/crumbling blocks
        for (b in blocks) {
            if (b.def.kind == BlockKind.MOVING_LOOP && b.solid) {
                val tx = if (b.loopForward) b.def.moveEndX else b.def.x
                val ty = if (b.loopForward) b.def.moveEndY else b.def.y
                val oldX = b.x
                val oldY = b.y
                val arrived = moveTowardsBlock(b, tx, ty, b.def.moveSpeed, dt)
                val dx = b.x - oldX
                val dy = b.y - oldY
                if (isStandingOn(b)) {
                    playerX += dx
                    playerY += dy
                }
                if (arrived) b.loopForward = !b.loopForward
            } else if (b.x != b.targetX || b.y != b.targetY) {
                val oldX = b.x
                val oldY = b.y
                moveTowardsBlock(b, b.targetX, b.targetY, b.moveSpeed, dt)
                val dx = b.x - oldX
                val dy = b.y - oldY
                if (b.solid && isStandingOn(b)) {
                    playerX += dx
                    playerY += dy
                }
            }

            if (b.def.kind == BlockKind.CRUMBLE && b.crumbleTimer >= 0f && !b.crumbled) {
                b.crumbleTimer -= dt
                if (b.crumbleTimer <= 0f) {
                    b.crumbled = true
                    b.solid = false
                    b.visible = false
                    spawnDust(b.x + b.w / 2f, b.y + b.h / 2f, 8, isDark = false)
                }
            }
        }

        // Update spikes movement
        for (s in spikes) {
            if (s.x != s.targetX || s.y != s.targetY) {
                val dx = s.targetX - s.x
                val dy = s.targetY - s.y
                val dist = sqrt(dx * dx + dy * dy)
                val step = s.moveSpeed * dt
                if (dist <= step) {
                    s.x = s.targetX
                    s.y = s.targetY
                } else {
                    s.x += (dx / dist) * step
                    s.y += (dy / dist) * step
                }
            }
        }

        // Update saws
        for (saw in saws) {
            saw.angleRad += dt * 11f
            if (saw.active && (saw.def.patrolEndX != saw.def.x || saw.def.patrolEndY != saw.def.y)) {
                val tx = if (saw.forward) saw.def.patrolEndX else saw.def.x
                val ty = if (saw.forward) saw.def.patrolEndY else saw.def.y
                val dx = tx - saw.x
                val dy = ty - saw.y
                val dist = sqrt(dx * dx + dy * dy)
                val step = saw.def.speed * dt
                if (dist <= step) {
                    saw.x = tx
                    saw.y = ty
                    if (saw.def.loopPatrol) saw.forward = !saw.forward
                } else {
                    saw.x += (dx / dist) * step
                    saw.y += (dy / dist) * step
                }
            }
        }

        // Update door movement
        if (doorX != doorTargetX || doorY != doorTargetY) {
            val dx = doorTargetX - doorX
            val dy = doorTargetY - doorY
            val dist = sqrt(dx * dx + dy * dy)
            val step = doorSpeed * dt
            if (dist <= step) {
                doorX = doorTargetX
                doorY = doorTargetY
            } else {
                doorX += (dx / dist) * step
                doorY += (dy / dist) * step
            }
        }

        // Update spring animation timers
        for (sp in springs) {
            if (sp.compressedTimer > 0f) sp.compressedTimer = max(0f, sp.compressedTimer - dt)
        }

        // Update falling coin hazards
        for (c in coins) {
            if (c.hazardActive) {
                c.vy += 900f * dt
                c.y += c.vy * dt
            }
        }

        // Player horizontal movement
        val rawDir = (if (input.right) 1f else 0f) - (if (input.left) 1f else 0f)
        val moveDir = if (controlsReversed) -rawDir else rawDir
        val maxSpeed = 285f
        val targetVx = moveDir * maxSpeed
        val accel = if (isGrounded) 2400f else 1700f
        vx = moveTowardsFloat(vx, targetVx, accel * dt)
        if (moveDir != 0f) {
            facingRight = moveDir > 0f
            if (isGrounded) walkCycle += dt * 15f
        } else {
            walkCycle = 0f
        }

        // Coyote & jump buffer
        if (isGrounded) coyoteTimer = 0.085f else coyoteTimer = max(0f, coyoteTimer - dt)
        if (input.jumpJustPressed) jumpBufferTimer = 0.11f else jumpBufferTimer = max(0f, jumpBufferTimer - dt)

        if (jumpBufferTimer > 0f && coyoteTimer > 0f) {
            val jumpStrength = 735f * (if (scaleY > 1.3f) 1.07f else 1f)
            vy = if (gravityInverted) jumpStrength else -jumpStrength
            isGrounded = false
            coyoteTimer = 0f
            jumpBufferTimer = 0f
            jumpCount++
            togglePhaseBlocks()
            onSound(SoundEffect.JUMP)
            spawnDust(playerX + currentW / 2f, if (gravityInverted) playerY else playerY + currentH, 5, isDark = false)

            // Check jump count triggers
            for (trig in level.triggers) {
                if (trig.condition == TriggerCondition.ON_JUMP_COUNT && jumpCount >= trig.threshold.toInt()) {
                    fireTrigger(trig)
                }
            }
        }

        // Variable jump height when button released early
        if (!input.jumpHeld) {
            if (!gravityInverted && vy < -260f) vy += 1400f * dt
            if (gravityInverted && vy > 260f) vy -= 1400f * dt
        }

        // Apply gravity
        val gravity = if (gravityInverted) -1950f else 1950f
        vy = (vy + gravity * dt).coerceIn(-980f, 980f)

        // Move X and resolve solid collisions
        playerX += vx * dt
        resolveHorizontalCollisions()

        // Move Y and resolve solid collisions
        playerY += vy * dt
        isGrounded = false
        resolveVerticalCollisions()

        // Check out of bounds (fell into pit or above ceiling)
        if (playerY > WORLD_HEIGHT + 45f || playerY + currentH < -45f || playerX < -50f || playerX > WORLD_WIDTH + 50f) {
            killPlayer()
            return
        }

        // Evaluate spatial triggers
        for (trig in level.triggers) {
            when (trig.condition) {
                TriggerCondition.PLAYER_ENTER -> {
                    if (rectsOverlap(playerX, playerY, currentW, currentH, trig.x, trig.y, trig.w, trig.h)) {
                        fireTrigger(trig)
                    }
                }
                TriggerCondition.PLAYER_NEAR_DOOR -> {
                    val cx = playerX + currentW / 2f
                    val cy = playerY + currentH / 2f
                    val dcx = doorX + level.doorW / 2f
                    val dcy = doorY + level.doorH / 2f
                    val dist = sqrt((cx - dcx) * (cx - dcx) + (cy - dcy) * (cy - dcy))
                    if (dist <= trig.threshold) {
                        fireTrigger(trig)
                    }
                }
                else -> Unit
            }
        }

        // Check springs
        for (sp in springs) {
            if (rectsOverlap(playerX, playerY, currentW, currentH, sp.x, sp.y - 4f, sp.def.w, sp.def.h + 4f)) {
                val validDir = (!gravityInverted && vy >= 0f) || (gravityInverted && vy <= 0f)
                if (validDir) {
                    vy = if (gravityInverted) -sp.def.bounceVy else sp.def.bounceVy
                    isGrounded = false
                    sp.compressedTimer = 0.16f
                    onSound(SoundEffect.BOUNCE)
                    if (sp.def.shiftXOnBounce != 0f) {
                        sp.x += sp.def.shiftXOnBounce
                    }
                    level.triggers.filter { it.condition == TriggerCondition.ON_SPRING_ID && it.targetId == sp.def.id }
                        .forEach { fireTrigger(it) }
                }
            }
        }

        // Check coins
        for (c in coins) {
            if (!c.collected && circleRectOverlap(c.x, c.y, c.def.radius, playerX, playerY, currentW, currentH)) {
                c.collected = true
                onSound(SoundEffect.COIN)
                spawnDust(c.x, c.y, 7, isDark = false)
                if (c.def.dropAsHazardOnCollect) {
                    c.hazardActive = true
                    c.y -= 28f
                    c.vy = -120f
                }
                level.triggers.filter { it.condition == TriggerCondition.ON_COIN_ID && it.targetId == c.def.id }
                    .forEach { fireTrigger(it) }
            } else if (c.hazardActive && circleRectOverlap(c.x, c.y, c.def.radius * 0.8f, playerX + 2f, playerY + 2f, currentW - 4f, currentH - 4f)) {
                killPlayer()
                return
            }
        }

        // Check portals
        if (portalCooldown <= 0f) {
            for (p in level.portals) {
                if (rectsOverlap(playerX, playerY, currentW, currentH, p.x, p.y, p.size, p.size)) {
                    playerX = p.destX
                    playerY = p.destY
                    vy = 0f
                    portalCooldown = 0.35f
                    if (p.flipGravityOnWarp) {
                        gravityInverted = !gravityInverted
                        onSound(SoundEffect.GRAVITY)
                        showBanner(if (gravityInverted) "GRAVITÉ INVERSÉE" else "GRAVITÉ NORMALE")
                    } else {
                        onSound(SoundEffect.PORTAL)
                    }
                    if (p.reverseControlsOnWarp) {
                        controlsReversed = !controlsReversed
                        showBanner(if (controlsReversed) "CONTRÔLES INVERSÉS" else "CONTRÔLES NORMAUX")
                    }
                    spawnDust(p.x + p.size / 2f, p.y + p.size / 2f, 10, isDark = true)
                    spawnDust(p.destX + currentW / 2f, p.destY + currentH / 2f, 10, isDark = true)
                    level.triggers.filter { it.condition == TriggerCondition.ON_PORTAL_ID && it.targetId == p.id }
                        .forEach { fireTrigger(it) }
                    break
                }
            }
        }

        // Check spikes (forgiving inner hitbox so grazing pixels feels fair)
        for (s in spikes) {
            if (s.visible) {
                val padX = 3f
                val padY = 3f
                if (rectsOverlap(
                        playerX + 2f, playerY + 2f, currentW - 4f, currentH - 4f,
                        s.x + padX, s.y + padY, max(4f, s.def.w - padX * 2f), max(4f, s.def.h - padY * 2f)
                    )
                ) {
                    killPlayer()
                    return
                }
            }
        }

        // Check saws
        for (saw in saws) {
            if (saw.visible) {
                if (circleRectOverlap(saw.x, saw.y, saw.def.radius * 0.82f, playerX + 2f, playerY + 2f, currentW - 4f, currentH - 4f)) {
                    killPlayer()
                    return
                }
            }
        }

        // Check fake doors
        for (fd in fakeDoors) {
            if (fd.visible && rectsOverlap(playerX, playerY, currentW, currentH, fd.def.x + 4f, fd.def.y + 4f, fd.def.w - 8f, fd.def.h - 8f)) {
                if (fd.def.lethalOnTouch) {
                    killPlayer()
                    return
                } else {
                    fd.visible = false
                    onSound(SoundEffect.DOOR_TROLL)
                    spawnDust(fd.def.x + fd.def.w / 2f, fd.def.y + fd.def.h / 2f, 12, isDark = false)
                    showBanner("FAUSSE PORTE !")
                }
            }
        }

        // Check real exit door
        if (rectsOverlap(playerX, playerY, currentW, currentH, doorX + 6f, doorY + 6f, level.doorW - 12f, level.doorH - 8f)) {
            phase = GamePhase.LEVEL_CLEARED
            transitionTimer = 0f
            onSound(SoundEffect.DOOR_WIN)
            onLevelCleared((elapsedSec * 1000f).toLong())
        }
    }

    private fun togglePhaseBlocks() {
        var toggled = false
        for (b in blocks) {
            if (b.def.kind == BlockKind.PHASE_ON_JUMP) {
                b.solid = !b.solid
                toggled = true
            }
        }
        if (toggled) jumpPhaseParity = 1 - jumpPhaseParity
    }

    private fun fireTrigger(trig: TriggerDef) {
        if (!trig.repeatable && firedTriggers.contains(trig.id)) return
        firedTriggers.add(trig.id)
        var playedTrapSound = false
        for (action in trig.actions) {
            when (action) {
                is TrapAction.HideBlock -> {
                    blocks.firstOrNull { it.def.id == action.blockId }?.let {
                        it.solid = false
                        it.visible = false
                        if (!playedTrapSound) { onSound(SoundEffect.TRAP_SPRING); playedTrapSound = true }
                    }
                }
                is TrapAction.ShowBlock -> {
                    blocks.firstOrNull { it.def.id == action.blockId }?.let {
                        it.solid = true
                        it.visible = true
                        if (!playedTrapSound) { onSound(SoundEffect.TRAP_SPRING); playedTrapSound = true }
                    }
                }
                is TrapAction.MoveBlock -> {
                    blocks.firstOrNull { it.def.id == action.blockId }?.let {
                        it.targetX = it.def.x + action.dx
                        it.targetY = it.def.y + action.dy
                        it.moveSpeed = action.speed
                        if (!playedTrapSound) { onSound(SoundEffect.TRAP_SPRING); playedTrapSound = true }
                    }
                }
                is TrapAction.RevealSpike -> {
                    spikes.firstOrNull { it.def.id == action.spikeId }?.let {
                        it.visible = true
                        if (!playedTrapSound) { onSound(SoundEffect.TRAP_SPRING); playedTrapSound = true }
                    }
                }
                is TrapAction.HideSpike -> {
                    spikes.firstOrNull { it.def.id == action.spikeId }?.let {
                        it.visible = false
                    }
                }
                is TrapAction.MoveSpike -> {
                    spikes.firstOrNull { it.def.id == action.spikeId }?.let {
                        it.visible = true
                        it.targetX = it.def.x + action.dx
                        it.targetY = it.def.y + action.dy
                        it.moveSpeed = action.speed
                        if (!playedTrapSound) { onSound(SoundEffect.TRAP_SPRING); playedTrapSound = true }
                    }
                }
                is TrapAction.ActivateSaw -> {
                    saws.firstOrNull { it.def.id == action.sawId }?.let {
                        it.active = true
                        it.visible = true
                        if (!playedTrapSound) { onSound(SoundEffect.TRAP_SPRING); playedTrapSound = true }
                    }
                }
                is TrapAction.MoveDoor -> {
                    doorTargetX = doorX + action.dx
                    doorTargetY = doorY + action.dy
                    doorSpeed = action.speed
                    onSound(SoundEffect.DOOR_TROLL)
                }
                is TrapAction.TeleportDoor -> {
                    spawnDust(doorX + level.doorW / 2f, doorY + level.doorH / 2f, 10, isDark = false)
                    doorX = action.x
                    doorY = action.y
                    doorTargetX = action.x
                    doorTargetY = action.y
                    onSound(SoundEffect.DOOR_TROLL)
                }
                is TrapAction.FlipGravity -> {
                    if (gravityInverted != action.inverted) {
                        gravityInverted = action.inverted
                        onSound(SoundEffect.GRAVITY)
                        showBanner(if (gravityInverted) "GRAVITÉ INVERSÉE !" else "GRAVITÉ NORMALE")
                    }
                }
                is TrapAction.ReverseControls -> {
                    if (controlsReversed != action.reversed) {
                        controlsReversed = action.reversed
                        onSound(SoundEffect.TRAP_SPRING)
                        showBanner(if (controlsReversed) "CONTRÔLES INVERSÉS !" else "CONTRÔLES NORMAUX")
                    }
                }
                is TrapAction.SetPlayerScale -> {
                    val bottom = playerY + currentH
                    scaleX = action.scaleX
                    scaleY = action.scaleY
                    if (!gravityInverted) {
                        playerY = bottom - currentH
                    }
                    onSound(SoundEffect.TRAP_SPRING)
                    showBanner(
                        when {
                            scaleX > 1.4f || scaleY > 1.4f -> "MÉTAMORPHOSE GÉANTE"
                            scaleX < 0.7f -> "MODE MINIATURE"
                            else -> "TAILLE NORMALE"
                        }
                    )
                }
                is TrapAction.HideFakeDoor -> {
                    fakeDoors.firstOrNull { it.def.id == action.fakeDoorId }?.visible = false
                }
            }
        }
    }

    private fun resolveHorizontalCollisions() {
        for (b in blocks) {
            if (!b.solid) continue
            if (rectsOverlap(playerX, playerY, currentW, currentH, b.x, b.y, b.w, b.h)) {
                if (vx > 0f) {
                    playerX = b.x - currentW
                    vx = 0f
                } else if (vx < 0f) {
                    playerX = b.x + b.w
                    vx = 0f
                }
            }
        }
    }

    private fun resolveVerticalCollisions() {
        for (b in blocks) {
            if (!b.solid) continue
            if (rectsOverlap(playerX, playerY, currentW, currentH, b.x, b.y, b.w, b.h)) {
                if (vy > 0f) {
                    playerY = b.y - currentH
                    vy = 0f
                    if (!gravityInverted) {
                        isGrounded = true
                        onPlayerLandedOnBlock(b)
                    }
                } else if (vy < 0f) {
                    playerY = b.y + b.h
                    vy = 0f
                    if (gravityInverted) {
                        isGrounded = true
                        onPlayerLandedOnBlock(b)
                    }
                }
            }
        }
    }

    private fun onPlayerLandedOnBlock(b: RuntimeBlock) {
        if (b.def.kind == BlockKind.FALSE_FLOOR) {
            b.solid = false
            b.visible = false
            onSound(SoundEffect.TRAP_SPRING)
            spawnDust(b.x + b.w / 2f, b.y + b.h / 2f, 8, isDark = false)
        } else if (b.def.kind == BlockKind.CRUMBLE && b.crumbleTimer < 0f) {
            b.crumbleTimer = b.def.crumbleDelaySec
        }
    }

    private fun isStandingOn(b: RuntimeBlock): Boolean {
        val horizontalOverlap = playerX + currentW > b.x + 1f && playerX < b.x + b.w - 1f
        if (!horizontalOverlap) return false
        return if (!gravityInverted) {
            abs((playerY + currentH) - b.y) < 3f
        } else {
            abs(playerY - (b.y + b.h)) < 3f
        }
    }

    private fun killPlayer() {
        if (phase != GamePhase.PLAYING) return
        phase = GamePhase.DYING_TRANSITION
        transitionTimer = 0f
        sessionDeaths++
        spawnDust(playerX + currentW / 2f, playerY + currentH / 2f, 16, isDark = true)
        onSound(SoundEffect.DEATH)
        onDeath()
    }

    private fun showBanner(text: String) {
        statusBanner = text
        statusBannerTimer = 1.6f
    }

    private fun spawnDust(cx: Float, cy: Float, count: Int, isDark: Boolean) {
        repeat(count) {
            val angle = Random.nextFloat() * (2f * PI.toFloat())
            val speed = 60f + Random.nextFloat() * 190f
            val life = 0.25f + Random.nextFloat() * 0.3f
            particles.add(
                Particle(
                    x = cx,
                    y = cy,
                    vx = cos(angle) * speed,
                    vy = sin(angle) * speed - 40f,
                    size = 3f + Random.nextFloat() * 4f,
                    life = life,
                    maxLife = life,
                    isDark = isDark,
                )
            )
        }
    }

    private fun updateParticles(dt: Float) {
        val iter = particles.iterator()
        while (iter.hasNext()) {
            val p = iter.next()
            p.x += p.vx * dt
            p.y += p.vy * dt
            p.vy += 450f * dt
            p.life -= dt
            if (p.life <= 0f) iter.remove()
        }
    }

    private fun moveTowardsBlock(b: RuntimeBlock, tx: Float, ty: Float, speed: Float, dt: Float): Boolean {
        val dx = tx - b.x
        val dy = ty - b.y
        val dist = sqrt(dx * dx + dy * dy)
        val step = speed * dt
        return if (dist <= step) {
            b.x = tx
            b.y = ty
            true
        } else {
            b.x += (dx / dist) * step
            b.y += (dy / dist) * step
            false
        }
    }

    private fun moveTowardsFloat(current: Float, target: Float, maxDelta: Float): Float {
        return when {
            abs(target - current) <= maxDelta -> target
            target > current -> current + maxDelta
            else -> current - maxDelta
        }
    }

    private fun rectsOverlap(ax: Float, ay: Float, aw: Float, ah: Float, bx: Float, by: Float, bw: Float, bh: Float): Boolean {
        return ax < bx + bw && ax + aw > bx && ay < by + bh && ay + ah > by
    }

    private fun circleRectOverlap(cx: Float, cy: Float, r: Float, rx: Float, ry: Float, rw: Float, rh: Float): Boolean {
        val closestX = cx.coerceIn(rx, rx + rw)
        val closestY = cy.coerceIn(ry, ry + rh)
        val dx = cx - closestX
        val dy = cy - closestY
        return (dx * dx + dy * dy) <= r * r
    }

    fun snapshot(): GameSnapshot {
        val tProg = when (phase) {
            GamePhase.DYING_TRANSITION -> (transitionTimer / deathTransitionDuration).coerceIn(0f, 1f)
            GamePhase.LEVEL_CLEARED -> (transitionTimer / clearTransitionDuration).coerceIn(0f, 1f)
            GamePhase.PLAYING -> 0f
        }
        return GameSnapshot(
            level = level,
            phase = phase,
            transitionProgress = tProg,
            playerX = playerX,
            playerY = playerY,
            playerW = currentW,
            playerH = currentH,
            facingRight = facingRight,
            walkCycle = walkCycle,
            isGrounded = isGrounded,
            gravityInverted = gravityInverted,
            controlsReversed = controlsReversed,
            doorX = doorX,
            doorY = doorY,
            doorW = level.doorW,
            doorH = level.doorH,
            blocks = blocks.toList(),
            spikes = spikes.toList(),
            saws = saws.toList(),
            coins = coins.toList(),
            springs = springs.toList(),
            portals = level.portals,
            fakeDoors = fakeDoors.toList(),
            particles = particles.toList(),
            elapsedMs = (elapsedSec * 1000f).toLong(),
            sessionDeaths = sessionDeaths,
            jumpPhaseParity = jumpPhaseParity,
            statusBanner = statusBanner,
        )
    }
}
