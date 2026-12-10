package com.himanshu.pdfcreatordocscanner

import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.statusBars
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.input.pointer.PointerEventPass
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.unit.dp
import com.himanshu.pdfcreatordocscanner.ui.theme.Ink
import com.himanshu.pdfcreatordocscanner.ui.theme.Line
import com.himanshu.pdfcreatordocscanner.ui.theme.Muted
import com.himanshu.pdfcreatordocscanner.ui.theme.Navy
import com.himanshu.pdfcreatordocscanner.ui.theme.Paper
import com.himanshu.pdfcreatordocscanner.ui.theme.White
import com.himanshu.pdfcreatordocscanner.ui.theme.Coral
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.File

private val ViewerBg = Color(0xFFEBE8DF)
private const val MAX_RENDER_WIDTH = 2400
private const val MAX_ZOOM = 3f

/**
 * PdfRenderer ek time pe sirf ek page kholta hai, isliye saare renders ek lock ke andar hote hain.
 */
class PdfPages private constructor(
    private val fd: ParcelFileDescriptor,
    private val renderer: PdfRenderer,
    val sizes: List<Pair<Int, Int>>
) {
    private val lock = Any()
    @Volatile
    private var closed = false

    val count: Int get() = sizes.size

    suspend fun render(index: Int, widthPx: Int): Bitmap? = withContext(Dispatchers.IO) {
        val job = coroutineContext
        synchronized(lock) {
            job.ensureActive()
            if (closed) {
                null
            } else {
                try {
                    val page = renderer.openPage(index)
                    try {
                        val h = (widthPx * page.height.toFloat() / page.width).toInt().coerceAtLeast(1)
                        val bmp = Bitmap.createBitmap(widthPx, h, Bitmap.Config.ARGB_8888)
                        bmp.eraseColor(android.graphics.Color.WHITE)
                        page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        bmp
                    } finally {
                        page.close()
                    }
                } catch (e: Exception) {
                    null
                } catch (e: OutOfMemoryError) {
                    null
                }
            }
        }
    }

    fun close() {
        synchronized(lock) {
            closed = true
            runCatching { renderer.close() }
            runCatching { fd.close() }
        }
    }

    companion object {
        suspend fun open(file: File): PdfPages? = withContext(Dispatchers.IO) {
            var fd: ParcelFileDescriptor? = null
            try {
                fd = ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY)
                val renderer = PdfRenderer(fd)
                val sizes = (0 until renderer.pageCount).map { i ->
                    val p = renderer.openPage(i)
                    try {
                        p.width to p.height
                    } finally {
                        p.close()
                    }
                }
                PdfPages(fd, renderer, sizes)
            } catch (e: Exception) {
                runCatching { fd?.close() }
                null
            }
        }
    }
}

@Composable
fun PdfViewerScreen(
    doc: ScanDoc,
    onBack: () -> Unit,
    onShare: () -> Unit,
    onMore: () -> Unit
) {
    val loadState by produceState(initialValue = false to (null as PdfPages?), doc.file.path) {
        value = true to PdfPages.open(doc.file)
    }
    val loaded = loadState.first
    val pages = loadState.second

    DisposableEffect(pages) {
        onDispose { pages?.close() }
    }

    val listState = rememberLazyListState()
    val currentPage by remember { derivedStateOf { listState.firstVisibleItemIndex + 1 } }

    // scale = abhi screen pe dikhne wala zoom, renderScale = jis resolution pe pages render hote hain
    var scale by remember { mutableFloatStateOf(1f) }
    var renderScale by remember { mutableFloatStateOf(1f) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Paper)
    ) {
        // Top bar
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .background(White)
                .windowInsetsPadding(WindowInsets.statusBars)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Ink)
                }
                Column(Modifier.weight(1f)) {
                    Text(
                        doc.name,
                        style = MaterialTheme.typography.titleSmall,
                        color = Ink,
                        maxLines = 1,
                        overflow = androidx.compose.ui.text.style.TextOverflow.Ellipsis
                    )
                    Text(
                        if (pages != null) "Page ${currentPage.coerceAtMost(pages.count)} of ${pages.count}" else docMeta(doc),
                        style = MaterialTheme.typography.bodySmall,
                        color = Muted
                    )
                }
                IconButton(onClick = onShare) {
                    Icon(Icons.Filled.Share, contentDescription = "Share", tint = Ink)
                }
                IconButton(onClick = onMore) {
                    Icon(Icons.Filled.MoreVert, contentDescription = "More", tint = Ink)
                }
            }
            HorizontalDivider(color = Line)
        }

        // Pages
        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .background(ViewerBg)
                .windowInsetsPadding(WindowInsets.navigationBars)
        ) {
            when {
                !loaded -> CircularProgressIndicator(
                    color = Coral,
                    modifier = Modifier.align(Alignment.Center)
                )

                pages == null || pages.count == 0 -> Text(
                    "PDF khul nahi paya",
                    color = Muted,
                    modifier = Modifier.align(Alignment.Center)
                )

                else -> BoxWithConstraints(
                    modifier = Modifier
                        .fillMaxSize()
                        // Do ungliyon se pinch zoom (Initial pass, taaki scroll beech mein na aaye)
                        .pointerInput(Unit) {
                            awaitEachGesture {
                                awaitFirstDown(requireUnconsumed = false, pass = PointerEventPass.Initial)
                                var zoomed = false
                                do {
                                    val event = awaitPointerEvent(PointerEventPass.Initial)
                                    if (event.changes.count { it.pressed } >= 2) {
                                        val zoom = event.calculateZoom()
                                        if (zoom != 1f) {
                                            scale = (scale * zoom).coerceIn(1f, MAX_ZOOM)
                                            zoomed = true
                                        }
                                        event.changes.forEach { it.consume() }
                                    }
                                } while (event.changes.any { it.pressed })
                                if (zoomed) {
                                    if (scale < 1.05f) scale = 1f
                                    renderScale = scale
                                }
                            }
                        }
                        // Double tap: zoom in / out
                        .pointerInput(Unit) {
                            detectTapGestures(onDoubleTap = {
                                scale = if (scale > 1.05f) 1f else 2.5f
                                renderScale = scale
                            })
                        }
                ) {
                    // maxWidth ko yahin save karo: andar ke Box/LazyColumn se seedha use nahi ho sakta
                    val viewportWidth = maxWidth
                    val viewportPx = with(LocalDensity.current) { viewportWidth.toPx() }
                    val renderWidth = (viewportPx * renderScale).toInt()
                        .coerceIn(600, MAX_RENDER_WIDTH)

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .horizontalScroll(rememberScrollState())
                    ) {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier
                                .width(viewportWidth * scale)
                                .fillMaxHeight(),
                            contentPadding = PaddingValues(12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(count = pages.count, key = { it }) { index ->
                                PdfPageView(pages, index, renderWidth)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun PdfPageView(pages: PdfPages, index: Int, renderWidth: Int) {
    val (w, h) = pages.sizes[index]
    val bitmap by produceState<ImageBitmap?>(initialValue = null, index, renderWidth) {
        value = pages.render(index, renderWidth)?.asImageBitmap()
    }
    Box(
        modifier = Modifier
            .fillMaxWidth()
            .aspectRatio(w.toFloat() / h.toFloat())
            .shadow(2.dp, RoundedCornerShape(2.dp))
            .clip(RoundedCornerShape(2.dp))
            .background(White)
    ) {
        bitmap?.let {
            Image(
                bitmap = it,
                contentDescription = "Page ${index + 1}",
                contentScale = ContentScale.FillBounds,
                modifier = Modifier.fillMaxSize()
            )
        }
    }
}
