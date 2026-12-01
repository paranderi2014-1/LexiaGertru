package com.example.ui

import android.content.Context
import android.net.Uri
import android.util.Log
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.R
import com.example.ai.LegalAiMode
import com.example.ai.LexiaAiRepository
import com.example.ai.ParsedVoiceIntent
import com.example.ai.VoiceAssistantManager
import com.example.core.ConnectivityObserver
import com.example.core.CsjPdfExporter
import com.example.core.EndToEndCryptoManager
import com.example.core.PdfExportResult
import com.example.core.ThemePreferencesRepository
import com.example.data.local.LexiaDatabase
import com.example.data.local.LocalRagRepository
import com.example.data.local.OfflineCaseEntity
import com.example.data.local.OfflineTaskEntity
import com.example.data.local.RagSearchResult
import com.example.data.remote.ChatMessage
import com.example.data.remote.ChatThread
import com.example.data.remote.LegalCase
import com.example.data.remote.LegalTask
import com.example.data.remote.LexiaCloudRepository
import com.example.data.remote.SavedCitation
import com.example.data.remote.UserProfile
import com.example.ui.theme.ThemeMode
import com.example.widget.LexiaWidgetProvider
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.TimeoutCancellationException
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data class Error(val message: String) : UiState<Nothing>
}

sealed interface ChatStreamState {
    data object Idle : ChatStreamState
    data object Thinking : ChatStreamState
    data class Streaming(val text: String, val citations: List<String>, val modelId: String) : ChatStreamState
    data class Error(val message: String) : ChatStreamState
}

enum class MainNavDestination(val label: String) {
    INICIO("Inicio"),
    CHAT("Chat IA"),
    RAG("Códigos RAG"),
    DESPACHO("Despacho"),
    SEDES("Fuentes & Sedes")
}

