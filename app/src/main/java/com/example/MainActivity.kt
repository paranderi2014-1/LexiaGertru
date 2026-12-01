package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.filled.AccountBalance
import androidx.compose.material.icons.filled.FolderShared
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.outlined.AccountBalance
import androidx.compose.material.icons.outlined.FolderShared
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.auth.attemptAutoSignIn
import com.example.auth.authStateFlow
import com.example.auth.signOut
import com.example.core.EndToEndCryptoManager
import com.example.core.ThemePreferencesRepository
import com.example.core.configureAppCheck
import com.example.data.remote.LegalCase
import com.example.ui.LexiaWorkspaceViewModel
import com.example.ui.MainNavDestination
import com.example.ui.UiState
import com.example.ui.components.LexiaTopBar
import com.example.ui.components.VoiceCommandModal
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.ChatScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.DespachoScreen
import com.example.ui.screens.PortalsAndCourtsScreen
import com.example.ui.screens.RagLibraryScreen
import com.example.ui.theme.LexiaParaguayTheme
import com.example.ui.theme.ThemeMode
import com.example.widget.LexiaWidgetProvider
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private var pendingWidgetAction by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Inicializar App Check antes de habilitar UI o acceder a Firebase
        configureAppCheck(this, intent)
        pendingWidgetAction = intent?.getStringExtra(LexiaWidgetProvider.EXTRA_WIDGET_ACTION)

        enableEdgeToEdge()
        setContent {
            val context = LocalContext.current
            val scope = rememberCoroutineScope()
            val prefsRepo = remember(context) { ThemePreferencesRepository(context) }
            val themeMode by prefsRepo.themeMode.collectAsStateWithLifecycle(initialValue = ThemeMode.AUTO)
            val biometricLockPref by prefsRepo.biometricLockEnabled.collectAsStateWithLifecycle(initialValue = false)

            val authState by Firebase.auth.authStateFlow()
                .collectAsStateWithLifecycle(initialValue = Firebase.auth.currentUser)

            LexiaParaguayTheme(themeMode = themeMode) {
                val user = authState
                if (user == null) {
                    val credentialManager = remember(context) { CredentialManager.create(context) }
                    LaunchedEffect(Unit) {
                        attemptAutoSignIn(
                            context = context,
                            credentialManager = credentialManager,
                            onAuthSuccess = {},
                            onUnauthenticated = {},
                            scope = scope
                        )
                    }
                    AuthScreen(
                        themeMode = themeMode,
                        onCycleTheme = {
                            scope.launch { prefsRepo.cycleThemeMode(themeMode) }
                        },
                        onAuthSuccess = {}
                    )
                } else {
                    key(user.uid) {
                        var vaultUnlocked by remember(user.uid) { mutableStateOf(!biometricLockPref) }
                        LaunchedEffect(biometricLockPref) {
                            if (!biometricLockPref) {
                                vaultUnlocked = true
                            }
                        }

                        if (biometricLockPref && !vaultUnlocked) {
                            BiometricVaultGate(
                                onUnlocked = { vaultUnlocked = true },
                                onSignOut = {
                                    val cm = CredentialManager.create(context)
                                    signOut(cm, scope)
                                }
                            )
                        } else {
                            val vm: LexiaWorkspaceViewModel = viewModel(
                                key = user.uid,
                                factory = LexiaWorkspaceViewModel.factory(user.uid)
                            )
                            LexiaAuthenticatedShell(
                                viewModel = vm,
                                displayName = user.displayName ?: "Profesional LexIA",
                                widgetAction = pendingWidgetAction,
                                onConsumeWidgetAction = { pendingWidgetAction = null }
                            )
                        }
                    }
                }
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        pendingWidgetAction = intent.getStringExtra(LexiaWidgetProvider.EXTRA_WIDGET_ACTION)
    }
}

