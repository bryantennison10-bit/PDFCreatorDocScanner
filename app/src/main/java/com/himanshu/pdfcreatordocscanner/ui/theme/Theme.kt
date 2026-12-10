package com.himanshu.pdfcreatordocscanner.ui.theme

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable

// Folio is a paper-first light theme, so dynamic color and dark mode are intentionally off.
private val FolioColorScheme = lightColorScheme(
    primary = Coral,
    onPrimary = White,
    primaryContainer = CoralSoft,
    onPrimaryContainer = Ink,
    secondary = Navy,
    onSecondary = White,
    secondaryContainer = Mint,
    onSecondaryContainer = Ink,
    background = Paper,
    onBackground = Ink,
    surface = White,
    onSurface = Ink,
    surfaceVariant = SearchBg,
    onSurfaceVariant = Muted,
    outline = Line,
    outlineVariant = Line,
    error = CoralDeep,
    onError = White
)

@Composable
fun PDFCreatorDocScannerTheme(content: @Composable () -> Unit) {
    MaterialTheme(
        colorScheme = FolioColorScheme,
        typography = Typography,
        content = content
    )
}