class LexiaWorkspaceViewModel(
    private val currentUserId: String,
    private val cloudRepo: LexiaCloudRepository,
    private val ragRepo: LocalRagRepository,
    private val aiRepo: LexiaAiRepository,
    private val connectivityObserver: ConnectivityObserver,
    private val prefsRepo: ThemePreferencesRepository,
    val voiceManager: VoiceAssistantManager
) : ViewModel() {

    private val _selectedDestination = MutableStateFlow(MainNavDestination.INICIO)
    val selectedDestination: StateFlow<MainNavDestination> = _selectedDestination.asStateFlow()

    private val _toastMessage = MutableStateFlow<String?>(null)
    val toastMessage: StateFlow<String?> = _toastMessage.asStateFlow()

    val isOnline: StateFlow<Boolean> = connectivityObserver.isOnline
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), connectivityObserver.isCurrentlyOnline())

    val themeMode: StateFlow<ThemeMode> = prefsRepo.themeMode
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), ThemeMode.AUTO)

    val biometricLockEnabled: StateFlow<Boolean> = prefsRepo.biometricLockEnabled
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), false)

    val pendingSyncCount: StateFlow<Int> = cloudRepo.observePendingSyncCount(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), 0)

    val userProfile: StateFlow<UserProfile?> = cloudRepo.observeUserProfile(currentUserId)
        .catch { err ->
            val fsErr = generateSequence(err) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
            if (fsErr == null && err is CancellationException) throw err
            Log.w(TAG, "Error observing profile", fsErr ?: err)
            emit(null)
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), null)

    // --- CASES & TASKS (Cloud + Offline Fallback) ---
    val casesState: StateFlow<UiState<List<LegalCase>>> = cloudRepo.observeCases(currentUserId)
        .map<List<LegalCase>, UiState<List<LegalCase>>> { list ->
            cloudRepo.cacheCasesLocally(currentUserId, list)
            UiState.Success(list)
        }
        .catch { err ->
            val fsErr = generateSequence(err) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
            if (fsErr == null && err is CancellationException) throw err
            Log.w(TAG, "Error observing cases", fsErr ?: err)
            emit(UiState.Error(fsErr?.message ?: "Modo offline: mostrando caché local cifrada."))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val offlineCases: StateFlow<List<OfflineCaseEntity>> = cloudRepo.observeOfflineCases(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val tasksState: StateFlow<UiState<List<LegalTask>>> = cloudRepo.observeTasks(currentUserId)
        .map<List<LegalTask>, UiState<List<LegalTask>>> { list ->
            cloudRepo.cacheTasksLocally(currentUserId, list)
            UiState.Success(list)
        }
        .catch { err ->
            val fsErr = generateSequence(err) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
            if (fsErr == null && err is CancellationException) throw err
            Log.w(TAG, "Error observing tasks", fsErr ?: err)
            emit(UiState.Error(fsErr?.message ?: "Modo offline: mostrando tareas locales."))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    val offlineTasks: StateFlow<List<OfflineTaskEntity>> = cloudRepo.observeOfflineTasks(currentUserId)
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val savedCitationsState: StateFlow<UiState<List<SavedCitation>>> = cloudRepo.observeSavedCitations(currentUserId)
        .map<List<SavedCitation>, UiState<List<SavedCitation>>> { UiState.Success(it) }
        .catch { err ->
            val fsErr = generateSequence(err) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
            if (fsErr == null && err is CancellationException) throw err
            Log.w(TAG, "Error observing saved citations", fsErr ?: err)
            emit(UiState.Error(fsErr?.message ?: "No se pudieron sincronizar citas guardadas."))
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), UiState.Loading)

    // --- CHAT IA DE CONTEXTO LARGO ---
    val chatThreads: StateFlow<List<ChatThread>> = cloudRepo.observeChatThreads(currentUserId)
        .catch { err ->
            val fsErr = generateSequence(err) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
            if (fsErr == null && err is CancellationException) throw err
            Log.w(TAG, "Error observing chat threads", fsErr ?: err)
            emit(emptyList())
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val _activeThreadId = MutableStateFlow<String?>(null)
    val activeThreadId: StateFlow<String?> = _activeThreadId.asStateFlow()

    val activeMessages: StateFlow<List<ChatMessage>> = _activeThreadId
        .flatMapLatest { tid ->
            if (tid.isNullOrBlank()) flowOf(emptyList())
            else cloudRepo.observeThreadMessages(currentUserId, tid)
                .catch { err ->
                    val fsErr = generateSequence(err) { it.cause }.filterIsInstance<FirebaseFirestoreException>().firstOrNull()
                    if (fsErr == null && err is CancellationException) throw err
                    Log.w(TAG, "Error observing messages", fsErr ?: err)
                    emit(emptyList())
                }
        }
        .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    private val _selectedAiMode = MutableStateFlow(LegalAiMode.STANDARD_SEARCH)
    val selectedAiMode: StateFlow<LegalAiMode> = _selectedAiMode.asStateFlow()

    private val _selectedLegalScope = MutableStateFlow("Legislación Paraguaya General")
    val selectedLegalScope: StateFlow<String> = _selectedLegalScope.asStateFlow()

    private val _chatStreamState = MutableStateFlow<ChatStreamState>(ChatStreamState.Idle)
    val chatStreamState: StateFlow<ChatStreamState> = _chatStreamState.asStateFlow()

    private var activeChatJob: Job? = null

    // --- RAG & PREDICTIVE SEARCH ---
    private val _ragQuery = MutableStateFlow("")
    val ragQuery: StateFlow<String> = _ragQuery.asStateFlow()

    private val _ragFueroFilter = MutableStateFlow("TODOS")
    val ragFueroFilter: StateFlow<String> = _ragFueroFilter.asStateFlow()

    private val _ragOnlyUserDocs = MutableStateFlow(false)
    val ragOnlyUserDocs: StateFlow<Boolean> = _ragOnlyUserDocs.asStateFlow()

    private val _ragResults = MutableStateFlow<List<RagSearchResult>>(emptyList())
    val ragResults: StateFlow<List<RagSearchResult>> = _ragResults.asStateFlow()

    private val _predictiveSuggestions = MutableStateFlow<List<String>>(emptyList())
    val predictiveSuggestions: StateFlow<List<String>> = _predictiveSuggestions.asStateFlow()

    // --- MAPS GROUNDING (SEDES JUDICIALES) ---
    private val _mapsGroundingResult = MutableStateFlow<UiState<String>?>(null)
    val mapsGroundingResult: StateFlow<UiState<String>?> = _mapsGroundingResult.asStateFlow()

    // --- VOICE COMMAND OVERLAY ---
    private val _lastVoiceParsed = MutableStateFlow<ParsedVoiceIntent?>(null)
    val lastVoiceParsed: StateFlow<ParsedVoiceIntent?> = _lastVoiceParsed.asStateFlow()

    private val _voiceCommandSheetOpen = MutableStateFlow(false)
    val voiceCommandSheetOpen: StateFlow<Boolean> = _voiceCommandSheetOpen.asStateFlow()

    init {
        viewModelScope.launch {
            val user = Firebase.auth.currentUser
            cloudRepo.ensureUserProfile(
                userId = currentUserId,
                displayName = user?.displayName ?: "Profesional LexIA",
                email = user?.email
            )
            ragRepo.ensureSeeded()
            runRagSearch()
        }

        // Auto-sync offline queue whenever network returns
        viewModelScope.launch {
            isOnline.collectLatest { online ->
                if (online) {
                    val synced = cloudRepo.flushOfflineQueue(currentUserId)
                    if (synced > 0) {
                        showToast("Sincronizados $synced registros pendientes con la nube.")
                    }
                }
            }
        }

        // Ensure an active chat thread exists when threads arrive
        viewModelScope.launch {
            chatThreads.collectLatest { threads ->
                if (_activeThreadId.value == null && threads.isNotEmpty()) {
                    _activeThreadId.value = threads.first().id
                }
            }
        }
    }

    fun navigateTo(dest: MainNavDestination) {
        _selectedDestination.value = dest
    }

    fun consumeToast() {
        _toastMessage.value = null
    }

    fun showToast(msg: String) {
        _toastMessage.value = msg
    }

    fun cycleThemeMode() {
        viewModelScope.launch {
            val next = prefsRepo.cycleThemeMode(themeMode.value)
            showToast("Tema: ${next.label}")
            if (isOnline.value) {
                val p = userProfile.value
                cloudRepo.updateProfileSettings(
                    userId = currentUserId,
                    role = p?.role ?: "ABOGADO",
                    matriculaCsj = p?.matriculaCsj,
                    biometricLockEnabled = biometricLockEnabled.value,
                    themeMode = next.name
                )
            }
        }
    }

    fun toggleBiometricLock(enabled: Boolean) {
        viewModelScope.launch {
            prefsRepo.setBiometricLockEnabled(enabled)
            if (isOnline.value) {
                val p = userProfile.value
                cloudRepo.updateProfileSettings(
                    userId = currentUserId,
                    role = p?.role ?: "ABOGADO",
                    matriculaCsj = p?.matriculaCsj,
                    biometricLockEnabled = enabled,
                    themeMode = themeMode.value.name
                )
            }
            showToast(if (enabled) "Bloqueo biométrico del estudio activado" else "Bloqueo biométrico desactivado")
        }
    }

    fun updateProfileRoleAndMatricula(role: String, matricula: String) {
        viewModelScope.launch {
            val res = cloudRepo.updateProfileSettings(
                userId = currentUserId,
                role = role,
                matriculaCsj = matricula,
                biometricLockEnabled = biometricLockEnabled.value,
                themeMode = themeMode.value.name
            )
            if (res.isSuccess) showToast("Perfil profesional actualizado")
            else showToast("No se pudo actualizar perfil: ${res.exceptionOrNull()?.localizedMessage}")
        }
    }

    // --- CHAT FUNCTIONS ---
    fun selectAiMode(mode: LegalAiMode) {
        _selectedAiMode.value = mode
    }

    fun selectLegalScope(scopeName: String) {
        _selectedLegalScope.value = scopeName
    }

    fun selectThread(threadId: String) {
        _activeThreadId.value = threadId
    }

    fun startNewChatThread(legalScope: String = _selectedLegalScope.value) {
        viewModelScope.launch {
            val res = cloudRepo.createChatThread(
                userId = currentUserId,
                title = "Consulta · ${legalScope.take(36)}",
                legalScope = legalScope
            )
            res.onSuccess { newId ->
                _activeThreadId.value = newId
                _chatStreamState.value = ChatStreamState.Idle
            }.onFailure { err ->
                showToast(err.localizedMessage ?: "Error creando conversación")
            }
        }
    }

    fun sendChatPrompt(promptText: String, speakReply: Boolean = false) {
        val clean = promptText.trim()
        if (clean.isBlank()) return

        if (!isOnline.value) {
            viewModelScope.launch {
                val localMatches = ragRepo.searchSemantic(clean, topK = 3)
                val offlineText = if (localMatches.isNotEmpty()) {
                    buildString {
                        append("Modo Offline Activo — Respuesta basada en Base Vectorial Local:\n\n")
                        localMatches.forEach { res ->
                            append("• ${res.chunk.lawNumber} (${res.chunk.article}): ${res.chunk.title}\n${res.chunk.text}\nFuente: ${res.chunk.officialUrl}\n\n")
                        }
                    }
                } else {
                    "Sin conexión a internet. No se hallaron fragmentos exactos en el índice local."
                }
                _chatStreamState.value = ChatStreamState.Streaming(
                    text = offlineText,
                    citations = localMatches.map { "${it.chunk.lawNumber} · ${it.chunk.article}" },
                    modelId = "RAG Local Offline"
                )
                if (speakReply) voiceManager.speak("offline_reply", offlineText)
            }
            return
        }

        activeChatJob?.cancel()
        activeChatJob = viewModelScope.launch {
            _chatStreamState.value = ChatStreamState.Thinking
            try {
                var tid = _activeThreadId.value
                if (tid.isNullOrBlank()) {
                    val created = cloudRepo.createChatThread(
                        userId = currentUserId,
                        title = clean.take(55),
                        legalScope = _selectedLegalScope.value
                    )
                    tid = created.getOrNull()
                    if (tid != null) _activeThreadId.value = tid
                }

                val currentThread = chatThreads.value.firstOrNull { it.id == tid }
                val history = activeMessages.value
                val ragContext = ragRepo.searchSemantic(clean, topK = 4)

                if (tid != null) {
                    cloudRepo.appendChatMessage(
                        userId = currentUserId,
                        threadId = tid,
                        sender = "USER",
                        text = clean,
                        modelUsed = null,
                        citations = emptyList(),
                        verified = true
                    )
                }

                var finalReply = ""
                var finalCitations = emptyList<String>()
                var finalModel = _selectedAiMode.value.modelId

                aiRepo.streamLegalChat(
                    userPrompt = clean,
                    mode = _selectedAiMode.value,
                    legalScope = _selectedLegalScope.value,
                    rollingSummary = currentThread?.contextSummary,
                    recentHistory = history,
                    ragContext = ragContext
                ).collect { chunk ->
                    _chatStreamState.value = ChatStreamState.Streaming(
                        text = chunk.accumulatedText,
                        citations = chunk.extractedCitations,
                        modelId = chunk.modelUsed
                    )
                    if (chunk.isComplete) {
                        finalReply = chunk.accumulatedText
                        finalCitations = chunk.extractedCitations
                        finalModel = chunk.modelUsed
                    }
                }

                // Comprimir contexto largo si hay conversación extensa
                val updatedHistory = history + ChatMessage(sender = "USER", text = clean) +
                    ChatMessage(sender = "MODEL", text = finalReply)
                val newSummary = aiRepo.summarizeConversationContext(
                    previousSummary = currentThread?.contextSummary,
                    messages = updatedHistory
                )

                if (tid != null && finalReply.isNotBlank()) {
                    cloudRepo.appendChatMessage(
                        userId = currentUserId,
                        threadId = tid,
                        sender = "MODEL",
                        text = finalReply,
                        modelUsed = finalModel,
                        citations = finalCitations,
                        verified = finalCitations.isNotEmpty(),
                        updatedContextSummary = newSummary
                    )
                }

                _chatStreamState.value = ChatStreamState.Idle
                if (speakReply && finalReply.isNotBlank()) {
                    voiceManager.speak("live_${System.currentTimeMillis()}", finalReply)
                }
            } catch (e: TimeoutCancellationException) {
                _chatStreamState.value = ChatStreamState.Error("Tiempo de espera agotado (60s). Intentá nuevamente.")
            } catch (e: CancellationException) {
                throw e
            } catch (e: Exception) {
                Log.e(TAG, "Chat error", e)
                _chatStreamState.value = ChatStreamState.Error(
                    e.localizedMessage ?: "Error al consultar el motor jurídico IA."
                )
            }
        }
    }

    fun askRagChunkInChat(chunkTitle: String, lawNumber: String, article: String, text: String) {
        _selectedLegalScope.value = "$lawNumber · $article"
        _selectedDestination.value = MainNavDestination.CHAT
        sendChatPrompt("Analizá jurídicamente el alcance práctico y jurisprudencial de $lawNumber ($article - $chunkTitle): \"$text\"")
    }

    fun saveCitationToCloud(
        leyNumero: String,
        articulo: String,
        fuero: String,
        resumen: String,
        sourceUrl: String?,
        personalNote: String = ""
    ) {
        viewModelScope.launch {
            val encNote = if (personalNote.isNotBlank()) EndToEndCryptoManager.encrypt(personalNote) else null
            val res = cloudRepo.saveCitation(
                userId = currentUserId,
                leyNumero = leyNumero,
                articulo = articulo,
                fuero = fuero,
                resumen = resumen,
                sourceUrl = sourceUrl,
                personalNoteEncrypted = encNote
            )
            if (res.isSuccess) showToast("Cita guardada en tu biblioteca sincronizada")
            else showToast("Error guardando cita: ${res.exceptionOrNull()?.localizedMessage}")
        }
    }

    // --- RAG & PREDICTIVE SEARCH ---
    fun updateRagQuery(newQuery: String) {
        _ragQuery.value = newQuery
        viewModelScope.launch {
            runRagSearch()
            val localSug = ragRepo.predictiveSuggestions(newQuery)
            _predictiveSuggestions.value = localSug
            if (isOnline.value && newQuery.trim().length >= 5) {
                val aiSug = aiRepo.expandPredictiveQuery(newQuery)
                if (aiSug.isNotEmpty()) {
                    _predictiveSuggestions.value = (localSug + aiSug).distinct().take(5)
                }
            }
        }
    }

    fun updateRagFueroFilter(fuero: String) {
        _ragFueroFilter.value = fuero
        viewModelScope.launch { runRagSearch() }
    }

    fun toggleRagUserDocs(onlyUser: Boolean) {
        _ragOnlyUserDocs.value = onlyUser
        viewModelScope.launch { runRagSearch() }
    }

    private suspend fun runRagSearch() {
        _ragResults.value = ragRepo.searchSemantic(
            query = _ragQuery.value,
            fueroFilter = _ragFueroFilter.value,
            onlyUserDocs = _ragOnlyUserDocs.value,
            topK = 10
        )
    }

    fun importUserDocumentUri(uri: Uri, fuero: String = "CIVIL") {
        viewModelScope.launch {
            val res = ragRepo.ingestDocumentFromUri(uri, fuero)
            res.onSuccess { count ->
                showToast("Documento indexado vectorialmente en $count fragmentos.")
                runRagSearch()
            }.onFailure { err ->
                showToast(err.localizedMessage ?: "No se pudo indexar el documento.")
            }
        }
    }

    fun importUserDocumentText(title: String, text: String, fuero: String = "CIVIL") {
        viewModelScope.launch {
            val res = ragRepo.ingestPlainText(title, text, fuero)
            res.onSuccess { count ->
                showToast("Texto indexado en $count fragmentos vectoriales.")
                runRagSearch()
            }.onFailure { err ->
                showToast(err.localizedMessage ?: "No se pudo indexar el texto.")
            }
        }
    }

    // --- DESPACHO: CASES & TASKS ---
    fun createCase(
        expedienteNumero: String,
        caratula: String,
        fuero: String,
        juzgado: String,
        circunscripcion: String,
        estado: String,
        plainPrivateNote: String
    ) {
        viewModelScope.launch {
            val encrypted = if (plainPrivateNote.isNotBlank()) {
                EndToEndCryptoManager.encrypt(plainPrivateNote)
            } else null

            val res = cloudRepo.createCase(
                userId = currentUserId,
                expedienteNumero = expedienteNumero,
                caratula = caratula,
                fuero = fuero,
                juzgado = juzgado,
                circunscripcion = circunscripcion,
                estado = estado,
                encryptedNotes = encrypted,
                isOnline = isOnline.value
            )
            if (res.isSuccess) {
                showToast(if (isOnline.value) "Expediente cifrado E2E y sincronizado" else "Guardado offline (pendiente de sync)")
            } else {
                showToast("Error creando expediente: ${res.exceptionOrNull()?.localizedMessage}")
            }
        }
    }

    fun createTask(
        context: Context,
        titulo: String,
        detalle: String?,
        categoria: String,
        fuero: String,
        dueEpochMillis: Long,
        voiceCreated: Boolean = false,
        calendarSynced: Boolean = false
    ) {
        viewModelScope.launch {
            val res = cloudRepo.createTask(
                userId = currentUserId,
                titulo = titulo,
                detalle = detalle,
                categoria = categoria,
                fuero = fuero,
                dueEpochMillis = dueEpochMillis,
                voiceCreated = voiceCreated,
                calendarSynced = calendarSynced,
                isOnline = isOnline.value
            )
            if (res.isSuccess) {
                val dateTxt = SimpleDateFormat("dd/MM", Locale("es", "PY")).format(Date(dueEpochMillis))
                LexiaWidgetProvider.updateAllWidgets(context, "Próximo: $titulo ($dateTxt)")
                showToast(if (isOnline.value) "Tarea guardada y widget actualizado" else "Tarea guardada offline")
            } else {
                showToast("Error guardando tarea: ${res.exceptionOrNull()?.localizedMessage}")
            }
        }
    }

    fun toggleTaskCompleted(taskId: String, completed: Boolean) {
        viewModelScope.launch {
            cloudRepo.toggleTaskCompleted(currentUserId, taskId, completed, isOnline.value)
        }
    }

    fun markCalendarSynced(taskId: String) {
        viewModelScope.launch {
            cloudRepo.markTaskCalendarSynced(currentUserId, taskId)
        }
    }

    fun exportPdfForCsj(
        context: Context,
        title: String,
        subtitle: String,
        paragraphs: List<String>
    ): PdfExportResult {
        val result = CsjPdfExporter.exportLegalDocumentPdf(context, title, subtitle, paragraphs)
        CsjPdfExporter.sharePdf(context, result.file, title)
        val kb = (result.sizeBytes / 1024L).coerceAtLeast(1L)
        showToast("PDF generado ($kb KB · dentro del límite 15 MB CSJ)")
        return result
    }

    // --- VOICE ASSISTANT COMMANDS ---
    fun setVoiceCommandSheetOpen(open: Boolean) {
        _voiceCommandSheetOpen.value = open
    }

    fun handleVoiceTranscript(context: Context, transcript: String) {
        viewModelScope.launch {
            if (!isOnline.value) {
                val due = System.currentTimeMillis() + 86_400_000L
                createTask(
                    context = context,
                    titulo = transcript.take(120),
                    detalle = "Dictado por voz en modo offline",
                    categoria = "TAREA",
                    fuero = "GENERAL",
                    dueEpochMillis = due,
                    voiceCreated = true
                )
                voiceManager.speak("voice_ack", "Tarea guardada sin conexión: ${transcript.take(60)}")
                return@launch
            }

            val parsedRes = aiRepo.parseVoiceCommandToTask(transcript)
            val parsed = parsedRes.getOrNull()
            if (parsed != null) {
                _lastVoiceParsed.value = parsed
                if (parsed.actionType == "CREATE_TASK") {
                    val due = System.currentTimeMillis() + parsed.daysOffset * 86_400_000L
                    createTask(
                        context = context,
                        titulo = parsed.titulo,
                        detalle = parsed.detalle,
                        categoria = parsed.categoria,
                        fuero = parsed.fuero,
                        dueEpochMillis = due,
                        voiceCreated = true
                    )
                    voiceManager.speak(
                        "voice_task_ok",
                        "Agendado: ${parsed.titulo}, en categoría ${parsed.categoria.lowercase()}."
                    )
                } else {
                    _voiceCommandSheetOpen.value = false
                    _selectedDestination.value = MainNavDestination.CHAT
                    _selectedAiMode.value = LegalAiMode.VOICE_LIVE
                    sendChatPrompt(transcript, speakReply = true)
                }
            } else {
                _voiceCommandSheetOpen.value = false
                _selectedDestination.value = MainNavDestination.CHAT
                sendChatPrompt(transcript, speakReply = true)
            }
        }
    }

    // --- GOOGLE MAPS GROUNDING FOR SEDES JUDICIALES ---
    fun searchCourtsWithMaps(query: String) {
        if (!isOnline.value) {
            _mapsGroundingResult.value = UiState.Error("Sin conexión. Consultá las 18 circunscripciones precargadas abajo.")
            return
        }
        viewModelScope.launch {
            _mapsGroundingResult.value = UiState.Loading
            val res = aiRepo.queryCourtsWithMapsGrounding(query)
            _mapsGroundingResult.value = res.fold(
                onSuccess = { UiState.Success(it) },
                onFailure = { UiState.Error(it.localizedMessage ?: "No se pudo consultar Maps Grounding.") }
            )
        }
    }

    override fun onCleared() {
        super.onCleared()
        voiceManager.release()
    }

    companion object {
        private const val TAG = "LexiaWorkspaceVM"

        fun factory(currentUserId: String) = viewModelFactory {
            initializer {
                val app = checkNotNull(this[APPLICATION_KEY]) {
                    "APPLICATION_KEY missing from CreationExtras"
                }
                val databaseId = app.getString(R.string.firestore_database_id)
                val firestore = FirebaseFirestore.getInstance(databaseId)
                val localDb = LexiaDatabase.getInstance(app)
                LexiaWorkspaceViewModel(
                    currentUserId = currentUserId,
                    cloudRepo = LexiaCloudRepository(firestore, localDb),
                    ragRepo = LocalRagRepository(app, localDb),
                    aiRepo = LexiaAiRepository(),
                    connectivityObserver = ConnectivityObserver(app),
                    prefsRepo = ThemePreferencesRepository(app),
                    voiceManager = VoiceAssistantManager(app)
                )
            }
        }
    }
}
