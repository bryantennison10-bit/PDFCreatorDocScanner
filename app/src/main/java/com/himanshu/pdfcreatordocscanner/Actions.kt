package com.himanshu.pdfcreatordocscanner

import android.content.ActivityNotFoundException
import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.widget.Toast
import androidx.core.content.FileProvider
import java.io.File

private fun fileUri(context: Context, file: File): Uri =
    FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)

fun openPdf(context: Context, file: File) {
    try {
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(fileUri(context, file), "application/pdf")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(intent)
    } catch (e: ActivityNotFoundException) {
        Toast.makeText(context, "PDF viewer app nahi mila", Toast.LENGTH_LONG).show()
    } catch (e: Exception) {
        Toast.makeText(context, "Open nahi hua: ${e.message}", Toast.LENGTH_LONG).show()
    }
}

fun sharePdf(context: Context, file: File) {
    try {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, fileUri(context, file))
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, "Share PDF"))
    } catch (e: Exception) {
        Toast.makeText(context, "Share nahi hua: ${e.message}", Toast.LENGTH_LONG).show()
    }
}

/** PDF ko Downloads (Android 10+) ya app ke Documents folder (Android 9 aur neeche) mein copy karta hai. */
fun savePdfToDownloads(context: Context, file: File) {
    try {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            val values = ContentValues().apply {
                put(MediaStore.Downloads.DISPLAY_NAME, file.name)
                put(MediaStore.Downloads.MIME_TYPE, "application/pdf")
                put(MediaStore.Downloads.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
            }
            val dest = context.contentResolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, values)
                ?: throw IllegalStateException("File nahi ban payi")
            context.contentResolver.openOutputStream(dest)?.use { out ->
                file.inputStream().use { it.copyTo(out) }
            }
            Toast.makeText(context, "Downloads mein save ho gaya", Toast.LENGTH_LONG).show()
        } else {
            val dir = context.getExternalFilesDir(Environment.DIRECTORY_DOCUMENTS)
                ?: throw IllegalStateException("Storage available nahi hai")
            val dest = File(dir, file.name)
            file.copyTo(dest, overwrite = true)
            Toast.makeText(context, "Saved: ${dest.absolutePath}", Toast.LENGTH_LONG).show()
        }
    } catch (e: Exception) {
        Toast.makeText(context, "Save nahi hua: ${e.message}", Toast.LENGTH_LONG).show()
    }
}
