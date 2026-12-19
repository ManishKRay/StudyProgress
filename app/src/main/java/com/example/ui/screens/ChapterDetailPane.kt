package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.media.MediaPlayer
import android.media.MediaRecorder
import android.net.Uri
import android.os.Build
import android.speech.tts.TextToSpeech
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.VolumeUp
import androidx.compose.material.icons.filled.AccountTree
import androidx.compose.material.icons.filled.AddPhotoAlternate
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Mic
import androidx.compose.material.icons.filled.Pause
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Checkbox
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import coil.compose.AsyncImage
import com.example.data.model.AppSettings
import com.example.data.model.Book
import com.example.data.model.Chapter
import com.example.data.model.ChapterStatus
import com.example.data.model.ColdStartCard
import com.example.data.model.ConfidenceLevel
import com.example.data.model.PyqFrequency
import com.example.data.model.SubTopicItem
import com.example.domain.SpacedRepetitionEngine
import com.example.ui.StudyUiState
import com.example.ui.StudyViewModel
import com.example.ui.components.BlurtingModeDialog
import com.example.ui.components.ChapterProgressBar
import com.example.ui.components.ConfidenceSparkline
import com.example.ui.components.EditChapterUnifiedDialog
import com.example.ui.components.MindMapDialog
import com.example.ui.components.TopicTreeSection
import com.example.ui.components.buildChapterMindMap
import com.example.ui.theme.CharcoalBg
import com.example.ui.theme.ReviseTextInputDialog
import com.example.ui.theme.ReviseUnifiedDialog
import com.example.ui.theme.StatusWeak
import com.example.ui.theme.tabular
import com.squareup.moshi.Moshi
import com.squareup.moshi.Types
import com.squareup.moshi.kotlin.reflect.KotlinJsonAdapterFactory
import java.io.File
import java.util.Locale
import java.util.UUID