@Composable
private fun BiometricVaultGate(
    onUnlocked: () -> Unit,
    onSignOut: () -> Unit
) {
    val context = LocalContext.current
    var errorMsg by remember { mutableStateOf<String?>(null) }

    LaunchedEffect(Unit) {
        if (EndToEndCryptoManager.isDeviceBiometricAvailable(context)) {
            EndToEndCryptoManager.authenticateUser(
                context = context,
                onSuccess = onUnlocked,
                onError = { msg -> errorMsg = msg }
            )
        } else {
            onUnlocked()
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Card(
            modifier = Modifier.widthIn(max = 440.dp),
            colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = "Bóveda E2E bloqueada",
                        tint = MaterialTheme.colorScheme.secondary,
                        modifier = Modifier.size(32.dp)
                    )
                }
                Text(
                    text = "Bóveda Jurídica Protegida",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.Center
                )
                Text(
                    text = "Confirmá tu huella, rostro o PIN para descifrar tus expedientes y notas E2E.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MaterialTheme.colorScheme.onSurfaceVariant,
                    textAlign = TextAlign.Center
                )
                if (errorMsg != null) {
                    Text(
                        text = errorMsg!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        textAlign = TextAlign.Center
                    )
                }
                Button(
                    onClick = {
                        errorMsg = null
                        EndToEndCryptoManager.authenticateUser(
                            context = context,
                            onSuccess = onUnlocked,
                            onError = { msg -> errorMsg = msg }
                        )
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary),
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                        .testTag("biometric_unlock_button")
                ) {
                    Text("Desbloquear Estudio")
                }
                OutlinedButton(
                    onClick = onSignOut,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(48.dp)
                ) {
                    Text("Cerrar sesión")
                }
            }
        }
    }
}

