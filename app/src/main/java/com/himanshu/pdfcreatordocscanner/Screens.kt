package com.himanshu.pdfcreatordocscanner

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.himanshu.pdfcreatordocscanner.ui.theme.Coral
import com.himanshu.pdfcreatordocscanner.ui.theme.CoralDeep
import com.himanshu.pdfcreatordocscanner.ui.theme.Ink
import com.himanshu.pdfcreatordocscanner.ui.theme.Line
import com.himanshu.pdfcreatordocscanner.ui.theme.Muted
import com.himanshu.pdfcreatordocscanner.ui.theme.Navy
import com.himanshu.pdfcreatordocscanner.ui.theme.White
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

private fun greetingText(): String {
    val hour = Calendar.getInstance().get(Calendar.HOUR_OF_DAY)
    return when {
        hour < 12 -> "Good morning"
        hour < 17 -> "Good afternoon"
        else -> "Good evening"
    }
}

private fun filterDocs(docs: List<ScanDoc>, query: String): List<ScanDoc> =
    if (query.isBlank()) docs else docs.filter { it.name.contains(query.trim(), ignoreCase = true) }

@Composable
private fun HeroCard(onScan: () -> Unit, onPickPhotos: () -> Unit) {
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(Navy)
            .drawBehind {
                val center = Offset(size.width - 54.dp.toPx(), 33.dp.toPx())
                drawCircle(Color.White.copy(alpha = 0.03f), radius = 116.dp.toPx(), center = center)
                drawCircle(Color.White.copy(alpha = 0.03f), radius = 95.dp.toPx(), center = center)
                drawCircle(
                    Color.White.copy(alpha = 0.13f),
                    radius = 74.dp.toPx(),
                    center = center,
                    style = Stroke(1.dp.toPx())
                )
            }
            .padding(19.dp)
    ) {
        Column {
            Text("YOUR POCKET SCANNER", color = Color(0xFFCAD4DC), fontSize = 12.sp)
            Spacer(Modifier.height(6.dp))
            Text(
                "Turn paper into\nsomething useful.",
                color = White,
                style = MaterialTheme.typography.headlineSmall
            )
            Spacer(Modifier.height(15.dp))
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                CoralButton("Scan pages", onScan, Modifier.weight(1f))
                Button(
                    onClick = onPickPhotos,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                        containerColor = Color.White.copy(alpha = 0.14f),
                        contentColor = White
                    ),
                    contentPadding = PaddingValues(horizontal = 16.dp, vertical = 12.dp)
                ) {
                    Text("From photos", style = MaterialTheme.typography.labelLarge, maxLines = 1)
                }
            }
            Spacer(Modifier.height(10.dp))
            Text(
                "Jitne chaho utne pages ya photos add karo, sab ek PDF mein.",
                color = Color(0xFFCAD4DC),
                fontSize = 11.sp
            )
        }
    }
}

@Composable
private fun SectionHeader(title: String, action: String? = null, onAction: () -> Unit = {}) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(bottom = 4.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(title, style = MaterialTheme.typography.titleMedium, color = Ink)
        if (action != null) {
            Text(
                action,
                color = CoralDeep,
                fontSize = 12.sp,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.clickable(onClick = onAction)
            )
        }
    }
}

@Composable
fun HomeScreen(
    userName: String,
    docs: List<ScanDoc>,
    query: String,
    onQuery: (String) -> Unit,
    onScan: () -> Unit,
    onPickPhotos: () -> Unit,
    onOpen: (ScanDoc) -> Unit,
    onMore: (ScanDoc) -> Unit,
    onSeeAll: () -> Unit,
    onProfile: () -> Unit,
    modifier: Modifier = Modifier
) {
    val filtered = remember(docs, query) { filterDocs(docs, query) }
    val shown = if (query.isBlank()) filtered.take(4) else filtered
    val dateText = remember {
        SimpleDateFormat("EEEE, MMMM d", Locale.getDefault()).format(Calendar.getInstance().time).uppercase()
    }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 17.dp)
    ) {
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    FolioMark(30.dp)
                    Text("Doc Scanner", style = MaterialTheme.typography.headlineSmall, color = Ink)
                }
                Avatar(userName, onProfile)
            }
            Spacer(Modifier.height(24.dp))
            Text(dateText, color = Muted, fontSize = 13.sp)
            Spacer(Modifier.height(4.dp))
            Text(
                "${greetingText()},\n${userName.ifBlank { "there" }}",
                style = MaterialTheme.typography.headlineMedium,
                color = Ink
            )
            Spacer(Modifier.height(16.dp))
            SearchField(query, onQuery)
            Spacer(Modifier.height(20.dp))
            HeroCard(onScan, onPickPhotos)
            Spacer(Modifier.height(22.dp))
            SectionHeader(
                title = if (query.isBlank()) "Recent documents" else "Results",
                action = if (query.isBlank() && docs.size > shown.size) "See all" else null,
                onAction = onSeeAll
            )
        }
        if (shown.isEmpty()) {
            item {
                if (docs.isEmpty()) {
                    EmptyState(
                        title = "No documents yet",
                        subtitle = "Scan your first page and it will show up here.",
                        onScan = onScan
                    )
                } else {
                    EmptyState(title = "No match", subtitle = "Try a different name.")
                }
            }
        } else {
            items(shown, key = { it.file.path }) { doc ->
                DocRow(doc, onClick = { onOpen(doc) }, onMore = { onMore(doc) })
            }
        }
    }
}

