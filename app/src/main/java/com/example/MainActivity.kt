package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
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
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.rounded.WarningAmber
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.ui.Alignment
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Psychology
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Transform
import androidx.compose.material3.ExtendedFloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.core.configureAppCheck
import com.example.core.signOutUser
import com.example.data.MedxRepository
import com.example.data.TutorRepository
import com.example.data.toGeneratedQuestions
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.DashboardScreen
import com.example.ui.screens.DocumentEditorScreen
import com.example.ui.screens.FileConverterScreen
import com.example.ui.screens.MockTestScreen
import com.example.ui.screens.NcertExplorerScreen
import com.example.ui.screens.NotesStudioScreen
import com.example.ui.screens.PerformanceTrackerScreen
import com.example.ui.screens.QuestionMakerScreen
import com.example.ui.screens.tutor.ImageStudioScreen
import com.example.ui.screens.tutor.LiveWhiteboardScreen
import com.example.ui.screens.tutor.StudyPlannerScreen
import com.example.ui.screens.tutor.TextCorrectionScreen
import com.example.ui.screens.tutor.TutorChatScreen
import com.example.ui.screens.tutor.TutorHubScreen
import com.example.ui.screens.tutor.VoiceTutorScreen
import com.example.ui.theme.MedxAliulTheme
import com.example.ui.theme.MedxBackgroundBrush
import com.example.ui.theme.MedxElectricBlue
import com.example.ui.theme.MedxNavyDeep
import com.example.ui.theme.MedxNavySurface
import com.example.ui.theme.MedxRoyalViolet
import com.example.ui.theme.MedxTextMuted
import com.example.ui.theme.MedxTextPrimary
import com.example.viewmodel.MedxViewModel
import com.example.viewmodel.TutorViewModel
import com.google.firebase.Firebase
import com.google.firebase.FirebaseApp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth

private const val ROUTE_DASHBOARD = "dashboard"
private const val ROUTE_QUESTION_MAKER = "question_maker"
private const val ROUTE_NOTES_STUDIO = "notes_studio"
private const val ROUTE_FILE_CONVERTER = "file_converter"
private const val ROUTE_MOCK_TEST = "mock_test"
private const val ROUTE_PERFORMANCE = "performance"
private const val ROUTE_NCERT_EXPLORER = "ncert_explorer"
private const val ROUTE_EDITOR = "document_editor"

// AI Tutor System Routes
private const val ROUTE_AI_TUTOR = "ai_tutor"
private const val ROUTE_TUTOR_CHAT = "tutor_chat"
private const val ROUTE_TUTOR_VOICE = "tutor_voice"
private const val ROUTE_TUTOR_PLANNER = "tutor_planner"
private const val ROUTE_TUTOR_IMAGES = "tutor_images"
private const val ROUTE_TUTOR_TEXT_FIX = "tutor_text_fix"
private const val ROUTE_TUTOR_WHITEBOARD = "tutor_whiteboard"

private data class NavDestination(
    val route: String,
    val label: String,
    val icon: ImageVector
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure App Check with launch intent before any UI or Firebase operations.
        val initialFirebaseReady = configureAppCheck(this, intent)

        enableEdgeToEdge()

        setContent {
            MedxAliulTheme {
                MedxRootApp(initialFirebaseReady = initialFirebaseReady)
            }
        }
    }
}

@Composable
private fun MedxRootApp(initialFirebaseReady: Boolean) {
    val context = LocalContext.current
    var firebaseReady by remember { mutableStateOf(initialFirebaseReady && FirebaseApp.getApps(context).isNotEmpty()) }

    if (!firebaseReady) {
        FirebaseConfigMissingScreen(
            packageName = BuildConfig.APPLICATION_ID,
            onRetry = {
                firebaseReady = configureAppCheck(context, context.findActivityOrNull()?.intent)
            }
        )
        return
    }

    var currentUser by remember {
        mutableStateOf(
            try { Firebase.auth.currentUser } catch (_: Exception) { null }
        )
    }

    DisposableEffect(firebaseReady) {
        val auth = try { Firebase.auth } catch (_: Exception) { null }
        if (auth == null) {
            firebaseReady = false
            return@DisposableEffect onDispose {}
        }
        val listener = FirebaseAuth.AuthStateListener { a ->
            currentUser = a.currentUser
        }
        auth.addAuthStateListener(listener)
        onDispose { auth.removeAuthStateListener(listener) }
    }

    val user = currentUser
    if (user == null) {
        AuthScreen(onAuthSuccess = {
            currentUser = try { Firebase.auth.currentUser } catch (_: Exception) { null }
        })
    } else {
        val uid = user.uid
        val displayName = user.displayName?.takeIf { it.isNotBlank() } ?: "Aspirant"
        key(uid) {
            MedxAuthenticatedApp(
                currentUserId = uid,
                userDisplayName = displayName
            )
        }
    }
}

