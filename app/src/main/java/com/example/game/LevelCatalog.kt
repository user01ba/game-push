package com.example.game

object LevelCatalog {
    val worlds: List<WorldDefinition> by lazy {
        buildWorldsPart1() + buildWorldsPart2()
    }

    val allLevels: List<LevelDefinition> by lazy {
        worlds.flatMap { it.levels }
    }

    fun getWorldForLevel(level: LevelDefinition): WorldDefinition {
        return worlds.first { it.id == level.worldId }
    }

    fun getLevelById(id: String): LevelDefinition? {
        return allLevels.firstOrNull { it.id == id }
    }

    fun getNextLevel(current: LevelDefinition): LevelDefinition? {
        val idx = allLevels.indexOfFirst { it.id == current.id }
        return if (idx >= 0 && idx + 1 < allLevels.size) allLevels[idx + 1] else null
    }
}
