package com.himanshu.pdfcreatordocscanner

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.himanshu.pdfcreatordocscanner.ui.theme.PDFCreatorDocScannerTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            PDFCreatorDocScannerTheme {
                AppRoot()
            }
        }
    }
}
