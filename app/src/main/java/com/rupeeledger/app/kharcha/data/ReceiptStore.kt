package com.rupeeledger.app.kharcha.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.net.Uri
import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.File
import java.util.UUID

/**
 * Receipt photos are copied into the app's own private storage (filesDir/receipts) as a resized
 * JPEG. The photo picker only lends a temporary permission to its content:// link, which ends when
 * the app process does, so storing that link meant the receipt was unreadable after a restart.
 *
 * Stored value: a file:// URI string (kept in KharchaTxEntity.receiptUri; no schema change).
 */
object ReceiptStore {

    private const val DIR = "receipts"
    private const val MAX_SIDE = 1600
    private const val JPEG_QUALITY = 85
    /** Unreferenced files younger than this are kept: an unsaved Add screen or a pending Undo may still need them. */
    private const val ORPHAN_GRACE_MS = 24L * 60 * 60 * 1000

    private fun dir(context: Context): File = File(context.filesDir, DIR).apply { mkdirs() }

    /** Copies the picked image into app storage; returns the new file:// URI, or null if it can't be read. */
    suspend fun import(context: Context, source: Uri): String? = withContext(Dispatchers.IO) {
        runCatching {
            val bitmap = decode(context, source, MAX_SIDE) ?: return@runCatching null
            val file = File(dir(context), "rcpt_${UUID.randomUUID()}.jpg")
            file.outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, JPEG_QUALITY, it) }
            bitmap.recycle()
            Uri.fromFile(file).toString()
        }.getOrNull()
    }

    /** Loads a stored receipt scaled to at most [maxSide] px, or null if it's missing/unreadable. */
    suspend fun load(context: Context, stored: String?, maxSide: Int): Bitmap? = withContext(Dispatchers.IO) {
        if (stored.isNullOrBlank()) return@withContext null
        runCatching { decode(context, Uri.parse(stored), maxSide) }.getOrNull()
    }

    /** True when the stored receipt can no longer be opened (e.g. an old picker link from before this fix). */
    fun isMissing(stored: String?): Boolean {
        if (stored.isNullOrBlank()) return false
        val uri = Uri.parse(stored)
        return uri.scheme == "file" && uri.path?.let { !File(it).exists() } == true
    }

    /** Deletes receipt files no saved transaction points to (older than a day). */
    suspend fun deleteOrphans(context: Context, referenced: Set<String>) = withContext(Dispatchers.IO) {
        val keep = referenced.mapNotNull { Uri.parse(it).path }.toSet()
        val cutoff = System.currentTimeMillis() - ORPHAN_GRACE_MS
        dir(context).listFiles()?.forEach { f ->
            if (f.absolutePath !in keep && f.lastModified() < cutoff) f.delete()
        }
    }

    suspend fun deleteAll(context: Context) = withContext(Dispatchers.IO) {
        dir(context).deleteRecursively()
    }

    private fun decode(context: Context, uri: Uri, maxSide: Int): Bitmap? {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
            // ImageDecoder also applies the photo's EXIF rotation, so receipts aren't sideways.
            val src = if (uri.scheme == "file") ImageDecoder.createSource(File(uri.path!!))
            else ImageDecoder.createSource(context.contentResolver, uri)
            return ImageDecoder.decodeBitmap(src) { decoder, info, _ ->
                val w = info.size.width
                val h = info.size.height
                val scale = maxSide.toFloat() / maxOf(w, h)
                if (scale < 1f) decoder.setTargetSize((w * scale).toInt().coerceAtLeast(1), (h * scale).toInt().coerceAtLeast(1))
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
            }
        }
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        open(context, uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
        var sample = 1
        while (maxOf(bounds.outWidth, bounds.outHeight) / (sample * 2) >= maxSide) sample *= 2
        val opts = BitmapFactory.Options().apply { inSampleSize = sample }
        return open(context, uri)?.use { BitmapFactory.decodeStream(it, null, opts) }
    }

    private fun open(context: Context, uri: Uri) =
        if (uri.scheme == "file") File(uri.path!!).inputStream() else context.contentResolver.openInputStream(uri)
}
