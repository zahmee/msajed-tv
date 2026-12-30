package com.msajed.tv.data

import android.content.ContentUris
import android.content.ContentValues
import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.os.Build
import android.provider.MediaStore
import androidx.annotation.RequiresApi
import androidx.core.content.res.ResourcesCompat
import com.msajed.tv.R
import com.msajed.tv.domain.MosqueConfig
import com.msajed.tv.domain.SettingsPicture
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.ByteArrayOutputStream
import java.io.FileOutputStream
import java.io.IOException
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter

/** Carries the settings to another device without internet: a picture on a USB stick, see [SettingsPicture]. */
object SettingsTransfer {
    /** Older versions of Android let an app write to a USB stick only in ways that differ between devices. */
    val canExport = Build.VERSION.SDK_INT >= 29

    internal const val NAME = "msajed-settings"
    private val stamp = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss")

    /** True when it is on a USB stick or memory card, false when only on the device itself. */
    @RequiresApi(29)
    @Throws(IOException::class)
    suspend fun export(context: Context, c: MosqueConfig, now: LocalDateTime, dateLine: String): Boolean = withContext(Dispatchers.IO) {
        val png = SettingsPicture.embed(draw(context, c, dateLine), SettingsRepository.encode(c))
        val name = "$NAME-${now.format(stamp)}.png"
        val removable = MediaStore.getExternalVolumeNames(context) - MediaStore.VOLUME_EXTERNAL_PRIMARY
        if (removable.any { write(context, it, name, png) }) return@withContext true
        if (!write(context, MediaStore.VOLUME_EXTERNAL_PRIMARY, name, png)) throw IOException("No volume took the file")
        false
    }

    @RequiresApi(29)
    private fun write(context: Context, volume: String, name: String, png: ByteArray): Boolean {
        val resolver = context.contentResolver
        return try {
            val uri = resolver.insert(MediaStore.Images.Media.getContentUri(volume), ContentValues().apply {
                put(MediaStore.MediaColumns.DISPLAY_NAME, name)
                put(MediaStore.MediaColumns.MIME_TYPE, "image/png")
                put(MediaStore.MediaColumns.RELATIVE_PATH, "Pictures/${SlidePictures.FOLDER}")
                put(MediaStore.MediaColumns.IS_PENDING, 1)
            }) ?: return false
            try {
                (resolver.openFileDescriptor(uri, "w") ?: throw IOException("open")).use { fd ->
                    FileOutputStream(fd.fileDescriptor).use {
                        it.write(png)
                        it.fd.sync() // the stick may be pulled out at once
                    }
                }
                resolver.update(uri, ContentValues().apply { put(MediaStore.MediaColumns.IS_PENDING, 0) }, null, null) == 1
            } catch (e: IOException) {
                resolver.delete(uri, null, null)
                throw e
            }
        } catch (_: IOException) {
            false
        } catch (_: RuntimeException) { // a volume that is read-only or just went away; the provider has several ways to say so
            false
        }
    }

    data class Found(val config: MosqueConfig, val savedAt: LocalDateTime?)

    /** The newest settings picture, from a USB stick before the device itself. Null when there is none. */
    suspend fun find(context: Context): Found? = withContext(Dispatchers.IO) {
        SlidePictures.scan(context)
        val volume = if (Build.VERSION.SDK_INT >= 29) MediaStore.MediaColumns.VOLUME_NAME else null
        val images = MediaStore.Images.Media.EXTERNAL_CONTENT_URI
        val files = context.contentResolver.query(
            images, listOfNotNull(MediaStore.MediaColumns._ID, MediaStore.MediaColumns.DISPLAY_NAME, volume).toTypedArray(),
            "${MediaStore.MediaColumns.DISPLAY_NAME} LIKE ?", arrayOf("$NAME%"), null,
        )?.use { q ->
            buildList {
                while (q.moveToNext()) add(Triple(q.getLong(0), q.getString(1), volume != null && q.getString(2) != MediaStore.VOLUME_EXTERNAL_PRIMARY))
            }
        }.orEmpty()
        files.sortedWith(compareByDescending<Triple<Long, String, Boolean>> { it.third }.thenByDescending { it.second })
            .firstNotNullOfOrNull { (id, name, _) ->
                read(context, id)?.let { Found(it, runCatching { LocalDateTime.parse(name.removePrefix("$NAME-").take(15), stamp) }.getOrNull()) }
            }
    }

    private fun read(context: Context, id: Long): MosqueConfig? = try {
        context.contentResolver.openInputStream(ContentUris.withAppendedId(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, id))
            ?.use { SettingsPicture.extract(it.readBytes()) }?.let(SettingsRepository::decode)
    } catch (_: IOException) {
        null
    } catch (_: SecurityException) {
        null
    }

    /** Says what the file is to whoever finds it on the stick. */
    private fun draw(context: Context, c: MosqueConfig, dateLine: String): ByteArray {
        val picture = Bitmap.createBitmap(1280, 720, Bitmap.Config.ARGB_8888)
        val canvas = Canvas(picture).apply { drawColor(Color.rgb(10, 41, 37)) }
        val paint = Paint(Paint.ANTI_ALIAS_FLAG).apply { textAlign = Paint.Align.CENTER }
        fun line(text: String, y: Float, size: Float, color: Int, font: Int = R.font.noto_naskh_arabic_regular) {
            paint.typeface = ResourcesCompat.getFont(context, font)
            paint.color = color
            paint.textSize = size
            paint.textSize = size * minOf(1f, 1160 / paint.measureText(text).coerceAtLeast(1f))
            canvas.drawText(text, 640f, y, paint)
        }
        val gold = Color.rgb(231, 197, 133)
        val soft = Color.rgb(251, 243, 223)
        line("إعدادات شاشة المسجد", 170f, 56f, soft)
        line(c.mosqueName, 310f, 92f, gold, R.font.noto_naskh_arabic_bold)
        line(c.cityName, 400f, 48f, soft)
        line(dateLine, 480f, 36f, soft)
        line("لنقلها: ضع الفلاش في الجهاز الآخر، ثم الإعدادات، النظام، استعادة الإعدادات", 620f, 32f, soft)
        return ByteArrayOutputStream().also { picture.compress(Bitmap.CompressFormat.PNG, 100, it) }.toByteArray()
    }
}
