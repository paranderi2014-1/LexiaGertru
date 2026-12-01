package com.example.ui.screens

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CalendarMonth
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SecondaryTabRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Tab
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.example.core.CalendarIntegrationHelper
import com.example.core.EndToEndCryptoManager
import com.example.data.local.OfflineCaseEntity
import com.example.data.remote.LegalCase
import com.example.data.remote.UserProfile
import com.example.legal.ParaguayCalculators
import com.example.ui.UiState
import com.example.widget.LexiaWidgetProvider

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun DespachoScreen(
    casesState: UiState<List<LegalCase>>,
    offlineCases: List<OfflineCaseEntity>,
    userProfile: UserProfile?,
    biometricEnabled: Boolean,
    isOnline: Boolean,
    onCreateCase: (exp: String, caratula: String, fuero: String, juzgado: String, circ: String, estado: String, plainNote: String) -> Unit,
    onSaveDeadlineTask: (titulo: String, detalle: String, fuero: String, dueMillis: Long) -> Unit,
    onExportCasePdf: (title: String, subtitle: String, paragraphs: List<String>) -> Unit,
    onToggleBiometric: (Boolean) -> Unit,
    onUpdateProfile: (role: String, matricula: String) -> Unit,
    onShowToast: (String) -> Unit
) {
    val context = LocalContext.current
    var selectedTab by remember { mutableIntStateOf(0) }
    var showNewCaseDialog by remember { mutableStateOf(false) }

    val activeCases: List<LegalCase> = when (casesState) {
        is UiState.Success -> casesState.data
        else -> offlineCases.map {
            LegalCase(
                id = it.caseId,
                userId = it.userId,
                expedienteNumero = it.expedienteNumero,
                caratula = it.caratula,
                fuero = it.fuero,
                juzgado = it.juzgado,
                circunscripcion = it.circunscripcion,
                estado = it.estado,
                encryptedNotes = it.encryptedNotes,
                e2eProtected = true
            )
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 14.dp, vertical = 8.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        SecondaryTabRow(
            selectedTabIndex = selectedTab,
            containerColor = MaterialTheme.colorScheme.surface
        ) {
            Tab(selected = selectedTab == 0, onClick = { selectedTab = 0 }, text = { Text("Expedientes", maxLines = 1) })
            Tab(selected = selectedTab == 1, onClick = { selectedTab = 1 }, text = { Text("Plazos & Cal", maxLines = 1) })
            Tab(selected = selectedTab == 2, onClick = { selectedTab = 2 }, text = { Text("Calculadoras", maxLines = 1) })
            Tab(selected = selectedTab == 3, onClick = { selectedTab = 3 }, text = { Text("Seguridad", maxLines = 1) })
        }

        when (selectedTab) {
            // 1. EXPEDIENTES CIFRADOS E2E + EXPORTADOR PDF 15 MB CSJ
            0 -> {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = "Expedientes del Estudio (${activeCases.size})",
                        style = MaterialTheme.typography.titleSmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Button(
                        onClick = { showNewCaseDialog = true },
                        modifier = Modifier.testTag("new_case_button")
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Nuevo Expediente")
                    }
                }

                if (activeCases.isEmpty()) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Column(
                            modifier = Modifier.padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text("Sin expedientes cargados", style = MaterialTheme.typography.titleMedium, color = MaterialTheme.colorScheme.primary)
                            Text(
                                "Agregá causas con notas estratégicas cifradas de extremo a extremo (AES-256-GCM) y exportación PDF compatible con el límite de 15 MB de la CSJ.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                    }
                } else {
                    LazyColumn(
                        verticalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        items(activeCases, key = { it.id }) { item ->
                            val decryptedNote = remember(item.encryptedNotes) {
                                item.encryptedNotes?.let { EndToEndCryptoManager.decrypt(it) }.orEmpty()
                            }
                            Card(
                                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                                border = BorderStroke(0.8.dp, MaterialTheme.colorScheme.outline),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Column(
                                    modifier = Modifier.padding(12.dp),
                                    verticalArrangement = Arrangement.spacedBy(4.dp)
                                ) {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Text(
                                            text = "Exp. ${item.expedienteNumero} · ${item.fuero}",
                                            style = MaterialTheme.typography.labelMedium,
                                            color = MaterialTheme.colorScheme.secondary
                                        )
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            Icon(
                                                Icons.Default.Lock,
                                                contentDescription = "Cifrado E2E",
                                                tint = MaterialTheme.colorScheme.tertiary,
                                                modifier = Modifier.size(13.dp)
                                            )
                                            Spacer(Modifier.width(3.dp))
                                            Text(
                                                text = item.estado,
                                                style = MaterialTheme.typography.labelSmall,
                                                color = MaterialTheme.colorScheme.tertiary
                                            )
                                        }
                                    }
                                    Text(
                                        text = item.caratula,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                    Text(
                                        text = "${item.juzgado} (${item.circunscripcion})",
                                        style = MaterialTheme.typography.bodySmall,
                                        color = MaterialTheme.colorScheme.onSurfaceVariant
                                    )
                                    if (decryptedNote.isNotBlank()) {
                                        Surface(
                                            color = MaterialTheme.colorScheme.surfaceVariant,
                                            shape = RoundedCornerShape(8.dp),
                                            modifier = Modifier.fillMaxWidth()
                                        ) {
                                            Text(
                                                text = "Nota privada E2E: $decryptedNote",
                                                style = MaterialTheme.typography.bodySmall,
                                                modifier = Modifier.padding(8.dp)
                                            )
                                        }
                                    }
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.End
                                    ) {
                                        TextButton(
                                            onClick = {
                                                onExportCasePdf(
                                                    "Expediente ${item.expedienteNumero}",
                                                    "${item.caratula} · ${item.juzgado}",
                                                    listOf(
                                                        "CARÁTULA: ${item.caratula}",
                                                        "EXPEDIENTE N°: ${item.expedienteNumero} | FUERO: ${item.fuero} | ESTADO: ${item.estado}",
                                                        "SEDE: ${item.juzgado} — Circunscripción ${item.circunscripcion}",
                                                        "MEMORIAL / NOTAS RESERVADAS: ${decryptedNote.ifBlank { "Sin anotaciones reservadas." }}"
                                                    )
                                                )
                                            }
                                        ) {
                                            Icon(Icons.Default.PictureAsPdf, contentDescription = null, modifier = Modifier.size(16.dp))
                                            Spacer(Modifier.width(4.dp))
                                            Text("Exportar PDF CSJ (<15MB)")
                                        }
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 2. CALCULADORA DE PLAZOS PROCESALES PY + CALENDARIO
            1 -> {
                var daysInput by remember { mutableStateOf("5") }
                var titleInput by remember { mutableStateOf("Vencimiento Recurso de Apelación (Art. 396 CPC)") }
                var includeJanuaryRecess by remember { mutableStateOf(false) }

                val parsedDays = daysInput.toIntOrNull()?.coerceIn(1, 180) ?: 5
                val calcResult = remember(parsedDays, includeJanuaryRecess) {
                    ParaguayCalculators.calculateBusinessDeadline(
                        notificationEpochMillis = System.currentTimeMillis(),
                        businessDays = parsedDays,
                        includeJanuaryJudicialRecess = includeJanuaryRecess
                    )
                }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Text(
                                text = "Cómputo de Plazos Procesales Paraguayos",
                                style = MaterialTheme.typography.titleMedium,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Excluye sábados, domingos y feriados nacionales de Paraguay desde el día siguiente a la notificación (Arts. 145–147 CPC).",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            OutlinedTextField(
                                value = titleInput,
                                onValueChange = { titleInput = it },
                                label = { Text("Acto procesal / Plazo") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            OutlinedTextField(
                                value = daysInput,
                                onValueChange = { daysInput = it.filter { ch -> ch.isDigit() } },
                                label = { Text("Cantidad de días hábiles judiciales") },
                                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("deadline_days_input")
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                listOf("3" to "3d (AI)", "5" to "5d (SD)", "6" to "6d (Excep.)", "18" to "18d (Dem.)").forEach { (d, lbl) ->
                                    FilterChip(
                                        selected = daysInput == d,
                                        onClick = { daysInput = d },
                                        label = { Text(lbl, style = MaterialTheme.typography.labelSmall) }
                                    )
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Checkbox(
                                    checked = includeJanuaryRecess,
                                    onCheckedChange = { includeJanuaryRecess = it }
                                )
                                Text("Excluir Feria Judicial de Enero (CSJ)", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }

                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.5f)),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.secondary)
                    ) {
                        Column(
                            modifier = Modifier.padding(14.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp)
                        ) {
                            Text(
                                text = "Vencimiento Calculado: ${calcResult.dueDateFormatted}",
                                style = MaterialTheme.typography.titleMedium,
                                fontWeight = FontWeight.Bold,
                                color = MaterialTheme.colorScheme.primary
                            )
                            Text(
                                text = "Notificación base: ${calcResult.startDateFormatted} · ${calcResult.businessDaysCounted} días hábiles.",
                                style = MaterialTheme.typography.bodySmall
                            )
                            if (calcResult.skippedDaysDetail.isNotEmpty()) {
                                Text(
                                    text = "Días inhábiles excluidos: ${calcResult.skippedDaysDetail.take(4).joinToString(" | ")}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                            }
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Button(
                                    onClick = {
                                        onSaveDeadlineTask(
                                            titleInput.ifBlank { "Plazo $parsedDays días hábiles" },
                                            "Vence ${calcResult.dueDateFormatted} (Cómputo CPC Paraguay)",
                                            "CIVIL",
                                            calcResult.dueEpochMillis
                                        )
                                    },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Text("Guardar Plazo")
                                }
                                OutlinedButton(
                                    onClick = {
                                        CalendarIntegrationHelper.openDeviceCalendarInsert(
                                            context = context,
                                            title = titleInput,
                                            description = "Plazo judicial calculado en LexIAParaguay (${calcResult.businessDaysCounted} días hábiles).",
                                            location = "Poder Judicial Paraguay",
                                            startTimeMillis = calcResult.dueEpochMillis
                                        )
                                    },
                                    modifier = Modifier.weight(1f)
                                ) {
                                    Icon(Icons.Default.CalendarMonth, contentDescription = null, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("Calendario")
                                }
                            }
                        }
                    }
                }
            }

            // 3. CALCULADORAS JURÍDICAS PY (LABORAL + HONORARIOS)
            2 -> {
                var calcMode by remember { mutableIntStateOf(0) }
                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FilterChip(
                            selected = calcMode == 0,
                            onClick = { calcMode = 0 },
                            label = { Text("Liquidación Laboral (Ley 213/93)") }
                        )
                        FilterChip(
                            selected = calcMode == 1,
                            onClick = { calcMode = 1 },
                            label = { Text("Honorarios (Ley 1376/88)") }
                        )
                    }

                    if (calcMode == 0) {
                        var salaryText by remember { mutableStateOf("2899048") }
                        var yearsText by remember { mutableStateOf("3") }
                        var monthsYearText by remember { mutableStateOf("11") }
                        var vacDaysText by remember { mutableStateOf("12") }
                        var preavisoGiven by remember { mutableStateOf(false) }

                        val res = remember(salaryText, yearsText, monthsYearText, vacDaysText, preavisoGiven) {
                            ParaguayCalculators.calculateLaborLiquidation(
                                monthlySalaryGs = salaryText.toLongOrNull() ?: 2_899_048L,
                                yearsWorked = yearsText.toIntOrNull() ?: 1,
                                extraMonths = 0,
                                preavisoGiven = preavisoGiven,
                                pendingVacationDays = vacDaysText.toIntOrNull() ?: 0,
                                monthsWorkedInCurrentYear = monthsYearText.toIntOrNull() ?: 11
                            )
                        }

                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Column(
                                modifier = Modifier.padding(14.dp),
                                verticalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                OutlinedTextField(
                                    value = salaryText,
                                    onValueChange = { salaryText = it.filter(Char::isDigit) },
                                    label = { Text("Salario Mensual (Gs.)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    OutlinedTextField(
                                        value = yearsText,
                                        onValueChange = { yearsText = it.filter(Char::isDigit) },
                                        label = { Text("Años antigüedad") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                    OutlinedTextField(
                                        value = vacDaysText,
                                        onValueChange = { vacDaysText = it.filter(Char::isDigit) },
                                        label = { Text("Días vacac. pend.") },
                                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                        singleLine = true,
                                        modifier = Modifier.weight(1f)
                                    )
                                }
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Checkbox(checked = preavisoGiven, onCheckedChange = { preavisoGiven = it })
                                    Text("Empleador otorgó preaviso", style = MaterialTheme.typography.bodySmall)
                                }
                                Surface(
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text("Preaviso (${res.preavisoDays} d): ${ParaguayCalculators.formatGs(res.preavisoAmountGs)}", style = MaterialTheme.typography.bodySmall)
                                        Text("Indemnización (${res.indemnizacionDays} d): ${ParaguayCalculators.formatGs(res.indemnizacionAmountGs)}", style = MaterialTheme.typography.bodySmall)
                                        Text("Aguinaldo proporcional: ${ParaguayCalculators.formatGs(res.aguinaldoProporcionalGs)}", style = MaterialTheme.typography.bodySmall)
                                        Text("Vacaciones pendientes: ${ParaguayCalculators.formatGs(res.vacacionesProporcionalesGs)}", style = MaterialTheme.typography.bodySmall)
                                        Text(
                                            "TOTAL ESTIMADO: ${ParaguayCalculators.formatGs(res.totalGs)}",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(res.legalSummary, style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                    } else {
                        var montoText by remember { mutableStateOf("100000000") }
                        var proceso by remember { mutableStateOf("Juicio Ordinario Civil") }
                        val hon = remember(montoText, proceso) {
                            ParaguayCalculators.calculateHonorarios(
                                juicioAmountGs = montoText.toLongOrNull() ?: 100_000_000L,
                                procesoType = proceso
                            )
                        }
                        Card(
                            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                        ) {
                            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                OutlinedTextField(
                                    value = montoText,
                                    onValueChange = { montoText = it.filter(Char::isDigit) },
                                    label = { Text("Cuantía del Juicio (Gs.)") },
                                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth()
                                )
                                Row(
                                    modifier = Modifier.horizontalScroll(rememberScrollState()),
                                    horizontalArrangement = Arrangement.spacedBy(6.dp)
                                ) {
                                    listOf("Juicio Ordinario Civil", "Juicio Ejecutivo / Cobro", "Sucesión").forEach { p ->
                                        FilterChip(selected = proceso == p, onClick = { proceso = p }, label = { Text(p, style = MaterialTheme.typography.labelSmall) })
                                    }
                                }
                                Surface(
                                    color = MaterialTheme.colorScheme.secondaryContainer,
                                    shape = RoundedCornerShape(10.dp),
                                    modifier = Modifier.fillMaxWidth()
                                ) {
                                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
                                        Text("Rango Arancelario (${hon.minPercent}% - ${hon.maxPercent}%)", style = MaterialTheme.typography.titleSmall)
                                        Text("Mínimo: ${ParaguayCalculators.formatGs(hon.minAmountGs)}", style = MaterialTheme.typography.bodySmall)
                                        Text("Máximo: ${ParaguayCalculators.formatGs(hon.maxAmountGs)}", style = MaterialTheme.typography.bodySmall)
                                        Text(
                                            "Media Referencial: ${ParaguayCalculators.formatGs(hon.suggestedMidGs)}",
                                            style = MaterialTheme.typography.titleMedium,
                                            fontWeight = FontWeight.Bold,
                                            color = MaterialTheme.colorScheme.primary
                                        )
                                        Text(hon.legalBasis, style = MaterialTheme.typography.labelSmall)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // 4. AUDITORÍA, CIFRADO E2E, PERFIL Y WIDGET DE ESCRITORIO
            3 -> {
                var selectedRole by remember(userProfile) { mutableStateOf(userProfile?.role ?: "ABOGADO") }
                var matricula by remember(userProfile) { mutableStateOf(userProfile?.matriculaCsj.orEmpty()) }

                Column(
                    modifier = Modifier
                        .weight(1f)
                        .verticalScroll(rememberScrollState()),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.tertiary)
                                Spacer(Modifier.width(8.dp))
                                Text("Cifrado de Extremo a Extremo (AES-256-GCM)", style = MaterialTheme.typography.titleSmall)
                            }
                            Text(
                                "Las notas confidenciales y estrategias de expedientes se cifran localmente con clave hardware en AndroidKeyStore antes de sincronizarse.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.Fingerprint, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                                    Spacer(Modifier.width(8.dp))
                                    Text("Bloqueo biométrico al abrir", style = MaterialTheme.typography.bodyMedium)
                                }
                                Switch(
                                    checked = biometricEnabled,
                                    onCheckedChange = onToggleBiometric
                                )
                            }
                        }
                    }

                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Text("Perfil Profesional / Matrícula CSJ", style = MaterialTheme.typography.titleSmall)
                            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                                listOf("ABOGADO", "ESTUDIANTE", "CIUDADANO").forEach { r ->
                                    FilterChip(
                                        selected = selectedRole == r,
                                        onClick = { selectedRole = r },
                                        label = { Text(r, style = MaterialTheme.typography.labelSmall) }
                                    )
                                }
                            }
                            OutlinedTextField(
                                value = matricula,
                                onValueChange = { matricula = it },
                                label = { Text("Matrícula CSJ (opcional)") },
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth()
                            )
                            Button(
                                onClick = { onUpdateProfile(selectedRole, matricula) },
                                enabled = isOnline,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Text(if (isOnline) "Guardar en Perfil Sincronizado" else "Requiere conexión para perfil")
                            }
                        }
                    }

                    Card(
                        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
                        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
                    ) {
                        Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(Icons.Default.Widgets, contentDescription = null, tint = MaterialTheme.colorScheme.secondary)
                                Spacer(Modifier.width(8.dp))
                                Text("Widget de Escritorio Android", style = MaterialTheme.typography.titleSmall)
                            }
                            Text(
                                "Mantené presionada tu pantalla de inicio > Widgets > LexIAParaguay para acceder al instante a dictado de voz y próximos vencimientos.",
                                style = MaterialTheme.typography.bodySmall,
                                color = MaterialTheme.colorScheme.onSurfaceVariant
                            )
                            OutlinedButton(
                                onClick = {
                                    LexiaWidgetProvider.updateAllWidgets(
                                        context,
                                        "Despacho activo: ${activeCases.size} expedientes E2E · Modo Offline listo"
                                    )
                                    onShowToast("Widget de escritorio actualizado")
                                }
                            ) {
                                Text("Sincronizar Widget Ahora")
                            }
                        }
                    }
                }
            }
        }
    }

    if (showNewCaseDialog) {
        var expNum by remember { mutableStateOf("") }
        var caratula by remember { mutableStateOf("") }
        var fuero by remember { mutableStateOf("CIVIL") }
        var juzgado by remember { mutableStateOf("Juzgado de 1ra Instancia en lo Civil") }
        var circ by remember { mutableStateOf("Capital") }
        var privateNote by remember { mutableStateOf("") }

        AlertDialog(
            onDismissRequest = { showNewCaseDialog = false },
            title = { Text("Nuevo Expediente (E2E AES-256)") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = expNum,
                        onValueChange = { expNum = it },
                        label = { Text("N° de Expediente (ej. 412/2026)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = caratula,
                        onValueChange = { caratula = it },
                        label = { Text("Carátula") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = juzgado,
                        onValueChange = { juzgado = it },
                        label = { Text("Juzgado / Secretaría") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = circ,
                        onValueChange = { circ = it },
                        label = { Text("Circunscripción Judicial") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        listOf("CIVIL", "PENAL", "LABORAL", "NINEZ").forEach { f ->
                            FilterChip(selected = fuero == f, onClick = { fuero = f }, label = { Text(f, style = MaterialTheme.typography.labelSmall) })
                        }
                    }
                    OutlinedTextField(
                        value = privateNote,
                        onValueChange = { privateNote = it },
                        label = { Text("Estrategia privada (se cifrará E2E)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        onCreateCase(expNum, caratula, fuero, juzgado, circ, "ACTIVO", privateNote)
                        showNewCaseDialog = false
                    },
                    enabled = expNum.isNotBlank() && caratula.isNotBlank()
                ) {
                    Text("Guardar E2E")
                }
            },
            dismissButton = {
                TextButton(onClick = { showNewCaseDialog = false }) { Text("Cancelar") }
            }
        )
    }
}
