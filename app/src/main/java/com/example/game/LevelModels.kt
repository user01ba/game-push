package com.example.game

import androidx.compose.ui.graphics.Color

const val WORLD_WIDTH = 960f
const val WORLD_HEIGHT = 540f

data class WorldPalette(
    val wallColor: Color,
    val arenaColor: Color,
    val hazardColor: Color,
    val accentColor: Color,
    val doorFrameColor: Color,
    val doorInnerColor: Color,
)

data class WorldDefinition(
    val id: String,
    val number: Int,
    val title: String,
    val subtitle: String,
    val palette: WorldPalette,
    val levels: List<LevelDefinition>,
)

enum class BlockKind {
    SOLID,
    FALSE_FLOOR,
    APPEAR_ON_TRIGGER,
    CRUMBLE,
    MOVING_LOOP,
    PHASE_ON_JUMP,
}

data class BlockDef(
    val id: String,
    val x: Float,
    val y: Float,
    val w: Float,
    val h: Float,
    val kind: BlockKind = BlockKind.SOLID,
    val moveEndX: Float = x,
    val moveEndY: Float = y,
    val moveSpeed: Float = 140f,
    val phaseGroup: Int = 0, // 0 = starts solid, 1 = starts ghost
    val crumbleDelaySec: Float = 0.22f,
)

enum class SpikeDir {
    UP, DOWN, LEFT, RIGHT
}

data class SpikeDef(
    val id: String,
    val x: Float,
    val y: Float,
    val w: Float,
    val h: Float,
    val dir: SpikeDir = SpikeDir.UP,
    val initiallyHidden: Boolean = false,
)

data class SawDef(
    val id: String,
    val x: Float,
    val y: Float,
    val radius: Float,
    val patrolEndX: Float = x,
    val patrolEndY: Float = y,
    val speed: Float = 160f,
    val initiallyActive: Boolean = true,
    val initiallyHidden: Boolean = false,
    val loopPatrol: Boolean = true,
)

data class CoinDef(
    val id: String,
    val x: Float,
    val y: Float,
    val radius: Float = 10f,
    val dropAsHazardOnCollect: Boolean = false,
)

data class SpringDef(
    val id: String,
    val x: Float,
    val y: Float,
    val w: Float = 36f,
    val h: Float = 12f,
    val bounceVy: Float = -940f,
    val shiftXOnBounce: Float = 0f,
)

data class PortalDef(
    val id: String,
    val x: Float,
    val y: Float,
    val size: Float = 34f,
    val destX: Float,
    val destY: Float,
    val flipGravityOnWarp: Boolean = false,
    val reverseControlsOnWarp: Boolean = false,
)

data class FakeDoorDef(
    val id: String,
    val x: Float,
    val y: Float,
    val w: Float = 34f,
    val h: Float = 44f,
    val lethalOnTouch: Boolean = false,
)

sealed interface TrapAction {
    data class HideBlock(val blockId: String) : TrapAction
    data class ShowBlock(val blockId: String) : TrapAction
    data class MoveBlock(val blockId: String, val dx: Float, val dy: Float, val speed: Float = 260f) : TrapAction
    data class RevealSpike(val spikeId: String) : TrapAction
    data class HideSpike(val spikeId: String) : TrapAction
    data class MoveSpike(val spikeId: String, val dx: Float, val dy: Float, val speed: Float = 240f) : TrapAction
    data class ActivateSaw(val sawId: String) : TrapAction
    data class MoveDoor(val dx: Float, val dy: Float, val speed: Float = 320f) : TrapAction
    data class TeleportDoor(val x: Float, val y: Float) : TrapAction
    data class FlipGravity(val inverted: Boolean) : TrapAction
    data class ReverseControls(val reversed: Boolean) : TrapAction
    data class SetPlayerScale(val scaleX: Float, val scaleY: Float) : TrapAction
    data class HideFakeDoor(val fakeDoorId: String) : TrapAction
}

enum class TriggerCondition {
    PLAYER_ENTER,
    PLAYER_NEAR_DOOR,
    ON_COIN_ID,
    ON_SPRING_ID,
    ON_PORTAL_ID,
    ON_JUMP_COUNT,
    DELAY_SECONDS,
}

data class TriggerDef(
    val id: String,
    val condition: TriggerCondition = TriggerCondition.PLAYER_ENTER,
    val x: Float = 0f,
    val y: Float = 0f,
    val w: Float = 0f,
    val h: Float = 0f,
    val targetId: String = "",
    val threshold: Float = 0f,
    val actions: List<TrapAction>,
    val repeatable: Boolean = false,
)

data class LevelDefinition(
    val id: String,
    val worldId: String,
    val levelNumber: Int,
    val name: String,
    val hint: String,
    val complexityStars: Int, // 1..5
    val spawnX: Float,
    val spawnY: Float,
    val doorX: Float,
    val doorY: Float,
    val doorW: Float = 34f,
    val doorH: Float = 44f,
    val isFinaleDoor: Boolean = false,
    val initialGravityInverted: Boolean = false,
    val initialControlsReversed: Boolean = false,
    val initialScaleX: Float = 1f,
    val initialScaleY: Float = 1f,
    val blocks: List<BlockDef>,
    val spikes: List<SpikeDef> = emptyList(),
    val saws: List<SawDef> = emptyList(),
    val coins: List<CoinDef> = emptyList(),
    val springs: List<SpringDef> = emptyList(),
    val portals: List<PortalDef> = emptyList(),
    val fakeDoors: List<FakeDoorDef> = emptyList(),
    val triggers: List<TriggerDef> = emptyList(),
)
