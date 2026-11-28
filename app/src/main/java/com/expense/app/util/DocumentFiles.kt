package com.expense.app.util

import android.content.Context
import android.net.Uri
import java.io.IOException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

object DocumentFiles {
    suspend fun writeText(context: Context, uri: Uri, text: String) = withContext(Dispatchers.IO) {
        val bytes = text.toByteArray(Charsets.UTF_8)
        writeBytes(context, uri, bytes)
    }

    suspend fun writeBytes(context: Context, uri: Uri, bytes: ByteArray) =
        withContext(Dispatchers.IO) {
            val stream = context.contentResolver.openOutputStream(uri)
                ?: throw IOException("Couldn't open that file for writing.")
            stream.use {
                it.write(bytes)
                it.flush()
            }
        }
}
