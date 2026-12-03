package com.example.game

import androidx.compose.ui.graphics.Color

fun buildWorldsPart1(): List<WorldDefinition> = listOf(
    world1GoldenPits(),
    world2CursedGold(),
    world3PortalAbyss(),
)

private fun world1GoldenPits(): WorldDefinition {
    val palette = WorldPalette(
        wallColor = Color(0xFFA86800),
        arenaColor = Color(0xFFF2B441),
        hazardColor = Color(0xFF8C4E00),
        accentColor = Color(0xFFFFE082),
        doorFrameColor = Color(0xFF707880),
        doorInnerColor = Color(0xFFC8D0D8),
    )

    val l1 = LevelDefinition(
        id = "level_01",
        worldId = "world_1",
        levelNumber = 1,
        name = "Faux Départ",
        hint = "Ne faites jamais confiance au sol.",
        complexityStars = 1,
        spawnX = 95f,
        spawnY = 350f,
        doorX = 825f,
        doorY = 346f,
        blocks = listOf(
            BlockDef("w_top", 0f, 0f, 960f, 90f),
            BlockDef("w_left", 0f, 0f, 50f, 540f),
            BlockDef("w_right", 910f, 0f, 50f, 540f),
            BlockDef("f_start", 50f, 390f, 270f, 150f),
            BlockDef("f_pit1", 320f, 390f, 100f, 150f),
            BlockDef("f_mid", 420f, 390f, 230f, 150f),
            BlockDef("f_pit2", 650f, 390f, 95f, 150f),
            BlockDef("f_end", 745f, 390f, 165f, 150f),
        ),
        spikes = listOf(
            SpikeDef("sp_ceil", 510f, 90f, 70f, 18f, SpikeDir.DOWN, initiallyHidden = true),
        ),
        triggers = listOf(
            TriggerDef(
                id = "t_pit1",
                x = 285f, y = 260f, w = 60f, h = 140f,
                actions = listOf(TrapAction.HideBlock("f_pit1"))
            ),
            TriggerDef(
                id = "t_ceil",
                x = 490f, y = 240f, w = 80f, h = 150f,
                actions = listOf(
                    TrapAction.RevealSpike("sp_ceil"),
                    TrapAction.MoveSpike("sp_ceil", 0f, 240f, speed = 380f),
                )
            ),
            TriggerDef(
                id = "t_pit2",
                x = 620f, y = 250f, w = 55f, h = 140f,
                actions = listOf(TrapAction.HideBlock("f_pit2"))
            ),
        ),
    )

    val l2 = LevelDefinition(
        id = "level_02",
        worldId = "world_1",
        levelNumber = 2,
        name = "La Porte Farceuse",
        hint = "Parfois, l'arrivée préfère fuir.",
        complexityStars = 2,
        spawnX = 95f,
        spawnY = 350f,
        doorX = 825f,
        doorY = 346f,
        blocks = listOf(
            BlockDef("w_top", 0f, 0f, 960f, 95f),
            BlockDef("w_left", 0f, 0f, 50f, 540f),
            BlockDef("w_right", 910f, 0f, 50f, 540f),
            BlockDef("f_main", 50f, 390f, 860f, 150f),
            BlockDef("wall_mid", 455f, 230f, 40f, 75f, kind = BlockKind.APPEAR_ON_TRIGGER),
        ),
        spikes = listOf(
            SpikeDef("sp1", 260f, 376f, 44f, 14f, SpikeDir.UP),
            SpikeDef("sp2", 520f, 376f, 44f, 14f, SpikeDir.UP),
            SpikeDef("sp_trap", 715f, 376f, 48f, 14f, SpikeDir.UP, initiallyHidden = true),
            SpikeDef("sp_return", 385f, 376f, 42f, 14f, SpikeDir.UP, initiallyHidden = true),
        ),
        triggers = listOf(
            TriggerDef(
                id = "t_door_flee",
                condition = TriggerCondition.PLAYER_NEAR_DOOR,
                threshold = 95f,
                actions = listOf(
                    TrapAction.TeleportDoor(92f, 346f),
                    TrapAction.RevealSpike("sp_trap"),
                    TrapAction.RevealSpike("sp_return"),
                    TrapAction.ShowBlock("wall_mid"),
                )
            )
        ),
    )

    val l3 = LevelDefinition(
        id = "level_03",
        worldId = "world_1",
        levelNumber = 3,
        name = "Escalier Rétrograde",
        hint = "Montez vite, tout s'effondre derrière vous.",
        complexityStars = 3,
        spawnX = 85f,
        spawnY = 385f,
        doorX = 820f,
        doorY = 126f,
        blocks = listOf(
            BlockDef("w_top", 0f, 0f, 960f, 65f),
            BlockDef("w_left", 0f, 0f, 50f, 540f),
            BlockDef("w_right", 910f, 0f, 50f, 540f),
            BlockDef("f_start", 50f, 430f, 175f, 110f),
            BlockDef("s1", 230f, 375f, 95f, 26f, kind = BlockKind.CRUMBLE, crumbleDelaySec = 0.25f),
            BlockDef("s2", 355f, 315f, 95f, 26f, kind = BlockKind.CRUMBLE, crumbleDelaySec = 0.25f),
            BlockDef("s3", 480f, 255f, 95f, 26f, kind = BlockKind.CRUMBLE, crumbleDelaySec = 0.22f),
            BlockDef("s4", 605f, 195f, 95f, 26f, kind = BlockKind.FALSE_FLOOR),
            BlockDef("rescue", 605f, 255f, 105f, 24f, kind = BlockKind.APPEAR_ON_TRIGGER),
            BlockDef("f_goal", 765f, 170f, 145f, 370f),
            BlockDef("f_floor_spike_base", 225f, 500f, 540f, 40f),
        ),
        spikes = listOf(
            SpikeDef("sp_bot", 225f, 486f, 540f, 14f, SpikeDir.UP),
            SpikeDef("sp_ceil_drop", 625f, 65f, 65f, 16f, SpikeDir.DOWN, initiallyHidden = true),
        ),
        triggers = listOf(
            TriggerDef(
                id = "t_reveal_rescue",
                x = 580f, y = 110f, w = 135f, h = 135f,
                actions = listOf(
                    TrapAction.ShowBlock("rescue"),
                    TrapAction.RevealSpike("sp_ceil_drop"),
                )
            )
        ),
    )

    return WorldDefinition(
        id = "world_1",
        number = 1,
        title = "Les Fosses Dorées",
        subtitle = "Sols traîtres & portes farceuses",
        palette = palette,
        levels = listOf(l1, l2, l3),
    )
}

