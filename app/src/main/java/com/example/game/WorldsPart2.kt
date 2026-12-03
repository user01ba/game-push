package com.example.game

import androidx.compose.ui.graphics.Color

fun buildWorldsPart2(): List<WorldDefinition> = listOf(
    world4SawsAndMorphs(),
    world5InvertedHell(),
)

private fun world4SawsAndMorphs(): WorldDefinition {
    val palette = WorldPalette(
        wallColor = Color(0xFF6B2A14),
        arenaColor = Color(0xFFE07A48),
        hazardColor = Color(0xFF471808),
        accentColor = Color(0xFFFFAB91),
        doorFrameColor = Color(0xFF6D747C),
        doorInnerColor = Color(0xFFD9E0E6),
    )

    val l10 = LevelDefinition(
        id = "level_10",
        worldId = "world_4",
        levelNumber = 10,
        name = "La Scie Géante",
        hint = "Courez quand la porte vous trahit !",
        complexityStars = 4,
        spawnX = 95f,
        spawnY = 365f,
        doorX = 830f,
        doorY = 361f,
        blocks = listOf(
            BlockDef("w_top", 0f, 0f, 960f, 80f),
            BlockDef("w_left", 0f, 0f, 50f, 540f),
            BlockDef("w_right", 910f, 0f, 50f, 540f),
            BlockDef("f1", 50f, 405f, 340f, 135f),
            BlockDef("f_pit", 390f, 405f, 95f, 135f),
            BlockDef("f2", 485f, 405f, 425f, 135f),
        ),
        spikes = listOf(
            SpikeDef("sp1", 260f, 391f, 44f, 14f, SpikeDir.UP),
            SpikeDef("sp2", 620f, 391f, 44f, 14f, SpikeDir.UP),
        ),
        saws = listOf(
            SawDef(
                id = "giant_saw",
                x = 1040f,
                y = 335f,
                radius = 120f,
                patrolEndX = 165f,
                patrolEndY = 335f,
                speed = 235f,
                initiallyActive = false,
                initiallyHidden = true,
                loopPatrol = false,
            )
        ),
        triggers = listOf(
            TriggerDef(
                id = "t_giant_chase",
                condition = TriggerCondition.PLAYER_NEAR_DOOR,
                threshold = 100f,
                actions = listOf(
                    TrapAction.TeleportDoor(88f, 361f),
                    TrapAction.ActivateSaw("giant_saw"),
                    TrapAction.HideBlock("f_pit"),
                )
            )
        ),
    )

    val l11 = LevelDefinition(
        id = "level_11",
        worldId = "world_4",
        levelNumber = 11,
        name = "Géant & Miniature",
        hint = "Adaptez votre taille aux obstacles.",
        complexityStars = 4,
        spawnX = 90f,
        spawnY = 385f,
        doorX = 830f,
        doorY = 236f,
        blocks = listOf(
            BlockDef("w_top", 0f, 0f, 960f, 70f),
            BlockDef("w_left", 0f, 0f, 50f, 540f),
            BlockDef("w_right", 910f, 0f, 50f, 540f),
            BlockDef("f_low", 50f, 425f, 290f, 115f),
            BlockDef("f_high", 340f, 280f, 570f, 260f),
            // Low ceiling block creating a tight 34-unit crawl tunnel for mini mode
            BlockDef("tunnel_roof", 560f, 150f, 150f, 94f),
        ),
        spikes = listOf(
            SpikeDef("sp_roof_under", 560f, 244f, 150f, 12f, SpikeDir.DOWN),
            SpikeDef("sp_before_ledge", 285f, 411f, 42f, 14f, SpikeDir.UP, initiallyHidden = true),
        ),
        triggers = listOf(
            TriggerDef(
                id = "t_giant",
                x = 180f, y = 300f, w = 55f, h = 125f,
                actions = listOf(
                    TrapAction.SetPlayerScale(1.45f, 1.85f),
                    TrapAction.RevealSpike("sp_before_ledge"),
                )
            ),
            TriggerDef(
                id = "t_mini",
                x = 435f, y = 170f, w = 65f, h = 110f,
                actions = listOf(TrapAction.SetPlayerScale(0.65f, 0.65f))
            ),
            TriggerDef(
                id = "t_normal",
                x = 740f, y = 170f, w = 50f, h = 110f,
                actions = listOf(TrapAction.SetPlayerScale(1f, 1f))
            ),
        ),
    )

    val l12 = LevelDefinition(
        id = "level_12",
        worldId = "world_4",
        levelNumber = 12,
        name = "Danse des Lames",
        hint = "Scies rotatives, phase et porte sauteuse.",
        complexityStars = 5,
        spawnX = 90f,
        spawnY = 365f,
        doorX = 830f,
        doorY = 361f,
        blocks = listOf(
            BlockDef("w_top", 0f, 0f, 960f, 65f),
            BlockDef("w_left", 0f, 0f, 50f, 540f),
            BlockDef("w_right", 910f, 0f, 50f, 540f),
            BlockDef("f_start", 50f, 405f, 165f, 135f),
            BlockDef("ph1", 245f, 365f, 95f, 24f, kind = BlockKind.PHASE_ON_JUMP, phaseGroup = 1),
            BlockDef("mid_solid", 390f, 345f, 145f, 26f),
            BlockDef("ph2", 585f, 365f, 95f, 24f, kind = BlockKind.PHASE_ON_JUMP, phaseGroup = 0),
            BlockDef("f_end", 725f, 405f, 185f, 135f),
            BlockDef("upper_goal", 765f, 245f, 145f, 24f, kind = BlockKind.APPEAR_ON_TRIGGER),
            BlockDef("f_bot", 215f, 495f, 510f, 45f),
        ),
        spikes = listOf(
            SpikeDef("sp_bot", 215f, 481f, 510f, 14f, SpikeDir.UP),
        ),
        saws = listOf(
            SawDef("saw1", 310f, 255f, radius = 24f, patrolEndX = 310f, patrolEndY = 435f, speed = 155f),
            SawDef("saw2", 635f, 435f, radius = 24f, patrolEndX = 635f, patrolEndY = 235f, speed = 165f),
        ),
        springs = listOf(
            SpringDef("spr_end", 735f, 393f, 38f, 12f, bounceVy = -900f),
        ),
        triggers = listOf(
            TriggerDef(
                id = "t_door_jump",
                condition = TriggerCondition.PLAYER_NEAR_DOOR,
                threshold = 95f,
                actions = listOf(
                    TrapAction.ShowBlock("upper_goal"),
                    TrapAction.MoveDoor(0f, -160f, speed = 380f),
                )
            )
        ),
    )

    return WorldDefinition(
        id = "world_4",
        number = 4,
        title = "Scies & Métamorphoses",
        subtitle = "Lames géantes & transformations",
        palette = palette,
        levels = listOf(l10, l11, l12),
    )
}

