package com.example.data

import android.content.Context
import com.example.R
import com.example.game.LevelDefinition
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await

class GameRepository(
    private val db: FirebaseFirestore,
) {
    constructor(context: Context) : this(
        FirebaseFirestore.getInstance(context.getString(R.string.firestore_database_id))
    )

    fun observeUserProfile(userId: String): Flow<UserProfile?> = callbackFlow {
        val docRef = db.collection("users").document(userId)
        val registration = docRef.addSnapshotListener { snapshot, error ->
            if (error != null) {
                handleFirestoreError(error, OperationType.GET, "users/$userId")
                close(error)
                return@addSnapshotListener
            }
            if (snapshot != null && snapshot.exists()) {
                val profile = snapshot.toObject(
                    UserProfile::class.java,
                    DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                )
                trySend(profile)
            } else {
                trySend(null)
            }
        }
        awaitClose { registration.remove() }
    }

    fun observeLevelProgress(userId: String): Flow<Map<String, LevelProgress>> = callbackFlow {
        val colRef = db.collection("users").document(userId).collection("level_progress")
        val registration = colRef.addSnapshotListener { snapshot, error ->
            if (error != null) {
                handleFirestoreError(error, OperationType.LIST, "users/$userId/level_progress")
                close(error)
                return@addSnapshotListener
            }
            val map = snapshot?.documents
                ?.mapNotNull { doc ->
                    doc.toObject(
                        LevelProgress::class.java,
                        DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
                    )
                }
                ?.associateBy { it.levelId.ifEmpty { it.id } }
                ?: emptyMap()
            trySend(map)
        }
        awaitClose { registration.remove() }
    }

    suspend fun ensureUserProfile(userId: String, displayName: String?): Result<Unit> {
        val path = "users/$userId"
        return try {
            val docRef = db.collection("users").document(userId)
            val existing = docRef.get().await()
            if (!existing.exists()) {
                val cleanName = (displayName?.trim().takeUnless { it.isNullOrEmpty() } ?: "Joueur")
                    .take(50)
                val payload = mapOf(
                    "userId" to userId,
                    "displayName" to cleanName,
                    "totalDeaths" to 0,
                    "levelsCompleted" to 0,
                    "soundEnabled" to true,
                    "hapticsEnabled" to true,
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
                docRef.set(payload).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, path)
            Result.failure(e)
        }
    }

    suspend fun updatePreferences(
        userId: String,
        soundEnabled: Boolean,
        hapticsEnabled: Boolean,
    ): Result<Unit> {
        val path = "users/$userId"
        return try {
            db.collection("users").document(userId).update(
                mapOf(
                    "soundEnabled" to soundEnabled,
                    "hapticsEnabled" to hapticsEnabled,
                    "updatedAt" to FieldValue.serverTimestamp(),
                )
            ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, path)
            Result.failure(e)
        }
    }

    suspend fun recordDeath(userId: String, level: LevelDefinition): Result<Unit> {
        val progPath = "users/$userId/level_progress/${level.id}"
        return try {
            val userRef = db.collection("users").document(userId)
            val progRef = userRef.collection("level_progress").document(level.id)
            db.runTransaction { tx ->
                val userSnap = tx.get(userRef)
                val progSnap = tx.get(progRef)

                if (!progSnap.exists()) {
                    tx.set(
                        progRef,
                        mapOf(
                            "levelId" to level.id,
                            "worldId" to level.worldId,
                            "levelNumber" to level.levelNumber,
                            "completed" to false,
                            "deaths" to 1,
                            "bestDeaths" to 0,
                            "bestTimeMs" to 0L,
                            "attempts" to 1,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    )
                } else {
                    val oldDeaths = (progSnap.getLong("deaths") ?: 0L).toInt()
                    val oldAttempts = (progSnap.getLong("attempts") ?: 0L).toInt()
                    tx.update(
                        progRef,
                        mapOf(
                            "deaths" to (oldDeaths + 1).coerceAtMost(1_000_000),
                            "attempts" to (oldAttempts + 1).coerceAtMost(1_000_000),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    )
                }

                if (userSnap.exists()) {
                    val oldTotalDeaths = (userSnap.getLong("totalDeaths") ?: 0L).toInt()
                    val levelsCompleted = (userSnap.getLong("levelsCompleted") ?: 0L).toInt()
                    tx.update(
                        userRef,
                        mapOf(
                            "totalDeaths" to (oldTotalDeaths + 1).coerceAtMost(1_000_000),
                            "levelsCompleted" to levelsCompleted.coerceIn(0, 200),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    )
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, progPath)
            Result.failure(e)
        }
    }

    suspend fun recordLevelClear(
        userId: String,
        level: LevelDefinition,
        elapsedMs: Long,
        sessionDeaths: Int,
    ): Result<Unit> {
        val progPath = "users/$userId/level_progress/${level.id}"
        return try {
            val userRef = db.collection("users").document(userId)
            val progRef = userRef.collection("level_progress").document(level.id)
            val clampedTime = elapsedMs.coerceIn(1L, 36_000_000L)
            val clampedSessionDeaths = sessionDeaths.coerceIn(0, 1_000_000)

            db.runTransaction { tx ->
                val userSnap = tx.get(userRef)
                val progSnap = tx.get(progRef)
                val wasCompleted: Boolean

                if (!progSnap.exists()) {
                    wasCompleted = false
                    tx.set(
                        progRef,
                        mapOf(
                            "levelId" to level.id,
                            "worldId" to level.worldId,
                            "levelNumber" to level.levelNumber,
                            "completed" to true,
                            "deaths" to clampedSessionDeaths,
                            "bestDeaths" to clampedSessionDeaths,
                            "bestTimeMs" to clampedTime,
                            "attempts" to 1,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    )
                } else {
                    wasCompleted = progSnap.getBoolean("completed") ?: false
                    val oldDeaths = (progSnap.getLong("deaths") ?: 0L).toInt()
                    val oldBestDeaths = (progSnap.getLong("bestDeaths") ?: 0L).toInt()
                    val oldBestTime = progSnap.getLong("bestTimeMs") ?: 0L
                    val oldAttempts = (progSnap.getLong("attempts") ?: 0L).toInt()

                    val newBestDeaths = if (!wasCompleted) {
                        clampedSessionDeaths
                    } else {
                        minOf(oldBestDeaths, clampedSessionDeaths)
                    }
                    val newBestTime = if (!wasCompleted || oldBestTime <= 0L) {
                        clampedTime
                    } else {
                        minOf(oldBestTime, clampedTime)
                    }

                    tx.update(
                        progRef,
                        mapOf(
                            "completed" to true,
                            "deaths" to oldDeaths.coerceIn(0, 1_000_000),
                            "bestDeaths" to newBestDeaths.coerceIn(0, 1_000_000),
                            "bestTimeMs" to newBestTime.coerceIn(0L, 36_000_000L),
                            "attempts" to (oldAttempts + 1).coerceAtMost(1_000_000),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    )
                }

                if (userSnap.exists() && !wasCompleted) {
                    val oldTotalDeaths = (userSnap.getLong("totalDeaths") ?: 0L).toInt()
                    val oldLevelsCompleted = (userSnap.getLong("levelsCompleted") ?: 0L).toInt()
                    tx.update(
                        userRef,
                        mapOf(
                            "totalDeaths" to oldTotalDeaths.coerceIn(0, 1_000_000),
                            "levelsCompleted" to (oldLevelsCompleted + 1).coerceAtMost(200),
                            "updatedAt" to FieldValue.serverTimestamp(),
                        )
                    )
                }
            }.await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, progPath)
            Result.failure(e)
        }
    }
}