private fun android.content.Context.findActivityOrNull(): android.app.Activity? {
    var ctx: android.content.Context? = this
    while (ctx is android.content.ContextWrapper) {
        if (ctx is android.app.Activity) return ctx
        ctx = ctx.baseContext
    }
    return null
}

@Composable
private fun FirebaseConfigMissingScreen(
    packageName: String,
    onRetry: () -> Unit
) {
    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MedxBackgroundBrush)
            .windowInsetsPadding(WindowInsets.safeDrawing)
            .padding(24.dp),
        contentAlignment = Alignment.Center
    ) {
        Surface(
            color = MedxNavySurface,
            shape = androidx.compose.foundation.shape.RoundedCornerShape(22.dp),
            border = androidx.compose.foundation.BorderStroke(1.dp, MedxRoyalViolet.copy(alpha = 0.55f))
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Icon(
                    Icons.Rounded.WarningAmber,
                    contentDescription = "Configuration required",
                    tint = Color(0xFFF59E0B),
                    modifier = Modifier.size(48.dp)
                )
                Text(
                    "Firebase Configuration Required",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MedxTextPrimary,
                    textAlign = TextAlign.Center
                )
                Text(
                    "Firebase configuration is missing from this APK build. Download google-services.json from Firebase Console for package $packageName, place it at app/google-services.json, and rebuild.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = MedxTextMuted,
                    textAlign = TextAlign.Center
                )
                Spacer(Modifier.height(6.dp))
                Button(
                    onClick = onRetry,
                    colors = ButtonDefaults.buttonColors(containerColor = MedxRoyalViolet)
                ) {
                    Text("Retry Initialization", color = Color.White)
                }
            }
        }
    }
}

