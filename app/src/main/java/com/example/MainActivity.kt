package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.MenuBook
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Quiz
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.Transform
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
import com.example.ui.theme.MedxAliulTheme
import com.example.ui.theme.MedxBackgroundBrush
import com.example.ui.theme.MedxElectricBlue
import com.example.ui.theme.MedxNavyDeep
import com.example.ui.theme.MedxNavySurface
import com.example.ui.theme.MedxRoyalViolet
import com.example.ui.theme.MedxTextMuted
import com.example.ui.theme.MedxTextPrimary
import com.example.viewmodel.MedxViewModel
import com.google.firebase.Firebase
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

private data class NavDestination(
    val route: String,
    val label: String,
    val icon: ImageVector
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure App Check with launch intent before any UI or Firebase operations.
        configureAppCheck(this, intent)

        enableEdgeToEdge()

        setContent {
            MedxAliulTheme {
                MedxRootApp()
            }
        }
    }
}

@Composable
private fun MedxRootApp() {
    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    if (currentUser == null) {
        AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
    } else {
        val uid = currentUser!!.uid
        val displayName = currentUser?.displayName?.takeIf { it.isNotBlank() } ?: "Aspirant"
        key(uid) {
            MedxAuthenticatedApp(
                currentUserId = uid,
                userDisplayName = displayName
            )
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

    fun navigateTo(route: String) {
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
            bottomBar = {
                if (!useRail) {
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
                                    signOutUser(CredentialManager.create(context), scope)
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
                    }
                }
            }
        }
    }
}
