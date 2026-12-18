package com.example.ui.screens

import android.Manifest
import android.content.pm.PackageManager
import android.graphics.BitmapFactory
import android.net.Uri
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.ImageCaptureException
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MergeType
import androidx.compose.material.icons.filled.PhotoLibrary
import androidx.compose.material.icons.filled.TextFormat
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.domain.SpacedRepetitionEngine
import com.example.ocr.ParsedTocChapter
import com.example.ocr.TocOcrParser
import com.example.ui.StudyUiState
import com.example.ui.StudyViewModel
import com.example.ui.theme.CharcoalBg
import com.example.ui.theme.ReviseUnifiedDialog
import com.example.ui.theme.StatusWeak
import kotlinx.coroutines.launch
import java.io.File

@Composable
fun ScanTocScreen(
    state: StudyUiState,
    viewModel: StudyViewModel
) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current
    val scope = rememberCoroutineScope()

    var hasCameraPermission by remember {
        mutableStateOf(ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED)
    }
    val permissionLauncher = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
        hasCameraPermission = granted
    }

    var isProcessing by remember { mutableStateOf(false) }
    var rawOcrText by remember { mutableStateOf("") }
    var applyTitleCase by remember { mutableStateOf(true) }
    var showReviewModal by remember { mutableStateOf(false) }
    var extractedBookTitle by remember { mutableStateOf("") }
    var extractedSubject by remember { mutableStateOf("") }
    val editableChapters = remember { mutableStateListOf<ParsedTocChapter>() }

    var imageCapture by remember { mutableStateOf<ImageCapture?>(null) }

    fun handleRecognizedText(text: String) {
        rawOcrText = text
        val parsed = TocOcrParser.parseTocLines(text, applyTitleCase)
        editableChapters.clear()
        editableChapters.addAll(parsed)
        if (extractedBookTitle.isBlank()) {
            extractedBookTitle = text.lines().firstOrNull { it.trim().length > 4 }?.take(42)?.let {
                if (applyTitleCase) SpacedRepetitionEngine.formatTitleCase(it) else it
            } ?: "Scanned Book"
        }
        showReviewModal = true
    }

    val photoPicker = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri: Uri? ->
        if (uri != null) {
            isProcessing = true
            scope.launch {
                TocOcrParser.recognizeTextOffline(context, uri, includeDevanagari = true)
                    .onSuccess { handleRecognizedText(it) }
                    .onFailure { viewModel.showToast("OCR failed: ${it.localizedMessage}") }
                isProcessing = false
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
            .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Text("Table of Contents & Cover Scanner", style = MaterialTheme.typography.titleLarge)
        Text(
            "100% offline ML Kit OCR (English + Hindi Devanagari) with automatic Title Case formatting.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant
        )

        // CameraX Preview Box
        Surface(
            modifier = Modifier
                .fillMaxWidth()
                .height(300.dp),
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline)
        ) {
            if (hasCameraPermission) {
                Box(modifier = Modifier.fillMaxSize()) {
                    AndroidView(
                        factory = { ctx ->
                            val previewView = PreviewView(ctx)
                            val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
                            cameraProviderFuture.addListener({
                                val provider = cameraProviderFuture.get()
                                val preview = Preview.Builder().build().also {
                                    it.surfaceProvider = previewView.surfaceProvider
                                }
                                val cap = ImageCapture.Builder().build()
                                imageCapture = cap
                                runCatching {
                                    provider.unbindAll()
                                    provider.bindToLifecycle(lifecycleOwner, CameraSelector.DEFAULT_BACK_CAMERA, preview, cap)
                                }
                            }, ContextCompat.getMainExecutor(ctx))
                            previewView
                        },
                        modifier = Modifier
                            .fillMaxSize()
                            .clip(RoundedCornerShape(20.dp))
                    )
                    if (isProcessing) {
                        CircularProgressIndicator(modifier = Modifier.align(Alignment.Center))
                    }
                }
            } else {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(20.dp),
                    verticalArrangement = Arrangement.Center,
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Icon(Icons.Default.CameraAlt, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
                    Spacer(Modifier.height(8.dp))
                    Text("Camera permission lets you snap a book index page directly.", style = MaterialTheme.typography.bodyMedium)
                    Spacer(Modifier.height(10.dp))
                    Button(
                        onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = CharcoalBg)
                    ) {
                        Text("Enable Camera")
                    }
                }
            }
        }

        Row(horizontalArrangement = Arrangement.spacedBy(10.dp), modifier = Modifier.fillMaxWidth()) {
            Button(
                onClick = {
                    val cap = imageCapture ?: return@Button
                    isProcessing = true
                    val out = File(context.cacheDir, "toc_snap_${System.currentTimeMillis()}.jpg")
                    val outputOptions = ImageCapture.OutputFileOptions.Builder(out).build()
                    cap.takePicture(
                        outputOptions,
                        ContextCompat.getMainExecutor(context),
                        object : ImageCapture.OnImageSavedCallback {
                            override fun onImageSaved(outputFileResults: ImageCapture.OutputFileResults) {
                                scope.launch {
                                    val bmp = BitmapFactory.decodeFile(out.absolutePath)
                                    if (bmp != null) {
                                        TocOcrParser.recognizeBitmapOffline(bmp, includeDevanagari = true)
                                            .onSuccess { handleRecognizedText(it) }
                                            .onFailure { viewModel.showToast("OCR failed") }
                                    }
                                    isProcessing = false
                                }
                            }
                            override fun onError(exception: ImageCaptureException) {
                                isProcessing = false
                                viewModel.showToast("Capture error: ${exception.message}")
                            }
                        }
                    )
                },
                enabled = hasCameraPermission && !isProcessing,
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary, contentColor = CharcoalBg),
                modifier = Modifier.weight(1f).testTag("scan_capture_btn")
            ) {
                Icon(Icons.Default.CameraAlt, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("Snap ToC Page")
            }

            OutlinedButton(
                onClick = {
                    photoPicker.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                },
                enabled = !isProcessing,
                modifier = Modifier.weight(1f).testTag("scan_gallery_btn")
            ) {
                Icon(Icons.Default.PhotoLibrary, contentDescription = null)
                Spacer(Modifier.width(6.dp))
                Text("Pick Photo")
            }
        }

        // Manual Paste / Quick Text ToC Import fallback (great for digital syllabus lists!)
        Surface(
            shape = RoundedCornerShape(16.dp),
            color = MaterialTheme.colorScheme.surface,
            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline),
            modifier = Modifier.fillMaxWidth()
        ) {
            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text("Or Paste Index / Syllabus Text", style = MaterialTheme.typography.titleSmall)
                OutlinedTextField(
                    value = rawOcrText,
                    onValueChange = { rawOcrText = it },
                    label = { Text("Paste chapters (e.g. 1. the rise of nationalism 1-24)") },
                    minLines = 3,
                    modifier = Modifier.fillMaxWidth().testTag("ocr_paste_input")
                )
                OutlinedButton(
                    onClick = { handleRecognizedText(rawOcrText) },
                    enabled = rawOcrText.isNotBlank(),
                    modifier = Modifier.align(Alignment.End)
                ) {
                    Text("Parse & Review Chapters")
                }
            }
        }
    }

    if (showReviewModal) {
        ReviseUnifiedDialog(
            title = "Review & Edit Extracted ToC",
            subtitle = "${editableChapters.size} chapters detected",
            icon = Icons.Default.TextFormat,
            onDismiss = { showReviewModal = false },
            confirmLabel = "Save Book (${editableChapters.size})",
            confirmEnabled = editableChapters.isNotEmpty(),
            onConfirm = {
                viewModel.addBookWithChapters(
                    title = extractedBookTitle,
                    subject = extractedSubject,
                    examTier = "",
                    paper = "",
                    seriesName = "",
                    volumeNumber = 0,
                    deadlineEpochDay = null,
                    sharedAcrossExams = false,
                    pdfUri = null,
                    pdfUrl = null,
                    parsedChapters = editableChapters.toList()
                )
                showReviewModal = false
            }
        ) {
            OutlinedTextField(
                value = extractedBookTitle,
                onValueChange = { extractedBookTitle = it },
                label = { Text("Book Name") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(6.dp))
            OutlinedTextField(
                value = extractedSubject,
                onValueChange = { extractedSubject = it },
                label = { Text("Subject / Tag") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(Modifier.height(8.dp))
            Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                Text("Auto-Format Title Case", style = MaterialTheme.typography.bodySmall, modifier = Modifier.weight(1f))
                Switch(
                    checked = applyTitleCase,
                    onCheckedChange = { checked ->
                        applyTitleCase = checked
                        if (checked) {
                            val updated = editableChapters.map { it.copy(title = SpacedRepetitionEngine.formatTitleCase(it.title)) }
                            editableChapters.clear()
                            editableChapters.addAll(updated)
                        }
                    }
                )
            }
            Spacer(Modifier.height(8.dp))
            editableChapters.forEachIndexed { idx, ch ->
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(vertical = 4.dp)
                ) {
                    Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        OutlinedTextField(
                            value = ch.title,
                            onValueChange = { editableChapters[idx] = ch.copy(title = it) },
                            label = { Text("Chapter ${idx + 1}") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            OutlinedTextField(
                                value = ch.startPage.toString(),
                                onValueChange = { v -> editableChapters[idx] = ch.copy(startPage = v.toIntOrNull() ?: ch.startPage) },
                                label = { Text("Start") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            OutlinedTextField(
                                value = ch.endPage.toString(),
                                onValueChange = { v -> editableChapters[idx] = ch.copy(endPage = v.toIntOrNull() ?: ch.endPage) },
                                label = { Text("End") },
                                singleLine = true,
                                modifier = Modifier.weight(1f)
                            )
                            if (idx > 0) {
                                IconButton(onClick = {
                                    // Merge split line with previous chapter
                                    val prev = editableChapters[idx - 1]
                                    editableChapters[idx - 1] = prev.copy(
                                        title = "${prev.title} ${ch.title}".trim(),
                                        endPage = maxOf(prev.endPage, ch.endPage)
                                    )
                                    editableChapters.removeAt(idx)
                                }) {
                                    Icon(Icons.Default.MergeType, contentDescription = "Merge with previous line")
                                }
                            }
                            IconButton(onClick = { editableChapters.removeAt(idx) }) {
                                Icon(Icons.Default.Delete, contentDescription = "Remove row", tint = StatusWeak)
                            }
                        }
                    }
                }
            }
        }
    }
}
