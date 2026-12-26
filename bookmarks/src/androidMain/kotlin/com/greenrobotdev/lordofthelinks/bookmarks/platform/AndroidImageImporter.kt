package com.greenrobotdev.lordofthelinks.bookmarks.platform

import android.content.Context
import android.graphics.Bitmap
import android.graphics.ImageDecoder
import android.net.Uri
import com.google.mlkit.vision.common.InputImage
import com.google.mlkit.vision.text.TextRecognition
import com.google.mlkit.vision.text.latin.TextRecognizerOptions
import com.greenrobotdev.lordofthelinks.bookmarks.domain.ImageImporter
import com.greenrobotdev.lordofthelinks.bookmarks.domain.imageMetadata
import com.greenrobotdev.lordofthelinks.bookmarks.domain.provider.LinkMetadata
import com.greenrobotdev.lordofthelinks.design.debug.DebugLog
import java.io.File
import java.util.UUID
import kotlin.coroutines.resume
import kotlin.coroutines.resumeWithException
import kotlin.coroutines.suspendCoroutine
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

// Large enough to still read a screenshot on the details screen
private const val THUMBNAIL_EDGE = 1280

class AndroidImageImporter(private val context: Context) : ImageImporter {

    override suspend fun import(url: String): LinkMetadata = withContext(Dispatchers.IO) {
        val source = ImageDecoder.createSource(context.contentResolver, Uri.parse(url))
        val bitmap = ImageDecoder.decodeBitmap(source) { decoder, info, _ ->
            decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE // hardware bitmaps can't be compressed or read
            val scale = THUMBNAIL_EDGE.toFloat() / maxOf(info.size.width, info.size.height)
            if (scale < 1f) {
                decoder.setTargetSize(
                    (info.size.width * scale).toInt().coerceAtLeast(1),
                    (info.size.height * scale).toInt().coerceAtLeast(1),
                )
            }
        }
        // shortcut: thumbnails of deleted images stay on disk; sweep unused ones if they add up
        val thumbnail = File(context.filesDir, "thumbnails").apply { mkdirs() }.resolve("${UUID.randomUUID()}.jpg")
        thumbnail.outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, 85, it) }
        // No readable text is normal (a photo), and a failed read still keeps the picture
        val text = runCatching { readText(bitmap) }
            .onFailure { DebugLog.d("Image") { "text reading failed: $it" } }
            .getOrDefault("")
        imageMetadata(url, Uri.fromFile(thumbnail).toString(), text)
    }

    // shortcut: Latin script only; add ML Kit's other recognizers when other scripts are needed
    private suspend fun readText(bitmap: Bitmap): String {
        val recognizer = TextRecognition.getClient(TextRecognizerOptions.DEFAULT_OPTIONS)
        return try {
            suspendCoroutine { continuation ->
                recognizer.process(InputImage.fromBitmap(bitmap, 0))
                    .addOnSuccessListener { continuation.resume(it.text) }
                    .addOnFailureListener { continuation.resumeWithException(it) }
            }
        } finally {
            recognizer.close()
        }
    }
}
