package com.himanshu.pdfcreatordocscanner

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LocalContentColor
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.himanshu.pdfcreatordocscanner.ui.theme.Coral
import com.himanshu.pdfcreatordocscanner.ui.theme.Hint
import com.himanshu.pdfcreatordocscanner.ui.theme.Ink
import com.himanshu.pdfcreatordocscanner.ui.theme.Line
import com.himanshu.pdfcreatordocscanner.ui.theme.LineSoft
import com.himanshu.pdfcreatordocscanner.ui.theme.Muted
import com.himanshu.pdfcreatordocscanner.ui.theme.PdfBadgeBg
import com.himanshu.pdfcreatordocscanner.ui.theme.PdfBadgeText
import com.himanshu.pdfcreatordocscanner.ui.theme.SearchBg
import com.himanshu.pdfcreatordocscanner.ui.theme.ThumbBg
import com.himanshu.pdfcreatordocscanner.ui.theme.White
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Calendar
import java.util.Locale

/** Coral rounded logo mark with a small sheet inside. */
@Composable
fun FolioMark(markSize: Dp = 30.dp) {
    Box(
        modifier = Modifier
            .size(markSize)
            .clip(RoundedCornerShape(markSize * 0.33f))
            .background(Coral),
        contentAlignment = Alignment.Center
    ) {
        Canvas(Modifier.size(markSize * 0.5f)) {
            val w = size.width
            val h = size.height
            drawRoundRect(
                color = White,
                topLeft = Offset(w * 0.1f, 0f),
                size = Size(w * 0.8f, h),
                cornerRadius = CornerRadius(3.dp.toPx()),
                style = Stroke(1.8.dp.toPx())
            )
            for (i in 0..2) {
                val y = h * (0.28f + 0.2f * i)
                drawLine(White, Offset(w * 0.28f, y), Offset(w * 0.72f, y), strokeWidth = 1.6.dp.toPx())
            }
        }
    }
}

/** Documents tab icon (a sheet with lines). Takes its colour from LocalContentColor. */
@Composable
fun SheetIcon() {
    val c = LocalContentColor.current
    Canvas(Modifier.size(22.dp)) {
        val w = size.width
        val h = size.height
        drawRoundRect(
            color = c,
            topLeft = Offset(w * 0.17f, h * 0.08f),
            size = Size(w * 0.66f, h * 0.84f),
            cornerRadius = CornerRadius(3.dp.toPx()),
            style = Stroke(1.8.dp.toPx())
        )
        for (i in 0..2) {
            val y = h * (0.32f + 0.17f * i)
            drawLine(c, Offset(w * 0.32f, y), Offset(w * 0.68f, y), strokeWidth = 1.6.dp.toPx())
        }
    }
}

@Composable
fun Avatar(name: String, onClick: () -> Unit) {
    val initials = name.trim().split(" ").filter { it.isNotBlank() }
        .take(2).joinToString("") { it.first().uppercase() }
        .ifBlank { "ME" }
    Box(
        modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(androidx.compose.ui.graphics.Color(0xFFF4E3D9))
            .clickable(onClick = onClick),
        contentAlignment = Alignment.Center
    ) {
        Text(
            initials,
            color = androidx.compose.ui.graphics.Color(0xFF8A5A43),
            fontSize = 12.sp,
            fontWeight = FontWeight.ExtraBold
        )
    }
}

@Composable
fun SearchField(value: String, onChange: (String) -> Unit, modifier: Modifier = Modifier) {
    val shape = RoundedCornerShape(14.dp)
    BasicTextField(
        value = value,
        onValueChange = onChange,
        singleLine = true,
        textStyle = MaterialTheme.typography.bodyMedium.copy(color = Ink),
        cursorBrush = SolidColor(Coral),
        modifier = modifier
            .fillMaxWidth()
            .height(46.dp),
        decorationBox = { inner ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(shape)
                    .background(SearchBg)
                    .border(1.dp, Line, shape)
                    .padding(horizontal = 14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(9.dp)
            ) {
                Icon(Icons.Filled.Search, contentDescription = null, tint = Hint, modifier = Modifier.size(18.dp))
                Box(Modifier.weight(1f)) {
                    if (value.isEmpty()) {
                        Text("Search your documents", color = Hint, style = MaterialTheme.typography.bodyMedium)
                    }
                    inner()
                }
                if (value.isNotEmpty()) {
                    Icon(
                        Icons.Filled.Close,
                        contentDescription = "Clear",
                        tint = Hint,
                        modifier = Modifier
                            .size(18.dp)
                            .clickable { onChange("") }
                    )
                }
            }
        }
    )
}

