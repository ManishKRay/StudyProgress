package com.example

import android.Manifest
import android.app.PictureInPictureParams
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.util.Rational
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.activity.viewModels
import androidx.biometric.BiometricManager
import androidx.biometric.BiometricPrompt
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.clickable
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.MenuBook
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.BarChart
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudSync
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.LocalFireDepartment
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.filled.Timer
import androidx.compose.material.icons.filled.Today
import androidx.compose.runtime.DisposableEffect
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.sp
import com.example.ui.theme.StatusDueToday
import com.example.ui.theme.tabular
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.SnackbarResult
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.fragment.app.FragmentActivity
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.model.Book
import com.example.data.model.Chapter
import com.example.data.model.NovelBook
import com.example.pdf.PdfManager
import com.example.ui.MainTab
import com.example.ui.StudyViewModel
import com.example.ai.configureAppCheck
import com.example.ui.components.BuiltInPdfReaderDialog
import com.example.ui.components.FemaleVoiceSpeaker
import com.example.ui.components.FloatingFocusMiniBar
import com.example.ui.components.VoiceAssistantSheet
import com.example.ui.screens.BooksScreen
import com.example.ui.screens.ChapterDetailPane
import com.example.ui.screens.NovelsScreen
import com.example.ui.screens.PomodoroScreen
import com.example.ui.screens.ScanTocScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StatsScreen
import com.example.ui.screens.TasksScreen
import com.example.ui.screens.TodayScreen
import com.example.ui.theme.CharcoalBg
import com.example.ui.theme.Revise147Theme
import com.example.ui.theme.ReviseTextInputDialog
import com.google.android.gms.auth.api.identity.Identity

data class ActivePdfSession(
    val title: String,
    val localUriOrPath: String?,
    val webUrl: String?,
    val startPage: Int,
    val book: Book? = null,
    val chapter: Chapter? = null,
    val novel: NovelBook? = null
)

class MainActivity : FragmentActivity() {
    private val viewModel: StudyViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        // Must configure App Check with launch intent before setContent, ViewModels, or Firebase calls.
        configureAppCheck(this, intent)
        enableEdgeToEdge()
        handleShortcutIntent(intent)