@Composable
private fun LexiaAuthenticatedShell(
    viewModel: LexiaWorkspaceViewModel,
    displayName: String,
    widgetAction: String?,
    onConsumeWidgetAction: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val snackbarHostState = remember { SnackbarHostState() }

    val selectedDest by viewModel.selectedDestination.collectAsStateWithLifecycle()
    val isOnline by viewModel.isOnline.collectAsStateWithLifecycle()
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val biometricEnabled by viewModel.biometricLockEnabled.collectAsStateWithLifecycle()
    val pendingSyncCount by viewModel.pendingSyncCount.collectAsStateWithLifecycle()
    val toastMessage by viewModel.toastMessage.collectAsStateWithLifecycle()

    val userProfile by viewModel.userProfile.collectAsStateWithLifecycle()
    val casesState by viewModel.casesState.collectAsStateWithLifecycle()
    val offlineCases by viewModel.offlineCases.collectAsStateWithLifecycle()
    val tasksState by viewModel.tasksState.collectAsStateWithLifecycle()
    val offlineTasks by viewModel.offlineTasks.collectAsStateWithLifecycle()

    val chatThreads by viewModel.chatThreads.collectAsStateWithLifecycle()
    val activeThreadId by viewModel.activeThreadId.collectAsStateWithLifecycle()
    val activeMessages by viewModel.activeMessages.collectAsStateWithLifecycle()
    val chatStreamState by viewModel.chatStreamState.collectAsStateWithLifecycle()
    val selectedAiMode by viewModel.selectedAiMode.collectAsStateWithLifecycle()
    val selectedLegalScope by viewModel.selectedLegalScope.collectAsStateWithLifecycle()

    val ragQuery by viewModel.ragQuery.collectAsStateWithLifecycle()
    val ragFueroFilter by viewModel.ragFueroFilter.collectAsStateWithLifecycle()
    val ragOnlyUserDocs by viewModel.ragOnlyUserDocs.collectAsStateWithLifecycle()
    val ragResults by viewModel.ragResults.collectAsStateWithLifecycle()
    val predictiveSuggestions by viewModel.predictiveSuggestions.collectAsStateWithLifecycle()

    val mapsGroundingResult by viewModel.mapsGroundingResult.collectAsStateWithLifecycle()

    val isListening by viewModel.voiceManager.isListening.collectAsStateWithLifecycle()
    val partialTranscript by viewModel.voiceManager.partialTranscript.collectAsStateWithLifecycle()
    val speakingMessageId by viewModel.voiceManager.speakingMessageId.collectAsStateWithLifecycle()
    val voiceError by viewModel.voiceManager.voiceError.collectAsStateWithLifecycle()
    val voiceModalOpen by viewModel.voiceCommandSheetOpen.collectAsStateWithLifecycle()

    // Procesar acciones del Widget de Escritorio
    LaunchedEffect(widgetAction) {
        when (widgetAction) {
            LexiaWidgetProvider.ACTION_OPEN_VOICE -> {
                viewModel.setVoiceCommandSheetOpen(true)
                onConsumeWidgetAction()
            }
            LexiaWidgetProvider.ACTION_OPEN_CHAT -> {
                viewModel.navigateTo(MainNavDestination.CHAT)
                onConsumeWidgetAction()
            }
        }
    }

    LaunchedEffect(toastMessage) {
        val msg = toastMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            viewModel.consumeToast()
        }
    }

    BackHandler(enabled = selectedDest != MainNavDestination.INICIO) {
        viewModel.navigateTo(MainNavDestination.INICIO)
    }

    val activeCasesCount = when (val cs = casesState) {
        is UiState.Success<List<LegalCase>> -> cs.data.size
        else -> offlineCases.size
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            containerColor = MaterialTheme.colorScheme.background,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            topBar = {
                LexiaTopBar(
                    isOnline = isOnline,
                    pendingSyncCount = pendingSyncCount,
                    themeMode = themeMode,
                    onCycleTheme = { viewModel.cycleThemeMode() },
                    onOpenVoice = { viewModel.setVoiceCommandSheetOpen(true) },
                    onSignOut = {
                        val cm = CredentialManager.create(context)
                        signOut(cm, scope)
                    }
                )
            },
            bottomBar = {
                if (!useNavigationRail) {
                    LexiaBottomBar(
                        selected = selectedDest,
                        onSelect = { viewModel.navigateTo(it) }
                    )
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useNavigationRail) {
                    LexiaNavRail(
                        selected = selectedDest,
                        onSelect = { viewModel.navigateTo(it) }
                    )
                }

                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxHeight(),
                    contentAlignment = Alignment.TopCenter
                ) {
                    Box(
                        modifier = Modifier
                            .widthIn(max = 980.dp)
                            .fillMaxSize()
                    ) {
                        when (selectedDest) {
                            MainNavDestination.INICIO -> DashboardScreen(
                                displayName = userProfile?.displayName ?: displayName,
                                isOnline = isOnline,
                                tasksState = tasksState,
                                offlineTasks = offlineTasks,
                                casesCount = activeCasesCount,
                                onOpenVoice = { viewModel.setVoiceCommandSheetOpen(true) },
                                onNavigate = { viewModel.navigateTo(it) },
                                onCreateTask = { titulo, detalle, cat, fuero, due ->
                                    viewModel.createTask(context, titulo, detalle, cat, fuero, due)
                                },
                                onToggleTask = { tid, comp ->
                                    viewModel.toggleTaskCompleted(tid, comp)
                                },
                                onMarkCalendarSynced = { tid ->
                                    viewModel.markCalendarSynced(tid)
                                }
                            )

                            MainNavDestination.CHAT -> ChatScreen(
                                threads = chatThreads,
                                activeThreadId = activeThreadId,
                                messages = activeMessages,
                                streamState = chatStreamState,
                                selectedMode = selectedAiMode,
                                selectedScope = selectedLegalScope,
                                speakingMessageId = speakingMessageId,
                                isListening = isListening,
                                voiceManager = viewModel.voiceManager,
                                onSelectMode = { viewModel.selectAiMode(it) },
                                onSelectScope = { viewModel.selectLegalScope(it) },
                                onSelectThread = { viewModel.selectThread(it) },
                                onNewThread = { viewModel.startNewChatThread() },
                                onSendPrompt = { text, speak -> viewModel.sendChatPrompt(text, speak) },
                                onSaveCitation = { ley, art, fuero, res, url ->
                                    viewModel.saveCitationToCloud(ley, art, fuero, res, url)
                                },
                                onExportPdf = { title, sub, paragraphs ->
                                    viewModel.exportPdfForCsj(context, title, sub, paragraphs)
                                },
                                onShowToast = { viewModel.showToast(it) }
                            )

                            MainNavDestination.RAG -> RagLibraryScreen(
                                query = ragQuery,
                                fueroFilter = ragFueroFilter,
                                onlyUserDocs = ragOnlyUserDocs,
                                results = ragResults,
                                predictiveSuggestions = predictiveSuggestions,
                                voiceManager = viewModel.voiceManager,
                                onQueryChange = { viewModel.updateRagQuery(it) },
                                onFueroChange = { viewModel.updateRagFueroFilter(it) },
                                onToggleUserDocs = { viewModel.toggleRagUserDocs(it) },
                                onImportUri = { uri, fuero -> viewModel.importUserDocumentUri(uri, fuero) },
                                onImportPlainText = { title, text, fuero ->
                                    viewModel.importUserDocumentText(title, text, fuero)
                                },
                                onConsultInChat = { title, law, art, text ->
                                    viewModel.askRagChunkInChat(title, law, art, text)
                                },
                                onSaveCitation = { ley, art, fuero, res, url ->
                                    viewModel.saveCitationToCloud(ley, art, fuero, res, url)
                                }
                            )

                            MainNavDestination.DESPACHO -> DespachoScreen(
                                casesState = casesState,
                                offlineCases = offlineCases,
                                userProfile = userProfile,
                                biometricEnabled = biometricEnabled,
                                isOnline = isOnline,
                                onCreateCase = { exp, car, fuero, juzg, circ, est, note ->
                                    viewModel.createCase(exp, car, fuero, juzg, circ, est, note)
                                },
                                onSaveDeadlineTask = { titulo, det, fuero, due ->
                                    viewModel.createTask(context, titulo, det, "PLAZO", fuero, due)
                                },
                                onExportCasePdf = { title, sub, paragraphs ->
                                    viewModel.exportPdfForCsj(context, title, sub, paragraphs)
                                },
                                onToggleBiometric = { viewModel.toggleBiometricLock(it) },
                                onUpdateProfile = { role, mat ->
                                    viewModel.updateProfileRoleAndMatricula(role, mat)
                                },
                                onShowToast = { viewModel.showToast(it) }
                            )

                            MainNavDestination.SEDES -> PortalsAndCourtsScreen(
                                mapsGroundingResult = mapsGroundingResult,
                                onSearchMapsGrounding = { viewModel.searchCourtsWithMaps(it) }
                            )
                        }
                    }
                }
            }
        }

        if (voiceModalOpen) {
            VoiceCommandModal(
                voiceManager = viewModel.voiceManager,
                isListening = isListening,
                partialTranscript = partialTranscript,
                voiceError = voiceError,
                onDismiss = { viewModel.setVoiceCommandSheetOpen(false) },
                onTranscriptSubmitted = { transcript ->
                    viewModel.handleVoiceTranscript(context, transcript)
                }
            )
        }
    }
}

