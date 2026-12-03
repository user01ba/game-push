package com.example.data

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId
    val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val totalDeaths: Int = 0,
    val levelsCompleted: Int = 0,
    val soundEnabled: Boolean = true,
    val hapticsEnabled: Boolean = true,
    @ServerTimestamp
    val createdAt: Timestamp? = null,
    @ServerTimestamp
    val updatedAt: Timestamp? = null,
)

@Keep
@IgnoreExtraProperties
data class LevelProgress(
    @DocumentId
    val id: String = "",
    val levelId: String = "",
    val worldId: String = "",
    val levelNumber: Int = 1,
    val completed: Boolean = false,
    val deaths: Int = 0,
    val bestDeaths: Int = 0,
    val bestTimeMs: Long = 0L,
    val attempts: Int = 0,
    @ServerTimestamp
    val createdAt: Timestamp? = null,
    @ServerTimestamp
    val updatedAt: Timestamp? = null,
)
