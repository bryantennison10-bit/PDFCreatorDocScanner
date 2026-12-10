package com.himanshu.pdfcreatordocscanner

import android.app.Activity
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.mlkit.vision.documentscanner.GmsDocumentScannerOptions
import com.google.mlkit.vision.documentscanner.GmsDocumentScanning
import com.google.mlkit.vision.documentscanner.GmsDocumentScanningResult
import com.himanshu.pdfcreatordocscanner.ui.theme.Coral
import com.himanshu.pdfcreatordocscanner.ui.theme.CoralDeep
import com.himanshu.pdfcreatordocscanner.ui.theme.Hint
import com.himanshu.pdfcreatordocscanner.ui.theme.Ink
import com.himanshu.pdfcreatordocscanner.ui.theme.Line
import com.himanshu.pdfcreatordocscanner.ui.theme.Muted
import com.himanshu.pdfcreatordocscanner.ui.theme.Paper
import com.himanshu.pdfcreatordocscanner.ui.theme.White
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AppRoot() {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var tab by rememberSaveable { mutableIntStateOf(0) }
    var query by rememberSaveable { mutableStateOf("") }
    var docs by remember { mutableStateOf<List<ScanDoc>>(emptyList()) }
    var userName by remember { mutableStateOf(Prefs.getName(context)) }
    var creatingPdf by remember { mutableStateOf(false) }

    var menuDoc by remember { mutableStateOf<ScanDoc?>(null) }
    var renameDoc by remember { mutableStateOf<ScanDoc?>(null) }
    var deleteDoc by remember { mutableStateOf<ScanDoc?>(null) }
    var viewerDoc by remember { mutableStateOf<ScanDoc?>(null) }

    suspend fun reload() {
        docs = withContext(Dispatchers.IO) { ScanRepository.list(context) }
    }

    LaunchedEffect(Unit) { reload() }

    BackHandler(enabled = tab != 0) { tab = 0 }

    // Scan result aane ke baad PDF app ke storage mein save hota hai, phir naam poochte hain.
    val scanLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val uri = GmsDocumentScanningResult.fromActivityResultIntent(result.data)?.pdf?.uri
            if (uri != null) {
                scope.launch {
                    val saved = withContext(Dispatchers.IO) { ScanRepository.importScan(context, uri) }
                    if (saved == null) {
                        Toast.makeText(context, "PDF save nahi ho paya", Toast.LENGTH_LONG).show()
                    } else {
                        reload()
                        query = ""
                        renameDoc = docs.firstOrNull { it.file == saved }
                    }
                }
            }
        }
    }

    // Gallery se multiple photos chuno (jitni chaho) aur ek PDF banao.
    val photosLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.PickMultipleVisualMedia()
    ) { uris ->
        if (uris.isNotEmpty()) {
            scope.launch {
                creatingPdf = true
                val saved = withContext(Dispatchers.IO) { ImagePdf.create(context, uris) }
                creatingPdf = false
                if (saved == null) {
                    Toast.makeText(context, "PDF nahi ban paya", Toast.LENGTH_LONG).show()
                } else {
                    reload()
                    query = ""
                    renameDoc = docs.firstOrNull { it.file == saved }
                }
            }
        }
    }

    fun pickPhotos() {
        photosLauncher.launch(
            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
        )
    }

    fun startScan() {
        val options = GmsDocumentScannerOptions.Builder()
            .setGalleryImportAllowed(true)
            .setPageLimit(100)
            .setResultFormats(GmsDocumentScannerOptions.RESULT_FORMAT_PDF)
            .setScannerMode(GmsDocumentScannerOptions.SCANNER_MODE_FULL)
            .build()
        GmsDocumentScanning.getClient(options)
            .getStartScanIntent(context as Activity)
            .addOnSuccessListener { intentSender ->
                scanLauncher.launch(IntentSenderRequest.Builder(intentSender).build())
            }
            .addOnFailureListener {
                Toast.makeText(context, "Scanner error: ${it.message}", Toast.LENGTH_LONG).show()
            }
    }

    val viewing = viewerDoc
    if (viewing != null) {
        // In-app PDF viewer
        BackHandler { viewerDoc = null }
        PdfViewerScreen(
            doc = viewing,
            onBack = { viewerDoc = null },
            onShare = { sharePdf(context, viewing.file) },
            onMore = { menuDoc = viewing }
        )
    } else Scaffold(
        containerColor = Paper,
        bottomBar = { FolioNavBar(selected = tab, onSelect = { tab = it }) }
    ) { padding ->
        val contentModifier = Modifier.padding(padding)
        when (tab) {
            0 -> HomeScreen(
                userName = userName,
                docs = docs,
                query = query,
                onQuery = { query = it },
                onScan = ::startScan,
                onPickPhotos = ::pickPhotos,
                onOpen = { viewerDoc = it },
                onMore = { menuDoc = it },
                onSeeAll = { tab = 1 },
                onProfile = { tab = 2 },
                modifier = contentModifier
            )

            1 -> DocumentsScreen(
                docs = docs,
                query = query,
                onQuery = { query = it },
                onScan = ::startScan,
                onOpen = { viewerDoc = it },
                onMore = { menuDoc = it },
                modifier = contentModifier
            )

            else -> SettingsScreen(
                userName = userName,
                onName = {
                    userName = it
                    Prefs.setName(context, it)
                },
                docCount = docs.size,
                modifier = contentModifier
            )
        }
    }

    // PDF ban raha hai
    if (creatingPdf) {
        AlertDialog(
            onDismissRequest = {},
            containerColor = White,
            confirmButton = {},
            text = {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    CircularProgressIndicator(color = Coral, modifier = Modifier.size(28.dp), strokeWidth = 3.dp)
                    Spacer(Modifier.size(16.dp))
                    Text("PDF ban raha hai...", color = Ink)
                }
            }
        )
    }

    // Document actions
    menuDoc?.let { doc ->
        ModalBottomSheet(
            onDismissRequest = { menuDoc = null },
            sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true),
            containerColor = White
        ) {
            Column(Modifier.padding(bottom = 24.dp)) {
                Text(
                    doc.name,
                    style = MaterialTheme.typography.titleMedium,
                    color = Ink,
                    maxLines = 1,
                    modifier = Modifier.padding(horizontal = 24.dp, vertical = 8.dp)
                )
                Text(
                    docMeta(doc),
                    style = MaterialTheme.typography.bodySmall,
                    color = Muted,
                    modifier = Modifier.padding(horizontal = 24.dp)
                )
                Spacer(Modifier.height(8.dp))
                HorizontalDivider(color = Line)
                SheetAction("Open") { menuDoc = null; viewerDoc = doc }
                SheetAction("Open in other app") { menuDoc = null; openPdf(context, doc.file) }
                SheetAction("Share") { menuDoc = null; sharePdf(context, doc.file) }
                SheetAction("Save to Downloads") { menuDoc = null; savePdfToDownloads(context, doc.file) }
                SheetAction("Rename") { menuDoc = null; renameDoc = doc }
                SheetAction("Delete", color = CoralDeep) { menuDoc = null; deleteDoc = doc }
            }
        }
    }

    // Rename / name your document
    renameDoc?.let { doc ->
        var text by remember(doc.file.path) { mutableStateOf(doc.name) }
        AlertDialog(
            onDismissRequest = { renameDoc = null },
            containerColor = White,
            title = { Text("Name your document", style = MaterialTheme.typography.titleMedium, color = Ink) },
            text = {
                OutlinedTextField(
                    value = text,
                    onValueChange = { text = it },
                    singleLine = true,
                    shape = androidx.compose.foundation.shape.RoundedCornerShape(14.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = Coral,
                        unfocusedBorderColor = Line,
                        cursorColor = Coral
                    )
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val renamed = ScanRepository.rename(doc.file, text)
                    if (renamed == null) {
                        Toast.makeText(context, "Ye naam valid nahi hai ya pehle se maujood hai", Toast.LENGTH_LONG).show()
                    } else {
                        renameDoc = null
                        viewerDoc = viewerDoc?.let { if (it.file == doc.file) it.copy(file = renamed) else it }
                        scope.launch { reload() }
                    }
                }) { Text("Save", color = Coral, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { renameDoc = null }) { Text("Skip", color = Muted) }
            }
        )
    }

    // Delete confirm
    deleteDoc?.let { doc ->
        AlertDialog(
            onDismissRequest = { deleteDoc = null },
            containerColor = White,
            title = { Text("Delete document?", style = MaterialTheme.typography.titleMedium, color = Ink) },
            text = { Text("\"${doc.name}\" hamesha ke liye delete ho jayega.", color = Muted) },
            confirmButton = {
                TextButton(onClick = {
                    ScanRepository.delete(doc.file)
                    if (viewerDoc?.file == doc.file) viewerDoc = null
                    deleteDoc = null
                    scope.launch { reload() }
                }) { Text("Delete", color = CoralDeep, fontWeight = FontWeight.Bold) }
            },
            dismissButton = {
                TextButton(onClick = { deleteDoc = null }) { Text("Cancel", color = Muted) }
            }
        )
    }
}

