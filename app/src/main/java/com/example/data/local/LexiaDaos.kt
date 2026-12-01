package com.example.data.local

import androidx.room.Dao
import androidx.room.Insert
import androidx.room.OnConflictStrategy
import androidx.room.Query
import kotlinx.coroutines.flow.Flow

@Dao
interface LegalChunkDao {
    @Query("SELECT * FROM legal_chunks ORDER BY isUserDocument DESC, createdAtMillis ASC")
    fun observeAllChunks(): Flow<List<LegalChunkEntity>>

    @Query("SELECT * FROM legal_chunks")
    suspend fun getAllChunksSnapshot(): List<LegalChunkEntity>

    @Query("SELECT COUNT(*) FROM legal_chunks")
    suspend fun countChunks(): Int

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertChunks(chunks: List<LegalChunkEntity>)

    @Query("DELETE FROM legal_chunks WHERE isUserDocument = 1 AND chunkId = :chunkId")
    suspend fun deleteUserChunk(chunkId: String)
}

@Dao
interface OfflineCaseDao {
    @Query("SELECT * FROM offline_cases WHERE userId = :userId ORDER BY updatedAtMillis DESC")
    fun observeCases(userId: String): Flow<List<OfflineCaseEntity>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(cases: List<OfflineCaseEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(item: OfflineCaseEntity)
}

@Dao
interface OfflineTaskDao {
    @Query("SELECT * FROM offline_tasks WHERE userId = :userId ORDER BY dueEpochMillis ASC")
    fun observeTasks(userId: String): Flow<List<OfflineTaskEntity>>

    @Query("SELECT * FROM offline_tasks WHERE userId = :userId AND completedFlag = 0 ORDER BY dueEpochMillis ASC LIMIT 1")
    suspend fun getNextPendingTask(userId: String): OfflineTaskEntity?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsertAll(tasks: List<OfflineTaskEntity>)

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun upsert(task: OfflineTaskEntity)
}

@Dao
interface OfflineSyncDao {
    @Query("SELECT * FROM offline_sync_ops WHERE userId = :userId ORDER BY createdAtMillis ASC")
    suspend fun getPendingOps(userId: String): List<OfflineSyncOpEntity>

    @Query("SELECT COUNT(*) FROM offline_sync_ops WHERE userId = :userId")
    fun observePendingCount(userId: String): Flow<Int>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun enqueue(op: OfflineSyncOpEntity)

    @Query("DELETE FROM offline_sync_ops WHERE opId = :opId")
    suspend fun removeOp(opId: Long)
}
