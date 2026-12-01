package com.example.data.local

import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "legal_chunks")
data class LegalChunkEntity(
    @PrimaryKey val chunkId: String,
    val codeName: String,
    val lawNumber: String,
    val article: String,
    val fuero: String,
    val title: String,
    val text: String,
    val officialUrl: String,
    val isUserDocument: Boolean,
    val vectorSerialized: String,
    val createdAtMillis: Long = System.currentTimeMillis()
)

@Entity(tableName = "offline_cases")
data class OfflineCaseEntity(
    @PrimaryKey val caseId: String,
    val userId: String,
    val expedienteNumero: String,
    val caratula: String,
    val fuero: String,
    val juzgado: String,
    val circunscripcion: String,
    val estado: String,
    val encryptedNotes: String,
    val updatedAtMillis: Long
)

@Entity(tableName = "offline_tasks")
data class OfflineTaskEntity(
    @PrimaryKey val taskId: String,
    val userId: String,
    val titulo: String,
    val detalle: String,
    val categoria: String,
    val fuero: String,
    val dueEpochMillis: Long,
    val completedFlag: Boolean,
    val voiceCreatedFlag: Boolean,
    val calendarSyncedFlag: Boolean,
    val updatedAtMillis: Long
)

@Entity(tableName = "offline_sync_ops")
data class OfflineSyncOpEntity(
    @PrimaryKey(autoGenerate = true) val opId: Long = 0,
    val userId: String,
    val entityType: String, // "TASK_CREATE", "TASK_TOGGLE", "CASE_CREATE"
    val entityId: String,
    val payloadJson: String,
    val createdAtMillis: Long = System.currentTimeMillis()
)
