package com.expense.app.pdf

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Color
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import java.io.Closeable
import java.io.File
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Holds an open PdfRenderer for the preview screen. Pages are rendered lazily as they scroll
 * into view so long reports don't load every page bitmap into memory at once.
 */
class PdfPreviewRenderer private constructor(
    private val file: File,
    private val descriptor: ParcelFileDescriptor,
    private val renderer: PdfRenderer,
) : Closeable {

    val pageCount: Int = renderer.pageCount

    @Synchronized
    fun renderPage(index: Int, targetWidthPx: Int): Bitmap {
        val page = renderer.openPage(index)
        return try {
            val width = targetWidthPx.coerceIn(400, 1600)
            val scale = width / page.width.toFloat()
            val height = (page.height * scale).toInt().coerceAtLeast(1)
            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            bitmap.eraseColor(Color.WHITE)
            page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
            bitmap
        } finally {
            page.close()
        }
    }

    @Synchronized
    override fun close() {
        if (!closed) {
            closed = true
            try {
                renderer.close()
            } finally {
                descriptor.close()
                file.delete()
            }
        }
    }

    private var closed = false

    companion object {
        suspend fun open(context: Context, bytes: ByteArray): PdfPreviewRenderer =
            withContext(Dispatchers.IO) {
                val directory = File(context.cacheDir, "reports").apply { mkdirs() }
                val file = File(directory, "preview_${System.nanoTime()}.pdf")
                file.writeBytes(bytes)
                val descriptor = ParcelFileDescriptor.open(
                    file,
                    ParcelFileDescriptor.MODE_READ_ONLY,
                )
                try {
                    PdfPreviewRenderer(file, descriptor, PdfRenderer(descriptor))
                } catch (exception: IOException) {
                    descriptor.close()
                    file.delete()
                    throw exception
                } catch (exception: SecurityException) {
                    descriptor.close()
                    file.delete()
                    throw exception
                }
            }
    }
}
