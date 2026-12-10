package com.himanshu.pdfcreatordocscanner

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Matrix
import android.graphics.Paint
import android.graphics.Rect
import android.graphics.pdf.PdfDocument
import android.media.ExifInterface
import android.net.Uri
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/** Gallery ki multiple photos ko ek PDF mein badalta hai. Har photo = ek page. */
object ImagePdf {

    private const val PAGE_WIDTH = 595      // A4 width in points
    private const val MAX_DECODE_SIDE = 2200 // memory bachane ke liye

    fun create(context: Context, uris: List<Uri>): File? {
        if (uris.isEmpty()) return null

        val dir = File(context.filesDir, "scans").apply { mkdirs() }
        val stamp = SimpleDateFormat("yyyy-MM-dd HH.mm", Locale.US).format(Date())
        var target = File(dir, "Photos $stamp.pdf")
        var n = 2
        while (target.exists()) {
            target = File(dir, "Photos $stamp ($n).pdf")
            n++
        }

        val pdf = PdfDocument()
        var pagesAdded = 0
        try {
            val paint = Paint(Paint.FILTER_BITMAP_FLAG or Paint.ANTI_ALIAS_FLAG)
            for (uri in uris) {
                val bitmap = decode(context, uri) ?: continue
                try {
                    val pageHeight = (bitmap.height * (PAGE_WIDTH.toFloat() / bitmap.width))
                        .toInt().coerceAtLeast(1)
                    val info = PdfDocument.PageInfo.Builder(PAGE_WIDTH, pageHeight, pagesAdded + 1).create()
                    val page = pdf.startPage(info)
                    page.canvas.drawColor(Color.WHITE)
                    page.canvas.drawBitmap(bitmap, null, Rect(0, 0, PAGE_WIDTH, pageHeight), paint)
                    pdf.finishPage(page)
                    pagesAdded++
                } finally {
                    bitmap.recycle()
                }
            }
            if (pagesAdded == 0) return null
            target.outputStream().use { pdf.writeTo(it) }
            return target
        } catch (e: Exception) {
            target.delete()
            return null
        } finally {
            pdf.close()
        }
    }

    private fun decode(context: Context, uri: Uri): Bitmap? {
        return try {
            val resolver = context.contentResolver

            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

            var sample = 1
            while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= MAX_DECODE_SIDE) {
                sample *= 2
            }
            val opts = BitmapFactory.Options().apply { inSampleSize = sample }
            val raw = resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
                ?: return null

            val orientation = resolver.openInputStream(uri)?.use {
                ExifInterface(it).getAttributeInt(
                    ExifInterface.TAG_ORIENTATION,
                    ExifInterface.ORIENTATION_NORMAL
                )
            } ?: ExifInterface.ORIENTATION_NORMAL

            val matrix = Matrix()
            when (orientation) {
                ExifInterface.ORIENTATION_ROTATE_90 -> matrix.postRotate(90f)
                ExifInterface.ORIENTATION_ROTATE_180 -> matrix.postRotate(180f)
                ExifInterface.ORIENTATION_ROTATE_270 -> matrix.postRotate(270f)
                ExifInterface.ORIENTATION_FLIP_HORIZONTAL -> matrix.postScale(-1f, 1f)
                ExifInterface.ORIENTATION_FLIP_VERTICAL -> matrix.postScale(1f, -1f)
                else -> return raw
            }
            val rotated = Bitmap.createBitmap(raw, 0, 0, raw.width, raw.height, matrix, true)
            if (rotated != raw) raw.recycle()
            rotated
        } catch (e: Exception) {
            null
        }
    }
}
