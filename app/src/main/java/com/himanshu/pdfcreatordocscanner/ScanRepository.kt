package com.himanshu.pdfcreatordocscanner

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class ScanDoc(val file: File, val pages: Int, val modified: Long) {
    val name: String get() = file.nameWithoutExtension
}

/** Scanned PDFs app ke private storage (files/scans) mein rehte hain. */
object ScanRepository {

    private fun dir(context: Context): File = File(context.filesDir, "scans").apply { mkdirs() }

    fun list(context: Context): List<ScanDoc> =
        dir(context)
            .listFiles { f -> f.isFile && f.extension.equals("pdf", ignoreCase = true) }
            .orEmpty()
            .sortedByDescending { it.lastModified() }
            .map { ScanDoc(it, pageCount(it), it.lastModified()) }

    fun pageCount(file: File): Int {
        return try {
            ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { fd ->
                val renderer = PdfRenderer(fd)
                try {
                    renderer.pageCount
                } finally {
                    renderer.close()
                }
            }
        } catch (e: Exception) {
            0
        }
    }

    /** Scanner ke result ko permanent folder mein copy karta hai. */
    fun importScan(context: Context, source: Uri): File? {
        return try {
            val stamp = SimpleDateFormat("yyyy-MM-dd HH.mm", Locale.US).format(Date())
            val target = uniqueFile(dir(context), "Scan $stamp")
            val input = context.contentResolver.openInputStream(source) ?: return null
            input.use { ins -> target.outputStream().use { out -> ins.copyTo(out) } }
            target
        } catch (e: Exception) {
            null
        }
    }

    private fun uniqueFile(dir: File, base: String): File {
        var file = File(dir, "$base.pdf")
        var i = 2
        while (file.exists()) {
            file = File(dir, "$base ($i).pdf")
            i++
        }
        return file
    }

    /** Naya naam valid ho aur pehle se na ho to renamed file return karta hai, warna null. */
    fun rename(file: File, newName: String): File? {
        val clean = newName.replace(Regex("[\\\\/:*?\"<>|]"), "").trim()
        if (clean.isBlank()) return null
        val target = File(file.parentFile, "$clean.pdf")
        if (target == file) return file
        if (target.exists()) return null
        return if (file.renameTo(target)) target else null
    }

    fun delete(file: File): Boolean = file.delete()

    /** PDF ke pehle page ka chhota preview. */
    fun renderThumb(file: File, targetWidth: Int): Bitmap? {
        return try {
            ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { fd ->
                val renderer = PdfRenderer(fd)
                try {
                    val page = renderer.openPage(0)
                    try {
                        val h = (targetWidth * page.height.toFloat() / page.width).toInt().coerceAtLeast(1)
                        val bmp = Bitmap.createBitmap(targetWidth, h, Bitmap.Config.ARGB_8888)
                        bmp.eraseColor(Color.WHITE)
                        page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        bmp
                    } finally {
                        page.close()
                    }
                } finally {
                    renderer.close()
                }
            }
        } catch (e: Exception) {
            null
        }
    }
}

object Prefs {
    private fun sp(context: Context) =
        context.getSharedPreferences("folio_prefs", Context.MODE_PRIVATE)

    fun getName(context: Context): String = sp(context).getString("name", "").orEmpty()

    fun setName(context: Context, name: String) {
        sp(context).edit().putString("name", name).apply()
    }
}