        setContent {
            val state by viewModel.uiState.collectAsStateWithLifecycle()
            Revise147Theme(
                amoledBlack = state.settings.amoledBlack,
                accentPreset = state.settings.accentPreset,
                fontOption = state.settings.fontOption,
                textSizeOption = state.settings.textSizeOption,
                warmNightTint = state.settings.warmNightTint
            ) {
                ReviseAppRoot(
                    activity = this,
                    viewModel = viewModel,
                    onRequestPip = { enterPipStudyMode() }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleShortcutIntent(intent)
    }

    private fun handleShortcutIntent(intent: Intent?) {
        if (intent?.action == Intent.ACTION_SEND && intent.type == "text/plain") {
            val sharedText = intent.getStringExtra(Intent.EXTRA_TEXT)
            if (!sharedText.isNullOrBlank()) {
                viewModel.onSharedMapTextReceived(sharedText)
                return
            }
        }
        when (intent?.action) {
            "com.example.ACTION_OPEN_DUE" -> viewModel.selectTab(MainTab.TODAY)
            "com.example.ACTION_OPEN_TASKS" -> viewModel.selectTab(MainTab.TASKS)
            "com.example.ACTION_SCAN_TOC" -> viewModel.selectTab(MainTab.SCAN)
            "com.example.ACTION_ADD_BOOK" -> viewModel.selectTab(MainTab.BOOKS)
            "com.example.ACTION_BREAK_MODE" -> viewModel.selectTab(MainTab.NOVELS)
            "com.example.ACTION_START_FOCUS" -> viewModel.startOrResumeFocus(null)
        }
    }

    private fun enterPipStudyMode() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O &&
            packageManager.hasSystemFeature(PackageManager.FEATURE_PICTURE_IN_PICTURE)
        ) {
            val params = PictureInPictureParams.Builder()
                .setAspectRatio(Rational(16, 9))
                .build()
            enterPictureInPictureMode(params)
        } else {
            viewModel.showToast("Picture-in-Picture requires Android 8.0+")
        }
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun ReviseAppRoot(
    activity: FragmentActivity,
    viewModel: StudyViewModel,
    onRequestPip: () -> Unit
) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val snackbarHostState = remember { SnackbarHostState() }
    val searchFocusRequester = remember { FocusRequester() }

    var showSettings by remember { mutableStateOf(false) }
    var showProfileDropdown by remember { mutableStateOf(false) }
    var activePdf by remember { mutableStateOf<ActivePdfSession?>(null) }
    var showQuickParkingNote by remember { mutableStateOf(false) }
    var showVoiceAssistant by remember { mutableStateOf(false) }
    val voiceAssistantState by viewModel.voiceAssistantState.collectAsStateWithLifecycle()
    val femaleSpeaker = remember(activity) { FemaleVoiceSpeaker(activity) }
    DisposableEffect(femaleSpeaker) {
        onDispose { femaleSpeaker.shutdown() }
    }

    // Notification permission request on Android 13+
    val notifLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) {}
    LaunchedEffect(Unit) {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            val granted = ContextCompat.checkSelfPermission(activity, Manifest.permission.POST_NOTIFICATIONS) == PackageManager.PERMISSION_GRANTED
            if (!granted) notifLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
        }
    }

    // Google Drive OAuth IntentSender resolution handler
    val driveResolutionLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        val authResult = runCatching {
            Identity.getAuthorizationClient(activity).getAuthorizationResultFromIntent(result.data)
        }.getOrNull()
        viewModel.onDriveResolutionResult(
            token = authResult?.accessToken,
            email = authResult?.toGoogleSignInAccount()?.email
        )
    }

    LaunchedEffect(state.pendingDriveResolution) {
        val sender = state.pendingDriveResolution
        if (sender != null) {
            viewModel.clearPendingDriveResolution()
            driveResolutionLauncher.launch(IntentSenderRequest.Builder(sender).build())
        }
    }

    // Toast & 5-Second Undo Snackbar
    LaunchedEffect(state.toastMessage) {
        val msg = state.toastMessage
        if (!msg.isNullOrBlank()) {
            snackbarHostState.showSnackbar(msg, duration = SnackbarDuration.Short)
            viewModel.clearToast()
        }
    }
    LaunchedEffect(state.undoSnapshot) {
        val snap = state.undoSnapshot
        if (snap != null) {
            val res = snackbarHostState.showSnackbar(
                message = snap.message,
                actionLabel = "UNDO",
                duration = SnackbarDuration.Long
            )
            if (res == SnackbarResult.ActionPerformed) {
                viewModel.triggerUndo()
            }
        }
    }

    val visibleTabs = remember(
        state.settings.enableTasksTab,
        state.settings.enableNovelsSection,
        state.settings.examWeekLockMode
    ) {
        MainTab.entries.filter { tab ->
            when (tab) {
                MainTab.SCAN -> false
                MainTab.TASKS -> state.settings.enableTasksTab
                MainTab.NOVELS -> state.settings.enableNovelsSection && !state.settings.examWeekLockMode
                else -> true
            }
        }
    }

    LaunchedEffect(state.settings.enableTasksTab, state.activeTab) {
        if (state.activeTab == MainTab.TASKS && !state.settings.enableTasksTab) {
            viewModel.selectTab(MainTab.TODAY)
        }
    }

    val selectedChapter = remember(state.chapters, state.selectedChapterId) {
        state.chapters.firstOrNull { it.id == state.selectedChapterId }
    }
    val selectedBookMap = remember(state.books) { state.books.associateBy { it.id } }

    fun openPdfForChapter(ch: Chapter) {
        val book = selectedBookMap[ch.bookId]
        if (book != null) viewModel.markBookAccessed(book.id)
        val localSource = book?.localCachedPdfPath?.takeIf { it.isNotBlank() } ?: book?.pdfUri
        val startPage = ch.lastViewedPdfPage.takeIf { it > 0 } ?: ch.pdfStartPage.coerceAtLeast(1)
        if (!localSource.isNullOrBlank()) {
            val hasFolio = PdfManager.findFolioPdfPackage(activity) != null
            if (hasFolio) {
                val (ok, msg) = PdfManager.openPdfWithFolioPreferred(activity, localSource, book?.pdfUrl, startPage)
                if (ok) {
                    viewModel.showToast(msg)
                    return
                }
            }
            activePdf = ActivePdfSession(
                title = ch.title,
                localUriOrPath = localSource,
                webUrl = book?.pdfUrl,
                startPage = startPage,
                book = book,
                chapter = ch
            )
        } else if (!book?.pdfUrl.isNullOrBlank()) {
            PdfManager.openPdfWithFolioPreferred(activity, null, book?.pdfUrl, startPage)
        } else {
            viewModel.showToast("Attach a local PDF or URL in the Book header first")
        }
    }

    fun openPdfForBook(book: Book, page: Int) {
        viewModel.markBookAccessed(book.id)
        val localSource = book.localCachedPdfPath?.takeIf { it.isNotBlank() } ?: book.pdfUri
        if (!localSource.isNullOrBlank()) {
            val hasFolio = PdfManager.findFolioPdfPackage(activity) != null
            if (hasFolio) {
                val (ok, msg) = PdfManager.openPdfWithFolioPreferred(activity, localSource, book.pdfUrl, page)
                if (ok) {
                    viewModel.showToast(msg)
                    return
                }
            }
            activePdf = ActivePdfSession(
                title = book.title,
                localUriOrPath = localSource,
                webUrl = book.pdfUrl,
                startPage = page.coerceAtLeast(1),
                book = book
            )
        } else if (!book.pdfUrl.isNullOrBlank()) {
            PdfManager.openPdfWithFolioPreferred(activity, null, book.pdfUrl, page)
        }
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .onPreviewKeyEvent { ev ->
                if (ev.type == KeyEventType.KeyDown) {
                    when {
                        ev.key == Key.Spacebar && state.focusTargetChapterId != null -> {
                            viewModel.toggleFocusTimer()
                            true
                        }
                        ev.isCtrlPressed && ev.key == Key.F -> {
                            viewModel.selectTab(MainTab.BOOKS)
                            runCatching { searchFocusRequester.requestFocus() }
                            true
                        }
                        else -> false
                    }
                } else false
            }
    ) {
        val isTabletOrLandscape = maxWidth >= 600.dp
        val isTwoPane = maxWidth >= 840.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(snackbarHostState) },
            topBar = {
                TopAppBar(
                    colors = TopAppBarDefaults.topAppBarColors(containerColor = MaterialTheme.colorScheme.background),
                    title = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Box(modifier = Modifier.weight(1f, fill = false)) {
                                TextButton(onClick = { showProfileDropdown = true }) {
                                    Text(
                                        text = state.activeExamProfile?.name ?: "StudyProgress",
                                        style = MaterialTheme.typography.titleMedium,
                                        color = MaterialTheme.colorScheme.onBackground,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                DropdownMenu(
                                    expanded = showProfileDropdown,
                                    onDismissRequest = { showProfileDropdown = false }
                                ) {
                                    state.examProfiles.filter { !it.isArchived }.forEach { profile ->
                                        DropdownMenuItem(
                                            text = { Text(profile.name) },
                                            onClick = {
                                                viewModel.switchExamProfile(profile.id)
                                                showProfileDropdown = false
                                            }
                                        )
                                    }
                                }
                            }
                            if (state.settings.enableStreaks) {
                                val topStreak = maxOf(state.streakSummary.readingStreak, state.streakSummary.revisionStreak)
                                val qualified = state.streakSummary.todayQualified
                                Surface(
                                    shape = RoundedCornerShape(999.dp),
                                    color = if (qualified) StatusDueToday.copy(alpha = 0.2f) else MaterialTheme.colorScheme.surfaceVariant,
                                    border = BorderStroke(
                                        1.dp,
                                        if (qualified) StatusDueToday.copy(alpha = 0.7f) else MaterialTheme.colorScheme.outline
                                    ),
                                    modifier = Modifier
                                        .clickable { viewModel.selectTab(MainTab.STATS) }
                                        .testTag("top_streak_pill")
                                ) {
                                    Row(
                                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                                        verticalAlignment = Alignment.CenterVertically,
                                        horizontalArrangement = Arrangement.spacedBy(3.dp)
                                    ) {
                                        Icon(
                                            Icons.Default.LocalFireDepartment,
                                            contentDescription = "Study streak",
                                            tint = if (qualified || topStreak > 0) StatusDueToday else MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(15.dp)
                                        )
                                        Text(
                                            text = "${topStreak}d",
                                            style = MaterialTheme.typography.labelMedium.tabular().copy(
                                                fontWeight = FontWeight.Bold,
                                                fontSize = 12.sp
                                            ),
                                            color = if (qualified || topStreak > 0) StatusDueToday else MaterialTheme.colorScheme.onSurfaceVariant,
                                            maxLines = 1
                                        )
                                    }
                                }
                            }
                        }
                    },
                    actions = {
                        if (state.settings.voiceAssistantEnabled) {
                            IconButton(
                                onClick = { showVoiceAssistant = true },
                                modifier = Modifier.testTag("top_ai_voice_btn")
                            ) {
                                Icon(
                                    Icons.Default.AutoAwesome,
                                    contentDescription = "Open Mini AI Voice Assistant",
                                    tint = MaterialTheme.colorScheme.primary
                                )
                            }
                        }
                        IconButton(
                            onClick = { viewModel.syncWithGoogleDrive(activity) },
                            modifier = Modifier.testTag("top_drive_sync_btn")
                        ) {
                            Icon(
                                Icons.Default.CloudSync,
                                contentDescription = "Sync Now with Google Drive",
                                tint = if (state.isSyncingDrive) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                            )
                        }
                        IconButton(
                            onClick = { showSettings = true },
                            modifier = Modifier.testTag("top_settings_btn")
                        ) {
                            Icon(Icons.Default.Settings, contentDescription = "Open Settings")
                        }
                    }
                )
            },
            bottomBar = {
                if (!isTabletOrLandscape && !showSettings) {
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                        visibleTabs.forEach { tab ->
                            NavigationBarItem(
                                selected = state.activeTab == tab,
                                onClick = { viewModel.selectTab(tab) },
                                icon = { Icon(tabIcon(tab), contentDescription = tab.label) },
                                label = { Text(tab.label, maxLines = 1) }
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
                // Tablet / Landscape Navigation Rail
                if (isTabletOrLandscape && !showSettings) {
                    NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                        Spacer(Modifier.height(12.dp))
                        visibleTabs.forEach { tab ->
                            NavigationRailItem(
                                selected = state.activeTab == tab,
                                onClick = { viewModel.selectTab(tab) },
                                icon = { Icon(tabIcon(tab), contentDescription = tab.label) },
                                label = { Text(tab.label) }
                            )
                        }
                    }
                }

                Column(modifier = Modifier.weight(1f).fillMaxHeight()) {
                    // Persistent Floating Focus Timer Mini-Bar (hidden on dedicated Focus tab)
                    if (state.settings.enableFocusTimer &&
                        state.activeTab != MainTab.POMODORO &&
                        (state.focusRunning || state.focusSecondsElapsed > 0)
                    ) {
                        val focusCh = state.chapters.firstOrNull { it.id == state.focusTargetChapterId }
                        FloatingFocusMiniBar(
                            chapterTitle = focusCh?.title ?: "Active Focus Session",
                            secondsElapsed = state.focusSecondsElapsed,
                            isRunning = state.focusRunning,
                            onToggle = { viewModel.toggleFocusTimer() },
                            onStopLog = { viewModel.stopAndLogFocusTimer() },
                            onEnterPip = onRequestPip,
                            onQuickNote = { showQuickParkingNote = true }
                        )
                    }

                    if (showSettings) {
                        SettingsScreen(
                            state = state,
                            viewModel = viewModel,
                            onBack = { showSettings = false }
                        )
                    } else if (isTwoPane && (state.activeTab == MainTab.TODAY || state.activeTab == MainTab.BOOKS)) {
                        // Two-Pane Master-Detail Layout for Tablets / Foldables
                        Row(modifier = Modifier.fillMaxSize()) {
                            Box(modifier = Modifier.weight(1f).fillMaxHeight()) {
                                when (state.activeTab) {
                                    MainTab.TODAY -> TodayScreen(
                                        state = state,
                                        viewModel = viewModel,
                                        onOpenChapter = { viewModel.selectChapter(it.id) },
                                        onOpenPdfForChapter = ::openPdfForChapter,
                                        onGoToScan = { viewModel.selectTab(MainTab.SCAN) },
                                        onGoToBooks = { viewModel.selectTab(MainTab.BOOKS) }
                                    )
                                    else -> BooksScreen(
                                        state = state,
                                        viewModel = viewModel,
                                        searchFocusRequester = searchFocusRequester,
                                        onOpenChapter = { viewModel.selectChapter(it.id) },
                                        onOpenPdfForBook = ::openPdfForBook,
                                        onOpenPdfForChapter = ::openPdfForChapter
                                    )
                                }
                            }
                            Surface(
                                modifier = Modifier.weight(1f).fillMaxHeight(),
                                color = MaterialTheme.colorScheme.background,
                                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outlineVariant)
                            ) {
                                val detailTarget = selectedChapter ?: state.dueTodayChapters.firstOrNull() ?: state.chapters.firstOrNull()
                                if (detailTarget != null) {
                                    ChapterDetailPane(
                                        chapter = detailTarget,
                                        book = selectedBookMap[detailTarget.bookId],
                                        state = state,
                                        viewModel = viewModel,
                                        showBackButton = false,
                                        onBack = { viewModel.selectChapter(null) },
                                        onOpenPdf = ::openPdfForChapter
                                    )
                                } else {
                                    Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                                        Text("Select a chapter to view Notes, Focus Timer & Study Tools", color = MaterialTheme.colorScheme.onSurfaceVariant)
                                    }
                                }
                            }
                        }
                    } else if (selectedChapter != null && (state.activeTab == MainTab.TODAY || state.activeTab == MainTab.BOOKS)) {
                        ChapterDetailPane(
                            chapter = selectedChapter,
                            book = selectedBookMap[selectedChapter.bookId],
                            state = state,
                            viewModel = viewModel,
                            showBackButton = true,
                            onBack = { viewModel.selectChapter(null) },
                            onOpenPdf = ::openPdfForChapter
                        )
                    } else {
                        when (state.activeTab) {
                            MainTab.TODAY -> TodayScreen(
                                state = state,
                                viewModel = viewModel,
                                onOpenChapter = { viewModel.selectChapter(it.id) },
                                onOpenPdfForChapter = ::openPdfForChapter,
                                onGoToScan = { viewModel.selectTab(MainTab.SCAN) },
                                onGoToBooks = { viewModel.selectTab(MainTab.BOOKS) }
                            )
                            MainTab.TASKS -> TasksScreen(
                                state = state,
                                viewModel = viewModel
                            )
                            MainTab.BOOKS -> BooksScreen(
                                state = state,
                                viewModel = viewModel,
                                searchFocusRequester = searchFocusRequester,
                                onOpenChapter = { viewModel.selectChapter(it.id) },
                                onOpenPdfForBook = ::openPdfForBook,
                                onOpenPdfForChapter = ::openPdfForChapter
                            )
                            MainTab.POMODORO -> PomodoroScreen(
                                state = state,
                                viewModel = viewModel,
                                onOpenChapter = { viewModel.selectChapter(it.id) },
                                onOpenPdfForChapter = ::openPdfForChapter,
                                onOpenNovelPdf = { novel ->
                                    viewModel.markNovelAccessed(novel.id)
                                    val onlineUrl = state.settings.novelOnlineUrls[novel.id]
                                    if (!novel.pdfUri.isNullOrBlank()) {
                                        val hasFolio = PdfManager.findFolioPdfPackage(activity) != null
                                        if (hasFolio) {
                                            val (ok, msg) = PdfManager.openPdfWithFolioPreferred(
                                                activity,
                                                novel.pdfUri,
                                                onlineUrl,
                                                novel.currentPage.coerceAtLeast(1)
                                            )
                                            if (ok) {
                                                viewModel.showToast(msg)
                                                return@PomodoroScreen
                                            }
                                        }
                                        activePdf = ActivePdfSession(
                                            title = novel.title,
                                            localUriOrPath = novel.pdfUri,
                                            webUrl = onlineUrl,
                                            startPage = novel.currentPage.coerceAtLeast(1),
                                            novel = novel
                                        )
                                    } else if (!onlineUrl.isNullOrBlank()) {
                                        val ok = PdfManager.openOnlineUrl(activity, onlineUrl)
                                        if (!ok) viewModel.showToast("Could not open online link")
                                    }
                                },
                                onGoToNovels = { viewModel.selectTab(MainTab.NOVELS) }
                            )
                            MainTab.SCAN -> ScanTocScreen(
                                state = state,
                                viewModel = viewModel,
                                onBack = { viewModel.selectTab(MainTab.BOOKS) }
                            )
                            MainTab.NOVELS -> NovelsScreen(
                                state = state,
                                viewModel = viewModel,
                                onOpenNovelPdf = { novel ->
                                    viewModel.markNovelAccessed(novel.id)
                                    val onlineUrl = state.settings.novelOnlineUrls[novel.id]
                                    if (!novel.pdfUri.isNullOrBlank()) {
                                        val hasFolio = PdfManager.findFolioPdfPackage(activity) != null
                                        if (hasFolio) {
                                            val (ok, msg) = PdfManager.openPdfWithFolioPreferred(
                                                activity,
                                                novel.pdfUri,
                                                onlineUrl,
                                                novel.currentPage.coerceAtLeast(1)
                                            )
                                            if (ok) {
                                                viewModel.showToast(msg)
                                                return@NovelsScreen
                                            }
                                        }
                                        activePdf = ActivePdfSession(
                                            title = novel.title,
                                            localUriOrPath = novel.pdfUri,
                                            webUrl = onlineUrl,
                                            startPage = novel.currentPage.coerceAtLeast(1),
                                            novel = novel
                                        )
                                    } else if (!onlineUrl.isNullOrBlank()) {
                                        val ok = PdfManager.openOnlineUrl(activity, onlineUrl)
                                        if (!ok) viewModel.showToast("Could not open online link")
                                    }
                                }
                            )
                            MainTab.STATS -> StatsScreen(
                                state = state,
                                viewModel = viewModel,
                                onOpenSettings = { showSettings = true }
                            )
                        }
                    }
                }
            }
        }
    }

    activePdf?.let { pdfSession ->
        val localTarget = pdfSession.localUriOrPath
        if (!localTarget.isNullOrBlank()) {
            BuiltInPdfReaderDialog(
                title = pdfSession.title,
                uriOrPath = localTarget,
                initialPageOneBased = pdfSession.startPage,
                focusSeconds = state.focusSecondsElapsed,
                focusRunning = state.focusRunning,
                onToggleFocus = { viewModel.toggleFocusTimer() },
                onOpenExternal = { page ->
                    val (_, msg) = PdfManager.openPdfWithFolioPreferred(activity, localTarget, pdfSession.webUrl, page)
                    viewModel.showToast(msg)
                },
                onSaveBookmarkAndClose = { lastPage, markRead ->
                    pdfSession.chapter?.let { ch ->
                        val updated = ch.copy(lastViewedPdfPage = lastPage)
                        if (markRead) viewModel.markChapterRead(updated) else viewModel.updateChapter(updated)
                    }
                    pdfSession.book?.let { b ->
                        viewModel.updateBook(b.copy(lastReadPage = lastPage))
                    }
                    pdfSession.novel?.let { n ->
                        viewModel.upsertNovel(n.copy(currentPage = lastPage))
                    }
                    activePdf = null
                },
                onDismiss = { activePdf = null }
            )
        }
    }

    if (showQuickParkingNote) {
        ReviseTextInputDialog(
            title = "Parking Lot Quick Capture",
            label = "Stray Thought",
            confirmLabel = "Save",
            onConfirm = { viewModel.addParkingLotNote(it) },
            onDismiss = { showQuickParkingNote = false }
        )
    }

    if (showVoiceAssistant) {
        val pageContext = remember(
            state.activeTab,
            state.selectedBookId,
            state.selectedChapterId,
            state.books,
            state.chapters,
            state.novels,
            state.settings.savedPlaces,
            state.settings.todoTasks,
            state.overdueChapters,
            state.dueTodayChapters,
            state.focusRunning,
            state.focusPhase,
            state.settings.voiceTrainingAliases
        ) {
            viewModel.buildVoicePageContext()
        }
        VoiceAssistantSheet(
            pageContext = pageContext,
            assistantState = voiceAssistantState,
            autoSpeakReply = state.settings.voiceAutoSpeakReply,
            trainingAliases = state.settings.voiceTrainingAliases,
            speaker = femaleSpeaker,
            onToggleAutoSpeak = { enabled ->
                viewModel.updateSettings { it.copy(voiceAutoSpeakReply = enabled) }
            },
            onSubmitCommand = { raw -> viewModel.runVoiceAssistantCommand(raw) },
            onSaveTrainingAlias = { spoken, corrected ->
                viewModel.saveVoiceTrainingAlias(spoken, corrected)
            },
            onDeleteTrainingAlias = { spoken ->
                viewModel.deleteVoiceTrainingAlias(spoken)
            },
            onClearResult = { viewModel.clearVoiceAssistantState() },
            onDismiss = { showVoiceAssistant = false },
            onShowToast = { msg -> viewModel.showToast(msg) }
        )
    }
}

