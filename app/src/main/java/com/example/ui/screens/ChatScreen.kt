package com.example.ui.screens

import android.Manifest
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.pm.PackageManager
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AddComment
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.HistoryEdu
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material.icons.filled.Verified
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import com.example.ai.LegalAiMode
import com.example.ai.VoiceAssistantManager
import com.example.data.remote.ChatMessage
import com.example.data.remote.ChatThread
import com.example.ui.ChatStreamState

@Composable
fun ChatScreen(
    threads: List<ChatThread>,
    activeThreadId: String?,
    messages: List<ChatMessage>,
    streamState: ChatStreamState,
    selectedMode: LegalAiMode,
    selectedScope: String,
    speakingMessageId: String?,
    isListening: Boolean,
    voiceManager: VoiceAssistantManager,
    onSelectMode: (LegalAiMode) -> Unit,
    onSelectScope: (String) -> Unit,
    onSelectThread: (String) -> Unit,
    onNewThread: () -> Unit,
    onSendPrompt: (String, Boolean) -> Unit,
    onSaveCitation: (String, String, String, String, String?) -> Unit,
    onExportPdf: (String, String, List<String>) -> Unit,
    onShowToast: (String) -> Unit
) {
    val context = LocalContext.current
    var inputText by remember { mutableStateOf("") }
    var showContextDialog by remember { mutableStateOf(false) }
    var showThreadsMenu by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()

    val activeThread = threads.firstOrNull { it.id == activeThreadId }

    val micLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (granted) {
            voiceManager.startListening(
                onFinalResult = { spoken ->
                    inputText = spoken
                    onSendPrompt(spoken, true)
                    inputText = ""
                },
                onError = { msg -> onShowToast(msg) }
            )
        } else {
            onShowToast("Permiso de micrófono necesario para Voz Live PY.")
        }
    }

    LaunchedEffect(messages.size, streamState) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    val scopes = listOf(
        "Legislación Paraguaya General",
        "Constitución Nacional 1992",
        "Código Civil (Ley 1183/85)",
        "Código Procesal Civil (Ley 1337/88)",
        "Código Penal y CPP",
        "Código del Trabajo (Ley 213/93)",
        "Niñez (Ley 1680/01)"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        // Barra superior compacta de modelo y memoria contextual
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            LegalAiMode.entries.forEach { mode ->
                FilterChip(
                    selected = selectedMode == mode,
                    onClick = { onSelectMode(mode) },
                    label = { Text(mode.label, style = MaterialTheme.typography.labelSmall) },
                    modifier = Modifier.testTag("chat_mode_${mode.name.lowercase()}")
                )
            }
        }

        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box {
                TextButton(
                    onClick = { showThreadsMenu = true },
                    modifier = Modifier.testTag("chat_threads_dropdown")
                ) {
                    Text(
                        text = activeThread?.titulo?.take(26) ?: "Hilo Jurídico (${threads.size})",
                        style = MaterialTheme.typography.labelLarge,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                DropdownMenu(
                    expanded = showThreadsMenu,
                    onDismissRequest = { showThreadsMenu = false }
                ) {
                    threads.forEach { thr ->
                        DropdownMenuItem(
                            text = { Text("${thr.titulo} (${thr.messageCount})") },
                            onClick = {
                                onSelectThread(thr.id)
                                showThreadsMenu = false
                            }
                        )
                    }
                }
            }

            Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                TextButton(onClick = { showContextDialog = true }) {
                    Icon(Icons.Default.HistoryEdu, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Contexto", style = MaterialTheme.typography.labelSmall)
                }
                IconButton(
                    onClick = onNewThread,
                    modifier = Modifier.testTag("chat_new_thread_btn")
                ) {
                    Icon(
                        Icons.Default.AddComment,
                        contentDescription = "Nueva consulta jurídica",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }
            }
        }

        // Selector compacto de ámbito legal
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            scopes.forEach { sc ->
                FilterChip(
                    selected = selectedScope == sc,
                    onClick = { onSelectScope(sc) },
                    label = { Text(sc, style = MaterialTheme.typography.labelSmall) }
                )
            }
        }

        // Hilo de mensajes
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            if (messages.isEmpty() && streamState is ChatStreamState.Idle) {
                item {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Copiloto Jurídico Paraguayo · Memoria Extendida",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Mantiene contexto largo resumido automáticamente, inyecta fragmentos de tu base vectorial RAG y verifica normativa ante BACN, Poder Judicial y CSJ.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf(
                                    "¿Cuál es el plazo de apelación en el CPC?",
                                    "Calculame indemnización por despido injustificado",
                                    "Requisitos de Amparo Constitucional Art. 134"
                                ).forEach { prompt ->
                                    Surface(
                                        onClick = { onSendPrompt(prompt, false) },
                                        shape = RoundedCornerShape(8.dp),
                                        color = MaterialTheme.colorScheme.secondaryContainer
                                    ) {
                                        Text(
                                            text = prompt,
                                            style = MaterialTheme.typography.labelSmall,
                                            color = MaterialTheme.colorScheme.onSecondaryContainer,
                                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp)
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            items(messages, key = { it.id }) { msg ->
                ChatMessageCard(
                    message = msg,
                    isSpeaking = speakingMessageId == msg.id,
                    onSpeakToggle = { voiceManager.speak(msg.id, msg.text) },
                    onCopy = {
                        val cb = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        cb.setPrimaryClip(ClipData.newPlainText("Cita LexIAParaguay", msg.text))
                        onShowToast("Respuesta copiada al portapapeles")
                    },
                    onSave = {
                        onSaveCitation(
                            selectedScope,
                            msg.citations.firstOrNull() ?: "Dictamen IA",
                            "GENERAL",
                            msg.text.take(1200),
                            "https://www.bacn.gov.py/leyes-paraguayas"
                        )
                    },
                    onExportPdf = {
                        onExportPdf(
                            "Dictamen Jurídico · $selectedScope",
                            "Generado por ${msg.modelUsed ?: selectedMode.modelId}",
                            msg.text.split("\n\n")
                        )
                    }
                )
            }

            when (streamState) {
                is ChatStreamState.Thinking -> {
                    item {
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
                        ) {
                            Column(modifier = Modifier.padding(12.dp)) {
                                Text(
                                    text = "Analizando normativa paraguaya (${selectedMode.badge})...",
                                    style = MaterialTheme.typography.labelMedium,
                                    color = MaterialTheme.colorScheme.primary
                                )
                                Spacer(Modifier.height(6.dp))
                                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
                            }
                        }
                    }
                }
                is ChatStreamState.Streaming -> {
                    item {
                        ChatMessageCard(
                            message = ChatMessage(
                                id = "streaming_now",
                                sender = "MODEL",
                                text = streamState.text,
                                modelUsed = streamState.modelId,
                                citations = streamState.citations,
                                verifiedFlag = streamState.citations.isNotEmpty()
                            ),
                            isSpeaking = false,
                            onSpeakToggle = {},
                            onCopy = {},
                            onSave = {},
                            onExportPdf = {}
                        )
                    }
                }
                is ChatStreamState.Error -> {
                    item {
                        Surface(
                            color = MaterialTheme.colorScheme.errorContainer,
                            shape = RoundedCornerShape(10.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = streamState.message,
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onErrorContainer,
                                modifier = Modifier.padding(12.dp)
                            )
                        }
                    }
                }
                ChatStreamState.Idle -> Unit
            }
        }

        // Barra inferior de entrada con Voz Live y Envío
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            IconButton(
                onClick = {
                    if (isListening) {
                        voiceManager.stopListening()
                    } else {
                        val granted = ContextCompat.checkSelfPermission(
                            context,
                            Manifest.permission.RECORD_AUDIO
                        ) == PackageManager.PERMISSION_GRANTED
                        if (granted) {
                            voiceManager.startListening(
                                onFinalResult = { spoken ->
                                    onSendPrompt(spoken, true)
                                },
                                onError = { onShowToast(it) }
                            )
                        } else {
                            micLauncher.launch(Manifest.permission.RECORD_AUDIO)
                        }
                    }
                },
                modifier = Modifier
                    .size(48.dp)
                    .background(
                        if (isListening) MaterialTheme.colorScheme.secondary else MaterialTheme.colorScheme.surfaceVariant,
                        RoundedCornerShape(12.dp)
                    )
                    .testTag("chat_voice_input_btn")
            ) {
                Icon(
                    imageVector = if (isListening) Icons.Default.Stop else Icons.Default.Mic,
                    contentDescription = "Hablar consulta jurídica",
                    tint = if (isListening) MaterialTheme.colorScheme.onSecondary else MaterialTheme.colorScheme.primary
                )
            }

            OutlinedTextField(
                value = inputText,
                onValueChange = { inputText = it },
                placeholder = { Text("Consultá artículos, plazos o casos...", maxLines = 1) },
                maxLines = 3,
                modifier = Modifier
                    .weight(1f)
                    .testTag("chat_text_input")
            )

            IconButton(
                onClick = {
                    if (inputText.isNotBlank()) {
                        val txt = inputText
                        inputText = ""
                        onSendPrompt(txt, selectedMode == LegalAiMode.VOICE_LIVE)
                    }
                },
                enabled = inputText.isNotBlank() && streamState !is ChatStreamState.Thinking,
                modifier = Modifier
                    .size(48.dp)
                    .background(MaterialTheme.colorScheme.primary, RoundedCornerShape(12.dp))
                    .testTag("chat_send_btn")
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Send,
                    contentDescription = "Enviar consulta",
                    tint = MaterialTheme.colorScheme.onPrimary
                )
            }
        }
    }

    if (showContextDialog) {
        AlertDialog(
            onDismissRequest = { showContextDialog = false },
            title = { Text("Dossier de Contexto Largo") },
            text = {
                Text(
                    text = activeThread?.contextSummary
                        ?: "A medida que esta conversación supere los 6 turnos, LexIAParaguay sintetizará automáticamente los hechos, artículos citados y puntos pendientes para mantener precisión jurídica constante.",
                    style = MaterialTheme.typography.bodySmall
                )
            },
            confirmButton = {
                TextButton(onClick = { showContextDialog = false }) { Text("Entendido") }
            }
        )
    }
}

