package com.example.ui.screens

import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.BookmarkAdd
import androidx.compose.material.icons.filled.ChatBubbleOutline
import androidx.compose.material.icons.filled.Clear
import androidx.compose.material.icons.filled.NoteAdd
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.UploadFile
import androidx.compose.material.icons.filled.VolumeUp
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SuggestionChip
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ai.VoiceAssistantManager
import com.example.data.local.RagSearchResult
import com.example.ui.components.OfficialSourceChip
import kotlin.math.roundToInt

@Composable
fun RagLibraryScreen(
    query: String,
    fueroFilter: String,
    onlyUserDocs: Boolean,
    results: List<RagSearchResult>,
    predictiveSuggestions: List<String>,
    voiceManager: VoiceAssistantManager,
    onQueryChange: (String) -> Unit,
    onFueroChange: (String) -> Unit,
    onToggleUserDocs: (Boolean) -> Unit,
    onImportUri: (Uri, String) -> Unit,
    onImportPlainText: (String, String, String) -> Unit,
    onConsultInChat: (title: String, law: String, article: String, text: String) -> Unit,
    onSaveCitation: (ley: String, art: String, fuero: String, resumen: String, url: String) -> Unit
) {
    var showPasteDialog by remember { mutableStateOf(false) }

    // Selector nativo del sistema (Storage Access Framework) sin permisos invasivos
    val docPickerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri != null) {
            onImportUri(uri, if (fueroFilter == "TODOS") "CIVIL" else fueroFilter)
        }
    }

    val fueros = listOf("TODOS", "CONSTITUCIONAL", "CIVIL", "PENAL", "LABORAL", "NINEZ", "ADMINISTRATIVO")

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 10.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        OutlinedTextField(
            value = query,
            onValueChange = onQueryChange,
            label = { Text("Búsqueda Semántica y Predictiva (Ley, artículo o concepto)") },
            leadingIcon = { Icon(Icons.Default.Search, contentDescription = null) },
            trailingIcon = {
                if (query.isNotEmpty()) {
                    IconButton(onClick = { onQueryChange("") }) {
                        Icon(Icons.Default.Clear, contentDescription = "Limpiar búsqueda")
                    }
                }
            },
            singleLine = true,
            modifier = Modifier
                .fillMaxWidth()
                .testTag("rag_search_input")
        )

        // Chips de búsqueda predictiva
        if (predictiveSuggestions.isNotEmpty()) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                predictiveSuggestions.forEach { sug ->
                    SuggestionChip(
                        onClick = { onQueryChange(sug) },
                        label = {
                            Text(
                                text = sug,
                                style = MaterialTheme.typography.labelSmall,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    )
                }
            }
        }

        // Filtros por fuero y origen
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            FilterChip(
                selected = onlyUserDocs,
                onClick = { onToggleUserDocs(!onlyUserDocs) },
                label = { Text("Mis Docs", style = MaterialTheme.typography.labelSmall) }
            )
            fueros.forEach { f ->
                FilterChip(
                    selected = fueroFilter == f,
                    onClick = { onFueroChange(f) },
                    label = { Text(f, style = MaterialTheme.typography.labelSmall) }
                )
            }
        }

        // Acciones de ingesta documental local (offline + vectorial)
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedButton(
                onClick = { docPickerLauncher.launch(arrayOf("text/plain", "text/markdown", "text/csv", "*/*")) },
                modifier = Modifier
                    .weight(1f)
                    .testTag("rag_import_file_btn")
            ) {
                Icon(Icons.Default.UploadFile, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Importar Archivo", style = MaterialTheme.typography.labelSmall, maxLines = 1)
            }
            OutlinedButton(
                onClick = { showPasteDialog = true },
                modifier = Modifier
                    .weight(1f)
                    .testTag("rag_paste_doc_btn")
            ) {
                Icon(Icons.Default.NoteAdd, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text("Pegar Norma / Texto", style = MaterialTheme.typography.labelSmall, maxLines = 1)
            }
        }

        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            items(results, key = { it.chunk.chunkId }) { res ->
                val chunk = res.chunk
                val scorePct = (res.score * 100f).roundToInt().coerceIn(1, 100)
                Card(
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                    border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline),
                    shape = RoundedCornerShape(14.dp)
                ) {
                    Column(
                        modifier = Modifier.padding(14.dp),
                        verticalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = "${chunk.lawNumber} · ${chunk.article}",
                                style = MaterialTheme.typography.labelMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.secondary,
                                modifier = Modifier.weight(1f)
                            )
                            Surface(
                                shape = RoundedCornerShape(6.dp),
                                color = MaterialTheme.colorScheme.tertiaryContainer
                            ) {
                                Text(
                                    text = "$scorePct% RAG",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onTertiaryContainer,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }

                        Text(
                            text = chunk.title,
                            style = MaterialTheme.typography.titleMedium,
                            color = MaterialTheme.colorScheme.primary
                        )

                        Text(
                            text = chunk.text,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OfficialSourceChip(label = chunk.fuero, url = chunk.officialUrl)
                            Row {
                                IconButton(
                                    onClick = { voiceManager.speak(chunk.chunkId, "${chunk.title}. ${chunk.text}") }
                                ) {
                                    Icon(
                                        Icons.Default.VolumeUp,
                                        contentDescription = "Escuchar artículo",
                                        tint = MaterialTheme.colorScheme.secondary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                IconButton(
                                    onClick = {
                                        onSaveCitation(
                                            chunk.lawNumber,
                                            chunk.article,
                                            chunk.fuero,
                                            chunk.text,
                                            chunk.officialUrl
                                        )
                                    }
                                ) {
                                    Icon(
                                        Icons.Default.BookmarkAdd,
                                        contentDescription = "Guardar norma",
                                        tint = MaterialTheme.colorScheme.primary,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                TextButton(
                                    onClick = {
                                        onConsultInChat(chunk.title, chunk.lawNumber, chunk.article, chunk.text)
                                    }
                                ) {
                                    Icon(Icons.Default.ChatBubbleOutline, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Consultar", style = MaterialTheme.typography.labelSmall)
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showPasteDialog) {
        var title by remember { mutableStateOf("") }
        var body by remember { mutableStateOf("") }
        var selectedFuero by remember { mutableStateOf("CIVIL") }

        AlertDialog(
            onDismissRequest = { showPasteDialog = false },
            title = { Text("Indexar Texto Jurídico Local") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = title,
                        onValueChange = { title = it },
                        label = { Text("Título / Ley / Acordada") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = body,
                        onValueChange = { body = it },
                        label = { Text("Pegá artículos o doctrina (mín. 20 car.)") },
                        minLines = 4,
                        maxLines = 6,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("CIVIL", "PENAL", "LABORAL", "CONSTITUCIONAL").forEach { f ->
                            FilterChip(
                                selected = selectedFuero == f,
                                onClick = { selectedFuero = f },
                                label = { Text(f, style = MaterialTheme.typography.labelSmall) }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onImportPlainText(title, body, selectedFuero)
                        showPasteDialog = false
                    },
                    enabled = body.trim().length >= 20
                ) {
                    Text("Indexar")
                }
            },
            dismissButton = {
                TextButton(onClick = { showPasteDialog = false }) { Text("Cancelar") }
            }
        )
    }
}