@Composable
fun ChapterDetailPane(
    chapter: Chapter,
    book: Book?,
    state: StudyUiState,
    viewModel: StudyViewModel,
    showBackButton: Boolean,
    onBack: () -> Unit,
    onOpenPdf: (Chapter) -> Unit
) {
    if (showBackButton) {
        BackHandler(onBack = onBack)
    }

    val context = LocalContext.current
    val moshi = remember { Moshi.Builder().addLast(KotlinJsonAdapterFactory()).build() }
    val subTopicAdapter = remember {
        moshi.adapter<List<SubTopicItem>>(Types.newParameterizedType(List::class.java, SubTopicItem::class.java))
    }
    val coldStartAdapter = remember {
        moshi.adapter<List<ColdStartCard>>(Types.newParameterizedType(List::class.java, ColdStartCard::class.java))
    }
    val stringListAdapter = remember {
        moshi.adapter<List<String>>(Types.newParameterizedType(List::class.java, String::class.java))
    }

    var notes by remember(chapter.id, chapter.notes) { mutableStateOf(chapter.notes) }
    var cues by remember(chapter.id, chapter.cornellCues) { mutableStateOf(chapter.cornellCues) }
    var answers by remember(chapter.id, chapter.cornellAnswers) { mutableStateOf(chapter.cornellAnswers) }
    var glossary by remember(chapter.id, chapter.bilingualGlossary) { mutableStateOf(chapter.bilingualGlossary) }
    var hideCornellAnswers by remember { mutableStateOf(false) }

    var showBlurting by remember { mutableStateOf(false) }
    var showColdStartGenerator by remember { mutableStateOf(false) }
    var showExitNoteDialog by remember { mutableStateOf(false) }
    var showCustomStatusDialog by remember { mutableStateOf(false) }
    var showEditChapterDialog by remember { mutableStateOf(false) }
    var showChapterMindMap by remember { mutableStateOf(false) }

    // Voice Memo Recorder & Player
    var isRecording by remember { mutableStateOf(false) }
    var recorder by remember { mutableStateOf<MediaRecorder?>(null) }
    var currentAudioPath by remember { mutableStateOf<String?>(null) }

    // Text-to-Speech Hands-Free Read Aloud
    var tts by remember { mutableStateOf<TextToSpeech?>(null) }
    DisposableEffect(Unit) {
        val instance = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                tts?.language = Locale.getDefault()
            }
        }
        tts = instance
        onDispose {
            runCatching { recorder?.stop(); recorder?.release() }
            instance.stop()
            instance.shutdown()
        }
    }

    fun startRecordingVoiceMemo() {
        val dir = File(context.filesDir, "voice_memos").apply { mkdirs() }
        val file = File(dir, "memo_${chapter.id}.m4a")
        currentAudioPath = file.absolutePath
        val mr = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) MediaRecorder(context) else @Suppress("DEPRECATION") MediaRecorder()
        mr.setAudioSource(MediaRecorder.AudioSource.MIC)
        mr.setOutputFormat(MediaRecorder.OutputFormat.MPEG_4)
        mr.setAudioEncoder(MediaRecorder.AudioEncoder.AAC)
        mr.setMaxDuration(30_000)
        mr.setOutputFile(file.absolutePath)
        runCatching {
            mr.prepare()
            mr.start()
            recorder = mr
            isRecording = true
        }.onFailure {
            viewModel.showToast("Microphone unavailable")
        }
    }

    fun stopRecordingVoiceMemo() {
        runCatching {
            recorder?.stop()
            recorder?.release()
        }
        recorder = null
        isRecording = false
        currentAudioPath?.let { path ->
            viewModel.updateChapter(chapter.copy(voiceMemoPath = path))
            viewModel.showToast("Voice memo saved")
        }
    }

    val audioPermissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        if (granted) startRecordingVoiceMemo() else viewModel.showToast("Microphone permission required for voice memo")
    }

    // Zero-permission Android Photo Picker for weak-spot photos
    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        if (uri != null) {
            val current = runCatching { stringListAdapter.fromJson(chapter.photoAttachmentsJson) }.getOrNull().orEmpty()
            val updated = (current + uri.toString()).distinct()
            viewModel.updateChapter(chapter.copy(photoAttachmentsJson = stringListAdapter.toJson(updated)))
        }
    }

    val subTopics = remember(chapter.subTopicsJson) {
        runCatching { subTopicAdapter.fromJson(chapter.subTopicsJson) }.getOrNull().orEmpty()
    }
    val coldCards = remember(chapter.coldStartCardsJson) {
        runCatching { coldStartAdapter.fromJson(chapter.coldStartCardsJson) }.getOrNull().orEmpty()
    }
    val photos = remember(chapter.photoAttachmentsJson) {
        runCatching { stringListAdapter.fromJson(chapter.photoAttachmentsJson) }.getOrNull().orEmpty()
    }
    val sparklineScores = remember(chapter.confidenceHistoryJson) {
        SpacedRepetitionEngine.parseIntList(chapter.confidenceHistoryJson)
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        // Header Bar
        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
            if (showBackButton) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back")
                }
            }
            Column(
                modifier = Modifier
                    .weight(1f)
                    .clickable { showEditChapterDialog = true }
            ) {
                Text(chapter.title, style = MaterialTheme.typography.titleLarge)
                Text(
                    listOfNotNull(
                        book?.title ?: "Book",
                        chapter.pageRangeLabel.takeIf { it.isNotBlank() }
                    ).joinToString(" · "),
                    style = MaterialTheme.typography.bodySmall.tabular(),
                    color = MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
            IconButton(
                onClick = { showChapterMindMap = true },
                modifier = Modifier.testTag("detail_mind_map_btn")
            ) {
                Icon(Icons.Default.AccountTree, contentDescription = "Generate Chapter Mind Map", tint = MaterialTheme.colorScheme.primary)
            }
            IconButton(
                onClick = { showEditChapterDialog = true },
                modifier = Modifier.testTag("detail_edit_chapter_btn")
            ) {
                Icon(Icons.Default.Edit, contentDescription = "Edit Chapter Name & Details", tint = MaterialTheme.colorScheme.primary)
            }
            IconButton(onClick = { viewModel.deleteChapterWithUndo(chapter) }) {
                Icon(Icons.Default.Delete, contentDescription = "Delete Chapter", tint = StatusWeak)
            }
        }

        // Visual Chapter Progress Bar (0% Unread -> 100% Mastered)
        ChapterProgressBar(
            chapter = chapter,
            showStageLabel = true
        )

        // Quick Complete / Advance Next Chapter Action
        val nextChapter = remember(chapter.id, state.chapters) { viewModel.nextUnreadChapterAfter(chapter) }
        if (chapter.status == ChapterStatus.UNREAD || chapter.status == ChapterStatus.READING) {
            Button(
                onClick = {
                    viewModel.markChapterRead(chapter)
                    if (nextChapter != null) {
                        viewModel.selectChapter(nextChapter.id)
                        viewModel.showToast("Completed! Up next: ${nextChapter.title}")
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = CharcoalBg),
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth().testTag("detail_complete_next_btn")
            ) {
                Icon(Icons.Default.CheckCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(Modifier.width(8.dp))
                Text(if (nextChapter != null) "Mark Read & Go to Next Chapter" else "Mark Chapter Read")
            }
        }

        // Status + Custom Status Label + PDF Open
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            FilterChip(
                selected = true,
                onClick = { showCustomStatusDialog = true },
                label = { Text(SpacedRepetitionEngine.displayStatusLabel(chapter, state.settings)) }
            )
            PyqFrequency.entries.forEach { pyq ->
                FilterChip(
                    selected = chapter.pyqFrequency == pyq,
                    onClick = { viewModel.updateChapter(chapter.copy(pyqFrequency = pyq)) },
                    label = { Text(pyq.label) }
                )
            }
        }

        // Time Capsule Sparkline + Focus Timer Card
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text("Focus Timer", style = MaterialTheme.typography.titleSmall)
                        Text(
                            text = "%02d:%02d active · %dm total".format(
                                state.focusSecondsElapsed / 60,
                                state.focusSecondsElapsed % 60,
                                chapter.focusSecondsSpent / 60
                            ),
                            style = MaterialTheme.typography.bodySmall.tabular(),
                            color = MaterialTheme.colorScheme.primary
                        )
                    }
                    Row {
                        IconButton(onClick = {
                            if (state.focusRunning && state.focusTargetChapterId == chapter.id) {
                                viewModel.pauseFocusTimer()
                            } else {
                                viewModel.startOrResumeFocus(chapter.id)
                            }
                        }) {
                            Icon(
                                if (state.focusRunning && state.focusTargetChapterId == chapter.id) Icons.Default.Pause else Icons.Default.PlayArrow,
                                contentDescription = "Start or Pause Focus",
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                        if (state.focusSecondsElapsed > 0) {
                            IconButton(onClick = { showExitNoteDialog = true }) {
                                Icon(Icons.Default.Stop, contentDescription = "Stop & Session Exit Check", tint = StatusWeak)
                            }
                        }
                    }
                }

                if (sparklineScores.isNotEmpty()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Time Capsule:", style = MaterialTheme.typography.labelMedium)
                        Spacer(Modifier.width(10.dp))
                        ConfidenceSparkline(scores = sparklineScores, modifier = Modifier.weight(1f))
                        Spacer(Modifier.width(8.dp))
                        Text("${sparklineScores.last()}/10", style = MaterialTheme.typography.labelMedium.tabular())
                    }
                }

                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (state.settings.enablePdfLinks && (!book?.pdfUri.isNullOrBlank() || !book?.pdfUrl.isNullOrBlank())) {
                        Button(
                            onClick = { onOpenPdf(chapter) },
                            colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = CharcoalBg),
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(Icons.Default.PictureAsPdf, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text("Open PDF (p.${chapter.pdfStartPage.coerceAtLeast(1)})")
                        }
                    }
                    OutlinedButton(
                        onClick = {
                            val spoken = "${chapter.title}. ${notes.ifBlank { "No notes yet." }}. ${cues} ${answers}"
                            tts?.speak(spoken, TextToSpeech.QUEUE_FLUSH, null, "revise147_tts")
                        },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.AutoMirrored.Filled.VolumeUp, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Read Aloud")
                    }
                }
            }
        }

        // PYQ Done + Notes + Save
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                    Checkbox(
                        checked = chapter.pyqDone,
                        onCheckedChange = { viewModel.updateChapter(chapter.copy(pyqDone = it)) }
                    )
                    Text("PYQ Done (Previous Year Questions Solved)", style = MaterialTheme.typography.titleSmall, modifier = Modifier.weight(1f))
                }
                OutlinedTextField(
                    value = notes,
                    onValueChange = { notes = it },
                    label = { Text("Micro-Notes (Formulas, Dates, Key Takeaways)") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth().testTag("chapter_notes_field")
                )
                OutlinedTextField(
                    value = glossary,
                    onValueChange = { glossary = it },
                    label = { Text("Bilingual Glossary (e.g. संविधान = Constitution)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Button(
                    onClick = {
                        viewModel.updateChapter(chapter.copy(notes = notes, cornellCues = cues, cornellAnswers = answers, bilingualGlossary = glossary))
                        viewModel.showToast("Saved notes & Cornell summary")
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = CharcoalBg),
                    modifier = Modifier.align(Alignment.End)
                ) {
                    Icon(Icons.Default.Check, contentDescription = null)
                    Spacer(Modifier.width(4.dp))
                    Text("Save Notes")
                }
            }
        }

        // Built-In Study Techniques: SQ3R, Feynman, Blurting, Cornell, Sub-Topics, Cold-Start Quiz
        if (state.settings.enableStudyTechniques) {
            Surface(
                shape = RoundedCornerShape(16.dp),
                color = MaterialTheme.colorScheme.surface,
                border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Study Techniques", style = MaterialTheme.typography.titleSmall)

                    // SQ3R 5-step bar
                    val sq3rLabels = listOf("Survey", "Question", "Read", "Recite", "Review")
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        sq3rLabels.forEachIndexed { idx, label ->
                            val checked = (chapter.sq3rMask and (1 shl idx)) != 0
                            FilterChip(
                                selected = checked,
                                onClick = {
                                    val newMask = chapter.sq3rMask xor (1 shl idx)
                                    viewModel.updateChapter(chapter.copy(sq3rMask = newMask))
                                },
                                label = { Text(label) }
                            )
                        }
                    }

                    // Feynman check
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                        Text("Feynman: Can explain in 2–3 simple sentences", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                        Switch(
                            checked = chapter.feynmanCheckDone,
                            onCheckedChange = { viewModel.updateChapter(chapter.copy(feynmanCheckDone = it)) }
                        )
                    }

                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        OutlinedButton(onClick = { showBlurting = true }, modifier = Modifier.weight(1f)) {
                            Text("Blurting (3m)")
                        }
                        OutlinedButton(onClick = { showColdStartGenerator = true }, modifier = Modifier.weight(1f)) {
                            Icon(Icons.Default.Quiz, contentDescription = null, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Self-Quiz")
                        }
                    }

                    // Cornell Micro-Summary
                    OutlinedTextField(
                        value = cues,
                        onValueChange = { cues = it },
                        label = { Text("Cornell Key Questions / Cues") },
                        minLines = 2,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Cornell Answers", style = MaterialTheme.typography.labelMedium, modifier = Modifier.weight(1f))
                        TextButton(onClick = { hideCornellAnswers = !hideCornellAnswers }) {
                            Text(if (hideCornellAnswers) "Show Answers" else "Hide to Quiz")
                        }
                    }
                    if (!hideCornellAnswers) {
                        OutlinedTextField(
                            value = answers,
                            onValueChange = { answers = it },
                            label = { Text("Short Facts / Answers") },
                            minLines = 2,
                            modifier = Modifier.fillMaxWidth()
                        )
                    }

                    if (coldCards.isNotEmpty()) {
                        Text("Cold-Start Flashcards (${coldCards.size})", style = MaterialTheme.typography.labelMedium)
                        coldCards.forEach { card ->
                            Surface(shape = RoundedCornerShape(10.dp), color = MaterialTheme.colorScheme.surfaceVariant, modifier = Modifier.fillMaxWidth()) {
                                Column(modifier = Modifier.padding(10.dp)) {
                                    Text(card.prompt, style = MaterialTheme.typography.bodySmall)
                                    if (card.answerHint.isNotBlank()) {
                                        Text(card.answerHint, style = MaterialTheme.typography.labelSmall, color = MaterialTheme.colorScheme.primary)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }

        // Nested Topics -> Sub-Topics -> Sub-Points Hierarchy with Progress Bar
        TopicTreeSection(
            items = subTopics,
            onItemsChanged = { next ->
                viewModel.updateChapter(chapter.copy(subTopicsJson = subTopicAdapter.toJson(next)))
            }
        )

        // Weak-Spot Photo & Voice Memo Attachments
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Weak-Spot Photos & Voice Memo", style = MaterialTheme.typography.titleSmall)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedButton(
                        onClick = { photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.AddPhotoAlternate, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Add Photo")
                    }
                    if (state.settings.enableVoiceMemos) {
                        OutlinedButton(
                            onClick = {
                                if (isRecording) {
                                    stopRecordingVoiceMemo()
                                } else {
                                    val granted = ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
                                    if (granted) startRecordingVoiceMemo() else audioPermissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                                }
                            },
                            modifier = Modifier.weight(1f)
                        ) {
                            Icon(if (isRecording) Icons.Default.Stop else Icons.Default.Mic, contentDescription = null)
                            Spacer(Modifier.width(6.dp))
                            Text(if (isRecording) "Stop (30s)" else "Record Memo")
                        }
                    }
                }

                if (!chapter.voiceMemoPath.isNullOrBlank()) {
                    OutlinedButton(onClick = {
                        runCatching {
                            MediaPlayer().apply {
                                setDataSource(chapter.voiceMemoPath)
                                prepare()
                                start()
                            }
                        }.onFailure { viewModel.showToast("Audio file missing") }
                    }) {
                        Icon(Icons.Default.PlayArrow, contentDescription = null)
                        Spacer(Modifier.width(6.dp))
                        Text("Play Saved Voice Summary")
                    }
                }

                if (photos.isNotEmpty()) {
                    Row(
                        modifier = Modifier.horizontalScroll(rememberScrollState()),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        photos.forEach { uriStr ->
                            AsyncImage(
                                model = Uri.parse(uriStr),
                                contentDescription = "Weak-spot photo",
                                modifier = Modifier
                                    .size(88.dp)
                                    .clip(RoundedCornerShape(12.dp)),
                                contentScale = ContentScale.Crop
                            )
                        }
                    }
                }
            }
        }

        Spacer(Modifier.height(60.dp))
    }

    if (showBlurting) {
        BlurtingModeDialog(
            chapterTitle = chapter.title,
            onSaveToNotes = { dump ->
                val merged = if (notes.isBlank()) dump else "$notes\n\n[Blurting Gaps]\n$dump"
                notes = merged
                viewModel.updateChapter(chapter.copy(notes = merged))
            },
            onDismiss = { showBlurting = false }
        )
    }

    if (showExitNoteDialog) {
        ReviseTextInputDialog(
            title = "Session Exit Check",
            subtitle = "Where did you stop? (Saved to chapter notes)",
            label = "Bookmark Note",
            placeholder = "e.g., Stopped at p. 18 — continue tomorrow",
            confirmLabel = "Stop & Save",
            onConfirm = { exitText -> viewModel.stopAndLogFocusTimer(exitText) },
            onDismiss = {
                viewModel.stopAndLogFocusTimer(null)
                showExitNoteDialog = false
            }
        )
    }

    if (showCustomStatusDialog) {
        ReviseTextInputDialog(
            title = "Custom Status Label",
            subtitle = "Rename stage for non-standard books (leave blank for default)",
            initialValue = chapter.customStatusLabel,
            label = "Stage Label (e.g. Notes Made, Highlighted)",
            singleLine = true,
            onConfirm = { label -> viewModel.updateChapter(chapter.copy(customStatusLabel = label.trim())) },
            onDismiss = { showCustomStatusDialog = false }
        )
    }

    if (showColdStartGenerator) {
        var termsText by remember { mutableStateOf("") }
        ReviseUnifiedDialog(
            title = "Cold Start Question Generator",
            subtitle = "Paste 3–5 dates, terms, or headings (one per line)",
            onDismiss = { showColdStartGenerator = false },
            confirmLabel = "Generate Cards",
            onConfirm = {
                val generated = termsText.lines().map { it.trim() }.filter { it.isNotBlank() }.take(8).map { line ->
                    ColdStartCard(
                        id = UUID.randomUUID().toString(),
                        prompt = "Explain key significance & details of: $line",
                        answerHint = "Check ${chapter.title} (p.${chapter.startPage}-${chapter.endPage})"
                    )
                }
                val merged = coldCards + generated
                viewModel.updateChapter(chapter.copy(coldStartCardsJson = coldStartAdapter.toJson(merged)))
                showColdStartGenerator = false
            }
        ) {
            OutlinedTextField(
                value = termsText,
                onValueChange = { termsText = it },
                label = { Text("Terms / Dates / Headings") },
                minLines = 4,
                modifier = Modifier.fillMaxWidth()
            )
        }
    }

    if (showEditChapterDialog) {
        EditChapterUnifiedDialog(
            chapter = chapter,
            onSave = { updated ->
                viewModel.updateChapter(updated)
                viewModel.showToast("Saved '${updated.title}'")
            },
            onDismiss = { showEditChapterDialog = false }
        )
    }

    if (showChapterMindMap) {
        val mindMapRoot = remember(chapter) { buildChapterMindMap(chapter) }
        MindMapDialog(
            title = "${chapter.title} · Mind Map",
            rootNode = mindMapRoot,
            onUpdateChapter = { updated -> viewModel.updateChapter(updated) },
            onDismiss = { showChapterMindMap = false }
        )
    }
}
