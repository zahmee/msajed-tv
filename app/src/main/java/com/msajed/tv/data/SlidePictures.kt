package com.msajed.tv.data

import android.Manifest
import android.content.ContentUris
import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.ImageDecoder
import android.media.MediaScannerConnection
import android.net.Uri
import android.os.Build
import android.os.storage.StorageManager
import android.provider.MediaStore
import kotlinx.coroutines.CompletableDeferred
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.withTimeoutOrNull
import java.io.File
import java.io.IOException

/**
 * Pictures that take turns with the home screen. TV devices usually have no file picker, so they are
 * brought from a folder with a fixed name, on the device or a USB stick, and copied into the app:
 * the stick can then be removed.
 */
object SlidePictures {
    const val FOLDER = "Msajed"
    const val MAX_COUNT = 30

    val permission: String =
        if (Build.VERSION.SDK_INT >= 33) Manifest.permission.READ_MEDIA_IMAGES else Manifest.permission.READ_EXTERNAL_STORAGE

    private fun folder(context: Context) = File(context.filesDir, "slides")

    fun list(context: Context): List<File> = folder(context).listFiles()?.sortedBy { it.name }.orEmpty()

    fun clear(context: Context) {
        folder(context).deleteRecursively()
    }

    /** Replaces the pictures by those of the folder and returns their number; with none found, nothing changes. */
    @Throws(IOException::class)
    suspend fun bring(context: Context): Int = withContext(Dispatchers.IO) {
        scan(context)
        val new = File(context.filesDir, "slides_new").apply { deleteRecursively(); if (!mkdirs()) throw IOException("mkdirs") }
        var count = 0
        for (uri in find(context)) {
            val picture = decode(context, uri) ?: continue
            File(new, "%02d.webp".format(count)).outputStream().use {
                @Suppress("DEPRECATION") // WEBP_LOSSY needs API 30
                if (!picture.compress(Bitmap.CompressFormat.WEBP, 92, it)) throw IOException("compress")
            }
            picture.recycle()
            if (++count == MAX_COUNT) break
        }
        if (count > 0) {
            clear(context)
            if (!new.renameTo(folder(context))) throw IOException("rename")
        } else new.deleteRecursively()
        count
    }

    fun load(file: File): Bitmap? = BitmapFactory.decodeFile(file.path)

    /** Files just copied from a computer may not be in the system's list of pictures yet. */
    internal suspend fun scan(context: Context) {
        val roots = buildSet {
            context.getExternalFilesDirs(null).filterNotNull().forEach { add(it.path.substringBefore("/Android/")) }
            if (Build.VERSION.SDK_INT >= 30) {
                context.getSystemService(StorageManager::class.java).storageVolumes.forEach { v -> v.directory?.let { add(it.path) } }
            }
        }
        val folders = roots.flatMap { r -> listOf("", "Pictures/", "Download/", "DCIM/").map { "$r/$it$FOLDER" } }
        val done = CompletableDeferred<Unit>()
        var left = folders.size
        MediaScannerConnection.scanFile(context, folders.toTypedArray(), null) { _, _ -> if (--left == 0) done.complete(Unit) }
        withTimeoutOrNull(10_000) { done.await() }
    }

    private fun find(context: Context): List<Uri> {
        val all = MediaStore.Images.Media.EXTERNAL_CONTENT_URI
        @Suppress("DEPRECATION") // still the only column that has the folder on Android 8 and 9
        val path = MediaStore.Images.Media.DATA
        return context.contentResolver.query(
            all, arrayOf(MediaStore.Images.Media._ID),
            // The settings are carried in a picture of the same folder; it is not one to show.
            "$path LIKE ? AND ${MediaStore.Images.Media.DISPLAY_NAME} NOT LIKE ?", arrayOf("%/$FOLDER/%", "${SettingsTransfer.NAME}%"),
            MediaStore.Images.Media.DISPLAY_NAME,
        )?.use { c -> buildList { while (c.moveToNext()) add(ContentUris.withAppendedId(all, c.getLong(0))) } }.orEmpty()
    }

    /** No larger than the screen: a phone photo at full size would not fit in the memory of a small box. */
    private fun decode(context: Context, uri: Uri): Bitmap? = try {
        if (Build.VERSION.SDK_INT >= 28) {
            ImageDecoder.decodeBitmap(ImageDecoder.createSource(context.contentResolver, uri)) { decoder, info, _ ->
                decoder.allocator = ImageDecoder.ALLOCATOR_SOFTWARE
                val scale = minOf(1f, WIDTH / info.size.width, HEIGHT / info.size.height)
                decoder.setTargetSize((info.size.width * scale).toInt().coerceAtLeast(1), (info.size.height * scale).toInt().coerceAtLeast(1))
            }
        } else {
            val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
            val options = BitmapFactory.Options().apply {
                inSampleSize = 1
                while (bounds.outWidth / (inSampleSize * 2) >= WIDTH || bounds.outHeight / (inSampleSize * 2) >= HEIGHT) inSampleSize *= 2
            }
            context.contentResolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, options) }
        }
    } catch (_: IOException) {
        null
    } catch (_: SecurityException) {
        null
    }

    private const val WIDTH = 1920f
    private const val HEIGHT = 1080f
}