@Composable
fun DocumentsScreen(
    docs: List<ScanDoc>,
    query: String,
    onQuery: (String) -> Unit,
    onScan: () -> Unit,
    onOpen: (ScanDoc) -> Unit,
    onMore: (ScanDoc) -> Unit,
    modifier: Modifier = Modifier
) {
    val filtered = remember(docs, query) { filterDocs(docs, query) }

    LazyColumn(
        modifier = modifier.fillMaxSize(),
        contentPadding = PaddingValues(horizontal = 20.dp, vertical = 17.dp)
    ) {
        item {
            Text("Documents", style = MaterialTheme.typography.headlineMedium, color = Ink)
            Spacer(Modifier.height(2.dp))
            Text(
                if (docs.size == 1) "1 document" else "${docs.size} documents",
                color = Muted,
                style = MaterialTheme.typography.bodyMedium
            )
            Spacer(Modifier.height(16.dp))
            SearchField(query, onQuery)
            Spacer(Modifier.height(12.dp))
        }
        if (filtered.isEmpty()) {
            item {
                if (docs.isEmpty()) {
                    EmptyState(
                        title = "No documents yet",
                        subtitle = "Scan your first page and it will show up here.",
                        onScan = onScan
                    )
                } else {
                    EmptyState(title = "No match", subtitle = "Try a different name.")
                }
            }
        } else {
            items(filtered, key = { it.file.path }) { doc ->
                DocRow(doc, onClick = { onOpen(doc) }, onMore = { onMore(doc) })
            }
        }
    }
}

@Composable
fun SettingsScreen(
    userName: String,
    onName: (String) -> Unit,
    docCount: Int,
    modifier: Modifier = Modifier
) {
    Column(
        modifier = modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp, vertical = 17.dp)
    ) {
        Text("Settings", style = MaterialTheme.typography.headlineMedium, color = Ink)
        Spacer(Modifier.height(20.dp))

        SettingsCard {
            Text("Profile", style = MaterialTheme.typography.titleMedium, color = Ink)
            Spacer(Modifier.height(10.dp))
            OutlinedTextField(
                value = userName,
                onValueChange = onName,
                label = { Text("Your name") },
                singleLine = true,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.fillMaxWidth(),
                colors = OutlinedTextFieldDefaults.colors(
                    focusedBorderColor = Coral,
                    unfocusedBorderColor = Line,
                    focusedLabelColor = Coral,
                    cursorColor = Coral
                )
            )
            Spacer(Modifier.height(6.dp))
            Text(
                "Home screen ke greeting mein dikhega.",
                style = MaterialTheme.typography.bodySmall,
                color = Muted
            )
        }

        Spacer(Modifier.height(16.dp))

        SettingsCard {
            Text("About", style = MaterialTheme.typography.titleMedium, color = Ink)
            Spacer(Modifier.height(10.dp))
            InfoRow("App", "PDF Creator & Doc Scanner")
            InfoRow("Version", "1.0")
            InfoRow("Saved documents", docCount.toString())
            Spacer(Modifier.height(8.dp))
            Text(
                "Aapke scans sirf is phone mein private rehte hain. Downloads mein copy karne ke liye document ke ⋮ menu se \"Save to Downloads\" chuno.",
                style = MaterialTheme.typography.bodySmall,
                color = Muted
            )
        }
    }
}

@Composable
private fun SettingsCard(content: @Composable () -> Unit) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(White)
            .padding(18.dp)
    ) {
        content()
    }
}

@Composable
private fun InfoRow(label: String, value: String) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 6.dp),
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Text(label, style = MaterialTheme.typography.bodyMedium, color = Muted)
        Text(
            value,
            style = MaterialTheme.typography.bodyMedium,
            color = Ink,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.widthIn(max = 200.dp)
        )
    }
}