@Composable
private fun SheetAction(label: String, color: Color = Ink, onClick: () -> Unit) {
    Text(
        label,
        color = color,
        fontSize = 15.sp,
        fontWeight = FontWeight.SemiBold,
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick)
            .padding(horizontal = 24.dp, vertical = 15.dp)
    )
}

@Composable
private fun FolioNavBar(selected: Int, onSelect: (Int) -> Unit) {
    val colors = NavigationBarItemDefaults.colors(
        selectedIconColor = Coral,
        selectedTextColor = Coral,
        unselectedIconColor = Hint,
        unselectedTextColor = Hint,
        indicatorColor = Color.Transparent
    )
    Column(Modifier.background(White)) {
        HorizontalDivider(color = Line)
        NavigationBar(containerColor = White, tonalElevation = 0.dp) {
            NavigationBarItem(
                selected = selected == 0,
                onClick = { onSelect(0) },
                icon = { Icon(Icons.Filled.Home, contentDescription = null, modifier = Modifier.size(22.dp)) },
                label = { Text("Home", fontSize = 10.sp, fontWeight = FontWeight.Bold) },
                colors = colors
            )
            NavigationBarItem(
                selected = selected == 1,
                onClick = { onSelect(1) },
                icon = { SheetIcon() },
                label = { Text("Documents", fontSize = 10.sp, fontWeight = FontWeight.Bold) },
                colors = colors
            )
            NavigationBarItem(
                selected = selected == 2,
                onClick = { onSelect(2) },
                icon = { Icon(Icons.Filled.Settings, contentDescription = null, modifier = Modifier.size(22.dp)) },
                label = { Text("Settings", fontSize = 10.sp, fontWeight = FontWeight.Bold) },
                colors = colors
            )
        }
    }
}
