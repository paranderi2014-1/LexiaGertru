package com.example.data.remote

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

@Keep
@IgnoreExtraProperties
data class UserProfile(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val email: String? = null,
    val role: String = "ABOGADO",
    val matriculaCsj: String? = null,
    val biometricLockEnabled: Boolean = false,
    val themeMode: String = "AUTO",
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LegalCase(
    @DocumentId val id: String = "",
    val userId: String = "",
    val expedienteNumero: String = "",
    val caratula: String = "",
    val fuero: String = "CIVIL",
    val juzgado: String = "",
    val circunscripcion: String = "Capital",
    val estado: String = "ACTIVO",
    val encryptedNotes: String? = null,
    val e2eProtected: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class LegalTask(
    @DocumentId val id: String = "",
    val userId: String = "",
    val titulo: String = "",
    val detalle: String? = null,
    val categoria: String = "TAREA",
    val fuero: String = "GENERAL",
    val dueEpochMillis: Long = System.currentTimeMillis(),
    val completedFlag: Boolean = false,
    val voiceCreatedFlag: Boolean = false,
    val calendarSyncedFlag: Boolean = false,
    val caseId: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatThread(
    @DocumentId val id: String = "",
    val userId: String = "",
    val titulo: String = "Consulta Jurídica",
    val legalScope: String = "Legislación Paraguaya General",
    val contextSummary: String? = null,
    val messageCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ChatMessage(
    @DocumentId val id: String = "",
    val userId: String = "",
    val sender: String = "USER",
    val text: String = "",
    val modelUsed: String? = null,
    val citations: List<String> = emptyList(),
    val verifiedFlag: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class SavedCitation(
    @DocumentId val id: String = "",
    val userId: String = "",
    val leyNumero: String = "",
    val articulo: String = "",
    val fuero: String = "CIVIL",
    val resumen: String = "",
    val sourceUrl: String? = null,
    val personalNoteEncrypted: String? = null,
    @ServerTimestamp val createdAt: Timestamp? = null
)