@Composable
private fun ChatMessageCard(
    message: ChatMessage,
    isSpeaking: Boolean,
    onSpeakToggle: () -> Unit,
    onCopy: () -> Unit,
    onSave: () -> Unit,
    onExportPdf: () -> Unit
) {
    val isUser = message.sender == "USER"
    val bgColor = if (isUser) MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.6f)
    else MaterialTheme.colorScheme.surface

    Card(
        colors = CardDefaults.cardColors(containerColor = bgColor),
        border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline),
        shape = RoundedCornerShape(14.dp),
        modifier = Modifier.fillMaxWidth()
    ) {
        Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isUser) "Tu Consulta" else "LexIAParaguay · ${message.modelUsed ?: "IA Jurídica"}",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary
                )
                if (!isUser && message.verifiedFlag) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(
                            Icons.Default.Verified,
                            contentDescription = "Citas verificadas",
                            tint = MaterialTheme.colorScheme.tertiary,
                            modifier = Modifier.size(14.dp)
                        )
                        Spacer(Modifier.width(3.dp))
                        Text(
                            text = "Verificado",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.tertiary
                        )
                    }
                }
            }

            Text(
                text = message.text,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurface
            )

            if (!isUser && message.citations.isNotEmpty()) {
                Row(
                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    message.citations.forEach { cit ->
                        Surface(
                            shape = RoundedCornerShape(6.dp),
                            color = MaterialTheme.colorScheme.secondaryContainer
                        ) {
                            Text(
                                text = cit,
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onSecondaryContainer,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                            )
                        }
                    }
                }
            }

            if (!isUser && message.id != "streaming_now") {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End
                ) {
                    IconButton(onClick = onSpeakToggle, modifier = Modifier.size(40.dp)) {
                        Icon(
                            imageVector = if (isSpeaking) Icons.Default.Stop else Icons.Default.VolumeUp,
                            contentDescription = "Escuchar respuesta",
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(onClick = onCopy, modifier = Modifier.size(40.dp)) {
                        Icon(
                            imageVector = Icons.Default.ContentCopy,
                            contentDescription = "Copiar texto",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(onClick = onSave, modifier = Modifier.size(40.dp)) {
                        Icon(
                            imageVector = Icons.Default.BookmarkAdd,
                            contentDescription = "Guardar cita",
                            tint = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                    IconButton(onClick = onExportPdf, modifier = Modifier.size(40.dp)) {
                        Icon(
                            imageVector = Icons.Default.PictureAsPdf,
                            contentDescription = "Exportar PDF CSJ",
                            tint = MaterialTheme.colorScheme.secondary,
                            modifier = Modifier.size(18.dp)
                        )
                    }
                }
            }
        }
    }
}