private fun world2CursedGold(): WorldDefinition {
    val palette = WorldPalette(
        wallColor = Color(0xFFB84C00),
        arenaColor = Color(0xFFFFA53B),
        hazardColor = Color(0xFF7D2D00),
        accentColor = Color(0xFFFFD54F),
        doorFrameColor = Color(0xFF6B7280),
        doorInnerColor = Color(0xFFD1D5DB),
    )

    val l4 = LevelDefinition(
        id = "level_04",
        worldId = "world_2",
        levelNumber = 4,
        name = "L'Appât Doré",
        hint = "Chaque pièce a un prix.",
        complexityStars = 2,
        spawnX = 90f,
        spawnY = 335f,
        doorX = 830f,
        doorY = 331f,
        blocks = listOf(
            BlockDef("w_top", 0f, 0f, 960f, 80f),
            BlockDef("w_left", 0f, 0f, 50f, 540f),
            BlockDef("w_right", 910f, 0f, 50f, 540f),
            BlockDef("f_left", 50f, 375f, 210f, 165f),
            BlockDef("f_bridge", 260f, 375f, 430f, 40f),
            BlockDef("f_right", 690f, 375f, 220f, 165f),
            BlockDef("f_save", 515f, 325f, 95f, 22f, kind = BlockKind.APPEAR_ON_TRIGGER),
        ),
        coins = listOf(
            CoinDef("c1", 310f, 340f),
            CoinDef("c2", 370f, 340f),
            CoinDef("c3", 430f, 340f),
            CoinDef("c4", 490f, 340f),
            CoinDef("c5", 550f, 340f),
            CoinDef("c6", 610f, 340f),
        ),
        springs = listOf(
            SpringDef("sp_hidden", 275f, 363f, 40f, 12f, bounceVy = -840f),
        ),
        spikes = listOf(
            SpikeDef("sp_door", 740f, 361f, 44f, 14f, SpikeDir.UP, initiallyHidden = true),
        ),
        triggers = listOf(
            TriggerDef(
                id = "t_c2",
                condition = TriggerCondition.ON_COIN_ID,
                targetId = "c2",
                actions = listOf(
                    TrapAction.HideBlock("f_bridge"),
                    TrapAction.ShowBlock("f_save"),
                )
            ),
            TriggerDef(
                id = "t_c5",
                condition = TriggerCondition.ON_COIN_ID,
                targetId = "c5",
                actions = listOf(TrapAction.RevealSpike("sp_door"))
            ),
        ),
    )

    val l5 = LevelDefinition(
        id = "level_05",
        worldId = "world_2",
        levelNumber = 5,
        name = "Ressorts Nerveux",
        hint = "Le rebond peut vous envoyer droit au plafond.",
        complexityStars = 3,
        spawnX = 85f,
        spawnY = 375f,
        doorX = 835f,
        doorY = 176f,
        blocks = listOf(
            BlockDef("w_top", 0f, 0f, 960f, 70f),
            BlockDef("w_left", 0f, 0f, 50f, 540f),
            BlockDef("w_right", 910f, 0f, 50f, 540f),
            BlockDef("f_start", 50f, 415f, 195f, 125f),
            BlockDef("f_pit_base", 245f, 480f, 515f, 60f),
            BlockDef("p1", 340f, 345f, 80f, 24f),
            BlockDef("p2", 520f, 310f, 85f, 24f),
            BlockDef("p_move", 630f, 250f, 85f, 22f, kind = BlockKind.MOVING_LOOP, moveEndX = 630f, moveEndY = 340f, moveSpeed = 115f),
            BlockDef("f_goal", 760f, 220f, 150f, 320f),
        ),
        spikes = listOf(
            SpikeDef("sp_pit", 245f, 466f, 515f, 14f, SpikeDir.UP),
            SpikeDef("sp_ceil1", 190f, 70f, 130f, 18f, SpikeDir.DOWN),
            SpikeDef("sp_ceil2", 495f, 70f, 110f, 18f, SpikeDir.DOWN),
        ),
        springs = listOf(
            SpringDef("spr1", 195f, 403f, 40f, 12f, bounceVy = -830f, shiftXOnBounce = -45f),
            SpringDef("spr2", 360f, 333f, 40f, 12f, bounceVy = -820f, shiftXOnBounce = 35f),
            SpringDef("spr3", 542f, 298f, 40f, 12f, bounceVy = -830f),
        ),
    )

    val l6 = LevelDefinition(
        id = "level_06",
        worldId = "world_2",
        levelNumber = 6,
        name = "Pluie Infernale",
        hint = "Les pièces tombent et la sortie s'envole.",
        complexityStars = 3,
        spawnX = 90f,
        spawnY = 365f,
        doorX = 825f,
        doorY = 361f,
        blocks = listOf(
            BlockDef("w_top", 0f, 0f, 960f, 70f),
            BlockDef("w_left", 0f, 0f, 50f, 540f),
            BlockDef("w_right", 910f, 0f, 50f, 540f),
            BlockDef("f_start", 50f, 405f, 230f, 135f),
            BlockDef("i1", 320f, 385f, 75f, 24f, kind = BlockKind.CRUMBLE, crumbleDelaySec = 0.25f),
            BlockDef("i2", 455f, 365f, 75f, 24f, kind = BlockKind.CRUMBLE, crumbleDelaySec = 0.25f),
            BlockDef("i3", 590f, 385f, 75f, 24f, kind = BlockKind.CRUMBLE, crumbleDelaySec = 0.25f),
            BlockDef("f_end", 715f, 405f, 195f, 135f),
            BlockDef("balcony", 760f, 245f, 150f, 24f, kind = BlockKind.APPEAR_ON_TRIGGER),
            BlockDef("f_bottom", 280f, 495f, 435f, 45f),
        ),
        coins = listOf(
            CoinDef("hc1", 357f, 345f, dropAsHazardOnCollect = true),
            CoinDef("hc2", 492f, 325f, dropAsHazardOnCollect = true),
            CoinDef("hc3", 627f, 345f, dropAsHazardOnCollect = true),
        ),
        spikes = listOf(
            SpikeDef("sp_bot", 280f, 481f, 435f, 14f, SpikeDir.UP),
            SpikeDef("sp_end", 745f, 391f, 48f, 14f, SpikeDir.UP, initiallyHidden = true),
        ),
        springs = listOf(
            SpringDef("sp_balcony", 722f, 393f, 38f, 12f, bounceVy = -890f),
        ),
        triggers = listOf(
            TriggerDef(
                id = "t_balcony",
                condition = TriggerCondition.PLAYER_NEAR_DOOR,
                threshold = 100f,
                actions = listOf(
                    TrapAction.ShowBlock("balcony"),
                    TrapAction.MoveDoor(0f, -160f, speed = 380f),
                    TrapAction.RevealSpike("sp_end"),
                )
            )
        ),
    )

    return WorldDefinition(
        id = "world_2",
        number = 2,
        title = "L'Or Maudit",
        subtitle = "Pièces piégées & ressorts capricieux",
        palette = palette,
        levels = listOf(l4, l5, l6),
    )
}