private fun world5InvertedHell(): WorldDefinition {
    val palette = WorldPalette(
        wallColor = Color(0xFF4D1E10),
        arenaColor = Color(0xFFED9C72),
        hazardColor = Color(0xFF331107),
        accentColor = Color(0xFFFFD180),
        doorFrameColor = Color(0xFF697077),
        doorInnerColor = Color(0xFFD7DEE5),
    )

    val l13 = LevelDefinition(
        id = "level_13",
        worldId = "world_5",
        levelNumber = 13,
        name = "Plafond Mortel",
        hint = "Le haut devient le bas. Sautez vers l'abîme !",
        complexityStars = 4,
        spawnX = 95f,
        spawnY = 84f,
        doorX = 825f,
        doorY = 396f,
        initialGravityInverted = true,
        blocks = listOf(
            BlockDef("w_top", 0f, 0f, 960f, 80f),
            BlockDef("w_left", 0f, 0f, 50f, 540f),
            BlockDef("w_right", 910f, 0f, 50f, 540f),
            BlockDef("f_bot", 50f, 440f, 860f, 100f),
            BlockDef("ceil_gap_blocker", 425f, 80f, 35f, 145f),
            BlockDef("mid_plat", 480f, 290f, 140f, 24f),
        ),
        spikes = listOf(
            SpikeDef("sp_c1", 250f, 80f, 50f, 14f, SpikeDir.DOWN),
            SpikeDef("sp_f1", 340f, 426f, 90f, 14f, SpikeDir.UP),
            SpikeDef("sp_f2", 680f, 426f, 55f, 14f, SpikeDir.UP),
        ),
        portals = listOf(
            PortalDef("p_flip", x = 535f, y = 86f, destX = 535f, destY = 250f, flipGravityOnWarp = true),
        ),
        saws = listOf(
            SawDef("saw_floor", 610f, 395f, radius = 22f, patrolEndX = 780f, patrolEndY = 395f, speed = 150f),
        ),
    )

    val l14 = LevelDefinition(
        id = "level_14",
        worldId = "world_5",
        levelNumber = 14,
        name = "Miroir Mental",
        hint = "Gauche est droite, droite est gauche.",
        complexityStars = 5,
        spawnX = 835f,
        spawnY = 365f,
        doorX = 95f,
        doorY = 126f,
        initialControlsReversed = true,
        blocks = listOf(
            BlockDef("w_top", 0f, 0f, 960f, 65f),
            BlockDef("w_left", 0f, 0f, 50f, 540f),
            BlockDef("w_right", 910f, 0f, 50f, 540f),
            BlockDef("f_start", 730f, 405f, 180f, 135f),
            BlockDef("i1", 565f, 355f, 110f, 24f),
            BlockDef("i2", 385f, 305f, 110f, 24f),
            BlockDef("i3", 215f, 245f, 110f, 24f),
            BlockDef("f_goal", 50f, 170f, 140f, 26f),
            BlockDef("f_pit", 50f, 495f, 680f, 45f),
        ),
        spikes = listOf(
            SpikeDef("sp_pit", 50f, 481f, 680f, 14f, SpikeDir.UP),
            SpikeDef("sp_i2", 425f, 291f, 32f, 14f, SpikeDir.UP, initiallyHidden = true),
        ),
        saws = listOf(
            SawDef("saw_guard", 350f, 165f, radius = 24f, patrolEndX = 350f, patrolEndY = 385f, speed = 155f),
        ),
        triggers = listOf(
            TriggerDef(
                id = "t_i2",
                x = 375f, y = 200f, w = 70f, h = 110f,
                actions = listOf(TrapAction.RevealSpike("sp_i2"))
            )
        ),
    )

    val l15 = LevelDefinition(
        id = "level_15",
        worldId = "world_5",
        levelNumber = 15,
        name = "Le Sanctuaire Final",
        hint = "Toutes les ruses du Diable en une seule épreuve.",
        complexityStars = 5,
        spawnX = 90f,
        spawnY = 365f,
        doorX = 825f,
        doorY = 361f,
        isFinaleDoor = true,
        blocks = listOf(
            BlockDef("w_top", 0f, 0f, 960f, 65f),
            BlockDef("w_left", 0f, 0f, 50f, 540f),
            BlockDef("w_right", 910f, 0f, 50f, 540f),
            BlockDef("f_start", 50f, 405f, 155f, 135f),
            BlockDef("ph1", 235f, 365f, 85f, 24f, kind = BlockKind.PHASE_ON_JUMP, phaseGroup = 1),
            BlockDef("mid_a", 365f, 325f, 100f, 24f),
            // Ceiling runway for inverted gravity section
            BlockDef("ceil_ledge", 350f, 155f, 340f, 24f),
            // Drop down bridge after second portal
            BlockDef("crumble_1", 650f, 345f, 85f, 24f, kind = BlockKind.CRUMBLE, crumbleDelaySec = 0.28f),
            BlockDef("f_end", 775f, 405f, 135f, 135f),
            BlockDef("f_bot", 205f, 495f, 570f, 45f),
        ),
        spikes = listOf(
            SpikeDef("sp_bot", 205f, 481f, 570f, 14f, SpikeDir.UP),
            SpikeDef("sp_ceil", 505f, 65f, 44f, 14f, SpikeDir.DOWN),
            SpikeDef("sp_end_trap", 785f, 391f, 34f, 14f, SpikeDir.UP, initiallyHidden = true),
        ),
        saws = listOf(
            SawDef("saw_upper", 450f, 112f, radius = 22f, patrolEndX = 635f, patrolEndY = 112f, speed = 155f),
        ),
        portals = listOf(
            PortalDef("p_inv", 400f, 286f, destX = 365f, destY = 74f, flipGravityOnWarp = true),
            PortalDef("p_rest", 645f, 74f, destX = 675f, destY = 295f, flipGravityOnWarp = true),
        ),
        triggers = listOf(
            TriggerDef(
                id = "t_finale_dodge",
                condition = TriggerCondition.PLAYER_NEAR_DOOR,
                threshold = 75f,
                actions = listOf(
                    TrapAction.MoveDoor(-30f, 0f, speed = 260f),
                    TrapAction.RevealSpike("sp_end_trap"),
                )
            )
        ),
    )

    return WorldDefinition(
        id = "world_5",
        number = 5,
        title = "L'Enfer Inversé",
        subtitle = "Gravité inversée, contrôles miroirs & final",
        palette = palette,
        levels = listOf(l13, l14, l15),
    )
}