private fun tabIcon(tab: MainTab) = when (tab) {
    MainTab.TODAY -> Icons.Default.Today
    MainTab.TASKS -> Icons.Default.CheckCircle
    MainTab.BOOKS -> Icons.Default.MenuBook
    MainTab.POMODORO -> Icons.Default.Timer
    MainTab.SCAN -> Icons.Default.DocumentScanner
    MainTab.NOVELS -> Icons.AutoMirrored.Filled.MenuBook
    MainTab.STATS -> Icons.Default.BarChart
}

@Composable
private fun AppLockGate(
    activity: FragmentActivity,
    expectedPinHash: String?,
    onUnlocked: () -> Unit
) {
    var pinInput by remember { mutableStateOf("") }
    var errorMsg by remember { mutableStateOf<String?>(null) }

    fun launchBiometric() {
        val manager = BiometricManager.from(activity)
        val canAuth = manager.canAuthenticate(BiometricManager.Authenticators.BIOMETRIC_WEAK or BiometricManager.Authenticators.DEVICE_CREDENTIAL)
        if (canAuth != BiometricManager.BIOMETRIC_SUCCESS) {
            errorMsg = "Biometric not configured — enter PIN"
            return
        }
        val prompt = BiometricPrompt(
            activity,
            ContextCompat.getMainExecutor(activity),
            object : BiometricPrompt.AuthenticationCallback() {
                override fun onAuthenticationSucceeded(result: BiometricPrompt.AuthenticationResult) {
                    onUnlocked()
                }
                override fun onAuthenticationError(errorCode: Int, errString: CharSequence) {
                    errorMsg = errString.toString()
                }
            }
        )
        val info = BiometricPrompt.PromptInfo.Builder()
            .setTitle("Unlock StudyProgress")
            .setSubtitle("Verify identity to open your study tracker")
            .setAllowedAuthenticators(BiometricManager.Authenticators.BIOMETRIC_WEAK or BiometricManager.Authenticators.DEVICE_CREDENTIAL)
            .build()
        prompt.authenticate(info)
    }

    LaunchedEffect(Unit) { launchBiometric() }

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(28.dp),
            verticalArrangement = Arrangement.Center,
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Surface(
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(24.dp), horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(Icons.Default.Lock, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.height(10.dp))
                    Text("StudyProgress Locked", style = MaterialTheme.typography.titleLarge)
                    Spacer(Modifier.height(12.dp))
                    OutlinedTextField(
                        value = pinInput,
                        onValueChange = { pinInput = it; errorMsg = null },
                        label = { Text("Enter 4-Digit PIN") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    errorMsg?.let {
                        Text(it, color = MaterialTheme.colorScheme.error, style = MaterialTheme.typography.bodySmall, modifier = Modifier.padding(top = 6.dp))
                    }
                    Spacer(Modifier.height(12.dp))
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
                        OutlinedButton(onClick = { launchBiometric() }, modifier = Modifier.weight(1f)) {
                            Text("Biometric")
                        }
                        Button(
                            onClick = {
                                if (expectedPinHash == null || pinInput.trim().hashCode().toString() == expectedPinHash) {
                                    onUnlocked()
                                } else {
                                    errorMsg = "Incorrect PIN"
                                }
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = CharcoalBg),
                            modifier = Modifier.weight(1f)
                        ) {
                            Text("Unlock")
                        }
                    }
                }
            }
        }
    }
}
