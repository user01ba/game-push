package com.example

import com.example.game.BlockKind
import com.example.game.GameEngine
import com.example.game.GamePhase
import com.example.game.InputState
import com.example.game.LevelCatalog
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class ExampleUnitTest {
    @Test
    fun levelCatalog_has15ValidLevelsAcross5Worlds() {
        val worlds = LevelCatalog.worlds
        val levels = LevelCatalog.allLevels
        assertEquals(5, worlds.size)
        assertEquals(15, levels.size)

        val idRegex = Regex("^[a-zA-Z0-9_-]+$")
        val seenIds = mutableSetOf<String>()
        levels.forEachIndexed { idx, lvl ->
            assertTrue("Invalid level id ${lvl.id}", idRegex.matches(lvl.id))
            assertTrue("Duplicate level id ${lvl.id}", seenIds.add(lvl.id))
            assertEquals(idx + 1, lvl.levelNumber)
        }
        assertTrue(levels.last().isFinaleDoor)
    }

    @Test
    fun gameEngine_stepsPhysicsAndTogglesPhaseBlocksOnJump() {
        val engine = GameEngine(
            onSound = {},
            onDeath = {},
            onLevelCleared = {},
        )
        val phaseLevel = LevelCatalog.allLevels.first { lvl ->
            lvl.blocks.any { it.kind == BlockKind.PHASE_ON_JUMP }
        }
        engine.loadLevel(phaseLevel)

        // Step a few frames to settle on ground
        repeat(15) {
            engine.step(0.016f, InputState())
        }
        val beforeJump = engine.snapshot()
        assertEquals(GamePhase.PLAYING, beforeJump.phase)
        assertTrue(beforeJump.isGrounded)

        // Jump and step
        val afterJump = engine.step(0.016f, InputState(right = true, jumpHeld = true, jumpJustPressed = true))
        assertEquals(1, afterJump.jumpPhaseParity)
        assertTrue(afterJump.playerY < beforeJump.playerY)
    }
}