@Composable
private fun MedxAuthenticatedApp(
    currentUserId: String,
    userDisplayName: String
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    val vm: MedxViewModel = viewModel(
        key = currentUserId,
        factory = viewModelFactory {
            initializer {
                MedxViewModel(repository = MedxRepository(context.applicationContext))
            }
        }
    )

    val tutorVm: TutorViewModel = viewModel(
        key = "${currentUserId}_tutor",
        factory = viewModelFactory {
            initializer {
                TutorViewModel(repository = TutorRepository(context.applicationContext))
            }
        }
    )

    val navController = rememberNavController()
    val backStack by navController.currentBackStackEntryAsState()
    val currentRoute = backStack?.destination?.route ?: ROUTE_DASHBOARD
    val snackbarHostState = remember { SnackbarHostState() }

    val toastMessage by vm.toastMessage.collectAsStateWithLifecycle()
    LaunchedEffect(toastMessage) {
        val msg = toastMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            vm.clearToast()
        }
    }

    val tutorToast by tutorVm.toastMessage.collectAsStateWithLifecycle()
    LaunchedEffect(tutorToast) {
        val msg = tutorToast
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg)
            tutorVm.clearToast()
        }
    }

    val docsState by vm.documentsState.collectAsStateWithLifecycle()
    val promptsState by vm.promptsState.collectAsStateWithLifecycle()
    val setsState by vm.questionSetsState.collectAsStateWithLifecycle()
    val resultsState by vm.testResultsState.collectAsStateWithLifecycle()
    val ncertProgressState by vm.ncertProgressState.collectAsStateWithLifecycle()
    val prefillSubject by vm.prefillSubject.collectAsStateWithLifecycle()
    val prefillChapter by vm.prefillChapter.collectAsStateWithLifecycle()
    val questionsState by vm.questionsState.collectAsStateWithLifecycle()
    val notesState by vm.notesState.collectAsStateWithLifecycle()
    val uploadedFiles by vm.uploadedFiles.collectAsStateWithLifecycle()
    val exactPdf by vm.exactSourcePdf.collectAsStateWithLifecycle()
    val exactRef by vm.exactReferenceImage.collectAsStateWithLifecycle()
    val exactReport by vm.exactReport.collectAsStateWithLifecycle()
    val converterState by vm.converterState.collectAsStateWithLifecycle()
    val converterProgress by vm.converterProgressLabel.collectAsStateWithLifecycle()
    val editorState by vm.editorState.collectAsStateWithLifecycle()
    val mockTestState by vm.mockTestState.collectAsStateWithLifecycle()
    val mockGenState by vm.mockGenerationState.collectAsStateWithLifecycle()
    val ncertExplainState by vm.ncertExplainState.collectAsStateWithLifecycle()

    // AI Tutor States
    val tutorLanguage by tutorVm.language.collectAsStateWithLifecycle()
    val chatSessionsState by tutorVm.chatSessionsState.collectAsStateWithLifecycle()
    val studyPlansState by tutorVm.studyPlansState.collectAsStateWithLifecycle()
    val whiteboardLessonsState by tutorVm.whiteboardLessonsState.collectAsStateWithLifecycle()
    val activeChatTitle by tutorVm.activeChatTitle.collectAsStateWithLifecycle()
    val chatMessages by tutorVm.chatMessages.collectAsStateWithLifecycle()
    val chatStreamState by tutorVm.chatStreamState.collectAsStateWithLifecycle()
    val plannerGenState by tutorVm.plannerGenState.collectAsStateWithLifecycle()
    val imageGenState by tutorVm.imageGenState.collectAsStateWithLifecycle()
    val imageUnderstandState by tutorVm.imageUnderstandState.collectAsStateWithLifecycle()
    val correctionState by tutorVm.correctionState.collectAsStateWithLifecycle()
    val whiteboardTitle by tutorVm.whiteboardTitle.collectAsStateWithLifecycle()
    val whiteboardSteps by tutorVm.whiteboardSteps.collectAsStateWithLifecycle()
    val activeStepIndex by tutorVm.activeStepIndex.collectAsStateWithLifecycle()
    val whiteboardGenState by tutorVm.whiteboardGenState.collectAsStateWithLifecycle()
    val whiteboardDoubtState by tutorVm.whiteboardDoubtState.collectAsStateWithLifecycle()

    val navItems = remember {
        listOf(
            NavDestination(ROUTE_DASHBOARD, "Home", Icons.Rounded.Home),
            NavDestination(ROUTE_QUESTION_MAKER, "MCQs", Icons.Rounded.Quiz),
            NavDestination(ROUTE_NOTES_STUDIO, "Notes", Icons.Rounded.AutoAwesome),
            NavDestination(ROUTE_FILE_CONVERTER, "Convert", Icons.Rounded.Transform),
            NavDestination(ROUTE_MOCK_TEST, "Mock", Icons.Rounded.Timer),
            NavDestination(ROUTE_NCERT_EXPLORER, "NCERT", Icons.AutoMirrored.Rounded.MenuBook)
        )
    }

    val tutorRoutes = remember {
        setOf(
            ROUTE_AI_TUTOR, ROUTE_TUTOR_CHAT, ROUTE_TUTOR_VOICE,
            ROUTE_TUTOR_PLANNER, ROUTE_TUTOR_IMAGES, ROUTE_TUTOR_TEXT_FIX, ROUTE_TUTOR_WHITEBOARD
        )
    }

    fun navigateTo(route: String) {
        if (route in tutorRoutes) {
            navController.navigate(route) { launchSingleTop = true }
            return
        }
        navController.navigate(route) {
            popUpTo(navController.graph.findStartDestination().id) { saveState = true }
            launchSingleTop = true
            restoreState = true
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MedxBackgroundBrush)
    ) {
        val useRail = maxWidth >= 700.dp

        Scaffold(
            containerColor = Color.Transparent,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets.safeDrawing,
            floatingActionButton = {
                if (currentRoute == ROUTE_DASHBOARD) {
                    ExtendedFloatingActionButton(
                        onClick = { navigateTo(ROUTE_AI_TUTOR) },
                        icon = { Icon(Icons.Rounded.Psychology, contentDescription = null) },
                        text = { Text("AI Tutor") },
                        containerColor = MedxRoyalViolet,
                        contentColor = Color.White
                    )
                }
            },
            bottomBar = {
                if (!useRail && currentRoute !in tutorRoutes) {
                    NavigationBar(
                        containerColor = MedxNavySurface,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        navItems.forEach { item ->
                            val selected = currentRoute == item.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = { navigateTo(item.route) },
                                icon = { Icon(item.icon, contentDescription = item.label) },
                                label = { Text(item.label, maxLines = 1) },
                                colors = NavigationBarItemDefaults.colors(
                                    selectedIconColor = MedxElectricBlue,
                                    selectedTextColor = MedxElectricBlue,
                                    indicatorColor = MedxRoyalViolet.copy(alpha = 0.25f),
                                    unselectedIconColor = MedxTextMuted,
                                    unselectedTextColor = MedxTextMuted
                                )
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (useRail) {
                    NavigationRail(
                        containerColor = MedxNavySurface,
                        modifier = Modifier
                            .fillMaxHeight()
                            .windowInsetsPadding(WindowInsets.navigationBars)
                    ) {
                        navItems.forEach { item ->
                            val selected = currentRoute == item.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = { navigateTo(item.route) },
                                icon = { Icon(item.icon, contentDescription = item.label) },
                                label = { Text(item.label) },
                                colors = NavigationRailItemDefaults.colors(
                                    selectedIconColor = MedxElectricBlue,
                                    selectedTextColor = MedxElectricBlue,
                                    indicatorColor = MedxRoyalViolet.copy(alpha = 0.25f),
                                    unselectedIconColor = MedxTextMuted,
                                    unselectedTextColor = MedxTextMuted
                                )
                            )
                        }
                        NavigationRailItem(
                            selected = currentRoute in tutorRoutes,
                            onClick = { navigateTo(ROUTE_AI_TUTOR) },
                            icon = { Icon(Icons.Rounded.Psychology, contentDescription = "AI Tutor") },
                            label = { Text("Tutor") },
                            colors = NavigationRailItemDefaults.colors(
                                selectedIconColor = MedxElectricBlue,
                                selectedTextColor = MedxElectricBlue,
                                indicatorColor = MedxRoyalViolet.copy(alpha = 0.25f),
                                unselectedIconColor = MedxTextMuted,
                                unselectedTextColor = MedxTextMuted
                            )
                        )
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    NavHost(
                        navController = navController,
                        startDestination = ROUTE_DASHBOARD
                    ) {
                        composable(ROUTE_DASHBOARD) {
                            DashboardScreen(
                                userDisplayName = userDisplayName,
                                documentsState = docsState,
                                testResultsState = resultsState,
                                ncertProgressState = ncertProgressState,
                                onNavigate = { target -> navigateTo(target) },
                                onOpenDocument = { doc ->
                                    vm.openSavedDocument(doc)
                                    navController.navigate(ROUTE_EDITOR)
                                },
                                onOpenNewEditor = { navController.navigate(ROUTE_EDITOR) },
                                onSignOut = {
                                    try {
                                        signOutUser(CredentialManager.create(context), scope)
                                    } catch (_: Exception) {
                                        try { Firebase.auth.signOut() } catch (_: Exception) {}
                                    }
                                }
                            )
                        }

                        composable(ROUTE_QUESTION_MAKER) {
                            QuestionMakerScreen(
                                prefillSubject = prefillSubject,
                                prefillChapter = prefillChapter,
                                questionsState = questionsState,
                                onGenerate = vm::generateQuestions,
                                onSaveSet = vm::saveCurrentQuestionSet,
                                onLaunchAsMockTest = { title, subj, chap, qs ->
                                    vm.startMockTestWithQuestions(
                                        title = title,
                                        subject = subj,
                                        chapters = listOf(chap),
                                        questions = qs,
                                        durationMinutes = (qs.size * 2).coerceAtLeast(5)
                                    )
                                    navigateTo(ROUTE_MOCK_TEST)
                                }
                            )
                        }

                        composable(ROUTE_NOTES_STUDIO) {
                            NotesStudioScreen(
                                prefillSubject = prefillSubject,
                                prefillChapter = prefillChapter,
                                notesState = notesState,
                                savedPromptsState = promptsState,
                                onGenerateNotes = vm::generateNotes,
                                onAiEdit = vm::applyAiEditToNotes,
                                onSavePrompt = vm::savePrompt,
                                onDeletePrompt = vm::deletePrompt,
                                onMarkPromptUsed = vm::markPromptUsed,
                                onOpenInEditor = { navController.navigate(ROUTE_EDITOR) },
                                onToast = vm::postToast
                            )
                        }

                        composable(ROUTE_FILE_CONVERTER) {
                            FileConverterScreen(
                                uploadedFiles = uploadedFiles,
                                exactSourcePdf = exactPdf,
                                exactReferenceImage = exactRef,
                                exactReport = exactReport,
                                converterState = converterState,
                                progressLabel = converterProgress,
                                onAddSourceUris = { uris -> vm.addSourceUris(context, uris) },
                                onRemoveSourceFile = vm::removeSourceFile,
                                onSetExactPdf = { uri -> vm.setExactSourcePdf(context, uri) },
                                onSetExactRefImage = { uri -> vm.setExactReferenceImage(context, uri) },
                                onRunSmartConversion = { fmt, prompt ->
                                    vm.runSmartConversion(context, fmt, prompt)
                                },
                                onRunExactConversion = { inst ->
                                    vm.runExactHandwrittenConversion(context, inst)
                                },
                                onOpenInEditor = { navController.navigate(ROUTE_EDITOR) },
                                onToast = vm::postToast
                            )
                        }

                        composable(ROUTE_MOCK_TEST) {
                            MockTestScreen(
                                activeTest = mockTestState,
                                generationState = mockGenState,
                                savedSetsState = setsState,
                                onGenerateAndStart = vm::generateAndStartMockTest,
                                onStartFromSavedSet = { set ->
                                    vm.startMockTestWithQuestions(
                                        title = set.title,
                                        subject = set.subject,
                                        chapters = listOfNotNull(set.chapter.takeIf { it.isNotBlank() }),
                                        questions = set.toGeneratedQuestions(),
                                        durationMinutes = (set.questionCount.toInt() * 2).coerceAtLeast(5)
                                    )
                                },
                                onSelectAnswer = vm::selectMockAnswer,
                                onToggleReview = vm::toggleMockReview,
                                onGoToQuestion = vm::goToMockQuestion,
                                onTickTimer = vm::tickMockTimer,
                                onSubmitTest = vm::submitMockTest,
                                onCloseTest = vm::closeMockTest
                            )
                        }

                        composable(ROUTE_PERFORMANCE) {
                            PerformanceTrackerScreen(
                                resultsState = resultsState,
                                ncertProgressState = ncertProgressState,
                                onTakeMockTest = { navigateTo(ROUTE_MOCK_TEST) },
                                onPracticeWeakTopic = { subj, topic ->
                                    vm.setPrefill(subj, topic)
                                    navigateTo(ROUTE_QUESTION_MAKER)
                                }
                            )
                        }

                        composable(ROUTE_NCERT_EXPLORER) {
                            NcertExplorerScreen(
                                progressState = ncertProgressState,
                                explainState = ncertExplainState,
                                onExplainChapter = vm::explainNcertChapter,
                                onClearExplain = vm::clearNcertExplain,
                                onUpdateProgress = vm::updateChapterProgress,
                                onOpenQuestionMaker = { subj, chap ->
                                    vm.setPrefill(subj, chap)
                                    navigateTo(ROUTE_QUESTION_MAKER)
                                },
                                onOpenNotesStudio = { subj, chap ->
                                    vm.setPrefill(subj, chap)
                                    navigateTo(ROUTE_NOTES_STUDIO)
                                }
                            )
                        }

                        composable(ROUTE_EDITOR) {
                            DocumentEditorScreen(
                                editorState = editorState,
                                onTitleChange = { vm.updateEditorMeta(title = it) },
                                onContentChange = { vm.updateEditorContent(it) },
                                onUndo = vm::undoEditor,
                                onRedo = vm::redoEditor,
                                onSaveToCloud = vm::saveEditorDocument,
                                onAiRewrite = { inst -> vm.applyAiEditToNotes(editorState.content, inst) },
                                onToast = vm::postToast
                            )
                        }

                        // --- AI Tutor System Destinations ---
                        composable(ROUTE_AI_TUTOR) {
                            TutorHubScreen(
                                language = tutorLanguage,
                                chatSessionsState = chatSessionsState,
                                studyPlansState = studyPlansState,
                                lessonsState = whiteboardLessonsState,
                                onLanguageSelected = tutorVm::setLanguage,
                                onNavigate = { target -> navigateTo(target) },
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(ROUTE_TUTOR_CHAT) {
                            TutorChatScreen(
                                activeTitle = activeChatTitle,
                                language = tutorLanguage,
                                messages = chatMessages,
                                streamState = chatStreamState,
                                sessionsState = chatSessionsState,
                                onLanguageSelected = tutorVm::setLanguage,
                                onSendMessage = { txt, bmp ->
                                    tutorVm.sendChatMessage(text = txt, attachedImage = bmp)
                                },
                                onNewChat = tutorVm::startNewChat,
                                onOpenSession = tutorVm::openChatSession,
                                onDeleteSession = tutorVm::deleteChatSession,
                                onOpenVoiceMode = { navigateTo(ROUTE_TUTOR_VOICE) },
                                onToast = tutorVm::postToast,
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(ROUTE_TUTOR_VOICE) {
                            VoiceTutorScreen(
                                language = tutorLanguage,
                                messages = chatMessages,
                                streamState = chatStreamState,
                                onLanguageSelected = tutorVm::setLanguage,
                                onSendVoicePrompt = { spoken, onReply ->
                                    tutorVm.sendChatMessage(
                                        text = spoken,
                                        voiceMode = true,
                                        onCompleteReply = onReply
                                    )
                                },
                                onToast = tutorVm::postToast,
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(ROUTE_TUTOR_PLANNER) {
                            StudyPlannerScreen(
                                plansState = studyPlansState,
                                generationState = plannerGenState,
                                onGeneratePlan = tutorVm::generateAndSaveStudyPlan,
                                onToggleTask = tutorVm::toggleStudyPlanItem,
                                onDeletePlan = tutorVm::deleteStudyPlan,
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(ROUTE_TUTOR_IMAGES) {
                            ImageStudioScreen(
                                imageGenState = imageGenState,
                                understandState = imageUnderstandState,
                                onGenerateImage = tutorVm::generateImage,
                                onEditImage = tutorVm::editImage,
                                onAnalyzeImage = tutorVm::analyzeImage,
                                onToast = tutorVm::postToast,
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(ROUTE_TUTOR_TEXT_FIX) {
                            TextCorrectionScreen(
                                language = tutorLanguage,
                                correctionState = correctionState,
                                onLanguageSelected = tutorVm::setLanguage,
                                onCorrect = tutorVm::correctText,
                                onToast = tutorVm::postToast,
                                onBack = { navController.popBackStack() }
                            )
                        }

                        composable(ROUTE_TUTOR_WHITEBOARD) {
                            LiveWhiteboardScreen(
                                title = whiteboardTitle,
                                language = tutorLanguage,
                                steps = whiteboardSteps,
                                activeStepIndex = activeStepIndex,
                                genState = whiteboardGenState,
                                doubtState = whiteboardDoubtState,
                                savedLessonsState = whiteboardLessonsState,
                                onLanguageSelected = tutorVm::setLanguage,
                                onGenerateLesson = { subj, prob, img ->
                                    tutorVm.generateWhiteboardLesson(subj, prob, img)
                                },
                                onSetStep = tutorVm::setActiveStep,
                                onAskDoubt = { q, snap, onSpeak ->
                                    tutorVm.askWhiteboardQuestion(q, snap, onSpeak)
                                },
                                onSaveLesson = tutorVm::saveCurrentWhiteboardLesson,
                                onOpenLesson = tutorVm::openSavedWhiteboardLesson,
                                onDeleteLesson = tutorVm::deleteWhiteboardLesson,
                                onToast = tutorVm::postToast,
                                onBack = { navController.popBackStack() }
                            )
                        }
                    }
                }
            }
        }
    }
}