@Composable
fun PdfBadge() {
    Text(
        "PDF",
        color = PdfBadgeText,
        fontSize = 9.sp,
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = 0.4.sp,
        modifier = Modifier
            .clip(RoundedCornerShape(7.dp))
            .background(PdfBadgeBg)
            .padding(horizontal = 7.dp, vertical = 5.dp)
    )
}

/** First page of the PDF as a small preview. */
@Composable
fun DocThumb(file: File, width: Dp = 48.dp, height: Dp = 56.dp) {
    val bitmap by produceState<ImageBitmap?>(initialValue = null, file.path, file.lastModified()) {
        value = withContext(Dispatchers.IO) {
            ScanRepository.renderThumb(file, 200)?.asImageBitmap()
        }
    }
    Box(
        modifier = Modifier
            .size(width, height)
            .clip(RoundedCornerShape(9.dp))
            .background(ThumbBg),
        contentAlignment = Alignment.Center
    ) {
        bitmap?.let {
            Image(
                bitmap = it,
                contentDescription = null,
                contentScale = ContentScale.Crop,
                alignment = Alignment.TopCenter,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}

@Composable
fun DocRow(doc: ScanDoc, onClick: () -> Unit, onMore: () -> Unit) {
    Column {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable(onClick = onClick)
                .padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            DocThumb(doc.file)
            Column(Modifier.weight(1f)) {
                Text(
                    doc.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = Ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(3.dp))
                Text(docMeta(doc), style = MaterialTheme.typography.bodySmall, color = Muted)
            }
            PdfBadge()
            IconButton(onClick = onMore, modifier = Modifier.size(32.dp)) {
                Icon(Icons.Filled.MoreVert, contentDescription = "More", tint = Muted)
            }
        }
        HorizontalDivider(color = LineSoft)
    }
}

@Composable
fun EmptyState(title: String, subtitle: String, onScan: (() -> Unit)? = null) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 32.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        FolioMark(44.dp)
        Spacer(Modifier.height(14.dp))
        Text(title, style = MaterialTheme.typography.titleMedium, color = Ink)
        Spacer(Modifier.height(4.dp))
        Text(subtitle, style = MaterialTheme.typography.bodyMedium, color = Muted, textAlign = TextAlign.Center)
        if (onScan != null) {
            Spacer(Modifier.height(16.dp))
            CoralButton("Scan a document", onScan)
        }
    }
}

@Composable
fun CoralButton(text: String, onClick: () -> Unit, modifier: Modifier = Modifier) {
    Button(
        onClick = onClick,
        modifier = modifier,
        shape = RoundedCornerShape(12.dp),
        colors = ButtonDefaults.buttonColors(containerColor = Coral, contentColor = White),
        contentPadding = androidx.compose.foundation.layout.PaddingValues(horizontal = 16.dp, vertical = 12.dp)
    ) {
        Text(text, style = MaterialTheme.typography.labelLarge)
    }
}

private fun sameDay(a: Calendar, b: Calendar) =
    a.get(Calendar.YEAR) == b.get(Calendar.YEAR) && a.get(Calendar.DAY_OF_YEAR) == b.get(Calendar.DAY_OF_YEAR)

/** "4 pages · Today, 10:24 AM" */
fun docMeta(doc: ScanDoc): String {
    val pages = if (doc.pages == 1) "1 page" else "${doc.pages} pages"
    val modified = Calendar.getInstance().apply { timeInMillis = doc.modified }
    val today = Calendar.getInstance()
    val yesterday = Calendar.getInstance().apply { add(Calendar.DAY_OF_YEAR, -1) }
    val whenText = when {
        sameDay(modified, today) ->
            "Today, " + SimpleDateFormat("h:mm a", Locale.getDefault()).format(modified.time)
        sameDay(modified, yesterday) -> "Yesterday"
        else -> SimpleDateFormat("MMM d", Locale.getDefault()).format(modified.time)
    }
    return "$pages · $whenText"
}