private data class NavItemSpec(
    val destination: MainNavDestination,
    val shortLabel: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector,
    val testTag: String
)

private val NAV_ITEMS = listOf(
    NavItemSpec(
        destination = MainNavDestination.INICIO,
        shortLabel = "Inicio",
        selectedIcon = Icons.Filled.Home,
        unselectedIcon = Icons.Outlined.Home,
        testTag = "nav_inicio"
    ),
    NavItemSpec(
        destination = MainNavDestination.CHAT,
        shortLabel = "Chat IA",
        selectedIcon = Icons.AutoMirrored.Filled.Chat,
        unselectedIcon = Icons.AutoMirrored.Outlined.Chat,
        testTag = "nav_chat"
    ),
    NavItemSpec(
        destination = MainNavDestination.RAG,
        shortLabel = "Códigos",
        selectedIcon = Icons.Filled.MenuBook,
        unselectedIcon = Icons.Outlined.MenuBook,
        testTag = "nav_rag"
    ),
    NavItemSpec(
        destination = MainNavDestination.DESPACHO,
        shortLabel = "Despacho",
        selectedIcon = Icons.Filled.FolderShared,
        unselectedIcon = Icons.Outlined.FolderShared,
        testTag = "nav_despacho"
    ),
    NavItemSpec(
        destination = MainNavDestination.SEDES,
        shortLabel = "Sedes",
        selectedIcon = Icons.Filled.AccountBalance,
        unselectedIcon = Icons.Outlined.AccountBalance,
        testTag = "nav_sedes"
    )
)

@Composable
private fun LexiaBottomBar(
    selected: MainNavDestination,
    onSelect: (MainNavDestination) -> Unit
) {
    NavigationBar(
        containerColor = MaterialTheme.colorScheme.surface,
        tonalElevation = 2.dp
    ) {
        NAV_ITEMS.forEach { item ->
            val isSelected = selected == item.destination
            NavigationBarItem(
                selected = isSelected,
                onClick = { onSelect(item.destination) },
                icon = {
                    Icon(
                        imageVector = if (isSelected) item.selectedIcon else item.unselectedIcon,
                        contentDescription = item.destination.label
                    )
                },
                label = {
                    Text(
                        text = item.shortLabel,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.primary,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                    indicatorColor = MaterialTheme.colorScheme.secondaryContainer,
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                ),
                modifier = Modifier.testTag(item.testTag)
            )
        }
    }
}

@Composable
private fun LexiaNavRail(
    selected: MainNavDestination,
    onSelect: (MainNavDestination) -> Unit
) {
    NavigationRail(
        containerColor = MaterialTheme.colorScheme.surface
    ) {
        Spacer(Modifier.height(8.dp))
        NAV_ITEMS.forEach { item ->
            val isSelected = selected == item.destination
            NavigationRailItem(
                selected = isSelected,
                onClick = { onSelect(item.destination) },
                icon = {
                    Icon(
                        imageVector = if (isSelected) item.selectedIcon else item.unselectedIcon,
                        contentDescription = item.destination.label
                    )
                },
                label = {
                    Text(
                        text = item.shortLabel,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                },
                colors = NavigationRailItemDefaults.colors(
                    selectedIconColor = MaterialTheme.colorScheme.primary,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                    indicatorColor = MaterialTheme.colorScheme.secondaryContainer,
                    unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant,
                    unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant
                ),
                modifier = Modifier.testTag(item.testTag)
            )
        }
    }
}
