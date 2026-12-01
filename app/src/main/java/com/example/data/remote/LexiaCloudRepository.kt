package com.example.data.remote

import android.content.Context
import com.example.R
import com.example.data.local.LexiaDatabase
import com.example.data.local.OfflineCaseEntity
import com.example.data.local.OfflineSyncOpEntity
import com.example.data.local.OfflineTaskEntity
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import org.json.JSONObject
import java.util.UUID

class LexiaCloudRepository(
    private val db: FirebaseFirestore,
    private val localDb: LexiaDatabase,
    private val auth: FirebaseAuth = Firebase.auth
) {
    constructor(context: Context) : this(
        db = FirebaseFirestore.getInstance(
            context.applicationContext.getString(R.string.firestore_database_id)
        ),
        localDb = LexiaDatabase.getInstance(context.applicationContext)
    )

    private fun requireUid(expectedUid: String? = null): String {
        val uid = auth.currentUser?.uid
            ?: throw IllegalStateException("Debe iniciar sesión con Google para operar en la nube.")
        if (expectedUid != null) {
            check(uid == expectedUid) { "Cambio de cuenta detectado; operación cancelada." }
        }
        return uid
    }

    // --- USER PROFILE ---
    fun observeUserProfile(userId: String): Flow<UserProfile?> =
        db.collection("users").document(userId)
            .snapshots()
            .map { snap -> snap.toObject(UserProfile::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE) }

    suspend fun ensureUserProfile(
        userId: String,
        displayName: String,
        email: String?
    ): Result<Unit> {
        val docPath = "users/$userId"
        return try {
            val uid = requireUid(userId)
            val docRef = db.collection("users").document(uid)
            val existing = docRef.get().await()
            val safeName = displayName.trim().ifBlank { "Profesional LexIA" }.take(100)
            if (!existing.exists()) {
                val payload = mapOf(
                    "userId" to uid,
                    "displayName" to safeName,
                    "email" to email?.take(160),
                    "role" to "ABOGADO",
                    "biometricLockEnabled" to false,
                    "themeMode" to "AUTO",
                    "createdAt" to FieldValue.serverTimestamp(),
                    "updatedAt" to FieldValue.serverTimestamp()
                ).filterValues { it != null }
                docRef.set(payload).await()
            } else {
                docRef.update(
                    mapOf(
                        "displayName" to safeName,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            }
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.WRITE, docPath)
            Result.failure(e)
        }
    }

    suspend fun updateProfileSettings(
        userId: String,
        role: String,
        matriculaCsj: String?,
        biometricLockEnabled: Boolean,
        themeMode: String
    ): Result<Unit> {
        val docPath = "users/$userId"
        return try {
            val uid = requireUid(userId)
            val safeRole = if (role in listOf("ABOGADO", "ESTUDIANTE", "CIUDADANO")) role else "ABOGADO"
            val safeTheme = if (themeMode in listOf("AUTO", "LIGHT", "DARK")) themeMode else "AUTO"
            val updates = mutableMapOf<String, Any>(
                "role" to safeRole,
                "biometricLockEnabled" to biometricLockEnabled,
                "themeMode" to safeTheme,
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!matriculaCsj.isNullOrBlank()) {
                updates["matriculaCsj"] = matriculaCsj.trim().take(40)
            }
            db.collection("users").document(uid).update(updates).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    // --- CASES (EXPEDIENTES) ---
    fun observeCases(userId: String): Flow<List<LegalCase>> =
        db.collection("users").document(userId).collection("cases")
            .orderBy("updatedAt", Query.Direction.DESCENDING)
            .snapshots()
            .map { snap ->
                snap.toObjects(LegalCase::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }

    suspend fun cacheCasesLocally(userId: String, cases: List<LegalCase>) {
        val entities = cases.map { c ->
            OfflineCaseEntity(
                caseId = c.id,
                userId = userId,
                expedienteNumero = c.expedienteNumero,
                caratula = c.caratula,
                fuero = c.fuero,
                juzgado = c.juzgado,
                circunscripcion = c.circunscripcion,
                estado = c.estado,
                encryptedNotes = c.encryptedNotes.orEmpty(),
                updatedAtMillis = c.updatedAt?.toDate()?.time ?: System.currentTimeMillis()
            )
        }
        localDb.offlineCaseDao().upsertAll(entities)
    }

    fun observeOfflineCases(userId: String): Flow<List<OfflineCaseEntity>> =
        localDb.offlineCaseDao().observeCases(userId)

    suspend fun createCase(
        userId: String,
        expedienteNumero: String,
        caratula: String,
        fuero: String,
        juzgado: String,
        circunscripcion: String,
        estado: String,
        encryptedNotes: String?,
        isOnline: Boolean
    ): Result<String> {
        val caseId = "case_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        val docPath = "users/$userId/cases/$caseId"
        val safeExp = expedienteNumero.trim().ifBlank { "S/N" }.take(60)
        val safeCaratula = caratula.trim().ifBlank { "Causa sin carátula" }.take(240)
        val safeFuero = if (fuero in listOf("CONSTITUCIONAL", "CIVIL", "PENAL", "LABORAL", "NINEZ", "ADMINISTRATIVO")) fuero else "CIVIL"
        val safeJuzgado = juzgado.trim().ifBlank { "Juzgado de 1ra Instancia" }.take(160)
        val safeCirc = circunscripcion.trim().ifBlank { "Capital" }.take(100)
        val safeEstado = if (estado in listOf("ACTIVO", "EN_TRAMITE", "SENTENCIA", "ARCHIVADO")) estado else "ACTIVO"
        val safeNotes = encryptedNotes?.take(8000)?.ifBlank { null }

        // Siempre guardar en Room primero (Offline-first)
        localDb.offlineCaseDao().upsert(
            OfflineCaseEntity(
                caseId = caseId,
                userId = userId,
                expedienteNumero = safeExp,
                caratula = safeCaratula,
                fuero = safeFuero,
                juzgado = safeJuzgado,
                circunscripcion = safeCirc,
                estado = safeEstado,
                encryptedNotes = safeNotes.orEmpty(),
                updatedAtMillis = System.currentTimeMillis()
            )
        )

        if (!isOnline) {
            val json = JSONObject().apply {
                put("expedienteNumero", safeExp)
                put("caratula", safeCaratula)
                put("fuero", safeFuero)
                put("juzgado", safeJuzgado)
                put("circunscripcion", safeCirc)
                put("estado", safeEstado)
                if (safeNotes != null) put("encryptedNotes", safeNotes)
            }.toString()
            localDb.offlineSyncDao().enqueue(
                OfflineSyncOpEntity(
                    userId = userId,
                    entityType = "CASE_CREATE",
                    entityId = caseId,
                    payloadJson = json
                )
            )
            return Result.success(caseId)
        }

        return try {
            val uid = requireUid(userId)
            val payload = mapOf(
                "userId" to uid,
                "expedienteNumero" to safeExp,
                "caratula" to safeCaratula,
                "fuero" to safeFuero,
                "juzgado" to safeJuzgado,
                "circunscripcion" to safeCirc,
                "estado" to safeEstado,
                "encryptedNotes" to safeNotes,
                "e2eProtected" to true,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            db.collection("users").document(uid).collection("cases").document(caseId).set(payload).await()
            Result.success(caseId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    // --- TASKS (TAREAS POR VOZ, PLAZOS, AUDIENCIAS) ---
    fun observeTasks(userId: String): Flow<List<LegalTask>> =
        db.collection("users").document(userId).collection("tasks")
            .orderBy("dueEpochMillis", Query.Direction.ASCENDING)
            .snapshots()
            .map { snap ->
                snap.toObjects(LegalTask::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }

    suspend fun cacheTasksLocally(userId: String, tasks: List<LegalTask>) {
        val entities = tasks.map { t ->
            OfflineTaskEntity(
                taskId = t.id,
                userId = userId,
                titulo = t.titulo,
                detalle = t.detalle.orEmpty(),
                categoria = t.categoria,
                fuero = t.fuero,
                dueEpochMillis = t.dueEpochMillis,
                completedFlag = t.completedFlag,
                voiceCreatedFlag = t.voiceCreatedFlag,
                calendarSyncedFlag = t.calendarSyncedFlag,
                updatedAtMillis = t.updatedAt?.toDate()?.time ?: System.currentTimeMillis()
            )
        }
        localDb.offlineTaskDao().upsertAll(entities)
    }

    fun observeOfflineTasks(userId: String): Flow<List<OfflineTaskEntity>> =
        localDb.offlineTaskDao().observeTasks(userId)

    fun observePendingSyncCount(userId: String): Flow<Int> =
        localDb.offlineSyncDao().observePendingCount(userId)

    suspend fun createTask(
        userId: String,
        titulo: String,
        detalle: String?,
        categoria: String,
        fuero: String,
        dueEpochMillis: Long,
        voiceCreated: Boolean,
        calendarSynced: Boolean,
        caseId: String? = null,
        isOnline: Boolean
    ): Result<String> {
        val taskId = "task_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        val docPath = "users/$userId/tasks/$taskId"
        val safeTitulo = titulo.trim().ifBlank { "Tarea Jurídica" }.take(200)
        val safeDetalle = detalle?.trim()?.take(1000)?.ifBlank { null }
        val safeCategoria = if (categoria in listOf("TAREA", "PLAZO", "AUDIENCIA", "ALERTA_CSJ")) categoria else "TAREA"
        val safeFuero = if (fuero in listOf("CONSTITUCIONAL", "CIVIL", "PENAL", "LABORAL", "NINEZ", "ADMINISTRATIVO", "GENERAL")) fuero else "GENERAL"
        val safeDue = dueEpochMillis.coerceAtLeast(0L)

        localDb.offlineTaskDao().upsert(
            OfflineTaskEntity(
                taskId = taskId,
                userId = userId,
                titulo = safeTitulo,
                detalle = safeDetalle.orEmpty(),
                categoria = safeCategoria,
                fuero = safeFuero,
                dueEpochMillis = safeDue,
                completedFlag = false,
                voiceCreatedFlag = voiceCreated,
                calendarSyncedFlag = calendarSynced,
                updatedAtMillis = System.currentTimeMillis()
            )
        )

        if (!isOnline) {
            val json = JSONObject().apply {
                put("titulo", safeTitulo)
                if (safeDetalle != null) put("detalle", safeDetalle)
                put("categoria", safeCategoria)
                put("fuero", safeFuero)
                put("dueEpochMillis", safeDue)
                put("voiceCreatedFlag", voiceCreated)
                put("calendarSyncedFlag", calendarSynced)
                if (!caseId.isNullOrBlank()) put("caseId", caseId.take(128))
            }.toString()
            localDb.offlineSyncDao().enqueue(
                OfflineSyncOpEntity(
                    userId = userId,
                    entityType = "TASK_CREATE",
                    entityId = taskId,
                    payloadJson = json
                )
            )
            return Result.success(taskId)
        }

        return try {
            val uid = requireUid(userId)
            val payload = mapOf(
                "userId" to uid,
                "titulo" to safeTitulo,
                "detalle" to safeDetalle,
                "categoria" to safeCategoria,
                "fuero" to safeFuero,
                "dueEpochMillis" to safeDue,
                "completedFlag" to false,
                "voiceCreatedFlag" to voiceCreated,
                "calendarSyncedFlag" to calendarSynced,
                "caseId" to caseId?.take(128)?.ifBlank { null },
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            db.collection("users").document(uid).collection("tasks").document(taskId).set(payload).await()
            Result.success(taskId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun toggleTaskCompleted(
        userId: String,
        taskId: String,
        completed: Boolean,
        isOnline: Boolean
    ): Result<Unit> {
        val docPath = "users/$userId/tasks/$taskId"
        if (!isOnline) {
            val json = JSONObject().apply {
                put("completedFlag", completed)
            }.toString()
            localDb.offlineSyncDao().enqueue(
                OfflineSyncOpEntity(
                    userId = userId,
                    entityType = "TASK_TOGGLE",
                    entityId = taskId,
                    payloadJson = json
                )
            )
            return Result.success(Unit)
        }
        return try {
            val uid = requireUid(userId)
            require(taskId.isNotBlank()) { "Task ID required" }
            db.collection("users").document(uid).collection("tasks").document(taskId)
                .update(
                    mapOf(
                        "completedFlag" to completed,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun markTaskCalendarSynced(userId: String, taskId: String): Result<Unit> {
        val docPath = "users/$userId/tasks/$taskId"
        return try {
            val uid = requireUid(userId)
            db.collection("users").document(uid).collection("tasks").document(taskId)
                .update(
                    mapOf(
                        "calendarSyncedFlag" to true,
                        "updatedAt" to FieldValue.serverTimestamp()
                    )
                ).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.UPDATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun flushOfflineQueue(userId: String): Int {
        val ops = localDb.offlineSyncDao().getPendingOps(userId)
        if (ops.isEmpty()) return 0
        var syncedCount = 0
        val uid = try { requireUid(userId) } catch (_: Exception) { return 0 }

        for (op in ops) {
            try {
                val json = JSONObject(op.payloadJson)
                when (op.entityType) {
                    "TASK_CREATE" -> {
                        val payload = mapOf(
                            "userId" to uid,
                            "titulo" to json.getString("titulo"),
                            "detalle" to json.optString("detalle").ifBlank { null },
                            "categoria" to json.getString("categoria"),
                            "fuero" to json.getString("fuero"),
                            "dueEpochMillis" to json.getLong("dueEpochMillis"),
                            "completedFlag" to false,
                            "voiceCreatedFlag" to json.optBoolean("voiceCreatedFlag", false),
                            "calendarSyncedFlag" to json.optBoolean("calendarSyncedFlag", false),
                            "caseId" to json.optString("caseId").ifBlank { null },
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        ).filterValues { it != null }
                        db.collection("users").document(uid).collection("tasks")
                            .document(op.entityId).set(payload).await()
                    }
                    "TASK_TOGGLE" -> {
                        db.collection("users").document(uid).collection("tasks")
                            .document(op.entityId).update(
                                mapOf(
                                    "completedFlag" to json.getBoolean("completedFlag"),
                                    "updatedAt" to FieldValue.serverTimestamp()
                                )
                            ).await()
                    }
                    "CASE_CREATE" -> {
                        val payload = mapOf(
                            "userId" to uid,
                            "expedienteNumero" to json.getString("expedienteNumero"),
                            "caratula" to json.getString("caratula"),
                            "fuero" to json.getString("fuero"),
                            "juzgado" to json.getString("juzgado"),
                            "circunscripcion" to json.getString("circunscripcion"),
                            "estado" to json.getString("estado"),
                            "encryptedNotes" to json.optString("encryptedNotes").ifBlank { null },
                            "e2eProtected" to true,
                            "createdAt" to FieldValue.serverTimestamp(),
                            "updatedAt" to FieldValue.serverTimestamp()
                        ).filterValues { it != null }
                        db.collection("users").document(uid).collection("cases")
                            .document(op.entityId).set(payload).await()
                    }
                }
                localDb.offlineSyncDao().removeOp(op.opId)
                syncedCount++
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                handleFirestoreError(e, OperationType.WRITE, "offlineSync/${op.entityId}")
            }
        }
        return syncedCount
    }

    // --- CHAT THREADS & MESSAGES ---
    fun observeChatThreads(userId: String): Flow<List<ChatThread>> =
        db.collection("users").document(userId).collection("chat_threads")
            .orderBy("updatedAt", Query.Direction.DESCENDING)
            .snapshots()
            .map { snap ->
                snap.toObjects(ChatThread::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }

    fun observeThreadMessages(userId: String, threadId: String): Flow<List<ChatMessage>> =
        db.collection("users").document(userId)
            .collection("chat_threads").document(threadId)
            .collection("messages")
            .orderBy("createdAt", Query.Direction.ASCENDING)
            .snapshots()
            .map { snap ->
                snap.toObjects(ChatMessage::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }

    suspend fun createChatThread(userId: String, title: String, legalScope: String): Result<String> {
        val threadId = "thr_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        val docPath = "users/$userId/chat_threads/$threadId"
        return try {
            val uid = requireUid(userId)
            val payload = mapOf(
                "userId" to uid,
                "titulo" to title.trim().ifBlank { "Consulta Jurídica" }.take(160),
                "legalScope" to legalScope.trim().ifBlank { "Legislación Paraguaya" }.take(80),
                "messageCount" to 0L,
                "createdAt" to FieldValue.serverTimestamp(),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            db.collection("users").document(uid).collection("chat_threads").document(threadId).set(payload).await()
            Result.success(threadId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    suspend fun appendChatMessage(
        userId: String,
        threadId: String,
        sender: String,
        text: String,
        modelUsed: String?,
        citations: List<String>,
        verified: Boolean,
        updatedContextSummary: String? = null
    ): Result<String> {
        val msgId = "msg_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        val docPath = "users/$userId/chat_threads/$threadId/messages/$msgId"
        return try {
            val uid = requireUid(userId)
            val safeCitations = citations.map { it.take(180) }.take(15)
            val msgPayload = mapOf(
                "userId" to uid,
                "sender" to if (sender == "MODEL") "MODEL" else "USER",
                "text" to text.trim().ifBlank { "(Mensaje vacío)" }.take(16000),
                "modelUsed" to modelUsed?.take(80)?.ifBlank { null },
                "citations" to safeCitations,
                "verifiedFlag" to verified,
                "createdAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }

            val threadRef = db.collection("users").document(uid).collection("chat_threads").document(threadId)
            threadRef.collection("messages").document(msgId).set(msgPayload).await()

            val threadUpdates = mutableMapOf<String, Any>(
                "messageCount" to FieldValue.increment(1L),
                "updatedAt" to FieldValue.serverTimestamp()
            )
            if (!updatedContextSummary.isNullOrBlank()) {
                threadUpdates["contextSummary"] = updatedContextSummary.take(4000)
            }
            threadRef.update(threadUpdates).await()
            Result.success(msgId)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }

    // --- SAVED CITATIONS ---
    fun observeSavedCitations(userId: String): Flow<List<SavedCitation>> =
        db.collection("users").document(userId).collection("saved_citations")
            .orderBy("createdAt", Query.Direction.DESCENDING)
            .snapshots()
            .map { snap ->
                snap.toObjects(SavedCitation::class.java, DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
            }

    suspend fun saveCitation(
        userId: String,
        leyNumero: String,
        articulo: String,
        fuero: String,
        resumen: String,
        sourceUrl: String?,
        personalNoteEncrypted: String? = null
    ): Result<Unit> {
        val citId = "cit_${UUID.randomUUID().toString().replace("-", "").take(12)}"
        val docPath = "users/$userId/saved_citations/$citId"
        return try {
            val uid = requireUid(userId)
            val payload = mapOf(
                "userId" to uid,
                "leyNumero" to leyNumero.trim().ifBlank { "Norma PY" }.take(80),
                "articulo" to articulo.trim().ifBlank { "Art. Gral." }.take(60),
                "fuero" to fuero.trim().ifBlank { "GENERAL" }.take(40),
                "resumen" to resumen.trim().ifBlank { "Cita jurídica guardada" }.take(4000),
                "sourceUrl" to sourceUrl?.take(500)?.ifBlank { null },
                "personalNoteEncrypted" to personalNoteEncrypted?.take(4000)?.ifBlank { null },
                "createdAt" to FieldValue.serverTimestamp()
            ).filterValues { it != null }
            db.collection("users").document(uid).collection("saved_citations").document(citId).set(payload).await()
            Result.success(Unit)
        } catch (e: CancellationException) {
            throw e
        } catch (e: Exception) {
            handleFirestoreError(e, OperationType.CREATE, docPath)
            Result.failure(e)
        }
    }
}
