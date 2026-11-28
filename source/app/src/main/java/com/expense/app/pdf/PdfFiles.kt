package com.expense.app.pdf

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.core.content.FileProvider
import com.expense.app.domain.util.Dates
import java.io.File
import java.time.YearMonth

object PdfFiles {
    fun fileName(month: YearMonth): String =
        "Expense_Report_${Dates.fileNameMonth(month)}.pdf"

    fun writeToCache(context: Context, bytes: ByteArray, month: YearMonth): File {
        val directory = File(context.cacheDir, "reports").apply { mkdirs() }
        val file = File(directory, fileName(month))
        file.writeBytes(bytes)
        return file
    }

    fun shareIntent(context: Context, file: File): Intent {
        val uri: Uri = FileProvider.getUriForFile(
            context,
            "${context.packageName}.fileprovider",
            file,
        )
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        return Intent.createChooser(send, "Share report")
    }
}