private fun world3PortalAbyss(): WorldDefinition {
    val palette = WorldPalette(
        wallColor = Color(0xFF9C3815),
        arenaColor = Color(0xFFEA8E65),
        hazardColor = Color(0xFF681E07),
        accentColor = Color(0xFFFFCCBC),
        doorFrameColor = Color(0xFF6A7078),
        doorInnerColor = Color(0xFFD5DCE4),
    )

    val l7 = LevelDefinition(
        id = "level_07",
        worldId = "world_3",
        levelNumber = 7,
        name = "Boucle Dimensionnelle",
        hint = "Les portails ne mènent pas toujours en lieu sûr.",
        complexityStars = 3,
        spawnX = 95f,
        spawnY = 365f,
        doorX = 825f,
        doorY = 146f,
        blocks = listOf(
            BlockDef("w_top", 0f, 0f, 960f, 65f),
            BlockDef("w_left", 0f, 0f, 50f, 540f),
            BlockDef("w_right", 910f, 0f, 50f, 540f),
            BlockDef("f_bot_l", 50f, 405f, 280f, 135f),
            BlockDef("f_bot_r", 490f, 405f, 220f, 135f),
            BlockDef("f_top_l", 140f, 190f, 240f, 28f),
            BlockDef("f_top_r", 670f, 190f, 240f, 28f),
            BlockDef("f_pit", 330f, 495f, 580f, 45f),
        ),
        spikes = listOf(
            SpikeDef("sp_pit", 330f, 481f, 580f, 14f, SpikeDir.UP),
            SpikeDef("sp_top_trap", 730f, 176f, 46f, 14f, SpikeDir.UP, initiallyHidden = true),
        ),
        portals = listOf(
            PortalDef("p1", x = 250f, y = 368f, destX = 515f, destY = 270f),
            PortalDef("p2", x = 655f, y = 368f, destX = 165f, destY = 148f),
            PortalDef("p3", x = 330f, y = 152f, destX = 685f, destY = 148f),
        ),
        triggers = listOf(
            TriggerDef(
                id = "t_p3_spike",
                condition = TriggerCondition.ON_PORTAL_ID,
                targetId = "p3",
                actions = listOf(TrapAction.RevealSpike("sp_top_trap"))
            )
        ),
    )

    val l8 = LevelDefinition(
        id = "level_08",
        worldId = "world_3",
        levelNumber = 8,
        name = "Sauts en Phase",
        hint = "Chaque saut bascule les blocs fantômes.",
        complexityStars = 4,
        spawnX = 90f,
        spawnY = 365f,
        doorX = 825f,
        doorY = 156f,
        blocks = listOf(
            BlockDef("w_top", 0f, 0f, 960f, 65f),
            BlockDef("w_left", 0f, 0f, 50f, 540f),
            BlockDef("w_right", 910f, 0f, 50f, 540f),
            BlockDef("f_start", 50f, 405f, 180f, 135f),
            BlockDef("ph1", 265f, 365f, 90f, 24f, kind = BlockKind.PHASE_ON_JUMP, phaseGroup = 1),
            BlockDef("ph2", 405f, 315f, 90f, 24f, kind = BlockKind.PHASE_ON_JUMP, phaseGroup = 0),
            BlockDef("ph3", 545f, 265f, 90f, 24f, kind = BlockKind.PHASE_ON_JUMP, phaseGroup = 1),
            BlockDef("ph4", 685f, 215f, 90f, 24f, kind = BlockKind.PHASE_ON_JUMP, phaseGroup = 0),
            BlockDef("f_goal", 800f, 200f, 110f, 340f),
            BlockDef("f_bot", 230f, 495f, 570f, 45f),
        ),
        spikes = listOf(
            SpikeDef("sp_bot", 230f, 481f, 570f, 14f, SpikeDir.UP),
            SpikeDef("sp_ceiling", 520f, 65f, 110f, 18f, SpikeDir.DOWN),
        ),
    )

    val l9 = LevelDefinition(
        id = "level_09",
        worldId = "world_3",
        levelNumber = 9,
        name = "Le Labyrinthe Trompeur",
        hint = "Deux portes, une seule vous laissera passer.",
        complexityStars = 4,
        spawnX = 90f,
        spawnY = 370f,
        doorX = 115f,
        doorY = 116f,
        blocks = listOf(
            BlockDef("w_top", 0f, 0f, 960f, 60f),
            BlockDef("w_left", 0f, 0f, 50f, 540f),
            BlockDef("w_right", 910f, 0f, 50f, 540f),
            BlockDef("f_bot", 50f, 410f, 860f, 130f),
            BlockDef("mid_floor", 190f, 275f, 590f, 26f),
            BlockDef("top_ledge", 50f, 160f, 190f, 26f),
            BlockDef("top_right", 720f, 165f, 190f, 26f),
            BlockDef("ph_a", 340f, 165f, 95f, 24f, kind = BlockKind.PHASE_ON_JUMP, phaseGroup = 1),
            BlockDef("ph_b", 510f, 165f, 95f, 24f, kind = BlockKind.PHASE_ON_JUMP, phaseGroup = 0),
        ),
        fakeDoors = listOf(
            FakeDoorDef("fd1", 830f, 366f, lethalOnTouch = false),
        ),
        spikes = listOf(
            SpikeDef("sp_b1", 330f, 396f, 55f, 14f, SpikeDir.UP),
            SpikeDef("sp_b2", 590f, 396f, 55f, 14f, SpikeDir.UP),
            SpikeDef("sp_mid", 450f, 261f, 55f, 14f, SpikeDir.UP),
        ),
        portals = listOf(
            PortalDef("p_up", 755f, 373f, destX = 765f, destY = 124f),
            PortalDef("p_trap", 215f, 236f, destX = 105f, destY = 365f),
        ),
    )

    return WorldDefinition(
        id = "world_3",
        number = 3,
        title = "L'Abîme des Portails",
        subtitle = "Téléporteurs & blocs en phase",
        palette = palette,
        levels = listOf(l7, l8, l9),
    )
}
